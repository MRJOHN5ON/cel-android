package com.cel.bg

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.cel.bg.domain.ExportImageUseCase
import com.cel.bg.ml.RembgModel
import com.cel.bg.ui.EditorViewModel
import com.cel.bg.ui.navigation.CelRoutes
import com.cel.bg.ui.screens.AboutScreen
import com.cel.bg.ui.screens.HomeScreen
import com.cel.bg.ui.screens.ModelDownloadScreen
import com.cel.bg.ui.screens.OnboardingScreen
import com.cel.bg.ui.screens.ProcessingScreen
import com.cel.bg.ui.screens.ResultScreen
import com.cel.bg.ui.screens.SettingsScreen
import com.cel.bg.ui.theme.CelRadius
import com.cel.bg.ui.theme.CelTheme
import com.cel.bg.ui.theme.LocalCelSnackbar
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var exportImageUseCase: ExportImageUseCase

    private var openResultSignal by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (intent.getBooleanExtra(EXTRA_OPEN_RESULT, false)) {
            openResultSignal++
        }
        setContent {
            val editorViewModel: EditorViewModel = hiltViewModel()
            val uiState by editorViewModel.uiState.collectAsStateWithLifecycle()
            val settings by editorViewModel.settings.collectAsStateWithLifecycle()
            val navController = rememberNavController()
            var onboardingDone by remember { mutableStateOf(false) }
            val snackbarHostState = remember { SnackbarHostState() }

            val startDestination = when {
                settings.onboardingComplete || onboardingDone -> CelRoutes.HOME
                else -> CelRoutes.ONBOARDING
            }

            LaunchedEffect(openResultSignal) {
                if (openResultSignal == 0) return@LaunchedEffect
                editorViewModel.ensureResultLoaded()
                if (editorViewModel.uiState.value.result != null) {
                    editorViewModel.dismissCompleteNotification()
                    navController.navigate(CelRoutes.RESULT) {
                        popUpTo(CelRoutes.HOME) { inclusive = false }
                    }
                }
            }

            LaunchedEffect(uiState.result, uiState.isProcessing) {
                if (uiState.result != null && !uiState.isProcessing &&
                    navController.currentDestination?.route == CelRoutes.PROCESSING
                ) {
                    editorViewModel.dismissCompleteNotification()
                    navController.navigate(CelRoutes.RESULT) {
                        popUpTo(CelRoutes.PROCESSING) { inclusive = true }
                    }
                }
            }

            CelTheme(themeMode = settings.themeMode) {
                CompositionLocalProvider(LocalCelSnackbar provides snackbarHostState) {
                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        snackbarHost = {
                            SnackbarHost(hostState = snackbarHostState) { data ->
                                Snackbar(
                                    snackbarData = data,
                                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                                    shape = RoundedCornerShape(CelRadius.card),
                                )
                            }
                        },
                    ) { padding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(padding),
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = startDestination,
                                modifier = Modifier.fillMaxSize(),
                                enterTransition = {
                                    fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 5 }
                                },
                                exitTransition = { fadeOut(tween(160)) },
                                popEnterTransition = {
                                    fadeIn(tween(220)) + slideInHorizontally(tween(220)) { -it / 5 }
                                },
                                popExitTransition = {
                                    fadeOut(tween(160)) + slideOutHorizontally(tween(160)) { it / 5 }
                                },
                            ) {
                                composable(CelRoutes.ONBOARDING) {
                                    OnboardingScreen(
                                        onComplete = {
                                            editorViewModel.completeOnboarding()
                                            onboardingDone = true
                                            navController.navigate(CelRoutes.HOME) {
                                                popUpTo(CelRoutes.ONBOARDING) { inclusive = true }
                                            }
                                        },
                                    )
                                }
                                composable(CelRoutes.HOME) {
                                    HomeScreen(
                                        viewModel = editorViewModel,
                                        onNavigateSettings = { navController.navigate(CelRoutes.SETTINGS) },
                                        onNavigateDownload = { modelId ->
                                            navController.navigate(CelRoutes.modelDownload(modelId))
                                        },
                                        onNavigateProcessing = { navController.navigate(CelRoutes.PROCESSING) },
                                    )
                                }
                                composable(CelRoutes.PROCESSING) {
                                    ProcessingScreen(
                                        viewModel = editorViewModel,
                                        onBack = { navController.popBackStack() },
                                    )
                                }
                                composable(CelRoutes.RESULT) {
                                    ResultScreen(
                                        viewModel = editorViewModel,
                                        exportImageUseCase = exportImageUseCase,
                                        onBack = { navController.popBackStack(CelRoutes.HOME, false) },
                                        onNavigateProcessing = { navController.navigate(CelRoutes.PROCESSING) },
                                        onNavigateDownload = { modelId ->
                                            navController.navigate(CelRoutes.modelDownload(modelId))
                                        },
                                    )
                                }
                                composable(CelRoutes.SETTINGS) {
                                    SettingsScreen(
                                        onBack = { navController.popBackStack() },
                                        onNavigateAbout = { navController.navigate(CelRoutes.ABOUT) },
                                        onNavigateDownload = { modelId ->
                                            navController.navigate(CelRoutes.modelDownload(modelId))
                                        },
                                    )
                                }
                                composable(CelRoutes.ABOUT) {
                                    AboutScreen(onBack = { navController.popBackStack() })
                                }
                                composable(
                                    route = CelRoutes.MODEL_DOWNLOAD,
                                    arguments = listOf(navArgument("modelId") { type = NavType.StringType }),
                                ) { backStackEntry ->
                                    val modelId = backStackEntry.arguments?.getString("modelId") ?: RembgModel.DEFAULT.id
                                    ModelDownloadScreen(
                                        modelId = modelId,
                                        onComplete = { navController.popBackStack() },
                                        onBack = { navController.popBackStack() },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_RESULT, false)) {
            openResultSignal++
        }
    }

    companion object {
        const val EXTRA_OPEN_RESULT = "com.cel.bg.extra.OPEN_RESULT"
    }
}
