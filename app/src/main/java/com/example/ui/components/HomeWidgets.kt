package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.AlarmClock
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.example.ui.theme.DockColorSwatches
import kotlin.math.roundToInt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.example.data.AppWidgetController
import com.example.model.BuiltInWidgetType
import com.example.model.HomeWidgetItem
import com.example.model.LauncherPreferences
import com.example.model.TypographyPreset
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaSansFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val FOCUS_MODES = listOf("Calm", "Focus", "Deep Work", "Away")

internal fun widgetFontFamily(preset: TypographyPreset): FontFamily = when (preset) {
    TypographyPreset.GEOMETRIC_SANS -> PlusJakartaSansFamily
    TypographyPreset.EDITORIAL_SERIF -> PlayfairDisplayFamily
    TypographyPreset.TECHNICAL_MONO -> JetBrainsMonoFamily
}

internal data class ResolvedWidgetTypography(
    val fontFamily: FontFamily,
    val contentColor: Color,
    val textSizeScale: Float,
    val textBold: Boolean,
    val textShadow: Shadow?,
    val highContrastScrim: Color
)

@Composable
internal fun resolveWidgetTypography(
    widget: HomeWidgetItem,
    preferences: LauncherPreferences
): ResolvedWidgetTypography {
    val contentTint = widgetContentColor(
        backgroundEnabled = widget.backgroundEnabled,
        backgroundColorHex = widget.backgroundColorHex,
        backgroundOpacity = widget.backgroundOpacity,
        wallpaperStyle = preferences.wallpaperStyle,
        customWallpaperUri = preferences.customWallpaperUri
    )
    val effectiveColorHex = widget.textColorHex ?: preferences.iconLabelColorHex
    val effectiveHighContrast = widget.textHighContrast || preferences.iconLabelHighContrast
    val effectiveBold = widget.textBold || preferences.iconLabelBold
    val effectiveShadowEnabled = widget.textShadowEnabled || preferences.iconLabelShadowEnabled

    val rawTextColor = effectiveColorHex?.let { Color(it) } ?: contentTint
    val effectiveTextColor = if (effectiveHighContrast && effectiveColorHex == null) {
        if (contentTint.luminance() >= 0.45f) Color.White else Color(0xFF0A0C0E)
    } else {
        rawTextColor
    }
    val effectiveFontFamily = widgetFontFamily(widget.fontPreset ?: preferences.iconLabelFontPreset)
    val globalScale = (preferences.iconLabelSizeSp.coerceIn(9, 18) / 12f).coerceIn(0.75f, 1.45f)
    val effectiveTextScale = (widget.textSizeScale.coerceIn(0.8f, 1.4f) * globalScale).coerceIn(0.75f, 1.55f)
    val effectiveShadow = when {
        effectiveHighContrast -> Shadow(
            color = if (effectiveTextColor.luminance() >= 0.45f) {
                Color.Black.copy(alpha = 0.85f)
            } else {
                Color.White.copy(alpha = 0.85f)
            },
            offset = Offset(0f, 2f),
            blurRadius = 4f
        )
        effectiveShadowEnabled -> Shadow(
            color = Color.Black.copy(alpha = 0.45f),
            offset = Offset(0f, 2f),
            blurRadius = 6f
        )
        else -> null
    }
    val highContrastScrim = if (effectiveHighContrast) {
        if (effectiveTextColor.luminance() >= 0.45f) {
            Color(0xFF0B0D10).copy(alpha = 0.62f)
        } else {
            Color.White.copy(alpha = 0.78f)
        }
    } else {
        Color.Transparent
    }
    return ResolvedWidgetTypography(
        fontFamily = effectiveFontFamily,
        contentColor = effectiveTextColor,
        textSizeScale = effectiveTextScale,
        textBold = effectiveBold,
        textShadow = effectiveShadow,
        highContrastScrim = highContrastScrim
    )
}

/**
 * Reusable built-in widget preview/content renderer used on Home, in WidgetPickerSheet,
 * and in PrePlaceWidgetCustomizeSheet.
 */
@Composable
fun BuiltInWidgetPreviewCard(
    widget: HomeWidgetItem,
    preferences: LauncherPreferences,
    quickNoteText: String,
    interactive: Boolean = false,
    isPreview: Boolean = true,
    onUpdateWidget: (HomeWidgetItem) -> Unit = {},
    onRequestEditQuickNote: () -> Unit = {},
    onClearQuickNote: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val typo = resolveWidgetTypography(widget, preferences)
    val widgetShape = RoundedCornerShape(widget.cornerRadiusDp.coerceIn(0, 36).dp)
    FrostedWidgetContainer(
        preferences = preferences,
        backgroundEnabled = widget.backgroundEnabled,
        backgroundColorHex = widget.backgroundColorHex,
        backgroundOpacity = widget.backgroundOpacity,
        backgroundBlurDp = widget.backgroundBlurDp,
        shape = widgetShape,
        showBorder = widget.showBorder,
        borderColorHex = widget.borderColorHex,
        borderWidthDp = widget.borderWidthDp,
        isPreview = isPreview,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(typo.highContrastScrim)
        ) {
            BuiltInWidgetBody(
                widget = widget,
                quickNoteText = quickNoteText,
                typo = typo,
                interactive = interactive,
                onUpdateWidget = onUpdateWidget,
                onRequestEditQuickNote = onRequestEditQuickNote,
                onClearQuickNote = onClearQuickNote
            )
        }
    }
}

@Composable
private fun BuiltInWidgetBody(
    widget: HomeWidgetItem,
    quickNoteText: String,
    typo: ResolvedWidgetTypography,
    interactive: Boolean,
    onUpdateWidget: (HomeWidgetItem) -> Unit,
    onRequestEditQuickNote: () -> Unit,
    onClearQuickNote: () -> Unit
) {
    when (widget.builtInType) {
        BuiltInWidgetType.CLOCK -> {
            ClockWidgetContent(
                widget = widget,
                typo = typo,
                interactive = interactive,
                onUpdateWidget = onUpdateWidget
            )
        }
        BuiltInWidgetType.AT_A_GLANCE -> {
            AtAGlanceWidgetContent(
                widget = widget,
                typo = typo,
                interactive = interactive,
                onUpdateWidget = onUpdateWidget
            )
        }
        BuiltInWidgetType.QUICK_NOTE -> {
            QuickNoteWidgetContent(
                widget = widget,
                note = quickNoteText,
                typo = typo,
                interactive = interactive,
                onUpdateWidget = onUpdateWidget,
                onRequestEditQuickNote = onRequestEditQuickNote,
                onClearQuickNote = onClearQuickNote
            )
        }
        BuiltInWidgetType.DEVICE_VITALS -> {
            DeviceVitalsWidgetContent(
                widget = widget,
                typo = typo,
                interactive = interactive,
                onUpdateWidget = onUpdateWidget
            )
        }
        null -> Unit
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun HomeWidgetCard(
    widget: HomeWidgetItem,
    otherPageWidgets: List<HomeWidgetItem>,
    preferences: LauncherPreferences,
    widgetController: AppWidgetController,
    quickNoteText: String,
    gridCols: Int,
    gridRows: Int,
    cellWidthPx: Float,
    cellHeightPx: Float,
    isEditing: Boolean,
    isResizing: Boolean,
    onEnterEditMode: () -> Unit,
    onUpdateQuickNote: (String) -> Unit,
    onUpdateWidget: (HomeWidgetItem) -> Unit = {},
    onClearQuickNote: () -> Unit = { onUpdateQuickNote("") },
    onSetGridBounds: (cellCol: Int, cellRow: Int, colSpan: Int, rowSpan: Int) -> Unit,
    modifier: Modifier = Modifier,
    onDraggingStateChanged: (Boolean) -> Unit = {},
    onLiveResizePreviewChanged: (WidgetGridBounds?) -> Unit = {},
    contentInset: Dp = 0.dp
) {
    val context = LocalContext.current
    var showNoteEditor by remember { mutableStateOf(false) }
    var liveResizePreview by remember(widget.id) { mutableStateOf<WidgetGridBounds?>(null) }

    LaunchedEffect(liveResizePreview) {
        onLiveResizePreviewChanged(liveResizePreview)
    }

    DisposableEffect(widget.id) {
        onDispose {
            onDraggingStateChanged(false)
            onLiveResizePreviewChanged(null)
        }
    }

    val safeCol = widget.cellCol.coerceIn(0, (gridCols - 1).coerceAtLeast(0))
    val safeRow = widget.cellRow.coerceIn(0, (gridRows - 1).coerceAtLeast(0))
    val maxColSpan = (gridCols - safeCol).coerceAtLeast(1)
    val maxRowSpan = (gridRows - safeRow).coerceAtLeast(1)
    val currentColSpan = widget.colSpan.coerceIn(1, maxColSpan)
    val currentRowSpan = widget.rowSpan.coerceIn(1, maxRowSpan)

    val isClockWidget = widget.builtInType == BuiltInWidgetType.CLOCK
    val typo = resolveWidgetTypography(widget, preferences)

    var isDraggingWidget by remember(widget.id) { mutableStateOf(false) }
    var dragCollides by remember(widget.id) { mutableStateOf(false) }
    var liveDragOffset by remember(widget.id) { mutableStateOf(Offset.Zero) }

    LaunchedEffect(isDraggingWidget) {
        onDraggingStateChanged(isDraggingWidget)
    }

    val latestSafeCol by rememberUpdatedState(safeCol)
    val latestSafeRow by rememberUpdatedState(safeRow)
    val latestColSpan by rememberUpdatedState(currentColSpan)
    val latestRowSpan by rememberUpdatedState(currentRowSpan)
    val latestGridCols by rememberUpdatedState(gridCols)
    val latestGridRows by rememberUpdatedState(gridRows)
    val latestCellWidthPx by rememberUpdatedState(cellWidthPx)
    val latestCellHeightPx by rememberUpdatedState(cellHeightPx)
    val latestOtherWidgets by rememberUpdatedState(otherPageWidgets)
    val latestOnSetGridBounds by rememberUpdatedState(onSetGridBounds)
    val latestOnEnterEditMode by rememberUpdatedState(onEnterEditMode)
    val latestEditingWidget by rememberUpdatedState(isEditing)
    val latestResizingWidget by rememberUpdatedState(isResizing)
    val latestBuiltInType by rememberUpdatedState(widget.builtInType)
    val haptic = LocalHapticFeedback.current

    fun computeTargetGridCell(offset: Offset, startCol: Int, startRow: Int): Pair<Int, Int> {
        val safeCellW = latestCellWidthPx.coerceAtLeast(48f)
        val safeCellH = latestCellHeightPx.coerceAtLeast(48f)
        val stepCols = (offset.x / safeCellW).roundToInt()
        val stepRows = (offset.y / safeCellH).roundToInt()
        val maxCol = (latestGridCols - latestColSpan).coerceAtLeast(0)
        val maxRow = (latestGridRows - latestRowSpan).coerceAtLeast(0)
        return (startCol + stepCols).coerceIn(0, maxCol) to (startRow + stepRows).coerceIn(0, maxRow)
    }

    fun wouldOverlapWidget(col: Int, row: Int, colSpan: Int, rowSpan: Int): Boolean {
        return latestOtherWidgets.any { other ->
            other.overlapsRect(col, row, colSpan, rowSpan, latestGridCols, latestGridRows)
        }
    }

    fun clampDragOffset(raw: Offset, startCol: Int, startRow: Int): Offset {
        val safeCellW = latestCellWidthPx.coerceAtLeast(48f)
        val safeCellH = latestCellHeightPx.coerceAtLeast(48f)
        val maxCol = (latestGridCols - latestColSpan).coerceAtLeast(0)
        val maxRow = (latestGridRows - latestRowSpan).coerceAtLeast(0)
        val minDx = (-startCol * safeCellW) - safeCellW * 0.25f
        val maxDx = ((maxCol - startCol) * safeCellW) + safeCellW * 0.25f
        val minDy = (-startRow * safeCellH) - safeCellH * 0.25f
        val maxDy = ((maxRow - startRow) * safeCellH) + safeCellH * 0.25f
        return Offset(
            x = raw.x.coerceIn(minDx, maxDx),
            y = raw.y.coerceIn(minDy, maxDy)
        )
    }

    val widgetGestureModifier = Modifier.pointerInput(widget.id) {
        val dragSlopPx = 8.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (latestResizingWidget) return@awaitEachGesture
            val touchSlop = viewConfiguration.touchSlop
            val longPressTimeout = viewConfiguration.longPressTimeoutMillis

            if (latestEditingWidget) {
                var dragging = false
                var accum = Offset.Zero
                val startCol = latestSafeCol
                val startRow = latestSafeRow
                var lastPreviewCol = startCol
                var lastPreviewRow = startRow

                try {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            if (dragging) {
                                change.consume()
                            } else if (!change.isConsumed && (change.position - down.position).getDistance() <= touchSlop) {
                                change.consume()
                            }
                            break
                        }
                        val delta = change.positionChange()
                        if (delta != Offset.Zero) {
                            accum += delta
                            if (!dragging && accum.getDistance() >= dragSlopPx) {
                                dragging = true
                                isDraggingWidget = true
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            if (dragging) {
                                change.consume()
                                val clamped = clampDragOffset(accum, startCol, startRow)
                                liveDragOffset = clamped
                                val (previewCol, previewRow) = computeTargetGridCell(clamped, startCol, startRow)
                                dragCollides = wouldOverlapWidget(previewCol, previewRow, latestColSpan, latestRowSpan)
                                if (previewCol != lastPreviewCol || previewRow != lastPreviewRow) {
                                    lastPreviewCol = previewCol
                                    lastPreviewRow = previewRow
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        }
                    }
                } finally {
                    if (dragging) {
                        val (finalCol, finalRow) = computeTargetGridCell(liveDragOffset, startCol, startRow)
                        val blocked = wouldOverlapWidget(finalCol, finalRow, latestColSpan, latestRowSpan)
                        liveDragOffset = Offset.Zero
                        isDraggingWidget = false
                        dragCollides = false
                        if (!blocked && (finalCol != startCol || finalRow != startRow)) {
                            latestOnSetGridBounds(finalCol, finalRow, latestColSpan, latestRowSpan)
                        }
                    }
                }
                return@awaitEachGesture
            }

            var tapped = false
            val beforeTimeout = withTimeoutOrNull(longPressTimeout) {
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                        if (!change.isConsumed && (change.position - down.position).getDistance() <= touchSlop) {
                            change.consume()
                            tapped = true
                        }
                        break
                    }
                    if ((change.position - down.position).getDistance() > touchSlop) {
                        break
                    }
                }
                true
            }

            if (tapped) {
                when (latestBuiltInType) {
                    BuiltInWidgetType.QUICK_NOTE -> showNoteEditor = true
                    BuiltInWidgetType.CLOCK -> {
                        runCatching {
                            context.startActivity(
                                Intent(AlarmClock.ACTION_SHOW_ALARMS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                    else -> Unit
                }
                return@awaitEachGesture
            }

            if (beforeTimeout != null) {
                return@awaitEachGesture
            }

            // Long-press fired: open widget popup and allow immediate drag-to-move
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            latestOnEnterEditMode()

            var dragging = false
            var accum = Offset.Zero
            val startCol = latestSafeCol
            val startRow = latestSafeRow
            var lastPreviewCol = startCol
            var lastPreviewRow = startRow

            try {
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                        change.consume()
                        break
                    }
                    val delta = change.positionChange()
                    if (delta != Offset.Zero) {
                        change.consume()
                        accum += delta
                        if (!dragging && accum.getDistance() >= dragSlopPx) {
                            dragging = true
                            isDraggingWidget = true
                        }
                        if (dragging) {
                            val clamped = clampDragOffset(accum, startCol, startRow)
                            liveDragOffset = clamped
                            val (previewCol, previewRow) = computeTargetGridCell(clamped, startCol, startRow)
                            dragCollides = wouldOverlapWidget(previewCol, previewRow, latestColSpan, latestRowSpan)
                            if (previewCol != lastPreviewCol || previewRow != lastPreviewRow) {
                                lastPreviewCol = previewCol
                                lastPreviewRow = previewRow
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    }
                }
            } finally {
                if (dragging) {
                    val (finalCol, finalRow) = computeTargetGridCell(liveDragOffset, startCol, startRow)
                    val blocked = wouldOverlapWidget(finalCol, finalRow, latestColSpan, latestRowSpan)
                    liveDragOffset = Offset.Zero
                    isDraggingWidget = false
                    dragCollides = false
                    if (!blocked && (finalCol != startCol || finalRow != startRow)) {
                        latestOnSetGridBounds(finalCol, finalRow, latestColSpan, latestRowSpan)
                    }
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                translationX = liveDragOffset.x
                translationY = liveDragOffset.y
                val liftScale = if (isDraggingWidget) 1.03f else 1f
                scaleX = liftScale
                scaleY = liftScale
            }
    ) {
        val boxMaxW = maxWidth
        val boxMaxH = maxHeight
        val innerWidgetW = (boxMaxW - contentInset * 2).coerceAtLeast(48.dp)
        val innerWidgetH = (boxMaxH - contentInset * 2).coerceAtLeast(48.dp)
        val widgetShape = RoundedCornerShape(widget.cornerRadiusDp.coerceIn(0, 36).dp)
        FrostedWidgetContainer(
            preferences = preferences,
            backgroundEnabled = widget.backgroundEnabled,
            backgroundColorHex = widget.backgroundColorHex,
            backgroundOpacity = widget.backgroundOpacity,
            backgroundBlurDp = widget.backgroundBlurDp,
            shape = widgetShape,
            showBorder = widget.showBorder,
            borderColorHex = widget.borderColorHex,
            borderWidthDp = widget.borderWidthDp,
            modifier = Modifier
                .fillMaxSize()
                .padding(contentInset)
                .then(
                    if (isResizing || isEditing) {
                        Modifier.border(
                            width = if (isDraggingWidget) 2.5.dp else 2.dp,
                            color = if (dragCollides) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            shape = widgetShape
                        )
                    } else {
                        Modifier
                    }
                )
                .then(if (isClockWidget) Modifier.testTag("home_clock_widget") else Modifier.testTag("home_widget_${widget.id}"))
                .then(widgetGestureModifier)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(typo.highContrastScrim)
            ) {
                if (widget.builtInType != null) {
                    BuiltInWidgetBody(
                        widget = widget,
                        quickNoteText = quickNoteText,
                        typo = typo,
                        interactive = !isEditing && !isResizing,
                        onUpdateWidget = onUpdateWidget,
                        onRequestEditQuickNote = { showNoteEditor = true },
                        onClearQuickNote = {
                            onClearQuickNote()
                            if (widget.quickNoteCompleted) {
                                onUpdateWidget(widget.copy(quickNoteCompleted = false))
                            }
                        }
                    )
                } else if (widget.appWidgetId != null) {
                    SystemAppWidgetContent(
                        appWidgetId = widget.appWidgetId,
                        fallbackLabel = widget.providerLabel ?: "Widget",
                        widthDp = innerWidgetW,
                        heightDp = innerWidgetH,
                        widgetController = widgetController
                    )
                }
            }
        }

        // 4 draggable corner handles that adapt cleanly to ANY widget size (1×1, 2×1, 4×1, 4×2, etc.)
        if (isResizing) {
            val badgeColSpan = liveResizePreview?.colSpan ?: currentColSpan
            val badgeRowSpan = liveResizePreview?.rowSpan ?: currentRowSpan
            // Adaptive non-overlapping touch target so even compact 1×1 widgets keep all 4 corners distinct
            val handleTouchSize = minOf(
                48.dp,
                (boxMaxW * 0.44f),
                (boxMaxH * 0.44f)
            ).coerceAtLeast(32.dp)

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (liveResizePreview != null) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                contentColor = if (liveResizePreview != null) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onPrimary,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(25f)
                    .padding(top = (contentInset - 12.dp).coerceAtLeast(0.dp))
                    .testTag("widget_grid_size_badge")
            ) {
                Text(
                    text = "${badgeColSpan}×${badgeRowSpan}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }

            WidgetCornerResizeHandle(
                corner = ResizeCorner.TOP_LEFT,
                alignment = Alignment.TopStart,
                tag = "widget_resize_top_left",
                widgetId = widget.id,
                otherPageWidgets = otherPageWidgets,
                touchSize = handleTouchSize,
                contentInset = contentInset,
                safeCol = safeCol,
                safeRow = safeRow,
                currentColSpan = currentColSpan,
                currentRowSpan = currentRowSpan,
                gridCols = gridCols,
                gridRows = gridRows,
                cellWidthPx = cellWidthPx,
                cellHeightPx = cellHeightPx,
                onPreviewBoundsChanged = { liveResizePreview = it },
                onSetGridBounds = onSetGridBounds
            )

            WidgetCornerResizeHandle(
                corner = ResizeCorner.TOP_RIGHT,
                alignment = Alignment.TopEnd,
                tag = "widget_resize_top_right",
                widgetId = widget.id,
                otherPageWidgets = otherPageWidgets,
                touchSize = handleTouchSize,
                contentInset = contentInset,
                safeCol = safeCol,
                safeRow = safeRow,
                currentColSpan = currentColSpan,
                currentRowSpan = currentRowSpan,
                gridCols = gridCols,
                gridRows = gridRows,
                cellWidthPx = cellWidthPx,
                cellHeightPx = cellHeightPx,
                onPreviewBoundsChanged = { liveResizePreview = it },
                onSetGridBounds = onSetGridBounds
            )

            WidgetCornerResizeHandle(
                corner = ResizeCorner.BOTTOM_LEFT,
                alignment = Alignment.BottomStart,
                tag = "widget_resize_bottom_left",
                widgetId = widget.id,
                otherPageWidgets = otherPageWidgets,
                touchSize = handleTouchSize,
                contentInset = contentInset,
                safeCol = safeCol,
                safeRow = safeRow,
                currentColSpan = currentColSpan,
                currentRowSpan = currentRowSpan,
                gridCols = gridCols,
                gridRows = gridRows,
                cellWidthPx = cellWidthPx,
                cellHeightPx = cellHeightPx,
                onPreviewBoundsChanged = { liveResizePreview = it },
                onSetGridBounds = onSetGridBounds
            )

            WidgetCornerResizeHandle(
                corner = ResizeCorner.BOTTOM_RIGHT,
                alignment = Alignment.BottomEnd,
                tag = "widget_resize_dot",
                widgetId = widget.id,
                otherPageWidgets = otherPageWidgets,
                touchSize = handleTouchSize,
                contentInset = contentInset,
                safeCol = safeCol,
                safeRow = safeRow,
                currentColSpan = currentColSpan,
                currentRowSpan = currentRowSpan,
                gridCols = gridCols,
                gridRows = gridRows,
                cellWidthPx = cellWidthPx,
                cellHeightPx = cellHeightPx,
                onPreviewBoundsChanged = { liveResizePreview = it },
                onSetGridBounds = onSetGridBounds
            )
        }
    }

    if (showNoteEditor) {
        var draft by remember(quickNoteText) { mutableStateOf(quickNoteText) }
        AlertDialog(
            onDismissRequest = { showNoteEditor = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title = { Text("Quick Home Note") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Write a calm reminder…") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateQuickNote(draft.trim())
                        showNoteEditor = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNoteEditor = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

/**
 * Vertical dropdown widget action menu rendered directly inside the Home Grid Box.
 * Exposes Resize, Background toggle, Settings, Remove, and Done in a clean vertical list.
 */
@Composable
fun WidgetEditActionBar(
    widget: HomeWidgetItem,
    isResizing: Boolean,
    onToggleResize: () -> Unit,
    onToggleBackground: () -> Unit = {},
    onSyncBackgrounds: () -> Unit = {},
    onMovePage: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onRemove: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.98f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 8.dp,
        shadowElevation = 14.dp,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        ),
        modifier = modifier
            .width(216.dp)
            .testTag("widget_edit_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .testTag("widget_edit_vertical_dropdown")
        ) {
            WidgetDropdownMenuRow(
                label = if (isResizing) "Resizing" else "Resize",
                icon = Icons.Outlined.AspectRatio,
                trailingBadge = if (isResizing) "On" else null,
                style = if (isResizing) WidgetActionStyle.PRIMARY else WidgetActionStyle.TONAL,
                onClick = onToggleResize,
                modifier = Modifier.testTag("widget_resize_button")
            )
            WidgetDropdownMenuRow(
                label = "Sync Backgrounds",
                icon = Icons.Outlined.Sync,
                style = WidgetActionStyle.TONAL,
                onClick = onSyncBackgrounds,
                modifier = Modifier.testTag("widget_sync_backgrounds_button")
            )
            WidgetDropdownMenuRow(
                label = "Settings",
                icon = Icons.Outlined.Settings,
                style = WidgetActionStyle.TONAL,
                onClick = onOpenSettings,
                modifier = Modifier.testTag("widget_settings_button")
            )
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
            )
            WidgetDropdownMenuRow(
                label = "Remove",
                icon = Icons.Outlined.DeleteOutline,
                style = WidgetActionStyle.DESTRUCTIVE,
                onClick = onRemove,
                modifier = Modifier.testTag("widget_remove_button")
            )
            WidgetDropdownMenuRow(
                label = "Done",
                icon = Icons.Outlined.Check,
                style = WidgetActionStyle.PRIMARY,
                onClick = onDone,
                modifier = Modifier.testTag("widget_done_button")
            )
        }
    }
}

/**
 * Widget settings dialog exposing surface style options (Background toggle + Frosted, Solid,
 * and Outline presets), native controls for Still's built-in widgets, and a shortcut to open
 * the source app's widget settings or companion Android app.
 */
@Composable
fun BuiltInWidgetSettingsDialog(
    widget: HomeWidgetItem,
    preferences: LauncherPreferences,
    quickNoteText: String,
    onUpdateWidget: (HomeWidgetItem) -> Unit,
    onUpdateQuickNote: (String) -> Unit,
    onLaunchSystemWidgetSettings: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var draftWidget by remember(widget.id) { mutableStateOf(widget) }
    LaunchedEffect(widget) {
        if (widget != draftWidget) {
            draftWidget = widget
        }
    }
    fun applyWidgetUpdate(next: HomeWidgetItem) {
        draftWidget = next
        onUpdateWidget(next)
    }

    val title = when (draftWidget.builtInType) {
        BuiltInWidgetType.CLOCK -> "Clock Widget Settings"
        BuiltInWidgetType.AT_A_GLANCE -> "At a Glance Settings"
        BuiltInWidgetType.QUICK_NOTE -> "Quick Note Settings"
        BuiltInWidgetType.DEVICE_VITALS -> "Device Vitals Settings"
        null -> draftWidget.providerLabel?.takeIf { it.isNotBlank() }?.let { "$it Settings" } ?: "Widget Settings"
    }

    var noteDraft by remember(widget.id, quickNoteText) { mutableStateOf(quickNoteText) }

    val surfaceExpanded = draftWidget.backgroundEnabled || draftWidget.showBorder
    val isSolid = draftWidget.backgroundEnabled && draftWidget.backgroundBlurDp <= 0.5f
    val isOutline = !draftWidget.backgroundEnabled && draftWidget.showBorder
    val isFrosted = draftWidget.backgroundEnabled && draftWidget.backgroundBlurDp > 0.5f

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        title = { Text(title) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Live wallpaper-backed preview pinned at the top of Widget Settings
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (draftWidget.rowSpan >= 2) 128.dp else 96.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .testTag("widget_settings_preview")
                ) {
                    WallpaperBackground(
                        style = preferences.wallpaperStyle,
                        customWallpaperUri = preferences.customWallpaperUri,
                        isPreview = true
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (draftWidget.builtInType != null) {
                            BuiltInWidgetPreviewCard(
                                widget = draftWidget,
                                preferences = preferences,
                                quickNoteText = noteDraft.ifBlank { quickNoteText }.ifBlank { "Morning review at 9:30 AM" },
                                interactive = false,
                                isPreview = true,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            FrostedWidgetContainer(
                                preferences = preferences,
                                backgroundEnabled = draftWidget.backgroundEnabled,
                                backgroundColorHex = draftWidget.backgroundColorHex,
                                backgroundOpacity = draftWidget.backgroundOpacity,
                                backgroundBlurDp = draftWidget.backgroundBlurDp,
                                shape = RoundedCornerShape(draftWidget.cornerRadiusDp.coerceIn(0, 36).dp),
                                showBorder = draftWidget.showBorder,
                                borderColorHex = draftWidget.borderColorHex,
                                borderWidthDp = draftWidget.borderWidthDp,
                                isPreview = true,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .padding(horizontal = 12.dp)
                                ) {
                                    val previewTint = widgetContentColor(
                                        backgroundEnabled = draftWidget.backgroundEnabled,
                                        backgroundColorHex = draftWidget.backgroundColorHex,
                                        backgroundOpacity = draftWidget.backgroundOpacity,
                                        wallpaperStyle = preferences.wallpaperStyle,
                                        customWallpaperUri = preferences.customWallpaperUri
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.Widgets,
                                        contentDescription = null,
                                        tint = previewTint,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = draftWidget.providerLabel ?: "App Widget",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = previewTint,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Background",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Show surface card behind widget",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = surfaceExpanded,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    applyWidgetUpdate(
                                        draftWidget.copy(
                                            backgroundEnabled = true,
                                            backgroundOpacity = if (draftWidget.backgroundOpacity <= 0.01f) 0.34f else draftWidget.backgroundOpacity,
                                            backgroundBlurDp = if (draftWidget.backgroundBlurDp <= 0.5f) 10f else draftWidget.backgroundBlurDp,
                                            showBorder = true
                                        )
                                    )
                                } else {
                                    applyWidgetUpdate(
                                        draftWidget.copy(
                                            backgroundEnabled = false,
                                            showBorder = false
                                        )
                                    )
                                }
                            },
                            modifier = Modifier.testTag("widget_settings_bg_switch")
                        )
                    }

                    if (surfaceExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Widget Style",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .testTag("widget_settings_style_row")
                            ) {
                                FilterChip(
                                    selected = isFrosted,
                                    onClick = {
                                        applyWidgetUpdate(
                                            draftWidget.copy(
                                                backgroundEnabled = true,
                                                backgroundOpacity = 0.34f,
                                                backgroundBlurDp = 10f,
                                                showBorder = true
                                            )
                                        )
                                    },
                                    label = { Text("Frosted") },
                                    modifier = Modifier.testTag("widget_settings_style_frosted")
                                )
                                FilterChip(
                                    selected = isSolid,
                                    onClick = {
                                        val nextBg = draftWidget.backgroundColorHex ?: 0xFFF4F1EAL
                                        val nextBorder = if (draftWidget.borderColorHex == nextBg) {
                                            if (nextBg == 0xFFF4F1EAL || nextBg == 0xFFFFFFFFL) 0xFF1A1C19L else 0xFFFFFFFFL
                                        } else {
                                            draftWidget.borderColorHex
                                        }
                                        applyWidgetUpdate(
                                            draftWidget.copy(
                                                backgroundEnabled = true,
                                                backgroundOpacity = 1.0f,
                                                backgroundBlurDp = 0f,
                                                backgroundColorHex = nextBg,
                                                borderColorHex = nextBorder,
                                                showBorder = true
                                            )
                                        )
                                    },
                                    label = { Text("Solid") },
                                    modifier = Modifier.testTag("widget_settings_style_solid")
                                )
                                FilterChip(
                                    selected = isOutline,
                                    onClick = {
                                        applyWidgetUpdate(
                                            draftWidget.copy(
                                                backgroundEnabled = false,
                                                backgroundOpacity = 0f,
                                                backgroundBlurDp = 0f,
                                                showBorder = true
                                            )
                                        )
                                    },
                                    label = { Text("Outline") },
                                    modifier = Modifier.testTag("widget_settings_style_outline")
                                )
                            }
                        }

                        // Per-preset customization controls:
                        // Frosted -> Color, Opacity, Blur, Border, Border Color, Border Width
                        // Solid   -> Color, Opacity, Border, Border Color, Border Width
                        // Outline -> Border Color, Border Width
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("widget_settings_bg_customization")
                        ) {
                            if (isFrosted || isSolid) {
                                Text(
                                    text = "Background Color",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .testTag("widget_settings_color_row")
                                ) {
                                    DockColorSwatches.forEach { (name, hex) ->
                                        val selected = draftWidget.backgroundColorHex == hex
                                        val swatchColor = hex?.let { Color(it) } ?: MaterialTheme.colorScheme.surface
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
                                                .clickable { applyWidgetUpdate(draftWidget.copy(backgroundColorHex = hex)) }
                                                .testTag("widget_settings_color_${name.lowercase()}")
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Check,
                                                    contentDescription = name,
                                                    tint = if (swatchColor.luminance() > 0.5f) {
                                                        Color(0xFF1A1C19)
                                                    } else {
                                                        Color.White
                                                    },
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = "Background Opacity (${(draftWidget.backgroundOpacity * 100).roundToInt()}%)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Slider(
                                    value = draftWidget.backgroundOpacity.coerceIn(0f, 1f),
                                    onValueChange = { applyWidgetUpdate(draftWidget.copy(backgroundOpacity = it.coerceIn(0f, 1f))) },
                                    valueRange = 0f..1f,
                                    modifier = Modifier.testTag("widget_settings_opacity_slider")
                                )
                            }

                            if (isFrosted) {
                                Text(
                                    text = "Background Blur (${draftWidget.backgroundBlurDp.roundToInt()} dp)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Slider(
                                    value = draftWidget.backgroundBlurDp.coerceIn(1f, 24f),
                                    onValueChange = { applyWidgetUpdate(draftWidget.copy(backgroundBlurDp = it.coerceIn(1f, 24f))) },
                                    valueRange = 1f..24f,
                                    modifier = Modifier.testTag("widget_settings_blur_slider")
                                )
                            }

                            if (isFrosted || isSolid) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Border",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Switch(
                                        checked = draftWidget.showBorder,
                                        onCheckedChange = { applyWidgetUpdate(draftWidget.copy(showBorder = it)) },
                                        modifier = Modifier.testTag("widget_settings_border_toggle")
                                    )
                                }
                            }

                            if (draftWidget.showBorder || isOutline) {
                                val borderSwatches = remember {
                                    listOf(
                                        "Auto" to null,
                                        "White" to 0xFFFFFFFFL,
                                        "Alabaster" to 0xFFF4F1EAL,
                                        "Ink" to 0xFF1A1C19L,
                                        "Sage" to 0xFF548264L,
                                        "Slate" to 0xFF4A6F94L,
                                        "Clay" to 0xFFB55D45L,
                                        "Gold" to 0xFFC59B43L,
                                        "Plum" to 0xFF72649EL
                                    )
                                }
                                Text(
                                    text = "Border Color",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .testTag("widget_settings_border_color_row")
                                ) {
                                    borderSwatches.forEach { (name, hex) ->
                                        val selected = draftWidget.borderColorHex == hex
                                        val swatchColor = hex?.let { Color(it) } ?: MaterialTheme.colorScheme.outline
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor)
                                                .border(
                                                    width = if (selected) 2.5.dp else 1.dp,
                                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                    shape = CircleShape
                                                )
                                                .clickable { applyWidgetUpdate(draftWidget.copy(borderColorHex = hex)) }
                                                .testTag("widget_settings_border_color_${name.lowercase()}")
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Check,
                                                    contentDescription = name,
                                                    tint = if (swatchColor.luminance() > 0.5f) {
                                                        Color(0xFF1A1C19)
                                                    } else {
                                                        Color.White
                                                    },
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = "Border Width (${String.format(Locale.US, "%.1f", draftWidget.borderWidthDp)} dp)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Slider(
                                    value = draftWidget.borderWidthDp.coerceIn(0.5f, 5f),
                                    onValueChange = { applyWidgetUpdate(draftWidget.copy(borderWidthDp = it.coerceIn(0.5f, 5f))) },
                                    valueRange = 0.5f..5f,
                                    modifier = Modifier.testTag("widget_settings_border_width_slider")
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    when (draftWidget.builtInType) {
                        BuiltInWidgetType.CLOCK -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("24-Hour Time", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                Switch(
                                    checked = draftWidget.clockUse24Hour,
                                    onCheckedChange = { applyWidgetUpdate(draftWidget.copy(clockUse24Hour = it)) },
                                    modifier = Modifier.testTag("widget_settings_clock_24h")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Show Seconds", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                Switch(
                                    checked = draftWidget.clockShowSeconds,
                                    onCheckedChange = { applyWidgetUpdate(draftWidget.copy(clockShowSeconds = it)) },
                                    modifier = Modifier.testTag("widget_settings_clock_seconds")
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(AlarmClock.ACTION_SHOW_ALARMS)
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("widget_settings_open_source_app")
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open Clock App")
                            }
                        }

                        BuiltInWidgetType.AT_A_GLANCE -> {
                            Text(
                                text = "Focus Mode",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                FOCUS_MODES.forEach { mode ->
                                    FilterChip(
                                        selected = draftWidget.atAGlanceFocusMode == mode,
                                        onClick = { applyWidgetUpdate(draftWidget.copy(atAGlanceFocusMode = mode)) },
                                        label = { Text(mode) }
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_MAIN)
                                                .addCategory(Intent.CATEGORY_APP_CALENDAR)
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("widget_settings_open_source_app")
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open Calendar App")
                            }
                        }

                        BuiltInWidgetType.QUICK_NOTE -> {
                            OutlinedTextField(
                                value = noteDraft,
                                onValueChange = { noteDraft = it },
                                label = { Text("Note Text") },
                                maxLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Mark Completed", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                Switch(
                                    checked = draftWidget.quickNoteCompleted,
                                    onCheckedChange = { applyWidgetUpdate(draftWidget.copy(quickNoteCompleted = it)) }
                                )
                            }
                        }

                        BuiltInWidgetType.DEVICE_VITALS -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Show Storage Details", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                Switch(
                                    checked = draftWidget.vitalsExpanded,
                                    onCheckedChange = { applyWidgetUpdate(draftWidget.copy(vitalsExpanded = it)) }
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_SETTINGS)
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("widget_settings_open_source_app")
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open Device Settings")
                            }
                        }

                        null -> {
                            if (onLaunchSystemWidgetSettings != null) {
                                OutlinedButton(
                                    onClick = {
                                        onDismiss()
                                        onLaunchSystemWidgetSettings()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("widget_settings_open_source_app")
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Open App Widget Settings")
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (draftWidget.builtInType == BuiltInWidgetType.QUICK_NOTE && noteDraft.trim() != quickNoteText) {
                        onUpdateQuickNote(noteDraft.trim())
                    }
                    onDismiss()
                },
                modifier = Modifier.testTag("widget_settings_done_button")
            ) {
                Text("Done")
            }
        },
        modifier = Modifier.testTag("builtin_widget_settings_dialog")
    )
}

private enum class WidgetActionStyle {
    TONAL,
    DESTRUCTIVE,
    PRIMARY
}

@Composable
private fun WidgetDropdownMenuRow(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    style: WidgetActionStyle,
    onClick: () -> Unit,
    trailingBadge: String? = null,
    modifier: Modifier = Modifier
) {
    val contentColor = when (style) {
        WidgetActionStyle.PRIMARY -> MaterialTheme.colorScheme.primary
        WidgetActionStyle.DESTRUCTIVE -> MaterialTheme.colorScheme.error
        WidgetActionStyle.TONAL -> MaterialTheme.colorScheme.onSurface
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (style == WidgetActionStyle.PRIMARY) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = contentColor,
                maxLines = 1
            )
        }
        if (trailingBadge != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (style == WidgetActionStyle.PRIMARY) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
                contentColor = if (style == WidgetActionStyle.PRIMARY) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            ) {
                Text(
                    text = trailingBadge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun BuiltInWidgetControlChip(
    label: String,
    active: Boolean,
    contentColor: Color,
    fontFamily: FontFamily,
    interactive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgAlpha = if (active) 0.24f else 0.11f
    val borderAlpha = if (active) 0.55f else 0.24f
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = contentColor.copy(alpha = bgAlpha),
        contentColor = contentColor,
        border = BorderStroke(1.dp, contentColor.copy(alpha = borderAlpha)),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .then(if (interactive) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = fontFamily,
                fontSize = 10.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
            ),
            color = contentColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun BuiltInWidgetControlIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    contentColor: Color,
    interactive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = contentColor.copy(alpha = 0.13f),
        contentColor = contentColor,
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.25f)),
        modifier = modifier
            .size(26.dp)
            .clip(CircleShape)
            .then(if (interactive) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun ClockWidgetContent(
    widget: HomeWidgetItem,
    typo: ResolvedWidgetTypography,
    interactive: Boolean,
    onUpdateWidget: (HomeWidgetItem) -> Unit
) {
    val context = LocalContext.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(widget.clockShowSeconds) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            val delayMs = if (widget.clockShowSeconds) {
                1_000L - (nowMillis % 1_000L)
            } else {
                60_000L - (nowMillis % 60_000L)
            }
            delay(delayMs.coerceIn(250L, 60_000L))
        }
    }
    val pattern = when {
        widget.clockUse24Hour && widget.clockShowSeconds -> "HH:mm:ss"
        widget.clockUse24Hour -> "HH:mm"
        widget.clockShowSeconds -> "h:mm:ss a"
        else -> "h:mm a"
    }
    val timeText = remember(nowMillis, pattern) {
        SimpleDateFormat(pattern, Locale.getDefault()).format(Date(nowMillis))
    }
    val dateText = remember(nowMillis) {
        SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date(nowMillis))
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        val availH = maxHeight
        val availW = maxWidth
        val compactHeight = availH < 92.dp
        val compactWidth = availW < 160.dp
        val baseTimeSp = when {
            compactWidth -> 24f
            compactHeight -> 30f
            widget.clockShowSeconds -> 36f
            else -> 44f
        }
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = timeText,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = typo.fontFamily,
                    fontSize = (baseTimeSp * typo.textSizeScale).coerceIn(18f, 62f).sp,
                    lineHeight = ((baseTimeSp + 4f) * typo.textSizeScale).coerceIn(22f, 66f).sp,
                    fontWeight = if (typo.textBold) FontWeight.ExtraBold else FontWeight.Light,
                    letterSpacing = (-0.8).sp,
                    shadow = typo.textShadow
                ),
                color = typo.contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!compactWidth) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = typo.fontFamily,
                        fontSize = (12.5f * typo.textSizeScale).coerceIn(9.5f, 18f).sp,
                        fontWeight = if (typo.textBold) FontWeight.Bold else FontWeight.Medium,
                        shadow = typo.textShadow
                    ),
                    color = typo.contentColor.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (availH >= 76.dp && availW >= 140.dp) {
                Spacer(modifier = Modifier.height(if (compactHeight) 3.dp else 6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.testTag("widget_controls_clock_${widget.id}")
                ) {
                    BuiltInWidgetControlChip(
                        label = if (widget.clockUse24Hour) "24H" else "12H",
                        active = widget.clockUse24Hour,
                        contentColor = typo.contentColor,
                        fontFamily = typo.fontFamily,
                        interactive = interactive,
                        onClick = { onUpdateWidget(widget.copy(clockUse24Hour = !widget.clockUse24Hour)) },
                        modifier = Modifier.testTag("widget_ctrl_clock_format_${widget.id}")
                    )
                    BuiltInWidgetControlChip(
                        label = if (widget.clockShowSeconds) ":ss On" else ":ss",
                        active = widget.clockShowSeconds,
                        contentColor = typo.contentColor,
                        fontFamily = typo.fontFamily,
                        interactive = interactive,
                        onClick = { onUpdateWidget(widget.copy(clockShowSeconds = !widget.clockShowSeconds)) },
                        modifier = Modifier.testTag("widget_ctrl_clock_seconds_${widget.id}")
                    )
                    BuiltInWidgetControlIcon(
                        icon = Icons.Outlined.Alarm,
                        contentDescription = "Open Alarms",
                        contentColor = typo.contentColor,
                        interactive = interactive,
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(AlarmClock.ACTION_SHOW_ALARMS)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        modifier = Modifier.testTag("widget_ctrl_clock_alarm_${widget.id}")
                    )
                }
            }
        }
    }
}

@Composable
private fun AtAGlanceWidgetContent(
    widget: HomeWidgetItem,
    typo: ResolvedWidgetTypography,
    interactive: Boolean,
    onUpdateWidget: (HomeWidgetItem) -> Unit
) {
    val context = LocalContext.current
    val dateLabel = remember {
        SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date())
    }
    val batteryPct = remember { readBatteryStatus(context).first }
    val focusMode = widget.atAGlanceFocusMode.ifBlank { "Calm" }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        val compactWidth = maxWidth < 180.dp
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = typo.fontFamily,
                        fontSize = (14.5f * typo.textSizeScale).coerceIn(10.5f, 21f).sp,
                        fontWeight = if (typo.textBold) FontWeight.Bold else FontWeight.Medium,
                        shadow = typo.textShadow
                    ),
                    color = typo.contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.testTag("widget_controls_glance_${widget.id}")
                ) {
                    BuiltInWidgetControlChip(
                        label = focusMode,
                        active = focusMode != "Calm",
                        contentColor = typo.contentColor,
                        fontFamily = typo.fontFamily,
                        interactive = interactive,
                        onClick = {
                            val idx = FOCUS_MODES.indexOf(focusMode)
                            val next = FOCUS_MODES[(idx + 1).mod(FOCUS_MODES.size)]
                            onUpdateWidget(widget.copy(atAGlanceFocusMode = next))
                        },
                        modifier = Modifier.testTag("widget_ctrl_glance_mode_${widget.id}")
                    )
                    if (!compactWidth) {
                        BuiltInWidgetControlIcon(
                            icon = Icons.Outlined.CalendarToday,
                            contentDescription = "Open Calendar",
                            contentColor = typo.contentColor,
                            interactive = interactive,
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_MAIN)
                                            .addCategory(Intent.CATEGORY_APP_CALENDAR)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            },
                            modifier = Modifier.testTag("widget_ctrl_glance_calendar_${widget.id}")
                        )
                    }
                }
            }
            if (!compactWidth) {
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f))
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.BatteryStd,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "${batteryPct}%",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = typo.fontFamily,
                            fontSize = (11.5f * typo.textSizeScale).coerceIn(9.5f, 16f).sp,
                            fontWeight = if (typo.textBold) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickNoteWidgetContent(
    widget: HomeWidgetItem,
    note: String,
    typo: ResolvedWidgetTypography,
    interactive: Boolean,
    onUpdateWidget: (HomeWidgetItem) -> Unit,
    onRequestEditQuickNote: () -> Unit,
    onClearQuickNote: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (widget.quickNoteCompleted) {
                Icons.Outlined.CheckCircle
            } else {
                Icons.Outlined.RadioButtonUnchecked
            },
            contentDescription = if (widget.quickNoteCompleted) "Mark note active" else "Mark note done",
            tint = typo.contentColor.copy(alpha = if (widget.quickNoteCompleted) 0.95f else 0.78f),
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .then(
                    if (interactive) {
                        Modifier.clickable {
                            onUpdateWidget(widget.copy(quickNoteCompleted = !widget.quickNoteCompleted))
                        }
                    } else {
                        Modifier
                    }
                )
                .testTag("widget_ctrl_note_done_${widget.id}")
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (widget.quickNoteCompleted) "Quick Note · Done" else "Quick Note",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = typo.fontFamily,
                    fontSize = (10.5f * typo.textSizeScale).coerceIn(9f, 15f).sp,
                    fontWeight = if (typo.textBold) FontWeight.Bold else FontWeight.Medium,
                    shadow = typo.textShadow
                ),
                color = typo.contentColor.copy(alpha = 0.78f),
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = note.ifBlank { "Tap edit to jot a calm intention…" },
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = typo.fontFamily,
                    fontSize = (13f * typo.textSizeScale).coerceIn(10f, 18.5f).sp,
                    fontWeight = if (typo.textBold) FontWeight.Bold else FontWeight.Normal,
                    textDecoration = if (widget.quickNoteCompleted && note.isNotBlank()) {
                        TextDecoration.LineThrough
                    } else {
                        TextDecoration.None
                    },
                    shadow = typo.textShadow
                ),
                color = if (note.isBlank() || widget.quickNoteCompleted) {
                    typo.contentColor.copy(alpha = 0.68f)
                } else {
                    typo.contentColor
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.testTag("widget_controls_note_${widget.id}")
        ) {
            BuiltInWidgetControlIcon(
                icon = Icons.Outlined.Edit,
                contentDescription = "Edit Quick Note",
                contentColor = typo.contentColor,
                interactive = interactive,
                onClick = onRequestEditQuickNote,
                modifier = Modifier.testTag("widget_ctrl_note_edit_${widget.id}")
            )
            if (note.isNotBlank()) {
                BuiltInWidgetControlIcon(
                    icon = Icons.Outlined.Close,
                    contentDescription = "Clear Quick Note",
                    contentColor = typo.contentColor,
                    interactive = interactive,
                    onClick = onClearQuickNote,
                    modifier = Modifier.testTag("widget_ctrl_note_clear_${widget.id}")
                )
            }
        }
    }
}

@Composable
private fun DeviceVitalsWidgetContent(
    widget: HomeWidgetItem,
    typo: ResolvedWidgetTypography,
    interactive: Boolean,
    onUpdateWidget: (HomeWidgetItem) -> Unit
) {
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }
    val (batteryPct, isCharging) = remember(refreshTick) { readBatteryStatus(context) }
    val networkLabel = remember(refreshTick) { readNetworkLabel(context) }
    val freeStorageGb = remember(refreshTick) { readFreeStorageGb() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (isCharging) Icons.Outlined.BatteryChargingFull else Icons.Outlined.BatteryStd,
                    contentDescription = null,
                    tint = typo.contentColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = "$batteryPct% Battery",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = typo.fontFamily,
                            fontSize = (13f * typo.textSizeScale).coerceIn(10f, 18.5f).sp,
                            fontWeight = if (typo.textBold) FontWeight.Bold else FontWeight.Medium,
                            shadow = typo.textShadow
                        ),
                        color = typo.contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${if (isCharging) "Charging" else "On battery"} · $networkLabel",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = typo.fontFamily,
                            fontSize = (11f * typo.textSizeScale).coerceIn(9f, 15.5f).sp,
                            fontWeight = if (typo.textBold) FontWeight.SemiBold else FontWeight.Normal,
                            shadow = typo.textShadow
                        ),
                        color = typo.contentColor.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.testTag("widget_controls_vitals_${widget.id}")
            ) {
                BuiltInWidgetControlIcon(
                    icon = Icons.Outlined.Refresh,
                    contentDescription = "Refresh vitals",
                    contentColor = typo.contentColor,
                    interactive = interactive,
                    onClick = { refreshTick++ },
                    modifier = Modifier.testTag("widget_ctrl_vitals_refresh_${widget.id}")
                )
                BuiltInWidgetControlIcon(
                    icon = if (widget.vitalsExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (widget.vitalsExpanded) "Collapse vitals" else "Expand vitals",
                    contentColor = typo.contentColor,
                    interactive = interactive,
                    onClick = { onUpdateWidget(widget.copy(vitalsExpanded = !widget.vitalsExpanded)) },
                    modifier = Modifier.testTag("widget_ctrl_vitals_expand_${widget.id}")
                )
                BuiltInWidgetControlIcon(
                    icon = if (networkLabel == "Offline") Icons.Outlined.WifiOff else Icons.Outlined.Wifi,
                    contentDescription = "Connectivity settings",
                    contentColor = typo.contentColor,
                    interactive = interactive,
                    onClick = {
                        val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            Settings.Panel.ACTION_INTERNET_CONNECTIVITY
                        } else {
                            Settings.ACTION_WIFI_SETTINGS
                        }
                        runCatching {
                            context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    },
                    modifier = Modifier.testTag("widget_ctrl_vitals_network_${widget.id}")
                )
            }
        }
        if (widget.vitalsExpanded) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Storage: ${freeStorageGb} GB free",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = typo.fontFamily,
                    fontSize = (10.5f * typo.textSizeScale).coerceIn(9f, 15f).sp,
                    fontWeight = if (typo.textBold) FontWeight.Bold else FontWeight.Medium,
                    shadow = typo.textShadow
                ),
                color = typo.contentColor.copy(alpha = 0.82f),
                maxLines = 1,
                modifier = Modifier.testTag("widget_vitals_expanded_info_${widget.id}")
            )
        }
    }
}

@Composable
private fun SystemAppWidgetContent(
    appWidgetId: Int,
    fallbackLabel: String,
    widthDp: Dp,
    heightDp: Dp,
    widgetController: AppWidgetController
) {
    val hostView = remember(appWidgetId) { widgetController.createHostView(appWidgetId) }
    val wDp = widthDp.value.toInt().coerceAtLeast(48)
    val hDp = heightDp.value.toInt().coerceAtLeast(48)
    LaunchedEffect(hostView, wDp, hDp) {
        if (hostView != null) {
            widgetController.updateWidgetSize(hostView, wDp, hDp)
        }
    }
    if (hostView != null) {
        AndroidView(
            factory = { hostView },
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp)
        )
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$fallbackLabel (unavailable — long-press to remove)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

data class WidgetGridBounds(
    val col: Int,
    val row: Int,
    val colSpan: Int,
    val rowSpan: Int
)

private enum class ResizeCorner {
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT
}

@Composable
private fun BoxScope.WidgetCornerResizeHandle(
    corner: ResizeCorner,
    alignment: Alignment,
    tag: String,
    widgetId: String,
    otherPageWidgets: List<HomeWidgetItem>,
    touchSize: Dp,
    contentInset: Dp,
    safeCol: Int,
    safeRow: Int,
    currentColSpan: Int,
    currentRowSpan: Int,
    gridCols: Int,
    gridRows: Int,
    cellWidthPx: Float,
    cellHeightPx: Float,
    onPreviewBoundsChanged: (WidgetGridBounds?) -> Unit,
    onSetGridBounds: (cellCol: Int, cellRow: Int, colSpan: Int, rowSpan: Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var isActivelyDragging by remember { mutableStateOf(false) }

    val latestSafeCol by rememberUpdatedState(safeCol)
    val latestSafeRow by rememberUpdatedState(safeRow)
    val latestColSpan by rememberUpdatedState(currentColSpan)
    val latestRowSpan by rememberUpdatedState(currentRowSpan)
    val latestGridCols by rememberUpdatedState(gridCols)
    val latestGridRows by rememberUpdatedState(gridRows)
    val latestCellWidthPx by rememberUpdatedState(cellWidthPx)
    val latestCellHeightPx by rememberUpdatedState(cellHeightPx)
    val latestOtherWidgets by rememberUpdatedState(otherPageWidgets)
    val latestOnPreviewBoundsChanged by rememberUpdatedState(onPreviewBoundsChanged)
    val latestOnSetGridBounds by rememberUpdatedState(onSetGridBounds)

    fun rectIsClear(left: Int, top: Int, right: Int, bottom: Int, maxCols: Int, maxRows: Int): Boolean {
        val cSpan = (right - left).coerceAtLeast(1)
        val rSpan = (bottom - top).coerceAtLeast(1)
        return latestOtherWidgets.none { other ->
            other.overlapsRect(left, top, cSpan, rSpan, maxCols, maxRows)
        }
    }

    Box(
        contentAlignment = alignment,
        modifier = Modifier
            .align(alignment)
            .zIndex(30f)
            .size(touchSize)
            .pointerInput(widgetId, corner) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    down.consume()

                    isActivelyDragging = true
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                    val startLeft = latestSafeCol
                    val startTop = latestSafeRow
                    val startColSpan = latestColSpan
                    val startRowSpan = latestRowSpan
                    val startRight = startLeft + startColSpan
                    val startBottom = startTop + startRowSpan

                    var targetLeft = startLeft
                    var targetTop = startTop
                    var targetRight = startRight
                    var targetBottom = startBottom

                    // Accumulate pointer deltas across BOTH X and Y axes continuously so horizontal,
                    // vertical, and diagonal corner drags resize smoothly across every grid size.
                    var totalDx = 0f
                    var totalDy = 0f
                    latestOnPreviewBoundsChanged(
                        WidgetGridBounds(targetLeft, targetTop, startColSpan, startRowSpan)
                    )

                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed) {
                                change?.consume()
                                break
                            }
                            val delta = change.positionChange()
                            change.consume()
                            if (delta == Offset.Zero) continue

                            totalDx += delta.x
                            totalDy += delta.y

                            val cellW = latestCellWidthPx.coerceAtLeast(36f)
                            val cellH = latestCellHeightPx.coerceAtLeast(36f)
                            val maxCols = latestGridCols.coerceAtLeast(1)
                            val maxRows = latestGridRows.coerceAtLeast(1)

                            val colDelta = (totalDx / cellW).roundToInt()
                            val rowDelta = (totalDy / cellH).roundToInt()

                            var candLeft = startLeft
                            var candTop = startTop
                            var candRight = startRight
                            var candBottom = startBottom

                            when (corner) {
                                ResizeCorner.TOP_LEFT -> {
                                    candLeft = (startLeft + colDelta).coerceIn(0, (startRight - 1).coerceAtLeast(0))
                                    candTop = (startTop + rowDelta).coerceIn(0, (startBottom - 1).coerceAtLeast(0))
                                }
                                ResizeCorner.TOP_RIGHT -> {
                                    candRight = (startRight + colDelta).coerceIn(startLeft + 1, maxCols)
                                    candTop = (startTop + rowDelta).coerceIn(0, (startBottom - 1).coerceAtLeast(0))
                                }
                                ResizeCorner.BOTTOM_LEFT -> {
                                    candLeft = (startLeft + colDelta).coerceIn(0, (startRight - 1).coerceAtLeast(0))
                                    candBottom = (startBottom + rowDelta).coerceIn(startTop + 1, maxRows)
                                }
                                ResizeCorner.BOTTOM_RIGHT -> {
                                    candRight = (startRight + colDelta).coerceIn(startLeft + 1, maxCols)
                                    candBottom = (startBottom + rowDelta).coerceIn(startTop + 1, maxRows)
                                }
                            }

                            // Support simultaneous diagonal expansion/shrinking while preventing overlap;
                            // if the full diagonal rectangle collides with a neighbor, slide each free axis independently.
                            var nextLeft = targetLeft
                            var nextTop = targetTop
                            var nextRight = targetRight
                            var nextBottom = targetBottom

                            if (rectIsClear(candLeft, candTop, candRight, candBottom, maxCols, maxRows)) {
                                nextLeft = candLeft
                                nextTop = candTop
                                nextRight = candRight
                                nextBottom = candBottom
                            } else {
                                if (rectIsClear(candLeft, targetTop, candRight, targetBottom, maxCols, maxRows)) {
                                    nextLeft = candLeft
                                    nextRight = candRight
                                }
                                if (rectIsClear(nextLeft, candTop, nextRight, candBottom, maxCols, maxRows)) {
                                    nextTop = candTop
                                    nextBottom = candBottom
                                }
                            }

                            if (nextLeft != targetLeft ||
                                nextTop != targetTop ||
                                nextRight != targetRight ||
                                nextBottom != targetBottom
                            ) {
                                targetLeft = nextLeft
                                targetTop = nextTop
                                targetRight = nextRight
                                targetBottom = nextBottom
                                val nextColSpan = (targetRight - targetLeft).coerceAtLeast(1)
                                val nextRowSpan = (targetBottom - targetTop).coerceAtLeast(1)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                latestOnPreviewBoundsChanged(
                                    WidgetGridBounds(targetLeft, targetTop, nextColSpan, nextRowSpan)
                                )
                            }
                        }
                    } finally {
                        isActivelyDragging = false
                        latestOnPreviewBoundsChanged(null)
                        val finalColSpan = (targetRight - targetLeft).coerceAtLeast(1)
                        val finalRowSpan = (targetBottom - targetTop).coerceAtLeast(1)
                        if (targetLeft != startLeft ||
                            targetTop != startTop ||
                            finalColSpan != startColSpan ||
                            finalRowSpan != startRowSpan
                        ) {
                            latestOnSetGridBounds(targetLeft, targetTop, finalColSpan, finalRowSpan)
                        }
                    }
                }
            }
            .testTag(tag)
    ) {
        val visualBoxSize = (contentInset * 2f).coerceIn(28.dp, 36.dp)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(visualBoxSize)
        ) {
            if (isActivelyDragging) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f))
                )
            }
            Surface(
                shape = CircleShape,
                color = if (isActivelyDragging) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                shadowElevation = if (isActivelyDragging) 10.dp else 6.dp,
                modifier = Modifier
                    .size(if (isActivelyDragging) 24.dp else 20.dp)
                    .border(
                        width = 2.5.dp,
                        color = MaterialTheme.colorScheme.surface,
                        shape = CircleShape
                    )
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.65f),
                        shape = CircleShape
                    )
            ) {}
        }
    }
}

private fun readBatteryStatus(context: Context): Pair<Int, Boolean> {
    return runCatching {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt() else 100
        pct to charging
    }.getOrDefault(100 to false)
}

private fun readNetworkLabel(context: Context): String {
    return runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return "Offline"
        val caps = cm.getNetworkCapabilities(network) ?: return "Offline"
        when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Connected"
        }
    }.getOrDefault("Connected")
}

private fun readFreeStorageGb(): Int {
    return runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        (stat.availableBytes / (1024L * 1024L * 1024L)).toInt().coerceAtLeast(1)
    }.getOrDefault(32)
}
