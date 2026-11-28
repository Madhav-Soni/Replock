package com.fitness.squatcounter

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import com.fitness.squatcounter.ui.theme.Rl
import com.fitness.squatcounter.ui.theme.ThemeStore
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.fitness.squatcounter.ui.AddBlockedAppsScreen
import com.fitness.squatcounter.ui.DailyAllowanceScreen
import com.fitness.squatcounter.ui.HistoryScreen
import com.fitness.squatcounter.ui.HistoryViewModel
import com.fitness.squatcounter.ui.ProfileScreen
import com.fitness.squatcounter.ui.SettingsScreen
import com.fitness.squatcounter.ui.SettingsViewModel
import com.fitness.squatcounter.ui.SplashScreen
import com.fitness.squatcounter.ui.SquatScreen
import com.fitness.squatcounter.ui.SquatViewModel
import com.fitness.squatcounter.ui.TodayScreen
import com.fitness.squatcounter.ui.TodayViewModel
import com.fitness.squatcounter.updater.AppUpdateManager
import com.fitness.squatcounter.updater.UpdateDialog
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** The screens: Today, History, a workout, Settings and its three sub-screens. */
private enum class AppScreen(val depth: Int) {
    HOME(0), HISTORY(0), SETTINGS(1), WORKOUT(1), ADD_APPS(2), ALLOWANCE(2), PROFILE(2)
}

/** Deeper screens slide in from the right, going back slides out; same-level tabs cross-fade. */
private fun screenTransition(from: AppScreen, to: AppScreen): ContentTransform {
    val ms = 320
    return when {
        to.depth > from.depth ->
            (slideInHorizontally(tween(ms, easing = FastOutSlowInEasing)) { it / 4 } +
                fadeIn(tween(ms))) togetherWith
                (slideOutHorizontally(tween(ms, easing = FastOutSlowInEasing)) { -it / 6 } +
                    fadeOut(tween(ms / 2)))
        to.depth < from.depth ->
            (slideInHorizontally(tween(ms, easing = FastOutSlowInEasing)) { -it / 6 } +
                fadeIn(tween(ms))) togetherWith
                (slideOutHorizontally(tween(ms, easing = FastOutSlowInEasing)) { it / 4 } +
                    fadeOut(tween(ms / 2)))
        else ->
            (fadeIn(tween(260, delayMillis = 60)) + scaleIn(tween(260, delayMillis = 60), 0.98f)) togetherWith
                (fadeOut(tween(160)) + scaleOut(tween(160), 0.98f))
    }
}

class MainActivity : ComponentActivity() {

    private val viewModel: SquatViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SquatViewModel(applicationContext) as T
            }
        }
    }

    private val settingsViewModel: SettingsViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SettingsViewModel(applicationContext) as T
            }
        }
    }

    private val todayViewModel: TodayViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return TodayViewModel(applicationContext) as T
            }
        }
    }

    private val historyViewModel: HistoryViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return HistoryViewModel(applicationContext) as T
            }
        }
    }

    private lateinit var updateManager: AppUpdateManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeStore.load(this)

        updateManager = AppUpdateManager(this)
        lifecycleScope.launch {
            updateManager.checkForUpdates()
        }

        // Keep the screen on only while a session is live (setup, countdown, active, paused).
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState
                    .map { it.keepScreenOn }
                    .distinctUntilChanged()
                    .collect { keepOn ->
                        if (keepOn) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        }
                    }
            }
        }

        setContent {
            val updateState by updateManager.updateState.collectAsState()
            var screenName by rememberSaveable { mutableStateOf(AppScreen.HOME.name) }
            val uiState by viewModel.uiState.collectAsState()

            // Splash for about a second. Today is composed underneath, so it is ready when the splash fades.
            var showSplash by rememberSaveable { mutableStateOf(true) }
            LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(1_200L)
                showSplash = false
            }

            // Phone Back: sub-screens go up one level. A workout handles Back itself.
            BackHandler(
                enabled = screenName != AppScreen.HOME.name && screenName != AppScreen.WORKOUT.name
            ) {
                screenName = when (AppScreen.valueOf(screenName)) {
                    AppScreen.ADD_APPS, AppScreen.ALLOWANCE, AppScreen.PROFILE -> AppScreen.SETTINGS.name
                    else -> AppScreen.HOME.name
                }
            }

            // Status/navigation bar icons follow the theme.
            SideEffect {
                val controls = WindowCompat.getInsetsController(window, window.decorView)
                controls.isAppearanceLightStatusBars = !Rl.isDark
                controls.isAppearanceLightNavigationBars = !Rl.isDark
                window.statusBarColor = Rl.Bg.toArgb()
                window.navigationBarColor = Rl.Bg.toArgb()
            }

            Box(modifier = Modifier.fillMaxSize().background(Rl.Bg)) {
            AnimatedContent(
                targetState = AppScreen.valueOf(screenName),
                transitionSpec = { screenTransition(initialState, targetState) },
                label = "screens"
            ) { screen ->
            when (screen) {
                AppScreen.HOME -> TodayScreen(
                    viewModel = todayViewModel,
                    onSelectExercise = { type ->
                        viewModel.selectExercise(type)
                        // Start from a clean slate: no leftover summary from an earlier session.
                        viewModel.resetCounter()
                        screenName = AppScreen.WORKOUT.name
                    },
                    onOpenSettings = { screenName = AppScreen.SETTINGS.name },
                    onManageApps = { screenName = AppScreen.SETTINGS.name },
                    onOpenHistory = { screenName = AppScreen.HISTORY.name }
                )

                AppScreen.HISTORY -> HistoryScreen(
                    viewModel = historyViewModel,
                    onOpenToday = { screenName = AppScreen.HOME.name },
                    onOpenSettings = { screenName = AppScreen.SETTINGS.name }
                )

                AppScreen.WORKOUT -> SquatScreen(
                    viewModel = viewModel,
                    onBack = { screenName = AppScreen.HOME.name }
                )

                AppScreen.SETTINGS -> SettingsScreen(
                    viewModel = settingsViewModel,
                    onBack = { screenName = AppScreen.HOME.name },
                    onAddApps = { screenName = AppScreen.ADD_APPS.name },
                    onAllowance = { screenName = AppScreen.ALLOWANCE.name },
                    onProfile = { screenName = AppScreen.PROFILE.name }
                )

                AppScreen.ADD_APPS -> AddBlockedAppsScreen(
                    viewModel = settingsViewModel,
                    onBack = { screenName = AppScreen.SETTINGS.name }
                )

                AppScreen.ALLOWANCE -> DailyAllowanceScreen(
                    viewModel = settingsViewModel,
                    onBack = { screenName = AppScreen.SETTINGS.name }
                )

                AppScreen.PROFILE -> ProfileScreen(
                    viewModel = settingsViewModel,
                    onBack = { screenName = AppScreen.SETTINGS.name }
                )
            }
            }

            AnimatedVisibility(
                visible = showSplash,
                exit = fadeOut(animationSpec = tween(durationMillis = 350))
            ) {
                SplashScreen()
            }
            }

            UpdateDialog(
                updateState = updateState,
                onUpdateClick = { updateInfo -> updateManager.startDownload(updateInfo) },
                onDismiss = { updateManager.dismissUpdate() }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        // The user may have just changed Accessibility settings.
        settingsViewModel.refresh()
    }

    override fun onPause() {
        super.onPause()
        // Backgrounded, screen off, or a call took over: end a live session as INTERRUPTED.
        viewModel.onAppInterrupted()
    }
}