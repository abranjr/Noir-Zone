package com.example.core.multiplayer

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pManager
import android.os.Looper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList

interface TransportCallbacks {
    fun onMessageReceived(msg: WireMessage, connectionKey: String)
    fun onPeerDiscovered(peer: DiscoveredPeer)
    fun onHostAddressReady(address: String)
    fun onConnectionLost(isHostDisconnect: Boolean, reason: String)
}

interface OfflineTransport {
    val type: ConnectionTransport
    fun startHost(roomCode: String, hostName: String, gameType: MultiplayerGameType)
    fun startDiscovery()
    fun connectToPeer(address: String, onResult: (Boolean, String) -> Unit)
    fun broadcast(msg: WireMessage)
    fun sendToHost(msg: WireMessage)
    fun stop()
}

/**
 * Shared real TCP + UDP LAN/Hotspot transport (works with zero internet on Local Wi-Fi & Hotspot).
 */
class LanSocketTransport(
    override val type: ConnectionTransport,
    private val scope: CoroutineScope,
    private val callbacks: TransportCallbacks,
) : OfflineTransport {

    companion object {
        const val TCP_PORT = 45678
        const val UDP_DISCOVERY_PORT = 45679
        const val BEACON_PREFIX = "NOIRZONE_ROOM|"

        fun resolveLocalIpv4(): String {
            runCatching {
                val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
                val candidates = interfaces.flatMap { nif ->
                    nif.inetAddresses.toList()
                        .filterIsInstance<Inet4Address>()
                        .filter { !it.isLoopbackAddress }
                        .map { nif.name to it.hostAddress.orEmpty() }
                }
                // Prefer Android hotspot interface address first when hosting via hotspot
                val preferred = candidates.firstOrNull { (_, ip) -> ip.startsWith("192.168.43.") || ip.startsWith("192.168.49.") }
                    ?: candidates.firstOrNull { (name, _) -> name.contains("wlan", ignoreCase = true) || name.contains("ap", ignoreCase = true) }
                    ?: candidates.firstOrNull()
                return preferred?.second.orEmpty().ifBlank { "127.0.0.1" }
            }
            return "127.0.0.1"
        }
    }

    private var serverSocket: ServerSocket? = null
    private var clientSocket: Socket? = null
    private var clientWriter: BufferedWriter? = null
    private val hostClientWriters = CopyOnWriteArrayList<BufferedWriter>()
    private var jobs = mutableListOf<Job>()

    override fun startHost(roomCode: String, hostName: String, gameType: MultiplayerGameType) {
        stop()
        val localIp = resolveLocalIpv4()
        callbacks.onHostAddressReady(localIp)

        // TCP accept loop
        jobs += scope.launch(Dispatchers.IO) {
            runCatching {
                val server = ServerSocket(TCP_PORT)
                serverSocket = server
                while (isActive && !server.isClosed) {
                    val sock = server.accept()
                    val connKey = sock.remoteSocketAddress.toString()
                    val writer = BufferedWriter(OutputStreamWriter(sock.getOutputStream(), Charsets.UTF_8))
                    hostClientWriters.add(writer)
                    launch(Dispatchers.IO) {
                        readSocketLoop(sock, connKey, isClientReadingHost = false) {
                            hostClientWriters.remove(writer)
                        }
                    }
                }
            }.onFailure {
                if (isActive) callbacks.onConnectionLost(false, it.message ?: "Host socket error")
            }
        }

        // UDP broadcast beacon for automatic nearby discovery without internet
        jobs += scope.launch(Dispatchers.IO) {
            runCatching {
                DatagramSocket().use { udp ->
                    udp.broadcast = true
                    val payload = JSONObject()
                        .put("name", hostName)
                        .put("ip", localIp)
                        .put("code", roomCode)
                        .put("game", gameType.id)
                        .toString()
                    val bytes = (BEACON_PREFIX + payload).toByteArray(Charsets.UTF_8)
                    val bcast = InetAddress.getByName("255.255.255.255")
                    while (isActive && serverSocket?.isClosed == false) {
                        runCatching { udp.send(DatagramPacket(bytes, bytes.size, bcast, UDP_DISCOVERY_PORT)) }
                        kotlinx.coroutines.delay(1500L)
                    }
                }
            }
        }
    }

    override fun startDiscovery() {
        jobs += scope.launch(Dispatchers.IO) {
            runCatching {
                DatagramSocket(UDP_DISCOVERY_PORT).use { udp ->
                    udp.soTimeout = 2000
                    val buf = ByteArray(1024)
                    while (isActive) {
                        val packet = DatagramPacket(buf, buf.size)
                        runCatching { udp.receive(packet) }.onSuccess {
                            val text = String(packet.data, 0, packet.length, Charsets.UTF_8)
                            if (text.startsWith(BEACON_PREFIX)) {
                                val obj = runCatching { JSONObject(text.removePrefix(BEACON_PREFIX)) }.getOrNull()
                                if (obj != null) {
                                    val ip = obj.optString("ip").ifBlank { packet.address.hostAddress.orEmpty() }
                                    callbacks.onPeerDiscovered(
                                        DiscoveredPeer(
                                            id = "$ip:${obj.optString("code")}",
                                            displayName = obj.optString("name", "Host"),
                                            address = ip,
                                            roomCode = obj.optString("code"),
                                            gameType = MultiplayerGameType.fromId(obj.optString("game")),
                                            transport = type,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun connectToPeer(address: String, onResult: (Boolean, String) -> Unit) {
        jobs += scope.launch(Dispatchers.IO) {
            runCatching {
                val cleanHost = address.trim().ifBlank { "192.168.43.1" }
                val sock = Socket(cleanHost, TCP_PORT)
                clientSocket = sock
                clientWriter = BufferedWriter(OutputStreamWriter(sock.getOutputStream(), Charsets.UTF_8))
                onResult(true, cleanHost)
                readSocketLoop(sock, cleanHost, isClientReadingHost = true) {}
            }.onFailure {
                onResult(false, it.message ?: "Unable to connect")
            }
        }
    }

    override fun broadcast(msg: WireMessage) {
        val line = msg.toJsonLine()
        scope.launch(Dispatchers.IO) {
            hostClientWriters.forEach { w ->
                runCatching {
                    synchronized(w) {
                        w.write(line)
                        w.newLine()
                        w.flush()
                    }
                }.onFailure { hostClientWriters.remove(w) }
            }
        }
    }

    override fun sendToHost(msg: WireMessage) {
        val w = clientWriter ?: return
        val line = msg.toJsonLine()
        scope.launch(Dispatchers.IO) {
            runCatching {
                synchronized(w) {
                    w.write(line)
                    w.newLine()
                    w.flush()
                }
            }.onFailure { callbacks.onConnectionLost(true, it.message ?: "Disconnected from host") }
        }
    }

    private fun readSocketLoop(
        sock: Socket,
        connKey: String,
        isClientReadingHost: Boolean,
        onClosed: () -> Unit,
    ) {
        try {
            BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8)).use { reader ->
                while (true) {
                    val line = reader.readLine() ?: break
                    val msg = WireMessage.fromJsonLine(line) ?: continue
                    callbacks.onMessageReceived(msg, connKey)
                }
            }
        } catch (_: Exception) {
            // Stream ended
        } finally {
            runCatching { sock.close() }
            onClosed()
            if (isClientReadingHost) {
                callbacks.onConnectionLost(true, "Host disconnected")
            }
        }
    }

    override fun stop() {
        jobs.forEach { it.cancel() }
        jobs.clear()
        hostClientWriters.forEach { runCatching { it.close() } }
        hostClientWriters.clear()
        runCatching { clientWriter?.close() }
        clientWriter = null
        runCatching { clientSocket?.close() }
        clientSocket = null
        runCatching { serverSocket?.close() }
        serverSocket = null
    }
}

/**
 * Real Android Wi-Fi Direct transport using WifiP2pManager for discovery & group formation,
 * layered cleanly with TCP socket messaging over the P2P interface.
 */
class WifiDirectTransport(
    context: Context,
    scope: CoroutineScope,
    private val callbacks: TransportCallbacks,
) : OfflineTransport {

    override val type: ConnectionTransport = ConnectionTransport.WIFI_DIRECT
    private val appContext = context.applicationContext
    private val manager: WifiP2pManager? = appContext.getSystemService(Context.WIFI_P2P_SERVICE) as? WifiP2pManager
    private val channel: WifiP2pManager.Channel? = manager?.initialize(appContext, Looper.getMainLooper(), null)
    private val lanDelegate = LanSocketTransport(ConnectionTransport.WIFI_DIRECT, scope, callbacks)

    @SuppressLint("MissingPermission")
    override fun startHost(roomCode: String, hostName: String, gameType: MultiplayerGameType) {
        val mgr = manager
        val ch = channel
        if (mgr == null || ch == null) {
            callbacks.onConnectionLost(false, "Wi-Fi Direct unavailable on this device")
            return
        }
        mgr.createGroup(
            ch,
            object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    lanDelegate.startHost(roomCode, hostName, gameType)
                }
                override fun onFailure(reason: Int) {
                    // Fallback to direct socket host if group already exists
                    lanDelegate.startHost(roomCode, hostName, gameType)
                }
            },
        )
    }

    @SuppressLint("MissingPermission")
    override fun startDiscovery() {
        val mgr = manager ?: return
        val ch = channel ?: return
        mgr.discoverPeers(
            ch,
            object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    mgr.requestPeers(ch) { list ->
                        list.deviceList.forEach { dev: WifiP2pDevice ->
                            callbacks.onPeerDiscovered(
                                DiscoveredPeer(
                                    id = dev.deviceAddress,
                                    displayName = dev.deviceName.ifBlank { "Wi-Fi Direct Device" },
                                    address = dev.deviceAddress,
                                    transport = ConnectionTransport.WIFI_DIRECT,
                                ),
                            )
                        }
                    }
                }
                override fun onFailure(reason: Int) {
                    callbacks.onConnectionLost(false, "Wi-Fi Direct discovery failed ($reason)")
                }
            },
        )
    }

    @SuppressLint("MissingPermission")
    override fun connectToPeer(address: String, onResult: (Boolean, String) -> Unit) {
        val mgr = manager
        val ch = channel
        if (mgr == null || ch == null) {
            onResult(false, "Wi-Fi Direct unavailable")
            return
        }
        val config = WifiP2pConfig().apply { deviceAddress = address }
        mgr.connect(
            ch,
            config,
            object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    mgr.requestConnectionInfo(ch) { info ->
                        val ownerIp = info?.groupOwnerAddress?.hostAddress
                        if (!ownerIp.isNullOrBlank()) {
                            lanDelegate.connectToPeer(ownerIp, onResult)
                        } else {
                            onResult(false, "Waiting for P2P group owner address")
                        }
                    }
                }
                override fun onFailure(reason: Int) {
                    onResult(false, "Wi-Fi Direct connect failed ($reason)")
                }
            },
        )
    }

    override fun broadcast(msg: WireMessage) = lanDelegate.broadcast(msg)
    override fun sendToHost(msg: WireMessage) = lanDelegate.sendToHost(msg)

    @SuppressLint("MissingPermission")
    override fun stop() {
        lanDelegate.stop()
        val ch = channel
        if (ch != null) {
            runCatching { manager?.removeGroup(ch, null) }
        }
    }
}

/**
 * Real Android Bluetooth RFCOMM transport for direct internet-free pairing & play.
 */
class BluetoothRfcommTransport(
    context: Context,
    private val scope: CoroutineScope,
    private val callbacks: TransportCallbacks,
) : OfflineTransport {

    companion object {
        val SERVICE_UUID: UUID = UUID.fromString("6d2c3f18-8c7b-4f88-a341-0a9f2d8b7e11")
        const val SERVICE_NAME = "NoirZoneOffline"
    }

    override val type: ConnectionTransport = ConnectionTransport.BLUETOOTH
    private val adapter: BluetoothAdapter? =
        (context.applicationContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    private var serverSocket: BluetoothServerSocket? = null
    private var clientSocket: BluetoothSocket? = null
    private var clientWriter: BufferedWriter? = null
    private val hostWriters = CopyOnWriteArrayList<BufferedWriter>()
    private val jobs = mutableListOf<Job>()

    @SuppressLint("MissingPermission")
    override fun startHost(roomCode: String, hostName: String, gameType: MultiplayerGameType) {
        stop()
        val adp = adapter
        if (adp == null || !adp.isEnabled) {
            callbacks.onConnectionLost(false, "Bluetooth is off")
            return
        }
        callbacks.onHostAddressReady("BT:$roomCode")
        jobs += scope.launch(Dispatchers.IO) {
            runCatching {
                val srv = adp.listenUsingRfcommWithServiceRecord(SERVICE_NAME, SERVICE_UUID)
                serverSocket = srv
                while (isActive) {
                    val sock = srv.accept()
                    val writer = BufferedWriter(OutputStreamWriter(sock.outputStream, Charsets.UTF_8))
                    hostWriters.add(writer)
                    launch(Dispatchers.IO) {
                        readBtLoop(sock, sock.remoteDevice?.address ?: "bt", false) {
                            hostWriters.remove(writer)
                        }
                    }
                }
            }.onFailure {
                if (isActive) callbacks.onConnectionLost(false, it.message ?: "Bluetooth server error")
            }
        }
    }

    @SuppressLint("MissingPermission")
    override fun startDiscovery() {
        val adp = adapter ?: return
        if (!adp.isEnabled) return
        runCatching {
            adp.bondedDevices?.forEach { dev: BluetoothDevice ->
                callbacks.onPeerDiscovered(
                    DiscoveredPeer(
                        id = dev.address,
                        displayName = dev.name ?: "Bluetooth Device",
                        address = dev.address,
                        transport = ConnectionTransport.BLUETOOTH,
                    ),
                )
            }
        }
    }

    @SuppressLint("MissingPermission")
    override fun connectToPeer(address: String, onResult: (Boolean, String) -> Unit) {
        val adp = adapter
        if (adp == null || !adp.isEnabled) {
            onResult(false, "Bluetooth is off")
            return
        }
        jobs += scope.launch(Dispatchers.IO) {
            runCatching {
                val device = adp.getRemoteDevice(address)
                val sock = device.createRfcommSocketToServiceRecord(SERVICE_UUID)
                adp.cancelDiscovery()
                sock.connect()
                clientSocket = sock
                clientWriter = BufferedWriter(OutputStreamWriter(sock.outputStream, Charsets.UTF_8))
                onResult(true, address)
                readBtLoop(sock, address, true) {}
            }.onFailure {
                onResult(false, it.message ?: "Bluetooth connect failed")
            }
        }
    }

    override fun broadcast(msg: WireMessage) {
        val line = msg.toJsonLine()
        scope.launch(Dispatchers.IO) {
            hostWriters.forEach { w ->
                runCatching {
                    synchronized(w) { w.write(line); w.newLine(); w.flush() }
                }.onFailure { hostWriters.remove(w) }
            }
        }
    }

    override fun sendToHost(msg: WireMessage) {
        val w = clientWriter ?: return
        val line = msg.toJsonLine()
        scope.launch(Dispatchers.IO) {
            runCatching {
                synchronized(w) { w.write(line); w.newLine(); w.flush() }
            }.onFailure { callbacks.onConnectionLost(true, it.message ?: "Bluetooth disconnected") }
        }
    }

    private fun readBtLoop(sock: BluetoothSocket, key: String, isClient: Boolean, onClosed: () -> Unit) {
        try {
            BufferedReader(InputStreamReader(sock.inputStream, Charsets.UTF_8)).use { reader ->
                while (true) {
                    val line = reader.readLine() ?: break
                    val msg = WireMessage.fromJsonLine(line) ?: continue
                    callbacks.onMessageReceived(msg, key)
                }
            }
        } catch (_: Exception) {
            // Stream closed
        } finally {
            runCatching { sock.close() }
            onClosed()
            if (isClient) callbacks.onConnectionLost(true, "Bluetooth host disconnected")
        }
    }

    override fun stop() {
        jobs.forEach { it.cancel() }
        jobs.clear()
        hostWriters.forEach { runCatching { it.close() } }
        hostWriters.clear()
        runCatching { clientWriter?.close() }
        clientWriter = null
        runCatching { clientSocket?.close() }
        clientSocket = null
        runCatching { serverSocket?.close() }
        serverSocket = null
    }
}
