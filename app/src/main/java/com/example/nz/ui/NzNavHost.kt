package com.example.nz.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.nz.core.DynamicIslandEvent
import com.example.nz.core.GameId
import com.example.nz.core.NzAppContainer
import com.example.nz.core.StoreSlot
import com.example.nz.games.carrom.CarromScreen
import com.example.nz.games.ludo.LudoScreen
import com.example.nz.games.quiz.QuizScreen
import com.example.nz.games.snakes.SnakesScreen
import com.example.nz.games.word.WordScreen
import com.example.nz.ui.components.NzBackdrop
import com.example.nz.ui.components.NzDynamicIslandBanner
import com.example.nz.ui.components.NzTab
import com.example.nz.ui.glass.LocalInsideBackdropCapture
import com.example.nz.ui.glass.LocalNzBackdropCapture
import com.example.nz.ui.glass.NzLiquidGlassNavBar
import com.example.nz.ui.glass.nzCaptureBackdrop
import com.example.nz.ui.glass.rememberNzBackdropCapture
import com.example.nz.ui.screens.NzGamesScreen
import com.example.nz.ui.screens.NzHomeScreen
import com.example.nz.ui.screens.NzMultiplayerScreen
import com.example.nz.ui.screens.NzProfileScreen
import com.example.nz.ui.screens.NzSplashScreen
import com.example.nz.ui.screens.NzStoreScreen
import kotlinx.coroutines.launch

private object NzRoutes {
    const val SPLASH = "splash"
    const val MAIN = "main"
    const val MULTIPLAYER = "multiplayer?game={game}"
    const val GAME = "game/{gameId}/{level}?daily={daily}"

    fun gameRoute(game: GameId, level: Int = 1, isDaily: Boolean = false) =
        "game/${game.id}/$level?daily=$isDaily"

    fun mpRoute(game: GameId? = null) =
        if (game != null) "multiplayer?game=${game.id}" else "multiplayer?game="
}

@Composable
fun NzNavHost(container: NzAppContainer) {
    val navController = rememberNavController()
    val snap by container.repo.snapshot.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableStateOf(NzTab.HOME) }
    var activeIslandEvent by remember { mutableStateOf<DynamicIslandEvent?>(null) }

    LaunchedEffect(Unit) {
        container.repo.islandEvents.collect { ev ->
            activeIslandEvent = ev
        }
    }

    fun nextUnlockedLevel(game: GameId): Int {
        val levels = snap.gameStats[game]?.levels ?: return 1
        return levels.firstOrNull { it.unlocked && it.stars == 0 }?.level
            ?: levels.lastOrNull { it.unlocked }?.level
            ?: 1
    }

    NzBackdrop(wallpaperId = snap.equippedId(StoreSlot.WALLPAPER)) {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = NzRoutes.SPLASH,
                modifier = Modifier.fillMaxSize(),
            ) {
                composable(NzRoutes.SPLASH) {
                    NzSplashScreen(
                        animationsEnabled = snap.settings.animationsEnabled && !snap.settings.reduceMotion,
                        onDone = {
                            navController.navigate(NzRoutes.MAIN) {
                                popUpTo(NzRoutes.SPLASH) { inclusive = true }
                            }
                        },
                    )
                }

                composable(NzRoutes.MAIN) {
                    val backdropCapture = rememberNzBackdropCapture()
                    CompositionLocalProvider(LocalNzBackdropCapture provides backdropCapture) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            CompositionLocalProvider(LocalInsideBackdropCapture provides true) {
                                Crossfade(
                                    targetState = selectedTab,
                                    animationSpec = tween(if (snap.settings.animationsEnabled && !snap.settings.reduceMotion) 170 else 0),
                                    label = "nz_tab_crossfade",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .nzCaptureBackdrop(backdropCapture),
                                ) { tab ->
                            when (tab) {
                                NzTab.HOME -> NzHomeScreen(
                                    snap = snap,
                                    onContinueGame = { game ->
                                        navController.navigate(NzRoutes.gameRoute(game, nextUnlockedLevel(game)))
                                    },
                                    onOpenProfile = { selectedTab = NzTab.PROFILE },
                                    onClaimMission = { id ->
                                        scope.launch {
                                            if (container.repo.claimMission(id)) container.sound.playCorrect()
                                        }
                                    },
                                    onClaimDailyGift = {
                                        scope.launch {
                                            if (container.repo.claimDailyFreeGift() > 0) container.sound.playVictory()
                                        }
                                    },
                                )
                                NzTab.GAMES -> NzGamesScreen(
                                    snap = snap,
                                    onPlayGame = { game, opts ->
                                        scope.launch {
                                            container.repo.updateGameOptions(game, opts)
                                        }
                                        navController.navigate(NzRoutes.gameRoute(game, nextUnlockedLevel(game)))
                                    },
                                    onSaveOptions = { game, opts ->
                                        scope.launch { container.repo.updateGameOptions(game, opts) }
                                    },
                                    onMarkHowToSeen = { game ->
                                        scope.launch { container.repo.markHowToSeen(game) }
                                    },
                                )
                                NzTab.STORE -> NzStoreScreen(
                                    snap = snap,
                                    onBuyItem = { id ->
                                        scope.launch {
                                            if (container.repo.buyStoreItem(id)) container.sound.playVictory()
                                        }
                                    },
                                    onEquipItem = { id ->
                                        scope.launch {
                                            if (container.repo.equipStoreItem(id)) container.sound.playTap()
                                        }
                                    },
                                    onClaimDailyGift = {
                                        scope.launch {
                                            if (container.repo.claimDailyFreeGift() > 0) container.sound.playVictory()
                                        }
                                    },
                                    onOpenMysteryBox = {
                                        val res = container.repo.openMysteryBox()
                                        if (res != null) container.sound.playVictory()
                                        res
                                    },
                                )
                                NzTab.PROFILE -> NzProfileScreen(
                                    snapshot = snap,
                                    onRename = { name -> scope.launch { container.repo.setPlayerName(name) } },
                                    onPhotoSaved = { path -> scope.launch { container.repo.setProfilePhotoPath(path) } },
                                    onEquipOrBuyAvatar = { id ->
                                        scope.launch {
                                            if (container.repo.buyStoreItem(id)) container.sound.playTap()
                                        }
                                    },
                                    onClaimAchievement = { id ->
                                        scope.launch {
                                            if (container.repo.claimAchievement(id)) container.sound.playVictory()
                                        }
                                    },
                                    onUpdateSettings = { transform ->
                                        scope.launch { container.repo.updateSettings(transform) }
                                    },
                                    onExportBackup = { container.repo.exportBackupJson() },
                                    onImportBackup = { raw -> container.repo.importBackupJson(raw) },
                                    onResetData = { scope.launch { container.repo.resetAllData() } },
                                )
                            }
                                }
                            }

                            // Authentic restrained iOS floating glass capsule tab bar
                            NzLiquidGlassNavBar(
                                selected = selectedTab,
                                onSelect = { tab ->
                                    container.sound.playTap()
                                    selectedTab = tab
                                },
                                modifier = Modifier.align(Alignment.BottomCenter),
                            )
                        }
                    }
                }

                composable(
                    route = NzRoutes.MULTIPLAYER,
                    arguments = listOf(navArgument("game") { type = NavType.StringType; defaultValue = "" }),
                ) { entry ->
                    val rawGame = entry.arguments?.getString("game").orEmpty()
                    val initial = rawGame.takeIf { it.isNotBlank() }?.let { GameId.fromId(it) }
                    NzMultiplayerScreen(
                        roomManager = container.roomManager,
                        coins = snap.coins,
                        playerName = snap.playerName,
                        initialGame = initial,
                        onLaunchGame = { g ->
                            navController.navigate(NzRoutes.gameRoute(g, 1))
                        },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(
                    route = NzRoutes.GAME,
                    arguments = listOf(
                        navArgument("gameId") { type = NavType.StringType },
                        navArgument("level") { type = NavType.IntType; defaultValue = 1 },
                        navArgument("daily") { type = NavType.BoolType; defaultValue = false },
                    ),
                ) { entry ->
                    val game = GameId.fromId(entry.arguments?.getString("gameId"))
                    val level = entry.arguments?.getInt("level") ?: 1
                    val isDaily = entry.arguments?.getBoolean("daily") ?: false

                    when (game) {
                        GameId.LUDO -> LudoScreen(
                            snapshot = snap,
                            level = level,
                            sound = container.sound,
                            onMatchFinished = { won, stars, score, coins, xp ->
                                scope.launch {
                                    container.repo.recordMatchResult(
                                        gameId = GameId.LUDO,
                                        level = level,
                                        won = won,
                                        starsEarned = stars,
                                        score = score,
                                        coinsReward = coins,
                                        xpReward = xp,
                                        isPerfect = stars == 3,
                                    )
                                }
                            },
                            onOpenMultiplayer = { navController.navigate(NzRoutes.mpRoute(GameId.LUDO)) },
                            onBack = { navController.popBackStack() },
                        )
                        GameId.CARROM -> CarromScreen(
                            snapshot = snap,
                            level = level,
                            sound = container.sound,
                            onMatchFinished = { won, stars, score, coins, xp ->
                                scope.launch {
                                    container.repo.recordMatchResult(
                                        gameId = GameId.CARROM,
                                        level = level,
                                        won = won,
                                        starsEarned = stars,
                                        score = score,
                                        coinsReward = coins,
                                        xpReward = xp,
                                        isPerfect = stars == 3,
                                    )
                                }
                            },
                            onBack = { navController.popBackStack() },
                        )
                        GameId.SNAKES -> SnakesScreen(
                            snapshot = snap,
                            level = level,
                            sound = container.sound,
                            onMatchFinished = { won, stars, score, coins, xp ->
                                scope.launch {
                                    container.repo.recordMatchResult(
                                        gameId = GameId.SNAKES,
                                        level = level,
                                        won = won,
                                        starsEarned = stars,
                                        score = score,
                                        coinsReward = coins,
                                        xpReward = xp,
                                        isPerfect = stars == 3,
                                    )
                                }
                            },
                            onBack = { navController.popBackStack() },
                        )
                        GameId.QUIZ -> QuizScreen(
                            snapshot = snap,
                            level = level,
                            isDaily = isDaily,
                            sound = container.sound,
                            onConsumeLifeline = { key -> container.repo.consumeLifeline(key) },
                            onSpendHint = { container.repo.spendHint("Quiz 50:50 Hint", "কুইজ ৫০:৫০ হিন্ট") },
                            onFinished = { won, stars, score, coins, xp, correct, answered, perfect ->
                                scope.launch {
                                    container.repo.recordMatchResult(
                                        gameId = GameId.QUIZ,
                                        level = level,
                                        won = won,
                                        starsEarned = stars,
                                        score = score,
                                        coinsReward = coins,
                                        xpReward = xp,
                                        quizCorrectDelta = correct,
                                        quizAnsweredDelta = answered,
                                        isPerfect = perfect,
                                        isDailyChallenge = isDaily,
                                    )
                                }
                            },
                            onBack = { navController.popBackStack() },
                        )
                        GameId.WORD -> WordScreen(
                            snapshot = snap,
                            level = level,
                            isDaily = isDaily,
                            sound = container.sound,
                            onConsumeLifeline = { key -> container.repo.consumeLifeline(key) },
                            onSpendHint = { container.repo.spendHint("Word Letter Hint", "শব্দ ধাঁধা হিন্ট") },
                            onFinished = { won, stars, score, coins, xp, perfect ->
                                scope.launch {
                                    container.repo.recordMatchResult(
                                        gameId = GameId.WORD,
                                        level = level,
                                        won = won,
                                        starsEarned = stars,
                                        score = score,
                                        coinsReward = coins,
                                        xpReward = xp,
                                        isPerfect = perfect,
                                        isDailyChallenge = isDaily,
                                    )
                                }
                            },
                            onBack = { navController.popBackStack() },
                        )
                    }
                }
            }

            // Dynamic Island popup overlay for rank changes, streaks, protection saves, store unlocks
            NzDynamicIslandBanner(
                event = activeIslandEvent,
                onDismiss = { activeIslandEvent = null },
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
}
