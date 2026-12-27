package com.example.ui.screens

import android.graphics.drawable.Drawable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.ui.theme.calculateAdaptiveLayoutMetrics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.AppWidgetController
import com.example.model.AppKey
import com.example.model.DockStyle
import com.example.model.HomeFolderItem
import com.example.model.HomeWidgetItem
import com.example.model.LauncherAppInfo
import com.example.model.LauncherPreferences
import com.example.model.SearchBarMode
import com.example.model.SearchBarPosition
import com.example.model.SearchBarStyle
import com.example.ui.components.AppLabelText
import com.example.ui.components.FrostedDockContainer
import com.example.ui.components.FrostedSearchBarContainer
import com.example.ui.components.HomeFolderGridTile
import com.example.ui.components.WidgetEditActionBar
import com.example.ui.components.WidgetGridBounds
import com.example.ui.components.HomeWidgetCard
import com.example.ui.components.ThemedAppIcon
import com.example.ui.components.adaptiveWallpaperContentColor
import com.example.ui.components.dockContentColor
import com.example.ui.components.effectiveDockShape
import com.example.ui.components.iconLabelTextStyle
import com.example.ui.components.searchBarContentColor
import com.example.ui.components.widgetFontFamily
import com.example.ui.theme.GoogleBlue
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

sealed interface HomeDropTarget {
    data class HomeSlot(val pageIndex: Int, val index: Int) : HomeDropTarget
    data class DockSlot(val index: Int) : HomeDropTarget
}

data class HomeWidgetGridMetrics(
    val pageIndex: Int,
    val gridBoundsInRoot: Rect,
    val gridMarginHPx: Float,
    val gridMarginTopPx: Float,
    val cellWPx: Float,
    val cellHPx: Float,
    val cols: Int,
    val maxRows: Int,
    val cellInnerWPx: Float = cellWPx,
    val cellInnerHPx: Float = cellHPx
) {
    fun resolveCellForWidget(widget: HomeWidgetItem, pointerInRoot: Offset): Pair<Int, Int> {
        val wCols = widget.colSpan.coerceIn(1, cols)
        val wRows = widget.rowSpan.coerceIn(1, maxRows)
        val relX = pointerInRoot.x - gridBoundsInRoot.left - gridMarginHPx
        val relY = pointerInRoot.y - gridBoundsInRoot.top - gridMarginTopPx
        val targetCol = ((relX / cellWPx.coerceAtLeast(1f)) - (wCols / 2f)).roundToInt()
            .coerceIn(0, (cols - wCols).coerceAtLeast(0))
        val targetRow = ((relY / cellHPx.coerceAtLeast(1f)) - (wRows / 2f)).roundToInt()
            .coerceIn(0, (maxRows - wRows).coerceAtLeast(0))
        return targetCol to targetRow
    }
}

data class HomeAppDropResolution(
    val target: HomeDropTarget.HomeSlot,
    val isDirectOccupiedHit: Boolean
)

fun resolveHomeAppDropTarget(
    position: Offset,
    pageIndex: Int,
    pageSlots: List<String>,
    pageWidgets: List<HomeWidgetItem>,
    cols: Int,
    maxRows: Int,
    gridMetrics: HomeWidgetGridMetrics?,
    slotBounds: Map<HomeDropTarget, Rect> = emptyMap(),
    draggedAppKeySerialized: String? = null,
    isTokenRendered: ((String) -> Boolean)? = null
): HomeAppDropResolution {
    val safeCols = cols.coerceIn(3, 8)
    val safeRows = maxRows.coerceIn(4, 8)
    val capacity = safeCols * safeRows

    fun isWidgetCell(col: Int, row: Int): Boolean =
        pageWidgets.any { it.occupiesCell(col, row, safeCols, safeRows) }

    fun tokenAt(slotIdx: Int): String? =
        pageSlots.getOrNull(slotIdx)?.takeIf { it.isNotBlank() }

    fun isOccupied(slotIdx: Int): Boolean {
        val token = tokenAt(slotIdx) ?: return false
        if (draggedAppKeySerialized != null && token == draggedAppKeySerialized) return false
        if (isTokenRendered != null && !isTokenRendered(token)) return false
        return true
    }

    val freeSlots = (0 until capacity).filter { idx ->
        val c = idx % safeCols
        val r = idx / safeCols
        !isWidgetCell(c, r) && !isOccupied(idx)
    }

    fun isCoreIconHit(rect: Rect, p: Offset): Boolean {
        if (rect.width <= 0f || rect.height <= 0f) return false
        val insetH = rect.width * 0.22f
        val insetTop = rect.height * 0.08f
        val insetBottom = rect.height * 0.35f
        val coreLeft = (rect.left + insetH).coerceAtMost(rect.center.x)
        val coreRight = (rect.right - insetH).coerceAtLeast(rect.center.x)
        val coreTop = (rect.top + insetTop).coerceAtMost(rect.center.y)
        val coreBottom = (rect.bottom - insetBottom).coerceAtLeast(rect.center.y)
        return p.x in coreLeft..coreRight && p.y in coreTop..coreBottom
    }

    fun distSq(a: Offset, b: Offset): Float {
        val dx = a.x - b.x
        val dy = a.y - b.y
        return dx * dx + dy * dy
    }

    val metrics = gridMetrics?.takeIf {
        it.pageIndex == pageIndex && it.cellWPx > 0f && it.cellHPx > 0f
    }

    if (metrics != null) {
        val innerW = metrics.cellInnerWPx.coerceAtLeast(1f)
        val innerH = metrics.cellInnerHPx.coerceAtLeast(1f)

        fun cellRect(col: Int, row: Int): Rect {
            val left = metrics.gridBoundsInRoot.left + metrics.gridMarginHPx + metrics.cellWPx * col
            val top = metrics.gridBoundsInRoot.top + metrics.gridMarginTopPx + metrics.cellHPx * row
            return Rect(left, top, left + innerW, top + innerH)
        }

        for (row in 0 until safeRows) {
            for (col in 0 until safeCols) {
                if (isWidgetCell(col, row)) continue
                val rect = cellRect(col, row)
                if (rect.contains(position)) {
                    val slotIdx = row * safeCols + col
                    if (!isOccupied(slotIdx)) {
                        return HomeAppDropResolution(
                            target = HomeDropTarget.HomeSlot(pageIndex, slotIdx),
                            isDirectOccupiedHit = false
                        )
                    }
                    val actualBounds = slotBounds[HomeDropTarget.HomeSlot(pageIndex, slotIdx)]
                        ?.takeIf { it.width > 0f && it.height > 0f }
                        ?: rect
                    if (isCoreIconHit(actualBounds, position)) {
                        return HomeAppDropResolution(
                            target = HomeDropTarget.HomeSlot(pageIndex, slotIdx),
                            isDirectOccupiedHit = true
                        )
                    }
                    val nearestFree = freeSlots.minByOrNull { idx ->
                        distSq(cellRect(idx % safeCols, idx / safeCols).center, position)
                    }
                    return HomeAppDropResolution(
                        target = HomeDropTarget.HomeSlot(pageIndex, nearestFree ?: slotIdx),
                        isDirectOccupiedHit = false
                    )
                }
            }
        }

        val nearestFree = freeSlots.minByOrNull { idx ->
            distSq(cellRect(idx % safeCols, idx / safeCols).center, position)
        }
        val fallbackSlot = nearestFree ?: (0 until capacity).firstOrNull { idx ->
            !isWidgetCell(idx % safeCols, idx / safeCols)
        } ?: (capacity - 1)
        return HomeAppDropResolution(
            target = HomeDropTarget.HomeSlot(pageIndex, fallbackSlot),
            isDirectOccupiedHit = false
        )
    }

    val validHomeSlots = slotBounds.entries.filter { (key, rect) ->
        key is HomeDropTarget.HomeSlot &&
            key.pageIndex == pageIndex &&
            key.index in 0 until capacity &&
            !isWidgetCell(key.index % safeCols, key.index / safeCols) &&
            rect.width > 0f &&
            rect.height > 0f
    }

    val exactSlot = validHomeSlots.firstOrNull { (_, rect) -> rect.contains(position) }
    if (exactSlot != null) {
        val slotIdx = (exactSlot.key as HomeDropTarget.HomeSlot).index
        if (!isOccupied(slotIdx)) {
            return HomeAppDropResolution(
                target = HomeDropTarget.HomeSlot(pageIndex, slotIdx),
                isDirectOccupiedHit = false
            )
        }
        if (isCoreIconHit(exactSlot.value, position)) {
            return HomeAppDropResolution(
                target = HomeDropTarget.HomeSlot(pageIndex, slotIdx),
                isDirectOccupiedHit = true
            )
        }
    }

    val nearestFreeFromBounds = validHomeSlots
        .filter { (key, _) -> (key as HomeDropTarget.HomeSlot).index in freeSlots }
        .minByOrNull { (_, rect) -> distSq(rect.center, position) }
        ?.key as? HomeDropTarget.HomeSlot

    val fallbackIdx = nearestFreeFromBounds?.index
        ?: freeSlots.firstOrNull()
        ?: (0 until capacity).firstOrNull { idx -> !isWidgetCell(idx % safeCols, idx / safeCols) }
        ?: (capacity - 1)

    return HomeAppDropResolution(
        target = HomeDropTarget.HomeSlot(pageIndex, fallbackIdx),
        isDirectOccupiedHit = false
    )
}

fun resolveDockDropTarget(
    position: Offset,
    dockContainerBounds: Rect?,
    dockSlotBounds: Map<HomeDropTarget.DockSlot, Rect>,
    dockCols: Int,
    verticalPaddingPx: Float
): HomeDropTarget.DockSlot? {
    val safeCols = dockCols.coerceIn(3, 12)
    val directSlotHit = dockSlotBounds.entries.firstOrNull { (_, rect) ->
        position.x >= (rect.left - 12f) &&
            position.x <= (rect.right + 12f) &&
            position.y >= (rect.top - verticalPaddingPx) &&
            position.y <= (rect.bottom + verticalPaddingPx)
    }?.key
    if (directSlotHit != null) return directSlotHit

    val container = dockContainerBounds ?: return null
    val inDockBand = position.y >= (container.top - verticalPaddingPx) &&
        position.x >= (container.left - 32f) &&
        position.x <= (container.right + 32f)
    if (!inDockBand) return null

    if (dockSlotBounds.isNotEmpty()) {
        return dockSlotBounds.entries.minByOrNull { (_, rect) ->
            kotlin.math.abs(rect.center.x - position.x)
        }?.key
    }
    val width = container.width.coerceAtLeast(1f)
    val fraction = ((position.x - container.left) / width).coerceIn(0f, 0.999f)
    return HomeDropTarget.DockSlot((fraction * safeCols).toInt().coerceIn(0, safeCols - 1))
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    pageIndex: Int,
    pageSlots: List<String>,
    pageWidgets: List<HomeWidgetItem>,
    preferences: LauncherPreferences,
    appsByKey: Map<String, LauncherAppInfo>,
    externalIconMap: Map<String, Drawable>,
    widgetController: AppWidgetController,
    bottomClearanceDp: Dp,
    onLaunchApp: (LauncherAppInfo) -> Unit,
    onLongPressApp: (LauncherAppInfo, Offset) -> Unit,
    onLongPressAppWithBounds: ((LauncherAppInfo, Offset, Rect?) -> Unit)? = null,
    contextMenuAppKey: AppKey? = null,
    onRemoveContextApp: ((LauncherAppInfo) -> Unit)? = null,
    onOpenHomeFolder: (HomeFolderItem) -> Unit,
    onLongPressHomeFolder: (HomeFolderItem, Rect?) -> Unit,
    onLongPressEmptySpace: () -> Unit,
    onDoubleTapEmptySpace: () -> Unit,
    onGoogleSearchClick: () -> Unit,
    onUpdateQuickNote: (String) -> Unit,
    onUpdateWidget: (HomeWidgetItem) -> Unit = {},
    onClearQuickNote: () -> Unit = { onUpdateQuickNote("") },
    onSetWidgetGridBounds: (widgetId: String, pageIndex: Int, cellCol: Int, cellRow: Int, colSpan: Int, rowSpan: Int) -> Unit,
    onToggleWidgetBackground: (HomeWidgetItem) -> Unit,
    onOpenWidgetBackground: (HomeWidgetItem, Rect?) -> Unit = { _, _ -> },
    onRemoveWidgetBackground: (HomeWidgetItem) -> Unit = {},
    onSyncBackgrounds: () -> Unit = {},
    onOpenWidgetSettings: (HomeWidgetItem) -> Unit,
    onRemoveWidget: (HomeWidgetItem) -> Unit,
    onAnyWidgetEditingChanged: (Boolean) -> Unit = {},
    draggingApp: LauncherAppInfo? = null,
    draggingFolder: HomeFolderItem? = null,
    draggingWidget: HomeWidgetItem? = null,
    isDraggingFromDrawer: Boolean = false,
    dragPositionInRoot: Offset? = null,
    dockContainerBounds: Rect? = null,
    dockSlotBounds: Map<HomeDropTarget.DockSlot, Rect> = emptyMap(),
    onStartAppDrag: (LauncherAppInfo, Offset) -> Unit = { _, _ -> },
    onUpdateAppDrag: (Offset) -> Unit = {},
    onEndAppDrag: (cancelled: Boolean) -> Unit = {},
    onStartFolderDrag: (HomeFolderItem, Offset) -> Unit = { _, _ -> },
    onUpdateFolderDrag: (Offset) -> Unit = {},
    onEndFolderDrag: (Offset) -> Unit = {},
    onStartWidgetDrag: (HomeWidgetItem, Offset) -> Unit = { _, _ -> },
    onUpdateWidgetDrag: (Offset) -> Unit = {},
    onEndWidgetDrag: (cancelled: Boolean) -> Unit = {},
    onHoveredDropTargetChanged: (HomeDropTarget?) -> Unit = {},
    onHoveredWidgetDropChanged: (pageIndex: Int, col: Int, row: Int, collides: Boolean) -> Unit = { _, _, _, _ -> },
    onWidgetGridMetricsChanged: (HomeWidgetGridMetrics) -> Unit = {},
    onHomeSlotBoundsChanged: (pageIndex: Int, target: HomeDropTarget.HomeSlot, rect: Rect?) -> Unit = { _, _, _ -> },
    isActivePage: Boolean = true,
    isPagerSettled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val cols = preferences.gridColumns.coerceIn(3, 8)
    val maxRows = preferences.gridRows.coerceIn(4, 8)
    val capacity = cols * maxRows

    val slotTokens = remember(pageSlots, capacity) {
        List(capacity) { idx -> pageSlots.getOrNull(idx)?.takeIf { it.isNotBlank() } }
    }

    val slotBoundsMap = remember(pageIndex) { HashMap<HomeDropTarget, Rect>() }
    val widgetBoundsMap = remember(pageIndex) { HashMap<String, Rect>() }
    val gridBoundsRef = remember(pageIndex) { object { var value: Rect? = null } }
    val currentGridMetricsRef = remember(pageIndex) { object { var value: HomeWidgetGridMetrics? = null } }
    val gridLayoutParamsRef = remember(pageIndex) {
        object {
            var gridMarginHPx = 0f
            var gridMarginTopPx = 0f
            var cellWPx = 0f
            var cellHPx = 0f
            var cellInnerWPx = 0f
            var cellInnerHPx = 0f
            var cols = 4
            var maxRows = 5
        }
    }
    val latestOnWidgetGridMetricsChanged by rememberUpdatedState(onWidgetGridMetricsChanged)
    val latestOnHomeSlotBoundsChanged by rememberUpdatedState(onHomeSlotBoundsChanged)
    fun publishGridMetrics(bounds: Rect?) {
        if (!isActivePage || !isPagerSettled) return
        val b = bounds ?: return
        val p = gridLayoutParamsRef
        if (p.cellWPx > 0f && p.cellHPx > 0f) {
            val metrics = HomeWidgetGridMetrics(
                pageIndex = pageIndex,
                gridBoundsInRoot = b,
                gridMarginHPx = p.gridMarginHPx,
                gridMarginTopPx = p.gridMarginTopPx,
                cellWPx = p.cellWPx,
                cellHPx = p.cellHPx,
                cols = p.cols,
                maxRows = p.maxRows,
                cellInnerWPx = p.cellInnerWPx,
                cellInnerHPx = p.cellInnerHPx
            )
            currentGridMetricsRef.value = metrics
            latestOnWidgetGridMetricsChanged(metrics)
        }
    }
    LaunchedEffect(isActivePage, isPagerSettled) {
        if (isActivePage && isPagerSettled) {
            publishGridMetrics(gridBoundsRef.value)
        }
    }
    val isDraggingAppOrFolder = draggingApp != null || draggingFolder != null
    val isDragging = isDraggingAppOrFolder || draggingWidget != null
    var childTouchActive by remember { mutableStateOf(false) }
    var editingWidgetId by remember(pageIndex) { mutableStateOf<String?>(null) }
    var resizingWidgetId by remember(pageIndex) { mutableStateOf<String?>(null) }
    var draggingWidgetId by remember(pageIndex) { mutableStateOf<String?>(null) }
    val liveResizePreviews = remember(pageIndex) { mutableStateMapOf<String, WidgetGridBounds>() }

    LaunchedEffect(pageIndex, cols, maxRows, pageWidgets, slotTokens) {
        val validKeys = buildSet {
            for (rowIdx in 0 until maxRows) {
                for (colIdx in 0 until cols) {
                    if (pageWidgets.none { it.occupiesCell(colIdx, rowIdx, cols, maxRows) }) {
                        add(HomeDropTarget.HomeSlot(pageIndex, rowIdx * cols + colIdx))
                    }
                }
            }
        }
        slotBoundsMap.keys.toList().forEach { key ->
            if (key !in validKeys) {
                slotBoundsMap.remove(key)
                if (key is HomeDropTarget.HomeSlot) {
                    latestOnHomeSlotBoundsChanged(pageIndex, key, null)
                }
            }
        }
    }

    // Clear editing state if the active widget was removed or home layout was locked
    LaunchedEffect(pageWidgets, preferences.homeLayoutLocked) {
        if (preferences.homeLayoutLocked) {
            editingWidgetId = null
            resizingWidgetId = null
            draggingWidgetId = null
            liveResizePreviews.clear()
        } else if (editingWidgetId != null && pageWidgets.none { it.id == editingWidgetId }) {
            editingWidgetId = null
            resizingWidgetId = null
            draggingWidgetId = null
        }
    }

    val anyWidgetEditing = editingWidgetId != null || resizingWidgetId != null

    LaunchedEffect(anyWidgetEditing) {
        onAnyWidgetEditingChanged(anyWidgetEditing)
    }

    val firstEmptyHomeSlot = remember(slotTokens, pageWidgets, cols, maxRows) {
        (0 until capacity).firstOrNull { idx ->
            val col = idx % cols
            val row = idx / cols
            slotTokens[idx] == null && pageWidgets.none { it.occupiesCell(col, row, cols, maxRows) }
        } ?: (capacity - 1)
    }

    val dockHitPaddingPx = with(LocalDensity.current) { 24.dp.toPx() }
    val dockCols = preferences.dockColumns.coerceIn(3, 12)

    val hoveredDropResolution = remember(
        isActivePage,
        isDraggingAppOrFolder,
        isDraggingFromDrawer,
        draggingApp?.key,
        draggingFolder,
        dragPositionInRoot,
        dockContainerBounds,
        dockSlotBounds,
        dockCols,
        dockHitPaddingPx,
        pageSlots,
        pageWidgets,
        cols,
        maxRows,
        pageIndex
    ) {
        if (!isActivePage || !isDraggingAppOrFolder || dragPositionInRoot == null) {
            null
        } else {
            val dockHit = if (draggingFolder == null && preferences.showDock) {
                resolveDockDropTarget(
                    position = dragPositionInRoot,
                    dockContainerBounds = dockContainerBounds,
                    dockSlotBounds = dockSlotBounds,
                    dockCols = dockCols,
                    verticalPaddingPx = dockHitPaddingPx
                )
            } else {
                null
            }
            if (dockHit != null) {
                dockHit to false
            } else {
                val resolved = resolveHomeAppDropTarget(
                    position = dragPositionInRoot,
                    pageIndex = pageIndex,
                    pageSlots = pageSlots,
                    pageWidgets = pageWidgets,
                    cols = cols,
                    maxRows = maxRows,
                    gridMetrics = currentGridMetricsRef.value,
                    slotBounds = slotBoundsMap,
                    draggedAppKeySerialized = if (!isDraggingFromDrawer) draggingApp?.key?.serialized() else null,
                    isTokenRendered = { token ->
                        val fid = HomeFolderItem.folderIdFromSlot(token)
                        if (fid != null) preferences.homeFolders.containsKey(fid) else appsByKey.containsKey(token)
                    }
                )
                resolved.target to resolved.isDirectOccupiedHit
            }
        }
    }
    val hoveredDropTarget = hoveredDropResolution?.first

    LaunchedEffect(isActivePage, hoveredDropTarget) {
        if (isActivePage) {
            onHoveredDropTargetChanged(hoveredDropTarget)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag(if (pageIndex == 0) "home_screen_root" else "home_screen_page_$pageIndex"),
        contentAlignment = Alignment.TopCenter
    ) {
        val adaptive = remember(maxWidth, maxHeight) {
            calculateAdaptiveLayoutMetrics(maxWidth, maxHeight)
        }

        // Dedicated background hit-catcher layer: ONLY empty wallpaper touches reach here!
        Box(
            modifier = Modifier
                .fillMaxSize()
                .combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        editingWidgetId = null
                        resizingWidgetId = null
                    },
                    onLongClick = {
                        if (!preferences.homeLayoutLocked && !childTouchActive && !anyWidgetEditing && !isDragging) {
                            onLongPressEmptySpace()
                        }
                    },
                    onDoubleClick = {
                        if (!childTouchActive && !anyWidgetEditing && !isDragging) {
                            onDoubleTapEmptySpace()
                        }
                    }
                )
                .testTag(if (pageIndex == 0) "home_wallpaper_background" else "home_wallpaper_background_$pageIndex")
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .widthIn(max = adaptive.homeCanvasMaxWidth)
                .padding(bottom = bottomClearanceDp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Persistent Search Bar at Top of Screen (when configured)
            if (preferences.persistentSearchBarEnabled && preferences.searchBarPosition == SearchBarPosition.TOP) {
                Spacer(modifier = Modifier.height(if (adaptive.isTablet) 14.dp else 10.dp))
                PersistentGoogleSearchBar(
                    preferences = preferences,
                    onClick = onGoogleSearchClick,
                    modifier = Modifier
                        .padding(horizontal = adaptive.homeGridMarginH)
                        .widthIn(max = adaptive.homeSearchBarMaxWidth)
                        .testTag("home_search_bar_top")
                )
            }

            // Fixed, non-scrolling Home Grid hosting widgets, apps, and Home folders.
            // Margins are applied to child offsets (not BoxWithConstraints itself) so widget corner
            // resize handles remain 100% inside BoxWithConstraints's hit-test bounds even on edge widgets.
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .onGloballyPositioned { coords ->
                        val bounds = coords.boundsInRoot()
                        gridBoundsRef.value = bounds
                        publishGridMetrics(bounds)
                    }
                    .testTag(
                        when {
                            isDragging && pageIndex == 0 -> "home_drag_drop_zone"
                            isDragging -> "home_drag_drop_zone_$pageIndex"
                            pageIndex == 0 -> "home_fixed_grid"
                            else -> "home_fixed_grid_$pageIndex"
                        }
                    )
            ) {
                val gridMarginH = adaptive.homeGridMarginH
                val gridMarginTop = adaptive.homeGridMarginV
                val gridMarginBottom = adaptive.homeGridMarginV
                val gapX = adaptive.adaptiveHomeGapX(cols)
                val gapY = adaptive.adaptiveHomeGapY(maxRows)
                val gridInnerW = (maxWidth - gridMarginH * 2).coerceAtLeast(160.dp)
                val gridInnerH = (maxHeight - gridMarginTop - gridMarginBottom).coerceAtLeast(180.dp)
                val cellW = ((gridInnerW - gapX * (cols - 1)) / cols).coerceAtLeast(36.dp)
                val cellH = ((gridInnerH - gapY * (maxRows - 1)) / maxRows).coerceAtLeast(48.dp)
                val density = LocalDensity.current
                val cellWPx = with(density) { (cellW + gapX).toPx() }
                val cellHPx = with(density) { (cellH + gapY).toPx() }
                val cellInnerWPx = with(density) { cellW.toPx() }
                val cellInnerHPx = with(density) { cellH.toPx() }
                val gridMarginHPx = with(density) { gridMarginH.toPx() }
                val gridMarginTopPx = with(density) { gridMarginTop.toPx() }

                gridLayoutParamsRef.gridMarginHPx = gridMarginHPx
                gridLayoutParamsRef.gridMarginTopPx = gridMarginTopPx
                gridLayoutParamsRef.cellWPx = cellWPx
                gridLayoutParamsRef.cellHPx = cellHPx
                gridLayoutParamsRef.cellInnerWPx = cellInnerWPx
                gridLayoutParamsRef.cellInnerHPx = cellInnerHPx
                gridLayoutParamsRef.cols = cols
                gridLayoutParamsRef.maxRows = maxRows

                LaunchedEffect(
                    pageIndex,
                    gridMarginHPx,
                    gridMarginTopPx,
                    cellWPx,
                    cellHPx,
                    cellInnerWPx,
                    cellInnerHPx,
                    cols,
                    maxRows
                ) {
                    publishGridMetrics(gridBoundsRef.value)
                }

                val hoveredWidgetCell = remember(
                    isActivePage,
                    draggingWidget,
                    dragPositionInRoot,
                    cellWPx,
                    cellHPx,
                    gridMarginHPx,
                    gridMarginTopPx,
                    cols,
                    maxRows,
                    pageWidgets
                ) {
                    val w = draggingWidget
                    val pos = dragPositionInRoot
                    val bounds = gridBoundsRef.value
                    if (!isActivePage || w == null || pos == null || bounds == null || cellWPx <= 0f || cellHPx <= 0f) {
                        null
                    } else {
                        val wCols = w.colSpan.coerceIn(1, cols)
                        val wRows = w.rowSpan.coerceIn(1, maxRows)
                        val relX = pos.x - bounds.left - gridMarginHPx
                        val relY = pos.y - bounds.top - gridMarginTopPx
                        val targetCol = ((relX / cellWPx) - (wCols / 2f)).roundToInt()
                            .coerceIn(0, (cols - wCols).coerceAtLeast(0))
                        val targetRow = ((relY / cellHPx) - (wRows / 2f)).roundToInt()
                            .coerceIn(0, (maxRows - wRows).coerceAtLeast(0))
                        val collides = pageWidgets.any { other ->
                            other.id != w.id && other.overlapsRect(targetCol, targetRow, wCols, wRows, cols, maxRows)
                        }
                        Triple(targetCol, targetRow, collides)
                    }
                }

                LaunchedEffect(isActivePage, draggingWidget?.id, hoveredWidgetCell) {
                    if (isActivePage && draggingWidget != null && hoveredWidgetCell != null) {
                        onHoveredWidgetDropChanged(
                            pageIndex,
                            hoveredWidgetCell.first,
                            hoveredWidgetCell.second,
                            hoveredWidgetCell.third
                        )
                    }
                }

                // 0. Subtle full-grid cell guides whenever a widget is being moved or resized on the grid
                if (anyWidgetEditing || draggingWidget != null) {
                    for (rowIdx in 0 until maxRows) {
                        for (colIdx in 0 until cols) {
                            val offsetX = gridMarginH + (cellW + gapX) * colIdx
                            val offsetY = gridMarginTop + (cellH + gapY) * rowIdx
                            Box(
                                modifier = Modifier
                                    .zIndex(0f)
                                    .offset(x = offsetX, y = offsetY)
                                    .size(width = cellW, height = cellH)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.08f))
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                            )
                        }
                    }
                }

                // 1. App and Home Folder cells on the grid (skip cells occupied by widgets)
                for (rowIdx in 0 until maxRows) {
                    for (colIdx in 0 until cols) {
                        val occupiedByWidget = pageWidgets.any { w ->
                            w.occupiesCell(colIdx, rowIdx, cols, maxRows)
                        }
                        if (occupiedByWidget) continue

                        val slotIdx = rowIdx * cols + colIdx
                        val target = HomeDropTarget.HomeSlot(pageIndex, slotIdx)
                        val rawToken = slotTokens[slotIdx]
                        val folderId = HomeFolderItem.folderIdFromSlot(rawToken)
                        val homeFolder = folderId?.let { preferences.homeFolders[it] }
                        val app = if (folderId == null && rawToken != null) appsByKey[rawToken] else null
                        val isHovered = isDraggingAppOrFolder && hoveredDropTarget == target
                        val offsetX = gridMarginH + (cellW + gapX) * colIdx
                        val offsetY = gridMarginTop + (cellH + gapY) * rowIdx

                        val homeLabelReserve = if (preferences.showAppLabelsHome && !preferences.themeHideText) {
                            (preferences.effectiveHomeLabelSizeSp * 1.65f + 10f)
                        } else {
                            8f
                        }
                        val cellMaxIcon = minOf(
                            cellH.value - homeLabelReserve,
                            cellW.value - 2f
                        ).toInt().coerceIn(32, adaptive.homeIconMaxSizeDp)
                        val maxIconForCell = preferences.iconSizeDp
                            .coerceIn(32, cellMaxIcon)

                        if (homeFolder != null) {
                            val folderApps = homeFolder.appKeys.mapNotNull { appsByKey[it] }
                            val isBeingDragged = draggingFolder?.id == homeFolder.id
                            val isMergeHover = isHovered && draggingApp != null

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .offset(x = offsetX, y = offsetY)
                                    .size(width = cellW, height = cellH)
                                    .testTag("home_slot_$slotIdx")
                                    .onGloballyPositioned { coords ->
                                        val rect = coords.boundsInRoot()
                                        slotBoundsMap[target] = rect
                                        if (isActivePage && isPagerSettled) {
                                            latestOnHomeSlotBoundsChanged(pageIndex, target, rect)
                                        }
                                    }
                                    .then(
                                        if (isDraggingAppOrFolder) {
                                            Modifier
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(
                                                    if (isHovered) {
                                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.14f)
                                                    }
                                                )
                                                .border(
                                                    width = if (isMergeHover) 2.5.dp else if (isHovered) 2.dp else 1.dp,
                                                    color = if (isHovered) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)
                                                    },
                                                    shape = RoundedCornerShape(18.dp)
                                                )
                                        } else {
                                            Modifier
                                        }
                                    )
                            ) {
                                HomeFolderGridTile(
                                    folder = homeFolder,
                                    apps = folderApps,
                                    preferences = preferences,
                                    externalIconMap = externalIconMap,
                                    isDropTarget = isMergeHover,
                                    isBeingDragged = isBeingDragged,
                                    onOpen = { onOpenHomeFolder(homeFolder) },
                                    onLongPressMenu = { _ -> onLongPressHomeFolder(homeFolder, slotBoundsMap[target]) },
                                    onStartDrag = { pos -> onStartFolderDrag(homeFolder, pos) },
                                    onDragMove = onUpdateFolderDrag,
                                    onDragEnd = onEndFolderDrag,
                                    onChildTouchChanged = { active -> childTouchActive = active },
                                    maxFolderSizeDp = cellMaxIcon,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        } else if (app != null) {
                            val override = preferences.appOverrides[app.key.serialized()]
                            val displayLabel = override?.customLabel ?: app.label
                            val externalDrawable = externalIconMap["ComponentInfo{${app.key.packageName}/${app.key.activityName}}"]
                                ?: externalIconMap[app.key.packageName]
                            val isBeingDragged = draggingApp?.key == app.key
                            val isFolderMergeTarget = isHovered &&
                                draggingApp != null &&
                                !isBeingDragged &&
                                hoveredDropResolution.second

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .offset(x = offsetX, y = offsetY)
                                    .size(width = cellW, height = cellH)
                                    .testTag("home_slot_$slotIdx")
                                    .onGloballyPositioned { coords ->
                                        val rect = coords.boundsInRoot()
                                        slotBoundsMap[target] = rect
                                        if (isActivePage && isPagerSettled) {
                                            latestOnHomeSlotBoundsChanged(pageIndex, target, rect)
                                        }
                                    }
                                    .then(
                                        if (isDraggingAppOrFolder) {
                                            Modifier
                                                .clip(RoundedCornerShape(if (isFolderMergeTarget) 22.dp else 16.dp))
                                                .background(
                                                    if (isFolderMergeTarget) {
                                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f)
                                                    } else if (isHovered) {
                                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.14f)
                                                    }
                                                )
                                                .border(
                                                    width = if (isFolderMergeTarget) 2.5.dp else if (isHovered) 2.dp else 1.dp,
                                                    color = if (isHovered) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)
                                                    },
                                                    shape = RoundedCornerShape(if (isFolderMergeTarget) 22.dp else 16.dp)
                                                )
                                        } else {
                                            Modifier
                                        }
                                    )
                            ) {
                                HomeAppTile(
                                    app = app,
                                    displayLabel = displayLabel,
                                    preferences = preferences,
                                    override = override,
                                    externalDrawable = externalDrawable,
                                    showLabel = preferences.showAppLabelsHome && !preferences.themeHideText,
                                    showRemoveButton = !preferences.homeLayoutLocked && isActivePage && contextMenuAppKey == app.key && onRemoveContextApp != null,
                                    allowEditAndDrag = !preferences.homeLayoutLocked,
                                    onRemoveClick = { onRemoveContextApp?.invoke(app) },
                                    onClick = { onLaunchApp(app) },
                                    onLongClick = { anchor -> onLongPressApp(app, anchor) },
                                    onLongClickWithBounds = { anchor, iconBounds ->
                                        onLongPressAppWithBounds?.invoke(app, anchor, iconBounds)
                                            ?: onLongPressApp(app, anchor)
                                    },
                                    onStartDrag = onStartAppDrag,
                                    onUpdateDrag = onUpdateAppDrag,
                                    onEndDrag = onEndAppDrag,
                                    onChildTouchChanged = { active -> childTouchActive = active },
                                    iconSizeDpOverride = maxIconForCell,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            alpha = if (isBeingDragged) 0.22f else 1f
                                            val mergeScale = if (isFolderMergeTarget) 1.08f else 1f
                                            scaleX = mergeScale
                                            scaleY = mergeScale
                                        }
                                )
                            }
                        } else if (isDraggingAppOrFolder) {
                            val isFirstEmpty = slotIdx == firstEmptyHomeSlot
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .offset(x = offsetX, y = offsetY)
                                    .size(width = cellW, height = cellH)
                                    .testTag("home_slot_$slotIdx")
                                    .onGloballyPositioned { coords ->
                                        if (isDraggingAppOrFolder) {
                                            val rect = coords.boundsInRoot()
                                            slotBoundsMap[target] = rect
                                            if (isActivePage && isPagerSettled) {
                                                latestOnHomeSlotBoundsChanged(pageIndex, target, rect)
                                            }
                                        }
                                    }
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        when {
                                            isHovered -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                            isFirstEmpty -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.28f)
                                            isDragging -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.14f)
                                            else -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.08f)
                                        }
                                    )
                                    .border(
                                        width = if (isHovered) 2.dp else 1.dp,
                                        color = when {
                                            isHovered -> MaterialTheme.colorScheme.primary
                                            isFirstEmpty -> MaterialTheme.colorScheme.outline.copy(alpha = 0.52f)
                                            isDragging -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
                                        },
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .then(if (isFirstEmpty) Modifier.testTag("home_drop_new_slot") else Modifier)
                            ) {
                                if (isHovered || isFirstEmpty) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = "Drop item here",
                                        tint = if (isHovered) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Grid-placed Widgets rendered directly onto their (cellCol, cellRow, colSpan, rowSpan) bounding boxes
                pageWidgets.forEach { widget ->
                    key(widget.id) {
                        val safeCol = widget.cellCol.coerceIn(0, cols - 1)
                        val safeRow = widget.cellRow.coerceIn(0, maxRows - 1)
                        val safeColSpan = widget.colSpan.coerceIn(1, cols - safeCol)
                        val safeRowSpan = widget.rowSpan.coerceIn(1, maxRows - safeRow)
                        val widgetX = gridMarginH + (cellW + gapX) * safeCol
                        val widgetY = gridMarginTop + (cellH + gapY) * safeRow
                        val widgetW = cellW * safeColSpan + gapX * (safeColSpan - 1)
                        val widgetH = cellH * safeRowSpan + gapY * (safeRowSpan - 1)

                        val isThisWidgetEditing = editingWidgetId == widget.id
                        val isThisWidgetResizing = resizingWidgetId == widget.id
                        val handleInset = if (isThisWidgetEditing || isThisWidgetResizing) 16.dp else 0.dp
                        val otherPageWidgets = remember(pageWidgets, widget.id) {
                            pageWidgets.filter { it.id != widget.id }
                        }

                        Box(
                            modifier = Modifier
                                .zIndex(if (isThisWidgetEditing || isThisWidgetResizing) 10f else 1f)
                                .offset(x = widgetX - handleInset, y = widgetY - handleInset)
                                .size(width = widgetW + handleInset * 2, height = widgetH + handleInset * 2)
                                .onGloballyPositioned { coords ->
                                    widgetBoundsMap[widget.id] = coords.boundsInRoot()
                                }
                        ) {
                            HomeWidgetCard(
                                widget = widget,
                                otherPageWidgets = otherPageWidgets,
                                preferences = preferences,
                                widgetController = widgetController,
                                quickNoteText = preferences.quickNoteText,
                                gridCols = cols,
                                gridRows = maxRows,
                                cellWidthPx = cellWPx,
                                cellHeightPx = cellHPx,
                                isEditing = isThisWidgetEditing,
                                isResizing = isThisWidgetResizing,
                                isBeingDraggedGlobally = draggingWidget?.id == widget.id,
                                onEnterEditMode = {
                                    editingWidgetId = widget.id
                                    resizingWidgetId = null
                                },
                                onUpdateQuickNote = onUpdateQuickNote,
                                onUpdateWidget = onUpdateWidget,
                                onClearQuickNote = onClearQuickNote,
                                onSetGridBounds = { col, row, cSpan, rSpan ->
                                    onSetWidgetGridBounds(widget.id, pageIndex, col, row, cSpan, rSpan)
                                },
                                onDraggingStateChanged = { dragging ->
                                    draggingWidgetId = if (dragging) widget.id else if (draggingWidgetId == widget.id) null else draggingWidgetId
                                },
                                onStartWidgetDrag = { draggedWidget, rootPos ->
                                    editingWidgetId = null
                                    resizingWidgetId = null
                                    onStartWidgetDrag(draggedWidget, rootPos)
                                },
                                onUpdateWidgetDrag = onUpdateWidgetDrag,
                                onEndWidgetDrag = onEndWidgetDrag,
                                onLiveResizePreviewChanged = { preview ->
                                    if (preview != null) {
                                        liveResizePreviews[widget.id] = preview
                                    } else {
                                        liveResizePreviews.remove(widget.id)
                                    }
                                },
                                contentInset = handleInset
                            )
                        }
                    }
                }

                // 2b. Live grid-snap preview outline while dragging a widget (same-page or cross-page)
                if (draggingWidget != null && hoveredWidgetCell != null) {
                    val (previewCol, previewRow, collides) = hoveredWidgetCell
                    val previewColSpan = draggingWidget.colSpan.coerceIn(1, cols - previewCol)
                    val previewRowSpan = draggingWidget.rowSpan.coerceIn(1, maxRows - previewRow)
                    val previewX = gridMarginH + (cellW + gapX) * previewCol
                    val previewY = gridMarginTop + (cellH + gapY) * previewRow
                    val previewW = cellW * previewColSpan + gapX * (previewColSpan - 1)
                    val previewH = cellH * previewRowSpan + gapY * (previewRowSpan - 1)
                    val previewShape = RoundedCornerShape(draggingWidget.cornerRadiusDp.coerceIn(0, 36).dp)
                    val previewColor = if (collides) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                    Box(
                        modifier = Modifier
                            .zIndex(11f)
                            .offset(x = previewX, y = previewY)
                            .size(width = previewW, height = previewH)
                            .clip(previewShape)
                            .background(previewColor.copy(alpha = 0.16f))
                            .border(
                                width = 2.5.dp,
                                color = previewColor,
                                shape = previewShape
                            )
                            .testTag("widget_drag_target_frame")
                    )
                }

                // 3. Live grid-snap preview outline while holding and dragging any widget corner handle
                liveResizePreviews.forEach { (widgetId, preview) ->
                    val widgetCornerRadius = pageWidgets.firstOrNull { it.id == widgetId }
                        ?.cornerRadiusDp?.coerceIn(0, 36) ?: 22
                    val previewCol = preview.col.coerceIn(0, cols - 1)
                    val previewRow = preview.row.coerceIn(0, maxRows - 1)
                    val previewColSpan = preview.colSpan.coerceIn(1, cols - previewCol)
                    val previewRowSpan = preview.rowSpan.coerceIn(1, maxRows - previewRow)
                    val previewX = gridMarginH + (cellW + gapX) * previewCol
                    val previewY = gridMarginTop + (cellH + gapY) * previewRow
                    val previewW = cellW * previewColSpan + gapX * (previewColSpan - 1)
                    val previewH = cellH * previewRowSpan + gapY * (previewRowSpan - 1)
                    val previewShape = RoundedCornerShape(widgetCornerRadius.dp)

                    Box(
                        modifier = Modifier
                            .zIndex(12f)
                            .offset(x = previewX, y = previewY)
                            .size(width = previewW, height = previewH)
                            .clip(previewShape)
                            .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f))
                            .border(
                                width = 2.5.dp,
                                color = MaterialTheme.colorScheme.tertiary,
                                shape = previewShape
                            )
                            .testTag("widget_live_resize_frame")
                    )
                }

                // 4. Vertical widget action dropdown rendered directly in the Home Grid Box,
                // measured and positioned strictly outside the widget bounds so it never covers it.
                val editingWidget = editingWidgetId?.let { id -> pageWidgets.firstOrNull { it.id == id } }
                if (editingWidget != null && draggingWidgetId == null && draggingWidget == null && liveResizePreviews.isEmpty()) {
                    val safeCol = editingWidget.cellCol.coerceIn(0, cols - 1)
                    val safeRow = editingWidget.cellRow.coerceIn(0, maxRows - 1)
                    val safeColSpan = editingWidget.colSpan.coerceIn(1, cols - safeCol)
                    val safeRowSpan = editingWidget.rowSpan.coerceIn(1, maxRows - safeRow)
                    val widgetX = gridMarginH + (cellW + gapX) * safeCol
                    val widgetY = gridMarginTop + (cellH + gapY) * safeRow
                    val widgetW = cellW * safeColSpan + gapX * (safeColSpan - 1)
                    val widgetH = cellH * safeRowSpan + gapY * (safeRowSpan - 1)
                    val menuWidth = 216.dp
                    val gap = 10.dp
                    val edgePad = 6.dp
                    var measuredMenuHeightDp by remember(editingWidget.id) { mutableStateOf(0.dp) }
                    val effectiveMenuHeight = if (measuredMenuHeightDp > 0.dp) measuredMenuHeightDp else 284.dp

                    val spaceBelow = (maxHeight - edgePad - (widgetY + widgetH + gap)).coerceAtLeast(0.dp)
                    val spaceAbove = ((widgetY - gap) - edgePad).coerceAtLeast(0.dp)
                    val spaceRight = (maxWidth - 8.dp - (widgetX + widgetW + gap)).coerceAtLeast(0.dp)
                    val spaceLeft = ((widgetX - gap) - 8.dp).coerceAtLeast(0.dp)

                    val fitsBelow = spaceBelow >= effectiveMenuHeight
                    val fitsAbove = spaceAbove >= effectiveMenuHeight
                    val placeVertically = fitsBelow || fitsAbove || maxOf(spaceBelow, spaceAbove) >= 120.dp
                    val placeBelow = if (fitsBelow) {
                        true
                    } else if (fitsAbove) {
                        false
                    } else {
                        spaceBelow >= spaceAbove
                    }

                    val allowedMaxHeight: Dp
                    val barX: Dp
                    val barY: Dp
                    if (placeVertically) {
                        allowedMaxHeight = (if (placeBelow) spaceBelow else spaceAbove).coerceAtLeast(112.dp)
                        val clampedH = minOf(effectiveMenuHeight, allowedMaxHeight)
                        barY = if (placeBelow) {
                            widgetY + widgetH + gap
                        } else {
                            (widgetY - gap - clampedH).coerceAtLeast(edgePad)
                        }
                        barX = (widgetX + (widgetW - menuWidth) / 2f)
                            .coerceIn(8.dp, (maxWidth - menuWidth - 8.dp).coerceAtLeast(8.dp))
                    } else if (spaceRight >= menuWidth || spaceLeft >= menuWidth) {
                        allowedMaxHeight = (maxHeight - edgePad * 2).coerceAtLeast(120.dp)
                        val clampedH = minOf(effectiveMenuHeight, allowedMaxHeight)
                        barX = if (spaceRight >= spaceLeft) {
                            (widgetX + widgetW + gap).coerceAtMost((maxWidth - menuWidth - 8.dp).coerceAtLeast(8.dp))
                        } else {
                            (widgetX - gap - menuWidth).coerceAtLeast(8.dp)
                        }
                        barY = (widgetY + (widgetH - clampedH) / 2f)
                            .coerceIn(edgePad, (maxHeight - clampedH - edgePad).coerceAtLeast(edgePad))
                    } else {
                        // Full-screen widget fallback: pin cleanly to top/bottom edge with capped height
                        val preferBottom = spaceBelow >= spaceAbove
                        allowedMaxHeight = (maxHeight * 0.42f).coerceAtLeast(140.dp)
                        val clampedH = minOf(effectiveMenuHeight, allowedMaxHeight)
                        barX = (widgetX + (widgetW - menuWidth) / 2f)
                            .coerceIn(8.dp, (maxWidth - menuWidth - 8.dp).coerceAtLeast(8.dp))
                        barY = if (preferBottom) {
                            (maxHeight - clampedH - edgePad).coerceAtLeast(edgePad)
                        } else {
                            edgePad
                        }
                    }

                    Box(
                        modifier = Modifier
                            .zIndex(40f)
                            .offset(x = barX, y = barY)
                            .onSizeChanged { size ->
                                val hDp = with(density) { size.height.toDp() }
                                if (hDp > 0.dp && measuredMenuHeightDp == 0.dp) {
                                    measuredMenuHeightDp = hDp
                                } else if (hDp > 0.dp && hDp < allowedMaxHeight - 2.dp && kotlin.math.abs((hDp - measuredMenuHeightDp).value) > 1f) {
                                    measuredMenuHeightDp = hDp
                                }
                            }
                    ) {
                        WidgetEditActionBar(
                            widget = editingWidget,
                            isResizing = resizingWidgetId == editingWidget.id,
                            onToggleResize = {
                                resizingWidgetId = if (resizingWidgetId == editingWidget.id) null else editingWidget.id
                            },
                            onOpenBackgroundSettings = {
                                editingWidgetId = null
                                resizingWidgetId = null
                                onOpenWidgetBackground(editingWidget, widgetBoundsMap[editingWidget.id])
                            },
                            onRemoveBackground = {
                                editingWidgetId = null
                                resizingWidgetId = null
                                onRemoveWidgetBackground(editingWidget)
                            },
                            onToggleBackground = {
                                onToggleWidgetBackground(editingWidget)
                            },
                            onSyncBackgrounds = {
                                onSyncBackgrounds()
                            },
                            onOpenSettings = {
                                editingWidgetId = null
                                resizingWidgetId = null
                                onOpenWidgetSettings(editingWidget)
                            },
                            onRemove = {
                                editingWidgetId = null
                                resizingWidgetId = null
                                onRemoveWidget(editingWidget)
                            },
                            onDone = {
                                editingWidgetId = null
                                resizingWidgetId = null
                            },
                            maxHeight = allowedMaxHeight
                        )
                    }
                }
            }
        }

        // Left & Right Edge Drop Indicators while dragging to switch/create pages
        if (isDragging) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight(0.55f)
                    .width(12.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                                Color.Transparent
                            )
                        )
                    )
                    .testTag("home_edge_left_indicator")
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight(0.55f)
                    .width(12.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                            )
                        )
                    )
                    .testTag("home_edge_right_indicator")
            )
        }

        // Overlay drop hint banner while dragging
        val draggedName = draggingApp?.label ?: draggingFolder?.name ?: draggingWidget?.let { w ->
            w.providerLabel?.takeIf { it.isNotBlank() } ?: "widget"
        }
        if (draggedName != null) {
            val hintText = when {
                draggingWidget != null ->
                    "Move widget · Hold edge to switch pages"
                draggingApp != null && hoveredDropTarget is HomeDropTarget.DockSlot ->
                    "Release to pin to Dock"
                draggingApp != null && isDraggingFromDrawer ->
                    "Drop on Home or Dock · Hold edge to switch pages"
                draggingApp != null ->
                    "Drop on an app to make a folder · Hold edge for new page"
                else ->
                    "Move folder $draggedName · Hold edge for new page"
            }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp)
                    .testTag("home_drop_hint")
            ) {
                Text(
                    text = hintText,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }
}

/**
 * Stationary bottom bar (Page Indicators + Optional Drawer Arrow + Search Bar + Dock)
 * rendered OUTSIDE HorizontalPager so the Dock never moves when switching Home pages.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StationaryHomeBottomBar(
    activeHomePageIndex: Int,
    homePageCount: Int,
    preferences: LauncherPreferences,
    appsByKey: Map<String, LauncherAppInfo>,
    externalIconMap: Map<String, Drawable>,
    draggingApp: LauncherAppInfo?,
    hoveredDropTarget: HomeDropTarget?,
    onSelectHomePage: (Int) -> Unit,
    onOpenDrawerClick: () -> Unit,
    onGoogleSearchClick: () -> Unit,
    onCustomizeDock: (Rect?) -> Unit = {},
    onLaunchApp: (LauncherAppInfo) -> Unit,
    onLongPressApp: (LauncherAppInfo, Offset) -> Unit,
    onLongPressAppWithBounds: ((LauncherAppInfo, Offset, Rect?) -> Unit)? = null,
    contextMenuAppKey: AppKey? = null,
    onRemoveContextApp: ((LauncherAppInfo) -> Unit)? = null,
    onStartAppDrag: (LauncherAppInfo, Offset) -> Unit,
    onUpdateAppDrag: (Offset) -> Unit,
    onEndAppDrag: (cancelled: Boolean) -> Unit,
    onDockSlotBoundsChanged: (HomeDropTarget.DockSlot, Rect) -> Unit,
    onDockContainerBoundsChanged: (Rect?) -> Unit = {},
    initialDockPageIndex: Int = 0,
    onDockPageChanged: (Int) -> Unit = {},
    showDrawerPageDot: Boolean = false,
    isDrawerPageActive: Boolean = false,
    anyWidgetEditing: Boolean = false,
    onLongPressEmptySpace: () -> Unit = {},
    onDoubleTapEmptySpace: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDraggingApp = draggingApp != null
    val themeNavColor = if (preferences.dynamicColorEnabled) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onBackground
    }
    val navIndicatorColor = if (preferences.navAndPageDotsAutoInvert || preferences.navAndPageDotsColorHex == null) {
        themeNavColor
    } else {
        Color(preferences.navAndPageDotsColorHex)
    }
    val haptic = LocalHapticFeedback.current
    var dockBoundsInRoot by remember { mutableStateOf<Rect?>(null) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
                onLongClick = {
                    if (!preferences.homeLayoutLocked && !isDraggingApp && !anyWidgetEditing && !isDrawerPageActive) {
                        onLongPressEmptySpace()
                    }
                },
                onDoubleClick = {
                    if (!isDraggingApp && !anyWidgetEditing && !isDrawerPageActive) {
                        onDoubleTapEmptySpace()
                    }
                }
            )
            .testTag("stationary_home_bottom_bar"),
        contentAlignment = Alignment.BottomCenter
    ) {
        val adaptive = remember(maxWidth, maxHeight) {
            calculateAdaptiveLayoutMetrics(maxWidth, maxHeight)
        }
        val maxDockCols = if (adaptive.isTablet) 12 else 8
        val dockCols = preferences.dockColumns.coerceIn(3, maxDockCols)
        val dockMaxTotal = if (adaptive.isTablet) 24 else 14
        val dockApps = remember(preferences.dockKeys, appsByKey, dockMaxTotal) {
            preferences.dockKeys.mapNotNull { appsByKey[it] }.take(dockMaxTotal)
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = adaptive.homeCanvasMaxWidth)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = adaptive.homeDockOuterPaddingH)
                .padding(bottom = if (adaptive.isTablet) 14.dp else 10.dp)
        ) {
            if (preferences.showDrawerArrow) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenDrawerClick)
                        .testTag("open_drawer_pill")
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowUp,
                        contentDescription = stringResource(R.string.home_swipe_up_hint),
                        tint = navIndicatorColor.copy(alpha = 0.85f),
                        modifier = Modifier.size(if (adaptive.isTablet) 22.dp else 20.dp)
                    )
                }
            }

            if (preferences.feedPluginEnabled || homePageCount > 1 || showDrawerPageDot) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(if (adaptive.isTablet) 6.dp else 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(vertical = 2.dp)
                        .testTag("home_page_indicators")
                ) {
                    if (preferences.feedPluginEnabled) {
                        val isFeedActive = activeHomePageIndex == -1
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable { onSelectHomePage(-1) }
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                                .testTag("page_dot_feed_plugin")
                        ) {
                            val feedIconSize by animateDpAsState(
                                targetValue = if (isFeedActive) 15.dp else 12.dp,
                                animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
                                label = "feed_dot_size"
                            )
                            Image(
                                painter = painterResource(id = R.drawable.ic_google_g_logo),
                                contentDescription = "Google Feed",
                                colorFilter = if (isFeedActive) null else ColorFilter.tint(navIndicatorColor.copy(alpha = 0.50f)),
                                modifier = Modifier
                                    .size(feedIconSize)
                                    .testTag("page_dot_feed_google_icon")
                            )
                        }
                    }
                    for (idx in 0 until homePageCount) {
                        val isActive = !isDrawerPageActive && idx == activeHomePageIndex
                        val dotWidth by animateDpAsState(
                            targetValue = if (isActive) 18.dp else 6.dp,
                            animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
                            label = "home_page_dot_width_$idx"
                        )
                        val dotColor by animateColorAsState(
                            targetValue = if (isActive) {
                                navIndicatorColor.copy(alpha = 0.95f)
                            } else {
                                navIndicatorColor.copy(alpha = 0.42f)
                            },
                            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                            label = "home_page_dot_color_$idx"
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable { onSelectHomePage(idx) }
                                .padding(horizontal = 4.dp, vertical = 8.dp)
                                .testTag("page_dot_home_$idx")
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(dotWidth)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                        }
                    }
                    if (showDrawerPageDot) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable { onSelectHomePage(homePageCount) }
                                .padding(horizontal = 4.dp, vertical = 8.dp)
                                .testTag("page_dot_drawer")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Apps,
                                contentDescription = stringResource(R.string.home_swipe_up_hint),
                                tint = if (isDrawerPageActive) {
                                    navIndicatorColor.copy(alpha = 0.95f)
                                } else {
                                    navIndicatorColor.copy(alpha = 0.50f)
                                },
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }

            if (preferences.persistentSearchBarEnabled && preferences.searchBarPosition == SearchBarPosition.ABOVE_DOCK) {
                Spacer(modifier = Modifier.height(if (adaptive.isTablet) 6.dp else 4.dp))
                PersistentGoogleSearchBar(
                    preferences = preferences,
                    onClick = onGoogleSearchClick,
                    modifier = Modifier
                        .widthIn(max = adaptive.homeSearchBarMaxWidth)
                        .testTag("home_search_bar_above_dock")
                )
                Spacer(modifier = Modifier.height(if (adaptive.isTablet) 6.dp else 4.dp))
            }

            if (preferences.showDock && (dockApps.isNotEmpty() || isDraggingApp)) {
                Spacer(modifier = Modifier.height(4.dp))
                HomeDockView(
                    preferences = preferences,
                    dockApps = dockApps,
                    externalIconMap = externalIconMap,
                    dockCols = dockCols,
                    isDraggingApp = isDraggingApp,
                    draggingApp = draggingApp,
                    hoveredDropTarget = hoveredDropTarget,
                    contextMenuAppKey = contextMenuAppKey,
                    onRemoveContextApp = onRemoveContextApp,
                    onLaunchApp = onLaunchApp,
                    onLongPressApp = onLongPressApp,
                    onLongPressAppWithBounds = onLongPressAppWithBounds,
                    onStartAppDrag = onStartAppDrag,
                    onUpdateAppDrag = onUpdateAppDrag,
                    onEndAppDrag = onEndAppDrag,
                    onDockSlotBoundsChanged = onDockSlotBoundsChanged,
                    onDockContainerBoundsChanged = onDockContainerBoundsChanged,
                    onCustomizeDock = onCustomizeDock,
                    initialDockPageIndex = initialDockPageIndex,
                    onDockPageChanged = onDockPageChanged,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (preferences.persistentSearchBarEnabled && preferences.searchBarPosition == SearchBarPosition.UNDER_DOCK) {
                Spacer(modifier = Modifier.height(if (adaptive.isTablet) 10.dp else 8.dp))
                PersistentGoogleSearchBar(
                    preferences = preferences,
                    onClick = onGoogleSearchClick,
                    modifier = Modifier
                        .widthIn(max = adaptive.homeSearchBarMaxWidth)
                        .testTag("home_search_bar_under_dock")
                )
            }
        }
    }
}

fun resolveEffectiveDockIconSizeDp(
    preferences: LauncherPreferences,
    fullTrackSlotWidthDp: Float,
    labelExtraDp: Int,
    dockVerticalPaddingDp: Float = 8f,
    shelfBottomLiftDp: Float = 0f,
    minDp: Int = 36,
    maxDp: Int = 84
): Int {
    val maxFitWidthDp = (fullTrackSlotWidthDp - 2f).toInt().coerceIn(minDp, maxDp)
    if (!preferences.dockIconSizeAuto) {
        return preferences.dockIconSizeDp.coerceIn(minDp, maxDp).coerceAtMost(maxFitWidthDp)
    }
    val maxFitHeightDp = if (preferences.dockHeightDp > 0) {
        (preferences.dockHeightDp - dockVerticalPaddingDp * 2f - shelfBottomLiftDp - labelExtraDp)
            .toInt()
            .coerceIn(minDp, maxDp)
    } else {
        maxDp
    }
    val comfortableWidthDp = (fullTrackSlotWidthDp * 0.78f).roundToInt().coerceIn(minDp, 64)
    return minOf(comfortableWidthDp, maxFitWidthDp, maxFitHeightDp).coerceAtLeast(minDp)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeDockView(
    preferences: LauncherPreferences,
    dockApps: List<LauncherAppInfo>,
    externalIconMap: Map<String, Drawable>,
    dockCols: Int,
    isDraggingApp: Boolean = false,
    draggingApp: LauncherAppInfo? = null,
    hoveredDropTarget: HomeDropTarget? = null,
    contextMenuAppKey: AppKey? = null,
    onRemoveContextApp: ((LauncherAppInfo) -> Unit)? = null,
    onLaunchApp: (LauncherAppInfo) -> Unit,
    onLongPressApp: (LauncherAppInfo, Offset) -> Unit = { _, _ -> },
    onLongPressAppWithBounds: ((LauncherAppInfo, Offset, Rect?) -> Unit)? = null,
    onStartAppDrag: ((LauncherAppInfo, Offset) -> Unit)? = null,
    onUpdateAppDrag: ((Offset) -> Unit)? = null,
    onEndAppDrag: ((cancelled: Boolean) -> Unit)? = null,
    onDockSlotBoundsChanged: ((HomeDropTarget.DockSlot, Rect) -> Unit)? = null,
    onDockContainerBoundsChanged: ((Rect?) -> Unit)? = null,
    onCustomizeDock: ((Rect?) -> Unit)? = null,
    containerTestTag: String = "home_dock_container",
    initialDockPageIndex: Int = 0,
    onDockPageChanged: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val showDockLabels = preferences.showDockLabels && !preferences.themeHideText
    val labelExtraDp = if (showDockLabels) (preferences.effectiveHomeLabelSizeSp * 1.6f + 12f).roundToInt() else 8
    val dockHorizontalPadding = when {
        dockCols >= 10 -> 6.dp
        dockCols >= 6 -> 8.dp
        else -> 10.dp
    }
    val dockVerticalPadding = 8.dp
    val shelfBottomLift = if (preferences.dockStyle == DockStyle.SHELF_3D) 14.dp else 0.dp
    val dockShape = effectiveDockShape(preferences)
    val haptic = LocalHapticFeedback.current
    var dockBounds by remember { mutableStateOf<Rect?>(null) }
    var dockChildTouchActive by remember { mutableStateOf(false) }
    val dockSlotCount = (if (isDraggingApp) dockCols else dockApps.size).coerceAtLeast(1)
    val customWidthPercent = preferences.dockWidthPercent
    val customHeightDp = preferences.dockHeightDp

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val targetContainerMaxW = if (customWidthPercent > 0) {
            (maxWidth * (customWidthPercent / 100f)).coerceIn(120.dp, maxWidth)
        } else {
            maxWidth
        }
        val dockPageSize = dockCols
        val dockPages = (0 until dockSlotCount).chunked(dockPageSize)
        val visibleSlotsCount = if (dockPages.size > 1) dockCols else dockSlotCount
        // Clamp dock icon size strictly against the full available dock track width so changing
        // Dock Width never squeezes Dock Icons.
        val fullTrackAvailableW = (maxWidth - (dockHorizontalPadding * 2)).coerceAtLeast(40.dp)
        val fullTrackSlotW = fullTrackAvailableW / visibleSlotsCount.coerceAtLeast(1)
        val renderedIconSizeDp = resolveEffectiveDockIconSizeDp(
            preferences = preferences,
            fullTrackSlotWidthDp = fullTrackSlotW.value,
            labelExtraDp = labelExtraDp,
            dockVerticalPaddingDp = dockVerticalPadding.value,
            shelfBottomLiftDp = shelfBottomLift.value
        )
        val singleRowSlotHeight = (renderedIconSizeDp + labelExtraDp).dp
        val naturalDockHeight = singleRowSlotHeight + (dockVerticalPadding * 2) + shelfBottomLift
        val backdropHeight = if (customHeightDp > 0) customHeightDp.dp else naturalDockHeight
        val outerDockHeight = maxOf(backdropHeight, naturalDockHeight)

        // Icon row follows Dock Width when icons fit comfortably, and expands to fit icons at
        // their exact dockIconSizeDp without ever squeezing them when Dock Width is narrower.
        val minIconsRowW = ((renderedIconSizeDp + 4) * visibleSlotsCount).dp
            .coerceAtMost(fullTrackAvailableW)
        val preferredIconsRowW = (targetContainerMaxW - (dockHorizontalPadding * 2))
            .coerceAtLeast(minIconsRowW)
            .coerceAtMost(fullTrackAvailableW)

        val containerWidthMod = if (customWidthPercent > 0) {
            Modifier.width(targetContainerMaxW)
        } else {
            Modifier.fillMaxWidth().widthIn(max = targetContainerMaxW)
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(outerDockHeight)
        ) {
            // Backdrop layer sized strictly by Dock Width & Dock Height
            FrostedDockContainer(
                preferences = preferences,
                shape = dockShape,
                modifier = Modifier
                    .then(containerWidthMod)
                    .height(backdropHeight)
                    .onGloballyPositioned { coords ->
                        if (coords.isAttached) {
                            val bounds = coords.boundsInRoot()
                            dockBounds = bounds
                            onDockContainerBoundsChanged?.invoke(bounds)
                        }
                    }
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                        onLongClick = {
                            if (!preferences.homeLayoutLocked && !dockChildTouchActive) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onCustomizeDock?.invoke(dockBounds)
                            }
                        }
                    )
                    .testTag(containerTestTag)
            ) {}

            // Dock icons layer centered over the backdrop at exact Dock Icon Size
            @Composable
            fun RowScope.DockSlotItem(dockIdx: Int) {
                val target = HomeDropTarget.DockSlot(dockIdx)
                val app = dockApps.getOrNull(dockIdx)
                val isHovered = isDraggingApp && hoveredDropTarget == target
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(singleRowSlotHeight)
                        .testTag("home_dock_slot_$dockIdx")
                        .onGloballyPositioned { coords ->
                            onDockSlotBoundsChanged?.invoke(target, coords.boundsInRoot())
                        }
                        .then(
                            if (isDraggingApp) {
                                Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (isHovered) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.16f)
                                        }
                                    )
                                    .border(
                                        width = if (isHovered) 2.dp else 1.dp,
                                        color = if (isHovered) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                        },
                                        shape = RoundedCornerShape(16.dp)
                                    )
                            } else {
                                Modifier
                            }
                        )
                ) {
                    if (app != null) {
                        val override = preferences.appOverrides[app.key.serialized()]
                        val displayLabel = override?.customLabel ?: app.label
                        val externalDrawable = externalIconMap["ComponentInfo{${app.key.packageName}/${app.key.activityName}}"]
                            ?: externalIconMap[app.key.packageName]
                        val isBeingDragged = draggingApp?.key == app.key
                        HomeAppTile(
                            app = app,
                            displayLabel = displayLabel,
                            preferences = preferences,
                            override = override,
                            externalDrawable = externalDrawable,
                            showLabel = showDockLabels,
                            showRemoveButton = !preferences.homeLayoutLocked && contextMenuAppKey == app.key && onRemoveContextApp != null,
                            allowEditAndDrag = !preferences.homeLayoutLocked,
                            onRemoveClick = { onRemoveContextApp?.invoke(app) },
                            onClick = { onLaunchApp(app) },
                            onLongClick = { anchor -> onLongPressApp(app, anchor) },
                            onLongClickWithBounds = { anchor, iconBounds ->
                                onLongPressAppWithBounds?.invoke(app, anchor, iconBounds)
                                    ?: onLongPressApp(app, anchor)
                            },
                            onStartDrag = onStartAppDrag,
                            onUpdateDrag = onUpdateAppDrag,
                            onEndDrag = onEndAppDrag,
                            onChildTouchChanged = { active -> dockChildTouchActive = active },
                            iconSizeDpOverride = renderedIconSizeDp,
                            labelColorOverride = dockContentColor(preferences),
                            modifier = Modifier
                                .wrapContentSize()
                                .graphicsLayer {
                                    alpha = if (isBeingDragged) 0.22f else 1f
                                }
                        )
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "Drop app in dock",
                                tint = if (isHovered) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                },
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            val safeInitialDockPage = initialDockPageIndex.coerceIn(0, (dockPages.size - 1).coerceAtLeast(0))
            val pagerState = rememberPagerState(
                initialPage = safeInitialDockPage,
                pageCount = { dockPages.size.coerceAtLeast(1) }
            )
            LaunchedEffect(pagerState.currentPage, dockPages.size) {
                if (dockPages.size > 1) {
                    onDockPageChanged(pagerState.currentPage.coerceIn(0, dockPages.size - 1))
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(preferredIconsRowW)
                    .padding(bottom = shelfBottomLift)
            ) {
                if (dockPages.size > 1) {
                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(singleRowSlotHeight)
                    ) { pageIdx ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(singleRowSlotHeight),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val startIdx = pageIdx * dockPageSize
                            for (offset in 0 until dockPageSize) {
                                val dockIdx = startIdx + offset
                                if (dockIdx < dockSlotCount) {
                                    DockSlotItem(dockIdx)
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(singleRowSlotHeight),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (dockIdx in 0 until dockSlotCount) {
                            DockSlotItem(dockIdx)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PersistentGoogleSearchBar(
    preferences: LauncherPreferences,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isGoogleMode = preferences.searchBarMode == SearchBarMode.GOOGLE_SEARCH
    val style = preferences.searchBarStyle
    val contentTint = searchBarContentColor(preferences)
    val showLabel = preferences.showSearchBarLabels && !preferences.themeHideText
    val promptLabel = when {
        style == SearchBarStyle.MINI_PILL -> "Search"
        isGoogleMode -> "Search Google"
        else -> "Search apps, settings & web"
    }
    val rawRadiusDp = (if (preferences.searchBarMatchDock) {
        preferences.dockCornerRadiusDp
    } else {
        preferences.searchBarCornerRadiusDp
    }).coerceIn(0, 36)

    val containerShape = when (style) {
        SearchBarStyle.CIRCLE_BUTTON -> CircleShape
        SearchBarStyle.SQUIRCLE_BUTTON -> RoundedCornerShape(rawRadiusDp.coerceIn(10, 16).dp)
        SearchBarStyle.MINI_PILL -> RoundedCornerShape(50)
        SearchBarStyle.COMPACT_BAR, SearchBarStyle.FULL_BAR -> RoundedCornerShape(rawRadiusDp.dp)
    }

    val badgeBackground = if (isGoogleMode) {
        if (preferences.searchBarGoogleIconMonochrome) {
            contentTint.copy(alpha = 0.14f)
        } else {
            Color.White
        }
    } else {
        preferences.searchBarAppIconColorHex?.let { Color(it).copy(alpha = 0.14f) }
            ?: MaterialTheme.colorScheme.surface
    }
    val accentTint = preferences.searchBarAppIconColorHex?.let { Color(it) } ?: contentTint

    val leadingIcon: @Composable (Dp, Dp) -> Unit = { badgeSize, iconSize ->
        Box(
            modifier = Modifier
                .size(badgeSize)
                .clip(CircleShape)
                .background(badgeBackground)
                .testTag("search_bar_leading_icon"),
            contentAlignment = Alignment.Center
        ) {
            if (isGoogleMode) {
                Image(
                    painter = painterResource(id = R.drawable.ic_google_g_logo),
                    contentDescription = "Google",
                    colorFilter = if (preferences.searchBarGoogleIconMonochrome) {
                        ColorFilter.tint(contentTint)
                    } else {
                        null
                    },
                    modifier = Modifier
                        .size(iconSize)
                        .testTag("search_bar_google_logo")
                )
            } else {
                val searchTint = preferences.searchBarAppIconColorHex?.let { Color(it) }
                    ?: MaterialTheme.colorScheme.primary
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = "App Search + Web",
                    tint = searchTint,
                    modifier = Modifier
                        .size(iconSize)
                        .testTag("search_bar_app_search_icon")
                )
            }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .semantics(mergeDescendants = true) {}
            .then(modifier)
    ) {
        when (style) {
            SearchBarStyle.CIRCLE_BUTTON, SearchBarStyle.SQUIRCLE_BUTTON -> {
                val targetHeight = 44.dp
                val badgeSize = (targetHeight * 0.62f).coerceIn(22.dp, 46.dp)
                val iconSize = (badgeSize * 0.64f).coerceIn(14.dp, 28.dp)
                val containerSizeMod = Modifier.size(targetHeight)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(targetHeight.coerceAtLeast(48.dp))
                        .clip(containerShape)
                        .clickable(onClick = onClick)
                        .testTag("home_persistent_search_bar")
                ) {
                    FrostedSearchBarContainer(
                        preferences = preferences,
                        shape = containerShape,
                        modifier = containerSizeMod
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            leadingIcon(badgeSize, iconSize)
                        }
                    }
                }
            }

            SearchBarStyle.MINI_PILL -> {
                val targetHeight = 40.dp
                val badgeSize = (targetHeight * 0.56f).coerceIn(20.dp, 40.dp)
                val iconSize = (badgeSize * 0.64f).coerceIn(12.dp, 24.dp)
                val widthMod = Modifier.wrapContentWidth()
                FrostedSearchBarContainer(
                    preferences = preferences,
                    shape = containerShape,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .then(widthMod)
                        .height(targetHeight)
                        .clickable(onClick = onClick)
                        .testTag("home_persistent_search_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        leadingIcon(badgeSize, iconSize)
                        if (showLabel) {
                            val searchPromptFamily = widgetFontFamily(preferences.effectiveHomeLabelFontPreset)
                            val searchPromptSize = (preferences.effectiveHomeLabelSizeSp + 1).coerceIn(11, 16).sp
                            val searchPromptWeight = if (preferences.effectiveHomeLabelBold) FontWeight.Bold else FontWeight.Medium
                            val searchPromptShadow = if (preferences.effectiveHomeLabelShadowEnabled) {
                                Shadow(color = Color.Black.copy(alpha = 0.55f), offset = Offset(0f, 1.5f), blurRadius = 3f)
                            } else null
                            val searchPromptColor = preferences.effectiveHomeLabelColorHex?.let { Color(it) } ?: accentTint
                            Text(
                                text = promptLabel,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = searchPromptFamily,
                                    fontSize = searchPromptSize,
                                    fontWeight = searchPromptWeight,
                                    shadow = searchPromptShadow
                                ),
                                color = searchPromptColor,
                                maxLines = 1
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = promptLabel,
                                tint = accentTint,
                                modifier = Modifier.size((targetHeight * 0.44f).coerceIn(16.dp, 28.dp))
                            )
                        }
                    }
                }
            }

            SearchBarStyle.COMPACT_BAR, SearchBarStyle.FULL_BAR -> {
                val isCompact = style == SearchBarStyle.COMPACT_BAR
                val barHeight = if (isCompact) 42.dp else 46.dp
                val barWidthMod = if (isCompact) {
                    Modifier.widthIn(min = 196.dp, max = 264.dp).fillMaxWidth(0.72f)
                } else {
                    Modifier.fillMaxWidth()
                }
                val badgeSize = (barHeight * 0.56f).coerceIn(20.dp, 42.dp)
                val iconSize = (badgeSize * 0.64f).coerceIn(13.dp, 26.dp)
                val trailingIconSize = (barHeight * 0.44f).coerceIn(17.dp, 30.dp)
                FrostedSearchBarContainer(
                    preferences = preferences,
                    shape = containerShape,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .then(barWidthMod)
                        .height(barHeight)
                        .clickable(onClick = onClick)
                        .testTag("home_persistent_search_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = if (isCompact) 14.dp else 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            leadingIcon(badgeSize, iconSize)
                            if (showLabel) {
                                Spacer(modifier = Modifier.width(if (isCompact) 10.dp else 12.dp))
                                val searchPromptFamily = widgetFontFamily(preferences.effectiveHomeLabelFontPreset)
                                val searchPromptSize = (preferences.effectiveHomeLabelSizeSp + if (isCompact) 1 else 2).coerceIn(11, 17).sp
                                val searchPromptWeight = if (preferences.effectiveHomeLabelBold) FontWeight.Bold else FontWeight.Normal
                                val searchPromptShadow = if (preferences.effectiveHomeLabelShadowEnabled) {
                                    Shadow(color = Color.Black.copy(alpha = 0.55f), offset = Offset(0f, 1.5f), blurRadius = 3f)
                                } else null
                                val searchPromptColor = preferences.effectiveHomeLabelColorHex?.let { Color(it) } ?: accentTint

                                Text(
                                    text = promptLabel,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = searchPromptFamily,
                                        fontSize = searchPromptSize,
                                        fontWeight = searchPromptWeight,
                                        shadow = searchPromptShadow
                                    ),
                                    color = searchPromptColor,
                                    maxLines = 1
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = promptLabel,
                            tint = accentTint,
                            modifier = Modifier.size(trailingIconSize)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HomeAppTile(
    app: LauncherAppInfo,
    displayLabel: String,
    preferences: LauncherPreferences,
    override: com.example.model.AppOverride?,
    externalDrawable: Drawable?,
    showLabel: Boolean,
    showRemoveButton: Boolean = false,
    allowEditAndDrag: Boolean = true,
    onRemoveClick: (() -> Unit)? = null,
    onClick: () -> Unit,
    onLongClick: (Offset) -> Unit = {},
    onLongClickWithBounds: ((Offset, Rect?) -> Unit)? = null,
    onStartDrag: ((LauncherAppInfo, Offset) -> Unit)? = null,
    onUpdateDrag: ((Offset) -> Unit)? = null,
    onEndDrag: ((cancelled: Boolean) -> Unit)? = null,
    onChildTouchChanged: ((Boolean) -> Unit)? = null,
    iconSizeDpOverride: Int? = null,
    labelColorOverride: Color? = null,
    modifier: Modifier = Modifier
) {
    val tilePosition = remember { object { var value = Offset.Zero } }
    val tileSize = remember { object { var value = Offset(120f, 120f) } }
    val iconBoundsInRoot = remember { object { var value: Rect? = null } }
    val interactionSource = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val hostView = androidx.compose.ui.platform.LocalView.current
    val launchOriginRecorder = com.example.ui.components.LocalLaunchOriginRecorder.current

    val currentApp by rememberUpdatedState(app)
    val currentAllowEditAndDrag by rememberUpdatedState(allowEditAndDrag)
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnLongClick by rememberUpdatedState(onLongClick)
    val currentOnLongClickWithBounds by rememberUpdatedState(onLongClickWithBounds)
    val currentOnStartDrag by rememberUpdatedState(onStartDrag)
    val currentOnUpdateDrag by rememberUpdatedState(onUpdateDrag)
    val currentOnEndDrag by rememberUpdatedState(onEndDrag)
    val currentOnChildTouch by rememberUpdatedState(onChildTouchChanged)

    var isPressedDown by remember { mutableStateOf(false) }
    var isLaunchingPop by remember { mutableStateOf(false) }
    var isHoldingWiggle by remember { mutableStateOf(false) }

    val wiggleAngle = remember { Animatable(0f) }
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
            isHoldingWiggle -> 1.09f
            isLaunchingPop -> 1.13f
            isPressedDown -> 0.90f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 560f),
        label = "icon_tile_scale"
    )

    val moveSlopPx = with(density) { 10.dp.toPx() }
    val dragThresholdPx = with(density) { 10.dp.toPx() }
    val effectiveIconSize = (iconSizeDpOverride ?: preferences.iconSizeDp).dp

    val gestureModifier = Modifier
        .clip(RoundedCornerShape(16.dp))
        .indication(interactionSource, LocalIndication.current)
        .semantics(mergeDescendants = true) {
            onClick {
                launchOriginRecorder?.record(hostView, tilePosition.value, tileSize.value)
                currentOnClick()
                true
            }
        }
        .pointerInput(app.key) {
            val longPressTimeoutMs = viewConfiguration.longPressTimeoutMillis
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                isPressedDown = true
                currentOnChildTouch?.invoke(true)
                val downPosition = down.position
                val press = PressInteraction.Press(downPosition)
                scope.launch { interactionSource.emit(press) }

                var longPressArmed = false
                var longPressBlockedWhileLocked = false
                var dragStarted = false
                var dragEnded = false
                var completedNormally = false
                var movedBeforeHold = false
                var cancelled = false
                var pointerPos = downPosition

                val holdJob: Job = scope.launch {
                    delay(longPressTimeoutMs)
                    if (!movedBeforeHold && !cancelled) {
                        isPressedDown = false
                        if (currentAllowEditAndDrag) {
                            longPressArmed = true
                            isHoldingWiggle = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        } else {
                            longPressBlockedWhileLocked = true
                        }
                    }
                }

                try {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null) {
                            if (event.changes.none { it.pressed }) {
                                completedNormally = true
                            } else {
                                cancelled = true
                            }
                            break
                        }
                        if (!change.pressed) {
                            if (change.isConsumed) {
                                cancelled = true
                            }
                            if (dragStarted || longPressArmed) {
                                change.consume()
                            }
                            completedNormally = true
                            break
                        }

                        pointerPos = change.position
                        val totalDx = pointerPos.x - downPosition.x
                        val totalDy = pointerPos.y - downPosition.y
                        val distance = kotlin.math.hypot(totalDx.toDouble(), totalDy.toDouble()).toFloat()

                        if (dragStarted) {
                            change.consume()
                            val globalPointer = tilePosition.value + pointerPos
                            currentOnUpdateDrag?.invoke(globalPointer)
                        } else if (longPressArmed) {
                            if (currentOnStartDrag != null && distance > dragThresholdPx) {
                                dragStarted = true
                                isHoldingWiggle = false
                                change.consume()
                                val globalPointer = tilePosition.value + pointerPos
                                currentOnStartDrag?.invoke(currentApp, globalPointer)
                            } else {
                                change.consume()
                            }
                        } else if (distance > moveSlopPx) {
                            movedBeforeHold = true
                            isPressedDown = false
                            holdJob.cancel()
                            val delta = change.positionChange()
                            if (delta != Offset.Zero) {
                                cancelled = true
                                break
                            }
                        }
                    }
                } finally {
                    holdJob.cancel()
                    isPressedDown = false
                    isHoldingWiggle = false
                    currentOnChildTouch?.invoke(false)
                    // Only finish drag here when pointer lifted cleanly on this tile.
                    // If this tile's coroutine was cancelled because HorizontalPager scrolled
                    // to another Home page mid-drag, the root BoxWithConstraints Final-pass
                    // tracker continues tracking the finger and commits the drop on release.
                    if (dragStarted && !dragEnded && completedNormally && !cancelled) {
                        dragEnded = true
                        currentOnEndDrag?.invoke(false)
                    }
                    scope.launch {
                        if (cancelled || dragStarted) {
                            interactionSource.emit(PressInteraction.Cancel(press))
                        } else {
                            interactionSource.emit(PressInteraction.Release(press))
                        }
                    }
                }

                when {
                    dragStarted -> Unit
                    longPressArmed && !cancelled && completedNormally -> {
                        val anchor = Offset(
                            x = tilePosition.value.x + tileSize.value.x / 2f,
                            y = tilePosition.value.y
                        )
                        val handler = currentOnLongClickWithBounds
                        if (handler != null) {
                            handler(anchor, iconBoundsInRoot.value)
                        } else {
                            currentOnLongClick(anchor)
                        }
                    }
                    !movedBeforeHold && !longPressBlockedWhileLocked && !cancelled && completedNormally -> {
                        scope.launch {
                            isLaunchingPop = true
                            delay(130L)
                            isLaunchingPop = false
                        }
                        launchOriginRecorder?.record(hostView, tilePosition.value, tileSize.value)
                        currentOnClick()
                    }
                }
            }
        }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .onGloballyPositioned { coords ->
                tilePosition.value = coords.positionInRoot()
                tileSize.value = Offset(coords.size.width.toFloat(), coords.size.height.toFloat())
            }
            .graphicsLayer {
                val scale = tileScaleState.value
                rotationZ = wiggleAngle.value
                scaleX = scale
                scaleY = scale
            }
            .then(gestureModifier)
            .padding(vertical = 2.dp, horizontal = 2.dp)
            .testTag("home_app_${app.key.packageName}")
    ) {
        val badgeCount = if (app.isInternalSettings) 0 else preferences.badgeCountForPackage(app.key.packageName)
        ThemedAppIcon(
            app = app,
            iconPackStyle = preferences.iconPackStyle,
            size = effectiveIconSize,
            override = override,
            externalDrawable = externalDrawable,
            showNotificationDot = badgeCount > 0,
            notificationCount = badgeCount,
            badgeStyle = preferences.notificationBadgeStyle,
            badgeColorHex = preferences.notificationBadgeColorHex,
            showRemoveButton = showRemoveButton,
            onRemoveClick = onRemoveClick,
            modifier = Modifier.onGloballyPositioned { coords ->
                if (coords.isAttached) {
                    iconBoundsInRoot.value = coords.boundsInRoot()
                }
            }
        )
        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            AppLabelText(
                text = displayLabel,
                style = iconLabelTextStyle(
                    preferences = preferences,
                    defaultColorOverride = labelColorOverride
                ),
                highContrast = preferences.effectiveHomeLabelHighContrast,
                maxLines = 1
            )
        }
    }
}
