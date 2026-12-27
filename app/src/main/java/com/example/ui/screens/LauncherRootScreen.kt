package com.example.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.app.SearchManager
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.speech.RecognizerIntent
import android.util.Log
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.FeedConnectionPreference
import com.example.data.StillFeedBridgeClient
import com.example.data.SystemWidgetProviderItem
import com.example.data.toConnectionPreference
import com.example.model.BuiltInWidgetType
import com.example.model.DeviceLayoutProfile
import com.example.model.DrawerLayoutMode
import com.example.model.DrawerScrollDirection
import com.example.model.ExternalIconPackInfo
import com.example.model.GestureAction
import com.example.model.GestureBinding
import com.example.model.HomeFolderItem
import com.example.model.HomeFolderOpenStyle
import com.example.model.HomeWidgetItem
import com.example.model.IconPackDrawableEntry
import com.example.model.IconPackStyle
import com.example.model.LauncherAppInfo
import com.example.model.SearchBarMode
import com.example.model.ThemeMode
import com.example.ui.components.AppIconPopupMenu
import com.example.ui.components.BuiltInWidgetSettingsDialog
import com.example.ui.components.CustomizeTarget
import com.example.ui.components.EditAppIconDialog
import com.example.ui.components.HomeActionsSheet
import com.example.ui.components.HomeFolderOverlay
import com.example.ui.components.HomeFolderPopupMenu
import com.example.ui.components.LaunchOriginRecorder
import com.example.ui.components.LocalLaunchOriginRecorder
import com.example.ui.components.PageManagerSheet
import com.example.ui.components.ThemedAppIcon
import com.example.ui.components.WallpaperBackground
import com.example.ui.components.WallpaperStylePopupSheet
import com.example.ui.components.WidgetCustomizeSheet
import com.example.ui.components.WidgetPickerSheet
import com.example.ui.components.prewarmAppIconBitmaps
import com.example.ui.components.prewarmBlurredBackdropBitmap
import com.example.viewmodel.LauncherViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private const val ROUTE_LAUNCHER = "launcher"
private const val ROUTE_SETTINGS_BASE = "settings"
private const val ROUTE_SETTINGS_PATTERN = "settings?tab={tab}&scrollToTheme={scrollToTheme}&section={section}"

private fun com.example.model.FeedConnectionMode.effectiveConnectionPreference(): FeedConnectionPreference =
    when (this) {
        com.example.model.FeedConnectionMode.DIRECT_GOOGLE -> FeedConnectionPreference.DIRECT_GOOGLE
        com.example.model.FeedConnectionMode.COMPANION_BRIDGE -> FeedConnectionPreference.COMPANION_BRIDGE
        com.example.model.FeedConnectionMode.AUTO -> FeedConnectionPreference.AUTO
    }

private val SmoothPageScrollSpec = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 360f
)

private data class EdgeScrollRequest(
    val targetPage: Int,
    val snapFromPage: Int? = null,
    val seq: Int
)

private data class PendingSystemWidgetBind(
    val appWidgetId: Int,
    val provider: SystemWidgetProviderItem,
    val targetPageIndex: Int,
    val draftOverride: HomeWidgetItem? = null
)

private enum class AppContextMenuOrigin {
    HOME_GRID,
    DOCK,
    HOME_FOLDER,
    DRAWER
}

data class FeedOverlayUiState(
    val isBridgeBound: Boolean = false,
    val isDirectGoogleOverlayBound: Boolean = false,
    val isConnecting: Boolean = false,
    val isWindowAttached: Boolean = false,
    val isOverlayActive: Boolean = false,
    val lastOverlayStatus: Int = 0,
    val negotiatedDescriptor: String? = null,
    val diagnosticNote: String? = null
) {
    val isAnyConnected: Boolean get() = isBridgeBound || isDirectGoogleOverlayBound

    fun summaryLabel(): String = when {
        isOverlayActive && isDirectGoogleOverlayBound -> "Active · Direct Google App"
        isOverlayActive && isBridgeBound -> "Active · Companion Bridge"
        isOverlayActive -> "Active"
        !diagnosticNote.isNullOrBlank() -> diagnosticNote
        isConnecting -> "Connecting in background…"
        isDirectGoogleOverlayBound -> "Direct Google App bound · Attaching…"
        isBridgeBound -> "Companion Bridge bound · Attaching…"
        else -> "Standby"
    }
}

@Composable
fun LauncherRoot(
    viewModel: LauncherViewModel,
    windowAttachedSignal: Int = 0,
    hasWindowFocus: Boolean = true,
    onSettingsVisibilityChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val hostActivity = remember(context) { StillFeedBridgeClient.findActivity(context) }
    val navController = rememberNavController()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val preferencesLoaded by viewModel.preferencesLoaded.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val externalIconPacks by viewModel.externalIconPacks.collectAsStateWithLifecycle()
    val externalIconMap by viewModel.externalIconMap.collectAsStateWithLifecycle()
    val activeIconPackEntries by viewModel.activeIconPackEntries.collectAsStateWithLifecycle()
    val systemWidgets by viewModel.availableSystemWidgets.collectAsStateWithLifecycle()

    var homeReturnSignal by remember { mutableIntStateOf(0) }
    var resumeSignal by remember { mutableIntStateOf(0) }
    var isOnSettings by remember { mutableStateOf(false) }

    // Hoist the native Google Discover overlay bridge above NavHost so navigating to Settings
    // never tears down the live DrawerOverlayService session, and toggling Feed OFF -> ON updates
    // client_options in-place (official LauncherClient protocol) without unbinding the Activity.
    val feedBridge = remember { StillFeedBridgeClient.BridgeConnection() }
    var feedOverlayState by remember { mutableStateOf(FeedOverlayUiState()) }
    var overlayScrollCallback by remember { mutableStateOf<((Float) -> Unit)?>(null) }
    var hasInitializedFeedBind by remember { mutableStateOf(false) }
    var activeBoundPreference by remember { mutableStateOf<FeedConnectionPreference?>(null) }
    var wasOnSettings by remember { mutableStateOf(false) }

    fun syncFeedOverlayState() {
        feedOverlayState = FeedOverlayUiState(
            isBridgeBound = feedBridge.isServiceConnected && feedBridge.isBridgeApkBound,
            isDirectGoogleOverlayBound = feedBridge.isServiceConnected && feedBridge.isDirectGoogleOverlayBound,
            isConnecting = feedBridge.isConnecting,
            isWindowAttached = feedBridge.isWindowAttached,
            isOverlayActive = feedBridge.isOverlayAvailable,
            lastOverlayStatus = feedBridge.lastKnownStatus,
            negotiatedDescriptor = feedBridge.negotiatedDescriptor,
            diagnosticNote = feedBridge.diagnosticNote
        )
    }

    fun bindFeedBridge(
        preference: FeedConnectionPreference = preferences.feedConnectionMode.effectiveConnectionPreference()
    ) {
        if (hostActivity?.isFinishing == true || hostActivity?.isDestroyed == true) {
            return
        }
        activeBoundPreference = preference
        hasInitializedFeedBind = true
        feedBridge.bind(
            context = context,
            activity = hostActivity,
            preference = preference,
            onOverlayScroll = { progress -> overlayScrollCallback?.invoke(progress) }
        ) { _, _ ->
            syncFeedOverlayState()
        }
        syncFeedOverlayState()
    }

    // Single authoritative synchronous trigger for startup bind, OFF -> ON in-place toggle,
    // and fallback mode switches. Waits for DataStore's first emission so persisted mode/toggle
    // never triggers a frame-0 bind followed by an immediate tear-down 10ms later.
    DisposableEffect(
        context,
        preferencesLoaded,
        preferences.feedPluginEnabled,
        preferences.feedConnectionMode
    ) {
        if (!preferencesLoaded) {
            return@DisposableEffect onDispose {}
        }
        val desiredPref = preferences.feedConnectionMode.effectiveConnectionPreference()
        if (preferences.feedPluginEnabled) {
            if (feedBridge.isServiceConnected && activeBoundPreference == desiredPref) {
                feedBridge.setFeedEnabled(enabled = true, activity = hostActivity)
                syncFeedOverlayState()
            } else {
                bindFeedBridge(desiredPref)
            }
        } else {
            if (feedBridge.isServiceConnected) {
                feedBridge.setFeedEnabled(enabled = false, activity = hostActivity)
                syncFeedOverlayState()
            } else if (feedBridge.isConnecting) {
                feedBridge.unbind(context, isChangingConfigurations = false)
                activeBoundPreference = null
                syncFeedOverlayState()
            }
        }
        onDispose {
            // Keep Binder session alive across toggle/mode changes; final teardown runs below
            // only when LauncherRoot leaves composition (Activity destroy).
        }
    }

    // Manual Reconnect trigger from Settings or the fallback card.
    LaunchedEffect(viewModel) {
        viewModel.feedReconnectEvent.collect {
            if (preferences.feedPluginEnabled) {
                bindFeedBridge(preferences.feedConnectionMode.effectiveConnectionPreference())
            }
        }
    }

    // Auto-retry binding if feed is enabled but not connected/connecting on initial start
    LaunchedEffect(preferences.feedPluginEnabled, preferences.feedConnectionMode, preferencesLoaded) {
        if (preferencesLoaded && preferences.feedPluginEnabled) {
            delay(1500L)
            if (preferences.feedPluginEnabled && !feedBridge.isServiceConnected && !feedBridge.isConnecting) {
                bindFeedBridge(preferences.feedConnectionMode.effectiveConnectionPreference())
            }
        }
    }

    // Tear down the Binder session synchronously on Activity ON_DESTROY (before ActivityThread
    // checks for leaked ServiceConnections) as well as when LauncherRoot leaves composition.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_DESTROY) {
                val isChangingConfig = hostActivity?.isChangingConfigurations == true
                feedBridge.unbind(context, isChangingConfigurations = isChangingConfig)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            val isChangingConfig = hostActivity?.isChangingConfigurations == true
            feedBridge.unbind(context, isChangingConfigurations = isChangingConfig)
        }
    }

    var lastAttachedWindowSignal by remember { mutableIntStateOf(windowAttachedSignal) }

    // Push 100% opaque theme color hints to Google Discover overlay whenever theme changes or connects
    val systemDarkTheme = isSystemInDarkTheme()
    val effectiveIsDarkTheme = when (preferences.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDarkTheme
    }
    val feedBgColorArgb = MaterialTheme.colorScheme.background.copy(alpha = 1f).toArgb()
    val feedSecondaryColorArgb = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 1f).toArgb()

    LaunchedEffect(
        effectiveIsDarkTheme,
        feedBgColorArgb,
        feedSecondaryColorArgb,
        preferences.feedPluginEnabled,
        feedOverlayState.isAnyConnected
    ) {
        feedBridge.updateThemeHints(
            isDarkTheme = effectiveIsDarkTheme,
            backgroundColorHint = feedBgColorArgb,
            secondaryBackgroundColorHint = feedSecondaryColorArgb,
            activity = if (preferences.feedPluginEnabled) hostActivity else null
        )
    }

    // Re-attach window when MainActivity finishes attaching its window (onAttachedToWindow)
    // or if the service connected before the window was attached.
    LaunchedEffect(windowAttachedSignal, preferences.feedPluginEnabled, feedOverlayState.isAnyConnected) {
        if (preferences.feedPluginEnabled &&
            feedOverlayState.isAnyConnected &&
            hostActivity != null
        ) {
            val signalChanged = windowAttachedSignal > 0 && windowAttachedSignal != lastAttachedWindowSignal
            if (signalChanged || !feedBridge.isWindowAttached) {
                lastAttachedWindowSignal = windowAttachedSignal
                feedBridge.attachWindow(hostActivity, forceReattach = true)
                syncFeedOverlayState()
            }
        }
    }

    // When returning from Settings back to Home, re-attach and resume the overlay cleanly.
    LaunchedEffect(isOnSettings) {
        if (wasOnSettings && !isOnSettings && preferences.feedPluginEnabled) {
            if (feedBridge.isServiceConnected) {
                hostActivity?.let { activity ->
                    feedBridge.attachWindow(activity, forceReattach = true)
                }
                feedBridge.onResume()
                syncFeedOverlayState()
            } else if (hasInitializedFeedBind && !feedBridge.isConnecting) {
                bindFeedBridge(preferences.feedConnectionMode.effectiveConnectionPreference())
            }
        }
        wasOnSettings = isOnSettings
    }

    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        if (preferences.feedPluginEnabled && feedBridge.isServiceConnected) {
            feedBridge.onStart()
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        resumeSignal++
        viewModel.refreshExternalIconPacks()
        if (preferences.feedPluginEnabled) {
            if (feedBridge.isServiceConnected) {
                if (!feedBridge.isWindowAttached || (!feedBridge.isOverlayAvailable && !feedBridge.isConnecting)) {
                    hostActivity?.let { feedBridge.attachWindow(it, forceReattach = true) }
                }
                feedBridge.onResume()
                syncFeedOverlayState()
            } else if (hasInitializedFeedBind && !feedBridge.isConnecting) {
                bindFeedBridge(preferences.feedConnectionMode.effectiveConnectionPreference())
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        if (preferences.feedPluginEnabled && feedBridge.isServiceConnected) {
            feedBridge.onPause()
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (preferences.feedPluginEnabled && feedBridge.isServiceConnected) {
            feedBridge.onStop()
        }
    }

    // Home button always returns from Still Settings to the default Home page
    LaunchedEffect(viewModel) {
        viewModel.homePressedEvent.collect {
            if (navController.currentDestination?.route != ROUTE_LAUNCHER) {
                navController.popBackStack(ROUTE_LAUNCHER, inclusive = false)
            }
            homeReturnSignal++
        }
    }

    fun navigateToSettings(
        initialTab: SettingsTab? = null,
        scrollToTheme: Boolean = false,
        sectionKey: String? = null
    ) {
        val currentRoute = navController.currentDestination?.route
        if (currentRoute != ROUTE_SETTINGS_PATTERN) {
            val tabParam = initialTab?.name ?: "REMEMBER"
            val sectionParam = sectionKey.orEmpty()
            navController.navigate("$ROUTE_SETTINGS_BASE?tab=$tabParam&scrollToTheme=$scrollToTheme&section=$sectionParam")
        }
    }

    var hasSyncedInitialLayoutProfile by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val detectedLayoutProfile = if (maxWidth >= 600.dp) {
            DeviceLayoutProfile.TABLET
        } else {
            DeviceLayoutProfile.PHONE
        }

        LaunchedEffect(preferencesLoaded, detectedLayoutProfile) {
            if (!preferencesLoaded) return@LaunchedEffect
            if (!hasSyncedInitialLayoutProfile) {
                hasSyncedInitialLayoutProfile = true
                viewModel.onDetectedLayoutProfile(detectedLayoutProfile)
                return@LaunchedEffect
            }
            delay(120L)
            viewModel.onDetectedLayoutProfile(detectedLayoutProfile)
        }

        NavHost(
            navController = navController,
            startDestination = ROUTE_LAUNCHER,
            enterTransition = {
                fadeIn(animationSpec = tween(200)) + scaleIn(initialScale = 0.94f, animationSpec = tween(220))
            },
        exitTransition = {
            fadeOut(animationSpec = tween(160)) + scaleOut(targetScale = 0.97f, animationSpec = tween(180))
        },
        popEnterTransition = {
            fadeIn(animationSpec = tween(180)) + scaleIn(initialScale = 0.96f, animationSpec = tween(200))
        },
        popExitTransition = {
            fadeOut(animationSpec = tween(160)) + scaleOut(targetScale = 0.94f, animationSpec = tween(180))
        }
    ) {
        composable(ROUTE_LAUNCHER) {
            LaunchedEffect(Unit) {
                isOnSettings = false
                onSettingsVisibilityChanged(false)
            }
            LauncherPagerHome(
                viewModel = viewModel,
                preferences = preferences,
                preferencesLoaded = preferencesLoaded,
                installedApps = installedApps,
                externalIconPacks = externalIconPacks,
                externalIconMap = externalIconMap,
                activeIconPackEntries = activeIconPackEntries,
                systemWidgets = systemWidgets,
                homeReturnSignal = homeReturnSignal,
                hasWindowFocus = hasWindowFocus,
                resumeSignal = resumeSignal,
                feedBridge = feedBridge,
                feedOverlayState = feedOverlayState,
                onRegisterOverlayScrollCallback = { callback ->
                    overlayScrollCallback = callback
                },
                onReconnectFeed = {
                    bindFeedBridge(preferences.feedConnectionMode.effectiveConnectionPreference())
                },
                onSyncFeedOverlayState = {
                    syncFeedOverlayState()
                },
                onOpenNativeFeedOverlay = {
                    if (feedBridge.isServiceConnected && feedBridge.isOverlayAvailable) {
                        hostActivity?.let {
                            if (!feedBridge.isWindowAttached) {
                                feedBridge.attachWindow(it, forceReattach = true)
                                syncFeedOverlayState()
                            }
                        }
                        feedBridge.onResume()
                        feedBridge.openOverlay(flags = 1)
                    } else {
                        if (!feedBridge.isServiceConnected && !feedBridge.isConnecting) {
                            bindFeedBridge(preferences.feedConnectionMode.effectiveConnectionPreference())
                        }
                        StillFeedBridgeClient.openGoogleApp(context)
                    }
                },
                onOpenSettings = { tab -> navigateToSettings(tab) },
                onOpenSettingsSection = { tab, sectionKey ->
                    navigateToSettings(initialTab = tab, sectionKey = sectionKey)
                },
                onOpenAppearanceTheme = { navigateToSettings(SettingsTab.APPEARANCE, scrollToTheme = true) }
            )
        }
        composable(
            route = ROUTE_SETTINGS_PATTERN,
            arguments = listOf(
                navArgument("tab") {
                    type = NavType.StringType
                    defaultValue = "REMEMBER"
                },
                navArgument("scrollToTheme") {
                    type = NavType.BoolType
                    defaultValue = false
                },
                navArgument("section") {
                    type = NavType.StringType
                    defaultValue = ""
                }
            )
        ) { backStackEntry ->
            LaunchedEffect(Unit) {
                isOnSettings = true
                onSettingsVisibilityChanged(true)
            }
            val tabArg = backStackEntry.arguments?.getString("tab")
            val initialTab = SettingsTab.entries.firstOrNull { it.name == tabArg }
            val scrollToTheme = backStackEntry.arguments?.getBoolean("scrollToTheme") == true
            val initialSectionKey = backStackEntry.arguments?.getString("section")?.takeIf { it.isNotBlank() }
            SettingsScreen(
                preferences = preferences,
                installedApps = installedApps,
                externalIconPacks = externalIconPacks,
                externalIconMap = externalIconMap,
                viewModel = viewModel,
                initialTab = initialTab,
                scrollToTheme = scrollToTheme,
                initialSectionKey = initialSectionKey,
                feedStatusSummary = feedOverlayState.summaryLabel(),
                onNavigateBack = { navController.popBackStack() }
            )
        }
        }
    }
}

@Composable
private fun LauncherPagerHome(
    viewModel: LauncherViewModel,
    preferences: com.example.model.LauncherPreferences,
    preferencesLoaded: Boolean = true,
    installedApps: List<LauncherAppInfo>,
    externalIconPacks: List<ExternalIconPackInfo>,
    externalIconMap: Map<String, android.graphics.drawable.Drawable>,
    activeIconPackEntries: List<IconPackDrawableEntry>,
    systemWidgets: List<SystemWidgetProviderItem>,
    homeReturnSignal: Int,
    hasWindowFocus: Boolean = true,
    resumeSignal: Int = 0,
    feedBridge: StillFeedBridgeClient.BridgeConnection,
    feedOverlayState: FeedOverlayUiState,
    onRegisterOverlayScrollCallback: (((Float) -> Unit)?) -> Unit,
    onReconnectFeed: () -> Unit,
    onSyncFeedOverlayState: () -> Unit = {},
    onOpenNativeFeedOverlay: () -> Boolean,
    onOpenSettings: (SettingsTab?) -> Unit,
    onOpenSettingsSection: (SettingsTab, String) -> Unit = { tab, _ -> onOpenSettings(tab) },
    onOpenAppearanceTheme: () -> Unit = { onOpenSettings(SettingsTab.APPEARANCE) }
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current

    val appsByKey = remember(installedApps) {
        installedApps.associateBy { it.key.serialized() }
    }

    val drawerProgressState = remember { mutableFloatStateOf(0f) } // 0 = closed, 1 = open
    var isDrawerDragInProgress by remember { mutableStateOf(false) }
    var isDrawerAnimating by remember { mutableStateOf(false) }
    var drawerAnimJob by remember { mutableStateOf<Job?>(null) }
    var latestDrawerContainerHeightPx by remember { mutableFloatStateOf(1000f) }
    var latestDrawerDragDistancePx by remember { mutableFloatStateOf(300f) }
    val drawerListState = rememberLazyListState()
    val drawerGridState = rememberLazyGridState()
    val drawerFolderGridState = rememberLazyGridState()
    var drawerHorizontalPage by rememberSaveable { mutableIntStateOf(0) }
    var drawerActiveFolderId by rememberSaveable { mutableStateOf<String?>(null) }
    val drawerPageListState = rememberLazyListState()
    val drawerPageGridState = rememberLazyGridState()
    val drawerPageFolderGridState = rememberLazyGridState()
    var drawerPageHorizontalPage by rememberSaveable { mutableIntStateOf(0) }
    var drawerPageActiveFolderId by rememberSaveable { mutableStateOf<String?>(null) }

    var showQuickSearch by remember { mutableStateOf(false) }
    var showGoogleSearchPopup by remember { mutableStateOf(false) }
    var showInstallGoogleAppDialog by remember { mutableStateOf(false) }
    var showHideSearchBarPrompt by remember { mutableStateOf(false) }
    var showHomeActions by remember { mutableStateOf(false) }
    var showPageManager by remember { mutableStateOf(false) }
    var showWallpaperStylePopup by remember { mutableStateOf(false) }
    var showWidgetPicker by remember { mutableStateOf(false) }
    var customizeTarget by remember { mutableStateOf<CustomizeTarget?>(null) }
    var flashlightOn by remember { mutableStateOf(false) }
    var contextMenuApp by remember { mutableStateOf<LauncherAppInfo?>(null) }
    var contextMenuAnchor by remember { mutableStateOf(Offset.Zero) }
    var contextMenuFolderId by remember { mutableStateOf<String?>(null) }
    var contextMenuOrigin by remember { mutableStateOf(AppContextMenuOrigin.HOME_GRID) }
    var contextMenuPageIndex by remember { mutableIntStateOf(0) }
    var contextMenuIconBounds by remember { mutableStateOf<Rect?>(null) }
    var activeHomeFolderId by remember { mutableStateOf<String?>(null) }
    var lastOpenedHomeFolder by remember { mutableStateOf<HomeFolderItem?>(null) }
    var folderPopupTarget by remember { mutableStateOf<Pair<HomeFolderItem, Offset>?>(null) }
    var editAppTarget by remember { mutableStateOf<LauncherAppInfo?>(null) }
    var editAppAnchor by remember { mutableStateOf(Offset.Zero) }
    var anyWidgetEditing by remember { mutableStateOf(false) }
    var builtInSettingsWidgetId by remember { mutableStateOf<String?>(null) }
    var pendingBindWidget by remember { mutableStateOf<PendingSystemWidgetBind?>(null) }
    var pendingConfigureWidget by remember { mutableStateOf<PendingSystemWidgetBind?>(null) }
    var draggingApp by remember { mutableStateOf<LauncherAppInfo?>(null) }
    var draggingFolder by remember { mutableStateOf<HomeFolderItem?>(null) }
    var draggingDrawerCategory by remember { mutableStateOf<DrawerCategoryFolder?>(null) }
    var draggingWidget by remember { mutableStateOf<HomeWidgetItem?>(null) }
    var hoveredWidgetDropCell by remember { mutableStateOf<Triple<Int, Int, Int>?>(null) }
    val widgetGridMetricsMap = remember { HashMap<Int, HomeWidgetGridMetrics>() }
    val homeSlotBoundsMap = remember { HashMap<Int, HashMap<HomeDropTarget, Rect>>() }
    var draggingFromDrawer by remember { mutableStateOf(false) }
    var draggingFromDock by remember { mutableStateOf(false) }
    var draggingSourceHomePageIndex by remember { mutableStateOf<Int?>(null) }
    var draggingFromHomeFolderId by remember { mutableStateOf<String?>(null) }
    var dragPositionInRoot by remember { mutableStateOf(Offset.Zero) }
    var hoveredDropTarget by remember { mutableStateOf<HomeDropTarget?>(null) }
    var trashZoneBounds by remember { mutableStateOf<Rect?>(null) }
    var dockContainerBounds by remember { mutableStateOf<Rect?>(null) }
    val dockSlotBoundsMap = remember { mutableStateMapOf<HomeDropTarget.DockSlot, Rect>() }
    var bottomBarHeightPx by remember { mutableIntStateOf(0) }
    var activeHomePageIndex by remember { mutableIntStateOf(preferences.safeDefaultHomePageIndex) }
    val launchOriginRecorder = remember { LaunchOriginRecorder() }

    fun clearContextMenu() {
        contextMenuApp = null
        contextMenuFolderId = null
        contextMenuIconBounds = null
    }

    fun removeAppFromContextMenu(
        app: LauncherAppInfo,
        origin: AppContextMenuOrigin,
        pageIndex: Int,
        folderId: String?
    ) {
        when (origin) {
            AppContextMenuOrigin.HOME_GRID -> viewModel.removeAppFromHomePage(app.key, pageIndex)
            AppContextMenuOrigin.DOCK -> {
                if (app.key.serialized() in preferences.dockKeys) {
                    viewModel.togglePinToDock(app.key)
                }
            }
            AppContextMenuOrigin.HOME_FOLDER -> {
                val targetFolderId = folderId ?: return
                viewModel.removeAppFromHomeFolder(
                    folderId = targetFolderId,
                    appKey = app.key,
                    placeOnHomePageIndex = null
                )
            }
            AppContextMenuOrigin.DRAWER -> Unit
        }
        clearContextMenu()
    }

    fun launchAppWithAnimation(app: LauncherAppInfo) {
        val (sourceView, sourceBounds) = launchOriginRecorder.consume()
        viewModel.launchApp(
            app = app,
            sourceView = sourceView,
            sourceBounds = sourceBounds,
            onOpenSettings = { onOpenSettings(null) }
        )
    }

    val configureWidgetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val pending = pendingConfigureWidget
        pendingConfigureWidget = null
        if (pending != null) {
            if (result.resultCode == Activity.RESULT_OK) {
                viewModel.addSystemWidget(
                    appWidgetId = pending.appWidgetId,
                    provider = pending.provider,
                    pageIndex = pending.targetPageIndex,
                    draftOverride = pending.draftOverride
                )
            } else {
                viewModel.widgetController.setPendingBindWidgetId(null)
                viewModel.widgetController.deleteWidgetId(pending.appWidgetId)
            }
        }
    }

    fun configureOrPlaceBoundSystemWidget(pending: PendingSystemWidgetBind) {
        val configureComponent = pending.provider.providerInfo.configure
        if (configureComponent != null) {
            pendingConfigureWidget = pending
            val configureIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                component = configureComponent
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pending.appWidgetId)
            }
            val launched = runCatching {
                configureWidgetLauncher.launch(configureIntent)
            }.isSuccess
            if (!launched) {
                pendingConfigureWidget = null
                viewModel.addSystemWidget(
                    appWidgetId = pending.appWidgetId,
                    provider = pending.provider,
                    pageIndex = pending.targetPageIndex,
                    draftOverride = pending.draftOverride
                )
            }
        } else {
            viewModel.addSystemWidget(
                appWidgetId = pending.appWidgetId,
                provider = pending.provider,
                pageIndex = pending.targetPageIndex,
                draftOverride = pending.draftOverride
            )
        }
    }

    val bindWidgetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val pending = pendingBindWidget
        pendingBindWidget = null
        if (pending != null) {
            if (result.resultCode == Activity.RESULT_OK) {
                configureOrPlaceBoundSystemWidget(pending)
            } else {
                viewModel.widgetController.setPendingBindWidgetId(null)
                viewModel.widgetController.deleteWidgetId(pending.appWidgetId)
            }
        }
    }

    fun requestAddSystemWidget(
        provider: SystemWidgetProviderItem,
        targetPageIndex: Int,
        draftOverride: HomeWidgetItem? = null
    ) {
        val widgetId = viewModel.widgetController.allocateWidgetId() ?: return
        viewModel.widgetController.setPendingBindWidgetId(widgetId)
        val bound = viewModel.widgetController.bindIfAllowed(widgetId, provider.providerInfo)
        val pending = PendingSystemWidgetBind(widgetId, provider, targetPageIndex, draftOverride)
        if (bound) {
            configureOrPlaceBoundSystemWidget(pending)
        } else {
            pendingBindWidget = pending
            val intent = viewModel.widgetController.createBindIntent(widgetId, provider.providerInfo)
            runCatching { bindWidgetLauncher.launch(intent) }.onFailure {
                pendingBindWidget = null
                viewModel.widgetController.setPendingBindWidgetId(null)
                viewModel.widgetController.deleteWidgetId(widgetId)
            }
        }
    }

    fun currentDrawerProgress(): Float = drawerProgressState.floatValue

    fun snapDrawerProgress(target: Float) {
        val clamped = target.coerceIn(0f, 1f)
        if (!isDrawerDragInProgress) {
            drawerAnimJob?.cancel()
            drawerAnimJob = null
            isDrawerAnimating = false
            isDrawerDragInProgress = true
        }
        drawerProgressState.floatValue = clamped
    }

    fun snapDrawerClosedImmediately() {
        isDrawerDragInProgress = false
        isDrawerAnimating = false
        drawerAnimJob?.cancel()
        drawerAnimJob = null
        drawerProgressState.floatValue = 0f
    }

    fun openDrawerWithVelocity(initialVelocityPxPerSec: Float) {
        val startProgress = currentDrawerProgress().coerceIn(0f, 1f)
        isDrawerDragInProgress = false
        drawerAnimJob?.cancel()
        val distancePx = latestDrawerDragDistancePx.coerceIn(120f, 520f)
        val initialVelocity = if (initialVelocityPxPerSec < 0f) {
            (-initialVelocityPxPerSec / distancePx).coerceIn(0f, 12f)
        } else {
            0f
        }
        if (startProgress >= 0.999f) {
            drawerProgressState.floatValue = 1f
            isDrawerAnimating = false
            drawerAnimJob = null
            return
        }
        isDrawerAnimating = true
        drawerAnimJob = coroutineScope.launch {
            try {
                animate(
                    initialValue = startProgress,
                    targetValue = 1f,
                    initialVelocity = initialVelocity,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = 460f,
                        visibilityThreshold = 0.001f
                    )
                ) { value, _ ->
                    drawerProgressState.floatValue = value.coerceIn(0f, 1f)
                }
                drawerProgressState.floatValue = 1f
            } finally {
                isDrawerAnimating = false
            }
        }
    }

    fun openDrawer() = openDrawerWithVelocity(0f)

    fun closeDrawerWithVelocity(initialVelocityPxPerSec: Float) {
        val startProgress = currentDrawerProgress().coerceIn(0f, 1f)
        isDrawerDragInProgress = false
        drawerAnimJob?.cancel()
        val distancePx = (latestDrawerContainerHeightPx * 0.28f).coerceIn(160f, 520f)
        val initialVelocity = if (initialVelocityPxPerSec > 0f) {
            (-initialVelocityPxPerSec / distancePx).coerceIn(-12f, 0f)
        } else {
            0f
        }
        isDrawerAnimating = true
        drawerAnimJob = coroutineScope.launch {
            try {
                if (startProgress > 0.001f) {
                    animate(
                        initialValue = startProgress,
                        targetValue = 0f,
                        initialVelocity = initialVelocity,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = 480f,
                            visibilityThreshold = 0.001f
                        )
                    ) { value, _ ->
                        drawerProgressState.floatValue = value.coerceIn(0f, 1f)
                    }
                }
                drawerProgressState.floatValue = 0f
                if (!preferences.drawerRememberPosition) {
                    drawerListState.scrollToItem(0)
                    drawerGridState.scrollToItem(0)
                    drawerHorizontalPage = 0
                    drawerActiveFolderId = null
                }
            } finally {
                isDrawerAnimating = false
            }
        }
    }

    fun closeDrawer() = closeDrawerWithVelocity(0f)

    LaunchedEffect(preferences.homeLayoutLocked) {
        if (preferences.homeLayoutLocked) {
            showPageManager = false
            showHomeActions = false
            showWidgetPicker = false
            showWallpaperStylePopup = false
            folderPopupTarget = null
            customizeTarget = null
            builtInSettingsWidgetId = null
            anyWidgetEditing = false
            if (contextMenuApp != null && contextMenuOrigin != AppContextMenuOrigin.DRAWER) {
                clearContextMenu()
            }
            if (draggingApp != null || draggingFolder != null || draggingDrawerCategory != null || draggingWidget != null) {
                draggingApp = null
                draggingFolder = null
                draggingDrawerCategory = null
                draggingWidget = null
                hoveredWidgetDropCell = null
                draggingFromDrawer = false
                draggingFromDock = false
                draggingSourceHomePageIndex = null
                draggingFromHomeFolderId = null
                hoveredDropTarget = null
                trashZoneBounds = null
                snapDrawerClosedImmediately()
            }
        }
    }

    // Failsafe settlement: guarantees the App Drawer never stays stranded partway open
    LaunchedEffect(
        isDrawerDragInProgress,
        isDrawerAnimating,
        draggingApp,
        draggingFolder,
        draggingDrawerCategory,
        draggingWidget
    ) {
        val draggingItem = draggingApp != null || draggingFolder != null || draggingDrawerCategory != null || draggingWidget != null
        if (!isDrawerDragInProgress && !isDrawerAnimating && drawerAnimJob?.isActive != true && !draggingItem) {
            val v = currentDrawerProgress()
            if (v > 0.005f && v < 0.995f) {
                delay(180L)
                val latestDragging = draggingApp != null || draggingFolder != null || draggingDrawerCategory != null || draggingWidget != null
                val latestV = currentDrawerProgress()
                if (!isDrawerDragInProgress && !isDrawerAnimating && drawerAnimJob?.isActive != true && !latestDragging && latestV > 0.005f && latestV < 0.995f) {
                    if (latestV >= 0.25f) openDrawer() else closeDrawer()
                }
            }
        }
    }

    val homePages = preferences.effectiveHomePages
    val hasFeedPage = preferences.feedPluginEnabled
    val drawerAsLastPage = preferences.drawerAsLastPage
    val homePageCount = homePages.size.coerceAtLeast(1)
    val drawerPageIndex = if (drawerAsLastPage) homePageCount else -1
    val totalPageCount = homePageCount + if (drawerAsLastPage) 1 else 0
    val defaultHomeIndex = preferences.safeDefaultHomePageIndex
        .coerceIn(0, (homePageCount - 1).coerceAtLeast(0))
    val defaultPagerIndex = defaultHomeIndex
    val initialHomePagerIndex = remember(homePageCount, defaultPagerIndex) {
        val saved = viewModel.getRememberedHomePageIndex()
        (saved ?: defaultPagerIndex).coerceIn(0, (homePageCount - 1).coerceAtLeast(0))
    }

    val pagerState = rememberPagerState(
        initialPage = initialHomePagerIndex,
        pageCount = { totalPageCount }
    )
    val isOnDrawerPage by remember(drawerAsLastPage, drawerPageIndex) {
        derivedStateOf { drawerAsLastPage && pagerState.currentPage == drawerPageIndex }
    }
    val drawerPageProgress by remember(drawerAsLastPage, drawerPageIndex) {
        derivedStateOf {
            if (!drawerAsLastPage) {
                0f
            } else {
                val current = pagerState.currentPage
                val offset = pagerState.currentPageOffsetFraction
                when {
                    current == drawerPageIndex -> (1f + offset).coerceIn(0f, 1f)
                    current == drawerPageIndex - 1 -> offset.coerceIn(0f, 1f)
                    else -> 0f
                }
            }
        }
    }
    var hasRestoredRememberedHomePage by remember { mutableStateOf(preferencesLoaded) }
    var pendingHomePageTarget by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(preferencesLoaded, homePageCount) {
        if (preferencesLoaded && !hasRestoredRememberedHomePage) {
            hasRestoredRememberedHomePage = true
            val saved = viewModel.getRememberedHomePageIndex()
            val target = (saved ?: defaultPagerIndex).coerceIn(0, (homePageCount - 1).coerceAtLeast(0))
            if (pagerState.currentPage != target) {
                pagerState.scrollToPage(target)
            }
        }
    }

    LaunchedEffect(drawerAsLastPage, homePageCount) {
        if (!drawerAsLastPage && pagerState.currentPage >= homePageCount) {
            pagerState.scrollToPage((homePageCount - 1).coerceAtLeast(0))
        }
    }

    LaunchedEffect(pagerState.currentPage, homePageCount) {
        activeHomePageIndex = pagerState.currentPage
            .coerceIn(0, (homePageCount - 1).coerceAtLeast(0))
    }

    LaunchedEffect(pagerState.settledPage, pagerState.isScrollInProgress, homePageCount, drawerAsLastPage, preferencesLoaded, hasRestoredRememberedHomePage) {
        val settled = pagerState.settledPage
        if (preferencesLoaded && hasRestoredRememberedHomePage && !pagerState.isScrollInProgress) {
            val pending = pendingHomePageTarget
            if (pending == null || pending == settled) {
                pendingHomePageTarget = null
                if (!drawerAsLastPage || settled < homePageCount) {
                    val clamped = settled.coerceIn(0, (homePageCount - 1).coerceAtLeast(0))
                    viewModel.saveHomePageIndex(clamped)
                }
            }
        }
    }

    val hostActivity = remember(context) { StillFeedBridgeClient.findActivity(context) }
    val isAnyFeedOverlayConnected = feedOverlayState.isAnyConnected

    // Real-time -1 Google Discover overlay progress (0f = Home fully visible, 1f = Discover fully open).
    // Driven strictly by Google App's live overlayScrollChanged callbacks so Home never slides offscreen
    // into a blank wallpaper gap when Discover isn't moving, and reconciled on focus regain / resume.
    var feedOverlayProgress by remember { mutableFloatStateOf(0f) }
    var isFeedDragging by remember { mutableStateOf(false) }
    var receivedOverlayScrollDuringDrag by remember { mutableStateOf(false) }
    var lastOverlayCallbackTimeMs by remember { mutableLongStateOf(0L) }
    var lastOverlayProgressDelta by remember { mutableFloatStateOf(0f) }
    var activeFeedOpenAttemptId by remember { mutableIntStateOf(0) }
    var feedSettleAnimJob by remember { mutableStateOf<Job?>(null) }
    var feedOpenVerifyJob by remember { mutableStateOf<Job?>(null) }

    val latestHasFeedPage by rememberUpdatedState(hasFeedPage)
    val latestIsAnyFeedOverlayConnected by rememberUpdatedState(isAnyFeedOverlayConnected)
    val latestIsFeedDragging by rememberUpdatedState(isFeedDragging)
    val latestHasWindowFocus by rememberUpdatedState(hasWindowFocus)

    fun forceResetFeedOverlayProgress() {
        feedSettleAnimJob?.cancel()
        feedOpenVerifyJob?.cancel()
        activeFeedOpenAttemptId++
        isFeedDragging = false
        receivedOverlayScrollDuringDrag = false
        feedOverlayProgress = 0f
    }

    fun animateFeedProgressToZero(durationMs: Int = 150) {
        feedSettleAnimJob?.cancel()
        val start = feedOverlayProgress
        if (start <= 0.001f) {
            feedOverlayProgress = 0f
            return
        }
        feedSettleAnimJob = coroutineScope.launch {
            animate(
                initialValue = start,
                targetValue = 0f,
                animationSpec = tween(durationMillis = durationMs)
            ) { value, _ ->
                if (!latestIsFeedDragging) {
                    feedOverlayProgress = if (value < 0.004f) 0f else value
                }
            }
            if (!latestIsFeedDragging) {
                feedOverlayProgress = 0f
            }
        }
    }

    fun closeFeedOverlay() {
        feedOpenVerifyJob?.cancel()
        activeFeedOpenAttemptId++
        isFeedDragging = false
        receivedOverlayScrollDuringDrag = false
        if (feedBridge.isServiceConnected) {
            feedBridge.closeOverlay(flags = 1)
        }
        if (feedOverlayProgress > 0.001f) {
            feedSettleAnimJob?.cancel()
            feedSettleAnimJob = coroutineScope.launch {
                delay(110L)
                val staleOrNotClosing =
                    (SystemClock.uptimeMillis() - lastOverlayCallbackTimeMs > 70L) ||
                        lastOverlayProgressDelta >= 0f
                if (!latestIsFeedDragging && staleOrNotClosing && feedOverlayProgress > 0.001f) {
                    animateFeedProgressToZero(durationMs = 150)
                } else if (!latestIsFeedDragging && feedOverlayProgress > 0.001f) {
                    delay(180L)
                    if (!latestIsFeedDragging && latestHasWindowFocus && feedOverlayProgress > 0.001f) {
                        animateFeedProgressToZero(durationMs = 120)
                    }
                }
            }
        }
    }

    // Receive live overlayScrollChanged(0..1) frames from Google App during both interactive drags
    // and open/close animations (mirroring AOSP Launcher3's OverlayCallbackImpl).
    DisposableEffect(Unit) {
        onRegisterOverlayScrollCallback { progress ->
            val normalized = FeedOverlayGestureLogic.normalizeOverlayScrollProgress(progress)
            lastOverlayProgressDelta = normalized - feedOverlayProgress
            lastOverlayCallbackTimeMs = SystemClock.uptimeMillis()
            if (!latestHasFeedPage) {
                feedOverlayProgress = 0f
                return@onRegisterOverlayScrollCallback
            }
            if (latestIsFeedDragging && normalized > 0.02f) {
                receivedOverlayScrollDuringDrag = true
            }
            feedSettleAnimJob?.cancel()
            if (normalized >= 0.50f) {
                feedOpenVerifyJob?.cancel()
            }
            feedOverlayProgress = normalized
        }
        onDispose {
            onRegisterOverlayScrollCallback(null)
        }
    }

    // Window focus reconciliation: Google Discover's WINDOW_OVERLAY takes window focus when open
    // and returns focus to Still Launcher the instant it closes. If Google App closed without
    // streaming overlayScrollChanged all the way to 0f, immediately restore Home so a blank
    // wallpaper screen never appears and the next swipe is never swallowed.
    LaunchedEffect(hasWindowFocus) {
        if (!hasWindowFocus) {
            feedOpenVerifyJob?.cancel()
            return@LaunchedEffect
        }
        when (
            FeedOverlayGestureLogic.determineFocusRegainRecovery(
                isFeedDragging = latestIsFeedDragging,
                currentOverlayProgress = feedOverlayProgress
            )
        ) {
            FocusRecoveryAction.NONE -> Unit
            FocusRecoveryAction.SNAP_TO_ZERO_NOW -> {
                forceResetFeedOverlayProgress()
            }
            FocusRecoveryAction.AWAIT_OR_ANIMATE_TO_ZERO -> {
                feedSettleAnimJob?.cancel()
                feedSettleAnimJob = coroutineScope.launch {
                    delay(90L)
                    if (!latestIsFeedDragging && latestHasWindowFocus && feedOverlayProgress > 0.001f) {
                        val msSinceCb = SystemClock.uptimeMillis() - lastOverlayCallbackTimeMs
                        if (msSinceCb > 60L || lastOverlayProgressDelta >= 0f) {
                            animateFeedProgressToZero(durationMs = 140)
                        } else {
                            delay(150L)
                            if (!latestIsFeedDragging && latestHasWindowFocus && feedOverlayProgress > 0.001f) {
                                animateFeedProgressToZero(durationMs = 120)
                            }
                        }
                    }
                }
            }
        }
    }

    // Resume reconciliation: when returning from another app or an article opened inside Discover,
    // clear any stale Home offset if Still Launcher currently has window focus (without closing
    // Discover when returning via Back directly into an open Discover overlay).
    LaunchedEffect(resumeSignal) {
        if (resumeSignal > 0) {
            isFeedDragging = false
            receivedOverlayScrollDuringDrag = false
            feedOpenVerifyJob?.cancel()
            activeFeedOpenAttemptId++
            if (latestHasWindowFocus && feedOverlayProgress > 0.001f) {
                if (feedOverlayProgress > 0.50f && feedBridge.isServiceConnected) {
                    feedBridge.closeOverlay(flags = 0)
                }
                feedSettleAnimJob?.cancel()
                feedOverlayProgress = 0f
            }
        }
    }

    // Reset overlay translation cleanly whenever the Feed toggle is turned off or the bridge disconnects.
    LaunchedEffect(hasFeedPage, isAnyFeedOverlayConnected) {
        if (!hasFeedPage) {
            forceResetFeedOverlayProgress()
            if (feedBridge.isServiceConnected) {
                feedBridge.closeOverlay(flags = 1)
            }
        } else if (!isAnyFeedOverlayConnected && !isFeedDragging && feedOverlayProgress > 0.001f) {
            animateFeedProgressToZero(durationMs = 150)
        }
    }

    // Handle Home button press from secondary Home pages or open overlays/drawer
    LaunchedEffect(homeReturnSignal) {
        if (homeReturnSignal > 0) {
            showQuickSearch = false
            showGoogleSearchPopup = false
            showHomeActions = false
            showPageManager = false
            showWallpaperStylePopup = false
            showWidgetPicker = false
            customizeTarget = null
            editAppTarget = null
            anyWidgetEditing = false
            clearContextMenu()
            if (currentDrawerProgress() > 0.01f) {
                closeDrawer()
            }
            if (feedOverlayProgress > 0.01f || isAnyFeedOverlayConnected) {
                closeFeedOverlay()
            }
            val targetHomePagerIdx = preferences.safeDefaultHomePageIndex
                .coerceIn(0, (homePageCount - 1).coerceAtLeast(0))
            if (pagerState.currentPage != targetHomePagerIdx) {
                pagerState.animateScrollToPage(targetHomePagerIdx, animationSpec = SmoothPageScrollSpec)
            }
        }
    }

    fun executeGestureAction(binding: GestureBinding) {
        when (binding.action) {
            GestureAction.NONE -> Unit

            // Android & Launcher Shortcuts
            GestureAction.OPEN_DRAWER -> openDrawer()
            GestureAction.OPEN_FEED -> {
                if (hasFeedPage && feedBridge.isServiceConnected && feedBridge.isOverlayAvailable) {
                    coroutineScope.launch {
                        if (pagerState.currentPage != 0) {
                            pagerState.animateScrollToPage(0, animationSpec = SmoothPageScrollSpec)
                        }
                        val opened = onOpenNativeFeedOverlay()
                        if (!opened) {
                            StillFeedBridgeClient.openGoogleApp(context)
                        } else {
                            val attemptId = ++activeFeedOpenAttemptId
                            feedOpenVerifyJob?.cancel()
                            feedOpenVerifyJob = coroutineScope.launch {
                                delay(360L)
                                if (attemptId == activeFeedOpenAttemptId &&
                                    !latestIsFeedDragging &&
                                    latestHasWindowFocus &&
                                    feedOverlayProgress < 0.15f
                                ) {
                                    StillFeedBridgeClient.openGoogleApp(context)
                                }
                            }
                        }
                    }
                } else {
                    if (hasFeedPage && !feedBridge.isServiceConnected && !feedBridge.isConnecting) {
                        onReconnectFeed()
                    }
                    StillFeedBridgeClient.openGoogleApp(context)
                }
            }
            GestureAction.GOOGLE_SEARCH -> launchGoogleAppSearchDirect(context)
            GestureAction.OPEN_GOOGLE_APP -> StillFeedBridgeClient.openGoogleApp(context)
            GestureAction.VOICE_SEARCH -> launchVoiceSearch(context)
            GestureAction.QUICK_SEARCH -> showQuickSearch = true
            GestureAction.OPEN_SETTINGS -> onOpenSettings(null)
                GestureAction.OPEN_CAMERA -> launchSafeIntent(
                    context,
                    Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
                )
                GestureAction.OPEN_DIALER -> launchSafeIntent(
                    context,
                    Intent(Intent.ACTION_DIAL)
                )
                GestureAction.OPEN_MESSAGES -> launchSafeIntent(
                    context,
                    Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING)
                )
                GestureAction.OPEN_CALENDAR -> launchSafeIntent(
                    context,
                    Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR)
                )
                GestureAction.OPEN_CLOCK -> launchSafeIntent(
                    context,
                    Intent(AlarmClock.ACTION_SHOW_ALARMS)
                )
                GestureAction.OPEN_CALCULATOR -> launchSafeIntent(
                    context,
                    Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALCULATOR)
                )

                // System Controls
                GestureAction.EXPAND_NOTIFICATIONS -> expandSystemStatusBar(context, quickSettings = false)
                GestureAction.EXPAND_QUICK_SETTINGS -> expandSystemStatusBar(context, quickSettings = true)
                GestureAction.TOGGLE_FLASHLIGHT -> {
                    flashlightOn = toggleFlashlight(context, flashlightOn)
                }
                GestureAction.VOLUME_PANEL -> showVolumeControls(context)
                GestureAction.MEDIA_PLAY_PAUSE -> dispatchMediaPlayPause(context)
                GestureAction.WIFI_PANEL -> {
                    val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        Settings.Panel.ACTION_INTERNET_CONNECTIVITY
                    } else {
                        Settings.ACTION_WIFI_SETTINGS
                    }
                    launchSafeIntent(context, Intent(action))
                }
                GestureAction.BLUETOOTH_SETTINGS -> launchSafeIntent(
                    context,
                    Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                )
                GestureAction.DISPLAY_SETTINGS -> launchSafeIntent(
                    context,
                    Intent(Settings.ACTION_DISPLAY_SETTINGS)
                )
                GestureAction.SYSTEM_SETTINGS -> launchSafeIntent(
                    context,
                    Intent(Settings.ACTION_SETTINGS)
                )

                // Launch Installed App
                GestureAction.LAUNCH_APP -> {
                    val targetApp = binding.appKey?.let { appsByKey[it] }
                    if (targetApp != null) {
                        launchAppWithAnimation(targetApp)
                    }
                }
            }
        }

        LauncherNavigationBackHandler(
            customizeTargetActive = customizeTarget != null,
            hasActiveDrag = draggingApp != null ||
                draggingFolder != null ||
                draggingDrawerCategory != null ||
                draggingWidget != null,
            hasContextMenu = contextMenuApp != null,
            hasFolderPopup = folderPopupTarget != null,
            hasActiveHomeFolder = activeHomeFolderId != null,
            hasActiveDrawerPageFolder = isOnDrawerPage && drawerPageActiveFolderId != null,
            showQuickSearch = showQuickSearch,
            currentDrawerProgress = ::currentDrawerProgress,
            getFeedOverlayProgress = { feedOverlayProgress },
            isNotOnDefaultPage = pagerState.currentPage != defaultPagerIndex,
            onBack = {
                when {
                    draggingApp != null || draggingFolder != null || draggingDrawerCategory != null || draggingWidget != null -> {
                        draggingApp = null
                        draggingFolder = null
                        draggingDrawerCategory = null
                        draggingWidget = null
                        hoveredWidgetDropCell = null
                        draggingFromDrawer = false
                        draggingFromDock = false
                        draggingSourceHomePageIndex = null
                        draggingFromHomeFolderId = null
                        hoveredDropTarget = null
                        trashZoneBounds = null
                        snapDrawerClosedImmediately()
                    }
                    contextMenuApp != null -> clearContextMenu()
                    folderPopupTarget != null -> folderPopupTarget = null
                    activeHomeFolderId != null -> activeHomeFolderId = null
                    isOnDrawerPage && drawerPageActiveFolderId != null -> drawerPageActiveFolderId = null
                    showQuickSearch -> showQuickSearch = false
                    currentDrawerProgress() > 0.1f -> closeDrawer()
                    feedOverlayProgress > 0.05f -> closeFeedOverlay()
                    pagerState.currentPage != defaultPagerIndex -> {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(defaultPagerIndex, animationSpec = SmoothPageScrollSpec)
                        }
                    }
                }
            }
        )

        val trashHitSlopPx = with(density) { 16.dp.toPx() }
        fun isPositionInTrashZone(pos: Offset): Boolean {
            val rect = trashZoneBounds ?: return false
            return pos.x >= (rect.left - trashHitSlopPx) &&
                pos.x <= (rect.right + trashHitSlopPx) &&
                pos.y >= (rect.top - trashHitSlopPx) &&
                pos.y <= (rect.bottom + trashHitSlopPx)
        }

        fun finishActiveDrag(cancelled: Boolean) {
            val droppedApp = draggingApp
            val droppedFolder = draggingFolder
            val droppedDrawerCategory = draggingDrawerCategory
            val droppedWidget = draggingWidget
            val widgetDropCell = hoveredWidgetDropCell
            val fromDrawer = draggingFromDrawer
            val fromDock = draggingFromDock
            val sourceHomePageIndex = draggingSourceHomePageIndex
            val fromHomeFolderId = draggingFromHomeFolderId
            if (droppedApp == null && droppedFolder == null && droppedDrawerCategory == null && droppedWidget == null) return

            val dropPage = if (activeHomePageIndex < 0) 0 else activeHomePageIndex
            val droppedOnTrash = !cancelled && isPositionInTrashZone(dragPositionInRoot)
            val dockHitOnRelease = if (!droppedOnTrash && droppedApp != null && preferences.showDock) {
                resolveDockDropTarget(
                    position = dragPositionInRoot,
                    dockContainerBounds = dockContainerBounds,
                    dockSlotBounds = dockSlotBoundsMap,
                    dockCols = preferences.dockColumns.coerceIn(3, 12),
                    verticalPaddingPx = with(density) { 24.dp.toPx() }
                )
            } else {
                null
            }
            val activePageSlots = homePages.getOrElse(dropPage) { emptyList() }
            val activePageWidgets = preferences.widgets.filter { it.pageIndex == dropPage }
            val safeCols = preferences.gridColumns.coerceIn(3, 8)
            val safeRows = preferences.gridRows.coerceIn(4, 8)
            val isTokenRendered: (String) -> Boolean = { token ->
                val fid = HomeFolderItem.folderIdFromSlot(token)
                if (fid != null) preferences.homeFolders.containsKey(fid) else appsByKey.containsKey(token)
            }
            val liveHomeResolution = if (!droppedOnTrash &&
                dockHitOnRelease == null &&
                (droppedApp != null || droppedFolder != null || droppedDrawerCategory != null)
            ) {
                resolveHomeAppDropTarget(
                    position = dragPositionInRoot,
                    pageIndex = dropPage,
                    pageSlots = activePageSlots,
                    pageWidgets = activePageWidgets,
                    cols = safeCols,
                    maxRows = safeRows,
                    gridMetrics = widgetGridMetricsMap[dropPage]?.takeIf {
                        it.pageIndex == dropPage && it.cols == safeCols && it.maxRows == safeRows
                    },
                    slotBounds = homeSlotBoundsMap[dropPage].orEmpty(),
                    draggedAppKeySerialized = if (!fromDrawer && !fromDock && fromHomeFolderId == null) droppedApp?.key?.serialized() else null,
                    isTokenRendered = isTokenRendered
                )
            } else {
                null
            }
            val target = if (droppedOnTrash) {
                null
            } else {
                dockHitOnRelease ?: liveHomeResolution?.target ?: hoveredDropTarget
            }
            val canMergeAtTarget = liveHomeResolution != null &&
                liveHomeResolution.isDirectOccupiedHit &&
                liveHomeResolution.target == target &&
                liveHomeResolution.target.pageIndex == dropPage
            draggingApp = null
            draggingFolder = null
            draggingDrawerCategory = null
            draggingWidget = null
            hoveredWidgetDropCell = null
            draggingFromDrawer = false
            draggingFromDock = false
            draggingSourceHomePageIndex = null
            draggingFromHomeFolderId = null
            hoveredDropTarget = null
            trashZoneBounds = null

            if (!cancelled) {
                if (droppedOnTrash) {
                    when {
                        (droppedApp != null && fromDrawer) || droppedDrawerCategory != null -> Unit
                        droppedApp != null && fromHomeFolderId != null -> {
                            activeHomeFolderId = null
                            viewModel.removeAppFromHomeFolder(
                                folderId = fromHomeFolderId,
                                appKey = droppedApp.key,
                                placeOnHomePageIndex = null
                            )
                        }
                        droppedApp != null && fromDock -> {
                            if (droppedApp.key.serialized() in preferences.dockKeys) {
                                viewModel.togglePinToDock(droppedApp.key)
                            }
                        }
                        droppedApp != null -> {
                            viewModel.removeAppFromHomePage(
                                appKey = droppedApp.key,
                                pageIndex = sourceHomePageIndex ?: dropPage
                            )
                        }
                        droppedFolder != null -> {
                            if (activeHomeFolderId == droppedFolder.id) {
                                activeHomeFolderId = null
                            }
                            viewModel.deleteHomeFolder(droppedFolder.id)
                        }
                        droppedWidget != null -> {
                            viewModel.removeWidget(droppedWidget)
                        }
                    }
                } else if (droppedApp != null && fromHomeFolderId != null) {
                    activeHomeFolderId = null
                    when (target) {
                        is HomeDropTarget.DockSlot -> {
                            viewModel.moveAppFromHomeFolderToDockSlot(
                                folderId = fromHomeFolderId,
                                appKey = droppedApp.key,
                                dockIndex = target.index
                            )
                        }
                        is HomeDropTarget.HomeSlot -> {
                            val matchingSlot = if (target.pageIndex == dropPage) target.index else null
                            if (matchingSlot != null) {
                                val allowMerge = canMergeAtTarget
                                viewModel.moveAppFromHomeFolderToHomeSlot(
                                    folderId = fromHomeFolderId,
                                    appKey = droppedApp.key,
                                    pageIndex = dropPage,
                                    slotIndex = matchingSlot,
                                    allowFolderMerge = allowMerge
                                )
                            } else {
                                viewModel.removeAppFromHomeFolder(
                                    folderId = fromHomeFolderId,
                                    appKey = droppedApp.key,
                                    placeOnHomePageIndex = dropPage
                                )
                            }
                        }
                        null -> {
                            viewModel.removeAppFromHomeFolder(
                                folderId = fromHomeFolderId,
                                appKey = droppedApp.key,
                                placeOnHomePageIndex = dropPage
                            )
                        }
                    }
                } else if (droppedApp != null && fromDrawer) {
                    when (target) {
                        is HomeDropTarget.DockSlot -> {
                            viewModel.moveAppToDockSlot(droppedApp.key, target.index)
                        }
                        is HomeDropTarget.HomeSlot -> {
                            val matchingSlot = if (target.pageIndex == dropPage) target.index else null
                            val allowMerge = matchingSlot != null && canMergeAtTarget
                            viewModel.pinAppFromDrawerToHome(
                                appKey = droppedApp.key,
                                pageIndex = dropPage,
                                targetIndex = matchingSlot,
                                allowMergeAtTarget = allowMerge
                            )
                        }
                        null -> {
                            viewModel.pinAppFromDrawerToHome(
                                appKey = droppedApp.key,
                                pageIndex = dropPage,
                                targetIndex = null,
                                allowMergeAtTarget = false
                            )
                        }
                    }
                } else if (droppedApp != null) {
                    when (target) {
                        is HomeDropTarget.DockSlot -> {
                            viewModel.moveAppToDockSlot(droppedApp.key, target.index)
                        }
                        is HomeDropTarget.HomeSlot -> {
                            val matchingSlot = if (target.pageIndex == dropPage) target.index else null
                            val allowMerge = matchingSlot != null && canMergeAtTarget
                            viewModel.moveAppToHomePageSlot(
                                appKey = droppedApp.key,
                                pageIndex = dropPage,
                                targetSlot = matchingSlot,
                                removeFromDock = true,
                                allowFolderMerge = allowMerge
                            )
                        }
                        null -> {
                            viewModel.moveAppToHomePageSlot(
                                appKey = droppedApp.key,
                                pageIndex = dropPage,
                                targetSlot = null,
                                removeFromDock = true
                            )
                        }
                    }
                } else if (droppedFolder != null) {
                    val matchingSlot = if (target is HomeDropTarget.HomeSlot && target.pageIndex == dropPage) {
                        target.index
                    } else {
                        null
                    }
                    viewModel.moveHomeFolderToSlot(
                        folderId = droppedFolder.id,
                        pageIndex = dropPage,
                        targetSlot = matchingSlot
                    )
                } else if (droppedDrawerCategory != null) {
                    val matchingSlot = if (target is HomeDropTarget.HomeSlot && target.pageIndex == dropPage) {
                        target.index
                    } else {
                        null
                    }
                    viewModel.pinDrawerCategoryToHome(
                        name = droppedDrawerCategory.name,
                        appKeys = droppedDrawerCategory.apps.map { it.key.serialized() },
                        colorHex = droppedDrawerCategory.colorHex,
                        pageIndex = dropPage,
                        slotIndex = matchingSlot
                    )
                } else if (droppedWidget != null) {
                    val metrics = widgetGridMetricsMap[dropPage]
                    val (targetCol, targetRow) = when {
                        metrics != null -> metrics.resolveCellForWidget(droppedWidget, dragPositionInRoot)
                        widgetDropCell != null && widgetDropCell.first == dropPage ->
                            widgetDropCell.second to widgetDropCell.third
                        else -> droppedWidget.cellCol to droppedWidget.cellRow
                    }
                    viewModel.moveWidgetToGridPosition(
                        widgetId = droppedWidget.id,
                        targetPage = dropPage,
                        targetCol = targetCol,
                        targetRow = targetRow
                    )
                }
            }
            if (fromDrawer) {
                snapDrawerClosedImmediately()
            }
        }

        val activeDraggedFolderPreview = draggingFolder ?: draggingDrawerCategory?.let { cat ->
            HomeFolderItem(
                id = "drawer_cat_${cat.id}",
                name = cat.name,
                appKeys = cat.apps.map { it.key.serialized() },
                colorHex = cat.colorHex
            )
        }
        val latestIsDraggingActive by rememberUpdatedState(
            draggingApp != null || activeDraggedFolderPreview != null || draggingWidget != null
        )
        val latestFinishActiveDrag by rememberUpdatedState(::finishActiveDrag)

        CompositionLocalProvider(LocalLaunchOriginRecorder provides launchOriginRecorder) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    // Root-level drag tracker on Final pass:
                    // Tracks finger in true root window coordinates across HorizontalPager page switches
                    // (even if the origin page scrolls off-screen or is disposed) and always resolves drop on lift.
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Final)
                            if (latestIsDraggingActive) {
                                val activePointer = event.changes.firstOrNull { it.pressed }
                                if (activePointer != null) {
                                    dragPositionInRoot = activePointer.position
                                } else if (event.changes.none { it.pressed }) {
                                    latestFinishActiveDrag(false)
                                }
                            }
                        }
                    }
                }
        ) {
            val containerHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
            val containerWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val edgeZonePx = with(density) { 32.dp.toPx() }
            val edgeReentryMarginPx = with(density) { 18.dp.toPx() }
            val edgeOutwardDragPx = with(density) { 20.dp.toPx() }
            val isDraggingAny = draggingApp != null || activeDraggedFolderPreview != null || draggingWidget != null
            val activeDragKey = draggingApp?.key?.serialized()
                ?: activeDraggedFolderPreview?.id
                ?: draggingWidget?.id
            var dragStartXInRoot by remember { mutableStateOf<Float?>(null) }
            var leftEdgeArmed by remember { mutableStateOf(false) }
            var rightEdgeArmed by remember { mutableStateOf(false) }
            LaunchedEffect(activeDragKey) {
                if (activeDragKey == null) {
                    dragStartXInRoot = null
                    leftEdgeArmed = false
                    rightEdgeArmed = false
                } else if (draggingFromDrawer) {
                    // Drawer drags start inside the drawer sheet; allow edge page switching immediately.
                    dragStartXInRoot = dragPositionInRoot.x
                    leftEdgeArmed = true
                    rightEdgeArmed = true
                } else {
                    val startX = dragPositionInRoot.x
                    dragStartXInRoot = startX
                    // Items picked up near an edge (especially folders in outer columns) must not
                    // immediately trigger page switches when simply touched and held.
                    leftEdgeArmed = startX > edgeZonePx
                    rightEdgeArmed = startX < (containerWidthPx - edgeZonePx)
                }
            }
            LaunchedEffect(activeDragKey, dragPositionInRoot.x, containerWidthPx) {
                val startX = dragStartXInRoot ?: return@LaunchedEffect
                if (!leftEdgeArmed) {
                    if (dragPositionInRoot.x > (edgeZonePx + edgeReentryMarginPx) ||
                        (activeDraggedFolderPreview == null && dragPositionInRoot.x <= startX - edgeOutwardDragPx)
                    ) {
                        leftEdgeArmed = true
                    }
                }
                if (!rightEdgeArmed) {
                    if (dragPositionInRoot.x < (containerWidthPx - edgeZonePx - edgeReentryMarginPx) ||
                        (activeDraggedFolderPreview == null && dragPositionInRoot.x >= startX + edgeOutwardDragPx)
                    ) {
                        rightEdgeArmed = true
                    }
                }
            }

            // Drag-to-edge auto page switching & automatic page creation (left or right edge)
            var edgeScrollRequest by remember { mutableStateOf<EdgeScrollRequest?>(null) }
            var edgeScrollSeq by remember { mutableIntStateOf(0) }

            // Executes the full page scroll independently of drag edge state so it never cancels mid-scroll
            LaunchedEffect(edgeScrollRequest, totalPageCount) {
                val req = edgeScrollRequest ?: return@LaunchedEffect
                if (req.targetPage in 0 until totalPageCount) {
                    req.snapFromPage?.let { snapFrom ->
                        val safeSnap = snapFrom.coerceIn(0, totalPageCount - 1)
                        if (pagerState.currentPage != safeSnap) {
                            pagerState.scrollToPage(safeSnap)
                        }
                    }
                    if (pagerState.currentPage != req.targetPage) {
                        pagerState.animateScrollToPage(req.targetPage, animationSpec = SmoothPageScrollSpec)
                    }
                    edgeScrollRequest = null
                }
            }

            val isHoveringTrash = isDraggingAny && isPositionInTrashZone(dragPositionInRoot)
            val isAtLeftEdge = isDraggingAny && !isHoveringTrash && leftEdgeArmed && dragPositionInRoot.x <= edgeZonePx
            val isAtRightEdge = isDraggingAny && !isHoveringTrash && rightEdgeArmed && dragPositionInRoot.x >= (containerWidthPx - edgeZonePx)
            val latestHomePagesCount by rememberUpdatedState(homePages.size)
            val latestIsDraggingAny by rememberUpdatedState(isDraggingAny)
            val latestIsAtLeftEdge by rememberUpdatedState(isAtLeftEdge)
            val latestIsAtRightEdge by rememberUpdatedState(isAtRightEdge)
            val latestEdgeScrollPending by rememberUpdatedState(edgeScrollRequest != null)
            LaunchedEffect(draggingApp?.key, activeDraggedFolderPreview?.id, draggingWidget?.id, isAtLeftEdge, isAtRightEdge) {
                if (!latestIsDraggingAny || (!latestIsAtLeftEdge && !latestIsAtRightEdge)) return@LaunchedEffect
                delay(300L)
                var createdNewPageThisDwell = false
                // Step through existing pages while held at the edge; create at most one new page per edge dwell
                while (latestIsDraggingAny && (latestIsAtLeftEdge || latestIsAtRightEdge)) {
                    if (!latestEdgeScrollPending) {
                        val latestHomeCount = latestHomePagesCount
                        val minHomePagerIdx = 0
                        val maxHomePagerIdx = (latestHomeCount - 1).coerceAtLeast(0)
                        val currentPagerIdx = pagerState.currentPage.coerceIn(minHomePagerIdx, maxHomePagerIdx)
                        var stepped = false
                        when {
                            latestIsAtLeftEdge -> {
                                if (currentPagerIdx > minHomePagerIdx) {
                                    edgeScrollSeq++
                                    edgeScrollRequest = EdgeScrollRequest(
                                        targetPage = currentPagerIdx - 1,
                                        snapFromPage = null,
                                        seq = edgeScrollSeq
                                    )
                                    stepped = true
                                } else if (!createdNewPageThisDwell && latestHomeCount < 9) {
                                    createdNewPageThisDwell = true
                                    viewModel.addHomePage(insertAt = 0) { newIdx ->
                                        edgeScrollSeq++
                                        edgeScrollRequest = EdgeScrollRequest(
                                            targetPage = newIdx,
                                            snapFromPage = newIdx + 1,
                                            seq = edgeScrollSeq
                                        )
                                    }
                                    break
                                }
                            }
                            latestIsAtRightEdge -> {
                                if (currentPagerIdx < maxHomePagerIdx) {
                                    edgeScrollSeq++
                                    edgeScrollRequest = EdgeScrollRequest(
                                        targetPage = currentPagerIdx + 1,
                                        snapFromPage = null,
                                        seq = edgeScrollSeq
                                    )
                                    stepped = true
                                } else if (!createdNewPageThisDwell && latestHomeCount < 9) {
                                    createdNewPageThisDwell = true
                                    viewModel.addHomePage(insertAt = null) { newIdx ->
                                        edgeScrollSeq++
                                        edgeScrollRequest = EdgeScrollRequest(
                                            targetPage = newIdx,
                                            snapFromPage = null,
                                            seq = edgeScrollSeq
                                        )
                                    }
                                    break
                                }
                            }
                        }
                        if (!stepped) break
                    }
                    // Wait for scroll completion plus comfortable dwell before considering another page step
                    delay(650L)
                }
            }

            // Clear stale hovered target whenever active Home page switches mid-drag
            LaunchedEffect(activeHomePageIndex) {
                val current = hoveredDropTarget
                if (isDraggingAny && current is HomeDropTarget.HomeSlot && current.pageIndex != activeHomePageIndex) {
                    hoveredDropTarget = null
                }
            }

            LaunchedEffect(preferences.dockColumns, preferences.showDock) {
                val maxCols = preferences.dockColumns.coerceIn(3, 12)
                dockSlotBoundsMap.keys.toList().forEach { slot ->
                    if (!preferences.showDock || slot.index >= maxCols) {
                        dockSlotBoundsMap.remove(slot)
                    }
                }
                if (!preferences.showDock) {
                    dockContainerBounds = null
                }
            }

            LaunchedEffect(isDraggingAny) {
                if (!isDraggingAny) {
                    edgeScrollRequest = null
                    trashZoneBounds = null
                }
            }

            latestDrawerContainerHeightPx = containerHeightPx.coerceAtLeast(1f)
            val computedDragDistanceToOpenPx = (containerHeightPx * 0.22f)
                .coerceIn(120f, with(density) { 210.dp.toPx() })
            latestDrawerDragDistancePx = computedDragDistanceToOpenPx

            LaunchedEffect(
                preferences.wallpaperStyle,
                preferences.customWallpaperUri,
                preferences.drawerBackgroundEnabled,
                preferences.drawerBackgroundBlurDp,
                preferences.drawerSearchBarBackgroundEnabled,
                preferences.drawerSearchBarBlurDp
            ) {
                if (preferences.drawerBackgroundEnabled && preferences.drawerBackgroundBlurDp > 0.5f) {
                    prewarmBlurredBackdropBitmap(
                        context = context,
                        style = preferences.wallpaperStyle,
                        customWallpaperUri = preferences.customWallpaperUri,
                        blurDp = preferences.drawerBackgroundBlurDp
                    )
                }
                if (preferences.drawerSearchBarBackgroundEnabled && preferences.drawerSearchBarBlurDp > 0.5f) {
                    prewarmBlurredBackdropBitmap(
                        context = context,
                        style = preferences.wallpaperStyle,
                        customWallpaperUri = preferences.customWallpaperUri,
                        blurDp = preferences.drawerSearchBarBlurDp
                    )
                }
            }
            LaunchedEffect(installedApps, externalIconMap) {
                prewarmAppIconBitmaps(
                    apps = installedApps,
                    externalIconMap = externalIconMap,
                    maxCount = 48
                )
            }

            WallpaperBackground(
                style = preferences.wallpaperStyle,
                customWallpaperUri = preferences.customWallpaperUri,
                extraDimAlpha = 0f
            )

            val isDrawerClearFolderOpen = drawerActiveFolderId != null &&
                !preferences.drawerCategoryBgUseWallpaper &&
                (!preferences.drawerCategoryBgEnabled || preferences.drawerCategoryBgOpacity <= 0.01f)
            // Draw-only wallpaper dim scrim driven by drawer progress (zero recomposition per animation frame)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val dim = if (isDrawerClearFolderOpen) 0f else (currentDrawerProgress() * 0.25f).coerceIn(0f, 0.5f)
                        if (dim > 0.001f) {
                            drawRect(Color.Black.copy(alpha = dim))
                        }
                    }
            )

            // Solid 100% opaque theme-colored backdrop sliding in lockstep behind Google Discover
            val isFeedBackdropVisible by remember {
                derivedStateOf { feedOverlayProgress > 0.001f }
            }
            if (hasFeedPage && isFeedBackdropVisible) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationX = (feedOverlayProgress - 1f) * containerWidthPx
                        }
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 1f))
                        .testTag("feed_opaque_backdrop"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .padding(24.dp)
                            .testTag("feed_setup_tip_card")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.TravelExplore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Text(
                            text = "Google Discover Feed",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Go to Still Settings > Home Layout to set up Google Feed.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = {
                                onOpenSettings(SettingsTab.HOME)
                            },
                            modifier = Modifier.testTag("feed_go_to_settings_button")
                        ) {
                            Text("Open Home Layout")
                        }
                    }
                }
            }

            val openHomeFolder = activeHomeFolderId?.let { preferences.homeFolders[it] }
            val openHomeFolderStyle = openHomeFolder?.let { it.openStyle ?: preferences.homeFolderOpenStyle }
            val isFullscreenFolderClear = openHomeFolderStyle == HomeFolderOpenStyle.IMMERSIVE_FULL_SCREEN &&
                !preferences.fullscreenFolderUseWallpaper &&
                (!preferences.fullscreenFolderBackgroundEnabled || preferences.fullscreenFolderBackgroundOpacity <= 0.01f)
            val hideHomeBehindFolder = openHomeFolder != null &&
                !isDraggingAny &&
                draggingFromHomeFolderId == null &&
                openHomeFolderStyle == HomeFolderOpenStyle.IMMERSIVE_FULL_SCREEN &&
                (preferences.fullscreenFolderUseWallpaper || isFullscreenFolderClear)
            val isDrawerSettledOpenForHome by remember {
                derivedStateOf {
                    !isDrawerDragInProgress && !isDrawerAnimating && currentDrawerProgress() >= 0.995f
                }
            }
            val isHomeBottomBarMounted by remember(hideHomeBehindFolder, isDraggingAny) {
                derivedStateOf {
                    !hideHomeBehindFolder &&
                        (isDraggingAny || isDrawerDragInProgress || isDrawerAnimating || currentDrawerProgress() < 0.995f)
                }
            }
            val handleSearchBarClick: () -> Unit = {
                when (preferences.searchBarMode) {
                    SearchBarMode.APP_SEARCH -> showQuickSearch = true
                    SearchBarMode.GOOGLE_SEARCH -> {
                        launchOfficialGoogleAppSearch(
                            context = context,
                            onGoogleAppNotInstalled = { showInstallGoogleAppDialog = true }
                        )
                    }
                }
            }

            val latestSwipeUpAction by rememberUpdatedState(preferences.swipeUpAction)
            val latestSwipeDownAction by rememberUpdatedState(preferences.swipeDownAction)
            val latestSwipeRightAction by rememberUpdatedState(preferences.swipeRightAction)
            val latestTwoFingerSwipeUpAction by rememberUpdatedState(preferences.twoFingerSwipeUpAction)
            val latestTwoFingerSwipeDownAction by rememberUpdatedState(preferences.twoFingerSwipeDownAction)
            val latestPinchInAction by rememberUpdatedState(preferences.pinchInAction)
            val latestPinchOutAction by rememberUpdatedState(preferences.pinchOutAction)
            val latestExecuteGestureAction by rememberUpdatedState(::executeGestureAction)
            val latestAnyWidgetEditing by rememberUpdatedState(anyWidgetEditing)
            val latestBottomBarSwipeEnabled by rememberUpdatedState(
                !isDraggingAny &&
                    !anyWidgetEditing &&
                    activeHomeFolderId == null &&
                    !showQuickSearch &&
                    !showWidgetPicker &&
                    !isOnDrawerPage
            )
            val latestHomePageSwipeEnabled by rememberUpdatedState(
                !isDraggingAny &&
                    !anyWidgetEditing &&
                    activeHomeFolderId == null &&
                    !showQuickSearch &&
                    !showWidgetPicker &&
                    !isOnDrawerPage
            )
            val dragDistanceToOpenPx = (containerHeightPx * 0.22f)
                .coerceIn(120f, with(density) { 210.dp.toPx() })
            val upwardSlopPx = with(density) { 8.dp.toPx() }
            val downwardSlopPx = with(density) { 10.dp.toPx() }
            val horizontalYieldSlopPx = with(density) { 8.dp.toPx() }
            val swipeUpTriggerDistancePx = with(density) { 14.dp.toPx() }
            val swipeDownThresholdPx = with(density) { 28.dp.toPx() }
            val multiTouchPanThresholdPx = with(density) { 72.dp.toPx() }
            val latestDragDistanceToOpenPx by rememberUpdatedState(dragDistanceToOpenPx)
            val latestUpwardSlopPx by rememberUpdatedState(upwardSlopPx)
            val latestDownwardSlopPx by rememberUpdatedState(downwardSlopPx)
            val latestHorizontalYieldSlopPx by rememberUpdatedState(horizontalYieldSlopPx)
            val latestSwipeUpTriggerDistancePx by rememberUpdatedState(swipeUpTriggerDistancePx)
            val latestSwipeDownThresholdPx by rememberUpdatedState(swipeDownThresholdPx)

            val hasBlockingFeedOverlayModal = activeHomeFolderId != null ||
                showQuickSearch ||
                showWidgetPicker ||
                contextMenuApp != null ||
                folderPopupTarget != null ||
                customizeTarget != null ||
                showHomeActions ||
                showPageManager
            val latestHasBlockingFeedOverlayModal by rememberUpdatedState(hasBlockingFeedOverlayModal)
            val latestFeedDragStillAllowed by rememberUpdatedState(
                hasFeedPage && !isDraggingAny && !anyWidgetEditing && !hasBlockingFeedOverlayModal
            )
            val latestContainerWidthPx by rememberUpdatedState(containerWidthPx)
            val latestOpenNativeFeedOverlay by rememberUpdatedState(onOpenNativeFeedOverlay)
            val latestOpenFeedFallback by rememberUpdatedState<() -> Unit>({
                val binding = preferences.swipeRightAction
                if (binding.action != GestureAction.NONE && binding.action != GestureAction.OPEN_FEED) {
                    executeGestureAction(binding)
                } else if (binding.action == GestureAction.OPEN_FEED) {
                    StillFeedBridgeClient.openGoogleApp(context)
                }
            })
            val feedHorizontalLockSlopPx = with(density) { 5.dp.toPx() }
            val feedVerticalYieldSlopPx = with(density) { 18.dp.toPx() }

            // Interactive -1 Google Discover overlay wrapper:
            // Translates Home + Dock right in 1:1 edge-to-edge lockstep with Google Discover's WINDOW_OVERLAY.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .homeFeedSwipeGesture(
                        horizontalLockSlopPx = feedHorizontalLockSlopPx,
                        verticalYieldSlopPx = feedVerticalYieldSlopPx,
                        getWidthPx = { latestContainerWidthPx },
                        isEnabled = {
                            FeedOverlayGestureLogic.canStartHomeFeedSwipe(
                                hasFeedPage = latestHasFeedPage,
                                currentPage = pagerState.currentPage,
                                currentPageOffsetFraction = pagerState.currentPageOffsetFraction,
                                effectiveDrawerProgress = if (latestIsDraggingAny) 0f else currentDrawerProgress().coerceIn(0f, 1f),
                                isDraggingAny = latestIsDraggingAny,
                                anyWidgetEditing = latestAnyWidgetEditing,
                                hasBlockingModalOrOverlay = latestHasBlockingFeedOverlayModal
                            )
                        },
                        isDragStillAllowed = { latestFeedDragStillAllowed },
                        getIsFeedDragging = { latestIsFeedDragging },
                        getFeedOverlayProgress = { feedOverlayProgress },
                        getHasWindowFocus = { latestHasWindowFocus },
                        onForceResetOverlayProgress = {
                            forceResetFeedOverlayProgress()
                        },
                        onStartFeedDrag = {
                            feedSettleAnimJob?.cancel()
                            feedOpenVerifyJob?.cancel()
                            activeFeedOpenAttemptId++
                            receivedOverlayScrollDuringDrag = false
                            isFeedDragging = true
                            val connected = latestIsAnyFeedOverlayConnected || feedBridge.isServiceConnected
                            if (connected) {
                                hostActivity?.let { activity ->
                                    if (!feedBridge.isWindowAttached) {
                                        feedBridge.attachWindow(activity, forceReattach = false)
                                        onSyncFeedOverlayState()
                                    }
                                }
                                feedBridge.onResume()
                                feedBridge.startScroll()
                            } else if (preferences.feedPluginEnabled && !feedBridge.isConnecting) {
                                onReconnectFeed()
                            }
                        },
                        onUpdateFeedDrag = { progress ->
                            // Forward live finger progress to Google App; Google App drives Home's
                            // translationX back via overlayScrollChanged so Home never shifts into
                            // an empty wallpaper gap if Discover isn't actually moving.
                            if (latestIsAnyFeedOverlayConnected || feedBridge.isServiceConnected) {
                                feedBridge.onScroll(progress)
                            }
                        },
                        onEndFeedDrag = { finalProgress, velocityX ->
                            isFeedDragging = false
                            val receivedOverlayMove = receivedOverlayScrollDuringDrag
                            receivedOverlayScrollDuringDrag = false
                            val decision = FeedOverlayGestureLogic.evaluateFeedSwipeRelease(
                                finalGestureProgress = finalProgress,
                                velocityXPxPerSec = velocityX,
                                receivedOverlayScrollDuringDrag = receivedOverlayMove,
                                lastOverlayProgress = feedOverlayProgress
                            )
                            val overlayReady = feedBridge.isServiceConnected && feedBridge.isOverlayAvailable
                            if (overlayReady) {
                                feedBridge.endScroll()
                                if (decision.shouldOpen) {
                                    val attemptId = ++activeFeedOpenAttemptId
                                    if (decision.shouldCallImmediateOpenOverlay) {
                                        feedBridge.openOverlay(flags = 1)
                                    }
                                    if (decision.shouldVerifyOpenAfterSettle) {
                                        feedOpenVerifyJob?.cancel()
                                        feedOpenVerifyJob = coroutineScope.launch {
                                            delay(180L)
                                            if (attemptId == activeFeedOpenAttemptId &&
                                                !latestIsFeedDragging &&
                                                latestHasWindowFocus &&
                                                latestHasFeedPage &&
                                                feedOverlayProgress < 0.50f
                                            ) {
                                                // If Google App's endScroll() snapped closed and dropped
                                                // the immediate openOverlay while settling, retry once
                                                // cleanly now that the panel is settled.
                                                feedBridge.openOverlay(flags = 1)
                                                delay(220L)
                                                if (attemptId == activeFeedOpenAttemptId &&
                                                    !latestIsFeedDragging &&
                                                    latestHasWindowFocus
                                                ) {
                                                    if (feedOverlayProgress < 0.15f) {
                                                        // Google App ignored the native overlay request
                                                        // (for example after uninstalling updates or on a
                                                        // release build): fall back to launching Google App.
                                                        animateFeedProgressToZero(durationMs = 120)
                                                        latestOpenFeedFallback()
                                                    } else if (feedOverlayProgress <= 0.85f) {
                                                        animateFeedProgressToZero(durationMs = 140)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    activeFeedOpenAttemptId++
                                    if (decision.shouldCallImmediateCloseOverlay) {
                                        feedBridge.closeOverlay(flags = 1)
                                    }
                                    feedSettleAnimJob?.cancel()
                                    feedSettleAnimJob = coroutineScope.launch {
                                        delay(140L)
                                        val staleOrNotClosing =
                                            (SystemClock.uptimeMillis() - lastOverlayCallbackTimeMs > 70L) ||
                                                lastOverlayProgressDelta >= 0f
                                        if (!latestIsFeedDragging &&
                                            staleOrNotClosing &&
                                            feedOverlayProgress > 0.001f
                                        ) {
                                            animateFeedProgressToZero(durationMs = 150)
                                        }
                                    }
                                }
                            } else {
                                if (feedBridge.isServiceConnected) {
                                    feedBridge.endScroll()
                                }
                                if (decision.shouldOpen) {
                                    if (!feedBridge.isServiceConnected && !feedBridge.isConnecting) {
                                        onReconnectFeed()
                                    }
                                    latestOpenFeedFallback()
                                }
                                animateFeedProgressToZero(durationMs = 140)
                            }
                        }
                    )
                    .pointerInput(Unit) {
                        val slop = viewConfiguration.touchSlop
                        val triggerPx = with(density) { 44.dp.toPx() }.coerceAtLeast(slop * 2f)
                        awaitEachGesture {
                            val down = awaitFirstDown(
                                requireUnconsumed = false,
                                pass = PointerEventPass.Initial
                            )
                            val canSwipeRightGesture = !latestHasFeedPage &&
                                latestSwipeRightAction.action != GestureAction.NONE &&
                                pagerState.currentPage == 0 &&
                                pagerState.currentPageOffsetFraction in -0.02f..0.02f &&
                                currentDrawerProgress() <= 0.05f &&
                                !latestIsDraggingAny &&
                                !latestAnyWidgetEditing &&
                                !latestHasBlockingFeedOverlayModal
                            if (!canSwipeRightGesture) return@awaitEachGesture

                            val startPos = down.position
                            var rightLocked = false
                            var maxDx = 0f
                            val velocityTracker = VelocityTracker()
                            velocityTracker.addPosition(down.uptimeMillis, down.position)

                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (event.changes.count { it.pressed } > 1) break
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                val dx = change.position.x - startPos.x
                                val dy = change.position.y - startPos.y
                                maxDx = maxOf(maxDx, dx)

                                if (!change.pressed) {
                                    val vx = runCatching { velocityTracker.calculateVelocity().x }.getOrDefault(0f)
                                    val triggered = (rightLocked && (dx >= triggerPx || vx > 320f)) ||
                                        (!change.isConsumed && dx >= triggerPx && dx > abs(dy) * 1.35f)
                                    if (triggered) {
                                        change.consume()
                                        latestExecuteGestureAction(latestSwipeRightAction)
                                    }
                                    break
                                }

                                if (change.isConsumed || latestHasFeedPage || latestIsDraggingAny || latestAnyWidgetEditing || latestHasBlockingFeedOverlayModal) {
                                    break
                                }
                                if (!rightLocked) {
                                    if (dx < -slop && abs(dx) > abs(dy)) break
                                    if (abs(dy) > slop * 1.5f && abs(dy) > abs(dx) * 1.25f) break
                                    if (dx >= slop * 1.5f && dx > abs(dy) * 1.35f) {
                                        rightLocked = true
                                        change.consume()
                                    }
                                } else {
                                    change.consume()
                                }
                            }
                        }
                    }
            ) {
            // Horizontal Pager: Multi-page Home Screens (real Home pages only — zero fake blank page)
            val latestBlockHomeUnderDrawer by remember {
                derivedStateOf {
                    !latestIsDraggingAny && currentDrawerProgress() >= 0.90f
                }
            }
            val latestIsDrawerDragInProgress by rememberUpdatedState(isDrawerDragInProgress)
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                userScrollEnabled = !isDrawerSettledOpenForHome &&
                    !isFeedDragging &&
                    !showQuickSearch &&
                    !isDraggingAny &&
                    !anyWidgetEditing &&
                    activeHomeFolderId == null &&
                    !(isOnDrawerPage && drawerPageActiveFolderId != null),
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val blockForPartialDrawer = !latestIsDraggingAny &&
                                    !latestIsDrawerDragInProgress &&
                                    currentDrawerProgress() >= 0.05f
                                if (latestBlockHomeUnderDrawer || blockForPartialDrawer) {
                                    event.changes.forEach { it.consume() }
                                }
                                if (event.changes.none { it.pressed }) break
                            }
                        }
                    }
                    .graphicsLayer {
                        val p = if (isDraggingAny) 0f else currentDrawerProgress().coerceIn(0f, 1f)
                        val scale = 1f - (p * 0.05f)
                        scaleX = scale
                        scaleY = scale
                        translationY = -p * (containerHeightPx * 0.025f)
                        alpha = if (hideHomeBehindFolder) {
                            0f
                        } else {
                            (1f - (p * 1.25f)).coerceIn(0f, 1f)
                        }
                        translationX = feedOverlayProgress * containerWidthPx
                    }
            ) { page ->
                if (drawerAsLastPage && page == drawerPageIndex) {
                    AppDrawerScreen(
                        apps = installedApps,
                        preferences = preferences,
                        externalIconMap = externalIconMap,
                        listState = drawerPageListState,
                        gridState = drawerPageGridState,
                        folderGridState = drawerPageFolderGridState,
                        savedHorizontalPage = drawerPageHorizontalPage,
                        onHorizontalPageChanged = { drawerPageHorizontalPage = it },
                        activeFolderId = drawerPageActiveFolderId,
                        onActiveFolderIdChange = { drawerPageActiveFolderId = it },
                        isDrawerBeingPulled = { false },
                        onDragDrawerDelta = {},
                        onSettleDrawerAfterDrag = {},
                        onLaunchApp = { app ->
                            launchAppWithAnimation(app)
                        },
                        onLongPressApp = { app, anchor ->
                            contextMenuApp = app
                            contextMenuAnchor = anchor
                            contextMenuFolderId = null
                            contextMenuOrigin = AppContextMenuOrigin.DRAWER
                            contextMenuIconBounds = null
                        },
                        onStartAppDrag = { app, globalPos ->
                            if (!preferences.homeLayoutLocked) {
                                draggingFromDrawer = true
                                draggingFromDock = false
                                draggingSourceHomePageIndex = null
                                draggingApp = app
                                dragPositionInRoot = globalPos
                                hoveredDropTarget = null
                                coroutineScope.launch {
                                    pagerState.scrollToPage((homePageCount - 1).coerceAtLeast(0))
                                }
                            }
                        },
                        onUpdateAppDrag = { globalPos ->
                            if (!preferences.homeLayoutLocked) {
                                dragPositionInRoot = globalPos
                            }
                        },
                        onEndAppDrag = { cancelled ->
                            finishActiveDrag(cancelled)
                        },
                        onStartCategoryDrag = { category, globalPos ->
                            if (!preferences.homeLayoutLocked) {
                                draggingFromDrawer = true
                                draggingFromDock = false
                                draggingSourceHomePageIndex = null
                                draggingDrawerCategory = category
                                dragPositionInRoot = globalPos
                                hoveredDropTarget = null
                                coroutineScope.launch {
                                    pagerState.scrollToPage((homePageCount - 1).coerceAtLeast(0))
                                }
                            }
                        },
                        onUpdateCategoryDrag = { globalPos ->
                            if (!preferences.homeLayoutLocked) {
                                dragPositionInRoot = globalPos
                            }
                        },
                        onEndCategoryDrag = { cancelled ->
                            finishActiveDrag(cancelled)
                        },
                        isDraggingCategory = draggingDrawerCategory != null,
                        onScrollAtTopChanged = {},
                        onCreateDrawerFolder = viewModel::createDrawerFolder,
                        onUpdateDrawerFolder = viewModel::updateDrawerFolder,
                        onRenameDrawerFolder = viewModel::renameDrawerFolder,
                        onDeleteDrawerFolder = viewModel::deleteDrawerFolder,
                        onResetDrawerFolders = viewModel::resetDrawerFoldersToAuto,
                        onCustomizeDrawerSearchBar = { bounds ->
                            if (!preferences.homeLayoutLocked) {
                                customizeTarget = CustomizeTarget.DrawerSearchBar(
                                    searchAtBottom = preferences.drawerSearchAtBottom,
                                    targetBoundsInRoot = bounds
                                )
                            }
                        },
                        onSetFolderColor = { viewModel.setDrawerFolderColorHex(it) },
                        onSetFolderBackgroundEnabled = { viewModel.setDrawerFolderBackgroundEnabled(it) },
                        onSetFolderBackgroundOpacity = { viewModel.setDrawerFolderBackgroundOpacity(it) },
                        onSetFolderBackgroundBlurDp = { viewModel.setDrawerFolderBackgroundBlurDp(it) },
                        onSetFolderSizeScale = viewModel::setDrawerFolderSizeScale,
                        onSetFolderCornerRadiusDp = { viewModel.setDrawerFolderCornerRadiusDp(it) },
                        onResetFolderStyle = { viewModel.resetDrawerFolderStyle() },
                        onCustomizeCategoryBackdrop = { _, _ ->
                            if (!preferences.homeLayoutLocked) {
                                onOpenSettingsSection(SettingsTab.APP_DRAWER, "drawer_category_bg_card")
                            }
                        },
                        isExternalCustomizeOpen = customizeTarget != null,
                        onOpenSettings = {
                            onOpenSettings(SettingsTab.APP_DRAWER)
                        },
                        onDismissHelpTip = viewModel::dismissHelpTip,
                        onTopExitZoneBottomChanged = {},
                        isDraggingApp = (draggingApp != null || draggingDrawerCategory != null) && draggingFromDrawer,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val pageOffset = abs(
                                    (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                                ).coerceIn(0f, 1f)
                                val pageScale = 1f - (0.03f * pageOffset)
                                scaleX = pageScale
                                scaleY = pageScale
                            }
                            .testTag("drawer_last_page")
                    )
                    return@HorizontalPager
                }
                val homePageIdx = page.coerceIn(0, (homePages.size - 1).coerceAtLeast(0))
                val pageSlots = homePages.getOrElse(homePageIdx) { emptyList() }
                val pageWidgets = remember(preferences.widgets, homePageIdx) {
                    preferences.widgets.filter { it.pageIndex == homePageIdx }
                }

                    val nestedScrollState = remember {
                        object {
                            var upwardDragPx: Float = 0f
                            var downwardDragPx: Float = 0f
                        }
                    }

                    val homeNestedScrollConnection = remember {
                        object : NestedScrollConnection {
                            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                                if (latestAnyWidgetEditing) return Offset.Zero
                                val currentProgress = currentDrawerProgress()
                                if (source == NestedScrollSource.UserInput && currentProgress > 0f) {
                                    nestedScrollState.downwardDragPx = 0f
                                    nestedScrollState.upwardDragPx =
                                        (nestedScrollState.upwardDragPx - available.y).coerceAtLeast(0f)
                                    val deltaProgress = -available.y / latestDragDistanceToOpenPx
                                    val target = (currentProgress + deltaProgress).coerceIn(0f, 1f)
                                    snapDrawerProgress(target)
                                    return Offset(0f, available.y)
                                }
                                return Offset.Zero
                            }

                            override fun onPostScroll(
                                consumed: Offset,
                                available: Offset,
                                source: NestedScrollSource
                            ): Offset {
                                if (source != NestedScrollSource.UserInput || latestAnyWidgetEditing) return Offset.Zero
                                if (abs(available.y) <= abs(available.x) * 1.15f) return Offset.Zero
                                return when {
                                    available.y < 0f -> {
                                        if (nestedScrollState.downwardDragPx > 0f) {
                                            nestedScrollState.downwardDragPx =
                                                (nestedScrollState.downwardDragPx + available.y).coerceAtLeast(0f)
                                        } else if (latestSwipeUpAction.action == GestureAction.OPEN_DRAWER) {
                                            val currentProgress = currentDrawerProgress()
                                            val deltaProgress = -available.y / latestDragDistanceToOpenPx
                                            val target = (currentProgress + deltaProgress).coerceIn(0f, 1f)
                                            nestedScrollState.upwardDragPx += -available.y
                                            snapDrawerProgress(target)
                                        } else {
                                            nestedScrollState.upwardDragPx += -available.y
                                        }
                                        Offset(0f, available.y)
                                    }
                                    available.y > 0f && currentDrawerProgress() == 0f -> {
                                        if (nestedScrollState.upwardDragPx > 0f) {
                                            nestedScrollState.upwardDragPx =
                                                (nestedScrollState.upwardDragPx - available.y).coerceAtLeast(0f)
                                        } else {
                                            nestedScrollState.downwardDragPx += available.y
                                        }
                                        Offset(0f, available.y)
                                    }
                                    else -> Offset.Zero
                                }
                            }

                            override suspend fun onPreFling(available: Velocity): Velocity {
                                val progress = currentDrawerProgress()
                                val upPx = nestedScrollState.upwardDragPx
                                val downPx = nestedScrollState.downwardDragPx
                                nestedScrollState.upwardDragPx = 0f
                                nestedScrollState.downwardDragPx = 0f
                                if (upPx <= 0f && downPx <= 0f && !isDrawerDragInProgress) {
                                    return Velocity.Zero
                                }
                                if (progress > 0f) {
                                    val endedMovingDown = available.y > 260f
                                    if (!endedMovingDown &&
                                        (progress >= 0.055f ||
                                            (upPx >= latestSwipeUpTriggerDistancePx && progress > 0.01f) ||
                                            available.y < -110f)
                                    ) {
                                        openDrawerWithVelocity(available.y)
                                    } else {
                                        closeDrawerWithVelocity(available.y)
                                    }
                                    return available
                                }
                                isDrawerDragInProgress = false
                                if (latestSwipeUpAction.action != GestureAction.OPEN_DRAWER &&
                                    (upPx >= latestSwipeUpTriggerDistancePx || (available.y < -110f && upPx > 6f))
                                ) {
                                    latestExecuteGestureAction(latestSwipeUpAction)
                                    return available
                                }
                                if (downPx >= latestSwipeDownThresholdPx || (available.y > 400f && downPx > 12f)) {
                                    latestExecuteGestureAction(latestSwipeDownAction)
                                    return available
                                }
                                return Velocity.Zero
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val pageOffset = abs(
                                    (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                                ).coerceIn(0f, 1f)
                                val pageScale = 1f - (0.03f * pageOffset)
                                scaleX = pageScale
                                scaleY = pageScale
                            }
                            .pointerInput(multiTouchPanThresholdPx) {
                                awaitEachGesture {
                                    var zoom = 1f
                                    var panY = 0f
                                    var multiTouchActive = false
                                    var triggered = false
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val pressedCount = event.changes.count { it.pressed }
                                        if (pressedCount >= 2) {
                                            multiTouchActive = true
                                            if (!triggered) {
                                                zoom *= event.calculateZoom()
                                                panY += event.calculatePan().y
                                                when {
                                                    zoom <= 0.80f -> {
                                                        triggered = true
                                                        latestExecuteGestureAction(latestPinchInAction)
                                                    }
                                                    zoom >= 1.24f -> {
                                                        triggered = true
                                                        latestExecuteGestureAction(latestPinchOutAction)
                                                    }
                                                    panY <= -multiTouchPanThresholdPx -> {
                                                        triggered = true
                                                        latestExecuteGestureAction(latestTwoFingerSwipeUpAction)
                                                    }
                                                    panY >= multiTouchPanThresholdPx -> {
                                                        triggered = true
                                                        latestExecuteGestureAction(latestTwoFingerSwipeDownAction)
                                                    }
                                                }
                                            }
                                            event.changes.forEach { it.consume() }
                                        } else if (multiTouchActive) {
                                            event.changes.forEach { it.consume() }
                                        }
                                        if (pressedCount == 0) break
                                    }
                                }
                            }
                            .nestedScroll(homeNestedScrollConnection)
                            .homeVerticalSwipeGesture(
                                allowSwipeDown = true,
                                getDragDistanceToOpenPx = { latestDragDistanceToOpenPx },
                                getUpwardSlopPx = { latestUpwardSlopPx },
                                getDownwardSlopPx = { latestDownwardSlopPx },
                                getHorizontalYieldSlopPx = { latestHorizontalYieldSlopPx },
                                getSwipeUpTriggerDistancePx = { latestSwipeUpTriggerDistancePx },
                                getSwipeDownThresholdPx = { latestSwipeDownThresholdPx },
                                isEnabled = { latestHomePageSwipeEnabled },
                                getSwipeUpAction = { latestSwipeUpAction },
                                getSwipeDownAction = { latestSwipeDownAction },
                                getCurrentDrawerProgress = ::currentDrawerProgress,
                                onSnapDrawerProgress = ::snapDrawerProgress,
                                onDragStateChanged = { active -> isDrawerDragInProgress = active },
                                onOpenDrawer = ::openDrawerWithVelocity,
                                onCloseDrawer = ::closeDrawerWithVelocity,
                                onExecuteGestureAction = { binding -> latestExecuteGestureAction(binding) }
                            )
                    ) {
                        HomeScreen(
                            pageIndex = homePageIdx,
                            pageSlots = pageSlots,
                            pageWidgets = pageWidgets,
                            preferences = preferences,
                            appsByKey = appsByKey,
                            externalIconMap = externalIconMap,
                            widgetController = viewModel.widgetController,
                            bottomClearanceDp = with(density) { bottomBarHeightPx.toDp() },
                            onLaunchApp = { app ->
                                launchAppWithAnimation(app)
                            },
                            onLongPressApp = { app, anchor ->
                                if (!preferences.homeLayoutLocked) {
                                    contextMenuApp = app
                                    contextMenuAnchor = anchor
                                    contextMenuFolderId = null
                                    contextMenuOrigin = AppContextMenuOrigin.HOME_GRID
                                    contextMenuPageIndex = homePageIdx
                                    contextMenuIconBounds = null
                                }
                            },
                            onLongPressAppWithBounds = { app, anchor, iconBounds ->
                                if (!preferences.homeLayoutLocked) {
                                    contextMenuApp = app
                                    contextMenuAnchor = anchor
                                    contextMenuFolderId = null
                                    contextMenuOrigin = AppContextMenuOrigin.HOME_GRID
                                    contextMenuPageIndex = homePageIdx
                                    contextMenuIconBounds = iconBounds
                                }
                            },
                            contextMenuAppKey = if (!preferences.homeLayoutLocked &&
                                contextMenuOrigin == AppContextMenuOrigin.HOME_GRID &&
                                contextMenuPageIndex == homePageIdx
                            ) {
                                contextMenuApp?.key
                            } else {
                                null
                            },
                            onRemoveContextApp = { app ->
                                if (!preferences.homeLayoutLocked) {
                                    removeAppFromContextMenu(
                                        app = app,
                                        origin = AppContextMenuOrigin.HOME_GRID,
                                        pageIndex = homePageIdx,
                                        folderId = null
                                    )
                                }
                            },
                            onOpenHomeFolder = { folder ->
                                activeHomeFolderId = folder.id
                            },
                            onLongPressHomeFolder = { folder, bounds ->
                                if (!preferences.homeLayoutLocked) {
                                    val anchor = bounds?.let { Offset(it.left + it.width / 2f, it.top + it.height / 2f) } ?: Offset.Zero
                                    folderPopupTarget = folder to anchor
                                }
                            },
                            onLongPressEmptySpace = {
                                if (!preferences.homeLayoutLocked) {
                                    showPageManager = true
                                }
                            },
                            onDoubleTapEmptySpace = { executeGestureAction(preferences.doubleTapAction) },
                            onGoogleSearchClick = handleSearchBarClick,
                            onUpdateQuickNote = viewModel::updateQuickNote,
                            onUpdateWidget = { updated -> viewModel.updateWidgetItem(updated.id) { updated } },
                            onClearQuickNote = { viewModel.updateQuickNote("") },
                            onSetWidgetGridBounds = viewModel::setWidgetGridBounds,
                            onToggleWidgetBackground = { widget ->
                                if (!preferences.homeLayoutLocked) {
                                    viewModel.toggleWidgetBackground(widget.id)
                                }
                            },
                            onOpenWidgetBackground = { widget, bounds ->
                                if (!preferences.homeLayoutLocked) {
                                    customizeTarget = CustomizeTarget.Widget(widget.id, bounds)
                                }
                            },
                            onRemoveWidgetBackground = { widget ->
                                if (!preferences.homeLayoutLocked) {
                                    viewModel.setWidgetItemBackgroundEnabled(widget.id, false)
                                }
                            },
                            onSyncBackgrounds = {
                                if (!preferences.homeLayoutLocked) {
                                    viewModel.syncAllBackgrounds()
                                }
                            },
                            onOpenWidgetSettings = { widget ->
                                if (!preferences.homeLayoutLocked) {
                                    builtInSettingsWidgetId = widget.id
                                }
                            },
                            onRemoveWidget = { widget ->
                                if (!preferences.homeLayoutLocked) {
                                    viewModel.removeWidget(widget)
                                }
                            },
                            onAnyWidgetEditingChanged = { editing ->
                                anyWidgetEditing = if (preferences.homeLayoutLocked) false else editing
                            },
                            draggingApp = draggingApp,
                            draggingFolder = activeDraggedFolderPreview,
                            draggingWidget = draggingWidget,
                            isDraggingFromDrawer = draggingFromDrawer,
                            dragPositionInRoot = if (isDraggingAny && !isHoveringTrash) dragPositionInRoot else null,
                            dockContainerBounds = dockContainerBounds,
                            dockSlotBounds = dockSlotBoundsMap.toMap(),
                            onStartAppDrag = { app, globalPos ->
                                if (!preferences.homeLayoutLocked) {
                                    draggingFromDrawer = false
                                    draggingFromDock = false
                                    draggingSourceHomePageIndex = homePageIdx
                                    draggingApp = app
                                    dragPositionInRoot = globalPos
                                }
                            },
                            onUpdateAppDrag = { globalPos ->
                                if (!preferences.homeLayoutLocked) {
                                    dragPositionInRoot = globalPos
                                }
                            },
                            onEndAppDrag = { cancelled ->
                                finishActiveDrag(cancelled)
                            },
                            onStartFolderDrag = { folder, globalPos ->
                                if (!preferences.homeLayoutLocked) {
                                    draggingFolder = folder
                                    dragPositionInRoot = globalPos
                                }
                            },
                            onUpdateFolderDrag = { globalPos ->
                                if (!preferences.homeLayoutLocked) {
                                    dragPositionInRoot = globalPos
                                }
                            },
                            onEndFolderDrag = { _ ->
                                finishActiveDrag(false)
                            },
                            onStartWidgetDrag = { widget, globalPos ->
                                if (!preferences.homeLayoutLocked) {
                                    draggingWidget = widget
                                    dragPositionInRoot = globalPos
                                    hoveredWidgetDropCell = Triple(homePageIdx, widget.cellCol, widget.cellRow)
                                }
                            },
                            onUpdateWidgetDrag = { globalPos ->
                                if (!preferences.homeLayoutLocked) {
                                    dragPositionInRoot = globalPos
                                }
                            },
                            onEndWidgetDrag = { cancelled ->
                                finishActiveDrag(cancelled)
                            },
                            onHoveredDropTargetChanged = { target ->
                                if (homePageIdx == activeHomePageIndex) {
                                    hoveredDropTarget = target
                                }
                            },
                            onHoveredWidgetDropChanged = { pageIdx, col, row, _ ->
                                if (pageIdx == activeHomePageIndex) {
                                    hoveredWidgetDropCell = Triple(pageIdx, col, row)
                                }
                            },
                            onWidgetGridMetricsChanged = { metrics ->
                                widgetGridMetricsMap[metrics.pageIndex] = metrics
                            },
                            onHomeSlotBoundsChanged = { pageIdx, target, rect ->
                                val pageMap = homeSlotBoundsMap.getOrPut(pageIdx) { HashMap() }
                                if (rect != null) {
                                    pageMap[target] = rect
                                } else {
                                    pageMap.remove(target)
                                }
                            },
                            isActivePage = (homePageIdx == activeHomePageIndex),
                            isPagerSettled = !pagerState.isScrollInProgress
                        )
                    }
            }

            // Stationary Dock + Page Dots + Bottom Search Bar (slides cleanly in 1:1 lockstep with Home when Google Discover opens)
            val isFeedMostlyOpen by remember {
                derivedStateOf { feedOverlayProgress > 0.5f }
            }
            val isDrawerPagePastHalf by remember {
                derivedStateOf { drawerPageProgress > 0.5f }
            }
            val latestBlockBottomBarOnDrawerPage by rememberUpdatedState(
                !isDraggingAny && isDrawerPagePastHalf
            )
            if (isHomeBottomBarMounted) {
                StationaryHomeBottomBar(
                    activeHomePageIndex = if (hasFeedPage && isFeedMostlyOpen) -1 else activeHomePageIndex,
                    homePageCount = homePages.size,
                    preferences = preferences,
                    appsByKey = appsByKey,
                    externalIconMap = externalIconMap,
                    draggingApp = draggingApp,
                    hoveredDropTarget = if (isHoveringTrash) null else hoveredDropTarget,
                    initialDockPageIndex = viewModel.getRememberedDockPageIndex(),
                    onDockPageChanged = { dockPage -> viewModel.saveDockPageIndex(dockPage) },
                    showDrawerPageDot = drawerAsLastPage,
                    isDrawerPageActive = isOnDrawerPage,
                    onSelectHomePage = { targetHomeIdx ->
                        if (targetHomeIdx != -1) {
                            val safeTarget = targetHomeIdx.coerceIn(0, (totalPageCount - 1).coerceAtLeast(0))
                            pendingHomePageTarget = safeTarget
                            if (!drawerAsLastPage || safeTarget < homePageCount) {
                                activeHomePageIndex = safeTarget
                                viewModel.saveHomePageIndex(safeTarget)
                            }
                        }
                        coroutineScope.launch {
                            if (targetHomeIdx == -1) {
                                if (hasFeedPage) {
                                    if (pagerState.currentPage != 0) {
                                        pagerState.animateScrollToPage(0, animationSpec = SmoothPageScrollSpec)
                                    }
                                    if (feedBridge.isServiceConnected && feedBridge.isOverlayAvailable) {
                                        val opened = onOpenNativeFeedOverlay()
                                        if (!opened) {
                                            StillFeedBridgeClient.openGoogleApp(context)
                                        } else {
                                            val attemptId = ++activeFeedOpenAttemptId
                                            feedOpenVerifyJob?.cancel()
                                            feedOpenVerifyJob = coroutineScope.launch {
                                                delay(360L)
                                                if (attemptId == activeFeedOpenAttemptId &&
                                                    !latestIsFeedDragging &&
                                                    latestHasWindowFocus &&
                                                    feedOverlayProgress < 0.15f
                                                ) {
                                                    StillFeedBridgeClient.openGoogleApp(context)
                                                }
                                            }
                                        }
                                    } else {
                                        if (!feedBridge.isServiceConnected && !feedBridge.isConnecting) {
                                            onReconnectFeed()
                                        }
                                        StillFeedBridgeClient.openGoogleApp(context)
                                    }
                                }
                            } else {
                                if (feedOverlayProgress > 0.01f) {
                                    closeFeedOverlay()
                                }
                                val safeTarget = targetHomeIdx.coerceIn(0, (totalPageCount - 1).coerceAtLeast(0))
                                try {
                                    pagerState.animateScrollToPage(safeTarget, animationSpec = SmoothPageScrollSpec)
                                } finally {
                                    if (pendingHomePageTarget == safeTarget) {
                                        pendingHomePageTarget = null
                                    }
                                }
                            }
                        }
                    },
                    onOpenDrawerClick = ::openDrawer,
                    onGoogleSearchClick = handleSearchBarClick,
                    onCustomizeDock = { bounds ->
                        if (!preferences.homeLayoutLocked) {
                            customizeTarget = CustomizeTarget.Dock(bounds)
                        }
                    },
                    anyWidgetEditing = anyWidgetEditing,
                    onLongPressEmptySpace = {
                        if (!preferences.homeLayoutLocked && !isOnDrawerPage) {
                            showPageManager = true
                        }
                    },
                    onDoubleTapEmptySpace = {
                        if (!isOnDrawerPage) {
                            executeGestureAction(preferences.doubleTapAction)
                        }
                    },
                    onLaunchApp = { app ->
                        launchAppWithAnimation(app)
                    },
                    onLongPressApp = { app, anchor ->
                        if (!preferences.homeLayoutLocked) {
                            contextMenuApp = app
                            contextMenuAnchor = anchor
                            contextMenuFolderId = null
                            contextMenuOrigin = AppContextMenuOrigin.DOCK
                            contextMenuIconBounds = null
                        }
                    },
                    onLongPressAppWithBounds = { app, anchor, iconBounds ->
                        if (!preferences.homeLayoutLocked) {
                            contextMenuApp = app
                            contextMenuAnchor = anchor
                            contextMenuFolderId = null
                            contextMenuOrigin = AppContextMenuOrigin.DOCK
                            contextMenuIconBounds = iconBounds
                        }
                    },
                    contextMenuAppKey = if (!preferences.homeLayoutLocked &&
                        contextMenuOrigin == AppContextMenuOrigin.DOCK
                    ) {
                        contextMenuApp?.key
                    } else {
                        null
                    },
                    onRemoveContextApp = { app ->
                        if (!preferences.homeLayoutLocked) {
                            removeAppFromContextMenu(
                                app = app,
                                origin = AppContextMenuOrigin.DOCK,
                                pageIndex = activeHomePageIndex,
                                folderId = null
                            )
                        }
                    },
                    onStartAppDrag = { app, globalPos ->
                        if (!preferences.homeLayoutLocked) {
                            draggingFromDrawer = false
                            draggingFromDock = true
                            draggingSourceHomePageIndex = null
                            draggingApp = app
                            dragPositionInRoot = globalPos
                        }
                    },
                    onUpdateAppDrag = { globalPos ->
                        if (!preferences.homeLayoutLocked) {
                            dragPositionInRoot = globalPos
                        }
                    },
                    onEndAppDrag = { cancelled ->
                        finishActiveDrag(cancelled)
                    },
                    onDockSlotBoundsChanged = { slot, rect ->
                        dockSlotBoundsMap[slot] = rect
                    },
                    onDockContainerBoundsChanged = { rect ->
                        dockContainerBounds = rect
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    if (latestBlockHomeUnderDrawer || latestBlockBottomBarOnDrawerPage) {
                                        event.changes.forEach { it.consume() }
                                    }
                                    if (event.changes.none { it.pressed }) break
                                }
                            }
                        }
                        .onSizeChanged { size ->
                            if (!isDraggingAny || bottomBarHeightPx == 0) {
                                bottomBarHeightPx = size.height
                            }
                        }
                        .homeVerticalSwipeGesture(
                            allowSwipeDown = false,
                            getDragDistanceToOpenPx = { latestDragDistanceToOpenPx },
                            getUpwardSlopPx = { latestUpwardSlopPx },
                            getDownwardSlopPx = { latestDownwardSlopPx },
                            getHorizontalYieldSlopPx = { latestHorizontalYieldSlopPx },
                            getSwipeUpTriggerDistancePx = { latestSwipeUpTriggerDistancePx },
                            getSwipeDownThresholdPx = { latestSwipeDownThresholdPx },
                            isEnabled = { latestBottomBarSwipeEnabled },
                            getSwipeUpAction = { latestSwipeUpAction },
                            getSwipeDownAction = { latestSwipeDownAction },
                            getCurrentDrawerProgress = ::currentDrawerProgress,
                            onSnapDrawerProgress = ::snapDrawerProgress,
                            onDragStateChanged = { active -> isDrawerDragInProgress = active },
                            onOpenDrawer = ::openDrawerWithVelocity,
                            onCloseDrawer = ::closeDrawerWithVelocity,
                            onExecuteGestureAction = { binding -> latestExecuteGestureAction(binding) }
                        )
                        .graphicsLayer {
                            val p = if (isDraggingAny) 0f else currentDrawerProgress().coerceIn(0f, 1f)
                            val dp = if (isDraggingAny) 0f else drawerPageProgress
                            val scale = (1f - (p * 0.04f)) * (1f - (dp * 0.04f))
                            scaleX = scale
                            scaleY = scale
                            alpha = if (hideHomeBehindFolder) {
                                0f
                            } else {
                                (1f - (p * 1.45f)).coerceIn(0f, 1f) * (1f - (dp * 1.35f)).coerceIn(0f, 1f)
                            }
                            translationY = dp * with(density) { 28.dp.toPx() }
                            translationX = feedOverlayProgress * containerWidthPx
                        }
                )
            }
            }

            // Minimalist App Drawer overlay driven smoothly by drawerProgress (0f..1f) without per-frame recomposition
            val isDraggingAnyFromDrawer = (draggingApp != null || draggingDrawerCategory != null) && draggingFromDrawer
            val isDrawerMounted by remember(isDraggingAnyFromDrawer) {
                derivedStateOf {
                    currentDrawerProgress() > 0.002f || isDrawerDragInProgress || isDraggingAnyFromDrawer
                }
            }
            val drawerTopExitZoneBottomYState = remember { mutableFloatStateOf(0f) }
            var isDrawerScrollAtTop by remember { mutableStateOf(true) }
            LaunchedEffect(preferences.drawerSearchAtBottom) {
                drawerTopExitZoneBottomYState.floatValue = 0f
            }
            if (isDrawerMounted) {
                val drawerDragDistancePx = (containerHeightPx * 0.34f)
                    .coerceIn(220f, with(density) { 300.dp.toPx() })
                val drawerCloseDistancePx = with(density) { 56.dp.toPx() }
                val statusBarTopPx = WindowInsets.statusBars.getTop(density).toFloat()
                val fallbackTopExitBottomPx = statusBarTopPx + with(density) {
                    if (preferences.drawerSearchAtBottom) 52.dp.toPx() else 128.dp.toPx()
                }
                val focusManager = LocalFocusManager.current
                val keyboardController = LocalSoftwareKeyboardController.current
                val latestStatusBarTopPx by rememberUpdatedState(statusBarTopPx)
                val latestFallbackTopExitBottomPx by rememberUpdatedState(fallbackTopExitBottomPx)
                val allowBodySwipeDown = isDrawerScrollAtTop
                val latestAllowBodySwipeDown by rememberUpdatedState(allowBodySwipeDown)
                val latestDrawerDragDistancePx by rememberUpdatedState(drawerDragDistancePx)
                val latestDrawerCloseDistancePx by rememberUpdatedState(drawerCloseDistancePx)
                val latestIsDraggingAppFromDrawer by rememberUpdatedState(isDraggingAnyFromDrawer)
                val latestDrawerActiveFolderId by rememberUpdatedState(drawerActiveFolderId)
                val latestFocusManager by rememberUpdatedState(focusManager)
                val latestKeyboardController by rememberUpdatedState(keyboardController)

                // Stationary (un-translated) wrapper so top & at-top swipe-down coordinates & velocity never drift
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            val slop = viewConfiguration.touchSlop
                            awaitEachGesture {
                                val down = awaitFirstDown(
                                    requireUnconsumed = false,
                                    pass = PointerEventPass.Initial
                                )
                                if (latestIsDraggingAppFromDrawer || latestIsDraggingAny || latestDrawerActiveFolderId != null) {
                                    return@awaitEachGesture
                                }
                                if (currentDrawerProgress() <= 0.05f) {
                                    return@awaitEachGesture
                                }
                                // Engage for touches in top exit zone OR body in horizontal clean grid when already at top
                                val measuredTopExit = drawerTopExitZoneBottomYState.floatValue
                                val effectiveTopExitBottom = if (measuredTopExit > latestStatusBarTopPx + 12f) {
                                    measuredTopExit
                                } else {
                                    latestFallbackTopExitBottomPx
                                }
                                val inTopExitZone = down.position.y < effectiveTopExitBottom - 1f
                                if (!inTopExitZone && !latestAllowBodySwipeDown) {
                                    return@awaitEachGesture
                                }

                                val startPos = down.position
                                var lastPos = down.position
                                var draggingDown = false
                                var totalDownwardPx = 0f
                                var settled = false
                                val velocityTracker = VelocityTracker()
                                velocityTracker.addPosition(down.uptimeMillis, down.position)

                                fun applyDragDelta(deltaY: Float) {
                                    val next = (currentDrawerProgress() - (deltaY / latestDrawerDragDistancePx))
                                        .coerceIn(0f, 1f)
                                    snapDrawerProgress(next)
                                }

                                fun settleDrag(velocityY: Float) {
                                    if (settled) return
                                    settled = true
                                    val current = currentDrawerProgress()
                                    val shouldClose = (current < 0.84f && velocityY >= -200f) ||
                                        (totalDownwardPx >= latestDrawerCloseDistancePx && velocityY >= -200f) ||
                                        (velocityY > 300f && totalDownwardPx > slop)
                                    if (shouldClose) {
                                        latestKeyboardController?.hide()
                                        latestFocusManager.clearFocus(force = true)
                                        closeDrawerWithVelocity(velocityY)
                                    } else {
                                        openDrawerWithVelocity(velocityY)
                                    }
                                }

                                try {
                                    while (true) {
                                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                        if (event.changes.count { it.pressed } > 1) {
                                            if (draggingDown) {
                                                val vy = runCatching { velocityTracker.calculateVelocity().y }.getOrDefault(0f)
                                                settleDrag(vy)
                                            }
                                            break
                                        }
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        velocityTracker.addPosition(change.uptimeMillis, change.position)

                                        if (!change.pressed) {
                                            val releaseDy = change.position.y - startPos.y
                                            val releaseDx = change.position.x - startPos.x
                                            if (draggingDown) {
                                                val finalDy = change.position.y - lastPos.y
                                                lastPos = change.position
                                                totalDownwardPx = releaseDy.coerceAtLeast(0f)
                                                if (finalDy != 0f) {
                                                    applyDragDelta(finalDy)
                                                }
                                                change.consume()
                                            } else if (
                                                releaseDy > slop &&
                                                releaseDy > abs(releaseDx) * 1.15f
                                            ) {
                                                // Fast single-frame downward flick from top
                                                draggingDown = true
                                                totalDownwardPx = releaseDy
                                                applyDragDelta(releaseDy)
                                                change.consume()
                                            }
                                            break
                                        }

                                        if (!draggingDown) {
                                            if (change.isConsumed || latestIsDraggingAppFromDrawer || latestIsDraggingAny) {
                                                break
                                            }
                                            if ((change.uptimeMillis - down.uptimeMillis) >= (viewConfiguration.longPressTimeoutMillis * 0.65f)) {
                                                break
                                            }
                                            val totalDy = change.position.y - startPos.y
                                            val totalDx = change.position.x - startPos.x
                                            // Ignore upward swipes and clearly horizontal drags
                                            if (totalDy < -slop) {
                                                break
                                            }
                                            if (abs(totalDx) > slop * 1.5f && abs(totalDx) > abs(totalDy) * 1.35f) {
                                                break
                                            }
                                            if (totalDy > slop && totalDy > abs(totalDx) * 1.15f) {
                                                draggingDown = true
                                                change.consume()
                                                latestKeyboardController?.hide()
                                                latestFocusManager.clearFocus(force = true)
                                                val initialDelta = (change.position.y - lastPos.y).coerceAtLeast(0f)
                                                lastPos = change.position
                                                totalDownwardPx = totalDy
                                                if (initialDelta > 0f) {
                                                    applyDragDelta(initialDelta)
                                                }
                                            }
                                        } else {
                                            change.consume()
                                            val deltaY = change.position.y - lastPos.y
                                            lastPos = change.position
                                            totalDownwardPx = (change.position.y - startPos.y).coerceAtLeast(0f)
                                            if (deltaY != 0f) {
                                                applyDragDelta(deltaY)
                                            }
                                        }
                                    }

                                    if (draggingDown && !settled) {
                                        val vy = runCatching { velocityTracker.calculateVelocity().y }.getOrDefault(0f)
                                        settleDrag(vy)
                                    }
                                } finally {
                                    if (draggingDown && !settled) {
                                        settleDrag(0f)
                                    }
                                }
                            }
                        }
                ) {
                    AppDrawerScreen(
                        apps = installedApps,
                        preferences = preferences,
                        externalIconMap = externalIconMap,
                        listState = drawerListState,
                        gridState = drawerGridState,
                        folderGridState = drawerFolderGridState,
                        savedHorizontalPage = drawerHorizontalPage,
                        onHorizontalPageChanged = { drawerHorizontalPage = it },
                        activeFolderId = drawerActiveFolderId,
                        onActiveFolderIdChange = { drawerActiveFolderId = it },
                        isDrawerBeingPulled = {
                            !isDraggingAnyFromDrawer && isDrawerDragInProgress && currentDrawerProgress() < 0.999f
                        },
                        onDragDrawerDelta = { deltaY ->
                            if (!isDraggingAnyFromDrawer) {
                                val next = (currentDrawerProgress() - (deltaY / drawerDragDistancePx)).coerceIn(0f, 1f)
                                snapDrawerProgress(next)
                            }
                        },
                        onSettleDrawerAfterDrag = { velocityY ->
                            if (!isDraggingAnyFromDrawer) {
                                val current = currentDrawerProgress()
                                val shouldClose = (current < 0.84f && velocityY >= -200f) ||
                                    (velocityY > 300f && current < 0.995f)
                                if (shouldClose) {
                                    closeDrawerWithVelocity(velocityY)
                                } else {
                                    openDrawerWithVelocity(velocityY)
                                }
                            }
                        },
                        onLaunchApp = { app ->
                            closeDrawer()
                            launchAppWithAnimation(app)
                        },
                        onLongPressApp = { app, anchor ->
                            contextMenuApp = app
                            contextMenuAnchor = anchor
                            contextMenuFolderId = null
                            contextMenuOrigin = AppContextMenuOrigin.DRAWER
                            contextMenuIconBounds = null
                        },
                        onStartAppDrag = { app, globalPos ->
                            if (!preferences.homeLayoutLocked) {
                                draggingFromDrawer = true
                                draggingFromDock = false
                                draggingSourceHomePageIndex = null
                                draggingApp = app
                                dragPositionInRoot = globalPos
                                hoveredDropTarget = null
                                snapDrawerClosedImmediately()
                            }
                        },
                        onUpdateAppDrag = { globalPos ->
                            if (!preferences.homeLayoutLocked) {
                                dragPositionInRoot = globalPos
                            }
                        },
                        onEndAppDrag = { cancelled ->
                            finishActiveDrag(cancelled)
                        },
                        onStartCategoryDrag = { category, globalPos ->
                            if (!preferences.homeLayoutLocked) {
                                draggingFromDrawer = true
                                draggingFromDock = false
                                draggingSourceHomePageIndex = null
                                draggingDrawerCategory = category
                                dragPositionInRoot = globalPos
                                hoveredDropTarget = null
                                snapDrawerClosedImmediately()
                            }
                        },
                        onUpdateCategoryDrag = { globalPos ->
                            if (!preferences.homeLayoutLocked) {
                                dragPositionInRoot = globalPos
                            }
                        },
                        onEndCategoryDrag = { cancelled ->
                            finishActiveDrag(cancelled)
                        },
                        isDraggingCategory = draggingDrawerCategory != null,
                        onScrollAtTopChanged = { atTop ->
                            isDrawerScrollAtTop = atTop
                        },
                        onCreateDrawerFolder = viewModel::createDrawerFolder,
                        onUpdateDrawerFolder = viewModel::updateDrawerFolder,
                        onRenameDrawerFolder = viewModel::renameDrawerFolder,
                        onDeleteDrawerFolder = viewModel::deleteDrawerFolder,
                        onResetDrawerFolders = viewModel::resetDrawerFoldersToAuto,
                        onCustomizeDrawerSearchBar = { bounds ->
                            if (!preferences.homeLayoutLocked) {
                                customizeTarget = CustomizeTarget.DrawerSearchBar(
                                    searchAtBottom = preferences.drawerSearchAtBottom,
                                    targetBoundsInRoot = bounds
                                )
                            }
                        },
                        onSetFolderColor = { viewModel.setDrawerFolderColorHex(it) },
                        onSetFolderBackgroundEnabled = { viewModel.setDrawerFolderBackgroundEnabled(it) },
                        onSetFolderBackgroundOpacity = { viewModel.setDrawerFolderBackgroundOpacity(it) },
                        onSetFolderBackgroundBlurDp = { viewModel.setDrawerFolderBackgroundBlurDp(it) },
                        onSetFolderSizeScale = viewModel::setDrawerFolderSizeScale,
                        onSetFolderCornerRadiusDp = { viewModel.setDrawerFolderCornerRadiusDp(it) },
                        onResetFolderStyle = { viewModel.resetDrawerFolderStyle() },
                        onCustomizeCategoryBackdrop = { _, _ ->
                            if (!preferences.homeLayoutLocked) {
                                closeDrawer()
                                onOpenSettingsSection(SettingsTab.APP_DRAWER, "drawer_category_bg_card")
                            }
                        },
                        isExternalCustomizeOpen = customizeTarget != null,
                        onOpenSettings = {
                            closeDrawer()
                            onOpenSettings(SettingsTab.APP_DRAWER)
                        },
                        onDismissHelpTip = viewModel::dismissHelpTip,
                        onTopExitZoneBottomChanged = { bottomY ->
                            if (bottomY > 0f && abs(drawerTopExitZoneBottomYState.floatValue - bottomY) > 1f) {
                                drawerTopExitZoneBottomYState.floatValue = bottomY
                            }
                        },
                        isDraggingApp = isDraggingAnyFromDrawer,
                        modifier = Modifier.graphicsLayer {
                            val p = if (isDraggingAnyFromDrawer) 1f else currentDrawerProgress().coerceIn(0f, 1f)
                            val scale = if (isDraggingAnyFromDrawer) 1f else 0.97f + (0.03f * p)
                            scaleX = scale
                            scaleY = scale
                            translationY = if (isDraggingAnyFromDrawer) 0f else (1f - p) * containerHeightPx
                            alpha = if (isDraggingAnyFromDrawer) 0f else (p * 1.2f).coerceIn(0f, 1f)
                        }
                    )
                }
            }

            // Subtle left/right edge page-switch pills when dragging an app or folder to the screen edge
            AnimatedVisibility(
                visible = isDraggingAny && isAtLeftEdge,
                enter = fadeIn(animationSpec = tween(140)),
                exit = fadeOut(animationSpec = tween(140)),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shadowElevation = 6.dp,
                    modifier = Modifier.testTag("drag_edge_indicator_left")
                ) {
                    Text(
                        text = if (activeHomePageIndex > 0) "‹ Page ${activeHomePageIndex}" else "+ Page",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
            AnimatedVisibility(
                visible = isDraggingAny && isAtRightEdge,
                enter = fadeIn(animationSpec = tween(140)),
                exit = fadeOut(animationSpec = tween(140)),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shadowElevation = 6.dp,
                    modifier = Modifier.testTag("drag_edge_indicator_right")
                ) {
                    Text(
                        text = if (activeHomePageIndex < homePages.lastIndex) "Page ${activeHomePageIndex + 2} ›" else "+ Page",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            // Floating top trash pill so accidental drags can be discarded or Home items removed cleanly
            AnimatedVisibility(
                visible = isDraggingAny,
                enter = fadeIn(animationSpec = tween(150)) + scaleIn(
                    initialScale = 0.88f,
                    animationSpec = tween(160)
                ),
                exit = fadeOut(animationSpec = tween(130)) + scaleOut(
                    targetScale = 0.88f,
                    animationSpec = tween(130)
                ),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 12.dp)
            ) {
                val trashScale by animateFloatAsState(
                    targetValue = if (isHoveringTrash) 1.08f else 1f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "trash_pill_scale"
                )
                val trashLabel = when {
                    draggingFromDrawer -> if (isHoveringTrash) "Drop to cancel" else "Cancel drag"
                    else -> if (isHoveringTrash) "Drop to remove" else "Remove"
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isHoveringTrash) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f)
                    },
                    contentColor = if (isHoveringTrash) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    border = BorderStroke(
                        width = if (isHoveringTrash) 1.5.dp else 1.dp,
                        color = if (isHoveringTrash) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                        }
                    ),
                    shadowElevation = if (isHoveringTrash) 12.dp else 6.dp,
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = trashScale
                            scaleY = trashScale
                        }
                        .onGloballyPositioned { coords ->
                            trashZoneBounds = coords.boundsInRoot()
                        }
                        .testTag("drag_trash_target")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = trashLabel,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = trashLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Floating wiggling dragged app icon overlay following user's finger across Home pages
            draggingApp?.let { dragged ->
                val rawKey = dragged.key.serialized()
                val override = preferences.appOverrides[rawKey]
                val displayLabel = override?.customLabel ?: dragged.label
                val extDrawable = externalIconMap["ComponentInfo{${dragged.key.packageName}/${dragged.key.activityName}}"]
                    ?: externalIconMap[dragged.key.packageName]
                val halfIconPx = with(density) { (preferences.iconSizeDp.dp * 0.6f).toPx() }
                val dragWiggleTransition = rememberInfiniteTransition(label = "floating_drag_wiggle")
                val dragWiggleAngle by dragWiggleTransition.animateFloat(
                    initialValue = -3.8f,
                    targetValue = 3.8f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 125, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "floating_drag_angle"
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (dragPositionInRoot.x - halfIconPx).roundToInt(),
                                y = (dragPositionInRoot.y - halfIconPx * 1.45f).roundToInt()
                            )
                        }
                        .graphicsLayer {
                            rotationZ = dragWiggleAngle
                            scaleX = 1.12f
                            scaleY = 1.12f
                            shadowElevation = 18f
                        }
                        .testTag("dragging_app_overlay")
                ) {
                    ThemedAppIcon(
                        app = dragged,
                        iconPackStyle = preferences.iconPackStyle,
                        size = preferences.iconSizeDp.dp,
                        override = override,
                        externalDrawable = extDrawable
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.inverseSurface,
                        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                        shadowElevation = 4.dp
                    ) {
                        Text(
                            text = displayLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Floating dragged Home Folder or Drawer Category overlay
            activeDraggedFolderPreview?.let { draggedFolder ->
                val halfPx = with(density) { (preferences.iconSizeDp.dp * 0.6f).toPx() }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (dragPositionInRoot.x - halfPx).roundToInt(),
                                y = (dragPositionInRoot.y - halfPx * 1.4f).roundToInt()
                            )
                        }
                        .testTag(
                            if (draggingDrawerCategory != null) "dragging_category_overlay"
                            else "dragging_folder_overlay"
                        )
                ) {
                    Text(
                        text = draggedFolder.name,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            // Floating dragged Widget overlay (follows finger seamlessly across Home pages)
            draggingWidget?.let { draggedWidget ->
                val widgetLabel = draggedWidget.providerLabel?.takeIf { it.isNotBlank() }
                    ?: when (draggedWidget.builtInType) {
                        BuiltInWidgetType.CLOCK -> "Clock"
                        BuiltInWidgetType.AT_A_GLANCE -> "At a Glance"
                        BuiltInWidgetType.QUICK_NOTE -> "Quick Note"
                        BuiltInWidgetType.DEVICE_VITALS -> "Device Vitals"
                        null -> "Widget"
                    }
                val ghostHalfW = with(density) { 84.dp.toPx() }
                val ghostHalfH = with(density) { 30.dp.toPx() }
                Surface(
                    shape = RoundedCornerShape(draggedWidget.cornerRadiusDp.coerceIn(10, 28).dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shadowElevation = 14.dp,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (dragPositionInRoot.x - ghostHalfW).roundToInt(),
                                y = (dragPositionInRoot.y - ghostHalfH * 1.6f).roundToInt()
                            )
                        }
                        .graphicsLayer {
                            scaleX = 1.04f
                            scaleY = 1.04f
                        }
                        .testTag("dragging_widget_ghost")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = widgetLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${draggedWidget.colSpan}×${draggedWidget.rowSpan}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                        )
                    }
                }
            }

            // Opened Home Screen Folder overlay with smooth spring bloom animation
            val activeHomeFolder = activeHomeFolderId?.let { preferences.homeFolders[it] }
            if (activeHomeFolder != null) {
                lastOpenedHomeFolder = activeHomeFolder
            }
            AnimatedVisibility(
                visible = activeHomeFolder != null,
                enter = fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)),
                exit = fadeOut(animationSpec = tween(180, easing = FastOutSlowInEasing))
            ) {
                val folderToShow = activeHomeFolder ?: lastOpenedHomeFolder
                if (folderToShow != null) {
                    val folderId = folderToShow.id
                    val folderApps = folderToShow.appKeys.mapNotNull { appsByKey[it] }
                    HomeFolderOverlay(
                        folder = folderToShow,
                        apps = folderApps,
                        preferences = preferences,
                        externalIconMap = externalIconMap,
                        onDismiss = { activeHomeFolderId = null },
                        onLaunchApp = { app ->
                            activeHomeFolderId = null
                            launchAppWithAnimation(app)
                        },
                        onLongPressApp = { app, anchor ->
                            if (!preferences.homeLayoutLocked) {
                                contextMenuApp = app
                                contextMenuAnchor = anchor
                                contextMenuFolderId = folderId
                                contextMenuOrigin = AppContextMenuOrigin.HOME_FOLDER
                                contextMenuIconBounds = null
                            }
                        },
                        onLongPressAppWithBounds = { app, anchor, iconBounds ->
                            if (!preferences.homeLayoutLocked) {
                                contextMenuApp = app
                                contextMenuAnchor = anchor
                                contextMenuFolderId = folderId
                                contextMenuOrigin = AppContextMenuOrigin.HOME_FOLDER
                                contextMenuIconBounds = iconBounds
                            }
                        },
                        contextMenuAppKey = if (!preferences.homeLayoutLocked &&
                            contextMenuOrigin == AppContextMenuOrigin.HOME_FOLDER &&
                            contextMenuFolderId == folderId
                        ) {
                            contextMenuApp?.key
                        } else {
                            null
                        },
                        onRemoveContextApp = { app ->
                            if (!preferences.homeLayoutLocked) {
                                removeAppFromContextMenu(
                                    app = app,
                                    origin = AppContextMenuOrigin.HOME_FOLDER,
                                    pageIndex = activeHomePageIndex,
                                    folderId = folderId
                                )
                            }
                        },
                        onDragAppOut = { app, _ ->
                            if (!preferences.homeLayoutLocked) {
                                activeHomeFolderId = null
                                viewModel.removeAppFromHomeFolder(
                                    folderId = folderId,
                                    appKey = app.key,
                                    placeOnHomePageIndex = activeHomePageIndex
                                )
                            }
                        },
                        isDraggingAppOut = draggingFromHomeFolderId != null,
                        onStartDragAppOut = { app, globalPos ->
                            if (!preferences.homeLayoutLocked) {
                                draggingFromHomeFolderId = folderId
                                draggingFromDrawer = false
                                draggingFromDock = false
                                draggingSourceHomePageIndex = null
                                draggingApp = app
                                dragPositionInRoot = globalPos
                                hoveredDropTarget = null
                            }
                        },
                        onUpdateDragAppOut = { globalPos ->
                            if (!preferences.homeLayoutLocked) {
                                dragPositionInRoot = globalPos
                            }
                        },
                        onEndDragAppOut = { cancelled ->
                            finishActiveDrag(cancelled)
                        },
                        onRenameFolder = { newName ->
                            if (!preferences.homeLayoutLocked) {
                                viewModel.renameHomeFolder(folderId, newName)
                            }
                        },
                        onSelectColor = { hex ->
                            if (!preferences.homeLayoutLocked) {
                                viewModel.setHomeFolderColor(folderId, hex)
                            }
                        },
                        onDissolveFolder = {
                            if (!preferences.homeLayoutLocked) {
                                activeHomeFolderId = null
                                viewModel.dissolveHomeFolder(folderId)
                            }
                        },
                        onCustomizeFolder = {
                            if (!preferences.homeLayoutLocked) {
                                activeHomeFolderId = null
                                onOpenSettingsSection(SettingsTab.HOME, "settings_home_folder_section")
                            }
                        },
                        onDismissHelpTip = viewModel::dismissHelpTip,
                        isInteractive = activeHomeFolder != null,
                        cardModifier = Modifier.animateEnterExit(
                            enter = scaleIn(
                                initialScale = 0.88f,
                                animationSpec = spring(dampingRatio = 0.82f, stiffness = 360f)
                            ),
                            exit = scaleOut(
                                targetScale = 0.90f,
                                animationSpec = tween(180, easing = FastOutSlowInEasing)
                            )
                        )
                    )
                }
            }

            // Spotlight Quick Search Overlay
            AnimatedVisibility(
                visible = showQuickSearch,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                QuickSearchOverlay(
                    apps = installedApps,
                    preferences = preferences,
                    externalIconMap = externalIconMap,
                    onLaunchApp = { app ->
                        launchAppWithAnimation(app)
                    },
                    onDismiss = { showQuickSearch = false },
                    onOpenSettingsTab = { tab ->
                        showQuickSearch = false
                        onOpenSettings(tab)
                    }
                )
            }

            // Built-in Google Search Popup fallback
            AnimatedVisibility(
                visible = showGoogleSearchPopup,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                GoogleSearchPopup(
                    searchHistory = preferences.googleSearchHistory,
                    onRecordSearch = viewModel::recordGoogleSearch,
                    onRemoveHistoryItem = viewModel::removeGoogleSearchHistoryItem,
                    onClearHistory = viewModel::clearGoogleSearchHistory,
                    onDismiss = { showGoogleSearchPopup = false }
                )
            }

            // Zoomed-Out Page Manager Overview (default on background long-press, with Wallpaper, Widgets, Icon Pack & Settings)
            if (showPageManager) {
                LaunchedEffect(Unit) {
                    viewModel.refreshExternalIconPacks()
                }
                PageManagerSheet(
                    preferences = preferences,
                    appsByKey = appsByKey,
                    externalIconPacks = externalIconPacks,
                    externalIconMap = externalIconMap,
                    homePages = homePages,
                    widgets = preferences.widgets,
                    activeHomePageIndex = activeHomePageIndex,
                    defaultHomePageIndex = preferences.safeDefaultHomePageIndex,
                    onDismiss = { showPageManager = false },
                    onJumpToPage = { idx ->
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(
                                idx.coerceIn(0, (totalPageCount - 1).coerceAtLeast(0)),
                                animationSpec = SmoothPageScrollSpec
                            )
                        }
                    },
                    onSetDefaultPage = viewModel::setDefaultHomePage,
                    onAddPage = {
                        viewModel.addHomePage { newIdx ->
                            edgeScrollSeq++
                            edgeScrollRequest = EdgeScrollRequest(
                                targetPage = newIdx,
                                snapFromPage = null,
                                seq = edgeScrollSeq
                            )
                        }
                    },
                    onDeletePage = { idx ->
                        viewModel.removeHomePage(idx)
                    },
                    onMovePage = viewModel::moveHomePage,
                    onSelectSystemIconPack = { viewModel.setIconPackStyle(IconPackStyle.SYSTEM) },
                    onSelectExternalIconPack = viewModel::setExternalIconPack,
                    onOpenIconPackSettings = { onOpenSettings(SettingsTab.APPEARANCE) },
                    onOpenWallpapers = { showWallpaperStylePopup = true },
                    onOpenWidgets = {
                        viewModel.refreshSystemWidgets()
                        showWidgetPicker = true
                    },
                    onOpenSettings = { onOpenSettings(SettingsTab.HOME) },
                    onToggleHomeLabels = { viewModel.setShowAppLabelsHome(!preferences.showAppLabelsHome) },
                    onToggleLockLayout = { viewModel.setHomeLayoutLocked(!preferences.homeLayoutLocked) },
                    onOpenThemes = { onOpenSettings(SettingsTab.APPEARANCE) }
                )
            }

            // Simplified anchored floating popup menu next to long-pressed Home Folder
            folderPopupTarget?.let { (folder, anchor) ->
                HomeFolderPopupMenu(
                    folder = folder,
                    anchorOffset = anchor,
                    onDismiss = { folderPopupTarget = null },
                    onOpenAndRename = { activeHomeFolderId = folder.id },
                    onCustomize = {
                        onOpenSettingsSection(SettingsTab.HOME, "settings_home_folder_section")
                    },
                    onDissolve = { viewModel.dissolveHomeFolder(folder.id) },
                    onDelete = { viewModel.deleteHomeFolder(folder.id) }
                )
            }

            // Simplified anchored floating popup menu next to long-pressed App icon
            contextMenuApp?.let { target ->
                val raw = target.key.serialized()
                val extDrawable = externalIconMap["ComponentInfo{${target.key.packageName}/${target.key.activityName}}"]
                    ?: externalIconMap[target.key.packageName]
                val hostFolderId = contextMenuFolderId
                AppIconPopupMenu(
                    app = target,
                    anchorOffset = contextMenuAnchor,
                    isPinnedHome = preferences.isPinnedOnAnyHomePage(raw),
                    isPinnedDock = raw in preferences.dockKeys,
                    isHidden = raw in preferences.hiddenKeys,
                    iconPackStyle = preferences.iconPackStyle,
                    override = preferences.appOverrides[raw],
                    externalDrawable = extDrawable,
                    onRemoveFromFolder = hostFolderId?.let { fId ->
                        {
                            viewModel.removeAppFromHomeFolder(
                                folderId = fId,
                                appKey = target.key,
                                placeOnHomePageIndex = activeHomePageIndex
                            )
                        }
                    },
                    anchorFallbackHeightDp = when (contextMenuOrigin) {
                        AppContextMenuOrigin.DRAWER -> (preferences.drawerIconSizeDp + 40).dp
                        AppContextMenuOrigin.DOCK -> (preferences.dockIconSizeDp + 16).dp
                        else -> (preferences.iconSizeDp + 38).dp
                    },
                    removeTargetBoundsInRoot = if (contextMenuOrigin != AppContextMenuOrigin.DRAWER) {
                        contextMenuIconBounds
                    } else {
                        null
                    },
                    onRemoveIconAction = if (contextMenuOrigin != AppContextMenuOrigin.DRAWER) {
                        {
                            removeAppFromContextMenu(
                                app = target,
                                origin = contextMenuOrigin,
                                pageIndex = contextMenuPageIndex,
                                folderId = hostFolderId
                            )
                        }
                    } else {
                        null
                    },
                    onDismiss = {
                        clearContextMenu()
                    },
                    onTogglePinHome = { viewModel.togglePinToHome(target.key, activeHomePageIndex) },
                    onTogglePinDock = { viewModel.togglePinToDock(target.key) },
                    onEditIconAndLabel = {
                        viewModel.loadActiveIconPackEntriesIfNeeded()
                        editAppAnchor = contextMenuAnchor
                        editAppTarget = target
                    },
                    onToggleHidden = { viewModel.toggleHideApp(target.key) }
                )
            }

            // Non-blocking floating App Icon & Label editor (docks away from the edited app icon)
            editAppTarget?.let { target ->
                val raw = target.key.serialized()
                val activePackLabel = remember(preferences.externalIconPackPackage, externalIconPacks) {
                    val pkg = preferences.externalIconPackPackage ?: return@remember null
                    externalIconPacks.firstOrNull { it.packageName == pkg }?.label ?: pkg
                }
                LaunchedEffect(target.key, preferences.externalIconPackPackage) {
                    viewModel.loadActiveIconPackEntriesIfNeeded()
                }
                EditAppIconDialog(
                    app = target,
                    currentOverride = preferences.appOverrides[raw],
                    activeExternalPackLabel = activePackLabel,
                    activePackEntries = activeIconPackEntries,
                    anchorOffset = editAppAnchor,
                    onDismiss = { editAppTarget = null },
                    onSave = { override -> viewModel.updateAppOverride(target.key, override) }
                )
            }

            // Non-blocking floating Customize panel (Widgets, Dock, Search Bar, Folders)
            customizeTarget?.let { target ->
                WidgetCustomizeSheet(
                    target = target,
                    preferences = preferences,
                    viewModel = viewModel,
                    onDissolveHomeFolder = { id ->
                        if (activeHomeFolderId == id) activeHomeFolderId = null
                        viewModel.dissolveHomeFolder(id)
                    },
                    onDeleteHomeFolder = { id ->
                        if (activeHomeFolderId == id) activeHomeFolderId = null
                        viewModel.deleteHomeFolder(id)
                    },
                    onOpenAppearanceTheme = onOpenAppearanceTheme,
                    onDismiss = { customizeTarget = null }
                )
            }
        }
        }

    // Home Empty Space Long-press Sheet (with Page Manager)
    if (showHomeActions) {
        HomeActionsSheet(
            onDismiss = { showHomeActions = false },
            onAddNewAppsToHome = {
                val added = viewModel.addNewAppsToHome(activeHomePageIndex)
                val msg = if (added > 0) {
                    "Added $added new app${if (added > 1) "s" else ""} to Home"
                } else {
                    "All recent apps are already on Home"
                }
                android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
            },
            onOpenWidgets = {
                viewModel.refreshSystemWidgets()
                showWidgetPicker = true
            },
            onOpenPageManager = { showPageManager = true },
            onOpenWallpapers = { showWallpaperStylePopup = true },
            onOpenSettings = { onOpenSettings(null) }
        )
    }

    // Wallpaper & Style Popup Sheet
    if (showWallpaperStylePopup) {
        WallpaperStylePopupSheet(
            preferences = preferences,
            viewModel = viewModel,
            onOpenFullSettings = { onOpenSettings(null) },
            onDismiss = { showWallpaperStylePopup = false }
        )
    }

    // Widget Picker Sheet -> places built-in widgets immediately or runs each system widget's own setup
    if (showWidgetPicker) {
        val defaultWidgetBackdrop = remember(preferences) {
            viewModel.resolveDefaultWidgetBackdrop(preferences, useCachedPalette = true)
        }
        WidgetPickerSheet(
            systemWidgets = systemWidgets,
            preferences = preferences,
            quickNoteText = preferences.quickNoteText,
            defaultWidgetBackdrop = defaultWidgetBackdrop,
            onDismiss = { showWidgetPicker = false },
            onAddBuiltInWidget = { type ->
                val defaultCols = preferences.gridColumns.coerceIn(3, 5)
                val defaultRows = if (type == BuiltInWidgetType.CLOCK) 2 else 1
                val wb = viewModel.resolveDefaultWidgetBackdrop(preferences)
                val draft = HomeWidgetItem(
                    id = "draft_${type.name.lowercase()}_${System.currentTimeMillis()}",
                    builtInType = type,
                    pageIndex = activeHomePageIndex,
                    colSpan = defaultCols,
                    rowSpan = defaultRows,
                    backgroundEnabled = wb.backgroundEnabled,
                    backgroundColorHex = wb.backgroundColorHex,
                    backgroundOpacity = wb.backgroundOpacity,
                    backgroundBlurDp = wb.backgroundBlurDp,
                    cornerRadiusDp = wb.cornerRadiusDp,
                    showBorder = wb.showBorder,
                    borderColorHex = wb.borderColorHex,
                    borderWidthDp = wb.borderWidthDp,
                    fontPreset = null
                )
                viewModel.addCustomizedBuiltInWidget(draft)
            },
            onSelectSystemWidget = { provider ->
                val maxCols = preferences.gridColumns.coerceIn(3, 8)
                val maxRows = preferences.gridRows.coerceIn(4, 8)
                val estCols = ((provider.providerInfo.minWidth + 30) / 70).coerceIn(1, maxCols)
                val estRows = ((provider.minHeightDp + 30) / 80).coerceIn(1, maxRows)
                val wb = viewModel.resolveDefaultWidgetBackdrop(preferences)
                val draft = HomeWidgetItem(
                    id = "draft_sys_${System.currentTimeMillis()}",
                    builtInType = null,
                    providerLabel = provider.widgetLabel,
                    pageIndex = activeHomePageIndex,
                    colSpan = estCols,
                    rowSpan = estRows,
                    backgroundEnabled = wb.backgroundEnabled,
                    backgroundColorHex = wb.backgroundColorHex,
                    backgroundOpacity = wb.backgroundOpacity,
                    backgroundBlurDp = wb.backgroundBlurDp,
                    cornerRadiusDp = wb.cornerRadiusDp,
                    showBorder = wb.showBorder,
                    borderColorHex = wb.borderColorHex,
                    borderWidthDp = wb.borderWidthDp
                )
                requestAddSystemWidget(
                    provider = provider,
                    targetPageIndex = activeHomePageIndex,
                    draftOverride = draft
                )
            }
        )
    }

    // Widget Settings Dialog (opened via "Settings" in the vertical widget dropdown)
    builtInSettingsWidgetId?.let { targetId ->
        val widget = preferences.widgets.firstOrNull { it.id == targetId }
        if (widget != null) {
            BuiltInWidgetSettingsDialog(
                widget = widget,
                preferences = preferences,
                quickNoteText = preferences.quickNoteText,
                onUpdateWidget = { updated -> viewModel.updateWidgetItem(updated.id) { updated } },
                onUpdateQuickNote = viewModel::updateQuickNote,
                onLaunchSystemWidgetSettings = widget.appWidgetId?.let { appWidgetId ->
                    {
                        viewModel.widgetController.launchWidgetSettings(
                            activity = context as? android.app.Activity,
                            appWidgetId = appWidgetId,
                            providerPackage = widget.providerPackage
                        )
                    }
                },
                onDismiss = { builtInSettingsWidgetId = null }
            )
        } else {
            builtInSettingsWidgetId = null
        }
    }

    // Prompt to download the official Google app when Google Search is chosen without Google installed
    if (showInstallGoogleAppDialog) {
        AlertDialog(
            onDismissRequest = { showInstallGoogleAppDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title = { Text("Google App Required") },
            text = {
                Column {
                    Text(
                        text = "Google Search uses the official Google app, which isn't installed on this device. Download it from Google Play, or switch the search bar to App Search + Web.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = {
                            viewModel.setSearchBarMode(SearchBarMode.APP_SEARCH)
                            showInstallGoogleAppDialog = false
                            showQuickSearch = true
                        },
                        modifier = Modifier.testTag("install_google_app_switch_app_search")
                    ) {
                        Text("Switch to App Search + Web")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showInstallGoogleAppDialog = false
                        openGoogleAppPlayStore(context)
                    },
                    modifier = Modifier.testTag("install_google_app_download_button")
                ) {
                    Text("Download Google")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showInstallGoogleAppDialog = false
                        showHideSearchBarPrompt = true
                    },
                    modifier = Modifier.testTag("install_google_app_dismiss_button")
                ) {
                    Text("Not Now")
                }
            },
            modifier = Modifier.testTag("install_google_app_dialog")
        )
    }

    // Follow-up option to hide the persistent search bar after declining to install the Google app
    if (showHideSearchBarPrompt) {
        AlertDialog(
            onDismissRequest = { showHideSearchBarPrompt = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title = { Text("Hide Search Bar?") },
            text = {
                Column {
                    Text(
                        text = "Since the Google app isn't installed, would you like to hide the persistent search bar from Home?",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = {
                            viewModel.setSearchBarMode(SearchBarMode.APP_SEARCH)
                            showHideSearchBarPrompt = false
                            showQuickSearch = true
                        },
                        modifier = Modifier.testTag("hide_search_bar_switch_app_search")
                    ) {
                        Text("Switch to App Search + Web Instead")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showHideSearchBarPrompt = false
                        viewModel.setPersistentSearchBarEnabled(false)
                    },
                    modifier = Modifier.testTag("hide_search_bar_confirm_button")
                ) {
                    Text("Hide Search Bar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showHideSearchBarPrompt = false },
                    modifier = Modifier.testTag("hide_search_bar_keep_button")
                ) {
                    Text("Keep Visible")
                }
            },
            modifier = Modifier.testTag("hide_search_bar_prompt_dialog")
        )
    }
}

@SuppressLint("WrongConstant", "PrivateApi")
private fun expandSystemStatusBar(context: Context, quickSettings: Boolean = false) {
    val sbService = context.applicationContext.getSystemService("statusbar")
        ?: context.getSystemService("statusbar")
    if (sbService == null) {
        Log.w("StillLauncher", "StatusBar service unavailable")
        return
    }
    runCatching {
        val statusBarManager = Class.forName("android.app.StatusBarManager")
        val expand = if (quickSettings) {
            runCatching { statusBarManager.getMethod("expandSettingsPanel") }
                .recoverCatching { statusBarManager.getMethod("expandNotificationsPanel") }
                .getOrElse { statusBarManager.getMethod("expand") }
        } else {
            runCatching { statusBarManager.getMethod("expandNotificationsPanel") }
                .getOrElse { statusBarManager.getMethod("expand") }
        }
        expand.isAccessible = true
        expand.invoke(sbService)
    }.onFailure { err ->
        Log.w("StillLauncher", "Could not expand status bar panel: ${err.message}", err)
    }
}

private const val OFFICIAL_GOOGLE_APP_PACKAGE = "com.google.android.googlequicksearchbox"

private fun launchOfficialGoogleAppSearch(
    context: Context,
    onGoogleAppNotInstalled: () -> Unit
) {
    val pm = context.packageManager

    val searchCandidates = buildList {
        add(
            Intent("com.google.android.googlequicksearchbox.GOOGLE_SEARCH").apply {
                setPackage(OFFICIAL_GOOGLE_APP_PACKAGE)
                putExtra(SearchManager.QUERY, "")
                putExtra("source", "launcher-search")
            }
        )
        add(
            Intent(SearchManager.INTENT_ACTION_GLOBAL_SEARCH).apply {
                setPackage(OFFICIAL_GOOGLE_APP_PACKAGE)
                putExtra(SearchManager.QUERY, "")
                putExtra("source", "launcher-search")
            }
        )
        add(
            Intent(Intent.ACTION_WEB_SEARCH).apply {
                setPackage(OFFICIAL_GOOGLE_APP_PACKAGE)
                putExtra(SearchManager.QUERY, "")
            }
        )
        add(
            Intent(Intent.ACTION_SEARCH).apply {
                setPackage(OFFICIAL_GOOGLE_APP_PACKAGE)
                putExtra(SearchManager.QUERY, "")
            }
        )
        pm.getLaunchIntentForPackage(OFFICIAL_GOOGLE_APP_PACKAGE)?.let { add(it) }
    }

    for (candidate in searchCandidates) {
        candidate.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val resolved = pm.resolveActivity(candidate, 0)
        val activityInfo = resolved?.activityInfo
        if (activityInfo != null &&
            activityInfo.exported &&
            activityInfo.packageName == OFFICIAL_GOOGLE_APP_PACKAGE
        ) {
            val launched = runCatching {
                context.startActivity(candidate)
                true
            }.getOrDefault(false)
            if (launched) return
        }
    }

    onGoogleAppNotInstalled()
}

private fun openGoogleAppPlayStore(context: Context) {
    val marketIntent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("market://details?id=$OFFICIAL_GOOGLE_APP_PACKAGE")
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    val webIntent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("https://play.google.com/store/apps/details?id=$OFFICIAL_GOOGLE_APP_PACKAGE")
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    val launchedMarket = if (marketIntent.resolveActivity(context.packageManager) != null) {
        runCatching {
            context.startActivity(marketIntent)
            true
        }.getOrDefault(false)
    } else {
        false
    }
    if (!launchedMarket) {
        runCatching { context.startActivity(webIntent) }
            .onFailure { err ->
                Log.w("StillLauncher", "Could not open Google Play listing: ${err.message}", err)
            }
    }
}

private fun launchGoogleAppSearchDirect(context: Context) {
    val googlePkg = "com.google.android.googlequicksearchbox"
    val pm = context.packageManager
    val candidates = buildList {
        add(Intent("com.google.android.googlequicksearchbox.GOOGLE_SEARCH").setPackage(googlePkg))
        add(Intent(SearchManager.INTENT_ACTION_GLOBAL_SEARCH).setPackage(googlePkg))
        add(Intent(Intent.ACTION_WEB_SEARCH).setPackage(googlePkg))
        pm.getLaunchIntentForPackage(googlePkg)?.let { add(it) }
        add(Intent(SearchManager.INTENT_ACTION_GLOBAL_SEARCH))
        add(Intent(Intent.ACTION_WEB_SEARCH))
        add(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/")))
    }
    for (candidate in candidates) {
        candidate.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (candidate.resolveActivity(pm) != null) {
            runCatching {
                context.startActivity(candidate)
                return
            }
        }
    }
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }.onFailure { err ->
        Log.w("StillLauncher", "Could not launch Google App search: ${err.message}", err)
    }
}

private fun launchVoiceSearch(context: Context) {
    val intent = Intent(RecognizerIntent.ACTION_WEB_SEARCH).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (intent.resolveActivity(context.packageManager) != null) {
        runCatching {
            context.startActivity(intent)
            return
        }
    }
    launchGoogleAppSearchDirect(context)
}

private fun launchSafeIntent(context: Context, intent: Intent) {
    runCatching {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }.onFailure { err ->
        Log.w("StillLauncher", "Could not launch intent ${intent.action}: ${err.message}", err)
    }
}

private fun toggleFlashlight(context: Context, currentlyOn: Boolean): Boolean {
    return runCatching {
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            ?: return currentlyOn
        val torchCameraId = cameraManager.cameraIdList.firstOrNull { id ->
            val chars = cameraManager.getCameraCharacteristics(id)
            chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return currentlyOn
        val next = !currentlyOn
        cameraManager.setTorchMode(torchCameraId, next)
        next
    }.onFailure { err ->
        Log.w("StillLauncher", "Could not toggle flashlight: ${err.message}", err)
    }.getOrDefault(currentlyOn)
}

private fun showVolumeControls(context: Context) {
    runCatching {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        audioManager.adjustVolume(AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
    }.onFailure { err ->
        Log.w("StillLauncher", "Could not show volume controls: ${err.message}", err)
    }
}

private fun dispatchMediaPlayPause(context: Context) {
    runCatching {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
    }.onFailure { err ->
        Log.w("StillLauncher", "Could not dispatch media key: ${err.message}", err)
    }
}

private fun Modifier.homeVerticalSwipeGesture(
    allowSwipeDown: Boolean = true,
    getDragDistanceToOpenPx: () -> Float,
    getUpwardSlopPx: () -> Float,
    getDownwardSlopPx: () -> Float,
    getHorizontalYieldSlopPx: () -> Float,
    getSwipeUpTriggerDistancePx: () -> Float,
    getSwipeDownThresholdPx: () -> Float,
    isEnabled: () -> Boolean,
    getSwipeUpAction: () -> GestureBinding,
    getSwipeDownAction: () -> GestureBinding,
    getCurrentDrawerProgress: () -> Float,
    onSnapDrawerProgress: (Float) -> Unit,
    onDragStateChanged: (Boolean) -> Unit,
    onOpenDrawer: (Float) -> Unit,
    onCloseDrawer: (Float) -> Unit,
    onExecuteGestureAction: (GestureBinding) -> Unit
): Modifier = this.pointerInput(allowSwipeDown) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        if (!isEnabled()) return@awaitEachGesture

        val dragDistanceToOpenPx = getDragDistanceToOpenPx().coerceAtLeast(120f)
        val upwardSlopPx = getUpwardSlopPx()
        val downwardSlopPx = getDownwardSlopPx()
        val horizontalYieldSlopPx = getHorizontalYieldSlopPx()
        val swipeUpTriggerDistancePx = getSwipeUpTriggerDistancePx()
        val swipeDownThresholdPx = getSwipeDownThresholdPx()

        val velocityTracker = VelocityTracker()
        velocityTracker.addPosition(down.uptimeMillis, down.position)
        val startPos = down.position
        var lastPos = down.position
        var verticalLocked = false
        var liveDrawerProgress = getCurrentDrawerProgress()
        var upwardDragPx = 0f
        var downwardDragPx = 0f
        var sawUpwardMove = false
        var settled = false

        try {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Main)
                val pressedCount = event.changes.count { it.pressed }
                if (pressedCount > 1) {
                    if (verticalLocked && liveDrawerProgress > 0f) {
                        settled = true
                        onCloseDrawer(0f)
                    }
                    return@awaitEachGesture
                }

                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                velocityTracker.addPosition(change.uptimeMillis, change.position)

                if (!change.pressed) {
                    val releaseDx = change.position.x - startPos.x
                    val releaseDy = change.position.y - startPos.y
                    if (verticalLocked) {
                        val finalDy = change.position.y - lastPos.y
                        if (finalDy < 0f) {
                            sawUpwardMove = true
                            upwardDragPx += -finalDy
                            if (getSwipeUpAction().action == GestureAction.OPEN_DRAWER || liveDrawerProgress > 0f) {
                                liveDrawerProgress = (liveDrawerProgress + (-finalDy / dragDistanceToOpenPx)).coerceIn(0f, 1f)
                                onSnapDrawerProgress(liveDrawerProgress)
                            }
                        }
                        change.consume()
                    } else if (
                        isEnabled() &&
                        !change.isConsumed &&
                        releaseDy <= -upwardSlopPx &&
                        abs(releaseDy) >= abs(releaseDx) * 1.15f
                    ) {
                        // Fast short upward flick completed in 1-2 pointer events before lock
                        verticalLocked = true
                        sawUpwardMove = true
                        upwardDragPx = maxOf(upwardDragPx, -releaseDy)
                        if (getSwipeUpAction().action == GestureAction.OPEN_DRAWER || liveDrawerProgress > 0f) {
                            liveDrawerProgress = (liveDrawerProgress + (-releaseDy / dragDistanceToOpenPx)).coerceIn(0f, 1f)
                            onSnapDrawerProgress(liveDrawerProgress)
                        }
                        change.consume()
                    }
                    break
                }

                if (!isEnabled() || (!verticalLocked && change.isConsumed)) {
                    if (verticalLocked && liveDrawerProgress > 0f) {
                        settled = true
                        onCloseDrawer(0f)
                    }
                    return@awaitEachGesture
                }

                val totalDx = change.position.x - startPos.x
                val totalDy = change.position.y - startPos.y
                val dy = change.position.y - lastPos.y
                lastPos = change.position

                if (!verticalLocked) {
                    if (abs(totalDx) > horizontalYieldSlopPx && abs(totalDx) >= abs(totalDy) * 0.9f) {
                        return@awaitEachGesture
                    }

                    val lockUp = totalDy <= -upwardSlopPx && abs(totalDy) >= abs(totalDx) * 1.15f
                    val lockDown = allowSwipeDown && totalDy >= downwardSlopPx && abs(totalDy) >= abs(totalDx) * 1.15f

                    if (lockUp || lockDown) {
                        verticalLocked = true
                        change.consume()
                        if (totalDy < 0f) {
                            sawUpwardMove = true
                            upwardDragPx += -totalDy
                            if (getSwipeUpAction().action == GestureAction.OPEN_DRAWER || liveDrawerProgress > 0f) {
                                liveDrawerProgress = (liveDrawerProgress + (-totalDy / dragDistanceToOpenPx)).coerceIn(0f, 1f)
                                onSnapDrawerProgress(liveDrawerProgress)
                            }
                        } else if (totalDy > 0f) {
                            downwardDragPx += totalDy
                        }
                    }
                } else {
                    change.consume()
                    if (dy != 0f) {
                        if (liveDrawerProgress > 0f || (dy < 0f && downwardDragPx == 0f)) {
                            if (dy < 0f) {
                                sawUpwardMove = true
                                upwardDragPx += -dy
                            } else if (getSwipeUpAction().action != GestureAction.OPEN_DRAWER) {
                                upwardDragPx = (upwardDragPx - dy).coerceAtLeast(0f)
                            }
                            if (getSwipeUpAction().action == GestureAction.OPEN_DRAWER || liveDrawerProgress > 0f) {
                                liveDrawerProgress = (liveDrawerProgress + (-dy / dragDistanceToOpenPx)).coerceIn(0f, 1f)
                                onSnapDrawerProgress(liveDrawerProgress)
                            }
                        } else if (dy < 0f && downwardDragPx > 0f) {
                            downwardDragPx = (downwardDragPx + dy).coerceAtLeast(0f)
                        } else if (dy > 0f) {
                            if (upwardDragPx > 0f) {
                                upwardDragPx = (upwardDragPx - dy).coerceAtLeast(0f)
                            } else if (allowSwipeDown) {
                                downwardDragPx += dy
                            }
                        }
                    }
                }
            }

            if (!verticalLocked) return@awaitEachGesture

            val vy = runCatching { velocityTracker.calculateVelocity().y }.getOrDefault(0f)
            val swipeUpAction = getSwipeUpAction()
            val swipeDownAction = getSwipeDownAction()
            val endedMovingDown = vy > 260f

            settled = true
            onDragStateChanged(false)
            if (swipeUpAction.action == GestureAction.OPEN_DRAWER) {
                val shouldOpen = !endedMovingDown && (
                    liveDrawerProgress >= 0.055f ||
                        (upwardDragPx >= swipeUpTriggerDistancePx && (liveDrawerProgress > 0.01f || sawUpwardMove)) ||
                        (vy < -110f && sawUpwardMove)
                    )
                if (shouldOpen) {
                    onOpenDrawer(vy)
                } else {
                    if (liveDrawerProgress > 0f) {
                        onCloseDrawer(vy)
                    }
                    if (allowSwipeDown && (downwardDragPx >= swipeDownThresholdPx || (vy > 400f && downwardDragPx > 12f))) {
                        onExecuteGestureAction(swipeDownAction)
                    }
                }
            } else {
                if (liveDrawerProgress > 0f) {
                    onCloseDrawer(vy)
                }
                if (!endedMovingDown && (upwardDragPx >= swipeUpTriggerDistancePx || (vy < -110f && sawUpwardMove))) {
                    onExecuteGestureAction(swipeUpAction)
                } else if (allowSwipeDown && (downwardDragPx >= swipeDownThresholdPx || (vy > 400f && downwardDragPx > 12f))) {
                    onExecuteGestureAction(swipeDownAction)
                }
            }
        } finally {
            if (!settled) {
                onDragStateChanged(false)
                if (verticalLocked && liveDrawerProgress > 0f && liveDrawerProgress < 1f) {
                    if (liveDrawerProgress >= 0.055f) {
                        onOpenDrawer(0f)
                    } else {
                        onCloseDrawer(0f)
                    }
                }
            }
        }
    }
}

/**
 * Intercepts horizontal right-swipes on Home Page 0 in [PointerEventPass.Initial] before
 * [HorizontalPager] can overscroll, driving Google App's native -1 WINDOW_OVERLAY 1:1 with the finger.
 * Also acts as an instant anti-stuck guard: receiving a direct touch while Still Launcher holds
 * window focus proves Discover is not covering the screen, immediately clearing any residual offset.
 */
private fun Modifier.homeFeedSwipeGesture(
    horizontalLockSlopPx: Float,
    verticalYieldSlopPx: Float,
    getWidthPx: () -> Float,
    isEnabled: () -> Boolean,
    isDragStillAllowed: () -> Boolean,
    getIsFeedDragging: () -> Boolean,
    getFeedOverlayProgress: () -> Float,
    getHasWindowFocus: () -> Boolean,
    onForceResetOverlayProgress: () -> Unit,
    onStartFeedDrag: () -> Unit,
    onUpdateFeedDrag: (Float) -> Unit,
    onEndFeedDrag: (finalProgress: Float, velocityX: Float) -> Unit
): Modifier = this.pointerInput(horizontalLockSlopPx, verticalYieldSlopPx) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        // If Still Launcher receives a direct touch while holding window focus, Google Discover's
        // overlay is not covering the screen — immediately clear any residual translation offset.
        if (!getIsFeedDragging() && getFeedOverlayProgress() > 0.001f && getHasWindowFocus()) {
            onForceResetOverlayProgress()
        }
        if (!isEnabled()) return@awaitEachGesture

        val velocityTracker = VelocityTracker()
        velocityTracker.addPosition(down.uptimeMillis, down.position)
        val startPos = down.position
        var horizontalLocked = false
        var dragOriginX = startPos.x
        var lastProgress = 0f
        var ended = false

        try {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val pressedCount = event.changes.count { it.pressed }
                if (pressedCount > 1) {
                    if (horizontalLocked && !ended) {
                        ended = true
                        onEndFeedDrag(lastProgress, 0f)
                    }
                    return@awaitEachGesture
                }

                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                velocityTracker.addPosition(change.uptimeMillis, change.position)

                if (!change.pressed) {
                    if (horizontalLocked) {
                        change.consume()
                    } else if (isEnabled() && !change.isConsumed) {
                        val releaseDx = change.position.x - startPos.x
                        val releaseDy = change.position.y - startPos.y
                        val vx = runCatching { velocityTracker.calculateVelocity().x }.getOrDefault(0f)
                        if (releaseDx >= horizontalLockSlopPx &&
                            releaseDx >= abs(releaseDy) * 0.95f &&
                            (releaseDx >= horizontalLockSlopPx * 2f || vx > 240f)
                        ) {
                            horizontalLocked = true
                            dragOriginX = startPos.x + horizontalLockSlopPx
                            change.consume()
                            onStartFeedDrag()
                            val width = getWidthPx().coerceAtLeast(1f)
                            val rawProgress = ((change.position.x - dragOriginX) / width).coerceIn(0f, 1f)
                            lastProgress = if (vx > 240f) rawProgress.coerceAtLeast(0.06f) else rawProgress
                            onUpdateFeedDrag(lastProgress)
                        }
                    }
                    break
                }

                if (!horizontalLocked) {
                    if (!isEnabled()) return@awaitEachGesture
                    if (change.isConsumed) return@awaitEachGesture
                    val totalDx = change.position.x - startPos.x
                    val totalDy = change.position.y - startPos.y
                    // Swiping left on Page 0 -> yield cleanly to HorizontalPager (next Home page).
                    if (totalDx < -horizontalLockSlopPx && abs(totalDx) > abs(totalDy)) {
                        return@awaitEachGesture
                    }
                    // Swiping strictly vertically -> yield cleanly to App Drawer / Notification gestures.
                    if (abs(totalDy) > verticalYieldSlopPx && abs(totalDy) > abs(totalDx) * 1.35f) {
                        return@awaitEachGesture
                    }
                    if (totalDx >= horizontalLockSlopPx && totalDx >= abs(totalDy) * 0.95f) {
                        horizontalLocked = true
                        dragOriginX = startPos.x + horizontalLockSlopPx
                        change.consume()
                        onStartFeedDrag()
                        val width = getWidthPx().coerceAtLeast(1f)
                        lastProgress = ((change.position.x - dragOriginX) / width).coerceIn(0f, 1f)
                        onUpdateFeedDrag(lastProgress)
                    }
                } else {
                    if (!isDragStillAllowed()) {
                        if (!ended) {
                            ended = true
                            onEndFeedDrag(lastProgress, 0f)
                        }
                        return@awaitEachGesture
                    }
                    change.consume()
                    val width = getWidthPx().coerceAtLeast(1f)
                    lastProgress = ((change.position.x - dragOriginX) / width).coerceIn(0f, 1f)
                    onUpdateFeedDrag(lastProgress)
                }
            }

            if (horizontalLocked && !ended) {
                val vx = runCatching { velocityTracker.calculateVelocity().x }.getOrDefault(0f)
                ended = true
                onEndFeedDrag(lastProgress, vx)
            }
        } finally {
            if (horizontalLocked && !ended) {
                ended = true
                onEndFeedDrag(lastProgress, 0f)
            }
        }
    }
}

@Composable
private fun LauncherNavigationBackHandler(
    customizeTargetActive: Boolean,
    hasActiveDrag: Boolean,
    hasContextMenu: Boolean,
    hasFolderPopup: Boolean,
    hasActiveHomeFolder: Boolean,
    hasActiveDrawerPageFolder: Boolean,
    showQuickSearch: Boolean,
    currentDrawerProgress: () -> Float,
    getFeedOverlayProgress: () -> Float,
    isNotOnDefaultPage: Boolean,
    onBack: () -> Unit
) {
    val isDrawerOpenForBack by remember {
        derivedStateOf { currentDrawerProgress() > 0.1f }
    }
    val isFeedOpenForBack by remember {
        derivedStateOf { getFeedOverlayProgress() > 0.05f }
    }
    BackHandler(
        enabled = !customizeTargetActive && (
            hasActiveDrag ||
                hasContextMenu ||
                hasFolderPopup ||
                hasActiveHomeFolder ||
                hasActiveDrawerPageFolder ||
                showQuickSearch ||
                isDrawerOpenForBack ||
                isFeedOpenForBack ||
                isNotOnDefaultPage
            ),
        onBack = onBack
    )
}
