package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.LockType
import com.example.security.EncryptionManager
import com.example.ui.navigation.MainContainerScreen
import com.example.ui.navigation.Screen
import com.example.ui.screens.AlbumDetailScreen
import com.example.ui.screens.LockScreen
import com.example.ui.screens.MediaViewerScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.RecycleBinScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SecuritySetupScreen
import com.example.ui.theme.MXPrivateGalleryTheme
import com.example.ui.viewmodel.VaultViewModel

class MainActivity : FragmentActivity() {
    private val viewModel: VaultViewModel by viewModels()
    private var lastBackgroundTime: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Security Feature: Block screenshots, screen recording, and hide content in Recent Apps
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        setContent {
            val settings by viewModel.securitySettings.collectAsState()
            val isUnlocked by viewModel.isAppUnlocked.collectAsState()

            // Handle background auto-lock on pause/resume
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_STOP -> {
                            if (!viewModel.isSharingIntent) {
                                lastBackgroundTime = System.currentTimeMillis()
                            }
                        }
                        Lifecycle.Event.ON_START -> {
                            if (viewModel.isSharingIntent) {
                                viewModel.isSharingIntent = false
                            } else if (lastBackgroundTime > 0L && settings.lockType != LockType.NONE) {
                                val elapsedSec = (System.currentTimeMillis() - lastBackgroundTime) / 1000
                                if (elapsedSec >= settings.autoLockTimeout.seconds) {
                                    viewModel.lockApp()
                                }
                            }
                        }
                        Lifecycle.Event.ON_DESTROY -> {
                            EncryptionManager.clearTempCache(applicationContext)
                        }
                        else -> {}
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            MXPrivateGalleryTheme(themeMode = settings.themeMode) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    VaultAppNavigation(
                        viewModel = viewModel,
                        settings = settings,
                        isUnlocked = isUnlocked
                    )
                }
            }
        }
    }
}

@Composable
fun VaultAppNavigation(
    viewModel: VaultViewModel,
    settings: com.example.data.model.SecuritySettings,
    isUnlocked: Boolean
) {
    val navController = rememberNavController()

    val startDestination = when {
        !settings.isOnboardingCompleted -> Screen.Onboarding.route
        settings.lockType == LockType.NONE -> Screen.SecuritySetup.route
        !isUnlocked -> Screen.LockScreen.route
        else -> Screen.MainContainer.route
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.Onboarding.route) {
            OnboardingScreen(
                onFinishOnboarding = {
                    viewModel.completeOnboarding()
                    if (settings.lockType == LockType.NONE) {
                        navController.navigate(Screen.SecuritySetup.route) {
                            popUpTo(Screen.Onboarding.route) { inclusive = true }
                        }
                    } else {
                        navController.navigate(Screen.LockScreen.route) {
                            popUpTo(Screen.Onboarding.route) { inclusive = true }
                        }
                    }
                }
            )
        }

        composable(Screen.SecuritySetup.route) {
            SecuritySetupScreen(
                onSetupComplete = { lockType, secret, biometricEnabled ->
                    viewModel.setupSecurityLock(lockType, secret, biometricEnabled)
                    navController.navigate(Screen.MainContainer.route) {
                        popUpTo(Screen.SecuritySetup.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.LockScreen.route) {
            LockScreen(
                securitySettings = settings,
                onVerifySecret = { secret -> viewModel.verifySecret(secret) },
                onUnlockSuccess = {
                    viewModel.unlockApp()
                    navController.navigate(Screen.MainContainer.route) {
                        popUpTo(Screen.LockScreen.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.MainContainer.route) {
            MainContainerScreen(
                viewModel = viewModel,
                onNavigateToMediaViewer = { id -> navController.navigate(Screen.MediaViewer.createRoute(id)) },
                onNavigateToSearch = { navController.navigate(Screen.Search.route) },
                onNavigateToSettings = { },
                onNavigateToFavorites = { },
                onNavigateToRecycleBin = { navController.navigate(Screen.RecycleBin.route) },
                onNavigateToAlbumDetail = { albumId -> navController.navigate(Screen.AlbumDetail.createRoute(albumId)) },
                onChangeLockClick = { navController.navigate(Screen.SecuritySetup.route) }
            )
        }

        composable(
            route = Screen.AlbumDetail.route,
            arguments = listOf(navArgument("albumId") { type = NavType.LongType })
        ) { backStackEntry ->
            val albumId = backStackEntry.arguments?.getLong("albumId") ?: 0L
            AlbumDetailScreen(
                albumId = albumId,
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToMediaViewer = { id -> navController.navigate(Screen.MediaViewer.createRoute(id)) }
            )
        }

        composable(
            route = Screen.MediaViewer.route,
            arguments = listOf(navArgument("mediaId") { type = NavType.LongType })
        ) { backStackEntry ->
            val mediaId = backStackEntry.arguments?.getLong("mediaId") ?: 0L
            MediaViewerScreen(
                mediaId = mediaId,
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Search.route) {
            SearchScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToMediaViewer = { id -> navController.navigate(Screen.MediaViewer.createRoute(id)) }
            )
        }

        composable(Screen.RecycleBin.route) {
            RecycleBinScreen(viewModel = viewModel)
        }
    }
}
