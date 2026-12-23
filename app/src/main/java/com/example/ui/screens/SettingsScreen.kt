package com.example.ui.screens

import android.content.Intent
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.example.R
import com.example.data.StillFeedBridgeClient
import com.example.model.AccentPalette
import com.example.model.AppKey
import com.example.model.ConfigProfile
import com.example.model.DockStyle
import com.example.model.DrawerLayoutMode
import com.example.model.DrawerScrollDirection
import com.example.model.ExternalIconPackInfo
import com.example.model.FeedConnectionMode
import com.example.model.GestureAction
import com.example.model.GestureActionCategory
import com.example.model.GestureBinding
import com.example.model.GlobalStylePreset
import com.example.model.HomeFolderOpenStyle
import com.example.model.IconPackStyle
import com.example.model.LauncherAppInfo
import com.example.model.LauncherPreferences
import com.example.model.NotificationBadgeStyle
import com.example.model.SearchBarMode
import com.example.model.SearchBarPosition
import com.example.model.SearchBarStyle
import com.example.model.ThemeMode
import com.example.model.TypographyPreset
import com.example.model.WallpaperStyle
import com.example.ui.components.ThemedAppIcon
import com.example.ui.components.resolveExternalIcon
import com.example.ui.theme.DockColorSwatches
import com.example.ui.theme.IconLabelColorSwatches
import com.example.ui.theme.calculateAdaptiveLayoutMetrics
import com.example.viewmodel.LauncherViewModel
import kotlin.math.roundToInt

enum class SettingsTab(val label: String) {
    HOME("Home"),
    APPEARANCE("Appearance"),
    APP_DRAWER("App Drawer"),
    GESTURES("Miscellaneous")
}

private enum class GestureSettingTarget(val title: String, val tag: String) {
    SWIPE_UP("Swipe Up", "gesture_row_swipe_up"),
    SWIPE_DOWN("Swipe Down", "gesture_row_swipe_down"),
    SWIPE_RIGHT("Swipe Right (Page 0)", "gesture_row_swipe_right"),
    DOUBLE_TAP("Double Tap", "gesture_row_double_tap"),
    TWO_FINGER_SWIPE_UP("Two-Finger Swipe Up", "gesture_row_two_finger_swipe_up"),
    TWO_FINGER_SWIPE_DOWN("Two-Finger Swipe Down", "gesture_row_two_finger_swipe_down"),
    PINCH_IN("Pinch In", "gesture_row_pinch_in"),
    PINCH_OUT("Pinch Out", "gesture_row_pinch_out")
}

private enum class GesturePickerCategory(val label: String, val tag: String) {
    SHORTCUTS("Shortcuts", "gesture_picker_tab_shortcuts"),
    SYSTEM("System", "gesture_picker_tab_system"),
    APPS("Apps", "gesture_picker_tab_apps")
}

private val GRID_SIZE_PRESETS = listOf(
    4 to 5,
    4 to 6,
    5 to 5,
    5 to 6,
    6 to 4,
    6 to 5,
    6 to 6
)

private val DRAWER_COLUMN_OPTIONS = listOf(0, 2, 3, 4, 5, 6, 7, 8)
private val DOCK_COLUMN_OPTIONS = (3..12).toList()

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: LauncherPreferences,
    installedApps: List<LauncherAppInfo>,
    externalIconPacks: List<ExternalIconPackInfo>,
    externalIconMap: Map<String, Drawable>,
    viewModel: LauncherViewModel,
    initialTab: SettingsTab? = null,
    scrollToTheme: Boolean = false,
    feedStatusSummary: String = "Standby",
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val wallpaperPalette by viewModel.wallpaperPalette.collectAsStateWithLifecycle()
    val resolvedInitialTab = remember(initialTab) {
        initialTab ?: runCatching { SettingsTab.valueOf(viewModel.lastSettingsTabName) }
            .getOrDefault(SettingsTab.HOME)
    }
    var selectedTab by remember(resolvedInitialTab) { mutableStateOf(resolvedInitialTab) }
    val initialScroll = remember(resolvedInitialTab, scrollToTheme) {
        if (scrollToTheme && resolvedInitialTab == SettingsTab.APPEARANCE) {
            0 to 0
        } else {
            viewModel.getSettingsScrollPosition(resolvedInitialTab.name)
        }
    }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = initialScroll.first,
        initialFirstVisibleItemScrollOffset = initialScroll.second
    )
    var showHiddenAppsDialog by remember { mutableStateOf(false) }
    var showManageBadgesDialog by remember { mutableStateOf(false) }
    var showSaveProfileDialog by remember { mutableStateOf(false) }
    var pendingDeleteProfile by remember { mutableStateOf<ConfigProfile?>(null) }
    var miscProfileStatus by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var editingGesture by remember { mutableStateOf<GestureSettingTarget?>(null) }
    var editingSettingsDrawerFolder by remember { mutableStateOf<DrawerCategoryFolder?>(null) }
    var creatingSettingsDrawerFolder by remember { mutableStateOf(false) }
    var settingsFolderSessionKey by remember { mutableStateOf(0) }
    var showGoogleFeedSetupPage by rememberSaveable { mutableStateOf(false) }

    val settingsVisibleApps = remember(installedApps, preferences.hiddenKeys, preferences.appOverrides) {
        installedApps.filter { app ->
            app.key.serialized() !in preferences.hiddenKeys
        }.sortedBy { app ->
            (preferences.appOverrides[app.key.serialized()]?.customLabel ?: app.label).lowercase()
        }
    }
    val (effectiveDrawerFolders, autoDrawerFolderSeed) = remember(
        settingsVisibleApps,
        preferences.drawerFolders,
        preferences.drawerFoldersCustomized,
        preferences.drawerRecentCategoryHidden
    ) {
        resolveEffectiveDrawerFolders(settingsVisibleApps, preferences)
    }
    val editableDrawerFolders = remember(effectiveDrawerFolders) {
        effectiveDrawerFolders.filter { it.id != RECENTLY_UPDATED_FOLDER_ID }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                viewModel.setCustomWallpaperUri(uri.toString())
            }
        }
    )

    val categoryBgPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                viewModel.setDrawerCategoryBgCustomWallpaperUri(uri.toString())
            }
        }
    )

    val latestSelectedTab by rememberUpdatedState(selectedTab)
    var consumedScrollToTheme by remember(scrollToTheme) { mutableStateOf(false) }

    LaunchedEffect(selectedTab, scrollToTheme) {
        val (savedIndex, savedOffset) = if (scrollToTheme && !consumedScrollToTheme && selectedTab == SettingsTab.APPEARANCE) {
            consumedScrollToTheme = true
            0 to 0
        } else {
            viewModel.getSettingsScrollPosition(selectedTab.name)
        }
        listState.scrollToItem(savedIndex, savedOffset)
        viewModel.saveSettingsPosition(selectedTab.name, savedIndex, savedOffset)
        if (selectedTab == SettingsTab.HOME || selectedTab == SettingsTab.APPEARANCE) {
            viewModel.refreshExternalIconPacks()
        }
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .distinctUntilChanged()
            .collect { (index, offset) ->
                viewModel.saveSettingsPosition(selectedTab.name, index, offset)
            }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.saveSettingsPosition(
                latestSelectedTab.name,
                listState.firstVisibleItemIndex,
                listState.firstVisibleItemScrollOffset
            )
        }
    }

    val appsByKey = remember(installedApps) {
        installedApps.associateBy { it.key.serialized() }
    }

    val hasExternalPack = !preferences.externalIconPackPackage.isNullOrBlank()

    fun hasPackIcon(app: LauncherAppInfo): Boolean {
        return externalIconMap.resolveExternalIcon(app) != null
    }

    val previewDockApps = remember(
        installedApps,
        preferences.dockKeys,
        preferences.dockColumns,
        appsByKey,
        externalIconMap,
        hasExternalPack
    ) {
        val targetDockCount = preferences.dockColumns.coerceIn(3, 12)
        val fallbackDock = listOf(
            LauncherAppInfo(AppKey("com.android.dialer", "Dialer"), "Phone"),
            LauncherAppInfo(AppKey("com.android.messaging", "Messages"), "Messages"),
            LauncherAppInfo(AppKey("com.android.chrome", "Browser"), "Browser"),
            LauncherAppInfo(AppKey("com.android.camera", "Camera"), "Camera"),
            LauncherAppInfo(AppKey("com.android.email", "Mail"), "Mail"),
            LauncherAppInfo(AppKey("com.android.deskclock", "Clock"), "Clock"),
            LauncherAppInfo(AppKey("com.android.contacts", "Contacts"), "Contacts"),
            LauncherAppInfo(AppKey("com.android.calendar", "Calendar"), "Calendar"),
            LauncherAppInfo(AppKey("com.android.gallery", "Photos"), "Photos"),
            LauncherAppInfo(AppKey("com.android.music", "Music"), "Music"),
            LauncherAppInfo(AppKey("com.android.notes", "Notes"), "Notes"),
            LauncherAppInfo(AppKey("com.android.maps", "Maps"), "Maps")
        )
        val realDock = preferences.dockKeys.mapNotNull { appsByKey[it] }.filterNot { it.isInternalSettings }
        val packMatchedInstalled = if (hasExternalPack) {
            installedApps.filter { !it.isInternalSettings && hasPackIcon(it) }
        } else {
            emptyList()
        }
        val otherInstalled = installedApps.filterNot { it.isInternalSettings }
        val result = mutableListOf<LauncherAppInfo>()
        fun addUnique(candidates: List<LauncherAppInfo>) {
            candidates.forEach { app ->
                if (result.size < targetDockCount && result.none { it.key == app.key || it.label.equals(app.label, ignoreCase = true) }) {
                    result.add(app)
                }
            }
        }
        addUnique(realDock)
        addUnique(packMatchedInstalled)
        addUnique(otherInstalled)
        addUnique(fallbackDock)
        result.take(targetDockCount)
    }

    val previewHomeApps = remember(
        installedApps,
        preferences.pinnedHomeKeys,
        preferences.gridColumns,
        previewDockApps,
        appsByKey,
        externalIconMap,
        hasExternalPack
    ) {
        val targetCount = preferences.gridColumns.coerceIn(4, 5)
        val dockKeysSet = previewDockApps.map { it.key.serialized() }.toSet()
        val fallbackHome = listOf(
            LauncherAppInfo(AppKey("com.android.calendar", "Calendar"), "Calendar"),
            LauncherAppInfo(AppKey("com.android.gallery", "Gallery"), "Photos"),
            LauncherAppInfo(AppKey("com.android.notes", "Notes"), "Notes"),
            LauncherAppInfo(AppKey("com.android.music", "Music"), "Music"),
            LauncherAppInfo(AppKey("com.android.weather", "Weather"), "Weather")
        )
        val pinned = preferences.pinnedHomeKeys
            .mapNotNull { appsByKey[it] }
            .filterNot { it.isInternalSettings || it.key.serialized() in dockKeysSet }
        val packMatchedInstalled = if (hasExternalPack) {
            installedApps.filter {
                !it.isInternalSettings && it.key.serialized() !in dockKeysSet && hasPackIcon(it)
            }
        } else {
            emptyList()
        }
        val extraInstalled = installedApps.filterNot {
            it.isInternalSettings || it.key.serialized() in dockKeysSet
        }
        val result = mutableListOf<LauncherAppInfo>()
        fun addUnique(candidates: List<LauncherAppInfo>) {
            candidates.forEach { app ->
                if (result.size < targetCount && result.none { it.key == app.key || it.label.equals(app.label, ignoreCase = true) }) {
                    result.add(app)
                }
            }
        }
        addUnique(pinned)
        addUnique(packMatchedInstalled)
        addUnique(extraInstalled)
        addUnique(fallbackHome)
        result.take(targetCount)
    }

    val previewDrawerApps = remember(
        installedApps,
        preferences.hiddenKeys,
        preferences.appOverrides,
        externalIconMap,
        hasExternalPack
    ) {
        val fallbackDrawer = listOf(
            LauncherAppInfo(AppKey("com.android.calendar", "Calendar"), "Calendar"),
            LauncherAppInfo(AppKey("com.android.camera", "Camera"), "Camera"),
            LauncherAppInfo(AppKey("com.android.chrome", "Browser"), "Chrome"),
            LauncherAppInfo(AppKey("com.android.deskclock", "Clock"), "Clock"),
            LauncherAppInfo(AppKey("com.android.gallery", "Gallery"), "Gallery"),
            LauncherAppInfo(AppKey("com.android.messaging", "Messages"), "Messages"),
            LauncherAppInfo(AppKey("com.android.music", "Music"), "Music"),
            LauncherAppInfo(AppKey("com.android.notes", "Notes"), "Notes"),
            LauncherAppInfo(AppKey("com.android.dialer", "Dialer"), "Phone"),
            LauncherAppInfo(AppKey("com.android.gallery3d", "Photos"), "Photos"),
            LauncherAppInfo(AppKey("com.android.settings", "Settings"), "Settings"),
            LauncherAppInfo(AppKey("com.android.weather", "Weather"), "Weather")
        )
        val visibleInstalled = installedApps
            .filterNot { it.isInternalSettings || it.key.serialized() in preferences.hiddenKeys }
            .sortedBy { (preferences.appOverrides[it.key.serialized()]?.customLabel ?: it.label).lowercase() }
        val packMatched = if (hasExternalPack) {
            visibleInstalled.filter { hasPackIcon(it) }
        } else {
            emptyList()
        }
        val result = mutableListOf<LauncherAppInfo>()
        fun addUnique(candidates: List<LauncherAppInfo>) {
            candidates.forEach { app ->
                if (result.size < 12 && result.none { it.key == app.key || it.label.equals(app.label, ignoreCase = true) }) {
                    result.add(app)
                }
            }
        }
        addUnique(packMatched)
        addUnique(visibleInstalled)
        addUnique(fallbackDrawer)
        result.sortedBy { (preferences.appOverrides[it.key.serialized()]?.customLabel ?: it.label).lowercase() }
    }

    fun currentBindingFor(target: GestureSettingTarget): GestureBinding = when (target) {
        GestureSettingTarget.SWIPE_UP -> preferences.swipeUpAction
        GestureSettingTarget.SWIPE_DOWN -> preferences.swipeDownAction
        GestureSettingTarget.SWIPE_RIGHT -> preferences.swipeRightAction
        GestureSettingTarget.DOUBLE_TAP -> preferences.doubleTapAction
        GestureSettingTarget.TWO_FINGER_SWIPE_UP -> preferences.twoFingerSwipeUpAction
        GestureSettingTarget.TWO_FINGER_SWIPE_DOWN -> preferences.twoFingerSwipeDownAction
        GestureSettingTarget.PINCH_IN -> preferences.pinchInAction
        GestureSettingTarget.PINCH_OUT -> preferences.pinchOutAction
    }

    fun describeBinding(binding: GestureBinding): String {
        if (binding.action == GestureAction.LAUNCH_APP) {
            val raw = binding.appKey
            val app = raw?.let { appsByKey[it] }
            val label = raw?.let { preferences.appOverrides[it]?.customLabel } ?: app?.label
            return if (!label.isNullOrBlank()) "Open $label" else "Launch App"
        }
        return binding.action.displayName
    }

    fun updateBindingFor(target: GestureSettingTarget, binding: GestureBinding) {
        when (target) {
            GestureSettingTarget.SWIPE_UP -> viewModel.setSwipeUpAction(binding)
            GestureSettingTarget.SWIPE_DOWN -> viewModel.setSwipeDownAction(binding)
            GestureSettingTarget.SWIPE_RIGHT -> viewModel.setSwipeRightAction(binding)
            GestureSettingTarget.DOUBLE_TAP -> viewModel.setDoubleTapAction(binding)
            GestureSettingTarget.TWO_FINGER_SWIPE_UP -> viewModel.setTwoFingerSwipeUpAction(binding)
            GestureSettingTarget.TWO_FINGER_SWIPE_DOWN -> viewModel.setTwoFingerSwipeDownAction(binding)
            GestureSettingTarget.PINCH_IN -> viewModel.setPinchInAction(binding)
            GestureSettingTarget.PINCH_OUT -> viewModel.setPinchOutAction(binding)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_app_name),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                actions = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        val selectSettingsTab: (SettingsTab) -> Unit = { tab ->
            if (selectedTab != tab) {
                viewModel.saveSettingsPosition(
                    selectedTab.name,
                    listState.firstVisibleItemIndex,
                    listState.firstVisibleItemScrollOffset
                )
                selectedTab = tab
            }
        }

        val drawerCategoryBgSnapshot = remember(
            preferences.drawerCategoryBgEnabled,
            preferences.drawerCategoryBgUseWallpaper,
            preferences.drawerCategoryBgCustomWallpaperUri,
            preferences.drawerCategoryBgColorHex,
            preferences.drawerCategoryBgOpacity,
            preferences.drawerCategoryBgBlurDp
        ) {
            listOf(
                preferences.drawerCategoryBgEnabled,
                preferences.drawerCategoryBgUseWallpaper,
                preferences.drawerCategoryBgCustomWallpaperUri,
                preferences.drawerCategoryBgColorHex,
                preferences.drawerCategoryBgOpacity,
                preferences.drawerCategoryBgBlurDp
            )
        }
        var prevCategorySnap by remember(selectedTab) { mutableStateOf(drawerCategoryBgSnapshot) }
        var interactedCategoryBg by remember(selectedTab) { mutableStateOf(false) }

        LaunchedEffect(selectedTab, drawerCategoryBgSnapshot) {
            if (drawerCategoryBgSnapshot != prevCategorySnap) {
                prevCategorySnap = drawerCategoryBgSnapshot
                if (selectedTab == SettingsTab.APP_DRAWER) {
                    interactedCategoryBg = true
                }
            }
        }

        val visibleDrawerSectionOverlap by remember(selectedTab, listState) {
            derivedStateOf {
                if (selectedTab != SettingsTab.APP_DRAWER) {
                    emptyMap<String, Int>()
                } else {
                    val layoutInfo = listState.layoutInfo
                    val vpStart = layoutInfo.viewportStartOffset
                    val vpEnd = layoutInfo.viewportEndOffset
                    val scores = mutableMapOf<String, Int>()
                    layoutInfo.visibleItemsInfo.forEach { item ->
                        val key = item.key as? String ?: return@forEach
                        val section = when {
                            key.startsWith("drawer_bg_") -> "drawer_bg"
                            key.startsWith("drawer_category_bg_") -> "category_bg"
                            key.startsWith("drawer_folder_style_") -> "folder_style"
                            else -> null
                        } ?: return@forEach
                        val itemStart = maxOf(item.offset, vpStart)
                        val itemEnd = minOf(item.offset + item.size, vpEnd)
                        val visiblePx = (itemEnd - itemStart).coerceAtLeast(0)
                        if (visiblePx > 0) {
                            scores[section] = (scores[section] ?: 0) + visiblePx
                        }
                    }
                    scores
                }
            }
        }

        LaunchedEffect(visibleDrawerSectionOverlap) {
            if (interactedCategoryBg && "category_bg" !in visibleDrawerSectionOverlap.keys) {
                interactedCategoryBg = false
            }
        }

        val drawerScore = visibleDrawerSectionOverlap["drawer_bg"] ?: 0
        val categoryScore = visibleDrawerSectionOverlap["category_bg"] ?: 0
        val isCategoryBgFocused = interactedCategoryBg ||
            (categoryScore > drawerScore && categoryScore > 0)

        var drawerPreviewFolderBgOverride by remember(selectedTab) { mutableStateOf<Boolean?>(null) }
        LaunchedEffect(isCategoryBgFocused) {
            drawerPreviewFolderBgOverride = null
        }

        val drawerBgSnapshot = remember(
            preferences.drawerBackgroundEnabled,
            preferences.drawerBackgroundColorHex,
            preferences.drawerBackgroundOpacity,
            preferences.drawerBackgroundBlurDp
        ) {
            listOf(
                preferences.drawerBackgroundEnabled,
                preferences.drawerBackgroundColorHex,
                preferences.drawerBackgroundOpacity,
                preferences.drawerBackgroundBlurDp
            )
        }
        var prevDrawerBgSnap by remember(selectedTab) { mutableStateOf(drawerBgSnapshot) }
        LaunchedEffect(selectedTab, drawerBgSnapshot) {
            if (drawerBgSnapshot != prevDrawerBgSnap) {
                prevDrawerBgSnap = drawerBgSnapshot
                if (selectedTab == SettingsTab.APP_DRAWER) {
                    interactedCategoryBg = false
                    drawerPreviewFolderBgOverride = false
                }
            }
        }
        val showCategoryFolderBgInDrawerPreview = drawerPreviewFolderBgOverride ?: isCategoryBgFocused

        val livePreviewSection: @Composable (Modifier, Boolean) -> Unit = { previewModifier, isSidePane ->
            when (selectedTab) {
                SettingsTab.HOME -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(if (isSidePane) 12.dp else 8.dp),
                        modifier = previewModifier.testTag("home_settings_pinned_preview")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Live Preview",
                                style = if (isSidePane) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelMedium,
                                color = if (isSidePane) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (isSidePane) {
                                Text(
                                    text = "Home layout, dock, and search bar",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        LiveStylePreviewCard(
                            preferences = preferences,
                            homeApps = previewHomeApps,
                            dockApps = previewDockApps,
                            externalIconMap = externalIconMap
                        )
                    }
                }
                SettingsTab.APPEARANCE -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(if (isSidePane) 12.dp else 8.dp),
                        modifier = previewModifier.testTag("appearance_settings_pinned_preview")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Live Preview",
                                style = if (isSidePane) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelMedium,
                                color = if (isSidePane) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (isSidePane) {
                                Text(
                                    text = "Colors, wallpaper, icons, and typography",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        AppearanceLivePreviewCard(
                            preferences = preferences,
                            dockApps = previewDockApps,
                            externalIconMap = externalIconMap
                        )
                    }
                }
                SettingsTab.APP_DRAWER -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(if (isSidePane) 12.dp else 8.dp),
                        modifier = previewModifier.testTag("app_drawer_settings_pinned_preview")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Live Preview",
                                style = if (isSidePane) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelMedium,
                                color = if (isSidePane) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (isSidePane) {
                                Text(
                                    text = "App drawer layout, folders, and backdrop",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Box(modifier = Modifier.fillMaxWidth()) {
                            AppDrawerPreviewCard(
                                preferences = preferences,
                                drawerApps = previewDrawerApps,
                                externalIconMap = externalIconMap,
                                showCategoryFolderBgPreview = showCategoryFolderBgInDrawerPreview
                            )
                            Surface(
                                onClick = {
                                    drawerPreviewFolderBgOverride = !showCategoryFolderBgInDrawerPreview
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = if (showCategoryFolderBgInDrawerPreview) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f)
                                },
                                contentColor = if (showCategoryFolderBgInDrawerPreview) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                ),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp)
                                    .testTag("drawer_preview_mode_toggle")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(
                                        horizontal = if (showCategoryFolderBgInDrawerPreview) 10.dp else 8.dp,
                                        vertical = 6.dp
                                    )
                                ) {
                                    Icon(
                                        imageVector = if (showCategoryFolderBgInDrawerPreview) {
                                            Icons.Outlined.Apps
                                        } else {
                                            Icons.Outlined.Wallpaper
                                        },
                                        contentDescription = if (showCategoryFolderBgInDrawerPreview) {
                                            "Switch to Drawer preview"
                                        } else {
                                            "Switch to Folder Background preview"
                                        },
                                        modifier = Modifier.size(14.dp)
                                    )
                                    if (showCategoryFolderBgInDrawerPreview) {
                                        Text(
                                            text = "Folder Bg",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                SettingsTab.GESTURES -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(if (isSidePane) 12.dp else 8.dp),
                        modifier = previewModifier.testTag("gestures_settings_pinned_preview")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Live Preview",
                                style = if (isSidePane) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelMedium,
                                color = if (isSidePane) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (isSidePane) {
                                Text(
                                    text = "Gesture actions and navigation shortcuts",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            val adaptive = remember(maxWidth, maxHeight) {
                calculateAdaptiveLayoutMetrics(maxWidth, maxHeight)
            }

            val settingsListPane: @Composable (Modifier) -> Unit = { listModifier ->
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(
                        horizontal = adaptive.settingsHorizontalPadding,
                        vertical = if (adaptive.isTablet) 18.dp else 14.dp
                    ),
                    modifier = listModifier
                        .fillMaxWidth()
                        .widthIn(max = adaptive.settingsContentMaxWidth)
                        .testTag("settings_list")
                ) {
                    if (selectedTab == SettingsTab.HOME) {
                        item(key = "home_layout_section") {
                            SettingsDropdownSectionCard(
                                title = "Home Layout",
                                subtitle = "Grid columns, layout lock, feed, and new app placement",
                                icon = Icons.Outlined.Home,
                                sectionTag = "settings_home_layout_section"
                            ) {
                                PresetControlledSection(
                                    rowTag = "home_layout_presets",
                                    showPreviewBar = false,
                                    activePresetId = preferences.activeSectionPresets["home_layout_presets"],
                                    onSelectPreset = { preset ->
                                        preset.onClick()
                                        viewModel.activateSectionPreset("home_layout_presets", preset.id)
                                    },
                                    onDisablePreset = { viewModel.deactivateSectionPreset("home_layout_presets") },
                                    presets = listOf(
                                        SectionPresetItem(
                                            id = "minimal",
                                            title = "Minimal",
                                            subtitle = "No labels · Clean",
                                            accentHex = 0xFF548264L,
                                            selected = false,
                                            icon = Icons.Outlined.Home,
                                            isClearPreview = true,
                                            onClick = { viewModel.applyHomeLayoutPreset(showLabels = false, showDrawerArrow = false) }
                                        ),
                                        SectionPresetItem(
                                            id = "balanced",
                                            title = "Balanced",
                                            subtitle = "Labels + arrow",
                                            accentHex = 0xFF4A6F94L,
                                            selected = false,
                                            icon = Icons.Outlined.Apps,
                                            onClick = { viewModel.applyHomeLayoutPreset(showLabels = true, showDrawerArrow = true) }
                                        ),
                                        SectionPresetItem(
                                            id = "dense",
                                            title = "Dense",
                                            subtitle = "Labels · Compact",
                                            accentHex = 0xFF72649EL,
                                            selected = false,
                                            icon = Icons.Outlined.Apps,
                                            isSolidPreview = true,
                                            onClick = { viewModel.applyHomeLayoutPreset(showLabels = true, showDrawerArrow = true) }
                                        ),
                                        SectionPresetItem(
                                            id = "clean_grid",
                                            title = "Clean Grid",
                                            subtitle = "Icons only · Arrow",
                                            accentHex = 0xFF93733FL,
                                            selected = false,
                                            icon = Icons.Outlined.AutoAwesome,
                                            isOutlinePreview = true,
                                            onClick = { viewModel.applyHomeLayoutPreset(showLabels = false, showDrawerArrow = true) }
                                        )
                                    )
                                ) {
                                SettingsSubheader("Layout & Feed")
                                ToggleRow(
                                    title = "Lock Home Layout",
                                    subtitle = "Disable app/widget movement and screen popups",
                                    checked = preferences.homeLayoutLocked,
                                    onCheckedChange = viewModel::setHomeLayoutLocked,
                                    modifier = Modifier.testTag("home_layout_locked_toggle")
                                )
                                ToggleRow(
                                    title = "Add New Apps to Home Screen",
                                    subtitle = "Automatically add newly installed apps to an open Home slot",
                                    checked = preferences.installNewAppsToHomeScreen,
                                    onCheckedChange = viewModel::setInstallNewAppsToHomeScreen,
                                    modifier = Modifier.testTag("install_new_apps_to_home_toggle")
                                )
                                ToggleRow(
                                    title = "Google Discover Feed",
                                    subtitle = "Swipe right from home to open the native Google Discover feed",
                                    checked = preferences.feedPluginEnabled,
                                    onCheckedChange = viewModel::setFeedPluginEnabled,
                                    modifier = Modifier.testTag("settings_still_feed_plugin_toggle")
                                )
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp)
                                        .testTag("google_app_info_card")
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(12.dp)
                                    ) {
                                        Text(
                                            text = "Google App & Feed Tips",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "If Google Discover stops loading after an update: open Google App Info → tap ⋮ → Uninstall updates, then open Play Store → Google App → tap ⋮ → uncheck Enable auto-update.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.testTag("google_app_info_text")
                                        )
                                        Button(
                                            onClick = { showGoogleFeedSetupPage = true },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("google_feed_setup_button")
                                        ) {
                                            Text(
                                                text = "Set Up Google App Feed",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    runCatching {
                                                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                            data = Uri.fromParts("package", StillFeedBridgeClient.GOOGLE_APP_PACKAGE, null)
                                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                        }
                                                        context.startActivity(intent)
                                                    }
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("google_app_info_button")
                                            ) {
                                                Text(
                                                    text = "App Info",
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    val openedPlay = runCatching {
                                                        val marketIntent = Intent(
                                                            Intent.ACTION_VIEW,
                                                            Uri.parse("market://details?id=${StillFeedBridgeClient.GOOGLE_APP_PACKAGE}")
                                                        ).apply {
                                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                        }
                                                        context.startActivity(marketIntent)
                                                    }.isSuccess
                                                    if (!openedPlay) {
                                                        runCatching {
                                                            val webIntent = Intent(
                                                                Intent.ACTION_VIEW,
                                                                Uri.parse("https://play.google.com/store/apps/details?id=${StillFeedBridgeClient.GOOGLE_APP_PACKAGE}")
                                                            ).apply {
                                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                            }
                                                            context.startActivity(webIntent)
                                                        }
                                                    }
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("google_play_store_button")
                                            ) {
                                                Text(
                                                    text = "Play Store",
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                                ToggleRow(
                                    title = "App Drawer Up Arrow",
                                    subtitle = "Show an arrow above the dock to open the drawer",
                                    checked = preferences.showDrawerArrow,
                                    onCheckedChange = viewModel::setShowDrawerArrow,
                                    modifier = Modifier.testTag("show_drawer_arrow_toggle")
                                )
                                ToggleRow(
                                    title = "Show Labels on Home",
                                    subtitle = "Hide for a pure icon canvas",
                                    checked = preferences.showAppLabelsHome,
                                    onCheckedChange = viewModel::setShowAppLabelsHome,
                                    modifier = Modifier.testTag("show_home_labels_toggle")
                                )
                                }
                                SettingsSubheader("Grid Size", showTopDivider = true)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    GRID_SIZE_PRESETS.forEach { (cols, rows) ->
                                        val isSelected = preferences.gridColumns == cols && preferences.gridRows == rows
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { viewModel.setGridSize(cols, rows) },
                                            label = { Text("$cols × $rows") },
                                            modifier = Modifier.testTag("grid_size_${cols}x${rows}")
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                SettingGroupLabel("Columns (${preferences.gridColumns})")
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.testTag("grid_columns_row")
                                ) {
                                    (3..8).forEach { cols ->
                                        FilterChip(
                                            selected = preferences.gridColumns == cols,
                                            onClick = { viewModel.setGridColumns(cols) },
                                            label = { Text("$cols") },
                                            modifier = Modifier.testTag("grid_cols_$cols")
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                SettingGroupLabel("Rows (${preferences.gridRows})")
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.testTag("grid_rows_row")
                                ) {
                                    (4..8).forEach { rows ->
                                        FilterChip(
                                            selected = preferences.gridRows == rows,
                                            onClick = { viewModel.setGridRows(rows) },
                                            label = { Text("$rows") },
                                            modifier = Modifier.testTag("grid_rows_$rows")
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "home_dock_section") {
                            SettingsToggleDropdownCard(
                                title = "Dock",
                                subtitle = "Pinned quick-launch bar, icon count, size, and labels",
                                icon = Icons.Outlined.ViewCarousel,
                                checked = preferences.showDock,
                                onCheckedChange = viewModel::setShowDock,
                                sectionTag = "settings_dock_section",
                                toggleTag = "show_dock_toggle",
                                initialExpanded = false
                            ) {
                                PresetControlledSection(
                                    rowTag = "dock_presets",
                                    activePresetId = preferences.activeSectionPresets["dock_presets"],
                                    onSelectPreset = { preset ->
                                        preset.onClick()
                                        viewModel.activateSectionPreset("dock_presets", preset.id)
                                    },
                                    onDisablePreset = { viewModel.deactivateSectionPreset("dock_presets") },
                                    presets = listOf(
                                        SectionPresetItem(
                                            id = "frosted_pill",
                                            title = "Frosted Pill",
                                            subtitle = "Soft glass dock",
                                            accentHex = 0xFF548264L,
                                            selected = false,
                                            cornerDp = 16,
                                            onClick = {
                                                viewModel.applyDockPreset(
                                                    style = DockStyle.ROUNDED,
                                                    showLabels = false,
                                                    backgroundEnabled = true,
                                                    opacity = 0.34f,
                                                    blurDp = 10f,
                                                    cornerRadiusDp = 24,
                                                    showBorder = true
                                                )
                                            }
                                        ),
                                        SectionPresetItem(
                                            id = "floating",
                                            title = "Floating",
                                            subtitle = "Clear icons only",
                                            accentHex = 0xFF4A6F94L,
                                            selected = false,
                                            isClearPreview = true,
                                            onClick = {
                                                viewModel.applyDockPreset(
                                                    style = DockStyle.NONE,
                                                    showLabels = false,
                                                    backgroundEnabled = false,
                                                    opacity = 0f,
                                                    blurDp = 0f,
                                                    cornerRadiusDp = 22,
                                                    showBorder = false
                                                )
                                            }
                                        ),
                                        SectionPresetItem(
                                            id = "matte_bar",
                                            title = "Matte Bar",
                                            subtitle = "Crisp solid bar",
                                            accentHex = 0xFF93733FL,
                                            selected = false,
                                            isSolidPreview = true,
                                            cornerDp = 6,
                                            onClick = {
                                                viewModel.applyDockPreset(
                                                    style = DockStyle.RECTANGLE,
                                                    showLabels = false,
                                                    backgroundEnabled = true,
                                                    opacity = 0.96f,
                                                    blurDp = 0f,
                                                    cornerRadiusDp = 16,
                                                    showBorder = true,
                                                    colorHex = 0xFFF4F1EAL,
                                                    updateColor = true
                                                )
                                            }
                                        ),
                                        SectionPresetItem(
                                            id = "shelf_3d",
                                            title = "3D Shelf",
                                            subtitle = "Elevated glass",
                                            accentHex = 0xFF72649EL,
                                            selected = false,
                                            cornerDp = 10,
                                            onClick = {
                                                viewModel.applyDockPreset(
                                                    style = DockStyle.SHELF_3D,
                                                    showLabels = false,
                                                    backgroundEnabled = true,
                                                    opacity = 0.38f,
                                                    blurDp = 10f,
                                                    cornerRadiusDp = 20,
                                                    showBorder = true
                                                )
                                            }
                                        )
                                    )
                                ) {
                                SettingGroupLabel("Dock Grid Size")
                                val dockColumnOptions = if (adaptive.isTablet) (3..12).toList() else (3..8).toList()
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.testTag("dock_grid_size_row")
                                ) {
                                    dockColumnOptions.forEach { cols ->
                                        FilterChip(
                                            selected = preferences.dockColumns == cols,
                                            onClick = { viewModel.setDockColumns(cols) },
                                            label = { Text("$cols icons") },
                                            modifier = Modifier.testTag("dock_grid_size_$cols")
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                SettingsSliderHeader(
                                    label = "Dock Icon Size",
                                    valueText = "${preferences.dockIconSizeDp} dp"
                                )
                                Slider(
                                    value = preferences.dockIconSizeDp.coerceIn(36, 84).toFloat(),
                                    onValueChange = { viewModel.setDockIconSizeDp(it.roundToInt()) },
                                    valueRange = 36f..84f,
                                    modifier = Modifier.testTag("dock_icon_size_slider")
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                ToggleRow(
                                    title = "Dock Labels",
                                    subtitle = "Show app names below Dock icons",
                                    checked = preferences.showDockLabels,
                                    onCheckedChange = viewModel::setShowDockLabels,
                                    modifier = Modifier.testTag("show_dock_labels_toggle")
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                ToggleRow(
                                    title = "Show Dock in App Drawer",
                                    subtitle = "Display dock icons at the bottom of the app drawer",
                                    checked = preferences.showDockInDrawer,
                                    onCheckedChange = viewModel::setShowDockInDrawer,
                                    modifier = Modifier.testTag("show_dock_in_drawer_home_toggle")
                                )
                                SettingsSubheader("Dock Style", showTopDivider = true)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.testTag("dock_style_row")
                                ) {
                                    DockStyle.entries.forEach { style ->
                                        FilterChip(
                                            selected = preferences.dockStyle == style,
                                            onClick = { viewModel.setDockStyle(style) },
                                            label = { Text(style.displayName) },
                                            modifier = Modifier.testTag("dock_style_${style.name.lowercase()}")
                                        )
                                    }
                                }
                                SettingsSubheader("Dock Background", showTopDivider = true)
                                SettingsSliderHeader(
                                    label = "Dock Background Width",
                                    valueText = if (preferences.dockWidthPercent == 0) "Auto" else "${preferences.dockWidthPercent}%"
                                )
                                Slider(
                                    value = if (preferences.dockWidthPercent == 0) 35f else preferences.dockWidthPercent.coerceIn(40, 100).toFloat(),
                                    onValueChange = { raw ->
                                        val v = raw.roundToInt()
                                        viewModel.setDockWidthPercent(if (v < 40) 0 else v)
                                    },
                                    valueRange = 35f..100f,
                                    modifier = Modifier.testTag("dock_bg_width_slider")
                                )
                                SettingsSliderHeader(
                                    label = "Dock Background Height",
                                    valueText = if (preferences.dockHeightDp == 0) "Auto" else "${preferences.dockHeightDp} dp"
                                )
                                Slider(
                                    value = if (preferences.dockHeightDp == 0) 48f else preferences.dockHeightDp.coerceIn(52, 180).toFloat(),
                                    onValueChange = { raw ->
                                        val v = raw.roundToInt()
                                        viewModel.setDockHeightDp(if (v < 52) 0 else v)
                                    },
                                    valueRange = 48f..180f,
                                    modifier = Modifier.testTag("dock_bg_height_slider")
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                if (preferences.dockStyle == DockStyle.NONE) {
                                    Text(
                                        text = "No background is applied. Choose Rounded, Rectangle, or 3D Shelf above to customize color, opacity, or border.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .padding(horizontal = 4.dp, vertical = 4.dp)
                                            .testTag("dock_style_none_notice")
                                    )
                                } else {
                                    SurfaceBackgroundControls(
                                        backgroundEnabled = preferences.dockBackgroundEnabled,
                                        colorHex = preferences.dockBackgroundColorHex,
                                        opacity = preferences.dockBackgroundOpacity,
                                        blurDp = preferences.dockBackgroundBlurDp,
                                        cornerRadiusDp = preferences.dockCornerRadiusDp,
                                        showBorder = preferences.dockShowBorder,
                                        borderColorHex = preferences.dockBorderColorHex,
                                        borderWidthDp = preferences.dockBorderWidthDp,
                                        borderSubtitle = "Draw a crisp outline around the Dock",
                                        tagPrefix = "dock_bg",
                                        enabled = true,
                                        disabledNotice = null,
                                        onApplyPreset = { enabled, opacity, blur, radius, showBorder, color, updateColor ->
                                            viewModel.applyDockDesignPreset(
                                                backgroundEnabled = enabled,
                                                opacity = opacity,
                                                blurDp = blur,
                                                cornerRadiusDp = radius,
                                                showBorder = showBorder,
                                                colorHex = color,
                                                updateColor = updateColor
                                            )
                                        },
                                        onSelectColorHex = viewModel::setDockBackgroundColorHex,
                                        onChangeOpacity = viewModel::setDockBackgroundOpacity,
                                        onChangeBlurDp = viewModel::setDockBackgroundBlurDp,
                                        onChangeCornerRadiusDp = viewModel::setDockCornerRadiusDp,
                                        onToggleBorder = viewModel::setDockShowBorder,
                                        onSelectBorderColorHex = viewModel::setDockBorderColorHex,
                                        onChangeBorderWidthDp = viewModel::setDockBorderWidthDp,
                                        onResetStyle = viewModel::resetDockStyle
                                    )
                                }
                                }
                            }
                        }

                        item(key = "home_search_bar_section") {
                            SettingsToggleDropdownCard(
                                title = "Persistent Search Bar",
                                subtitle = "Search mode, placement, and prompt labels",
                                icon = Icons.Outlined.Search,
                                checked = preferences.persistentSearchBarEnabled,
                                onCheckedChange = viewModel::setPersistentSearchBarEnabled,
                                sectionTag = "settings_search_bar_section",
                                toggleTag = "persistent_search_bar_toggle"
                            ) {
                                PresetControlledSection(
                                    rowTag = "search_bar_presets",
                                    activePresetId = preferences.activeSectionPresets["search_bar_presets"],
                                    onSelectPreset = { preset ->
                                        preset.onClick()
                                        viewModel.activateSectionPreset("search_bar_presets", preset.id)
                                    },
                                    onDisablePreset = { viewModel.deactivateSectionPreset("search_bar_presets") },
                                    presets = listOf(
                                        SectionPresetItem(
                                            id = "frosted_pill",
                                            title = "Frosted Pill",
                                            subtitle = "Soft glass bar",
                                            accentHex = 0xFF548264L,
                                            selected = false,
                                            icon = Icons.Outlined.Search,
                                            cornerDp = 16,
                                            onClick = {
                                                viewModel.applySearchBarPreset(
                                                    style = SearchBarStyle.COMPACT_BAR,
                                                    showLabels = true,
                                                    backgroundEnabled = true,
                                                    opacity = 0.34f,
                                                    blurDp = 10f,
                                                    cornerRadiusDp = 24,
                                                    showBorder = true
                                                )
                                            }
                                        ),
                                        SectionPresetItem(
                                            id = "minimal_orb",
                                            title = "Minimal Orb",
                                            subtitle = "Compact circle",
                                            accentHex = 0xFF4A6F94L,
                                            selected = false,
                                            icon = Icons.Outlined.Search,
                                            cornerDp = 16,
                                            onClick = {
                                                viewModel.applySearchBarPreset(
                                                    style = SearchBarStyle.CIRCLE_BUTTON,
                                                    showLabels = false,
                                                    backgroundEnabled = true,
                                                    opacity = 0.34f,
                                                    blurDp = 10f,
                                                    cornerRadiusDp = 28,
                                                    showBorder = true
                                                )
                                            }
                                        ),
                                        SectionPresetItem(
                                            id = "solid_bar",
                                            title = "Solid Bar",
                                            subtitle = "Full matte bar",
                                            accentHex = 0xFF93733FL,
                                            selected = false,
                                            icon = Icons.Outlined.Search,
                                            isSolidPreview = true,
                                            cornerDp = 8,
                                            onClick = {
                                                viewModel.applySearchBarPreset(
                                                    style = SearchBarStyle.FULL_BAR,
                                                    showLabels = true,
                                                    backgroundEnabled = true,
                                                    opacity = 0.96f,
                                                    blurDp = 0f,
                                                    cornerRadiusDp = 18,
                                                    showBorder = true,
                                                    colorHex = 0xFFF4F1EAL,
                                                    updateColor = true
                                                )
                                            }
                                        ),
                                        SectionPresetItem(
                                            id = "glass_outline",
                                            title = "Glass Outline",
                                            subtitle = "Crisp clear ring",
                                            accentHex = 0xFF72649EL,
                                            selected = false,
                                            icon = Icons.Outlined.Search,
                                            isOutlinePreview = true,
                                            cornerDp = 16,
                                            onClick = {
                                                viewModel.applySearchBarPreset(
                                                    style = SearchBarStyle.COMPACT_BAR,
                                                    showLabels = true,
                                                    backgroundEnabled = true,
                                                    opacity = 0f,
                                                    blurDp = 0f,
                                                    cornerRadiusDp = 24,
                                                    showBorder = true
                                                )
                                            }
                                        )
                                    )
                                ) {
                                SettingGroupLabel("Search Bar Mode")
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.testTag("search_bar_mode_row")
                                ) {
                                    SearchBarMode.entries.forEach { mode ->
                                        FilterChip(
                                            selected = preferences.searchBarMode == mode,
                                            onClick = { viewModel.setSearchBarMode(mode) },
                                            label = { Text(mode.displayName) },
                                            modifier = Modifier.testTag("search_bar_mode_${mode.name.lowercase()}")
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                SettingGroupLabel("Search Bar Style")
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.testTag("search_bar_style_row")
                                ) {
                                    SearchBarStyle.entries.forEach { style ->
                                        FilterChip(
                                            selected = preferences.searchBarStyle == style,
                                            onClick = { viewModel.setSearchBarStyle(style) },
                                            label = { Text(style.displayName) },
                                            modifier = Modifier.testTag("search_bar_style_${style.name.lowercase()}")
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                SettingGroupLabel("Search Bar Position")
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.testTag("search_bar_position_row")
                                ) {
                                    SearchBarPosition.entries.forEach { pos ->
                                        FilterChip(
                                            selected = preferences.searchBarPosition == pos,
                                            onClick = { viewModel.setSearchBarPosition(pos) },
                                            label = { Text(pos.displayName) },
                                            modifier = Modifier.testTag("search_bar_pos_${pos.name.lowercase()}")
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                ToggleRow(
                                    title = "Search Bar Labels",
                                    subtitle = "Show prompt text inside the persistent search bar",
                                    checked = preferences.showSearchBarLabels,
                                    onCheckedChange = viewModel::setShowSearchBarLabels,
                                    modifier = Modifier.testTag("show_search_bar_labels_toggle")
                                )


                                SettingsSubheader("Search Bar Background", showTopDivider = true)
                                if (preferences.searchBarMode == SearchBarMode.GOOGLE_SEARCH) {
                                    ToggleRow(
                                        title = "Monochrome Google Icon",
                                        subtitle = "Match the Google G icon tint to your bar theme",
                                        checked = preferences.searchBarGoogleIconMonochrome,
                                        onCheckedChange = viewModel::setSearchBarGoogleIconMonochrome,
                                        modifier = Modifier.testTag("search_bar_google_mono_toggle")
                                    )
                                } else {
                                    SettingGroupLabel("Search Icon Color")
                                    SurfaceColorSwatchRow(
                                        selectedHex = preferences.searchBarAppIconColorHex,
                                        defaultSwatchColor = MaterialTheme.colorScheme.primary,
                                        rowTag = "search_bar_app_color_row",
                                        itemTagPrefix = "search_bar_app_color",
                                        onSelectHex = viewModel::setSearchBarAppIconColorHex
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                SurfaceBackgroundControls(
                                    backgroundEnabled = preferences.searchBarBackgroundEnabled,
                                    colorHex = preferences.searchBarColorHex,
                                    opacity = preferences.searchBarOpacity,
                                    blurDp = preferences.searchBarBlurDp,
                                    cornerRadiusDp = preferences.searchBarCornerRadiusDp,
                                    showBorder = preferences.searchBarShowBorder,
                                    borderColorHex = preferences.searchBarBorderColorHex,
                                    borderWidthDp = preferences.searchBarBorderWidthDp,
                                    borderSubtitle = "Draw a crisp outline around the Search Bar",
                                    tagPrefix = "search_bar_bg",
                                    enabled = true,
                                    disabledNotice = null,
                                    onApplyPreset = { enabled, opacity, blur, radius, showBorder, color, updateColor ->
                                        viewModel.applySearchBarDesignPreset(
                                            backgroundEnabled = enabled,
                                            opacity = opacity,
                                            blurDp = blur,
                                            cornerRadiusDp = radius,
                                            showBorder = showBorder,
                                            colorHex = color,
                                            updateColor = updateColor
                                        )
                                    },
                                    onSelectColorHex = viewModel::setSearchBarColorHex,
                                    onChangeOpacity = viewModel::setSearchBarOpacity,
                                    onChangeBlurDp = viewModel::setSearchBarBlurDp,
                                    onChangeCornerRadiusDp = viewModel::setSearchBarCornerRadiusDp,
                                    onToggleBorder = viewModel::setSearchBarShowBorder,
                                    onSelectBorderColorHex = viewModel::setSearchBarBorderColorHex,
                                    onChangeBorderWidthDp = viewModel::setSearchBarBorderWidthDp,
                                    onResetStyle = viewModel::resetSearchBarStyle
                                )

                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "After a Google app update, open Google App Info → ⋮ → Uninstall updates (or Force stop once) and uncheck Enable auto-update in Google Play Store.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp, vertical = 4.dp)
                                        .testTag("google_feed_troubleshooting_text")
                                )
                                }
                            }
                        }

                        item(key = "home_widget_bg_section") {
                            SettingsDropdownSectionCard(
                                title = "Widgets",
                                subtitle = "Background, tint, blur, corners, and border for Home widgets",
                                icon = Icons.Outlined.Widgets,
                                sectionTag = "home_widget_bg_card",
                                initialExpanded = false
                            ) {
                                PresetControlledSection(
                                    rowTag = "widget_presets",
                                    activePresetId = preferences.activeSectionPresets["widget_presets"],
                                    onSelectPreset = { preset ->
                                        preset.onClick()
                                        viewModel.activateSectionPreset("widget_presets", preset.id)
                                    },
                                    onDisablePreset = { viewModel.deactivateSectionPreset("widget_presets") },
                                    presets = listOf(
                                        SectionPresetItem(
                                            id = "frosted_glass",
                                            title = "Frosted Glass",
                                            subtitle = "Translucent card",
                                            accentHex = 0xFF548264L,
                                            selected = false,
                                            icon = Icons.Outlined.Widgets,
                                            cornerDp = 12,
                                            onClick = {
                                                viewModel.applyWidgetDesignPreset(
                                                    backgroundEnabled = true,
                                                    opacity = 0.34f,
                                                    blurDp = 10f,
                                                    cornerRadiusDp = 22,
                                                    showBorder = true,
                                                    colorHex = null,
                                                    updateColor = false
                                                )
                                            }
                                        ),
                                        SectionPresetItem(
                                            id = "matte_card",
                                            title = "Matte Card",
                                            subtitle = "Solid alabaster",
                                            accentHex = 0xFF93733FL,
                                            selected = false,
                                            icon = Icons.Outlined.Widgets,
                                            isSolidPreview = true,
                                            cornerDp = 10,
                                            onClick = {
                                                viewModel.applyWidgetDesignPreset(
                                                    backgroundEnabled = true,
                                                    opacity = 1.0f,
                                                    blurDp = 0f,
                                                    cornerRadiusDp = 18,
                                                    showBorder = true,
                                                    colorHex = 0xFFF4F1EAL,
                                                    updateColor = true
                                                )
                                            }
                                        ),
                                        SectionPresetItem(
                                            id = "crisp_outline",
                                            title = "Crisp Outline",
                                            subtitle = "Clear with border",
                                            accentHex = 0xFF4A6F94L,
                                            selected = false,
                                            icon = Icons.Outlined.Widgets,
                                            isOutlinePreview = true,
                                            cornerDp = 12,
                                            onClick = {
                                                viewModel.applyWidgetDesignPreset(
                                                    backgroundEnabled = true,
                                                    opacity = 0f,
                                                    blurDp = 0f,
                                                    cornerRadiusDp = 22,
                                                    showBorder = true,
                                                    colorHex = null,
                                                    updateColor = false
                                                )
                                            }
                                        ),
                                        SectionPresetItem(
                                            id = "clear",
                                            title = "Clear",
                                            subtitle = "Floating content",
                                            accentHex = 0xFF72649EL,
                                            selected = false,
                                            icon = Icons.Outlined.Widgets,
                                            isClearPreview = true,
                                            cornerDp = 12,
                                            onClick = {
                                                viewModel.applyWidgetDesignPreset(
                                                    backgroundEnabled = false,
                                                    opacity = 0f,
                                                    blurDp = 0f,
                                                    cornerRadiusDp = preferences.widgetCornerRadiusDp,
                                                    showBorder = false,
                                                    colorHex = null,
                                                    updateColor = false
                                                )
                                            }
                                        )
                                    )
                                ) {
                                SurfaceBackgroundControls(
                                    backgroundEnabled = preferences.clockBackgroundEnabled,
                                    colorHex = preferences.clockBackgroundColorHex,
                                    opacity = preferences.clockBackgroundOpacity,
                                    blurDp = preferences.clockBackgroundBlurDp,
                                    cornerRadiusDp = preferences.widgetCornerRadiusDp,
                                    showBorder = preferences.widgetShowBorder,
                                    borderColorHex = preferences.widgetBorderColorHex,
                                    borderWidthDp = preferences.widgetBorderWidthDp,
                                    borderSubtitle = "Draw a crisp outline around Home widgets",
                                    tagPrefix = "home_widget_bg",
                                    enabled = true,
                                    disabledNotice = null,
                                    onApplyPreset = { enabled, opacity, blur, radius, showBorder, color, updateColor ->
                                        viewModel.applyWidgetDesignPreset(
                                            backgroundEnabled = enabled,
                                            opacity = opacity,
                                            blurDp = blur,
                                            cornerRadiusDp = radius,
                                            showBorder = showBorder,
                                            colorHex = color,
                                            updateColor = updateColor
                                        )
                                    },
                                    onSelectColorHex = viewModel::setWidgetBackgroundColorHex,
                                    onChangeOpacity = viewModel::setWidgetBackgroundOpacity,
                                    onChangeBlurDp = viewModel::setWidgetBackgroundBlurDp,
                                    onChangeCornerRadiusDp = viewModel::setWidgetCornerRadiusDp,
                                    onToggleBorder = viewModel::setWidgetShowBorder,
                                    onSelectBorderColorHex = viewModel::setWidgetBorderColorHex,
                                    onChangeBorderWidthDp = viewModel::setWidgetBorderWidthDp,
                                    onResetStyle = viewModel::resetWidgetStyle
                                )
                                }
                            }
                        }

                        item(key = "home_icons_section") {
                            SettingsDropdownSectionCard(
                                title = "Icons & Badges",
                                subtitle = "Icon pack styling, sizing, and notification badges",
                                icon = Icons.Outlined.Apps,
                                sectionTag = "settings_icons_section"
                            ) {
                                PresetControlledSection(
                                    rowTag = "icons_presets",
                                    activePresetId = preferences.activeSectionPresets["icons_presets"],
                                    onSelectPreset = { preset ->
                                        preset.onClick()
                                        viewModel.activateSectionPreset("icons_presets", preset.id)
                                    },
                                    onDisablePreset = { viewModel.deactivateSectionPreset("icons_presets") },
                                    presets = listOf(
                                        SectionPresetItem(
                                            id = "compact",
                                            title = "Compact",
                                            subtitle = "48 dp · Dots",
                                            accentHex = 0xFF4A6F94L,
                                            selected = false,
                                            icon = Icons.Outlined.Apps,
                                            onClick = { viewModel.applyIconsPreset(48, badgesEnabled = true, badgeStyle = NotificationBadgeStyle.DOT) }
                                        ),
                                        SectionPresetItem(
                                            id = "balanced",
                                            title = "Balanced",
                                            subtitle = "56 dp · Dots",
                                            accentHex = 0xFF548264L,
                                            selected = false,
                                            icon = Icons.Outlined.Apps,
                                            onClick = { viewModel.applyIconsPreset(56, badgesEnabled = true, badgeStyle = NotificationBadgeStyle.DOT) }
                                        ),
                                        SectionPresetItem(
                                            id = "large",
                                            title = "Large",
                                            subtitle = "66 dp · Numbers",
                                            accentHex = 0xFF72649EL,
                                            selected = false,
                                            icon = Icons.Outlined.NotificationsNone,
                                            isSolidPreview = true,
                                            onClick = { viewModel.applyIconsPreset(66, badgesEnabled = true, badgeStyle = NotificationBadgeStyle.NUMBER) }
                                        ),
                                        SectionPresetItem(
                                            id = "minimal",
                                            title = "Clean",
                                            subtitle = "54 dp · No badges",
                                            accentHex = 0xFF93733FL,
                                            selected = false,
                                            icon = Icons.Outlined.Apps,
                                            isClearPreview = true,
                                            onClick = { viewModel.applyIconsPreset(54, badgesEnabled = false, badgeStyle = NotificationBadgeStyle.DOT) }
                                        )
                                    )
                                ) {
                                val activePackName = remember(
                                    preferences.externalIconPackPackage,
                                    preferences.iconPackStyle,
                                    externalIconPacks
                                ) {
                                    val pkg = preferences.externalIconPackPackage
                                    if (pkg == null) {
                                        preferences.iconPackStyle.displayName
                                    } else {
                                        externalIconPacks.firstOrNull { it.packageName == pkg }?.label ?: "Custom Pack"
                                    }
                                }
                                val totalPackCount = IconPackStyle.entries.size + externalIconPacks.size
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    SettingsSubheader("Icon Pack", modifier = Modifier.weight(1f))
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ) {
                                        Text(
                                            text = "$activePackName · $totalPackCount",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .widthIn(max = 180.dp)
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp)
                                    ) {
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("detected_icon_packs_list")
                                        ) {
                                            items(
                                                items = IconPackStyle.entries,
                                                key = { "icon_pack_builtin_${it.name}" }
                                            ) { style ->
                                                val builtInSelected = preferences.externalIconPackPackage == null &&
                                                    preferences.iconPackStyle == style
                                                val tag = if (style == IconPackStyle.SYSTEM) {
                                                    "icon_pack_chip_system"
                                                } else {
                                                    "icon_pack_chip_${style.name.lowercase()}"
                                                }
                                                CompactIconPackTile(
                                                    label = style.displayName,
                                                    selected = builtInSelected,
                                                    iconBitmap = null,
                                                    builtInStyle = style,
                                                    onClick = { viewModel.setIconPackStyle(style) },
                                                    modifier = Modifier.testTag(tag)
                                                )
                                            }
                                            items(
                                                items = externalIconPacks,
                                                key = { it.packageName }
                                            ) { ext ->
                                                val packSelected = preferences.externalIconPackPackage == ext.packageName
                                                val packBitmap = remember(ext.icon) {
                                                    runCatching {
                                                        ext.icon?.toBitmap(width = 72, height = 72)?.asImageBitmap()
                                                    }.getOrNull()
                                                }
                                                CompactIconPackTile(
                                                    label = ext.label,
                                                    selected = packSelected,
                                                    iconBitmap = packBitmap,
                                                    onClick = { viewModel.setExternalIconPack(ext.packageName) },
                                                    modifier = Modifier.testTag("icon_pack_chip_${ext.packageName}")
                                                )
                                            }
                                        }
                                        if (externalIconPacks.isEmpty()) {
                                            Text(
                                                text = "Choose a built-in pack above, or install third-party icon packs from the Play Store.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 6.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                SettingsSliderHeader(
                                    label = "Icon Size",
                                    valueText = "${preferences.iconSizeDp} dp"
                                )
                                Slider(
                                    value = preferences.iconSizeDp.coerceIn(40, 84).toFloat(),
                                    onValueChange = { viewModel.setIconSizeDp(it.roundToInt()) },
                                    valueRange = 40f..84f,
                                    modifier = Modifier.testTag("icon_size_slider")
                                 )

                                 Spacer(modifier = Modifier.height(10.dp))
                                 ToggleRow(
                                     title = "Match Unthemed Icon Shape",
                                     subtitle = "Automatically match unthemed icons' shape to themed ones",
                                     checked = preferences.matchUnthemedIconShape,
                                     onCheckedChange = viewModel::setMatchUnthemedIconShape,
                                     modifier = Modifier.testTag("match_unthemed_icon_shape_toggle")
                                 )
                                 Spacer(modifier = Modifier.height(8.dp))
                                 Row(
                                     modifier = Modifier.fillMaxWidth(),
                                     verticalAlignment = Alignment.CenterVertically,
                                     horizontalArrangement = Arrangement.SpaceBetween
                                 ) {
                                     Column(modifier = Modifier.weight(1f)) {
                                         Text(
                                             text = "Autogen Icon Shapes",
                                             style = MaterialTheme.typography.bodyMedium,
                                             fontWeight = FontWeight.Medium,
                                             color = MaterialTheme.colorScheme.onSurface
                                         )
                                         Text(
                                             text = "Re-generate and sync app icon shapes",
                                             style = MaterialTheme.typography.bodySmall,
                                             color = MaterialTheme.colorScheme.onSurfaceVariant
                                         )
                                     }
                                     TextButton(
                                         onClick = { viewModel.autogenIconShapes() },
                                         modifier = Modifier.testTag("icon_autogen_button")
                                     ) {
                                         Text("Autogen")
                                     }
                                 }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_notification_badges_section")
                                ) {
                                    SettingsSubheader("Notification Badges", showTopDivider = true)
                                    ToggleRow(
                                        title = "Notification Badges",
                                        subtitle = "Show dot or numeric badges on Home, Dock, and App Drawer icons",
                                        checked = preferences.notificationDotsEnabled,
                                        onCheckedChange = viewModel::setNotificationDotsEnabled,
                                        modifier = Modifier.testTag("notification_dots_toggle")
                                    )
                                    if (preferences.notificationDotsEnabled) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        SettingGroupLabel("Badge Style")
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.testTag("badge_style_row")
                                        ) {
                                            NotificationBadgeStyle.entries.forEach { style ->
                                                FilterChip(
                                                    selected = preferences.notificationBadgeStyle == style,
                                                    onClick = { viewModel.setNotificationBadgeStyle(style) },
                                                    label = { Text(style.displayName) },
                                                    modifier = Modifier.testTag("badge_style_${style.name.lowercase()}")
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))
                                        SettingGroupLabel("Badge Color")
                                        val badgeSwatches = listOf(
                                            "Accent" to null,
                                            "Crimson" to 0xFFD94B3DL,
                                            "Terracotta" to 0xFFB55D45L,
                                            "Sage" to 0xFF548264L,
                                            "Slate" to 0xFF4A6F94L,
                                            "Amber" to 0xFFD97706L,
                                            "Violet" to 0xFF7C3AEDL,
                                            "Ink" to 0xFF1F2220L
                                        )
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.testTag("badge_color_row")
                                        ) {
                                            items(badgeSwatches) { (name, hex) ->
                                                val selected = preferences.notificationBadgeColorHex == hex
                                                val swatchColor = hex?.let { Color(it) } ?: MaterialTheme.colorScheme.error
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .clickable { viewModel.setNotificationBadgeColorHex(hex) }
                                                        .padding(4.dp)
                                                        .testTag("badge_color_${name.lowercase()}")
                                                ) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier
                                                            .size(32.dp)
                                                            .clip(CircleShape)
                                                            .background(swatchColor)
                                                            .border(
                                                                width = if (selected) 2.5.dp else 1.dp,
                                                                color = if (selected) {
                                                                    MaterialTheme.colorScheme.primary
                                                                } else {
                                                                    MaterialTheme.colorScheme.outlineVariant
                                                                },
                                                                shape = CircleShape
                                                            )
                                                    ) {
                                                        if (selected) {
                                                            Icon(
                                                                imageVector = Icons.Outlined.Check,
                                                                contentDescription = name,
                                                                tint = contrastingSwatchCheckTint(swatchColor),
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = name,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))
                                        ToggleRow(
                                            title = "Clear Badge on Open",
                                            subtitle = "Automatically clear an app's badge when you launch it",
                                            checked = preferences.notificationBadgeAutoClear,
                                            onCheckedChange = viewModel::setNotificationBadgeAutoClear,
                                            modifier = Modifier.testTag("badge_auto_clear_toggle")
                                        )

                                        val totalActiveBadges = preferences.appBadgeCounts.values.sum()
                                        val badgedAppCount = preferences.appBadgeCounts.count { it.value > 0 }
                                        Text(
                                            text = "Long-press any app icon on Home or in the App Drawer to mark, increment, step down, or clear its badge. Folders display combined totals.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                                        )

                                        Button(
                                            onClick = { showManageBadgesDialog = true },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("manage_app_badges_button")
                                        ) {
                                            Icon(
                                                Icons.Outlined.NotificationsNone,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (badgedAppCount > 0) {
                                                    "Manage App Badges ($badgedAppCount active)"
                                                } else {
                                                    "Manage App Badges"
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            OutlinedButton(
                                                onClick = viewModel::clearAllAppBadges,
                                                enabled = totalActiveBadges > 0,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("clear_all_badges_button")
                                            ) {
                                                Text(
                                                    text = if (totalActiveBadges > 0) "Clear All ($totalActiveBadges)" else "No Active Badges",
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    runCatching {
                                                        val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                                            Settings.ACTION_APP_NOTIFICATION_SETTINGS
                                                        } else {
                                                            Settings.ACTION_SETTINGS
                                                        }
                                                        val intent = Intent(action).apply {
                                                            if (action == Settings.ACTION_APP_NOTIFICATION_SETTINGS) {
                                                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                                            }
                                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                        }
                                                        context.startActivity(intent)
                                                    }
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("system_notification_settings_button")
                                            ) {
                                                Icon(
                                                    Icons.Outlined.NotificationsNone,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "System Alerts",
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                                }
                            }
                        }
                    }
                    if (selectedTab == SettingsTab.APPEARANCE) {
                        item(key = "universal_backgrounds_section_item") {
                            val appliedThemePreset = remember(preferences.activeGlobalStylePreset) {
                                preferences.activeGlobalStylePreset?.let { name ->
                                    GlobalStylePreset.entries.firstOrNull { it.name == name }
                                }
                            }
                            var stagedThemePresetName by rememberSaveable(preferences.activeGlobalStylePreset) {
                                mutableStateOf(appliedThemePreset?.name ?: GlobalStylePreset.CUSTOM.name)
                            }
                            val stagedPreset = remember(stagedThemePresetName) {
                                GlobalStylePreset.entries.firstOrNull { it.name == stagedThemePresetName }
                                    ?: GlobalStylePreset.CUSTOM
                            }
                            var justAppliedPresetName by remember { mutableStateOf<String?>(null) }
                            var showReapplyUniversalThemeDialog by remember { mutableStateOf(false) }
                            val applyUniversalThemeNow: () -> Unit = {
                                viewModel.applyGlobalStylePreset(stagedPreset)
                                justAppliedPresetName = stagedPreset.name
                            }
                            val requestApplyUniversalTheme: () -> Unit = {
                                if (preferences.universalThemeCustomStylesDirty) {
                                    showReapplyUniversalThemeDialog = true
                                } else {
                                    applyUniversalThemeNow()
                                }
                            }

                            if (showReapplyUniversalThemeDialog) {
                                AlertDialog(
                                    onDismissRequest = { showReapplyUniversalThemeDialog = false },
                                    title = { Text("Reapply?") },
                                    text = { Text("Your custom styles will be lost.") },
                                    confirmButton = {
                                        Button(
                                            onClick = {
                                                showReapplyUniversalThemeDialog = false
                                                applyUniversalThemeNow()
                                            },
                                            modifier = Modifier.testTag("universal_theme_reapply_confirm_button")
                                        ) {
                                            Text("Reapply")
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(
                                            onClick = { showReapplyUniversalThemeDialog = false },
                                            modifier = Modifier.testTag("universal_theme_reapply_cancel_button")
                                        ) {
                                            Text("Cancel")
                                        }
                                    },
                                    modifier = Modifier.testTag("universal_theme_reapply_dialog")
                                )
                            }

                            SettingsDropdownSectionCard(
                                title = "Universal Theme",
                                subtitle = "Pick or customize a unified theme and tap Apply — individual sections can overwrite any setting",
                                icon = Icons.Outlined.AutoAwesome,
                                sectionTag = "universal_backgrounds_section",
                                initialExpanded = false,
                                headerAction = {
                                    Button(
                                        onClick = requestApplyUniversalTheme,
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                        modifier = Modifier.testTag("universal_theme_header_apply_button")
                                    ) {
                                        Text("Apply")
                                    }
                                }
                            ) {
                                GlobalThemePresetRow(
                                    activePresetName = stagedPreset.name,
                                    onSelectPreset = { preset ->
                                        stagedThemePresetName = preset.name
                                        justAppliedPresetName = null
                                    },
                                    customTypographyPreset = preferences.typographyPreset,
                                    customTextBold = preferences.themeTextBold,
                                    customTextShadow = preferences.themeTextShadowEnabled,
                                    customTextHighContrast = preferences.themeTextHighContrast,
                                    customTextColorHex = preferences.themeTextColorHex,
                                    wallpaperPalette = wallpaperPalette
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                if (stagedPreset == GlobalStylePreset.CUSTOM) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("custom_theme_editor_hub")
                                    ) {
                                        SettingsDropdownSectionCard(
                                            title = "Surfaces & Borders",
                                            subtitle = "Universal tint, opacity, blur, radius, and outline",
                                            icon = Icons.Outlined.Layers,
                                            sectionTag = "custom_theme_surfaces_card",
                                            initialExpanded = false
                                        ) {
                                            SurfaceBackgroundControls(
                                                backgroundEnabled = preferences.universalBackgroundEnabled,
                                                colorHex = preferences.universalBackgroundColorHex,
                                                opacity = preferences.universalBackgroundOpacity,
                                                blurDp = preferences.universalBackgroundBlurDp,
                                                cornerRadiusDp = preferences.universalBackgroundCornerRadiusDp,
                                                showBorder = preferences.universalBackgroundShowBorder,
                                                borderColorHex = preferences.universalBackgroundBorderColorHex,
                                                borderWidthDp = preferences.universalBackgroundBorderWidthDp,
                                                borderSubtitle = "Draw a crisp outline around universal background surfaces",
                                                tagPrefix = "universal_bg",
                                                enabled = true,
                                                disabledNotice = null,
                                                onApplyPreset = { enabled, opacity, blur, radius, showBorder, color, updateColor ->
                                                    viewModel.applyUniversalBackgroundDesignPreset(
                                                        backgroundEnabled = enabled,
                                                        opacity = opacity,
                                                        blurDp = blur,
                                                        cornerRadiusDp = radius,
                                                        showBorder = showBorder,
                                                        colorHex = color,
                                                        updateColor = updateColor
                                                    )
                                                    justAppliedPresetName = null
                                                },
                                                onSelectColorHex = {
                                                    viewModel.setUniversalBackgroundColorHex(it)
                                                    justAppliedPresetName = null
                                                },
                                                onChangeOpacity = {
                                                    viewModel.setUniversalBackgroundOpacity(it)
                                                    justAppliedPresetName = null
                                                },
                                                onChangeBlurDp = {
                                                    viewModel.setUniversalBackgroundBlurDp(it)
                                                    justAppliedPresetName = null
                                                },
                                                onChangeCornerRadiusDp = {
                                                    viewModel.setUniversalBackgroundCornerRadiusDp(it)
                                                    justAppliedPresetName = null
                                                },
                                                onToggleBorder = {
                                                    viewModel.setUniversalBackgroundShowBorder(it)
                                                    justAppliedPresetName = null
                                                },
                                                onSelectBorderColorHex = {
                                                    viewModel.setUniversalBackgroundBorderColorHex(it)
                                                    justAppliedPresetName = null
                                                },
                                                onChangeBorderWidthDp = {
                                                    viewModel.setUniversalBackgroundBorderWidthDp(it)
                                                    justAppliedPresetName = null
                                                },
                                                onResetStyle = {
                                                    viewModel.resetUniversalBackgroundStyle()
                                                    justAppliedPresetName = null
                                                }
                                            )
                                        }

                                        SettingsDropdownSectionCard(
                                            title = "Text Style",
                                            subtitle = "Font family, size, bold, shadow, contrast, and color",
                                            icon = Icons.Outlined.TextFields,
                                            sectionTag = "custom_theme_text_card",
                                            initialExpanded = false
                                        ) {
                                            LabelTextSettingsControls(
                                                fontPreset = preferences.typographyPreset,
                                                onSelectFontPreset = { viewModel.setTypographyPreset(it, markCustomStyle = false) },
                                                sizeSp = preferences.themeTextSizeSp,
                                                onSelectSizeSp = { viewModel.setThemeTextSizeSp(it, markCustomStyle = false) },
                                                bold = preferences.themeTextBold,
                                                onSelectBold = { viewModel.setThemeTextBold(it, markCustomStyle = false) },
                                                shadowEnabled = preferences.themeTextShadowEnabled,
                                                onSelectShadowEnabled = { viewModel.setThemeTextShadowEnabled(it, markCustomStyle = false) },
                                                highContrast = preferences.themeTextHighContrast,
                                                onSelectHighContrast = { viewModel.setThemeTextHighContrast(it, markCustomStyle = false) },
                                                colorHex = preferences.themeTextColorHex,
                                                onSelectColorHex = { viewModel.setThemeTextColorHex(it, markCustomStyle = false) },
                                                tagPrefix = "universal_text"
                                            )
                                        }

                                        SettingsDropdownSectionCard(
                                            title = "Colors & Theme Mode",
                                            subtitle = "Light/dark mode, dynamic color, accent palette, and page dots",
                                            icon = Icons.Outlined.Palette,
                                            sectionTag = "custom_theme_colors_card",
                                            initialExpanded = false
                                        ) {
                                            SettingsSubheader("Theme Mode")
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                listOf(
                                                    Triple(ThemeMode.LIGHT, "Light", Icons.Outlined.LightMode),
                                                    Triple(ThemeMode.DARK, "Dark", Icons.Outlined.DarkMode),
                                                    Triple(ThemeMode.SYSTEM, "System", Icons.Outlined.SettingsBrightness)
                                                ).forEach { (mode, label, icon) ->
                                                    FilterChip(
                                                        selected = preferences.themeMode == mode,
                                                        onClick = { viewModel.setThemeMode(mode, markCustomStyle = false) },
                                                        leadingIcon = {
                                                            Icon(
                                                                imageVector = icon,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        },
                                                        label = { Text(label) },
                                                        modifier = Modifier.testTag("custom_theme_mode_${mode.name.lowercase()}")
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            ToggleRow(
                                                title = "Dynamic Color",
                                                subtitle = "Adapt colors from your device wallpaper",
                                                checked = preferences.dynamicColorEnabled,
                                                onCheckedChange = { viewModel.setDynamicColorEnabled(it, markCustomStyle = false) },
                                                modifier = Modifier.testTag("custom_theme_dynamic_color_toggle")
                                            )
                                            SettingsSubheader("Accent Palette", showTopDivider = true)
                                            LazyRow(
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                modifier = Modifier.alpha(if (preferences.dynamicColorEnabled) 0.55f else 1f)
                                            ) {
                                                items(AccentPalette.entries) { palette ->
                                                    val selected = !preferences.dynamicColorEnabled && preferences.accentPalette == palette
                                                    val swatchColor = Color(palette.swatchHex)
                                                    Column(
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .clickable { viewModel.setAccentPalette(palette, markCustomStyle = false) }
                                                            .padding(4.dp)
                                                            .testTag("custom_theme_accent_${palette.name.lowercase()}")
                                                    ) {
                                                        Box(
                                                            contentAlignment = Alignment.Center,
                                                            modifier = Modifier
                                                                .size(34.dp)
                                                                .clip(CircleShape)
                                                                .background(swatchColor)
                                                                .border(
                                                                    width = if (selected) 2.5.dp else 1.dp,
                                                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                                    shape = CircleShape
                                                                )
                                                        ) {
                                                            if (selected) {
                                                                Icon(
                                                                    imageVector = Icons.Outlined.Check,
                                                                    contentDescription = palette.displayName,
                                                                    tint = contrastingSwatchCheckTint(swatchColor),
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            }
                                                        }
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Text(
                                                            text = palette.displayName,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                }
                                            }
                                            SettingsSubheader("Page Dots", showTopDivider = true)
                                            val customDotThemeSelected = preferences.navAndPageDotsAutoInvert ||
                                                preferences.navAndPageDotsColorHex == null
                                            val customDotSwatches = IconLabelColorSwatches.filter { it.second != null }
                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                item {
                                                    val swatchColor = if (preferences.dynamicColorEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                                                    Column(
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .clickable { viewModel.setNavAndPageDotsColorHex(null) }
                                                            .padding(4.dp)
                                                    ) {
                                                        Box(
                                                            contentAlignment = Alignment.Center,
                                                            modifier = Modifier
                                                                .size(32.dp)
                                                                .clip(CircleShape)
                                                                .background(swatchColor)
                                                                .border(
                                                                    width = if (customDotThemeSelected) 2.5.dp else 1.dp,
                                                                    color = if (customDotThemeSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                                    shape = CircleShape
                                                                )
                                                        ) {
                                                            if (customDotThemeSelected) {
                                                                Icon(
                                                                    imageVector = Icons.Outlined.Check,
                                                                    contentDescription = "Theme",
                                                                    tint = contrastingSwatchCheckTint(swatchColor),
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            }
                                                        }
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Text(
                                                            text = if (preferences.dynamicColorEnabled) "Dynamic" else "Theme",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                }
                                                items(customDotSwatches) { (name, hex) ->
                                                    val swatchColor = Color(hex ?: 0xFFFFFFFFL)
                                                    val selected = !customDotThemeSelected && preferences.navAndPageDotsColorHex == hex
                                                    Column(
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .clickable { viewModel.setNavAndPageDotsColorHex(hex) }
                                                            .padding(4.dp)
                                                    ) {
                                                        Box(
                                                            contentAlignment = Alignment.Center,
                                                            modifier = Modifier
                                                                .size(32.dp)
                                                                .clip(CircleShape)
                                                                .background(swatchColor)
                                                                .border(
                                                                    width = if (selected) 2.5.dp else 1.dp,
                                                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                                    shape = CircleShape
                                                                )
                                                        ) {
                                                            if (selected) {
                                                                Icon(
                                                                    imageVector = Icons.Outlined.Check,
                                                                    contentDescription = name,
                                                                    tint = contrastingSwatchCheckTint(swatchColor),
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            }
                                                        }
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Text(
                                                            text = name,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        SettingsDropdownSectionCard(
                                            title = "Wallpaper",
                                            subtitle = "Backdrop gallery, custom photo, or live system wallpaper",
                                            icon = Icons.Outlined.Wallpaper,
                                            sectionTag = "custom_theme_wallpaper_card",
                                            initialExpanded = false
                                        ) {
                                            LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.testTag("wallpaper_gallery_row")
                                ) {
                                                item {
                                                    val systemSelected = preferences.wallpaperStyle == WallpaperStyle.SYSTEM_LIVE
                                                    Column(
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        modifier = Modifier
                                                            .width(78.dp)
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .clickable { viewModel.setWallpaperStyle(WallpaperStyle.SYSTEM_LIVE) }
                                                            .padding(4.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(92.dp)
                                                                .clip(RoundedCornerShape(10.dp))
                                                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                                                .border(
                                                                    width = if (systemSelected) 2.5.dp else 1.dp,
                                                                    color = if (systemSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                                    shape = RoundedCornerShape(10.dp)
                                                                ),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Outlined.Wallpaper,
                                                                contentDescription = WallpaperStyle.SYSTEM_LIVE.displayName,
                                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                                modifier = Modifier.size(24.dp)
                                                            )
                                                        }
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Text(
                                                            text = "System",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                items(
                                                    listOf(
                                                        WallpaperStyle.ALPINE_DAWN to R.drawable.img_wallpaper_alpine_dawn,
                                                        WallpaperStyle.ZEN_DUNES to R.drawable.img_wallpaper_zen_dunes,
                                                        WallpaperStyle.BOTANICAL_GLASS to R.drawable.img_wallpaper_botanical_glass,
                                                        WallpaperStyle.COSMIC_SILK to R.drawable.img_wallpaper_cosmic_silk,
                                                        WallpaperStyle.MIST to R.drawable.img_wallpaper_mist,
                                                        WallpaperStyle.DUSK to R.drawable.img_wallpaper_dusk,
                                                        WallpaperStyle.SAGE to R.drawable.img_wallpaper_sage
                                                    )
                                                ) { (style, resId) ->
                                                    val selected = preferences.wallpaperStyle == style
                                                    Column(
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        modifier = Modifier
                                                            .width(78.dp)
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .clickable { viewModel.setWallpaperStyle(style) }
                                                            .padding(4.dp)
                                                    ) {
                                                        Image(
                                                            painter = painterResource(id = resId),
                                                            contentDescription = style.displayName,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(92.dp)
                                                                .clip(RoundedCornerShape(10.dp))
                                                                .border(
                                                                    width = if (selected) 2.5.dp else 0.dp,
                                                                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                                                    shape = RoundedCornerShape(10.dp)
                                                                )
                                                        )
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Text(
                                                            text = style.displayName,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            OutlinedButton(
                                                onClick = {
                                                    photoPickerLauncher.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("Choose Custom Photo")
                                            }
                                        }

                                        SettingsDropdownSectionCard(
                                            title = "Icons, Dock & Search",
                                            subtitle = "Home icon sizing, dock shape & count, and search bar layout",
                                            icon = Icons.Outlined.ViewCarousel,
                                            sectionTag = "custom_theme_icons_card",
                                            initialExpanded = false
                                        ) {
                                            SettingsSliderHeader(
                                                label = "Home Icon Size",
                                                valueText = "${preferences.iconSizeDp} dp"
                                            )
                                            Slider(
                                                value = preferences.iconSizeDp.coerceIn(36, 84).toFloat(),
                                                onValueChange = { viewModel.setIconSizeDp(it.roundToInt()) },
                                                valueRange = 36f..84f,
                                                modifier = Modifier.testTag("custom_theme_icon_size_slider")
                                            )
                                            SettingsSubheader("Dock Style", showTopDivider = true)
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                DockStyle.entries.forEach { style ->
                                                    FilterChip(
                                                        selected = preferences.dockStyle == style,
                                                        onClick = { viewModel.setDockStyle(style) },
                                                        label = { Text(style.displayName) }
                                                    )
                                                }
                                            }
                                            SettingsSubheader("Dock Icons", showTopDivider = true)
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                (3..6).forEach { cols ->
                                                    FilterChip(
                                                        selected = preferences.dockColumns == cols,
                                                        onClick = { viewModel.setDockColumns(cols) },
                                                        label = { Text("$cols") }
                                                    )
                                                }
                                            }
                                            SettingsSubheader("Search Bar Style", showTopDivider = true)
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                SearchBarStyle.entries.forEach { style ->
                                                    FilterChip(
                                                        selected = preferences.searchBarStyle == style,
                                                        onClick = { viewModel.setSearchBarStyle(style) },
                                                        label = { Text(style.displayName) }
                                                    )
                                                }
                                            }
                                            SettingsSubheader("Search Bar Position", showTopDivider = true)
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                SearchBarPosition.entries.forEach { pos ->
                                                    FilterChip(
                                                        selected = preferences.searchBarPosition == pos,
                                                        onClick = { viewModel.setSearchBarPosition(pos) },
                                                        label = { Text(pos.displayName) }
                                                    )
                                                }
                                            }
                                        }

                                        SettingsDropdownSectionCard(
                                            title = "App Drawer",
                                            subtitle = "Layout mode, backdrop opacity & blur, and folder outlines",
                                            icon = Icons.Outlined.Apps,
                                            sectionTag = "custom_theme_drawer_card",
                                            initialExpanded = false
                                        ) {
                                            SettingsSubheader("Layout Mode")
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                DrawerLayoutMode.entries.forEach { mode ->
                                                    FilterChip(
                                                        selected = preferences.drawerLayoutMode == mode,
                                                        onClick = { viewModel.setDrawerLayoutMode(mode) },
                                                        label = { Text(mode.displayName) }
                                                    )
                                                }
                                            }
                                            SettingsSubheader("Drawer Background", showTopDivider = true)
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                FilterChip(
                                                    selected = preferences.drawerBackgroundEnabled && preferences.drawerBackgroundBlurDp > 0.5f,
                                                    onClick = {
                                                        viewModel.applyDrawerBackgroundPreset(
                                                            backgroundEnabled = true,
                                                            opacity = 0.25f,
                                                            blurDp = 10f,
                                                            showBorder = false,
                                                            markCustomStyle = false
                                                        )
                                                    },
                                                    label = { Text("Frosted") }
                                                )
                                                FilterChip(
                                                    selected = preferences.drawerBackgroundEnabled && preferences.drawerBackgroundBlurDp <= 0.5f,
                                                    onClick = {
                                                        viewModel.applyDrawerBackgroundPreset(
                                                            backgroundEnabled = true,
                                                            opacity = 1.0f,
                                                            blurDp = 0f,
                                                            showBorder = false,
                                                            colorHex = 0xFFF4F1EAL,
                                                            updateColor = true,
                                                            markCustomStyle = false
                                                        )
                                                    },
                                                    label = { Text("Solid") }
                                                )
                                                FilterChip(
                                                    selected = !preferences.drawerBackgroundEnabled,
                                                    onClick = {
                                                        viewModel.applyDrawerBackgroundPreset(
                                                            backgroundEnabled = false,
                                                            opacity = 0f,
                                                            blurDp = 0f,
                                                            showBorder = false,
                                                            colorHex = null,
                                                            updateColor = true,
                                                            markCustomStyle = false
                                                        )
                                                    },
                                                    label = { Text("Clear") }
                                                )
                                            }
                                            if (preferences.drawerBackgroundEnabled) {
                                                Spacer(modifier = Modifier.height(6.dp))
                                                SettingsSliderHeader(
                                                    label = "Background Opacity",
                                                    valueText = "${(preferences.drawerBackgroundOpacity * 100).roundToInt()}%"
                                                )
                                                Slider(
                                                    value = preferences.drawerBackgroundOpacity,
                                                    onValueChange = {
                                                        viewModel.setDrawerBackgroundOpacity(
                                                            it,
                                                            activateCustom = false,
                                                            markCustomStyle = false
                                                        )
                                                    },
                                                    valueRange = 0f..1f
                                                )
                                            }
                                            SettingsSubheader("Category Folders", showTopDivider = true)
                                            SettingsSliderHeader(
                                                label = "Folder Corner Radius",
                                                valueText = "${preferences.drawerFolderCornerRadiusDp} dp"
                                            )
                                            Slider(
                                                value = preferences.drawerFolderCornerRadiusDp.coerceIn(0, 36).toFloat(),
                                                onValueChange = {
                                                    viewModel.setDrawerFolderCornerRadiusDp(
                                                        it.roundToInt(),
                                                        syncDrawerSearchBar = true,
                                                        markCustomStyle = false
                                                    )
                                                },
                                                valueRange = 0f..36f
                                            )
                                            ToggleRow(
                                                title = "Folder Outline Border",
                                                subtitle = "Show border around drawer folders",
                                                checked = preferences.drawerFolderShowBorder,
                                                onCheckedChange = {
                                                    viewModel.setDrawerFolderShowBorder(
                                                        it,
                                                        syncDrawerSearchBar = true,
                                                        markCustomStyle = false
                                                    )
                                                }
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("universal_theme_apply_bar")
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(
                                                    text = stagedPreset.displayName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = when {
                                                        preferences.universalThemeCustomStylesDirty -> "Custom styles active — tap Apply to reapply"
                                                        justAppliedPresetName == stagedPreset.name -> "Applied across launcher"
                                                        appliedThemePreset != null -> "Last applied: ${appliedThemePreset.displayName}"
                                                        else -> "Ready to apply across launcher"
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (justAppliedPresetName == stagedPreset.name && !preferences.universalThemeCustomStylesDirty) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    modifier = Modifier.testTag("universal_theme_apply_status")
                                                )
                                            }
                                            if (appliedThemePreset != null && appliedThemePreset.isDynamicWallpaperTheme) {
                                                TextButton(
                                                    onClick = {
                                                        viewModel.clearGlobalStylePreset()
                                                        justAppliedPresetName = null
                                                    },
                                                    modifier = Modifier.testTag("universal_theme_stop_dynamic_button")
                                                ) {
                                                    Text("Stop Auto")
                                                }
                                            }
                                        }
                                        Button(
                                            onClick = requestApplyUniversalTheme,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("universal_theme_apply_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Apply ${stagedPreset.displayName}")
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Tap Apply to style Dock, Search Bar, Widgets, Drawer, and Text together. Your Universal Theme settings stay saved, and any individual section can overwrite them afterward.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                        .testTag("global_preset_universal_text_notice")
                                )
                            }
                        }

                        item(key = "appearance_theme_top") {
                            SettingsDropdownSectionCard(
                                title = "Colors",
                                subtitle = "Mode, dynamic color, accent palette, and page dots",
                                icon = Icons.Outlined.Palette,
                                sectionTag = "settings_theme_section"
                            ) {
                                SettingsSubheader("Theme Mode")
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.testTag("settings_theme_mode_row")
                                ) {
                                    listOf(
                                        Triple(ThemeMode.LIGHT, "Light", Icons.Outlined.LightMode),
                                        Triple(ThemeMode.DARK, "Dark", Icons.Outlined.DarkMode),
                                        Triple(ThemeMode.SYSTEM, "System", Icons.Outlined.SettingsBrightness)
                                    ).forEach { (mode, label, icon) ->
                                        FilterChip(
                                            selected = preferences.themeMode == mode,
                                            onClick = { viewModel.setThemeMode(mode) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = { Text(label) },
                                            modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                ToggleRow(
                                    title = "Dynamic Color",
                                    subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        "Adapt theme colors from your device wallpaper (Material You)"
                                    } else {
                                        "Available on Android 12 and newer — falls back to Accent Palette"
                                    },
                                    checked = preferences.dynamicColorEnabled,
                                    onCheckedChange = viewModel::setDynamicColorEnabled,
                                    modifier = Modifier.testTag("theme_dynamic_color_toggle")
                                )

                                SettingsSubheader("Accent Palette", showTopDivider = true)
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .alpha(if (preferences.dynamicColorEnabled) 0.55f else 1f)
                                        .testTag("appearance_accent_palette_row")
                                ) {
                                    items(AccentPalette.entries) { palette ->
                                        val selected = !preferences.dynamicColorEnabled && preferences.accentPalette == palette
                                        val swatchColor = Color(palette.swatchHex)
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { viewModel.setAccentPalette(palette) }
                                                .padding(4.dp)
                                                .testTag("accent_palette_${palette.name.lowercase()}")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(swatchColor)
                                                    .border(
                                                        width = if (selected) 2.5.dp else 1.dp,
                                                        color = if (selected) {
                                                            MaterialTheme.colorScheme.primary
                                                        } else {
                                                            MaterialTheme.colorScheme.outlineVariant
                                                        },
                                                        shape = CircleShape
                                                    )
                                            ) {
                                                if (selected) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Check,
                                                        contentDescription = palette.displayName,
                                                        tint = contrastingSwatchCheckTint(swatchColor),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = palette.displayName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                        }
                                    }
                                }

                                Column(modifier = Modifier.testTag("appearance_nav_dots_section")) {
                                    SettingsSubheader("Page Dots", showTopDivider = true)
                                    val dotThemeSelected = preferences.navAndPageDotsAutoInvert ||
                                        preferences.navAndPageDotsColorHex == null
                                    val dotDefaultLabel = if (preferences.dynamicColorEnabled) "Dynamic" else "Theme"
                                    val dotThemeSwatchColor = if (preferences.dynamicColorEnabled) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onBackground
                                    }
                                    val navSwatches = IconLabelColorSwatches.filter { it.second != null }
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.testTag("appearance_nav_dots_color_row")
                                    ) {
                                        item {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable { viewModel.setNavAndPageDotsColorHex(null) }
                                                    .padding(4.dp)
                                                    .testTag("nav_dots_color_theme")
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .background(dotThemeSwatchColor)
                                                        .border(
                                                            width = if (dotThemeSelected) 2.5.dp else 1.dp,
                                                            color = if (dotThemeSelected) {
                                                                MaterialTheme.colorScheme.primary
                                                            } else {
                                                                MaterialTheme.colorScheme.outlineVariant
                                                            },
                                                            shape = CircleShape
                                                        )
                                                ) {
                                                    if (dotThemeSelected) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Check,
                                                            contentDescription = dotDefaultLabel,
                                                            tint = contrastingSwatchCheckTint(dotThemeSwatchColor),
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = dotDefaultLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    fontWeight = if (dotThemeSelected) FontWeight.SemiBold else FontWeight.Normal
                                                )
                                            }
                                        }
                                        items(navSwatches) { (name, hex) ->
                                            val swatchColor = Color(hex ?: 0xFFFFFFFFL)
                                            val selected = !dotThemeSelected && preferences.navAndPageDotsColorHex == hex
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable { viewModel.setNavAndPageDotsColorHex(hex) }
                                                    .padding(4.dp)
                                                    .testTag("nav_dots_color_${name.lowercase()}")
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .background(swatchColor)
                                                        .border(
                                                            width = if (selected) 2.5.dp else 1.dp,
                                                            color = if (selected) {
                                                                MaterialTheme.colorScheme.primary
                                                            } else {
                                                                MaterialTheme.colorScheme.outlineVariant
                                                            },
                                                            shape = CircleShape
                                                        )
                                                ) {
                                                    if (selected) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Check,
                                                            contentDescription = name,
                                                            tint = contrastingSwatchCheckTint(swatchColor),
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = name,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "appearance_text_settings_section") {
                            SettingsDropdownSectionCard(
                                title = "Labels & Text",
                                subtitle = "Universal font, size, weight, shadow, and color across your launcher",
                                icon = Icons.Outlined.TextFields,
                                sectionTag = "home_text_settings_section"
                            ) {
                                PresetControlledSection(
                                    rowTag = "text_presets",
                                    activePresetId = preferences.activeSectionPresets["text_presets"],
                                    onSelectPreset = { preset ->
                                        preset.onClick()
                                        viewModel.activateSectionPreset("text_presets", preset.id)
                                    },
                                    onDisablePreset = { viewModel.deactivateSectionPreset("text_presets") },
                                    presets = listOf(
                                        SectionPresetItem(
                                            id = "crisp_white",
                                            title = "Crisp White",
                                            subtitle = "Geometric · 12 sp",
                                            accentHex = 0xFF4A6F94L,
                                            selected = !preferences.themeHideText && preferences.typographyPreset == TypographyPreset.GEOMETRIC_SANS && preferences.themeTextSizeSp == 12 && !preferences.themeTextBold && !preferences.themeTextHighContrast && preferences.themeTextColorHex == 0xFFFFFFFFL,
                                            icon = Icons.Outlined.TextFields,
                                            onClick = { viewModel.applyTextPreset(TypographyPreset.GEOMETRIC_SANS, 12, bold = false, shadow = true, highContrast = false, colorHex = 0xFFFFFFFFL) }
                                        ),
                                        SectionPresetItem(
                                            id = "editorial",
                                            title = "Editorial",
                                            subtitle = "Serif · 13 sp",
                                            accentHex = 0xFF93733FL,
                                            selected = !preferences.themeHideText && preferences.typographyPreset == TypographyPreset.EDITORIAL_SERIF && preferences.themeTextSizeSp == 13,
                                            icon = Icons.Outlined.TextFields,
                                            isSolidPreview = true,
                                            onClick = { viewModel.applyTextPreset(TypographyPreset.EDITORIAL_SERIF, 13, bold = false, shadow = true, highContrast = false, colorHex = 0xFFFFFFFFL) }
                                        ),
                                        SectionPresetItem(
                                            id = "focus_mono",
                                            title = "Focus Mono",
                                            subtitle = "Mono · 11 sp bold",
                                            accentHex = 0xFF548264L,
                                            selected = !preferences.themeHideText && preferences.typographyPreset == TypographyPreset.TECHNICAL_MONO && preferences.themeTextBold,
                                            icon = Icons.Outlined.TextFields,
                                            isOutlinePreview = true,
                                            onClick = { viewModel.applyTextPreset(TypographyPreset.TECHNICAL_MONO, 11, bold = true, shadow = true, highContrast = false, colorHex = 0xFFFFFFFFL) }
                                        ),
                                        SectionPresetItem(
                                            id = "high_contrast",
                                            title = "High Contrast",
                                            subtitle = "Bold · Pill badge",
                                            accentHex = 0xFF72649EL,
                                            selected = !preferences.themeHideText && preferences.themeTextHighContrast && preferences.themeTextBold,
                                            icon = Icons.Outlined.TextFields,
                                            isSolidPreview = true,
                                            onClick = { viewModel.applyTextPreset(TypographyPreset.GEOMETRIC_SANS, 13, bold = true, shadow = true, highContrast = true, colorHex = 0xFFFFFFFFL) }
                                        )
                                    )
                                ) {
                                Text(
                                    text = "Text style is universal and applies across Home, Dock, Search Bar, and App Drawer.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                        .testTag("universal_text_style_notice")
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                LabelTextSettingsControls(
                                    fontPreset = preferences.typographyPreset,
                                    onSelectFontPreset = viewModel::setTypographyPreset,
                                    sizeSp = preferences.themeTextSizeSp,
                                    onSelectSizeSp = viewModel::setThemeTextSizeSp,
                                    bold = preferences.themeTextBold,
                                    onSelectBold = viewModel::setThemeTextBold,
                                    shadowEnabled = preferences.themeTextShadowEnabled,
                                    onSelectShadowEnabled = viewModel::setThemeTextShadowEnabled,
                                    highContrast = preferences.themeTextHighContrast,
                                    onSelectHighContrast = viewModel::setThemeTextHighContrast,
                                    colorHex = preferences.themeTextColorHex,
                                    onSelectColorHex = viewModel::setThemeTextColorHex,
                                    tagPrefix = "icon_text"
                                )
                                }
                            }
                        }

                        item(key = "appearance_wallpaper_section") {
                            SettingsDropdownSectionCard(
                                title = "Wallpaper",
                                subtitle = "Pick a built-in backdrop, personal photo, or live system wallpaper",
                                icon = Icons.Outlined.Wallpaper,
                                sectionTag = "settings_wallpaper_section"
                            ) {
                                SettingsSubheader("Backdrop Gallery")
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.testTag("wallpaper_gallery_row")
                                ) {
                                    item {
                                        val systemSelected = preferences.wallpaperStyle == WallpaperStyle.SYSTEM_LIVE
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .width(84.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { viewModel.setWallpaperStyle(WallpaperStyle.SYSTEM_LIVE) }
                                                .padding(4.dp)
                                                .testTag("settings_wallpaper_system_live")
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(104.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(MaterialTheme.colorScheme.secondaryContainer)
                                                    .border(
                                                        width = if (systemSelected) 2.5.dp else 1.dp,
                                                        color = if (systemSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                        shape = RoundedCornerShape(12.dp)
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Wallpaper,
                                                    contentDescription = WallpaperStyle.SYSTEM_LIVE.displayName,
                                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.size(28.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = WallpaperStyle.SYSTEM_LIVE.displayName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    items(
                                        listOf(
                                            WallpaperStyle.ALPINE_DAWN to R.drawable.img_wallpaper_alpine_dawn,
                                            WallpaperStyle.ZEN_DUNES to R.drawable.img_wallpaper_zen_dunes,
                                            WallpaperStyle.BOTANICAL_GLASS to R.drawable.img_wallpaper_botanical_glass,
                                            WallpaperStyle.COSMIC_SILK to R.drawable.img_wallpaper_cosmic_silk,
                                            WallpaperStyle.MIST to R.drawable.img_wallpaper_mist,
                                            WallpaperStyle.DUSK to R.drawable.img_wallpaper_dusk,
                                            WallpaperStyle.SAGE to R.drawable.img_wallpaper_sage
                                        )
                                    ) { (style, resId) ->
                                        val selected = preferences.wallpaperStyle == style
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .width(84.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { viewModel.setWallpaperStyle(style) }
                                                .padding(4.dp)
                                                .testTag("settings_wallpaper_${style.name.lowercase()}")
                                        ) {
                                            Image(
                                                painter = painterResource(id = resId),
                                                contentDescription = style.displayName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(104.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .border(
                                                        width = if (selected) 2.5.dp else 0.dp,
                                                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                                        shape = RoundedCornerShape(12.dp)
                                                    )
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = style.displayName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    item {
                                        WallpaperOptionTile(
                                            label = WallpaperStyle.SOLID_MATTE.displayName,
                                            selected = preferences.wallpaperStyle == WallpaperStyle.SOLID_MATTE,
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            onClick = { viewModel.setWallpaperStyle(WallpaperStyle.SOLID_MATTE) }
                                        )
                                    }
                                    item {
                                        WallpaperOptionTile(
                                            label = WallpaperStyle.GRADIENT_DUSK.displayName,
                                            selected = preferences.wallpaperStyle == WallpaperStyle.GRADIENT_DUSK,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            onClick = { viewModel.setWallpaperStyle(WallpaperStyle.GRADIENT_DUSK) }
                                        )
                                    }
                                }

                                SettingsSubheader("Custom & System Wallpapers", showTopDivider = true)
                                OutlinedButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        if (preferences.wallpaperStyle == WallpaperStyle.CUSTOM_PHOTO) {
                                            "Change Custom Photo Wallpaper"
                                        } else {
                                            "Choose Custom Photo Wallpaper"
                                        }
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        viewModel.setWallpaperStyle(WallpaperStyle.SYSTEM_LIVE)
                                        runCatching {
                                            val intent = Intent.createChooser(
                                                Intent(Intent.ACTION_SET_WALLPAPER),
                                                "Choose Wallpaper"
                                            ).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            context.startActivity(intent)
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_system_wallpaper_picker_button")
                                ) {
                                    Icon(Icons.Outlined.Wallpaper, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("System Wallpaper Picker")
                                }
                            }
                        }
                    }
                    if (selectedTab == SettingsTab.APP_DRAWER) {
                        item(key = "drawer_layout_section") {
                            SettingsDropdownSectionCard(
                                title = "Drawer Layout",
                                subtitle = "Style folders, background, and categories — grid columns stay separate",
                                icon = Icons.Outlined.Apps,
                                sectionTag = "drawer_layout_section"
                            ) {
                                SettingsSubheader("App Drawer Layout")
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    DrawerLayoutMode.entries.forEach { mode ->
                                        FilterChip(
                                            selected = preferences.drawerLayoutMode == mode,
                                            onClick = { viewModel.setDrawerLayoutMode(mode) },
                                            label = { Text(mode.displayName) },
                                            modifier = Modifier.testTag("drawer_layout_${mode.name.lowercase()}")
                                        )
                                    }
                                }

                                if (preferences.drawerLayoutMode == DrawerLayoutMode.CLEAN_GRID) {
                                    SettingsSubheader("Page Direction", showTopDivider = true)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        DrawerScrollDirection.entries.forEach { dir ->
                                            FilterChip(
                                                selected = preferences.drawerScrollDirection == dir,
                                                onClick = { viewModel.setDrawerScrollDirection(dir) },
                                                label = { Text(dir.displayName) },
                                                modifier = Modifier.testTag("drawer_scroll_${dir.name.lowercase()}")
                                            )
                                        }
                                    }
                                }

                                SettingsSubheader("Spacing & Margin", showTopDivider = true)
                                SettingsSliderHeader(
                                    label = "Drawer Padding",
                                    valueText = "${preferences.drawerPaddingDp.coerceIn(0, 32)} dp"
                                )
                                Slider(
                                    value = preferences.drawerPaddingDp.coerceIn(0, 32).toFloat(),
                                    onValueChange = { viewModel.setDrawerPaddingDp(it.roundToInt()) },
                                    valueRange = 0f..32f,
                                    modifier = Modifier.testTag("drawer_padding_slider")
                                )

                                SettingsSubheader("Search Bar Position", showTopDivider = true)
                                ToggleRow(
                                    title = "Search Bar at Bottom",
                                    subtitle = "Easier one-handed reach in app drawer",
                                    checked = preferences.drawerSearchAtBottom,
                                    onCheckedChange = viewModel::setDrawerSearchAtBottom,
                                    modifier = Modifier.testTag("drawer_search_bottom_toggle")
                                )
                                SettingsSubheader("Dock", showTopDivider = true)
                                ToggleRow(
                                    title = "Show Dock in App Drawer",
                                    subtitle = "Display dock icons at the bottom of the app drawer",
                                    checked = preferences.showDockInDrawer,
                                    onCheckedChange = viewModel::setShowDockInDrawer,
                                    modifier = Modifier.testTag("show_dock_in_drawer_toggle")
                                )
                                SettingsSubheader("Columns", showTopDivider = true)
                                val resolvedDrawerCols = when (preferences.drawerLayoutMode) {
                                    DrawerLayoutMode.CATEGORY_FOLDERS -> adaptive.effectiveDrawerCategoryColumns(preferences.drawerGridColumns)
                                    DrawerLayoutMode.MINIMAL_LIST -> adaptive.effectiveDrawerListColumns(preferences.drawerGridColumns)
                                    DrawerLayoutMode.CLEAN_GRID -> adaptive.effectiveDrawerGridColumns(preferences.drawerGridColumns)
                                }
                                Text(
                                    text = if (preferences.drawerGridColumns <= 0) {
                                        "Auto adjusts columns to screen bounds ($resolvedDrawerCols on this screen)"
                                    } else {
                                        "Showing $resolvedDrawerCols columns"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.testTag("drawer_columns_row")
                                ) {
                                    DRAWER_COLUMN_OPTIONS.forEach { cols ->
                                        val isAuto = cols == 0
                                        FilterChip(
                                            selected = preferences.drawerGridColumns == cols,
                                            onClick = { viewModel.setDrawerGridColumns(cols) },
                                            label = { Text(if (isAuto) "Auto" else "$cols Columns") },
                                            modifier = Modifier.testTag(
                                                if (isAuto) "drawer_grid_cols_auto" else "drawer_grid_cols_$cols"
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "drawer_folders_manage_section") {
                            SettingsDropdownSectionCard(
                                title = "Category Folders",
                                subtitle = "Pick apps for folders one at a time, add new folders, or remove all",
                                icon = Icons.Outlined.FolderOpen,
                                sectionTag = "drawer_folders_manage_card"
                            ) {
                                Text(
                                    text = if (effectiveDrawerFolders.isEmpty()) {
                                        "No category folders. Create folders and pick apps one at a time."
                                    } else {
                                        "${effectiveDrawerFolders.size} active ${if (effectiveDrawerFolders.size == 1) "folder" else "folders"}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.testTag("settings_folders_summary_text")
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                Button(
                                    onClick = {
                                        val firstEditable = editableDrawerFolders.firstOrNull()
                                        if (firstEditable != null) {
                                            editingSettingsDrawerFolder = firstEditable
                                        } else {
                                            settingsFolderSessionKey++
                                            creatingSettingsDrawerFolder = true
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_pick_folder_apps_button")
                                ) {
                                    Text(
                                        if (editableDrawerFolders.isNotEmpty()) {
                                            "Select Apps for Folders"
                                        } else {
                                            "Create First Folder & Pick Apps"
                                        }
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            settingsFolderSessionKey++
                                            creatingSettingsDrawerFolder = true
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_new_folder_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("New Folder")
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.resetDrawerFoldersToAuto() },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_auto_sort_folders_button")
                                    ) {
                                        Text("Auto-Sort")
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { viewModel.removeAllDrawerFolders() },
                                    enabled = effectiveDrawerFolders.isNotEmpty(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_remove_all_folders_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Remove All Folders")
                                }

                                if (editableDrawerFolders.isNotEmpty()) {
                                    SettingsSubheader("Folders (tap to pick apps)", showTopDivider = true)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.testTag("settings_folder_chips_row")
                                    ) {
                                        editableDrawerFolders.forEach { folder ->
                                            FilterChip(
                                                selected = false,
                                                onClick = { editingSettingsDrawerFolder = folder },
                                                label = { Text("${folder.name} (${folder.apps.size})") },
                                                modifier = Modifier.testTag("settings_folder_chip_${folder.id}")
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "drawer_icons_section") {
                            SettingsDropdownSectionCard(
                                title = "Drawer Icons",
                                subtitle = "Adjust icon size and label visibility in the App Drawer",
                                icon = Icons.Outlined.Widgets,
                                sectionTag = "drawer_text_card"
                            ) {
                                PresetControlledSection(
                                    rowTag = "drawer_icons_presets",
                                    activePresetId = preferences.activeSectionPresets["drawer_icons_presets"],
                                    onSelectPreset = { preset ->
                                        preset.onClick()
                                        viewModel.activateSectionPreset("drawer_icons_presets", preset.id)
                                    },
                                    onDisablePreset = { viewModel.deactivateSectionPreset("drawer_icons_presets") },
                                    presets = listOf(
                                        SectionPresetItem(
                                            id = "compact",
                                            title = "Compact",
                                            subtitle = "48 dp · Labels on",
                                            accentHex = 0xFF4A6F94L,
                                            selected = preferences.drawerIconSizeDp == 48 && preferences.showAppLabelsDrawer && !preferences.themeHideText,
                                            icon = Icons.Outlined.Apps,
                                            onClick = { viewModel.applyDrawerIconsPreset(48, showLabels = true) }
                                        ),
                                        SectionPresetItem(
                                            id = "standard",
                                            title = "Standard",
                                            subtitle = "56 dp · Labels on",
                                            accentHex = 0xFF548264L,
                                            selected = preferences.drawerIconSizeDp == 56 && preferences.showAppLabelsDrawer && !preferences.themeHideText,
                                            icon = Icons.Outlined.Apps,
                                            onClick = { viewModel.applyDrawerIconsPreset(56, showLabels = true) }
                                        ),
                                        SectionPresetItem(
                                            id = "large",
                                            title = "Large",
                                            subtitle = "68 dp · Labels on",
                                            accentHex = 0xFF72649EL,
                                            selected = preferences.drawerIconSizeDp == 68 && preferences.showAppLabelsDrawer && !preferences.themeHideText,
                                            icon = Icons.Outlined.Apps,
                                            isSolidPreview = true,
                                            onClick = { viewModel.applyDrawerIconsPreset(68, showLabels = true) }
                                        ),
                                        SectionPresetItem(
                                            id = "icons_only",
                                            title = "Icons Only",
                                            subtitle = "58 dp · No labels",
                                            accentHex = 0xFF93733FL,
                                            selected = preferences.drawerIconSizeDp == 58 && !preferences.showAppLabelsDrawer,
                                            icon = Icons.Outlined.Widgets,
                                            isClearPreview = true,
                                            onClick = { viewModel.applyDrawerIconsPreset(58, showLabels = false) }
                                        )
                                    )
                                ) {
                                SettingsSubheader("Icon Sizing")
                                SettingsSliderHeader(
                                    label = "Icon Size",
                                    valueText = "${preferences.drawerIconSizeDp} dp"
                                )
                                Slider(
                                    value = preferences.drawerIconSizeDp.coerceIn(36, 84).toFloat(),
                                    onValueChange = { viewModel.setDrawerIconSizeDp(it.roundToInt()) },
                                    valueRange = 36f..84f,
                                    modifier = Modifier.testTag("drawer_icon_size_slider")
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                )
                                ToggleRow(
                                    title = "Labels",
                                    subtitle = "Show app names in the App Drawer",
                                    checked = preferences.showAppLabelsDrawer && !preferences.themeHideText,
                                    onCheckedChange = viewModel::setShowAppLabelsDrawer,
                                    modifier = Modifier.testTag("show_drawer_labels_toggle")
                                )
                                }
                            }
                        }

                        item(key = "drawer_bg_section") {
                            val drawerClear = !preferences.drawerBackgroundEnabled
                            val drawerSolid = preferences.drawerBackgroundEnabled &&
                                preferences.drawerBackgroundBlurDp <= 0.5f
                            val drawerFrosted = preferences.drawerBackgroundEnabled &&
                                preferences.drawerBackgroundBlurDp > 0.5f
                            val showDrawerControls = drawerFrosted || drawerSolid

                            SettingsDropdownSectionCard(
                                title = "Drawer Background",
                                subtitle = "Presets, tint, transparency, and blur behind your app list",
                                icon = Icons.Outlined.Layers,
                                sectionTag = "drawer_background_card"
                            ) {
                                PresetControlledSection(
                                    rowTag = "drawer_bg_presets",
                                    activePresetId = preferences.activeSectionPresets["drawer_bg_presets"],
                                    onSelectPreset = { preset ->
                                        preset.onClick()
                                        viewModel.activateSectionPreset("drawer_bg_presets", preset.id)
                                    },
                                    onDisablePreset = { viewModel.deactivateSectionPreset("drawer_bg_presets") },
                                    presets = listOf(
                                        SectionPresetItem(
                                            id = "frosted_mist",
                                            title = "Frosted Mist",
                                            subtitle = "Soft 25% glass",
                                            accentHex = 0xFF548264L,
                                            selected = drawerFrosted && preferences.drawerBackgroundColorHex == null && preferences.drawerBackgroundOpacity <= 0.40f,
                                            icon = Icons.Outlined.Layers,
                                            onClick = {
                                                viewModel.applyDrawerBackgroundPreset(
                                                    backgroundEnabled = true,
                                                    opacity = 0.25f,
                                                    blurDp = 10f,
                                                    showBorder = false,
                                                    colorHex = null,
                                                    updateColor = true
                                                )
                                            }
                                        ),
                                        SectionPresetItem(
                                            id = "smoked_glass",
                                            title = "Smoked Glass",
                                            subtitle = "Dark 55% tint",
                                            accentHex = 0xFF3A3C38L,
                                            selected = drawerFrosted && preferences.drawerBackgroundColorHex == 0xFF1F2220L,
                                            icon = Icons.Outlined.DarkMode,
                                            onClick = {
                                                viewModel.applyDrawerBackgroundPreset(
                                                    backgroundEnabled = true,
                                                    opacity = 0.55f,
                                                    blurDp = 14f,
                                                    showBorder = false,
                                                    colorHex = 0xFF1F2220L,
                                                    updateColor = true
                                                )
                                            }
                                        ),
                                        SectionPresetItem(
                                            id = "solid_sheet",
                                            title = "Solid Sheet",
                                            subtitle = "Opaque matte",
                                            accentHex = 0xFF93733FL,
                                            selected = drawerSolid,
                                            icon = Icons.Outlined.Layers,
                                            isSolidPreview = true,
                                            onClick = {
                                                viewModel.applyDrawerBackgroundPreset(
                                                    backgroundEnabled = true,
                                                    opacity = 1.0f,
                                                    blurDp = 0f,
                                                    showBorder = false,
                                                    colorHex = 0xFFF4F1EAL,
                                                    updateColor = true
                                                )
                                            }
                                        ),
                                        SectionPresetItem(
                                            id = "clear",
                                            title = "Clear",
                                            subtitle = "Pure wallpaper",
                                            accentHex = 0xFF4A6F94L,
                                            selected = drawerClear,
                                            icon = Icons.Outlined.Wallpaper,
                                            isClearPreview = true,
                                            onClick = {
                                                viewModel.applyDrawerBackgroundPreset(
                                                    backgroundEnabled = false,
                                                    opacity = 0f,
                                                    blurDp = 0f,
                                                    showBorder = false,
                                                    colorHex = null,
                                                    updateColor = true
                                                )
                                            }
                                        )
                                    )
                                ) {
                                SettingsSubheader("Background Style")
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.testTag("drawer_bg_preset_row")
                                ) {
                                    FilterChip(
                                        selected = drawerFrosted,
                                        onClick = {
                                            viewModel.applyDrawerBackgroundPreset(
                                                backgroundEnabled = true,
                                                opacity = 0.25f,
                                                blurDp = 10f,
                                                showBorder = false
                                            )
                                        },
                                        label = { Text("Frosted") },
                                        modifier = Modifier.testTag("drawer_bg_preset_frosted")
                                    )
                                    FilterChip(
                                        selected = drawerSolid,
                                        onClick = {
                                            viewModel.applyDrawerBackgroundPreset(
                                                backgroundEnabled = true,
                                                opacity = 1.0f,
                                                blurDp = 0f,
                                                showBorder = false,
                                                colorHex = 0xFFF4F1EAL,
                                                updateColor = true
                                            )
                                        },
                                        label = { Text("Solid") },
                                        modifier = Modifier.testTag("drawer_bg_preset_solid")
                                    )
                                    FilterChip(
                                        selected = drawerClear,
                                        onClick = {
                                            viewModel.applyDrawerBackgroundPreset(
                                                backgroundEnabled = false,
                                                opacity = 0f,
                                                blurDp = 0f,
                                                showBorder = false,
                                                colorHex = null,
                                                updateColor = true
                                            )
                                        },
                                        label = { Text("Clear") },
                                        modifier = Modifier.testTag("drawer_bg_preset_clear")
                                    )
                                }

                                if (showDrawerControls) {
                                    SettingsSubheader("Background Color", showTopDivider = true)
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.testTag("drawer_bg_color_row")
                                    ) {
                                        items(DockColorSwatches) { (name, hex) ->
                                            val displayName = if (hex == null) "Clear" else name
                                            val selected = preferences.drawerBackgroundColorHex == hex
                                            val swatchColor = hex?.let { Color(it) }
                                                ?: MaterialTheme.colorScheme.surface
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        viewModel.setDrawerBackgroundColorHex(
                                                            hex = hex,
                                                            enableCustom = false
                                                        )
                                                    }
                                                    .padding(4.dp)
                                                    .testTag("drawer_bg_color_${name.lowercase()}")
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .background(swatchColor)
                                                        .border(
                                                            width = if (selected) 2.5.dp else 1.dp,
                                                            color = if (selected) {
                                                                MaterialTheme.colorScheme.primary
                                                            } else {
                                                                MaterialTheme.colorScheme.outlineVariant
                                                            },
                                                            shape = CircleShape
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (selected) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Check,
                                                            contentDescription = displayName,
                                                            tint = contrastingSwatchCheckTint(swatchColor),
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = displayName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))
                                    SettingsSliderHeader(
                                        label = "Background Opacity",
                                        valueText = "${(preferences.drawerBackgroundOpacity * 100).roundToInt()}%"
                                    )
                                    Slider(
                                        value = preferences.drawerBackgroundOpacity,
                                        onValueChange = { viewModel.setDrawerBackgroundOpacity(it, activateCustom = false) },
                                        valueRange = 0f..1f,
                                        modifier = Modifier.testTag("drawer_bg_opacity_slider")
                                    )
                                }

                                if (drawerFrosted) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    SettingsSliderHeader(
                                        label = "Frosted Blur",
                                        valueText = "${preferences.drawerBackgroundBlurDp.roundToInt()} dp"
                                    )
                                    Slider(
                                        value = preferences.drawerBackgroundBlurDp.coerceIn(1f, 24f),
                                        onValueChange = { viewModel.setDrawerBackgroundBlurDp(it.coerceIn(1f, 24f), activateCustom = false) },
                                        valueRange = 1f..24f,
                                        modifier = Modifier.testTag("drawer_bg_blur_slider")
                                    )
                                }
                                }
                            }
                        }

                        item(key = "drawer_folder_style_section") {
                            val folderClear = !preferences.drawerFolderBackgroundEnabled &&
                                !preferences.drawerFolderShowBorder
                            val folderOutline = !preferences.drawerFolderBackgroundEnabled &&
                                preferences.drawerFolderShowBorder
                            val folderSolid = preferences.drawerFolderBackgroundEnabled &&
                                preferences.drawerFolderBackgroundBlurDp <= 0.5f
                            val folderFrosted = preferences.drawerFolderBackgroundEnabled &&
                                preferences.drawerFolderBackgroundBlurDp > 0.5f

                            SettingsDropdownSectionCard(
                                title = "Drawer Category Background",
                                subtitle = "Category tiles & search bar presets, tint, size, roundness, and border",
                                icon = Icons.Outlined.FolderOpen,
                                sectionTag = "drawer_folder_style_card"
                            ) {
                                PresetControlledSection(
                                    rowTag = "drawer_category_tile_presets",
                                    activePresetId = preferences.activeSectionPresets["drawer_category_tile_presets"],
                                    onSelectPreset = { preset ->
                                        preset.onClick()
                                        viewModel.activateSectionPreset("drawer_category_tile_presets", preset.id)
                                    },
                                    onDisablePreset = { viewModel.deactivateSectionPreset("drawer_category_tile_presets") },
                                    presets = listOf(
                                        SectionPresetItem(
                                            id = "frosted_tiles",
                                            title = "Frosted Tiles",
                                            subtitle = "Soft glass cards",
                                            accentHex = 0xFF548264L,
                                            selected = folderFrosted,
                                            icon = Icons.Outlined.FolderOpen,
                                            cornerDp = 12,
                                            onClick = {
                                                viewModel.applyDrawerFolderTilePreset(
                                                    backgroundEnabled = true,
                                                    opacity = 0.34f,
                                                    blurDp = 10f,
                                                    cornerRadiusDp = 24,
                                                    showBorder = true
                                                )
                                            }
                                        ),
                                        SectionPresetItem(
                                            id = "matte_cards",
                                            title = "Matte Cards",
                                            subtitle = "Solid alabaster",
                                            accentHex = 0xFF93733FL,
                                            selected = folderSolid,
                                            icon = Icons.Outlined.FolderOpen,
                                            isSolidPreview = true,
                                            cornerDp = 10,
                                            onClick = {
                                                viewModel.applyDrawerFolderTilePreset(
                                                    backgroundEnabled = true,
                                                    opacity = 1.0f,
                                                    blurDp = 0f,
                                                    cornerRadiusDp = 18,
                                                    showBorder = true,
                                                    colorHex = 0xFFF4F1EAL,
                                                    updateColor = true
                                                )
                                            }
                                        ),
                                        SectionPresetItem(
                                            id = "glass_outline",
                                            title = "Glass Outline",
                                            subtitle = "Crisp clear ring",
                                            accentHex = 0xFF4A6F94L,
                                            selected = folderOutline,
                                            icon = Icons.Outlined.FolderOpen,
                                            isOutlinePreview = true,
                                            cornerDp = 12,
                                            onClick = {
                                                viewModel.applyDrawerFolderTilePreset(
                                                    backgroundEnabled = false,
                                                    opacity = 0f,
                                                    blurDp = 0f,
                                                    cornerRadiusDp = 24,
                                                    showBorder = true
                                                )
                                            }
                                        ),
                                        SectionPresetItem(
                                            id = "clear",
                                            title = "Clear",
                                            subtitle = "Open borderless",
                                            accentHex = 0xFF72649EL,
                                            selected = folderClear,
                                            icon = Icons.Outlined.FolderOpen,
                                            isClearPreview = true,
                                            cornerDp = 12,
                                            onClick = {
                                                viewModel.applyDrawerFolderTilePreset(
                                                    backgroundEnabled = false,
                                                    opacity = 0f,
                                                    blurDp = 0f,
                                                    cornerRadiusDp = 24,
                                                    showBorder = false
                                                )
                                            }
                                        )
                                    )
                                ) {
                                SettingsSubheader("Background Style")
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.testTag("settings_folder_preset_row")
                                ) {
                                    FilterChip(
                                        selected = folderFrosted,
                                        onClick = {
                                            viewModel.applyDrawerFolderStylePreset(
                                                backgroundEnabled = true,
                                                opacity = 0.34f,
                                                blurDp = 10f,
                                                showBorder = true
                                            )
                                        },
                                        label = { Text("Frosted") },
                                        modifier = Modifier.testTag("settings_folder_preset_frosted")
                                    )
                                    FilterChip(
                                        selected = folderSolid,
                                        onClick = {
                                            viewModel.applyDrawerFolderStylePreset(
                                                backgroundEnabled = true,
                                                opacity = 1.0f,
                                                blurDp = 0f,
                                                showBorder = true,
                                                colorHex = 0xFFF4F1EAL,
                                                updateColor = true
                                            )
                                        },
                                        label = { Text("Solid") },
                                        modifier = Modifier.testTag("settings_folder_preset_solid")
                                    )
                                    FilterChip(
                                        selected = folderOutline,
                                        onClick = {
                                            viewModel.applyDrawerFolderStylePreset(
                                                backgroundEnabled = false,
                                                opacity = 0f,
                                                blurDp = 0f,
                                                showBorder = true
                                            )
                                        },
                                        label = { Text("Outline") },
                                        modifier = Modifier.testTag("settings_folder_preset_outline")
                                    )
                                    FilterChip(
                                        selected = folderClear,
                                        onClick = {
                                            viewModel.applyDrawerFolderStylePreset(
                                                backgroundEnabled = false,
                                                opacity = 0f,
                                                blurDp = 0f,
                                                showBorder = false
                                            )
                                        },
                                        label = { Text("Clear") },
                                        modifier = Modifier.testTag("settings_folder_preset_clear")
                                    )
                                }

                                if (folderOutline) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    SettingsSliderHeader(
                                        label = "Border Width",
                                        valueText = "${String.format(java.util.Locale.US, "%.1f", preferences.drawerFolderBorderWidthDp)} dp"
                                    )
                                    Slider(
                                        value = preferences.drawerFolderBorderWidthDp.coerceIn(0.5f, 5f),
                                        onValueChange = { viewModel.setDrawerFolderBorderWidthDp(it, syncDrawerSearchBar = true) },
                                        valueRange = 0.5f..5f,
                                        modifier = Modifier.testTag("settings_folder_border_width_slider")
                                    )
                                }

                                SettingsSubheader("Color", showTopDivider = true)
                                val activeFolderColorSelection = if (folderOutline) {
                                    preferences.drawerFolderBorderColorHex ?: preferences.drawerFolderColorHex
                                } else {
                                    preferences.drawerFolderColorHex
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.testTag("settings_folder_color_row")
                                ) {
                                    com.example.ui.components.FOLDER_COLOR_SWATCHES.forEachIndexed { idx, hex ->
                                        val selected = activeFolderColorSelection == hex
                                        val swatchColor = hex?.let { Color(it) }
                                            ?: MaterialTheme.colorScheme.surfaceContainerHighest
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor)
                                                .border(
                                                    width = if (selected) 2.5.dp else 1.dp,
                                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                    shape = CircleShape
                                                )
                                                .clickable {
                                                    if (folderOutline) {
                                                        viewModel.setDrawerFolderBorderColorHex(hex, syncDrawerSearchBar = true)
                                                        viewModel.setDrawerFolderColorHex(hex, syncDrawerSearchBar = true)
                                                    } else {
                                                        viewModel.setDrawerFolderColorHex(hex, syncDrawerSearchBar = true)
                                                    }
                                                }
                                                .testTag("settings_folder_color_$idx")
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Check,
                                                    contentDescription = "Selected color",
                                                    tint = contrastingSwatchCheckTint(swatchColor),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                if (folderFrosted || folderSolid) {
                                    SettingsSubheader("Opacity & Blur", showTopDivider = true)
                                    SettingsSliderHeader(
                                        label = "Background Opacity",
                                        valueText = "${(preferences.drawerFolderBackgroundOpacity * 100).roundToInt()}%"
                                    )
                                    Slider(
                                        value = preferences.drawerFolderBackgroundOpacity,
                                        onValueChange = { viewModel.setDrawerFolderBackgroundOpacity(it, activateCustom = false, syncDrawerSearchBar = true) },
                                        valueRange = 0f..1f,
                                        modifier = Modifier.testTag("settings_folder_bg_opacity_slider")
                                    )
                                }

                                if (folderFrosted) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    SettingsSliderHeader(
                                        label = "Frosted Blur",
                                        valueText = "${preferences.drawerFolderBackgroundBlurDp.roundToInt()} dp"
                                    )
                                    Slider(
                                        value = preferences.drawerFolderBackgroundBlurDp.coerceIn(1f, 24f),
                                        onValueChange = { viewModel.setDrawerFolderBackgroundBlurDp(it.coerceIn(1f, 24f), activateCustom = false, syncDrawerSearchBar = true) },
                                        valueRange = 1f..24f,
                                        modifier = Modifier.testTag("settings_folder_bg_blur_slider")
                                    )
                                }

                                SettingsSubheader("Shape & Border", showTopDivider = true)
                                SettingsSliderHeader(
                                    label = "Size",
                                    valueText = "${(preferences.drawerFolderSizeScale * 100).roundToInt()}%"
                                )
                                Slider(
                                    value = preferences.drawerFolderSizeScale.coerceIn(0.65f, 1.10f),
                                    onValueChange = viewModel::setDrawerFolderSizeScale,
                                    valueRange = 0.65f..1.10f,
                                    modifier = Modifier.testTag("settings_folder_size_slider")
                                )

                                Spacer(modifier = Modifier.height(6.dp))
                                val folderRoundness = preferences.drawerFolderCornerRadiusDp.coerceIn(6, 50)
                                SettingsSliderHeader(
                                    label = "Roundness",
                                    valueText = if (folderRoundness >= 48) "Circle" else "$folderRoundness%"
                                )
                                Slider(
                                    value = folderRoundness.toFloat(),
                                    onValueChange = { viewModel.setDrawerFolderCornerRadiusDp(it.roundToInt(), syncDrawerSearchBar = true) },
                                    valueRange = 6f..50f,
                                    modifier = Modifier.testTag("settings_folder_roundness_slider")
                                )

                                if (!folderOutline) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    ToggleRow(
                                        title = "Border",
                                        subtitle = "Draw a crisp outline around tiles",
                                        checked = preferences.drawerFolderShowBorder,
                                        onCheckedChange = { viewModel.setDrawerFolderShowBorder(it, syncDrawerSearchBar = true) },
                                        modifier = Modifier.testTag("settings_folder_border_toggle")
                                    )
                                    if (preferences.drawerFolderShowBorder) {
                                        SettingsSubheader("Border Color")
                                        val borderSwatches = remember {
                                            listOf<Pair<String, Long?>>(
                                                "Auto" to null,
                                                "White" to 0xFFFFFFFFL,
                                                "Alabaster" to 0xFFF4F1EAL,
                                                "Ink" to 0xFF1F2220L,
                                                "Sage" to 0xFF548264L,
                                                "Slate" to 0xFF4A6F94L,
                                                "Clay" to 0xFFB55D45L,
                                                "Gold" to 0xFFC59B43L,
                                                "Plum" to 0xFF72649EL
                                            )
                                        }
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.testTag("settings_folder_border_color_row")
                                        ) {
                                            items(borderSwatches) { (name, hex) ->
                                                val isSameAsFill = hex != null && folderSolid && preferences.drawerFolderColorHex == hex
                                                val selected = preferences.drawerFolderBorderColorHex == hex && !isSameAsFill
                                                val swatchColor = hex?.let { Color(it) } ?: MaterialTheme.colorScheme.surfaceContainerHighest
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .size(32.dp)
                                                        .clip(CircleShape)
                                                        .alpha(if (isSameAsFill) 0.28f else 1f)
                                                        .background(swatchColor)
                                                        .border(
                                                            width = if (selected) 2.5.dp else 1.dp,
                                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                            shape = CircleShape
                                                        )
                                                        .clickable(enabled = !isSameAsFill) {
                                                            viewModel.setDrawerFolderBorderColorHex(hex, syncDrawerSearchBar = true)
                                                        }
                                                        .testTag("settings_folder_border_color_${name.lowercase()}")
                                                ) {
                                                    if (selected) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Check,
                                                            contentDescription = "Selected border color $name",
                                                            tint = contrastingSwatchCheckTint(swatchColor),
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        SettingsSliderHeader(
                                            label = "Border Width",
                                            valueText = "${String.format(java.util.Locale.US, "%.1f", preferences.drawerFolderBorderWidthDp)} dp"
                                        )
                                        Slider(
                                            value = preferences.drawerFolderBorderWidthDp.coerceIn(0.5f, 5f),
                                            onValueChange = { viewModel.setDrawerFolderBorderWidthDp(it, syncDrawerSearchBar = true) },
                                            valueRange = 0.5f..5f,
                                            modifier = Modifier.testTag("settings_folder_border_width_slider")
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))
                                TextButton(
                                    onClick = { viewModel.resetDrawerFolderStyle(syncDrawerSearchBar = true) },
                                    modifier = Modifier.testTag("settings_folder_style_reset_button")
                                ) {
                                    Text("Reset Style")
                                }
                                }
                            }
                        }

                        // Drawer Folder Background (opened category folder overlay)
                        item(key = "drawer_category_bg_section") {
                            val catUseWallpaper = preferences.drawerCategoryBgUseWallpaper
                            val catEnabled = preferences.drawerCategoryBgEnabled
                            val catOpacity = preferences.drawerCategoryBgOpacity
                            val catBlur = preferences.drawerCategoryBgBlurDp
                            val catClear = !catUseWallpaper && (!catEnabled || catOpacity <= 0.01f)
                            val catSolid = !catUseWallpaper && catEnabled && catOpacity > 0.01f && catBlur <= 0.5f
                            val catFrosted = !catUseWallpaper && catEnabled && catOpacity > 0.01f && catBlur > 0.5f
                            val showBlurSlider = !catClear && (catBlur > 0.5f || catUseWallpaper)

                            SettingsDropdownSectionCard(
                                title = "Drawer Folder Background",
                                subtitle = "Backdrop behind apps when a drawer folder is opened",
                                icon = Icons.Outlined.Wallpaper,
                                sectionTag = "drawer_category_bg_card"
                            ) {
                                PresetControlledSection(
                                    rowTag = "drawer_folder_bg_presets",
                                    activePresetId = preferences.activeSectionPresets["drawer_folder_bg_presets"],
                                    onSelectPreset = { preset ->
                                        preset.onClick()
                                        viewModel.activateSectionPreset("drawer_folder_bg_presets", preset.id)
                                    },
                                    onDisablePreset = { viewModel.deactivateSectionPreset("drawer_folder_bg_presets") },
                                    presets = listOf(
                                        SectionPresetItem(
                                            id = "clear",
                                            title = "Clear",
                                            subtitle = "Open wallpaper",
                                            accentHex = 0xFF4A6F94L,
                                            selected = catClear,
                                            icon = Icons.Outlined.Wallpaper,
                                            isClearPreview = true,
                                            onClick = {
                                                viewModel.applyDrawerCategoryBgPreset(
                                                    backgroundEnabled = false,
                                                    useWallpaper = false,
                                                    opacity = 0f,
                                                    blurDp = 0f
                                                )
                                            }
                                        ),
                                        SectionPresetItem(
                                            id = "frosted",
                                            title = "Frosted",
                                            subtitle = "85% soft blur",
                                            accentHex = 0xFF548264L,
                                            selected = catFrosted,
                                            icon = Icons.Outlined.Layers,
                                            onClick = {
                                                viewModel.applyDrawerCategoryBgPreset(
                                                    backgroundEnabled = true,
                                                    useWallpaper = false,
                                                    opacity = 0.85f,
                                                    blurDp = 12f
                                                )
                                            }
                                        ),
                                        SectionPresetItem(
                                            id = "solid",
                                            title = "Solid",
                                            subtitle = "Opaque matte",
                                            accentHex = 0xFF93733FL,
                                            selected = catSolid,
                                            icon = Icons.Outlined.Layers,
                                            isSolidPreview = true,
                                            onClick = {
                                                viewModel.applyDrawerCategoryBgPreset(
                                                    backgroundEnabled = true,
                                                    useWallpaper = false,
                                                    opacity = 0.94f,
                                                    blurDp = 0f
                                                )
                                            }
                                        ),
                                        SectionPresetItem(
                                            id = "custom_photo",
                                            title = "Custom Photo",
                                            subtitle = "Photo backdrop",
                                            accentHex = 0xFF72649EL,
                                            selected = catUseWallpaper,
                                            icon = Icons.Outlined.PhotoLibrary,
                                            onClick = {
                                                viewModel.applyDrawerCategoryBgPreset(
                                                    backgroundEnabled = true,
                                                    useWallpaper = true,
                                                    opacity = 0.25f,
                                                    blurDp = 10f
                                                )
                                            }
                                        )
                                    )
                                ) {
                                SettingsSubheader("Background Style")
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.testTag("drawer_category_bg_preset_row")
                                ) {
                                    FilterChip(
                                        selected = catFrosted,
                                        onClick = {
                                            viewModel.applyDrawerCategoryBgPreset(
                                                backgroundEnabled = true,
                                                useWallpaper = false,
                                                opacity = 0.85f,
                                                blurDp = 12f
                                            )
                                        },
                                        label = { Text("Frosted") },
                                        modifier = Modifier.testTag("drawer_category_bg_preset_frosted")
                                    )
                                    FilterChip(
                                        selected = catSolid,
                                        onClick = {
                                            viewModel.applyDrawerCategoryBgPreset(
                                                backgroundEnabled = true,
                                                useWallpaper = false,
                                                opacity = 0.94f,
                                                blurDp = 0f
                                            )
                                        },
                                        label = { Text("Solid") },
                                        modifier = Modifier.testTag("drawer_category_bg_preset_solid")
                                    )
                                    FilterChip(
                                        selected = catClear,
                                        onClick = {
                                            viewModel.applyDrawerCategoryBgPreset(
                                                backgroundEnabled = false,
                                                useWallpaper = false,
                                                opacity = 0f,
                                                blurDp = 0f
                                            )
                                        },
                                        label = { Text("Clear") },
                                        modifier = Modifier.testTag("drawer_category_bg_preset_clear")
                                    )
                                    FilterChip(
                                        selected = catUseWallpaper,
                                        onClick = {
                                            viewModel.applyDrawerCategoryBgPreset(
                                                backgroundEnabled = true,
                                                useWallpaper = true,
                                                opacity = 0.25f,
                                                blurDp = 10f
                                            )
                                        },
                                        label = { Text("Custom Wallpaper") },
                                        modifier = Modifier.testTag("drawer_category_bg_preset_wallpaper")
                                    )
                                }

                                if (catUseWallpaper) {
                                    val hasCustomCatPhoto = !preferences.drawerCategoryBgCustomWallpaperUri.isNullOrBlank()
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = if (hasCustomCatPhoto) {
                                            "Custom wallpaper photo active for opened category folders"
                                        } else {
                                            "Choose a custom photo wallpaper for opened category folders"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                categoryBgPhotoPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            modifier = Modifier.testTag("drawer_category_bg_pick_wallpaper_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.PhotoLibrary,
                                                contentDescription = "Choose custom category wallpaper",
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                if (hasCustomCatPhoto) {
                                                    "Change Custom Wallpaper"
                                                } else {
                                                    "Choose Custom Wallpaper"
                                                }
                                            )
                                        }
                                        if (hasCustomCatPhoto) {
                                            TextButton(
                                                onClick = { viewModel.setDrawerCategoryBgCustomWallpaperUri(null) },
                                                modifier = Modifier.testTag("drawer_category_bg_clear_wallpaper_button")
                                            ) {
                                                Text("Clear")
                                            }
                                        }
                                    }
                                }

                                if (preferences.drawerCategoryBgEnabled || preferences.drawerCategoryBgUseWallpaper) {
                                    SettingsSubheader(
                                        text = if (preferences.drawerCategoryBgUseWallpaper) "Tint Overlay" else "Background Color",
                                        showTopDivider = true
                                    )
                                    SurfaceColorSwatchRow(
                                        selectedHex = preferences.drawerCategoryBgColorHex,
                                        defaultSwatchColor = MaterialTheme.colorScheme.surface,
                                        rowTag = "drawer_category_bg_color_row",
                                        itemTagPrefix = "drawer_category_bg_color",
                                        onSelectHex = viewModel::setDrawerCategoryBgColorHex
                                    )
                                }

                                if (!catClear) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    SettingsSliderHeader(
                                        label = if (catUseWallpaper) "Tint Opacity" else "Background Opacity",
                                        valueText = "${(catOpacity.coerceIn(0f, 1f) * 100).roundToInt()}%"
                                    )
                                    Slider(
                                        value = catOpacity.coerceIn(0f, 1f),
                                        onValueChange = viewModel::setDrawerCategoryBgOpacity,
                                        valueRange = 0f..1f,
                                        modifier = Modifier.testTag("drawer_category_bg_opacity_slider")
                                    )
                                }

                                if (showBlurSlider) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    SettingsSliderHeader(
                                        label = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                            "Background Blur"
                                        } else {
                                            "Background Blur (Soft frost on Android 12+)"
                                        },
                                        valueText = "${catBlur.roundToInt()} dp"
                                    )
                                    Slider(
                                        value = catBlur.coerceIn(0f, 24f),
                                        onValueChange = { viewModel.setDrawerCategoryBgBlurDp(it.coerceIn(0f, 24f)) },
                                        valueRange = if (catUseWallpaper) 0f..24f else 1f..24f,
                                        modifier = Modifier.testTag("drawer_category_bg_blur_slider")
                                    )
                                }

                                SettingsSubheader("Shape & Window Size", showTopDivider = true)
                                val drawerCatRoundness = preferences.drawerFolderCornerRadiusDp.coerceIn(6, 50)
                                SettingsSliderHeader(
                                    label = "Roundness",
                                    valueText = if (drawerCatRoundness >= 48) "Circle" else "$drawerCatRoundness%"
                                )
                                Slider(
                                    value = drawerCatRoundness.toFloat(),
                                    onValueChange = {
                                        viewModel.setDrawerFolderCornerRadiusDp(
                                            it.roundToInt(),
                                            syncDrawerSearchBar = true
                                        )
                                    },
                                    valueRange = 6f..50f,
                                    modifier = Modifier.testTag("drawer_category_roundness_slider")
                                )

                                Spacer(modifier = Modifier.height(6.dp))
                                SettingGroupLabel("Open Folder Mode")
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.testTag("settings_folder_open_style_row")
                                ) {
                                    FilterChip(
                                        selected = preferences.homeFolderOpenStyle == HomeFolderOpenStyle.IMMERSIVE_FULL_SCREEN,
                                        onClick = { viewModel.setHomeFolderOpenStyle("", HomeFolderOpenStyle.IMMERSIVE_FULL_SCREEN) },
                                        label = { Text(HomeFolderOpenStyle.IMMERSIVE_FULL_SCREEN.displayName) },
                                        modifier = Modifier.testTag("settings_folder_open_immersive")
                                    )
                                    FilterChip(
                                        selected = preferences.homeFolderOpenStyle == HomeFolderOpenStyle.WINDOW_POPUP,
                                        onClick = { viewModel.setHomeFolderOpenStyle("", HomeFolderOpenStyle.WINDOW_POPUP) },
                                        label = { Text(HomeFolderOpenStyle.WINDOW_POPUP.displayName) },
                                        modifier = Modifier.testTag("settings_folder_open_window")
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                if (preferences.homeFolderOpenStyle == HomeFolderOpenStyle.WINDOW_POPUP) {
                                    SettingsSliderHeader(
                                        label = "Popup Width",
                                        valueText = "${preferences.windowFolderWidthPercent}%"
                                    )
                                    Slider(
                                        value = preferences.windowFolderWidthPercent.coerceIn(60, 100).toFloat(),
                                        onValueChange = { viewModel.setWindowFolderWidthPercent(it.roundToInt()) },
                                        valueRange = 60f..100f,
                                        modifier = Modifier.testTag("settings_folder_width_slider")
                                    )
                                    SettingsSliderHeader(
                                        label = "Popup Max Height",
                                        valueText = "${preferences.windowFolderHeightPercent}%"
                                    )
                                    Slider(
                                        value = preferences.windowFolderHeightPercent.coerceIn(35, 95).toFloat(),
                                        onValueChange = { viewModel.setWindowFolderHeightPercent(it.roundToInt()) },
                                        valueRange = 35f..95f,
                                        modifier = Modifier.testTag("settings_folder_height_slider")
                                    )
                                } else {
                                    SettingsSliderHeader(
                                        label = "Fullscreen Width",
                                        valueText = "${preferences.fullscreenFolderWidthPercent}%"
                                    )
                                    Slider(
                                        value = preferences.fullscreenFolderWidthPercent.coerceIn(65, 100).toFloat(),
                                        onValueChange = { viewModel.setFullscreenFolderWidthPercent(it.roundToInt()) },
                                        valueRange = 65f..100f,
                                        modifier = Modifier.testTag("settings_folder_width_slider")
                                    )
                                    SettingsSliderHeader(
                                        label = "Fullscreen Height",
                                        valueText = "${preferences.fullscreenFolderHeightPercent}%"
                                    )
                                    Slider(
                                        value = preferences.fullscreenFolderHeightPercent.coerceIn(50, 100).toFloat(),
                                        onValueChange = { viewModel.setFullscreenFolderHeightPercent(it.roundToInt()) },
                                        valueRange = 50f..100f,
                                        modifier = Modifier.testTag("settings_folder_height_slider")
                                    )
                                }

                                Spacer(modifier = Modifier.height(4.dp))
                                TextButton(
                                    onClick = viewModel::resetDrawerCategoryBgStyle,
                                    modifier = Modifier.testTag("drawer_category_bg_reset_button")
                                ) {
                                    Text("Reset Style")
                                }
                                }
                            }
                        }

                        item(key = "drawer_visibility_section") {
                            SettingsDropdownSectionCard(
                                title = "Visibility",
                                subtitle = "Manage apps hidden from the App Drawer",
                                icon = Icons.Outlined.Visibility,
                                sectionTag = "drawer_visibility_section"
                            ) {
                                OutlinedButton(
                                    onClick = { showHiddenAppsDialog = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Outlined.Visibility, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Hidden Apps (${preferences.hiddenKeys.size})")
                                }
                            }
                        }
                    }
                    if (selectedTab == SettingsTab.GESTURES) {
                        item(key = "gestures_home_section") {
                            SettingsDropdownSectionCard(
                                title = "Home Gestures",
                                subtitle = "Assign quick shortcuts, system controls, or apps to swipes and taps",
                                icon = Icons.Outlined.TouchApp,
                                sectionTag = "gestures_home_section"
                            ) {
                                GestureSettingTarget.entries.forEachIndexed { index, target ->
                                    GestureSettingRow(
                                        title = target.title,
                                        selectedActionLabel = describeBinding(currentBindingFor(target)),
                                        onClick = { editingGesture = target },
                                        modifier = Modifier.testTag(target.tag)
                                    )
                                    if (index < GestureSettingTarget.entries.lastIndex) {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "gestures_setup_section") {
                            SettingsDropdownSectionCard(
                                title = "Launcher Setup",
                                subtitle = "Set Still as your default Home app or restore factory settings",
                                icon = Icons.Outlined.Home,
                                sectionTag = "gestures_setup_section"
                            ) {
                                Button(
                                    onClick = {
                                        runCatching {
                                            val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            context.startActivity(intent)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Outlined.Home, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Set Still as Default Home App")
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = viewModel::resetAppearanceDefaults,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Outlined.Restore, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Reset Launcher Defaults")
                                }
                            }
                        }

                        item(key = "misc_saved_profiles_section") {
                            SavedConfigProfilesSectionCard(
                                viewModel = viewModel,
                                statusMessage = miscProfileStatus,
                                onStatusMessage = { miscProfileStatus = it },
                                onRequestSaveProfile = { showSaveProfileDialog = true },
                                onRequestDeleteProfile = { pendingDeleteProfile = it }
                            )
                        }

                        item(key = "misc_backup_import_section") {
                            BackupImportSectionCard(viewModel = viewModel)
                        }
                        item { Spacer(modifier = Modifier.height(24.dp)) }
                    }
                }
            }

            if (!adaptive.useNavigationRail) {
                // Compact (Phone): Top tab bar + pinned preview + scrollable settings list
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PrimaryScrollableTabRow(
                        selectedTabIndex = selectedTab.ordinal,
                        edgePadding = 12.dp,
                        containerColor = MaterialTheme.colorScheme.background,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SettingsTab.entries.forEach { tab ->
                            Tab(
                                selected = selectedTab == tab,
                                onClick = { selectSettingsTab(tab) },
                                text = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("settings_tab_${tab.name.lowercase()}")
                            )
                        }
                    }

                    if (selectedTab != SettingsTab.GESTURES) {
                        livePreviewSection(
                            Modifier
                                .fillMaxWidth()
                                .widthIn(max = adaptive.settingsContentMaxWidth)
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            false
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                    }

                    settingsListPane(Modifier.weight(1f))
                }
            } else {
                // Medium & Expanded (Tablets): Left M3 NavigationRail + canonical content & supporting preview pane
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(vertical = 8.dp)
                            .testTag("settings_navigation_rail")
                    ) {
                        Spacer(modifier = Modifier.height(8.dp))
                        SettingsTab.entries.forEach { tab ->
                            val tabIcon = when (tab) {
                                SettingsTab.HOME -> Icons.Outlined.Home
                                SettingsTab.APPEARANCE -> Icons.Outlined.Palette
                                SettingsTab.APP_DRAWER -> Icons.Outlined.Apps
                                SettingsTab.GESTURES -> Icons.Outlined.Tune
                            }
                            val railLabel = when (tab) {
                                SettingsTab.APP_DRAWER -> "Drawer"
                                else -> tab.label
                            }
                            NavigationRailItem(
                                selected = selectedTab == tab,
                                onClick = { selectSettingsTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = railLabel,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier
                                    .padding(vertical = 4.dp)
                                    .testTag("settings_tab_${tab.name.lowercase()}")
                            )
                        }
                    }

                    VerticalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )

                    if (adaptive.useTwoPaneSettings) {
                        // Expanded Tablet: Center settings column + dedicated right Live Preview supporting pane
                        Box(
                            contentAlignment = Alignment.TopCenter,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            settingsListPane(Modifier.fillMaxHeight())
                        }

                        if (selectedTab != SettingsTab.GESTURES) {
                            VerticalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                modifier = Modifier
                                    .width(adaptive.settingsPreviewPaneWidth)
                                    .fillMaxHeight()
                                    .testTag("settings_supporting_preview_pane")
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.Top,
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 20.dp, vertical = 20.dp)
                                ) {
                                    livePreviewSection(Modifier.fillMaxWidth(), true)
                                }
                            }
                        }
                    } else {
                        // Medium Tablet: NavigationRail + cleanly centered preview + settings column
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            if (selectedTab != SettingsTab.GESTURES) {
                                livePreviewSection(
                                    Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = adaptive.settingsContentMaxWidth)
                                        .padding(horizontal = adaptive.settingsHorizontalPadding, vertical = 14.dp),
                                    false
                                )
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                )
                            }
                            settingsListPane(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
    if (showGoogleFeedSetupPage) {
        GoogleFeedSetupPage(
            preferences = preferences,
            feedStatusSummary = feedStatusSummary,
            onToggleFeedPlugin = viewModel::setFeedPluginEnabled,
            onSetSwipeRightAction = viewModel::setSwipeRightAction,
            onNavigateBack = { showGoogleFeedSetupPage = false }
        )
    }

    if (showSaveProfileDialog) {
        SaveConfigProfileDialog(
            onDismiss = { showSaveProfileDialog = false },
            onSave = { name ->
                showSaveProfileDialog = false
                viewModel.saveConfigProfile(name) { saved ->
                    miscProfileStatus = if (saved != null) {
                        false to "Saved profile \"${saved.name}\"."
                    } else {
                        true to "Could not save profile."
                    }
                }
            }
        )
    }

    pendingDeleteProfile?.let { target ->
        DeleteConfigProfileDialog(
            profile = target,
            onDismiss = { pendingDeleteProfile = null },
            onConfirmDelete = {
                pendingDeleteProfile = null
                viewModel.deleteConfigProfile(target.id) {
                    miscProfileStatus = false to "Deleted profile \"${target.name}\"."
                }
            }
        )
    }

    editingGesture?.let { target ->
        val currentBinding = currentBindingFor(target)
        val initialCategory = when {
            currentBinding.action == GestureAction.LAUNCH_APP -> GesturePickerCategory.APPS
            currentBinding.action.category == GestureActionCategory.SYSTEM_CONTROLS -> GesturePickerCategory.SYSTEM
            else -> GesturePickerCategory.SHORTCUTS
        }
        var pickerCategory by remember(target) { mutableStateOf(initialCategory) }
        var appQuery by remember(target) { mutableStateOf("") }
        var appSearchActive by remember(target) { mutableStateOf(false) }

        val shortcutActions = remember {
            listOf(GestureAction.NONE) + GestureAction.entries.filter {
                it.category == GestureActionCategory.SHORTCUTS
            }
        }
        val systemActions = remember {
            GestureAction.entries.filter {
                it.category == GestureActionCategory.SYSTEM_CONTROLS
            }
        }
        val filteredApps = remember(installedApps, preferences.appOverrides, appQuery) {
            val trimmed = appQuery.trim().lowercase()
            installedApps
                .filter { app ->
                    val label = preferences.appOverrides[app.key.serialized()]?.customLabel ?: app.label
                    trimmed.isEmpty() || label.lowercase().contains(trimmed)
                }
                .sortedBy { app ->
                    (preferences.appOverrides[app.key.serialized()]?.customLabel ?: app.label).lowercase()
                }
        }

        AlertDialog(
            onDismissRequest = { editingGesture = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title = { Text(target.title) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        GesturePickerCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = pickerCategory == cat,
                                onClick = {
                                    pickerCategory = cat
                                    if (cat != GesturePickerCategory.APPS) {
                                        appSearchActive = false
                                    }
                                },
                                label = { Text(cat.label) },
                                modifier = Modifier.testTag(cat.tag)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                    ) {
                        when (pickerCategory) {
                            GesturePickerCategory.SHORTCUTS -> {
                                LazyColumn(modifier = Modifier.fillMaxSize()) {
                                    items(shortcutActions, key = { it.name }) { action ->
                                        val selected = currentBinding.action == action
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    updateBindingFor(target, GestureBinding(action))
                                                    editingGesture = null
                                                }
                                                .padding(horizontal = 4.dp, vertical = 4.dp)
                                                .testTag("gesture_action_${action.name.lowercase()}")
                                        ) {
                                            RadioButton(
                                                selected = selected,
                                                onClick = {
                                                    updateBindingFor(target, GestureBinding(action))
                                                    editingGesture = null
                                                }
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = action.displayName,
                                                style = MaterialTheme.typography.bodyLarge
                                            )
                                        }
                                    }
                                }
                            }

                            GesturePickerCategory.SYSTEM -> {
                                LazyColumn(modifier = Modifier.fillMaxSize()) {
                                    items(systemActions, key = { it.name }) { action ->
                                        val selected = currentBinding.action == action
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    updateBindingFor(target, GestureBinding(action))
                                                    editingGesture = null
                                                }
                                                .padding(horizontal = 4.dp, vertical = 4.dp)
                                                .testTag("gesture_action_${action.name.lowercase()}")
                                        ) {
                                            RadioButton(
                                                selected = selected,
                                                onClick = {
                                                    updateBindingFor(target, GestureBinding(action))
                                                    editingGesture = null
                                                }
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = action.displayName,
                                                style = MaterialTheme.typography.bodyLarge
                                            )
                                        }
                                    }
                                }
                            }

                            GesturePickerCategory.APPS -> {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 8.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable(enabled = !appSearchActive) {
                                                appSearchActive = true
                                            }
                                            .testTag("gesture_picker_app_search")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Search,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Box(modifier = Modifier.weight(1f)) {
                                                if (!appSearchActive) {
                                                    Text(
                                                        text = appQuery.ifBlank { "Filter apps…" },
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = if (appQuery.isBlank()) {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurface
                                                        }
                                                    )
                                                } else {
                                                    if (appQuery.isEmpty()) {
                                                        Text(
                                                            text = "Filter apps…",
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    BasicTextField(
                                                        value = appQuery,
                                                        onValueChange = { appQuery = it },
                                                        singleLine = true,
                                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        ),
                                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                    ) {
                                        items(filteredApps, key = { it.key.serialized() }) { app ->
                                            val rawKey = app.key.serialized()
                                            val override = preferences.appOverrides[rawKey]
                                            val label = override?.customLabel ?: app.label
                                            val selected = currentBinding.action == GestureAction.LAUNCH_APP &&
                                                currentBinding.appKey == rawKey
                                            val ext = externalIconMap.resolveExternalIcon(app)
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        updateBindingFor(target, GestureBinding.app(app.key))
                                                        editingGesture = null
                                                    }
                                                    .padding(horizontal = 4.dp, vertical = 6.dp)
                                                    .testTag("gesture_picker_app_${app.key.packageName}")
                                            ) {
                                                RadioButton(
                                                    selected = selected,
                                                    onClick = {
                                                        updateBindingFor(target, GestureBinding.app(app.key))
                                                        editingGesture = null
                                                    }
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                ThemedAppIcon(
                                                    app = app,
                                                    iconPackStyle = preferences.iconPackStyle,
                                                    size = 30.dp,
                                                    override = override,
                                                    externalDrawable = ext
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        updateBindingFor(target, GestureBinding(GestureAction.NONE))
                        editingGesture = null
                    },
                    modifier = Modifier.testTag("gesture_picker_clear_button")
                ) {
                    Text("None")
                }
            },
            confirmButton = {
                TextButton(onClick = { editingGesture = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showHiddenAppsDialog) {
        val hiddenApps = installedApps.filter { it.key.serialized() in preferences.hiddenKeys }
        AlertDialog(
            onDismissRequest = { showHiddenAppsDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title = { Text("Hidden Apps") },
            text = {
                if (hiddenApps.isEmpty()) {
                    Text("No hidden apps. Long-press any app in the drawer to hide it.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        hiddenApps.forEach { app ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(app.label, style = MaterialTheme.typography.bodyMedium)
                                TextButton(onClick = { viewModel.toggleHideApp(app.key) }) {
                                    Text("Unhide")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHiddenAppsDialog = false }) {
                    Text("Done")
                }
            }
        )
    }

    if (showManageBadgesDialog) {
        var badgeSearch by remember { mutableStateOf("") }
        var badgeSearchActive by remember { mutableStateOf(false) }
        val manageableApps = remember(installedApps, preferences.appBadgeCounts, badgeSearch) {
            val q = badgeSearch.trim().lowercase()
            installedApps
                .asSequence()
                .filterNot { it.isInternalSettings }
                .filter { app ->
                    if (q.isEmpty()) true
                    else {
                        val label = preferences.appOverrides[app.key.serialized()]?.customLabel ?: app.label
                        label.lowercase().contains(q) || app.key.packageName.lowercase().contains(q)
                    }
                }
                .distinctBy { it.key.packageName }
                .sortedWith(
                    compareByDescending<LauncherAppInfo> {
                        (preferences.appBadgeCounts[it.key.packageName] ?: 0) > 0
                    }.thenBy {
                        (preferences.appOverrides[it.key.serialized()]?.customLabel ?: it.label).lowercase()
                    }
                )
                .toList()
        }
        val totalBadges = preferences.appBadgeCounts.values.sum()

        AlertDialog(
            onDismissRequest = { showManageBadgesDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title = { Text("Manage App Badges") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp)
                        .testTag("manage_app_badges_dialog")
                ) {
                    Text(
                        text = if (totalBadges > 0) {
                            "$totalBadges total active across ${preferences.appBadgeCounts.count { it.value > 0 }} apps"
                        } else {
                            "Set or test notification badge counts for installed apps"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !badgeSearchActive) { badgeSearchActive = true }
                            .testTag("manage_badges_search_bar")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (!badgeSearchActive) {
                                    Text(
                                        text = badgeSearch.ifBlank { "Search apps…" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (badgeSearch.isBlank()) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                } else {
                                    if (badgeSearch.isEmpty()) {
                                        Text(
                                            text = "Search apps…",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    BasicTextField(
                                        value = badgeSearch,
                                        onValueChange = { badgeSearch = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("manage_badges_search_input")
                                    )
                                }
                            }
                        }
                    }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        items(manageableApps, key = { it.key.packageName }) { app ->
                            val pkg = app.key.packageName
                            val count = preferences.appBadgeCounts[pkg] ?: 0
                            val override = preferences.appOverrides[app.key.serialized()]
                            val label = override?.customLabel ?: app.label
                            val ext = externalIconMap.resolveExternalIcon(app)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .padding(vertical = 4.dp, horizontal = 2.dp)
                            ) {
                                ThemedAppIcon(
                                    app = app,
                                    iconPackStyle = preferences.iconPackStyle,
                                    size = 34.dp,
                                    override = override,
                                    externalDrawable = ext,
                                    showNotificationDot = count > 0,
                                    notificationCount = count,
                                    badgeStyle = preferences.notificationBadgeStyle,
                                    badgeColorHex = preferences.notificationBadgeColorHex
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { viewModel.decrementAppBadge(pkg) },
                                    enabled = count > 0,
                                    modifier = Modifier.testTag("manage_badge_dec_$pkg")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Remove,
                                        contentDescription = "Decrease badge for $label",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = count.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (count > 0) FontWeight.Bold else FontWeight.Normal,
                                    color = if (count > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .width(28.dp)
                                        .testTag("manage_badge_count_$pkg"),
                                    textAlign = TextAlign.Center
                                )
                                IconButton(
                                    onClick = { viewModel.incrementAppBadge(pkg) },
                                    modifier = Modifier.testTag("manage_badge_inc_$pkg")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = "Increase badge for $label",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                if (count > 0) {
                                    IconButton(
                                        onClick = { viewModel.clearAppBadge(pkg) },
                                        modifier = Modifier.testTag("manage_badge_clear_$pkg")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Clear badge for $label",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            dismissButton = {
                if (totalBadges > 0) {
                    TextButton(
                        onClick = viewModel::clearAllAppBadges,
                        modifier = Modifier.testTag("manage_badges_clear_all")
                    ) {
                        Text("Clear All")
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showManageBadgesDialog = false },
                    modifier = Modifier.testTag("manage_badges_done_button")
                ) {
                    Text("Done")
                }
            }
        )
    }

    if (creatingSettingsDrawerFolder) {
        CustomizeDrawerFolderDialog(
            existingFolder = null,
            allApps = settingsVisibleApps,
            preferences = preferences,
            externalIconMap = externalIconMap,
            editorSessionKey = settingsFolderSessionKey,
            onDismiss = { creatingSettingsDrawerFolder = false },
            onSave = { name, appKeys, colorHex ->
                viewModel.createDrawerFolder(name, appKeys, colorHex, autoDrawerFolderSeed)
            },
            onSaveAndCreateAnother = { name, appKeys, colorHex ->
                viewModel.createDrawerFolder(name, appKeys, colorHex, autoDrawerFolderSeed)
                settingsFolderSessionKey++
            }
        )
    }

    editingSettingsDrawerFolder?.let { targetFolder ->
        CustomizeDrawerFolderDialog(
            existingFolder = targetFolder,
            allApps = settingsVisibleApps,
            preferences = preferences,
            externalIconMap = externalIconMap,
            editorSessionKey = settingsFolderSessionKey,
            folderQueue = editableDrawerFolders,
            onSelectQueueFolder = { nextFolder ->
                editingSettingsDrawerFolder = nextFolder
            },
            onSaveAndNext = { name, appKeys, colorHex, nextFolder ->
                viewModel.updateDrawerFolder(targetFolder.id, name, appKeys, colorHex, autoDrawerFolderSeed)
                editingSettingsDrawerFolder = nextFolder
            },
            onDismiss = { editingSettingsDrawerFolder = null },
            onSave = { name, appKeys, colorHex ->
                viewModel.updateDrawerFolder(targetFolder.id, name, appKeys, colorHex, autoDrawerFolderSeed)
            },
            onDelete = {
                viewModel.deleteDrawerFolder(targetFolder.id, autoDrawerFolderSeed)
            }
        )
    }
}
}

