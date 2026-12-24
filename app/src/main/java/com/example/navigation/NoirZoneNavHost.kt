package com.example.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.core.di.AppContainer
import com.example.features.home.HomeScreen
import com.example.features.home.HomeViewModel
import com.example.features.ludo.ui.LudoGameScreen
import com.example.features.ludo.ui.LudoSetupScreen
import com.example.features.ludo.ui.LudoViewModel
import com.example.features.quiz.ui.QuizScreen
import com.example.features.quiz.ui.QuizViewModel
import com.example.features.settings.SettingsScreen
import com.example.features.settings.SettingsViewModel
import com.example.features.word.ui.WordPuzzleScreen
import com.example.features.word.ui.WordPuzzleViewModel

object NoirZoneRoutes {
    const val HOME = "home"
    const val LUDO_SETUP = "ludo_setup"
    const val LUDO_GAME = "ludo_game"
    const val QUIZ = "quiz"
    const val WORD = "word"
    const val WORD_DAILY = "word_daily"
    const val SETTINGS = "settings"
}

@Composable
fun NoirZoneNavHost(container: AppContainer) {
    val navController = rememberNavController()

    val ludoFactory = remember(container) {
        simpleFactory {
            LudoViewModel(
                repository = container.ludoRepository,
                walletRepository = container.walletRepository,
                soundManager = container.soundManager,
            )
        }
    }
    val ludoViewModel: LudoViewModel = viewModel(factory = ludoFactory)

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
            )
        }

        composable(NoirZoneRoutes.LUDO_SETUP) {
            LudoSetupScreen(
                viewModel = ludoViewModel,
                onBack = { navController.popBackStack() },
                onStartGame = { navController.navigate(NoirZoneRoutes.LUDO_GAME) },
            )
        }

        composable(NoirZoneRoutes.LUDO_GAME) {
            LudoGameScreen(
                viewModel = ludoViewModel,
                onBack = { navController.popBackStack() },
            )
        }

        composable(NoirZoneRoutes.QUIZ) {
            val vm: QuizViewModel = viewModel(
                factory = simpleFactory {
                    QuizViewModel(
                        repository = container.quizRepository,
                        walletRepository = container.walletRepository,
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
                        soundManager = container.soundManager,
                    )
                },
            )
            SettingsScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
            )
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
