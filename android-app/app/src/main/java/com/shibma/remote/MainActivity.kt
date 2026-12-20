package com.shibma.remote

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shibma.remote.core.model.AppearanceMode
import com.shibma.remote.ui.RemoteScreen
import com.shibma.remote.ui.RemoteViewModel
import com.shibma.remote.ui.theme.ShibmaRemoteTheme

class MainActivity : ComponentActivity() {
    private var currentHideNavBar: Boolean = true
    private var currentIsDark: Boolean = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        applySystemBars(currentHideNavBar, currentIsDark)

        setContent {
            val vm: RemoteViewModel = viewModel()
            val state by vm.uiState.collectAsState()
            val settings = state.settings

            val isDark = when (settings.appearanceMode) {
                AppearanceMode.SYSTEM -> isSystemInDarkTheme()
                AppearanceMode.DARK -> true
                AppearanceMode.LIGHT -> false
            }

            LaunchedEffect(settings.keepScreenOn) {
                if (settings.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            LaunchedEffect(settings.highRefreshRate120Fps) {
                applyPreferredRefreshRate(settings.highRefreshRate120Fps)
            }

            LaunchedEffect(settings.hideSystemNavBar, isDark) {
                currentHideNavBar = settings.hideSystemNavBar
                currentIsDark = isDark
                applySystemBars(settings.hideSystemNavBar, isDark)
            }

            ShibmaRemoteTheme(settings = settings) {
                RemoteScreen(viewModel = vm)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        window.decorView.post {
            applySystemBars(currentHideNavBar, currentIsDark)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            window.decorView.post {
                applySystemBars(currentHideNavBar, currentIsDark)
            }
        }
    }

    private fun applySystemBars(hideNavBar: Boolean, isDark: Boolean) {
        val decor = window.decorView
        val imeVisible = ViewCompat.getRootWindowInsets(decor)
            ?.isVisible(WindowInsetsCompat.Type.ime()) == true
        val controller = WindowCompat.getInsetsController(window, decor)
        controller.isAppearanceLightStatusBars = !isDark
        controller.isAppearanceLightNavigationBars = !isDark
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        if (hideNavBar && !imeVisible) {
            controller.hide(WindowInsetsCompat.Type.navigationBars())
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
                @Suppress("DEPRECATION")
                decor.systemUiVisibility = (
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        or (if (!isDark && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
                        } else 0)
                )
            }
        } else if (!hideNavBar) {
            controller.show(WindowInsetsCompat.Type.navigationBars())
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
                @Suppress("DEPRECATION")
                decor.systemUiVisibility = (
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        or (if (!isDark && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
                        } else 0)
                )
            }
        }
    }

    private fun applyPreferredRefreshRate(enableMaxRefresh: Boolean) {
        val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay
        } ?: return

        val attrs = window.attributes
        if (enableMaxRefresh) {
            val bestMode = display.supportedModes.maxByOrNull { it.refreshRate }
            if (bestMode != null) {
                attrs.preferredDisplayModeId = bestMode.modeId
                window.attributes = attrs
            }
        } else {
            attrs.preferredDisplayModeId = 0
            window.attributes = attrs
        }
    }
}
