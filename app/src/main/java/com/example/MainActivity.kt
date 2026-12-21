package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.luminance
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ThemeMode
import com.example.ui.components.rememberAdaptiveWallpaperIsLight
import com.example.ui.screens.LauncherRoot
import com.example.ui.theme.StillTheme
import com.example.viewmodel.LauncherViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()
    private var wallpaperChangedReceiver: BroadcastReceiver? = null
    private var windowAttachedSignal by mutableIntStateOf(0)
    private var hasWindowFocusState by mutableStateOf(true)
    private var wasNavBarVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIconPackApplyIntent(intent)
        registerWallpaperChangedReceiver()
        enableEdgeToEdge()
        installTaskbarAutoHideListener()
        hideSystemTaskbarAndNavBars()
        setContent {
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isDark = when (preferences.themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> systemDark
            }
            var isOnSettings by remember { mutableStateOf(false) }

            StillTheme(
                themeMode = preferences.themeMode,
                accentPalette = preferences.accentPalette,
                dynamicColorEnabled = preferences.dynamicColorEnabled,
                typographyPreset = preferences.typographyPreset
            ) {
                val wallpaperIsLight = rememberAdaptiveWallpaperIsLight(
                    style = preferences.wallpaperStyle,
                    customWallpaperUri = preferences.customWallpaperUri
                )
                val useLightStatusBars = if (isOnSettings) !isDark else wallpaperIsLight
                val useLightNavBars = if (isOnSettings) !isDark else wallpaperIsLight

                DisposableEffect(useLightStatusBars, useLightNavBars) {
                    enableEdgeToEdge(
                        statusBarStyle = if (useLightStatusBars) {
                            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.dark(Color.TRANSPARENT)
                        },
                        navigationBarStyle = if (useLightNavBars) {
                            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.dark(Color.TRANSPARENT)
                        }
                    )
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = useLightStatusBars
                        isAppearanceLightNavigationBars = useLightNavBars
                    }
                    hideSystemTaskbarAndNavBars()
                    onDispose {}
                }

                LauncherRoot(
                    viewModel = viewModel,
                    windowAttachedSignal = windowAttachedSignal,
                    hasWindowFocus = hasWindowFocusState,
                    onSettingsVisibilityChanged = { isOnSettings = it }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIconPackApplyIntent(intent)
        // Pressing the system Home button sends ACTION_MAIN + CATEGORY_HOME to our singleTask activity
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.notifyHomeButtonPressed()
        }
    }

    override fun onDestroy() {
        unregisterWallpaperChangedReceiver()
        super.onDestroy()
    }

    private fun registerWallpaperChangedReceiver() {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == ACTION_WALLPAPER_CHANGED) {
                    viewModel.onSystemWallpaperChanged()
                }
            }
        }
        wallpaperChangedReceiver = receiver
        val filter = IntentFilter(ACTION_WALLPAPER_CHANGED)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                registerReceiver(receiver, filter)
            }
        }
    }

    private fun unregisterWallpaperChangedReceiver() {
        wallpaperChangedReceiver?.let { receiver ->
            runCatching { unregisterReceiver(receiver) }
        }
        wallpaperChangedReceiver = null
    }

    private fun handleIconPackApplyIntent(incoming: Intent?) {
        val action = incoming?.action ?: return
        if (action !in ICON_PACK_APPLY_ACTIONS) return
        val packPackage = ICON_PACK_PACKAGE_EXTRAS
            .firstNotNullOfOrNull { key -> incoming.getStringExtra(key)?.trim()?.takeIf { it.isNotEmpty() } }
            ?: incoming.data?.schemeSpecificPart?.trim()?.takeIf { it.isNotEmpty() }
            ?: callingPackage?.takeIf { it.isNotBlank() && it != packageName }
            ?: referrer?.host?.takeIf { it.isNotBlank() && it != packageName }
        if (!packPackage.isNullOrBlank() && packPackage != packageName) {
            viewModel.applyExternalIconPackFromIntent(packPackage)
            val label = runCatching {
                val appInfo = packageManager.getApplicationInfo(packPackage, 0)
                packageManager.getApplicationLabel(appInfo).toString()
            }.getOrDefault(packPackage)
            Toast.makeText(this, "Applied icon pack: $label", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.onHostStart()
        hideSystemTaskbarAndNavBars()
    }

    override fun onResume() {
        super.onResume()
        hideSystemTaskbarAndNavBars()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        windowAttachedSignal++
        hideSystemTaskbarAndNavBars()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        hasWindowFocusState = hasFocus
        if (hasFocus) {
            hideSystemTaskbarAndNavBars()
        }
    }

    override fun onStop() {
        super.onStop()
        viewModel.onHostStop()
    }

    private fun installTaskbarAutoHideListener() {
        ViewCompat.setOnApplyWindowInsetsListener(window.decorView) { view, insets ->
            val navVisible = insets.isVisible(WindowInsetsCompat.Type.navigationBars())
            if (navVisible && !wasNavBarVisible && hasWindowFocusState) {
                view.post { hideSystemTaskbarAndNavBars() }
            }
            wasNavBarVisible = navVisible
            ViewCompat.onApplyWindowInsets(view, insets)
        }
    }

    private fun hideSystemTaskbarAndNavBars() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.navigationBars())
        }
    }

    companion object {
        private const val ACTION_WALLPAPER_CHANGED = "android.intent.action.WALLPAPER_CHANGED"

        private val ICON_PACK_APPLY_ACTIONS = setOf(
            "org.adw.launcher.SET_THEME",
            "com.anddoes.launcher.SET_THEME",
            "com.teslacoilsw.launcher.APPLY_ICON_THEME",
            "com.novalauncher.THEME",
            "app.lawnchair.APPLY_ICONS",
            "com.fede.launcher.THEME_ICONPACK",
            "com.gau.go.launcherex.theme",
            "com.dlto.atom.launcher.THEME",
            "com.sonymobile.home.ICON_PACK"
        )

        private val ICON_PACK_PACKAGE_EXTRAS = listOf(
            "com.teslacoilsw.launcher.extra.ICON_THEME_PACKAGE",
            "com.anddoes.launcher.THEME_PACKAGE_NAME",
            "org.adw.launcher.theme.NAME",
            "packageName",
            "packName",
            "icon_pack",
            "theme",
            "EXTRA_PACKAGE_NAME",
            Intent.EXTRA_PACKAGE_NAME
        )
    }
}
