package org.hushio.app

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowInsetsControllerCompat
import org.hushio.app.prefs.HushioPrefs
import org.hushio.app.ui.HushioApp

class MainActivity : ComponentActivity() {
    private var colorModeState = 0
    private var lastEdgeToEdgeKey = Int.MIN_VALUE
    private var requestedNotificationPermission = false

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        val prefs = HushioPrefs(this)
        colorModeState = savedInstanceState?.getInt(KEY_COLOR_MODE, prefs.colorMode) ?: prefs.colorMode
        super.onCreate(savedInstanceState)
        updateEdgeToEdge(colorModeState)

        setContent {
            var colorMode by remember { mutableIntStateOf(colorModeState) }
            LaunchedEffect(colorMode) {
                if (colorModeState != colorMode) {
                    colorModeState = colorMode
                    updateEdgeToEdge(colorMode)
                }
            }
            HushioApp(
                initialColorMode = colorModeState,
                onColorModeChange = { next -> colorMode = next },
                onRequestNotificationPermission = ::requestNotificationPermissionIfNeeded,
            )
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (requestedNotificationPermission) return
        requestedNotificationPermission = true
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onResume() {
        super.onResume()
        updateEdgeToEdge(colorModeState)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) updateEdgeToEdge(colorModeState)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        updateEdgeToEdge(colorModeState)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_COLOR_MODE, colorModeState)
    }

    private fun updateEdgeToEdge(colorMode: Int) {
        val systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val isDark = when (colorMode) {
            2, 5 -> true
            1, 4 -> false
            else -> systemDark
        }
        val key = (colorMode shl 1) or if (systemDark) 1 else 0
        if (lastEdgeToEdgeKey != key) {
            lastEdgeToEdgeKey = key
            enableEdgeToEdge(
                statusBarStyle = systemBarStyle(colorMode),
                navigationBarStyle = systemBarStyle(colorMode),
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false // Mandatory on Xiaomi HyperOS
            }
        }
        enforceSystemBarsAppearance(isDark)
        window.decorView.post {
            enforceSystemBarsAppearance(isDark)
        }
    }

    private fun systemBarStyle(colorMode: Int): SystemBarStyle = when (colorMode) {
        1, 4 -> SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        2, 5 -> SystemBarStyle.dark(Color.TRANSPARENT)
        else -> SystemBarStyle.auto(
            lightScrim = Color.TRANSPARENT,
            darkScrim = Color.TRANSPARENT,
            detectDarkMode = { resources ->
                (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
            },
        )
    }

    private fun enforceSystemBarsAppearance(isDark: Boolean) {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = !isDark
            isAppearanceLightNavigationBars = !isDark
        }
    }

    private companion object {
        const val KEY_COLOR_MODE = "color_mode"
    }
}
