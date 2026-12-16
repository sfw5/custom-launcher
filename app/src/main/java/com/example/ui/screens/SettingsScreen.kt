package com.example.ui.screens

import android.content.Intent
import android.graphics.drawable.Drawable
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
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
import com.example.model.DrawerLayoutMode
import com.example.model.DrawerScrollDirection
import com.example.model.ExternalIconPackInfo
import com.example.model.FeedConnectionMode
import com.example.model.GestureAction
import com.example.model.GestureActionCategory
import com.example.model.GestureBinding
import com.example.model.IconPackStyle
import com.example.model.LauncherAppInfo
import com.example.model.LauncherPreferences
import com.example.model.NotificationBadgeStyle
import com.example.model.SearchBarMode
import com.example.model.SearchBarPosition
import com.example.model.ThemeMode
import com.example.model.TypographyPreset
import com.example.model.WallpaperStyle
import com.example.ui.components.ThemedAppIcon
import com.example.ui.components.resolveExternalIcon
import com.example.ui.theme.DockColorSwatches
import com.example.ui.theme.IconLabelColorSwatches
import com.example.viewmodel.LauncherViewModel
import kotlin.math.roundToInt

enum class SettingsTab(val label: String) {
    HOME("Home"),
    APPEARANCE("Appearance"),
    APP_DRAWER("App Drawer"),
    GESTURES("Gestures")
}

private enum class GestureSettingTarget(val title: String, val tag: String) {
    SWIPE_UP("Swipe Up", "gesture_row_swipe_up"),
    SWIPE_DOWN("Swipe Down", "gesture_row_swipe_down"),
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
    5 to 6
)

private val DRAWER_COLUMN_OPTIONS = listOf(3, 4, 5, 6)
private val DOCK_COLUMN_OPTIONS = listOf(3, 4, 5, 6, 7)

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
    var editingGesture by remember { mutableStateOf<GestureSettingTarget?>(null) }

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
        val targetDockCount = preferences.dockColumns.coerceIn(3, 7)
        val fallbackDock = listOf(
            LauncherAppInfo(AppKey("com.android.dialer", "Dialer"), "Phone"),
            LauncherAppInfo(AppKey("com.android.messaging", "Messages"), "Messages"),
            LauncherAppInfo(AppKey("com.android.chrome", "Browser"), "Browser"),
            LauncherAppInfo(AppKey("com.android.camera", "Camera"), "Camera"),
            LauncherAppInfo(AppKey("com.android.email", "Mail"), "Mail"),
            LauncherAppInfo(AppKey("com.android.deskclock", "Clock"), "Clock"),
            LauncherAppInfo(AppKey("com.android.contacts", "Contacts"), "Contacts")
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
            GestureSettingTarget.DOUBLE_TAP -> viewModel.setDoubleTapAction(binding)
            GestureSettingTarget.TWO_FINGER_SWIPE_UP -> viewModel.setTwoFingerSwipeUpAction(binding)
            GestureSettingTarget.TWO_FINGER_SWIPE_DOWN -> viewModel.setTwoFingerSwipeDownAction(binding)
            GestureSettingTarget.PINCH_IN -> viewModel.setPinchInAction(binding)
            GestureSettingTarget.PINCH_OUT -> viewModel.setPinchOutAction(binding)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_app_name),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.navigationBars),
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
                        onClick = {
                            if (selectedTab != tab) {
                                viewModel.saveSettingsPosition(
                                    selectedTab.name,
                                    listState.firstVisibleItemIndex,
                                    listState.firstVisibleItemScrollOffset
                                )
                                selectedTab = tab
                            }
                        },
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
            val isCategoryBgFocused = preferences.drawerBackgroundEnabled == false &&
                ((interactedCategoryBg && categoryScore > drawerScore) ||
                (categoryScore > drawerScore && categoryScore > 0))

            var drawerPreviewFolderBgOverride by remember(selectedTab) { mutableStateOf<Boolean?>(null) }
            LaunchedEffect(isCategoryBgFocused) {
                drawerPreviewFolderBgOverride = null
            }
            val showCategoryFolderBgInDrawerPreview = drawerPreviewFolderBgOverride ?: isCategoryBgFocused

            if (selectedTab == SettingsTab.HOME) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("home_settings_pinned_preview")
                ) {
                    Text(
                        text = "Live Preview",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    LiveStylePreviewCard(
                        preferences = preferences,
                        homeApps = previewHomeApps,
                        dockApps = previewDockApps,
                        externalIconMap = externalIconMap
                    )
                }
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )

            } else if (selectedTab == SettingsTab.APPEARANCE) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("appearance_settings_pinned_preview")
                ) {
                    Text(
                        text = "Live Preview",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    AppearanceLivePreviewCard(
                        preferences = preferences,
                        dockApps = previewDockApps,
                        externalIconMap = externalIconMap
                    )
                }
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )

            } else if (selectedTab == SettingsTab.APP_DRAWER) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("app_drawer_settings_pinned_preview")
                ) {
                    Text(
                        text = "Live Preview",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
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
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )
            }

            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .widthIn(max = 640.dp)
                    .testTag("settings_list")
            ) {
                when (selectedTab) {
                    SettingsTab.HOME -> {

                        item(key = "home_dock_section") {
                            Surface(
                                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                tonalElevation = 1.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_home_layout_section")
                            ) {
                                Column(
                                    modifier = Modifier.padding(
                                        start = 18.dp,
                                        end = 18.dp,
                                        top = 18.dp,
                                        bottom = 4.dp
                                    )
                                ) {
                                    Text(
                                        text = "Home Layout",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Arrange your grid columns, dock slots, and Home screen bars",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    SettingGroupLabel("Grid Size")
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

                                    Spacer(modifier = Modifier.height(8.dp))
                                    ToggleRow(
                                        title = "Dock",
                                        subtitle = "Pinned quick-launch bar at the bottom",
                                        checked = preferences.showDock,
                                        onCheckedChange = viewModel::setShowDock,
                                        modifier = Modifier.testTag("show_dock_toggle")
                                    )
                                    if (preferences.showDock) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        SettingGroupLabel("Dock Grid Size")
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.testTag("dock_grid_size_row")
                                        ) {
                                            DOCK_COLUMN_OPTIONS.forEach { cols ->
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
                                        Spacer(modifier = Modifier.height(6.dp))
                                        ToggleRow(
                                            title = "Dock Labels",
                                            subtitle = "Show app names below Dock icons",
                                            checked = preferences.showDockLabels,
                                            onCheckedChange = viewModel::setShowDockLabels,
                                            modifier = Modifier.testTag("show_dock_labels_toggle")
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    ToggleRow(
                                        title = "Lock Home Layout",
                                        subtitle = "Disable app/widget movement and screen popups",
                                        checked = preferences.homeLayoutLocked,
                                        onCheckedChange = viewModel::setHomeLayoutLocked,
                                        modifier = Modifier.testTag("home_layout_locked_toggle")
                                    )
                                }
                            }
                        }

                        item {
                            Surface(
                                shape = RoundedCornerShape(0.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                tonalElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(
                                        start = 18.dp,
                                        end = 18.dp,
                                        top = 6.dp,
                                        bottom = 4.dp
                                    )
                                ) {
                                    ToggleRow(
                                        title = "Google Discover Feed",
                                        subtitle = "Swipe right from home to open the native Google Discover feed",
                                        checked = preferences.feedPluginEnabled,
                                        onCheckedChange = viewModel::setFeedPluginEnabled,
                                        modifier = Modifier.testTag("settings_still_feed_plugin_toggle")
                                    )
                                    ToggleRow(
                                        title = "App Drawer Up Arrow",
                                        subtitle = "Show an arrow above the dock to open the drawer",
                                        checked = preferences.showDrawerArrow,
                                        onCheckedChange = viewModel::setShowDrawerArrow,
                                        modifier = Modifier.testTag("show_drawer_arrow_toggle")
                                    )
                                    ToggleRow(
                                        title = "Persistent Search Bar",
                                        subtitle = "Search with the official Google app or search installed apps",
                                        checked = preferences.persistentSearchBarEnabled,
                                        onCheckedChange = viewModel::setPersistentSearchBarEnabled,
                                        modifier = Modifier.testTag("persistent_search_bar_toggle")
                                    )
                                }
                            }
                        }

                        if (preferences.persistentSearchBarEnabled) {
                            item(key = "home_search_bar_section") {
                                Surface(
                                    shape = RoundedCornerShape(0.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    tonalElevation = 1.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(
                                            start = 18.dp,
                                            end = 18.dp,
                                            top = 6.dp,
                                            bottom = 4.dp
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

                                        Spacer(modifier = Modifier.height(10.dp))
                                        if (preferences.searchBarMode == SearchBarMode.GOOGLE_SEARCH) {
                                            SettingGroupLabel("Google Icon")
                                            ToggleRow(
                                                title = "Monochrome Icon",
                                                subtitle = "Tint the Google G logo to match search bar text",
                                                checked = preferences.searchBarGoogleIconMonochrome,
                                                onCheckedChange = viewModel::setSearchBarGoogleIconMonochrome,
                                                modifier = Modifier.testTag("search_bar_google_mono_toggle")
                                            )
                                        } else {
                                            SettingGroupLabel("Search Icon Color")
                                            val searchIconSwatches = remember {
                                                listOf("Theme" to null) + DockColorSwatches.filter { it.second != null }
                                            }
                                            LazyRow(
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.testTag("search_bar_app_color_row")
                                            ) {
                                                items(searchIconSwatches) { (name, hex) ->
                                                    val selected = preferences.searchBarAppIconColorHex == hex
                                                    val swatchColor = hex?.let { Color(it) } ?: MaterialTheme.colorScheme.primary
                                                    Column(
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .clickable { viewModel.setSearchBarAppIconColorHex(hex) }
                                                            .padding(4.dp)
                                                            .testTag("search_bar_app_color_${name.lowercase()}")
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
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))
                                        ToggleRow(
                                            title = "Search Bar Labels",
                                            subtitle = "Show prompt text inside the persistent search bar",
                                            checked = preferences.showSearchBarLabels,
                                            onCheckedChange = viewModel::setShowSearchBarLabels,
                                            modifier = Modifier.testTag("show_search_bar_labels_toggle")
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "home_search_bar_position") {
                            Surface(
                                shape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                tonalElevation = 1.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(
                                        start = 18.dp,
                                        end = 18.dp,
                                        top = if (preferences.persistentSearchBarEnabled) 10.dp else 0.dp,
                                        bottom = if (preferences.persistentSearchBarEnabled) 18.dp else 14.dp
                                    )
                                ) {
                                    if (preferences.persistentSearchBarEnabled) {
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
                                    }
                                }
                            }
                        }

                        // Icons section (moved from Appearance tab to Home tab)
                        item {
                            Surface(
                                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                tonalElevation = 1.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_icons_section")
                            ) {
                                Column(
                                    modifier = Modifier.padding(
                                        start = 18.dp,
                                        end = 18.dp,
                                        top = 18.dp,
                                        bottom = 12.dp
                                    )
                                ) {
                                    Text(
                                        text = "Icons",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Icon pack styling, sizing, badges, and Home labels",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    val activePackName = remember(preferences.externalIconPackPackage, externalIconPacks) {
                                        val pkg = preferences.externalIconPackPackage
                                        if (pkg == null) {
                                            "System Icons"
                                        } else {
                                            externalIconPacks.firstOrNull { it.packageName == pkg }?.label ?: "Custom Pack"
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        SettingGroupLabel("Icon Pack")
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ) {
                                            Text(
                                                text = if (externalIconPacks.isNotEmpty()) {
                                                    "$activePackName · ${externalIconPacks.size + 1}"
                                                } else {
                                                    activePackName
                                                },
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
                                            val systemSelected = preferences.externalIconPackPackage == null
                                            LazyRow(
                                                contentPadding = PaddingValues(horizontal = 8.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("detected_icon_packs_list")
                                            ) {
                                                item(key = "icon_pack_system") {
                                                    CompactIconPackTile(
                                                        label = "System",
                                                        selected = systemSelected,
                                                        iconBitmap = null,
                                                        onClick = { viewModel.setIconPackStyle(IconPackStyle.SYSTEM) },
                                                        modifier = Modifier.testTag("icon_pack_chip_system")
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
                                                    text = "Install icon packs from the Play Store to switch packs here.",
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

                                    HorizontalDivider(
                                        modifier = Modifier.padding(top = 12.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                    )
                                }
                            }
                        }

                        item {
                            Surface(
                                shape = RoundedCornerShape(0.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                tonalElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(
                                        start = 18.dp,
                                        end = 18.dp,
                                        top = 6.dp,
                                        bottom = 6.dp
                                    )
                                ) {
                                    ToggleRow(
                                        title = "Show Labels on Home",
                                        subtitle = "Hide for a pure icon canvas",
                                        checked = preferences.showAppLabelsHome,
                                        onCheckedChange = viewModel::setShowAppLabelsHome,
                                        modifier = Modifier.testTag("show_home_labels_toggle")
                                    )
                                    HorizontalDivider(
                                        modifier = Modifier.padding(top = 8.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                    )
                                }
                            }
                        }



                        item {
                            Surface(
                                shape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                tonalElevation = 1.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                                    .testTag("settings_notification_badges_section")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .animateContentSize(animationSpec = tween(220))
                                        .padding(
                                            start = 18.dp,
                                            end = 18.dp,
                                            top = 6.dp,
                                            bottom = 18.dp
                                        )
                                ) {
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

                        item(key = "home_text_settings_section") {
                            Box(modifier = Modifier.testTag("home_text_settings_section")) {
                                SettingsSectionCard(
                                    title = "Text & Font",
                                    subtitle = "Font style, size, weight, shadow, and color for Home labels"
                                ) {
                                    LabelTextSettingsControls(
                                        fontPreset = preferences.iconLabelFontPreset,
                                        onSelectFontPreset = viewModel::setIconLabelFontPreset,
                                        sizeSp = preferences.iconLabelSizeSp,
                                        onSelectSizeSp = viewModel::setIconLabelSizeSp,
                                        bold = preferences.iconLabelBold,
                                        onSelectBold = viewModel::setIconLabelBold,
                                        shadowEnabled = preferences.iconLabelShadowEnabled,
                                        onSelectShadowEnabled = viewModel::setIconLabelShadowEnabled,
                                        highContrast = preferences.iconLabelHighContrast,
                                        onSelectHighContrast = viewModel::setIconLabelHighContrast,
                                        colorHex = preferences.iconLabelColorHex,
                                        onSelectColorHex = viewModel::setIconLabelColorHex,
                                        tagPrefix = "icon_text",
                                        showThemeOption = true,
                                        useTheme = preferences.iconLabelUseTheme,
                                        onSelectTheme = { viewModel.setIconLabelUseTheme(true) }
                                    )
                                }
                            }
                        }
                    }

                    SettingsTab.APPEARANCE -> {

                        item(key = "appearance_theme_top") {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                tonalElevation = 1.dp,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                                    .testTag("settings_theme_section")
                            ) {
                                Column(
                                    modifier = Modifier.padding(
                                        start = 18.dp,
                                        end = 18.dp,
                                        top = 18.dp,
                                        bottom = 18.dp
                                    )
                                ) {
                                    Text(
                                        text = "Theme",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Mode, dynamic color, and accent palette",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))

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

                                    Spacer(modifier = Modifier.height(8.dp))
                                    SettingGroupLabel("Accent Palette")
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

                                    Spacer(modifier = Modifier.height(14.dp))
                                    Column(modifier = Modifier.testTag("appearance_nav_dots_section")) {
                                        SettingGroupLabel("Page Dots")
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
                        }

                        item(key = "appearance_home_sync_section") {
                            Surface(
                                shape = if (preferences.appearanceHomeSyncEnabled) {
                                    RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
                                } else {
                                    RoundedCornerShape(22.dp)
                                },
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                tonalElevation = 1.dp,
                                border = if (preferences.appearanceHomeSyncEnabled) {
                                    null
                                } else {
                                    BorderStroke(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = if (preferences.appearanceHomeSyncEnabled) 0.dp else 16.dp)
                                    .testTag("appearance_home_sync_section")
                            ) {
                                Column(
                                    modifier = Modifier.padding(
                                        start = 18.dp,
                                        end = 18.dp,
                                        top = 18.dp,
                                        bottom = if (preferences.appearanceHomeSyncEnabled) 12.dp else 18.dp
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                viewModel.setAppearanceHomeSyncEnabled(!preferences.appearanceHomeSyncEnabled)
                                            }
                                            .padding(vertical = 2.dp)
                                            .testTag("appearance_home_sync_toggle"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 14.dp)) {
                                            Text(
                                                text = "Synchronize",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "Apply Background settings and Text & Font to All widgets, Persistent Search Bar, Dock, and Drawer",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                                                lineHeight = 18.sp
                                            )
                                        }
                                        Switch(
                                            checked = preferences.appearanceHomeSyncEnabled,
                                            onCheckedChange = viewModel::setAppearanceHomeSyncEnabled
                                        )
                                    }
                                    if (!preferences.appearanceHomeSyncEnabled) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "Edit Home Screen and App Drawer by touching and holding.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.testTag("appearance_home_sync_disabled_note")
                                        )
                                    } else {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(top = 12.dp),
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                        )
                                    }
                                }
                            }
                        }

                        if (preferences.appearanceHomeSyncEnabled) {
                            item(key = "appearance_synced_backgrounds") {
                                val syncedIsClear = !preferences.dockBackgroundEnabled && !preferences.dockShowBorder
                                val syncedIsOutline = preferences.dockShowBorder &&
                                    (!preferences.dockBackgroundEnabled ||
                                        (preferences.dockBackgroundOpacity <= 0.01f && preferences.dockBackgroundBlurDp <= 0.5f))
                                val syncedIsSolid = !syncedIsOutline &&
                                    preferences.dockBackgroundEnabled &&
                                    preferences.dockBackgroundBlurDp <= 0.5f
                                val syncedIsFrosted = !syncedIsOutline &&
                                    preferences.dockBackgroundEnabled &&
                                    preferences.dockBackgroundBlurDp > 0.5f
                                val syncedHasAnySurface = preferences.dockBackgroundEnabled || syncedIsOutline

                                Box(modifier = Modifier.testTag("appearance_synced_backgrounds_section")) {
                                    Surface(
                                        shape = RoundedCornerShape(0.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                        tonalElevation = 1.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(
                                                start = 18.dp,
                                                end = 18.dp,
                                                top = 4.dp,
                                                bottom = 14.dp
                                            )
                                        ) {
                                            SettingGroupLabel("Backgrounds")
                                            Spacer(modifier = Modifier.height(4.dp))
                                            SettingGroupLabel("Background Preset")
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.testTag("synced_bg_preset_row")
                                            ) {
                                                FilterChip(
                                                    selected = syncedIsFrosted,
                                                    onClick = {
                                                        viewModel.applySyncedDesignPreset(
                                                            backgroundEnabled = true,
                                                            opacity = 0.34f,
                                                            blurDp = 10f,
                                                            cornerRadiusDp = 22,
                                                            showBorder = true
                                                        )
                                                    },
                                                    label = { Text("Frosted") },
                                                    modifier = Modifier.testTag("synced_bg_preset_frosted")
                                                )
                                                FilterChip(
                                                    selected = syncedIsSolid,
                                                    onClick = {
                                                        viewModel.applySyncedDesignPreset(
                                                            backgroundEnabled = true,
                                                            opacity = 1.0f,
                                                            blurDp = 0f,
                                                            cornerRadiusDp = 18,
                                                            showBorder = true,
                                                            colorHex = 0xFFF4F1EAL,
                                                            updateColor = true
                                                        )
                                                    },
                                                    label = { Text("Solid") },
                                                    modifier = Modifier.testTag("synced_bg_preset_solid")
                                                )
                                                FilterChip(
                                                    selected = syncedIsOutline,
                                                    onClick = {
                                                        viewModel.applySyncedDesignPreset(
                                                            backgroundEnabled = true,
                                                            opacity = 0f,
                                                            blurDp = 0f,
                                                            cornerRadiusDp = 22,
                                                            showBorder = true
                                                        )
                                                    },
                                                    label = { Text("Outline") },
                                                    modifier = Modifier.testTag("synced_bg_preset_outline")
                                                )
                                                FilterChip(
                                                    selected = syncedIsClear,
                                                    onClick = {
                                                        viewModel.applySyncedDesignPreset(
                                                            backgroundEnabled = false,
                                                            opacity = 0f,
                                                            blurDp = 0f,
                                                            cornerRadiusDp = preferences.dockCornerRadiusDp,
                                                            showBorder = false
                                                        )
                                                    },
                                                    label = { Text("Clear") },
                                                    modifier = Modifier.testTag("synced_bg_preset_clear")
                                                )
                                            }

                                            if (syncedHasAnySurface) {

                                                if (!syncedIsOutline) {
                                                    Spacer(modifier = Modifier.height(12.dp))
                                                    SettingGroupLabel("Background Color")
                                                    LazyRow(
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                        modifier = Modifier.testTag("synced_bg_color_row")
                                                    ) {
                                                        items(DockColorSwatches) { (name, hex) ->
                                                            val displayName = if (hex == null) "Clear" else name
                                                            val selected = preferences.dockBackgroundColorHex == hex
                                                            val swatchColor = hex?.let { Color(it) } ?: MaterialTheme.colorScheme.surface
                                                            Column(
                                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                                modifier = Modifier
                                                                    .clip(RoundedCornerShape(12.dp))
                                                                    .clickable { viewModel.setSyncedBackgroundColorHex(hex) }
                                                                    .padding(4.dp)
                                                                    .testTag("synced_bg_color_${name.lowercase()}")
                                                            ) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(34.dp)
                                                                        .clip(CircleShape)
                                                                        .background(swatchColor)
                                                                        .border(
                                                                            width = if (selected) 2.5.dp else 1.dp,
                                                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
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
                                                        valueText = "${(preferences.dockBackgroundOpacity * 100).roundToInt()}%"
                                                    )
                                                    Slider(
                                                        value = preferences.dockBackgroundOpacity,
                                                        onValueChange = viewModel::setSyncedBackgroundOpacity,
                                                        valueRange = 0f..1f,
                                                        modifier = Modifier.testTag("synced_bg_opacity_slider")
                                                    )
                                                    if (syncedIsFrosted) {
                                                        Spacer(modifier = Modifier.height(6.dp))
                                                        SettingsSliderHeader(
                                                            label = "Frosted Blur",
                                                            valueText = "${preferences.dockBackgroundBlurDp.roundToInt()} dp"
                                                        )
                                                        Slider(
                                                            value = preferences.dockBackgroundBlurDp.coerceIn(1f, 24f),
                                                            onValueChange = { viewModel.setSyncedBackgroundBlurDp(it.coerceIn(1f, 24f)) },
                                                            valueRange = 1f..24f,
                                                            modifier = Modifier.testTag("synced_bg_blur_slider")
                                                        )
                                                    }
                                                }

                                                Spacer(modifier = Modifier.height(6.dp))
                                                SettingsSliderHeader(
                                                    label = "Corner Radius",
                                                    valueText = "${preferences.dockCornerRadiusDp} dp"
                                                )
                                                Slider(
                                                    value = preferences.dockCornerRadiusDp.toFloat(),
                                                    onValueChange = { viewModel.setSyncedCornerRadiusDp(it.roundToInt().coerceIn(0, 36)) },
                                                    valueRange = 0f..36f,
                                                    modifier = Modifier.testTag("synced_bg_corner_radius_slider")
                                                )

                                                val borderSwatches = remember {
                                                    listOf(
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

                                                if (!syncedIsOutline) {
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                    ToggleRow(
                                                        title = "Border",
                                                        subtitle = "Draw a crisp outline around synced surfaces",
                                                        checked = preferences.dockShowBorder,
                                                        onCheckedChange = viewModel::setSyncedShowBorder,
                                                        modifier = Modifier.testTag("synced_bg_border_toggle")
                                                    )
                                                }

                                                if (syncedIsOutline || preferences.dockShowBorder) {
                                                    Spacer(modifier = Modifier.height(8.dp))
                                                    SettingGroupLabel("Border Color")
                                                    LazyRow(
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.testTag("synced_bg_border_color_row")
                                                    ) {
                                                        items(borderSwatches) { (name, hex) ->
                                                            val isSameAsFill = syncedIsSolid && preferences.dockBackgroundColorHex == hex
                                                            val selected = preferences.dockBorderColorHex == hex && !isSameAsFill
                                                            val swatchColor = Color(hex)
                                                            Box(
                                                                contentAlignment = Alignment.Center,
                                                                modifier = Modifier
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
                                                                        viewModel.setSyncedBorderColorHex(hex)
                                                                    }
                                                                    .testTag("synced_bg_border_color_${name.lowercase()}")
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
                                                        valueText = "${String.format(java.util.Locale.US, "%.1f", preferences.dockBorderWidthDp)} dp"
                                                    )
                                                    Slider(
                                                        value = preferences.dockBorderWidthDp.coerceIn(0.5f, 5f),
                                                        onValueChange = viewModel::setSyncedBorderWidthDp,
                                                        valueRange = 0.5f..5f,
                                                        modifier = Modifier.testTag("synced_bg_border_width_slider")
                                                    )
                                                }

                                                Spacer(modifier = Modifier.height(4.dp))
                                                TextButton(
                                                    onClick = viewModel::resetSyncedStyle,
                                                    modifier = Modifier.testTag("synced_bg_reset_button")
                                                ) {
                                                    Text("Reset Style")
                                                }
                                            }
                                            HorizontalDivider(
                                                modifier = Modifier.padding(top = 12.dp),
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                            )
                                        }
                                    }
                                }
                            }

                            item(key = "appearance_theme_text_font") {
                                Surface(
                                    shape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    tonalElevation = 1.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 16.dp)
                                        .testTag("appearance_text_font_section")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(
                                            start = 18.dp,
                                            end = 18.dp,
                                            top = 4.dp,
                                            bottom = 18.dp
                                        )
                                    ) {
                                        SettingGroupLabel("Text & Font")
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
                                            tagPrefix = "theme_text",
                                            showHideTextOption = true,
                                            hideTextSelected = preferences.themeHideText,
                                            onSelectHideText = { viewModel.setThemeHideText(true) },
                                            showFontLabel = false
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Box(modifier = Modifier.testTag("settings_wallpaper_section")) {
                                SettingsSectionCard(
                                    title = "Wallpaper",
                                    subtitle = "Pick a built-in backdrop, personal photo, or live system wallpaper"
                                ) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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

                                    Spacer(modifier = Modifier.height(10.dp))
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
                    }

                    SettingsTab.APP_DRAWER -> {
                        item {
                            SettingsSectionCard(
                                title = "Drawer Layout",
                                subtitle = "Choose how apps are browsed and scrolled"
                            ) {
                                SettingGroupLabel("App Drawer Layout")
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
                                    Spacer(modifier = Modifier.height(12.dp))
                                    SettingGroupLabel("Page Direction")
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

                                    Spacer(modifier = Modifier.height(12.dp))
                                    SettingGroupLabel("Drawer Grid Columns")
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        DRAWER_COLUMN_OPTIONS.forEach { cols ->
                                            FilterChip(
                                                selected = preferences.drawerGridColumns == cols,
                                                onClick = { viewModel.setDrawerGridColumns(cols) },
                                                label = { Text("$cols Columns") },
                                                modifier = Modifier.testTag("drawer_grid_cols_$cols")
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                ToggleRow(
                                    title = "Search Bar at Bottom",
                                    subtitle = "Easier one-handed reach in app drawer",
                                    checked = preferences.drawerSearchAtBottom,
                                    onCheckedChange = viewModel::setDrawerSearchAtBottom,
                                    modifier = Modifier.testTag("drawer_search_bottom_toggle")
                                )
                            }
                        }

                        item {
                            val isMinimalList = preferences.drawerLayoutMode == DrawerLayoutMode.MINIMAL_LIST
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                tonalElevation = 1.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                                    .testTag("drawer_text_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(
                                        start = 18.dp,
                                        end = 18.dp,
                                        top = 18.dp,
                                        bottom = 18.dp
                                    )
                                ) {
                                    Text(
                                        text = "Drawer Icons",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Icon size and label visibility",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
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
                                    Spacer(modifier = Modifier.height(6.dp))
                                    ToggleRow(
                                        title = "Show Labels in Grid Drawer",
                                        subtitle = if (isMinimalList) {
                                            "Always enabled in Minimal List vertical view"
                                        } else {
                                            "Display app names below icons in grid view"
                                        },
                                        checked = if (isMinimalList) true else preferences.showAppLabelsDrawer,
                                        enabled = !isMinimalList,
                                        onCheckedChange = viewModel::setShowAppLabelsDrawer,
                                        modifier = Modifier.testTag("show_drawer_labels_toggle")
                                    )
                                }
                            }
                        }

                        item(key = "drawer_text_settings_section") {
                            Box(modifier = Modifier.testTag("drawer_text_settings_section")) {
                                SettingsSectionCard(
                                    title = "Text & Font",
                                    subtitle = "Font style, size, weight, shadow, and color for App Drawer labels"
                                ) {
                                    LabelTextSettingsControls(
                                        fontPreset = preferences.drawerLabelFontPreset,
                                        onSelectFontPreset = viewModel::setDrawerLabelFontPreset,
                                        sizeSp = preferences.drawerLabelSizeSp,
                                        onSelectSizeSp = viewModel::setDrawerLabelSizeSp,
                                        bold = preferences.drawerLabelBold,
                                        onSelectBold = viewModel::setDrawerLabelBold,
                                        shadowEnabled = preferences.drawerLabelShadowEnabled,
                                        onSelectShadowEnabled = viewModel::setDrawerLabelShadowEnabled,
                                        highContrast = preferences.drawerLabelHighContrast,
                                        onSelectHighContrast = viewModel::setDrawerLabelHighContrast,
                                        colorHex = preferences.drawerLabelColorHex,
                                        onSelectColorHex = viewModel::setDrawerLabelColorHex,
                                        tagPrefix = "drawer_text",
                                        showThemeOption = true,
                                        useTheme = preferences.drawerLabelUseTheme,
                                        onSelectTheme = { viewModel.setDrawerLabelUseTheme(true) }
                                    )
                                }
                            }
                        }

                        item(key = "drawer_folder_style_header") {
                            Surface(
                                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                tonalElevation = 1.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("drawer_folder_style_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(
                                        start = 18.dp,
                                        end = 18.dp,
                                        top = 18.dp,
                                        bottom = 6.dp
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 10.dp)
                                        ) {
                                            Text(
                                                text = "Category & Search Bar",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "Presets, color tint, size, roundness, and backdrop",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                                                modifier = Modifier.padding(top = 2.dp)
                                            )
                                        }
                                        FilterChip(
                                            selected = preferences.drawerCategorySearchSyncEnabled,
                                            onClick = {
                                                viewModel.setDrawerCategorySearchSyncEnabled(!preferences.drawerCategorySearchSyncEnabled)
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = if (preferences.drawerCategorySearchSyncEnabled) {
                                                        Icons.Outlined.Check
                                                    } else {
                                                        Icons.Outlined.Sync
                                                    },
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = { Text("Sync") },
                                            modifier = Modifier.testTag("drawer_category_search_sync_button")
                                        )
                                    }

                                    if (preferences.drawerCategorySearchSyncEnabled) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = "Synced with Dock & Persistent Search Bar settings in Appearance.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.testTag("drawer_category_search_sync_note")
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Change Sync Settings in the Appearance Tab.",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    selectedTab = SettingsTab.APPEARANCE
                                                }
                                                .padding(vertical = 4.dp)
                                                .testTag("drawer_category_search_appearance_link")
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.height(14.dp))

                                        val folderOutline = !preferences.drawerFolderBackgroundEnabled &&
                                            preferences.drawerFolderShowBorder
                                        val folderSolid = preferences.drawerFolderBackgroundEnabled &&
                                            preferences.drawerFolderBackgroundBlurDp <= 0.5f
                                        val folderFrosted = preferences.drawerFolderBackgroundEnabled &&
                                            preferences.drawerFolderBackgroundBlurDp > 0.5f

                                        SettingGroupLabel("Background Preset")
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
                                        }

                                        // Outline preset: Border Width at the top directly under Outline preset
                                        if (folderOutline) {
                                            Spacer(modifier = Modifier.height(12.dp))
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

                                        Spacer(modifier = Modifier.height(12.dp))
                                        SettingGroupLabel("Color")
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
                                    }
                                }
                            }
                        }

                        if (!preferences.drawerCategorySearchSyncEnabled) {
                            item(key = "drawer_folder_style_sliders") {
                                val folderSolidMiddle = preferences.drawerFolderBackgroundEnabled &&
                                    preferences.drawerFolderBackgroundBlurDp <= 0.5f
                                val folderFrostedMiddle = preferences.drawerFolderBackgroundEnabled &&
                                    preferences.drawerFolderBackgroundBlurDp > 0.5f
                                Surface(
                                    shape = RoundedCornerShape(0.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    tonalElevation = 1.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(
                                            start = 18.dp,
                                            end = 18.dp,
                                            top = 6.dp,
                                            bottom = 4.dp
                                        )
                                    ) {
                                        // Preset-specific background sliders:
                                        // Frosted -> Opacity + Blur | Solid -> Opacity only | Outline -> neither
                                        if (folderFrostedMiddle || folderSolidMiddle) {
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

                                        if (folderFrostedMiddle) {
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
                                    }
                                }
                            }
                        }

                        item(key = "drawer_folder_style_border") {
                            Surface(
                                shape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                tonalElevation = 1.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(
                                        start = 18.dp,
                                        end = 18.dp,
                                        top = 6.dp,
                                        bottom = 14.dp
                                    )
                                ) {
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

                                    if (!preferences.drawerCategorySearchSyncEnabled) {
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

                                        val folderOutlineBottom = !preferences.drawerFolderBackgroundEnabled &&
                                            preferences.drawerFolderShowBorder
                                        val folderSolidBottom = preferences.drawerFolderBackgroundEnabled &&
                                            preferences.drawerFolderBackgroundBlurDp <= 0.5f

                                        // Border, Border Color, and Border Width after Roundness (Frosted & Solid only)
                                        if (!folderOutlineBottom) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            ToggleRow(
                                                title = "Border",
                                                subtitle = "Draw a crisp outline around tiles",
                                                checked = preferences.drawerFolderShowBorder,
                                                onCheckedChange = { viewModel.setDrawerFolderShowBorder(it, syncDrawerSearchBar = true) },
                                                modifier = Modifier.testTag("settings_folder_border_toggle")
                                            )
                                            if (preferences.drawerFolderShowBorder) {
                                                Spacer(modifier = Modifier.height(8.dp))
                                                SettingGroupLabel("Border Color")
                                                val borderSwatches = remember {
                                                    listOf(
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
                                                        val isSameAsFill = folderSolidBottom && preferences.drawerFolderColorHex == hex
                                                        val selected = preferences.drawerFolderBorderColorHex == hex && !isSameAsFill
                                                        val swatchColor = Color(hex)
                                                        Box(
                                                            contentAlignment = Alignment.Center,
                                                            modifier = Modifier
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
                        }

                        item(key = "drawer_bg_header") {
                            Surface(
                                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                tonalElevation = 1.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("drawer_background_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(
                                        start = 18.dp,
                                        end = 18.dp,
                                        top = 18.dp,
                                        bottom = 4.dp
                                    )
                                ) {
                                    Text(
                                        text = "Drawer Background",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Presets, tint, transparency, and blur behind your app list",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))

                                    val drawerClear = !preferences.drawerBackgroundEnabled
                                    val drawerSolid = preferences.drawerBackgroundEnabled &&
                                        preferences.drawerBackgroundBlurDp <= 0.5f
                                    val drawerFrosted = preferences.drawerBackgroundEnabled &&
                                        preferences.drawerBackgroundBlurDp > 0.5f

                                    SettingGroupLabel("Background Preset")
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
                                                    showBorder = false
                                                )
                                            },
                                            label = { Text("Clear") },
                                            modifier = Modifier.testTag("drawer_bg_preset_clear")
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "drawer_bg_controls") {
                            val drawerSolid = preferences.drawerBackgroundEnabled &&
                                preferences.drawerBackgroundBlurDp <= 0.5f
                            val drawerFrosted = preferences.drawerBackgroundEnabled &&
                                preferences.drawerBackgroundBlurDp > 0.5f
                            val showDrawerControls = drawerFrosted || drawerSolid
                            Surface(
                                shape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                tonalElevation = 1.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(
                                        start = 18.dp,
                                        end = 18.dp,
                                        top = if (showDrawerControls) 10.dp else 0.dp,
                                        bottom = 18.dp
                                    )
                                ) {
                                    if (showDrawerControls) {
                                        SettingGroupLabel("Background Color")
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

                        // Category Folder Background (opened category overlay)
                        item(key = "drawer_category_bg_header") {
                            val catUseWallpaper = preferences.drawerCategoryBgUseWallpaper
                            val catEnabled = preferences.drawerCategoryBgEnabled
                            val catOpacity = preferences.drawerCategoryBgOpacity
                            val catBlur = preferences.drawerCategoryBgBlurDp
                            val catClear = !catUseWallpaper && (!catEnabled || catOpacity <= 0.01f)
                            val catSolid = !catUseWallpaper && catEnabled && catOpacity > 0.01f && catBlur <= 0.5f
                            val catFrosted = !catUseWallpaper && catEnabled && catOpacity > 0.01f && catBlur > 0.5f

                            Surface(
                                shape = RoundedCornerShape(
                                    topStart = 22.dp,
                                    topEnd = 22.dp,
                                    bottomStart = 0.dp,
                                    bottomEnd = 0.dp
                                ),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                tonalElevation = 1.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("drawer_category_bg_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(
                                        start = 18.dp,
                                        end = 18.dp,
                                        top = 18.dp,
                                        bottom = 6.dp
                                    )
                                ) {
                                    Text(
                                        text = "Category Folder Background",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Backdrop behind apps when a category folder is opened",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))

                                    SettingGroupLabel("Background Preset")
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
                                }
                            }
                        }

                        if (preferences.drawerCategoryBgEnabled || preferences.drawerCategoryBgUseWallpaper) {
                            item(key = "drawer_category_bg_color") {
                                Surface(
                                    shape = RoundedCornerShape(0.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    tonalElevation = 1.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(
                                            start = 18.dp,
                                            end = 18.dp,
                                            top = 6.dp,
                                            bottom = 4.dp
                                        )
                                    ) {
                                        SettingGroupLabel(
                                            if (preferences.drawerCategoryBgUseWallpaper) {
                                                "Tint Overlay"
                                            } else {
                                                "Background Color"
                                            }
                                        )
                                        SurfaceColorSwatchRow(
                                            selectedHex = preferences.drawerCategoryBgColorHex,
                                            defaultSwatchColor = MaterialTheme.colorScheme.surface,
                                            rowTag = "drawer_category_bg_color_row",
                                            itemTagPrefix = "drawer_category_bg_color",
                                            onSelectHex = viewModel::setDrawerCategoryBgColorHex
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "drawer_category_bg_sliders_and_reset") {
                            val catUseWallpaper = preferences.drawerCategoryBgUseWallpaper
                            val catEnabled = preferences.drawerCategoryBgEnabled
                            val catOpacity = preferences.drawerCategoryBgOpacity
                            val catBlur = preferences.drawerCategoryBgBlurDp
                            val catClear = !catUseWallpaper && (!catEnabled || catOpacity <= 0.01f)
                            val showBlurSlider = !catClear && (catBlur > 0.5f || catUseWallpaper)

                            Surface(
                                shape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                tonalElevation = 1.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(
                                        start = 18.dp,
                                        end = 18.dp,
                                        top = 6.dp,
                                        bottom = 14.dp
                                    )
                                ) {
                                    if (!catClear) {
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

                        item {
                            SettingsSectionCard(
                                title = "Visibility",
                                subtitle = "Manage apps hidden from the App Drawer"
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

                    SettingsTab.GESTURES -> {
                        item {
                            SettingsSectionCard(
                                title = "Home Gestures",
                                subtitle = "Assign quick shortcuts, system controls, or apps to swipes and taps"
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

                        item {
                            SettingsSectionCard(
                                title = "Launcher Setup",
                                subtitle = "Set Still as your default Home app or restore factory settings"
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
                    }
                    else -> {}
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LabelTextSettingsControls(
    fontPreset: TypographyPreset,
    onSelectFontPreset: (TypographyPreset) -> Unit,
    sizeSp: Int,
    onSelectSizeSp: (Int) -> Unit,
    bold: Boolean,
    onSelectBold: (Boolean) -> Unit,
    shadowEnabled: Boolean,
    onSelectShadowEnabled: (Boolean) -> Unit,
    highContrast: Boolean,
    onSelectHighContrast: (Boolean) -> Unit,
    colorHex: Long?,
    onSelectColorHex: (Long?) -> Unit,
    tagPrefix: String,
    showThemeOption: Boolean = false,
    useTheme: Boolean = false,
    onSelectTheme: (() -> Unit)? = null,
    showHideTextOption: Boolean = false,
    hideTextSelected: Boolean = false,
    onSelectHideText: (() -> Unit)? = null,
    showFontLabel: Boolean = true
) {
    if (showFontLabel) {
        SettingGroupLabel("Font")
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.testTag("${tagPrefix}_font_row")
    ) {
        if (showThemeOption) {
            FilterChip(
                selected = useTheme && !hideTextSelected,
                onClick = { onSelectTheme?.invoke() },
                label = { Text("Sync") },
                modifier = Modifier.testTag("${tagPrefix}_font_sync")
            )
        }
        TypographyPreset.entries.forEach { preset ->
            FilterChip(
                selected = !useTheme && !hideTextSelected && fontPreset == preset,
                onClick = { onSelectFontPreset(preset) },
                label = { Text(preset.displayName) },
                modifier = Modifier.testTag("${tagPrefix}_font_${preset.name.lowercase()}")
            )
        }
        if (showHideTextOption) {
            FilterChip(
                selected = hideTextSelected,
                onClick = { onSelectHideText?.invoke() },
                label = { Text("Hide Text") },
                modifier = Modifier.testTag("${tagPrefix}_hide_text")
            )
        }
    }

    if (useTheme) {
        Text(
            text = "Following Appearance Synchronize Text & Font settings",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(top = 8.dp)
                .testTag("${tagPrefix}_using_theme_hint")
        )
    } else if (hideTextSelected) {
        Text(
            text = "App labels and search bar text are hidden",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(top = 8.dp)
                .testTag("${tagPrefix}_hide_text_hint")
        )
    } else {
        Spacer(modifier = Modifier.height(12.dp))
        SettingsSliderHeader(
            label = "Text Size",
            valueText = "$sizeSp sp"
        )
        Slider(
            value = sizeSp.toFloat(),
            onValueChange = { onSelectSizeSp(it.roundToInt()) },
            valueRange = 9f..16f,
            modifier = Modifier.testTag("${tagPrefix}_size_slider")
        )

        ToggleRow(
            title = "Bold Text",
            subtitle = "Use heavier lettering for app labels",
            checked = bold,
            onCheckedChange = onSelectBold,
            modifier = Modifier.testTag("${tagPrefix}_bold_toggle")
        )
        ToggleRow(
            title = "Text Shadow",
            subtitle = "Improve legibility over bright wallpapers and frosted glass",
            checked = shadowEnabled,
            onCheckedChange = onSelectShadowEnabled,
            modifier = Modifier.testTag("${tagPrefix}_shadow_toggle")
        )
        ToggleRow(
            title = "High Contrast Text",
            subtitle = "Add a crisp contrast backdrop behind labels",
            checked = highContrast,
            onCheckedChange = onSelectHighContrast,
            modifier = Modifier.testTag("${tagPrefix}_high_contrast_toggle")
        )

        Spacer(modifier = Modifier.height(8.dp))
        SettingGroupLabel("Text Color")
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.testTag("${tagPrefix}_color_row")
        ) {
            items(IconLabelColorSwatches) { (name, hex) ->
                val selected = colorHex == hex
                val swatchColor = hex?.let { Color(it) }
                    ?: MaterialTheme.colorScheme.onBackground
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectColorHex(hex) }
                        .padding(4.dp)
                        .testTag("${tagPrefix}_color_${name.lowercase()}")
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
}

@Composable
private fun GestureSettingRow(
    title: String,
    selectedActionLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = selectedActionLabel,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    subtitle: String? = null,
    minimized: Boolean = false,
    minimizedSubtitle: String? = null,
    minimizedBadge: String? = null,
    content: @Composable () -> Unit
) {
    val activeSubtitle = if (minimized && !minimizedSubtitle.isNullOrBlank()) minimizedSubtitle else subtitle
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (minimized) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = if (minimized) 0.dp else 1.dp,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (minimized) 0.35f else 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = if (minimized) 10.dp else 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(animationSpec = tween(220))
                .padding(horizontal = 18.dp, vertical = if (minimized) 14.dp else 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (minimized) {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                    if (!activeSubtitle.isNullOrBlank()) {
                        Text(
                            text = activeSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                }
                if (minimized && !minimizedBadge.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Text(
                            text = minimizedBadge,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            if (!minimized) {
                Spacer(modifier = Modifier.height(14.dp))
                content()
            }
        }
    }
}

@Composable
private fun SettingGroupLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun SettingsSliderHeader(
    label: String,
    valueText: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun SurfaceColorSwatchRow(
    selectedHex: Long?,
    defaultSwatchColor: Color,
    rowTag: String,
    itemTagPrefix: String,
    onSelectHex: (Long?) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.testTag(rowTag)
    ) {
        items(DockColorSwatches) { (name, hex) ->
            val selected = selectedHex == hex
            val swatchColor = hex?.let { Color(it) } ?: defaultSwatchColor
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectHex(hex) }
                    .padding(4.dp)
                    .testTag("${itemTagPrefix}_${name.lowercase()}")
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



private fun contrastingSwatchCheckTint(swatchColor: Color): Color {
    return if (swatchColor.luminance() > 0.5f) Color(0xFF1A1C19) else Color.White
}

@Composable
private fun SingleLineBackgroundToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.48f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                lineHeight = 18.sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled
        )
    }
}

@Composable
private fun WallpaperOptionTile(
    label: String,
    selected: Boolean,
    color: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(84.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(color)
                .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(12.dp)
                )
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CompactIconPackTile(
    label: String,
    selected: Boolean,
    iconBitmap: ImageBitmap?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        border = BorderStroke(
            width = if (selected) 1.75.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            }
        ),
        modifier = modifier
            .width(82.dp)
            .height(78.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 7.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (selected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            }
                        )
                ) {
                    if (iconBitmap != null) {
                        Image(
                            bitmap = iconBitmap,
                            contentDescription = label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(10.dp))
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Apps,
                            contentDescription = label,
                            tint = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (selected) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
    }
}