package com.example.navigation

import androidx.compose.runtime.Composable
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
import com.example.features.quiz.ui.QuizScreen
import com.example.features.quiz.ui.QuizViewModel
import com.example.features.settings.SettingsScreen
import com.example.features.settings.SettingsViewModel
import com.example.features.word.ui.WordPuzzleScreen
import com.example.features.word.ui.WordPuzzleViewModel
import com.example.shared.model.AppSettings
import com.example.shared.model.PlayerStatsSnapshot

object NoirZoneRoutes {
    const val HOME = "home"
    const val LUDO_SETUP = "ludo_setup"
    const val LUDO_GAME = "ludo_game"
    const val QUIZ = "quiz"
    const val WORD = "word"
    const val WORD_DAILY = "word_daily"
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

    NavHost(
        navController = navController,
        startDestination = NoirZoneRoutes.HOME,
    ) {
        composable(NoirZoneRoutes.HOME) {
            val vm: HomeViewModel = viewModel(
                factory = simpleFactory {
                    HomeViewModel(
                        walletRepository = container.walletRepository,
                        ludoRepository = container.ludoRepository,
                        wordRepository = container.wordRepository,
                        settingsRepository = container.settingsRepository,
                    )
                },
            )
            HomeScreen(
                viewModel = vm,
                onOpenLudo = { navController.navigate(NoirZoneRoutes.LUDO_SETUP) },
                onResumeLudo = {
                    ludoViewModel.resumeSavedGame {
                        navController.navigate(NoirZoneRoutes.LUDO_GAME)
                    }
                },
                onOpenQuiz = { navController.navigate(NoirZoneRoutes.QUIZ) },
                onOpenWord = { navController.navigate(NoirZoneRoutes.WORD) },
                onOpenDailyWord = { navController.navigate(NoirZoneRoutes.WORD_DAILY) },
                onOpenSettings = { navController.navigate(NoirZoneRoutes.SETTINGS) },
                onOpenStore = { hubViewModel.refresh(); navController.navigate(NoirZoneRoutes.STORE) },
                onOpenRewards = { hubViewModel.refresh(); navController.navigate(NoirZoneRoutes.REWARDS) },
                onOpenSpin = { hubViewModel.refresh(); navController.navigate(NoirZoneRoutes.SPIN) },
                onOpenEvents = { hubViewModel.refresh(); navController.navigate(NoirZoneRoutes.EVENTS) },
                onOpenLeaderboard = { hubViewModel.refresh(); navController.navigate(NoirZoneRoutes.LEADERBOARD) },
                onOpenProfile = { hubViewModel.refresh(); navController.navigate(NoirZoneRoutes.PROFILE) },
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
            QuizScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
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
            WordPuzzleScreen(
                viewModel = vm,
                startInDaily = false,
                onBack = { navController.popBackStack() },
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
            WordPuzzleScreen(
                viewModel = vm,
                startInDaily = true,
                onBack = { navController.popBackStack() },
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
            )
        }

        composable(NoirZoneRoutes.STORE) {
            StoreScreen(viewModel = hubViewModel, onBack = { navController.popBackStack() })
        }

        composable(NoirZoneRoutes.REWARDS) {
            RewardsScreen(viewModel = hubViewModel, onBack = { navController.popBackStack() })
        }

        composable(NoirZoneRoutes.SPIN) {
            LuckySpinScreen(viewModel = hubViewModel, onBack = { navController.popBackStack() })
        }

        composable(NoirZoneRoutes.EVENTS) {
            EventsAndRanksScreen(viewModel = hubViewModel, startOnRanks = false, onBack = { navController.popBackStack() })
        }

        composable(NoirZoneRoutes.LEADERBOARD) {
            EventsAndRanksScreen(viewModel = hubViewModel, startOnRanks = true, onBack = { navController.popBackStack() })
        }

        composable(NoirZoneRoutes.PROFILE) {
            ProfileScreen(viewModel = hubViewModel, onBack = { navController.popBackStack() })
        }

        composable(NoirZoneRoutes.TRANSACTIONS) {
            TransactionsScreen(viewModel = hubViewModel, onBack = { navController.popBackStack() })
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
