package com.example.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.core.di.AppContainer
import com.example.core.multiplayer.MultiplayerGameType
import com.example.core.theme.SeasonalThemeResolver
import com.example.features.carrom.ui.CarromScreen
import com.example.features.carrom.ui.CarromViewModel
import com.example.features.games.GamesScreen
import com.example.features.home.HomeScreen
import com.example.features.home.HomeViewModel
import com.example.features.hub.EventsAndRanksScreen
import com.example.features.hub.HubViewModel
import com.example.features.hub.LuckySpinScreen
import com.example.features.hub.ProfileScreen
import com.example.features.hub.RewardsScreen
import com.example.features.hub.StoreScreen
import com.example.features.hub.TransactionsScreen
import com.example.features.ludo.ui.LudoGameScreen
import com.example.features.ludo.ui.LudoSetupScreen
import com.example.features.ludo.ui.LudoViewModel
import com.example.features.multiplayer.MultiplayerLobbyScreen
import com.example.features.quiz.ui.QuizScreen
import com.example.features.quiz.ui.QuizViewModel
import com.example.features.quiz.ui.QuizVsScreen
import com.example.features.quiz.ui.QuizVsViewModel
import com.example.features.settings.SettingsScreen
import com.example.features.settings.SettingsViewModel
import com.example.features.snakes.ui.SnakesScreen
import com.example.features.snakes.ui.SnakesViewModel
import com.example.features.splash.SplashScreen
import com.example.features.word.ui.WordPuzzleScreen
import com.example.features.word.ui.WordPuzzleViewModel
import com.example.features.word.ui.WordVsScreen
import com.example.features.word.ui.WordVsViewModel
import com.example.shared.model.AppSettings
import com.example.shared.model.GameConstants
import com.example.shared.model.PlayerStatsSnapshot
import com.example.shared.ui.LocalSeasonalTheme
import com.example.shared.ui.NoirZoneTab

object NoirZoneRoutes {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val GAMES = "games"
    const val LUDO_SETUP = "ludo_setup"
    const val LUDO_GAME = "ludo_game"
    const val CARROM = "carrom"
    const val SNAKES = "snakes"
    const val QUIZ = "quiz"
    const val QUIZ_VS = "quiz_vs"
    const val WORD = "word"
    const val WORD_VS = "word_vs"
    const val WORD_DAILY = "word_daily"
    const val MULTIPLAYER_CREATE = "multiplayer_create"
    const val MULTIPLAYER_JOIN = "multiplayer_join"
    const val SETTINGS = "settings"
    const val STORE = "store"
    const val REWARDS = "rewards"
    const val SPIN = "spin"
    const val EVENTS = "events"
    const val LEADERBOARD = "leaderboard"
    const val PROFILE = "profile"
    const val TRANSACTIONS = "transactions"
}

@Composable
fun NoirZoneNavHost(container: AppContainer) {
    val navController = rememberNavController()
    val appSettings by container.settingsRepository.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    val hubSnapshot by container.hubRepository.snapshot.collectAsStateWithLifecycle(initialValue = PlayerStatsSnapshot())
    val coins by container.walletRepository.coins.collectAsStateWithLifecycle(initialValue = GameConstants.INITIAL_COINS)

    val resolvedSeasonal = remember(appSettings.autoSeasonalTheme, appSettings.seasonalThemeId) {
        SeasonalThemeResolver.resolve(
            autoEnabled = appSettings.autoSeasonalTheme,
            selected = appSettings.seasonalThemeId,
        )
    }

    val homeFactory = remember(container) {
        simpleFactory {
            HomeViewModel(
                walletRepository = container.walletRepository,
                ludoRepository = container.ludoRepository,
                wordRepository = container.wordRepository,
                settingsRepository = container.settingsRepository,
            )
        }
    }
    val homeViewModel: HomeViewModel = viewModel(factory = homeFactory)
    val hasSavedLudo by homeViewModel.hasSavedLudo.collectAsStateWithLifecycle()
    val wordCompleted by homeViewModel.wordCompletedCount.collectAsStateWithLifecycle()

    val ludoFactory = remember(container) {
        simpleFactory {
            LudoViewModel(
                repository = container.ludoRepository,
                walletRepository = container.walletRepository,
                hubRepository = container.hubRepository,
                settingsRepository = container.settingsRepository,
                soundManager = container.soundManager,
            )
        }
    }
    val ludoViewModel: LudoViewModel = viewModel(factory = ludoFactory)

    val hubFactory = remember(container) {
        simpleFactory {
            HubViewModel(
                hubRepository = container.hubRepository,
                walletRepository = container.walletRepository,
                settingsRepository = container.settingsRepository,
                soundManager = container.soundManager,
            )
        }
    }
    val hubViewModel: HubViewModel = viewModel(factory = hubFactory)

    val navigateToTab: (NoirZoneTab) -> Unit = { tab ->
        val route = when (tab) {
            NoirZoneTab.HOME -> NoirZoneRoutes.HOME
            NoirZoneTab.GAMES -> NoirZoneRoutes.GAMES
            NoirZoneTab.STATS -> {
                hubViewModel.refresh()
                NoirZoneRoutes.PROFILE
            }
            NoirZoneTab.SETTINGS -> NoirZoneRoutes.SETTINGS
        }
        navController.navigate(route) {
            popUpTo(NoirZoneRoutes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val navigateToMpGame: (MultiplayerGameType) -> Unit = { gameType ->
        when (gameType) {
            MultiplayerGameType.LUDO -> navController.navigate(NoirZoneRoutes.LUDO_SETUP)
            MultiplayerGameType.CARROM -> navController.navigate(NoirZoneRoutes.CARROM)
            MultiplayerGameType.SNAKES -> navController.navigate(NoirZoneRoutes.SNAKES)
            MultiplayerGameType.QUIZ -> navController.navigate(NoirZoneRoutes.QUIZ_VS)
            MultiplayerGameType.WORD -> navController.navigate(NoirZoneRoutes.WORD_VS)
        }
    }

    CompositionLocalProvider(LocalSeasonalTheme provides resolvedSeasonal) {
        NavHost(
            navController = navController,
            startDestination = NoirZoneRoutes.SPLASH,
        ) {
            composable(NoirZoneRoutes.SPLASH) {
                SplashScreen(
                    animationsEnabled = appSettings.animationsEnabled,
                    onFinished = {
                        navController.navigate(NoirZoneRoutes.HOME) {
                            popUpTo(NoirZoneRoutes.SPLASH) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                )
            }

            composable(NoirZoneRoutes.HOME) {
                HomeScreen(
                    viewModel = homeViewModel,
                    onOpenLudo = { navController.navigate(NoirZoneRoutes.LUDO_SETUP) },
                    onResumeLudo = {
                        ludoViewModel.resumeSavedGame {
                            navController.navigate(NoirZoneRoutes.LUDO_GAME)
                        }
                    },
                    onOpenCarrom = { navController.navigate(NoirZoneRoutes.CARROM) },
                    onOpenSnakes = { navController.navigate(NoirZoneRoutes.SNAKES) },
                    onOpenQuiz = { navController.navigate(NoirZoneRoutes.QUIZ) },
                    onOpenQuizVs = { navController.navigate(NoirZoneRoutes.QUIZ_VS) },
                    onOpenWord = { navController.navigate(NoirZoneRoutes.WORD) },
                    onOpenWordVs = { navController.navigate(NoirZoneRoutes.WORD_VS) },
                    onOpenDailyWord = { navController.navigate(NoirZoneRoutes.WORD_DAILY) },
                    onOpenCreateRoom = { navController.navigate(NoirZoneRoutes.MULTIPLAYER_CREATE) },
                    onOpenJoinRoom = { navController.navigate(NoirZoneRoutes.MULTIPLAYER_JOIN) },
                    onOpenSettings = { navigateToTab(NoirZoneTab.SETTINGS) },
                    onOpenStore = { hubViewModel.refresh(); navController.navigate(NoirZoneRoutes.STORE) },
                    onOpenRewards = { hubViewModel.refresh(); navController.navigate(NoirZoneRoutes.REWARDS) },
                    onOpenSpin = { hubViewModel.refresh(); navController.navigate(NoirZoneRoutes.SPIN) },
                    onOpenEvents = { hubViewModel.refresh(); navController.navigate(NoirZoneRoutes.EVENTS) },
                    onOpenLeaderboard = { hubViewModel.refresh(); navController.navigate(NoirZoneRoutes.LEADERBOARD) },
                    onOpenProfile = { navigateToTab(NoirZoneTab.STATS) },
                    onSelectTab = navigateToTab,
                )
            }

            composable(NoirZoneRoutes.GAMES) {
                GamesScreen(
                    coins = coins,
                    hasSavedLudo = hasSavedLudo,
                    wordCompleted = wordCompleted,
                    onOpenLudo = { navController.navigate(NoirZoneRoutes.LUDO_SETUP) },
                    onResumeLudo = {
                        ludoViewModel.resumeSavedGame {
                            navController.navigate(NoirZoneRoutes.LUDO_GAME)
                        }
                    },
                    onOpenQuiz = { navController.navigate(NoirZoneRoutes.QUIZ) },
                    onOpenQuizVs = { navController.navigate(NoirZoneRoutes.QUIZ_VS) },
                    onOpenWord = { navController.navigate(NoirZoneRoutes.WORD) },
                    onOpenWordVs = { navController.navigate(NoirZoneRoutes.WORD_VS) },
                    onOpenDailyWord = { navController.navigate(NoirZoneRoutes.WORD_DAILY) },
                    onOpenCarrom = { navController.navigate(NoirZoneRoutes.CARROM) },
                    onOpenSnakes = { navController.navigate(NoirZoneRoutes.SNAKES) },
                    onOpenCreateRoom = { navController.navigate(NoirZoneRoutes.MULTIPLAYER_CREATE) },
                    onOpenJoinRoom = { navController.navigate(NoirZoneRoutes.MULTIPLAYER_JOIN) },
                    onSelectTab = navigateToTab,
                )
            }

            composable(NoirZoneRoutes.LUDO_SETUP) {
                LudoSetupScreen(
                    viewModel = ludoViewModel,
                    boardTheme = appSettings.ludoBoardTheme,
                    onBack = { navController.popBackStack() },
                    onStartGame = { navController.navigate(NoirZoneRoutes.LUDO_GAME) },
                )
            }

            composable(NoirZoneRoutes.LUDO_GAME) {
                LudoGameScreen(
                    viewModel = ludoViewModel,
                    onBack = { navController.popBackStack() },
                    equippedItemIds = hubSnapshot.equippedItemIds,
                    soundEnabled = appSettings.soundEnabled,
                    animationsEnabled = appSettings.animationsEnabled,
                    boardTheme = appSettings.ludoBoardTheme,
                )
            }

            composable(NoirZoneRoutes.CARROM) {
                val vm: CarromViewModel = viewModel(
                    factory = simpleFactory {
                        CarromViewModel(
                            walletRepository = container.walletRepository,
                            hubRepository = container.hubRepository,
                            soundManager = container.soundManager,
                        )
                    },
                )
                CarromScreen(
                    viewModel = vm,
                    coins = coins,
                    onBack = { navController.popBackStack() },
                    onOpenMultiplayer = {
                        container.roomManager.selectGame(MultiplayerGameType.CARROM)
                        navController.navigate(NoirZoneRoutes.MULTIPLAYER_CREATE)
                    },
                )
            }

            composable(NoirZoneRoutes.SNAKES) {
                val vm: SnakesViewModel = viewModel(
                    factory = simpleFactory {
                        SnakesViewModel(
                            walletRepository = container.walletRepository,
                            hubRepository = container.hubRepository,
                            soundManager = container.soundManager,
                        )
                    },
                )
                SnakesScreen(
                    viewModel = vm,
                    coins = coins,
                    onBack = { navController.popBackStack() },
                    onOpenMultiplayer = {
                        container.roomManager.selectGame(MultiplayerGameType.SNAKES)
                        navController.navigate(NoirZoneRoutes.MULTIPLAYER_CREATE)
                    },
                )
            }

            composable(NoirZoneRoutes.QUIZ) {
                val vm: QuizViewModel = viewModel(
                    factory = simpleFactory {
                        QuizViewModel(
                            repository = container.quizRepository,
                            walletRepository = container.walletRepository,
                            hubRepository = container.hubRepository,
                            settingsRepository = container.settingsRepository,
                            soundManager = container.soundManager,
                        )
                    },
                )
                QuizScreen(viewModel = vm, onBack = { navController.popBackStack() })
            }

            composable(NoirZoneRoutes.QUIZ_VS) {
                val vm: QuizVsViewModel = viewModel(
                    factory = simpleFactory {
                        QuizVsViewModel(
                            quizRepository = container.quizRepository,
                            hubRepository = container.hubRepository,
                            soundManager = container.soundManager,
                        )
                    },
                )
                QuizVsScreen(
                    viewModel = vm,
                    coins = coins,
                    onBack = { navController.popBackStack() },
                    onOpenMultiplayer = {
                        container.roomManager.selectGame(MultiplayerGameType.QUIZ)
                        navController.navigate(NoirZoneRoutes.MULTIPLAYER_CREATE)
                    },
                )
            }

            composable(NoirZoneRoutes.WORD) {
                val vm: WordPuzzleViewModel = viewModel(
                    factory = simpleFactory {
                        WordPuzzleViewModel(
                            repository = container.wordRepository,
                            walletRepository = container.walletRepository,
                            hubRepository = container.hubRepository,
                            settingsRepository = container.settingsRepository,
                            soundManager = container.soundManager,
                        )
                    },
                )
                WordPuzzleScreen(viewModel = vm, startInDaily = false, onBack = { navController.popBackStack() })
            }

            composable(NoirZoneRoutes.WORD_VS) {
                val vm: WordVsViewModel = viewModel(
                    factory = simpleFactory {
                        WordVsViewModel(
                            wordRepository = container.wordRepository,
                            hubRepository = container.hubRepository,
                            soundManager = container.soundManager,
                        )
                    },
                )
                WordVsScreen(
                    viewModel = vm,
                    coins = coins,
                    onBack = { navController.popBackStack() },
                    onOpenMultiplayer = {
                        container.roomManager.selectGame(MultiplayerGameType.WORD)
                        navController.navigate(NoirZoneRoutes.MULTIPLAYER_CREATE)
                    },
                )
            }

            composable(NoirZoneRoutes.WORD_DAILY) {
                val vm: WordPuzzleViewModel = viewModel(
                    factory = simpleFactory {
                        WordPuzzleViewModel(
                            repository = container.wordRepository,
                            walletRepository = container.walletRepository,
                            hubRepository = container.hubRepository,
                            settingsRepository = container.settingsRepository,
                            soundManager = container.soundManager,
                        )
                    },
                )
                WordPuzzleScreen(viewModel = vm, startInDaily = true, onBack = { navController.popBackStack() })
            }

            composable(NoirZoneRoutes.MULTIPLAYER_CREATE) {
                MultiplayerLobbyScreen(
                    roomManager = container.roomManager,
                    coins = coins,
                    startInJoinMode = false,
                    onBack = { navController.popBackStack() },
                    onLaunchGame = navigateToMpGame,
                )
            }

            composable(NoirZoneRoutes.MULTIPLAYER_JOIN) {
                MultiplayerLobbyScreen(
                    roomManager = container.roomManager,
                    coins = coins,
                    startInJoinMode = true,
                    onBack = { navController.popBackStack() },
                    onLaunchGame = navigateToMpGame,
                )
            }

            composable(NoirZoneRoutes.SETTINGS) {
                val vm: SettingsViewModel = viewModel(
                    factory = simpleFactory {
                        SettingsViewModel(
                            settingsRepository = container.settingsRepository,
                            walletRepository = container.walletRepository,
                            hubRepository = container.hubRepository,
                            soundManager = container.soundManager,
                        )
                    },
                )
                SettingsScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onOpenTransactions = { hubViewModel.refresh(); navController.navigate(NoirZoneRoutes.TRANSACTIONS) },
                    onSelectTab = navigateToTab,
                )
            }

            composable(NoirZoneRoutes.STORE) { StoreScreen(viewModel = hubViewModel, onBack = { navController.popBackStack() }) }
            composable(NoirZoneRoutes.REWARDS) { RewardsScreen(viewModel = hubViewModel, onBack = { navController.popBackStack() }) }
            composable(NoirZoneRoutes.SPIN) { LuckySpinScreen(viewModel = hubViewModel, onBack = { navController.popBackStack() }) }
            composable(NoirZoneRoutes.EVENTS) { EventsAndRanksScreen(viewModel = hubViewModel, startOnRanks = false, onBack = { navController.popBackStack() }) }
            composable(NoirZoneRoutes.LEADERBOARD) { EventsAndRanksScreen(viewModel = hubViewModel, startOnRanks = true, onBack = { navController.popBackStack() }) }
            composable(NoirZoneRoutes.PROFILE) {
                ProfileScreen(
                    viewModel = hubViewModel,
                    onBack = { navController.popBackStack() },
                    onSelectTab = navigateToTab,
                )
            }
            composable(NoirZoneRoutes.TRANSACTIONS) { TransactionsScreen(viewModel = hubViewModel, onBack = { navController.popBackStack() }) }
        }
    }
}

private inline fun <reified VM : ViewModel> simpleFactory(
    crossinline creator: () -> VM,
): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return creator() as T
    }
}
