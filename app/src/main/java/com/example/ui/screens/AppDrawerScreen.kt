package com.example.ui.screens

import android.content.Intent
import android.graphics.drawable.Drawable
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.example.ui.theme.calculateAdaptiveLayoutMetrics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DrawerFolderItem
import com.example.model.DrawerLayoutMode
import com.example.model.DrawerScrollDirection
import com.example.model.LauncherAppInfo
import com.example.model.LauncherPreferences
import com.example.ui.components.AppLabelText
import com.example.ui.components.FrostedDrawerContainer
import com.example.ui.components.FrostedDrawerSearchBarContainer
import com.example.ui.components.LocalLaunchOriginRecorder
import com.example.ui.components.ThemedAppIcon
import com.example.ui.components.drawerContentColor
import com.example.ui.components.drawerLabelTextStyle
import com.example.ui.components.drawerSearchBarContentColor
import com.example.ui.components.resolveExternalIcon
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerScreen(
    apps: List<LauncherAppInfo>,
    preferences: LauncherPreferences,
    externalIconMap: Map<String, Drawable>,
    listState: LazyListState = rememberLazyListState(),
    gridState: LazyGridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState(),
    folderGridState: LazyGridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState(),
    savedHorizontalPage: Int = 0,
    onHorizontalPageChanged: (Int) -> Unit = {},
    activeFolderId: String? = null,
    onActiveFolderIdChange: ((String?) -> Unit)? = null,
    isDrawerBeingPulled: () -> Boolean,
    onDragDrawerDelta: (Float) -> Unit,
    onSettleDrawerAfterDrag: (Float) -> Unit,
    onLaunchApp: (LauncherAppInfo) -> Unit,
    onLongPressApp: (LauncherAppInfo, Offset) -> Unit,
    onStartAppDrag: (LauncherAppInfo, Offset) -> Unit,
    onUpdateAppDrag: (Offset) -> Unit,
    onEndAppDrag: (cancelled: Boolean) -> Unit,
    onStartCategoryDrag: ((DrawerCategoryFolder, Offset) -> Unit)? = null,
    onUpdateCategoryDrag: ((Offset) -> Unit)? = null,
    onEndCategoryDrag: ((cancelled: Boolean) -> Unit)? = null,
    isDraggingCategory: Boolean = false,
    onScrollAtTopChanged: (Boolean) -> Unit = {},
    onCreateDrawerFolder: (name: String, appKeys: List<String>, colorHex: Long?, seed: List<DrawerFolderItem>) -> Unit = { _, _, _, _ -> },
    onUpdateDrawerFolder: (folderId: String, name: String, appKeys: List<String>, colorHex: Long?, seed: List<DrawerFolderItem>) -> Unit = { _, _, _, _, _ -> },
    onRenameDrawerFolder: (folderId: String, newName: String, seed: List<DrawerFolderItem>) -> Unit = { _, _, _ -> },
    onDeleteDrawerFolder: (folderId: String, seed: List<DrawerFolderItem>) -> Unit = { _, _ -> },
    onResetDrawerFolders: () -> Unit = {},
    onCustomizeDrawerSearchBar: (bounds: Rect?) -> Unit = {},
    onSetFolderColor: (Long?) -> Unit = {},
    onSetFolderBackgroundEnabled: (Boolean) -> Unit = {},
    onSetFolderBackgroundOpacity: (Float) -> Unit = {},
    onSetFolderBackgroundBlurDp: (Float) -> Unit = {},
    onSetFolderSizeScale: (Float) -> Unit = {},
    onSetFolderCornerRadiusDp: (Int) -> Unit = {},
    onResetFolderStyle: () -> Unit = {},
    onCustomizeCategoryBackdrop: (DrawerCategoryFolder, Rect?) -> Unit = { _, _ -> },
    isExternalCustomizeOpen: Boolean = false,
    onOpenSettings: () -> Unit,
    onDismissHelpTip: (String) -> Unit = {},
    onTopExitZoneBottomChanged: (Float) -> Unit = {},
    isDraggingApp: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val folderScrollState = rememberScrollState()
    val isDrawerAtTop by remember(
        preferences.drawerLayoutMode,
        preferences.drawerScrollDirection,
        query
    ) {
        derivedStateOf {
            when {
                preferences.drawerLayoutMode == DrawerLayoutMode.CATEGORY_FOLDERS && query.isBlank() ->
                    folderScrollState.value == 0
                preferences.drawerLayoutMode == DrawerLayoutMode.CLEAN_GRID &&
                    preferences.drawerScrollDirection == DrawerScrollDirection.HORIZONTAL &&
                    query.isBlank() -> true
                preferences.drawerLayoutMode == DrawerLayoutMode.MINIMAL_LIST ->
                    listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
                else ->
                    gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
            }
        }
    }
    LaunchedEffect(isDrawerAtTop) {
        onScrollAtTopChanged(isDrawerAtTop)
    }
    var localActiveFolderId by remember { mutableStateOf<String?>(null) }
    val currentActiveFolderId = if (onActiveFolderIdChange != null) activeFolderId else localActiveFolderId
    fun updateActiveFolderId(nextId: String?) {
        if (onActiveFolderIdChange != null) {
            onActiveFolderIdChange(nextId)
        } else {
            localActiveFolderId = nextId
        }
    }
    var editingDrawerFolder by remember { mutableStateOf<DrawerCategoryFolder?>(null) }
    var creatingDrawerFolder by remember { mutableStateOf(false) }
    var creatingFolderSessionKey by remember { mutableIntStateOf(0) }
    var showCategoriesEditor by remember { mutableStateOf(false) }
    var showFolderStylePopup by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    val visibleApps = remember(apps, preferences.hiddenKeys, preferences.appOverrides, query) {
        val trimmed = query.trim().lowercase()
        apps.filter { app ->
            val rawKey = app.key.serialized()
            if (rawKey in preferences.hiddenKeys) return@filter false
            val displayLabel = preferences.appOverrides[rawKey]?.customLabel ?: app.label
            trimmed.isEmpty() || displayLabel.lowercase().contains(trimmed)
        }.sortedBy { app ->
            (preferences.appOverrides[app.key.serialized()]?.customLabel ?: app.label).lowercase()
        }
    }

    val letterIndexMap = remember(visibleApps, preferences.appOverrides) {
        buildMap<Char, Int> {
            visibleApps.forEachIndexed { idx, app ->
                val label = preferences.appOverrides[app.key.serialized()]?.customLabel ?: app.label
                val first = label.firstOrNull()?.uppercaseChar() ?: '#'
                val bucket = if (first in 'A'..'Z') first else '#'
                if (!containsKey(bucket)) put(bucket, idx)
            }
        }
    }

    fun openWebSearch(q: String) {
        val encoded = Uri.encode(q.trim())
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$encoded")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    val (resolvedFolders, autoFolderSeed) = remember(
        preferences.drawerLayoutMode,
        visibleApps,
        preferences.drawerFolders,
        preferences.drawerFoldersCustomized,
        preferences.drawerRecentCategoryHidden
    ) {
        if (preferences.drawerLayoutMode == DrawerLayoutMode.CATEGORY_FOLDERS) {
            resolveEffectiveDrawerFolders(visibleApps, preferences)
        } else {
            emptyList<DrawerCategoryFolder>() to emptyList()
        }
    }
    val openFolder = currentActiveFolderId?.let { id -> resolvedFolders.firstOrNull { it.id == id } }

    val catUseWallpaper = preferences.drawerCategoryBgUseWallpaper
    val catEnabled = preferences.drawerCategoryBgEnabled
    val catOpacity = preferences.drawerCategoryBgOpacity.coerceIn(0f, 1f)
    val catBlur = preferences.drawerCategoryBgBlurDp.coerceIn(0f, 24f)
    val isCategoryClear = !catUseWallpaper && (!catEnabled || catOpacity <= 0.01f)
    val isCategorySolid = !catUseWallpaper && catEnabled && catOpacity > 0.01f && catBlur <= 0.5f
    val hideDrawerBgBehindFolder = openFolder != null && !isDraggingApp && (isCategorySolid || isCategoryClear)
    val effectiveDrawerBgPreferences = if (hideDrawerBgBehindFolder) {
        preferences.copy(drawerBackgroundEnabled = false)
    } else {
        preferences
    }

    @Suppress("UNUSED_VARIABLE")
    val latestIsDrawerBeingPulled by rememberUpdatedState(isDrawerBeingPulled)
    @Suppress("UNUSED_VARIABLE")
    val latestOnDragDrawerDelta by rememberUpdatedState(onDragDrawerDelta)
    @Suppress("UNUSED_VARIABLE")
    val latestOnSettleDrawerAfterDrag by rememberUpdatedState(onSettleDrawerAfterDrag)
    val latestOnTopExitZoneBottomChanged by rememberUpdatedState(onTopExitZoneBottomChanged)
    val latestBlockUnderlyingDrawer by rememberUpdatedState(openFolder != null && !isDraggingApp)
    var drawerRootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    FrostedDrawerContainer(
        preferences = effectiveDrawerBgPreferences,
        shape = RoundedCornerShape(0.dp),
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                if (coords.isAttached) {
                    drawerRootCoords = coords
                }
            }
            .testTag("app_drawer_root")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { /* Absorb taps on empty background without merging child semantics or stealing drags */ }
                }
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            val adaptive = remember(maxWidth, maxHeight) {
                calculateAdaptiveLayoutMetrics(maxWidth, maxHeight)
            }
            val isGridMode = preferences.drawerLayoutMode == DrawerLayoutMode.CLEAN_GRID
            val drawerPadDp = preferences.drawerPaddingDp.coerceIn(0, 32).dp
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = adaptive.drawerContentMaxWidth)
                    .padding(horizontal = if (adaptive.isTablet) drawerPadDp + 8.dp else drawerPadDp)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (latestBlockUnderlyingDrawer) {
                                    event.changes.forEach { it.consume() }
                                }
                                if (event.changes.none { it.pressed }) break
                            }
                        }
                    }
                    .graphicsLayer {
                        val hideBehindFullscreen = openFolder != null &&
                            !isDraggingApp &&
                            preferences.homeFolderOpenStyle != com.example.model.HomeFolderOpenStyle.WINDOW_POPUP
                        alpha = if (hideBehindFullscreen) 0f else 1f
                    }
            ) {
                // Minimal top swipe-to-exit handle (App Drawer exits on swipe down from top zone or body-at-top)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .onGloballyPositioned { coords ->
                            val root = drawerRootCoords?.takeIf { it.isAttached }
                            if (coords.isAttached && root != null && preferences.drawerSearchAtBottom) {
                                val restingBottom = root.localPositionOf(coords, Offset.Zero).y + coords.size.height
                                latestOnTopExitZoneBottomChanged(restingBottom)
                            }
                        }
                        .padding(top = 6.dp, bottom = 2.dp)
                        .testTag("drawer_top_pull_handle")
                ) {
                    Box(
                        modifier = Modifier
                            .width(if (adaptive.isTablet) 44.dp else 36.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(drawerContentColor(preferences).copy(alpha = 0.36f))
                    )
                }

                val searchBar = @Composable {
                    val searchShape = RoundedCornerShape(preferences.drawerSearchBarCornerRadiusDp.coerceIn(0, 36).dp)
                    val searchContentTint = drawerSearchBarContentColor(preferences)
                    val searchBarHaptic = LocalHapticFeedback.current
                    val latestHomeLayoutLocked by rememberUpdatedState(preferences.homeLayoutLocked)
                    val latestOnCustomizeDrawerSearchBar by rememberUpdatedState(onCustomizeDrawerSearchBar)
                    var drawerSearchBounds by remember { mutableStateOf<Rect?>(null) }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { coords ->
                                val root = drawerRootCoords?.takeIf { it.isAttached }
                                if (coords.isAttached && root != null && !preferences.drawerSearchAtBottom) {
                                    val restingBottom = root.localPositionOf(coords, Offset.Zero).y + coords.size.height
                                    latestOnTopExitZoneBottomChanged(restingBottom)
                                }
                            }
                    ) {
                        FrostedDrawerSearchBarContainer(
                            preferences = preferences,
                            shape = searchShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = adaptive.drawerSearchBarMaxWidth)
                                .padding(vertical = if (adaptive.isTablet) 6.dp else 4.dp)
                                .onGloballyPositioned { coords ->
                                    if (coords.isAttached) {
                                        drawerSearchBounds = coords.boundsInRoot()
                                    }
                                }
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(
                                            requireUnconsumed = false,
                                            pass = PointerEventPass.Initial
                                        )
                                        if (latestHomeLayoutLocked) return@awaitEachGesture
                                        val slop = viewConfiguration.touchSlop
                                        val longPressResult = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                                            while (true) {
                                                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                                val change = event.changes.firstOrNull { it.id == down.id }
                                                    ?: return@withTimeoutOrNull false
                                                if (!change.pressed) return@withTimeoutOrNull false
                                                if ((change.position - down.position).getDistance() > slop) {
                                                    return@withTimeoutOrNull false
                                                }
                                            }
                                        }
                                        if (longPressResult == null && !latestHomeLayoutLocked) {
                                            searchBarHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            latestOnCustomizeDrawerSearchBar(drawerSearchBounds)
                                            while (true) {
                                                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                                event.changes.forEach { it.consume() }
                                                val change = event.changes.firstOrNull { it.id == down.id }
                                                if (change == null || !change.pressed) break
                                            }
                                        }
                                    }
                                }
                                .testTag("drawer_search_container")
                        ) {
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it },
                                placeholder = { Text(stringResource(R.string.drawer_search_hint)) },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Search, contentDescription = null)
                                },
                                trailingIcon = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (query.isNotEmpty()) {
                                            IconButton(onClick = { query = "" }) {
                                                Icon(
                                                    Icons.Outlined.Close,
                                                    contentDescription = stringResource(R.string.cd_clear_search)
                                                )
                                            }
                                        }
                                        if (preferences.drawerLayoutMode == DrawerLayoutMode.CATEGORY_FOLDERS) {
                                            IconButton(
                                                onClick = { showCategoriesEditor = true },
                                                modifier = Modifier.testTag("drawer_edit_categories_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Edit,
                                                    contentDescription = "Edit categories"
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = onOpenSettings,
                                            modifier = Modifier.testTag("drawer_settings_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Settings,
                                                contentDescription = stringResource(R.string.cd_open_settings)
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = searchShape,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent,
                                    focusedTextColor = searchContentTint,
                                    unfocusedTextColor = searchContentTint,
                                    focusedLeadingIconColor = searchContentTint,
                                    unfocusedLeadingIconColor = searchContentTint.copy(alpha = 0.85f),
                                    focusedTrailingIconColor = searchContentTint,
                                    unfocusedTrailingIconColor = searchContentTint.copy(alpha = 0.85f),
                                    focusedPlaceholderColor = searchContentTint.copy(alpha = 0.65f),
                                    unfocusedPlaceholderColor = searchContentTint.copy(alpha = 0.65f),
                                    cursorColor = searchContentTint
                                ),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        val first = visibleApps.firstOrNull()
                                        if (first != null && query.isNotBlank()) {
                                            onLaunchApp(first)
                                        } else if (query.isNotBlank()) {
                                            openWebSearch(query)
                                        }
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("drawer_search_input")
                            )
                        }
                    }
                }

                if (!preferences.drawerSearchAtBottom) {
                    Box(modifier = Modifier.padding(horizontal = if (isGridMode) 4.dp else 0.dp)) {
                        searchBar()
                    }
                }

                if (com.example.model.HelpTipKeys.DRAWER_ADD_TO_HOME !in preferences.dismissedHelpTips && query.isBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (isGridMode) 4.dp else 0.dp, vertical = 4.dp)
                            .testTag("drawer_add_to_home_tip")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Touch and Hold > Select \"Add to Home\" while in the app drawer.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onDismissHelpTip(com.example.model.HelpTipKeys.DRAWER_ADD_TO_HOME) },
                                modifier = Modifier.testTag("drawer_add_to_home_tip_dismiss")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Dismiss tip",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when {
                        preferences.drawerLayoutMode == DrawerLayoutMode.CATEGORY_FOLDERS && query.isBlank() -> {
                            AppDrawerCategoryFoldersGrid(
                                apps = visibleApps,
                                preferences = preferences,
                                externalIconMap = externalIconMap,
                                gridState = folderGridState,
                                folderScrollState = folderScrollState,
                                preResolvedFolders = resolvedFolders,
                                onOpenFolder = { folder -> updateActiveFolderId(folder.id) },
                                onCustomizeFolder = { folder, _ ->
                                    editingDrawerFolder = folder
                                },
                                onStartCategoryDrag = onStartCategoryDrag,
                                onUpdateCategoryDrag = onUpdateCategoryDrag,
                                onEndCategoryDrag = onEndCategoryDrag,
                                isDraggingCategory = isDraggingCategory,
                                onCreateNewFolder = {
                                    creatingFolderSessionKey++
                                    creatingDrawerFolder = true
                                },
                                onResetAutoFolders = onResetDrawerFolders
                            )
                        }
                        preferences.drawerLayoutMode == DrawerLayoutMode.CLEAN_GRID &&
                            preferences.drawerScrollDirection == DrawerScrollDirection.HORIZONTAL &&
                            query.isBlank() -> {
                            val cols = adaptive.effectiveDrawerGridColumns(preferences.drawerGridColumns)
                            val recentGridApps = remember(visibleApps, preferences.recentAppKeys, cols) {
                                resolveDrawerRecentApps(visibleApps, preferences.recentAppKeys, maxCount = cols)
                            }
                            Box(modifier = Modifier.fillMaxSize()) {
                                HorizontalPagedDrawerContent(
                                    apps = visibleApps,
                                    recentApps = recentGridApps,
                                    preferences = preferences,
                                    externalIconMap = externalIconMap,
                                    initialPage = savedHorizontalPage,
                                    onPageChanged = onHorizontalPageChanged,
                                    onLaunchApp = onLaunchApp,
                                    onLongPressApp = onLongPressApp,
                                    onStartAppDrag = onStartAppDrag,
                                    onUpdateAppDrag = onUpdateAppDrag,
                                    onEndAppDrag = onEndAppDrag,
                                    isDraggingApp = isDraggingApp
                                )
                            }
                        }
                        preferences.drawerLayoutMode == DrawerLayoutMode.MINIMAL_LIST -> {
                            val listCols = adaptive.effectiveDrawerListColumns(preferences.drawerGridColumns)
                            val recentApps = remember(visibleApps, preferences.recentAppKeys, listCols) {
                                resolveDrawerRecentApps(
                                    visibleApps = visibleApps,
                                    recentAppKeys = preferences.recentAppKeys,
                                    maxCount = if (listCols > 1) 6 else 5
                                )
                            }
                            val showRecentBlock = query.isBlank() && recentApps.isNotEmpty()
                            val recentRows = remember(recentApps, listCols) {
                                if (listCols > 1) recentApps.chunked(listCols) else emptyList()
                            }
                            val visibleRows = remember(visibleApps, listCols) {
                                if (listCols > 1) visibleApps.chunked(listCols) else emptyList()
                            }
                            val recentItemOffset = if (showRecentBlock) {
                                1 + (if (listCols > 1) recentRows.size else recentApps.size) + 2
                            } else {
                                0
                            }
                            Box(
                                contentAlignment = Alignment.TopCenter,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = adaptive.drawerListMaxWidth)
                                ) {
                                    val listSectionAccent = preferences.effectiveDrawerLabelColorHex?.let { Color(it) }
                                        ?: drawerContentColor(preferences)
                                    val listLabelStyle = drawerLabelTextStyle(
                                        preferences = preferences,
                                        scaleFactor = 1.2f,
                                        textAlign = TextAlign.Start
                                    )
                                    LazyColumn(
                                        state = listState,
                                        userScrollEnabled = !isDraggingApp,
                                        contentPadding = PaddingValues(vertical = 12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .testTag("drawer_vertical_list")
                                    ) {
                                        if (showRecentBlock) {
                                            item(key = "header_recent_apps", contentType = "drawer_header") {
                                                DrawerSectionHeader(
                                                    title = "Recent",
                                                    icon = Icons.Outlined.History,
                                                    accentColor = listSectionAccent,
                                                    modifier = Modifier
                                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                                        .testTag("drawer_list_recent_header")
                                                )
                                            }
                                            if (listCols > 1) {
                                                items(
                                                    items = recentRows,
                                                    key = { row -> "recent_row_${row.first().key.serialized()}" },
                                                    contentType = { "drawer_list_multi_row" }
                                                ) { rowApps ->
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        rowApps.forEach { app ->
                                                            DrawerListAppRow(
                                                                app = app,
                                                                preferences = preferences,
                                                                externalIconMap = externalIconMap,
                                                                onLaunchApp = onLaunchApp,
                                                                onLongPressApp = onLongPressApp,
                                                                onStartAppDrag = onStartAppDrag,
                                                                onUpdateAppDrag = onUpdateAppDrag,
                                                                onEndAppDrag = onEndAppDrag,
                                                                labelStyleOverride = listLabelStyle,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                        }
                                                        repeat(listCols - rowApps.size) {
                                                            Spacer(modifier = Modifier.weight(1f))
                                                        }
                                                    }
                                                }
                                            } else {
                                                items(
                                                    items = recentApps,
                                                    key = { "recent_${it.key.serialized()}" },
                                                    contentType = { "drawer_list_row" }
                                                ) { app ->
                                                    DrawerListAppRow(
                                                        app = app,
                                                        preferences = preferences,
                                                        externalIconMap = externalIconMap,
                                                        onLaunchApp = onLaunchApp,
                                                        onLongPressApp = onLongPressApp,
                                                        onStartAppDrag = onStartAppDrag,
                                                        onUpdateAppDrag = onUpdateAppDrag,
                                                        onEndAppDrag = onEndAppDrag,
                                                        labelStyleOverride = listLabelStyle
                                                    )
                                                }
                                            }
                                            item(key = "divider_recent_apps", contentType = "drawer_divider") {
                                                HorizontalDivider(
                                                    thickness = 1.25.dp,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                    color = listSectionAccent.copy(alpha = 0.36f)
                                                )
                                            }
                                            item(key = "header_all_apps", contentType = "drawer_header") {
                                                DrawerSectionHeader(
                                                    title = "All Apps",
                                                    icon = Icons.Outlined.Apps,
                                                    accentColor = listSectionAccent,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                        if (listCols > 1) {
                                            items(
                                                items = visibleRows,
                                                key = { row -> "row_${row.first().key.serialized()}" },
                                                contentType = { "drawer_list_multi_row" }
                                            ) { rowApps ->
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    rowApps.forEach { app ->
                                                        DrawerListAppRow(
                                                            app = app,
                                                            preferences = preferences,
                                                            externalIconMap = externalIconMap,
                                                            onLaunchApp = onLaunchApp,
                                                            onLongPressApp = onLongPressApp,
                                                            onStartAppDrag = onStartAppDrag,
                                                            onUpdateAppDrag = onUpdateAppDrag,
                                                            onEndAppDrag = onEndAppDrag,
                                                            labelStyleOverride = listLabelStyle,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                    }
                                                    repeat(listCols - rowApps.size) {
                                                        Spacer(modifier = Modifier.weight(1f))
                                                    }
                                                }
                                            }
                                        } else {
                                            items(
                                                items = visibleApps,
                                                key = { it.key.serialized() },
                                                contentType = { "drawer_list_row" }
                                            ) { app ->
                                                DrawerListAppRow(
                                                    app = app,
                                                    preferences = preferences,
                                                    externalIconMap = externalIconMap,
                                                    onLaunchApp = onLaunchApp,
                                                    onLongPressApp = onLongPressApp,
                                                    onStartAppDrag = onStartAppDrag,
                                                    onUpdateAppDrag = onUpdateAppDrag,
                                                    onEndAppDrag = onEndAppDrag,
                                                    labelStyleOverride = listLabelStyle
                                                )
                                            }
                                        }
                                        if (query.isNotBlank()) {
                                            item(contentType = "drawer_web_search") {
                                                WebSearchRow(
                                                    query = query,
                                                    onClick = { openWebSearch(query) }
                                                )
                                            }
                                        }
                                    }

                                    // Alphabet Scroller Rail
                                    if (query.isBlank() && letterIndexMap.isNotEmpty()) {
                                        AlphabetRail(
                                            letters = letterIndexMap.keys.toList().sorted(),
                                            onSelectLetter = { letter ->
                                                letterIndexMap[letter]?.let { idx ->
                                                    val targetListIdx = recentItemOffset + (idx / listCols)
                                                    coroutineScope.launch { listState.scrollToItem(targetListIdx) }
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        else -> {
                            val cols = adaptive.effectiveDrawerGridColumns(preferences.drawerGridColumns)
                            val recentGridApps = remember(visibleApps, preferences.recentAppKeys, cols, query) {
                                if (query.isBlank()) {
                                    resolveDrawerRecentApps(visibleApps, preferences.recentAppKeys, maxCount = cols)
                                } else {
                                    emptyList()
                                }
                            }
                            val drawerAccentColor = preferences.effectiveDrawerLabelColorHex?.let { Color(it) }
                                ?: drawerContentColor(preferences)
                            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                val gridGap = adaptive.adaptiveDrawerGridGap(cols, preferences.drawerPaddingDp)
                                val hSpacing = gridGap
                                val vSpacing = gridGap
                                val verticalPad = (preferences.drawerPaddingDp.coerceIn(0, 32) / 2f + 4f).dp
                                val cellWidth = ((maxWidth - hSpacing * (cols - 1)) / cols).coerceAtLeast(44.dp)
                                val labelExtra = if (preferences.showAppLabelsDrawer && !preferences.themeHideText) (preferences.effectiveDrawerLabelSizeSp * 2 + 12) else 10
                                val prelimCellHeight = (preferences.drawerIconSizeDp + labelExtra + if (adaptive.isTablet) 22 else 14).dp
                                val usableGridHeight = (maxHeight - verticalPad * 2).coerceAtLeast(160.dp)
                                val rowsPerPage = ((usableGridHeight + vSpacing) / (prelimCellHeight + vSpacing)).toInt().coerceIn(2, 8)
                                val cellHeight = ((usableGridHeight - vSpacing * (rowsPerPage - 1)) / rowsPerPage)
                                    .coerceIn(prelimCellHeight, if (adaptive.isTablet) 196.dp else 184.dp)
                                val iconDp = adaptive.adaptiveDrawerIconSizeDp(
                                    requestedDp = preferences.drawerIconSizeDp,
                                    cellWidth = cellWidth,
                                    cellHeight = cellHeight,
                                    labelReserveDp = labelExtra.dp
                                )
                                val gridLabelStyle = drawerLabelTextStyle(preferences = preferences)
                                LazyVerticalGrid(
                                    state = gridState,
                                    columns = GridCells.Fixed(cols),
                                    userScrollEnabled = !isDraggingApp,
                                    contentPadding = PaddingValues(vertical = verticalPad),
                                    verticalArrangement = Arrangement.spacedBy(vSpacing),
                                    horizontalArrangement = Arrangement.spacedBy(hSpacing),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("drawer_vertical_grid")
                                ) {
                                    if (recentGridApps.isNotEmpty()) {
                                        item(
                                            key = "recent_grid_section",
                                            span = { GridItemSpan(maxLineSpan) },
                                            contentType = "drawer_recent_section"
                                        ) {
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                Column(
                                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(22.dp))
                                                        .background(drawerAccentColor.copy(alpha = 0.11f))
                                                        .border(
                                                            width = 1.dp,
                                                            color = drawerAccentColor.copy(alpha = 0.28f),
                                                            shape = RoundedCornerShape(22.dp)
                                                        )
                                                        .padding(horizontal = 10.dp, vertical = 12.dp)
                                                        .testTag("drawer_grid_recent_section")
                                                ) {
                                                    DrawerSectionHeader(
                                                        title = "Recent",
                                                        icon = Icons.Outlined.History,
                                                        accentColor = drawerAccentColor,
                                                        modifier = Modifier.testTag("drawer_grid_recent_header")
                                                    )
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(hSpacing),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        val rowApps = recentGridApps.take(cols)
                                                        rowApps.forEach { app ->
                                                            DrawerGridAppTile(
                                                                app = app,
                                                                preferences = preferences,
                                                                externalIconMap = externalIconMap,
                                                                onLaunchApp = onLaunchApp,
                                                                onLongPressApp = onLongPressApp,
                                                                onStartAppDrag = onStartAppDrag,
                                                                onUpdateAppDrag = onUpdateAppDrag,
                                                                onEndAppDrag = onEndAppDrag,
                                                                labelStyleOverride = gridLabelStyle,
                                                                iconSizeDpOverride = iconDp,
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .height(cellHeight)
                                                            )
                                                        }
                                                        repeat((cols - rowApps.size).coerceAtLeast(0)) {
                                                            Spacer(modifier = Modifier.weight(1f))
                                                        }
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(12.dp))
                                                HorizontalDivider(
                                                    thickness = 1.25.dp,
                                                    color = drawerAccentColor.copy(alpha = 0.36f),
                                                    modifier = Modifier
                                                        .padding(horizontal = 4.dp)
                                                        .testTag("drawer_grid_recent_divider")
                                                )
                                                Spacer(modifier = Modifier.height(10.dp))
                                                DrawerSectionHeader(
                                                    title = "All Apps",
                                                    icon = Icons.Outlined.Apps,
                                                    accentColor = drawerAccentColor,
                                                    modifier = Modifier
                                                        .padding(horizontal = 4.dp)
                                                        .testTag("drawer_grid_all_apps_header")
                                                )
                                            }
                                        }
                                    }
                                    items(
                                        items = visibleApps,
                                        key = { it.key.serialized() },
                                        contentType = { "drawer_grid_tile" }
                                    ) { app ->
                                        DrawerGridAppTile(
                                            app = app,
                                            preferences = preferences,
                                            externalIconMap = externalIconMap,
                                            onLaunchApp = onLaunchApp,
                                            onLongPressApp = onLongPressApp,
                                            onStartAppDrag = onStartAppDrag,
                                            onUpdateAppDrag = onUpdateAppDrag,
                                            onEndAppDrag = onEndAppDrag,
                                            labelStyleOverride = gridLabelStyle,
                                            iconSizeDpOverride = iconDp,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(cellHeight)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (preferences.drawerSearchAtBottom) {
                    Box(modifier = Modifier.padding(horizontal = if (isGridMode) 4.dp else 0.dp)) {
                        searchBar()
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }

            }
        }

        var lastOpenedFolder by remember { mutableStateOf<DrawerCategoryFolder?>(null) }
        if (openFolder != null) {
            lastOpenedFolder = openFolder
        }

            // Open Category Folder overlay with smooth bloom animation when a 2x2 folder card is tapped
            AnimatedVisibility(
                visible = openFolder != null,
                enter = fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)),
                exit = fadeOut(animationSpec = tween(180, easing = FastOutSlowInEasing))
            ) {
                val folderToShow = openFolder ?: lastOpenedFolder
                if (folderToShow != null) {
                    CategoryFolderModalOverlay(
                        folder = folderToShow,
                        preferences = preferences,
                        externalIconMap = externalIconMap,
                        onLaunchApp = onLaunchApp,
                        onLongPressApp = onLongPressApp,
                        onStartAppDrag = onStartAppDrag,
                        onUpdateAppDrag = onUpdateAppDrag,
                        onEndAppDrag = onEndAppDrag,
                        onRenameFolder = { newName ->
                            onRenameDrawerFolder(folderToShow.id, newName, autoFolderSeed)
                        },
                        onEditFolderApps = { folder -> editingDrawerFolder = folder },
                        onCustomizeBackdrop = onCustomizeCategoryBackdrop,
                        onDismissHelpTip = onDismissHelpTip,
                        onDismiss = { updateActiveFolderId(null) },
                        isDraggingApp = isDraggingApp,
                        isInteractive = openFolder != null && !isDraggingApp && !isExternalCustomizeOpen,
                        cardModifier = Modifier.animateEnterExit(
                            enter = scaleIn(
                                initialScale = 0.86f,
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

            if (showCategoriesEditor) {
                DrawerCategoriesEditorDialog(
                    preferences = preferences,
                    folders = resolvedFolders,
                    onCreateNewCategory = { creatingDrawerFolder = true },
                    onEditCategoryApps = { folder -> editingDrawerFolder = folder },
                    onResetAutoCategories = onResetDrawerFolders,
                    onDismiss = { showCategoriesEditor = false }
                )
            }

            if (showFolderStylePopup) {
                DrawerFolderStylePopup(
                    preferences = preferences,
                    folders = resolvedFolders,
                    onSetFolderColor = onSetFolderColor,
                    onSetFolderBackgroundEnabled = onSetFolderBackgroundEnabled,
                    onSetFolderBackgroundOpacity = onSetFolderBackgroundOpacity,
                    onSetFolderBackgroundBlurDp = onSetFolderBackgroundBlurDp,
                    onSetFolderSizeScale = onSetFolderSizeScale,
                    onSetFolderCornerRadiusDp = onSetFolderCornerRadiusDp,
                    onResetFolderStyle = onResetFolderStyle,
                    onCreateNewFolder = { creatingDrawerFolder = true },
                    onEditFolderApps = { folder -> editingDrawerFolder = folder },
                    onResetAutoFolders = onResetDrawerFolders,
                    onDismiss = { showFolderStylePopup = false }
                )
            }

            val editableFoldersQueue = remember(resolvedFolders) {
                resolvedFolders.filter { it.id != RECENTLY_UPDATED_FOLDER_ID }
            }
            if (creatingDrawerFolder) {
                val usedKeysInOtherFolders = remember(editableFoldersQueue) {
                    editableFoldersQueue
                        .asSequence()
                        .flatMap { it.apps.asSequence() }
                        .map { it.key.serialized() }
                        .toSet()
                }
                CustomizeDrawerFolderDialog(
                    existingFolder = null,
                    allApps = visibleApps,
                    preferences = preferences,
                    externalIconMap = externalIconMap,
                    excludedAppKeys = usedKeysInOtherFolders,
                    editorSessionKey = creatingFolderSessionKey,
                    onDismiss = { creatingDrawerFolder = false },
                    onSave = { name, appKeys, colorHex ->
                        onCreateDrawerFolder(name, appKeys, colorHex, autoFolderSeed)
                    },
                    onSaveAndCreateAnother = { name, appKeys, colorHex ->
                        onCreateDrawerFolder(name, appKeys, colorHex, autoFolderSeed)
                        creatingFolderSessionKey++
                    }
                )
            }

            editingDrawerFolder?.let { targetFolder ->
                val usedKeysInOtherFolders = remember(editableFoldersQueue, targetFolder.id) {
                    editableFoldersQueue
                        .asSequence()
                        .filter { it.id != targetFolder.id }
                        .flatMap { it.apps.asSequence() }
                        .map { it.key.serialized() }
                        .toSet()
                }
                CustomizeDrawerFolderDialog(
                    existingFolder = targetFolder,
                    allApps = visibleApps,
                    preferences = preferences,
                    externalIconMap = externalIconMap,
                    excludedAppKeys = usedKeysInOtherFolders,
                    folderQueue = editableFoldersQueue,
                    onSelectQueueFolder = { nextFolder ->
                        editingDrawerFolder = nextFolder
                    },
                    onSaveAndNext = { name, appKeys, colorHex, nextFolder ->
                        onUpdateDrawerFolder(targetFolder.id, name, appKeys, colorHex, autoFolderSeed)
                        editingDrawerFolder = nextFolder
                    },
                    onDismiss = { editingDrawerFolder = null },
                    onSave = { name, appKeys, colorHex ->
                        onUpdateDrawerFolder(targetFolder.id, name, appKeys, colorHex, autoFolderSeed)
                    },
                    onDelete = {
                        onDeleteDrawerFolder(targetFolder.id, autoFolderSeed)
                    }
                )
            }
    }
}

@Composable
private fun DrawerSectionHeader(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    showTrailingLine: Boolean = true
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(accentColor.copy(alpha = 0.15f))
                .border(
                    width = 1.dp,
                    color = accentColor.copy(alpha = 0.30f),
                    shape = RoundedCornerShape(10.dp)
                )
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
        }
        if (showTrailingLine) {
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                thickness = 1.dp,
                color = accentColor.copy(alpha = 0.34f)
            )
        }
    }
}

private fun resolveDrawerRecentApps(
    visibleApps: List<LauncherAppInfo>,
    recentAppKeys: List<String>,
    maxCount: Int
): List<LauncherAppInfo> {
    if (maxCount <= 0 || visibleApps.isEmpty()) return emptyList()
    val byKey = visibleApps.associateBy { it.key.serialized() }
    val result = mutableListOf<LauncherAppInfo>()
    val seen = mutableSetOf<String>()

    recentAppKeys.forEach { key ->
        if (result.size >= maxCount) return@forEach
        val app = byKey[key]
        if (app != null && !app.isInternalSettings && seen.add(key)) {
            result.add(app)
        }
    }

    if (result.size < maxCount) {
        findRecentlyUpdatedApps(visibleApps).forEach { app ->
            if (result.size >= maxCount) return@forEach
            val key = app.key.serialized()
            if (!app.isInternalSettings && seen.add(key)) {
                result.add(app)
            }
        }
    }

    if (result.isEmpty()) {
        visibleApps
            .asSequence()
            .filter { !it.isInternalSettings }
            .sortedByDescending { maxOf(it.firstInstallTimeMs, it.lastUpdateTimeMs) }
            .take(maxCount)
            .forEach { result.add(it) }
    }

    return result
}

@Composable
private fun HorizontalPagedDrawerContent(
    apps: List<LauncherAppInfo>,
    recentApps: List<LauncherAppInfo>,
    preferences: LauncherPreferences,
    externalIconMap: Map<String, Drawable>,
    initialPage: Int,
    onPageChanged: (Int) -> Unit,
    onLaunchApp: (LauncherAppInfo) -> Unit,
    onLongPressApp: (LauncherAppInfo, Offset) -> Unit,
    onStartAppDrag: (LauncherAppInfo, Offset) -> Unit,
    onUpdateAppDrag: (Offset) -> Unit,
    onEndAppDrag: (cancelled: Boolean) -> Unit,
    isDraggingApp: Boolean = false
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val adaptive = remember(maxWidth, maxHeight) {
            calculateAdaptiveLayoutMetrics(maxWidth, maxHeight)
        }
        val cols = adaptive.effectiveDrawerGridColumns(preferences.drawerGridColumns)
        val gridGap = adaptive.adaptiveDrawerGridGap(cols, preferences.drawerPaddingDp)
        val hSpacing = gridGap
        val vSpacing = gridGap
        val cellWidth = ((maxWidth - hSpacing * (cols - 1)) / cols).coerceAtLeast(44.dp)
        val labelExtra = if (preferences.showAppLabelsDrawer && !preferences.themeHideText) (preferences.effectiveDrawerLabelSizeSp * 2 + 12) else 10
        val prelimCellHeight = (preferences.drawerIconSizeDp + labelExtra + if (adaptive.isTablet) 20 else 12).dp
        val showRecentSection = recentApps.isNotEmpty()
        val recentRowHeight = prelimCellHeight.coerceAtMost(if (adaptive.isTablet) 156.dp else 116.dp)
        val recentBlockReserveDp = if (showRecentSection) recentRowHeight + 102.dp else 0.dp
        val pageVerticalPad = (preferences.drawerPaddingDp.coerceIn(0, 32) / 2f + 4f).dp
        val availableHeightDp = (maxHeight - pageVerticalPad * 2 - 22.dp - recentBlockReserveDp).coerceAtLeast(160.dp)
        val rowsPerPage = ((availableHeightDp + vSpacing) / (prelimCellHeight + vSpacing)).toInt().coerceIn(2, 8)
        val rowCellHeight = ((availableHeightDp - vSpacing * (rowsPerPage - 1)) / rowsPerPage).coerceAtLeast(48.dp)
        val iconDp = adaptive.adaptiveDrawerIconSizeDp(
            requestedDp = preferences.drawerIconSizeDp,
            cellWidth = cellWidth,
            cellHeight = rowCellHeight,
            labelReserveDp = labelExtra.dp
        )
        val recentIconDp = adaptive.adaptiveDrawerIconSizeDp(
            requestedDp = preferences.drawerIconSizeDp,
            cellWidth = cellWidth,
            cellHeight = recentRowHeight,
            labelReserveDp = labelExtra.dp
        )
        val itemsPerPage = cols * rowsPerPage
        val pages = remember(apps, itemsPerPage) {
            if (apps.isEmpty()) listOf(emptyList()) else apps.chunked(itemsPerPage)
        }
        val safeInitial = initialPage.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
        val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { pages.size })
        val dotTint = preferences.effectiveDrawerLabelColorHex?.let { Color(it) }
            ?: drawerContentColor(preferences)
        val pagedLabelStyle = drawerLabelTextStyle(preferences = preferences)

        LaunchedEffect(pagerState.currentPage) {
            onPageChanged(pagerState.currentPage)
        }

        Column(modifier = Modifier.fillMaxSize()) {
            if (showRecentSection) {
                Spacer(modifier = Modifier.height(6.dp))
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(dotTint.copy(alpha = 0.11f))
                        .border(
                            width = 1.dp,
                            color = dotTint.copy(alpha = 0.28f),
                            shape = RoundedCornerShape(22.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                        .testTag("drawer_grid_recent_section")
                ) {
                    DrawerSectionHeader(
                        title = "Recent",
                        icon = Icons.Outlined.History,
                        accentColor = dotTint,
                        modifier = Modifier.testTag("drawer_grid_recent_header")
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(hSpacing),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(recentRowHeight)
                    ) {
                        val rowApps = recentApps.take(cols)
                        rowApps.forEach { app ->
                            DrawerGridAppTile(
                                app = app,
                                preferences = preferences,
                                externalIconMap = externalIconMap,
                                onLaunchApp = onLaunchApp,
                                onLongPressApp = onLongPressApp,
                                onStartAppDrag = onStartAppDrag,
                                onUpdateAppDrag = onUpdateAppDrag,
                                onEndAppDrag = onEndAppDrag,
                                labelStyleOverride = pagedLabelStyle,
                                iconSizeDpOverride = recentIconDp,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                        repeat((cols - rowApps.size).coerceAtLeast(0)) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(
                    thickness = 1.25.dp,
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .testTag("drawer_grid_recent_divider"),
                    color = dotTint.copy(alpha = 0.36f)
                )
                Spacer(modifier = Modifier.height(8.dp))
                DrawerSectionHeader(
                    title = "All Apps",
                    icon = Icons.Outlined.Apps,
                    accentColor = dotTint,
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .testTag("drawer_grid_all_apps_header")
                )
            }
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                userScrollEnabled = !isDraggingApp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("drawer_horizontal_pager")
            ) { pageIndex ->
                val pageApps = pages.getOrElse(pageIndex) { emptyList() }
                val gridRows = remember(pageApps, cols) { pageApps.chunked(cols) }
                Column(
                    verticalArrangement = Arrangement.spacedBy(vSpacing),
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val pageOffset = kotlin.math.abs(
                                (pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction
                            ).coerceIn(0f, 1f)
                            val pageScale = 1f - (0.03f * pageOffset)
                            scaleX = pageScale
                            scaleY = pageScale
                        }
                        .padding(vertical = pageVerticalPad)
                ) {
                    for (rowIdx in 0 until rowsPerPage) {
                        val rowApps = gridRows.getOrNull(rowIdx)
                        if (rowApps != null) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(hSpacing),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            ) {
                                rowApps.forEach { app ->
                                    DrawerGridAppTile(
                                        app = app,
                                        preferences = preferences,
                                        externalIconMap = externalIconMap,
                                        onLaunchApp = onLaunchApp,
                                        onLongPressApp = onLongPressApp,
                                        onStartAppDrag = onStartAppDrag,
                                        onUpdateAppDrag = onUpdateAppDrag,
                                        onEndAppDrag = onEndAppDrag,
                                        labelStyleOverride = pagedLabelStyle,
                                        iconSizeDpOverride = iconDp,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    )
                                }
                                repeat(cols - rowApps.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Horizontal page indicator dots matching adaptive contrast
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(vertical = 8.dp)
                    .testTag("drawer_page_indicator")
            ) {
                repeat(pages.size) { idx ->
                    val isCurrent = idx == pagerState.currentPage
                    val dotWidth by animateDpAsState(
                        targetValue = if (isCurrent) 18.dp else 6.dp,
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
                        label = "drawer_page_dot_width_$idx"
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (isCurrent) {
                            dotTint.copy(alpha = 0.92f)
                        } else {
                            dotTint.copy(alpha = 0.35f)
                        },
                        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                        label = "drawer_page_dot_color_$idx"
                    )
                    Box(
                        modifier = Modifier
                            .width(dotWidth)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerListAppRow(
    app: LauncherAppInfo,
    preferences: LauncherPreferences,
    externalIconMap: Map<String, Drawable>,
    onLaunchApp: (LauncherAppInfo) -> Unit,
    onLongPressApp: (LauncherAppInfo, Offset) -> Unit,
    onStartAppDrag: (LauncherAppInfo, Offset) -> Unit,
    onUpdateAppDrag: (Offset) -> Unit,
    onEndAppDrag: (cancelled: Boolean) -> Unit,
    labelStyleOverride: TextStyle? = null,
    modifier: Modifier = Modifier
) {
    val override = preferences.appOverrides[app.key.serialized()]
    val displayLabel = override?.customLabel ?: app.label
    val externalDrawable = externalIconMap.resolveExternalIcon(app)

    val listIconDp = preferences.drawerIconSizeDp.coerceIn(36, 84).dp
    val verticalRowPad = if (listIconDp > 60.dp) 6.dp else 9.dp
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .drawerAppDragGesture(
                app = app,
                allowHomeDrag = !preferences.homeLayoutLocked,
                onTap = { onLaunchApp(app) },
                onLongPressOnly = { anchor -> onLongPressApp(app, anchor) },
                onStartDrag = onStartAppDrag,
                onUpdateDrag = onUpdateAppDrag,
                onEndDrag = onEndAppDrag
            )
            .padding(horizontal = 10.dp, vertical = verticalRowPad)
            .testTag("drawer_row_${app.key.packageName}")
    ) {
        val badgeCount = if (app.isInternalSettings) 0 else preferences.badgeCountForPackage(app.key.packageName)
        ThemedAppIcon(
            app = app,
            iconPackStyle = preferences.iconPackStyle,
            size = listIconDp,
            override = override,
            externalDrawable = externalDrawable,
            showNotificationDot = badgeCount > 0,
            notificationCount = badgeCount,
            badgeStyle = preferences.notificationBadgeStyle,
            badgeColorHex = preferences.notificationBadgeColorHex
        )
        if (preferences.showAppLabelsDrawer && !preferences.themeHideText) {
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                AppLabelText(
                    text = displayLabel,
                    style = labelStyleOverride ?: drawerLabelTextStyle(
                        preferences = preferences,
                        scaleFactor = 1.2f,
                        textAlign = TextAlign.Start
                    ),
                    highContrast = preferences.effectiveDrawerLabelHighContrast,
                    maxLines = 1,
                    textAlign = TextAlign.Start
                )
                if (app.isInternalSettings) {
                    Text(
                        text = "Icons, dock & gestures",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
internal fun DrawerGridAppTile(
    app: LauncherAppInfo,
    preferences: LauncherPreferences,
    externalIconMap: Map<String, Drawable>,
    onLaunchApp: (LauncherAppInfo) -> Unit,
    onLongPressApp: (LauncherAppInfo, Offset) -> Unit,
    onStartAppDrag: (LauncherAppInfo, Offset) -> Unit,
    onUpdateAppDrag: (Offset) -> Unit,
    onEndAppDrag: (cancelled: Boolean) -> Unit,
    labelColorOverride: Color? = null,
    labelStyleOverride: TextStyle? = null,
    iconSizeDpOverride: Int? = null,
    isInteractive: Boolean = true,
    modifier: Modifier = Modifier
) {
    val override = preferences.appOverrides[app.key.serialized()]
    val displayLabel = override?.customLabel ?: app.label
    val externalDrawable = externalIconMap.resolveExternalIcon(app)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .drawerAppDragGesture(
                app = app,
                allowHomeDrag = !preferences.homeLayoutLocked,
                isInteractive = isInteractive,
                onTap = { onLaunchApp(app) },
                onLongPressOnly = { anchor -> onLongPressApp(app, anchor) },
                onStartDrag = onStartAppDrag,
                onUpdateDrag = onUpdateAppDrag,
                onEndDrag = onEndAppDrag
            )
            .padding(vertical = 6.dp, horizontal = 4.dp)
            .testTag("drawer_tile_${app.key.packageName}")
    ) {
        val badgeCount = if (app.isInternalSettings) 0 else preferences.badgeCountForPackage(app.key.packageName)
        ThemedAppIcon(
            app = app,
            iconPackStyle = preferences.iconPackStyle,
            size = (iconSizeDpOverride ?: preferences.drawerIconSizeDp).coerceIn(28, 84).dp,
            override = override,
            externalDrawable = externalDrawable,
            showNotificationDot = badgeCount > 0,
            notificationCount = badgeCount,
            badgeStyle = preferences.notificationBadgeStyle,
            badgeColorHex = preferences.notificationBadgeColorHex
        )
        if (preferences.showAppLabelsDrawer && !preferences.themeHideText) {
            Spacer(modifier = Modifier.height(6.dp))
            AppLabelText(
                text = displayLabel,
                style = labelStyleOverride ?: drawerLabelTextStyle(
                    preferences = preferences,
                    colorOverride = labelColorOverride
                ),
                highContrast = preferences.effectiveDrawerLabelHighContrast,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun Modifier.drawerAppDragGesture(
    app: LauncherAppInfo,
    allowHomeDrag: Boolean = true,
    isInteractive: Boolean = true,
    onTap: () -> Unit,
    onLongPressOnly: (Offset) -> Unit,
    onStartDrag: (LauncherAppInfo, Offset) -> Unit,
    onUpdateDrag: (Offset) -> Unit,
    onEndDrag: (cancelled: Boolean) -> Unit
): Modifier {
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val hostView = LocalView.current
    val launchOriginRecorder = LocalLaunchOriginRecorder.current
    val dragThresholdPx = with(density) { 32.dp.toPx() }
    val itemTopLeft = remember(app.key) { object { var value = Offset.Zero } }
    val itemSize = remember(app.key) { object { var value = Offset(120f, 120f) } }
    val itemCoords = remember(app.key) { object { var value: LayoutCoordinates? = null } }
    val interactionSource = remember(app.key) { MutableInteractionSource() }
    val currentApp by rememberUpdatedState(app)
    val currentAllowHomeDrag by rememberUpdatedState(allowHomeDrag)
    val currentIsInteractive by rememberUpdatedState(isInteractive)
    val currentOnTap by rememberUpdatedState(onTap)
    val currentLongPressOnly by rememberUpdatedState(onLongPressOnly)
    val currentStartDrag by rememberUpdatedState(onStartDrag)
    val currentUpdateDrag by rememberUpdatedState(onUpdateDrag)
    val currentEndDrag by rememberUpdatedState(onEndDrag)

    var isPressedDown by remember(app.key) { mutableStateOf(false) }
    var isLaunchingPop by remember(app.key) { mutableStateOf(false) }
    var isHoldingWiggle by remember(app.key) { mutableStateOf(false) }
    var isThisTileDragging by remember(app.key) { mutableStateOf(false) }

    // Guarantee drag state is always cleaned up if the tile leaves composition mid-drag
    DisposableEffect(app.key) {
        onDispose {
            if (isThisTileDragging) {
                isThisTileDragging = false
                currentEndDrag(true)
            }
        }
    }

    val wiggleAngle = remember(app.key) { Animatable(0f) }
    LaunchedEffect(isHoldingWiggle) {
        if (isHoldingWiggle) {
            wiggleAngle.snapTo(-4.2f)
            while (true) {
                wiggleAngle.animateTo(4.2f, tween(durationMillis = 120, easing = FastOutSlowInEasing))
                wiggleAngle.animateTo(-4.2f, tween(durationMillis = 120, easing = FastOutSlowInEasing))
            }
        } else if (wiggleAngle.value != 0f) {
            wiggleAngle.snapTo(0f)
        }
    }
    val tileScaleState = animateFloatAsState(
        targetValue = when {
            isHoldingWiggle -> 1.08f
            isLaunchingPop -> 1.12f
            isPressedDown -> 0.91f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 560f),
        label = "drawer_tile_scale"
    )

    return this
        .onGloballyPositioned { coords ->
            itemCoords.value = coords
            itemTopLeft.value = coords.positionInRoot()
            itemSize.value = Offset(coords.size.width.toFloat(), coords.size.height.toFloat())
        }
        .indication(interactionSource, LocalIndication.current)
        .semantics(mergeDescendants = true) {
            onClick {
                if (!currentIsInteractive) return@onClick false
                launchOriginRecorder?.record(hostView, itemTopLeft.value, itemSize.value)
                currentOnTap()
                true
            }
        }
        .pointerInput(app.key) {
            awaitEachGesture {
                // Require an unconsumed down event so ongoing drawer scrolls or flings never arm a drag
                val down = awaitFirstDown(requireUnconsumed = true)
                if (!currentIsInteractive) return@awaitEachGesture
                val downInBounds = down.position.x in 0f..size.width.toFloat() &&
                    down.position.y in 0f..size.height.toFloat()
                if (!downInBounds) return@awaitEachGesture

                isPressedDown = true
                val press = PressInteraction.Press(down.position)
                coroutineScope.launch { interactionSource.emit(press) }

                val touchSlop = viewConfiguration.touchSlop
                val holdSlop = touchSlop * 0.75f
                val longPressTimeout = viewConfiguration.longPressTimeoutMillis

                var tapped = false
                var lastPosition = down.position

                val beforeTimeoutResult = withTimeoutOrNull(longPressTimeout) {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        lastPosition = change.position
                        // Abort hold immediately if a second finger touches down or a parent scrollable consumed the gesture
                        if (event.changes.count { it.pressed } > 1 || change.isConsumed || !currentIsInteractive) {
                            break
                        }
                        if (!change.pressed) {
                            val releaseInBounds = change.position.x in 0f..size.width.toFloat() &&
                                change.position.y in 0f..size.height.toFloat()
                            if (!change.isConsumed &&
                                releaseInBounds &&
                                (change.position - down.position).getDistance() <= touchSlop
                            ) {
                                change.consume()
                                tapped = true
                            }
                            break
                        }
                        if ((change.position - down.position).getDistance() > holdSlop) {
                            break
                        }
                    }
                    true
                }

                if (tapped && currentIsInteractive) {
                    isPressedDown = false
                    coroutineScope.launch { interactionSource.emit(PressInteraction.Release(press)) }
                    coroutineScope.launch {
                        isLaunchingPop = true
                        delay(130L)
                        isLaunchingPop = false
                    }
                    launchOriginRecorder?.record(hostView, itemTopLeft.value, itemSize.value)
                    currentOnTap()
                    return@awaitEachGesture
                }

                if (beforeTimeoutResult != null) {
                    isPressedDown = false
                    coroutineScope.launch { interactionSource.emit(PressInteraction.Cancel(press)) }
                    return@awaitEachGesture
                }

                // Touch-and-hold triggered -> wiggle & require intentional movement (>= 32dp) before dragging out
                isPressedDown = false
                coroutineScope.launch { interactionSource.emit(PressInteraction.Cancel(press)) }
                isHoldingWiggle = true
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                var dragStarted = false
                var dragEnded = false
                var completedNormally = false
                var cancelled = false
                var accum = Offset.Zero
                var globalPointer = itemCoords.value
                    ?.takeIf { it.isAttached }
                    ?.localToRoot(lastPosition)
                    ?: (itemTopLeft.value + lastPosition)

                try {
                    while (true) {
                        // Read on Initial pass once long-press is active so parent LazyGrid/Pager never steals or freezes the drag
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null) {
                            if (event.changes.none { it.pressed }) {
                                completedNormally = true
                            } else {
                                cancelled = true
                            }
                            break
                        }
                        if (!dragStarted && event.changes.count { it.pressed } > 1) {
                            cancelled = true
                            break
                        }
                        if (!change.pressed) {
                            change.consume()
                            completedNormally = true
                            break
                        }
                        val delta = change.positionChange()
                        if (delta != Offset.Zero) {
                            change.consume()
                            accum += delta
                            globalPointer = itemCoords.value
                                ?.takeIf { it.isAttached }
                                ?.localToRoot(change.position)
                                ?: (globalPointer + delta)
                            if (!dragStarted && accum.getDistance() >= dragThresholdPx) {
                                dragStarted = true
                                isHoldingWiggle = false
                                if (currentAllowHomeDrag) {
                                    isThisTileDragging = true
                                    currentStartDrag(currentApp, globalPointer)
                                }
                            } else if (dragStarted && currentAllowHomeDrag) {
                                currentUpdateDrag(globalPointer)
                            }
                        } else if (dragStarted && currentAllowHomeDrag) {
                            change.consume()
                        }
                    }
                } finally {
                    isHoldingWiggle = false
                    if (dragStarted && currentAllowHomeDrag && !dragEnded) {
                        dragEnded = true
                        isThisTileDragging = false
                        currentEndDrag(cancelled || !completedNormally)
                    }
                }

                if (!dragStarted && !cancelled && completedNormally) {
                    val anchor = Offset(
                        x = itemTopLeft.value.x + itemSize.value.x / 2f,
                        y = itemTopLeft.value.y
                    )
                    currentLongPressOnly(anchor)
                }
            }
        }
        .graphicsLayer {
            val scale = tileScaleState.value
            rotationZ = wiggleAngle.value
            scaleX = scale
            scaleY = scale
        }
}

@Composable
private fun AlphabetRail(
    letters: List<Char>,
    onSelectLetter: (Char) -> Unit
) {
    var railHeightPx by remember { mutableIntStateOf(1) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
        modifier = Modifier
            .fillMaxHeight()
            .padding(vertical = 12.dp, horizontal = 2.dp)
            .width(26.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.45f))
            .onSizeChanged { railHeightPx = it.height.coerceAtLeast(1) }
            .pointerInput(letters) {
                detectVerticalDragGestures { change, _ ->
                    change.consume()
                    val fraction = (change.position.y / railHeightPx.toFloat()).coerceIn(0f, 0.999f)
                    val idx = (fraction * letters.size).toInt().coerceIn(0, letters.lastIndex)
                    onSelectLetter(letters[idx])
                }
            }
    ) {
        letters.forEach { letter ->
            Text(
                text = letter.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clickable { onSelectLetter(letter) }
                    .padding(vertical = 1.dp)
            )
        }
    }
}

@Composable
private fun WebSearchRow(
    query: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.TravelExplore,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = "Search web for \"$query\"",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}
