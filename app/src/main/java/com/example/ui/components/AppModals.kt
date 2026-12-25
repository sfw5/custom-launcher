package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import kotlin.math.abs
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.example.data.SystemWidgetProviderItem
import com.example.model.AppOverride
import com.example.model.BuiltInWidgetType
import com.example.model.HomeWidgetItem
import com.example.model.IconPackDrawableEntry
import com.example.model.IconPackStyle
import com.example.model.LauncherAppInfo
import com.example.model.LauncherPreferences

private fun launchAppUninstall(context: Context, packageName: String) {
    val pkgUri = Uri.fromParts("package", packageName, null)
    val deleteIntent = Intent(Intent.ACTION_DELETE, pkgUri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val launchedDelete = runCatching {
        context.startActivity(deleteIntent)
        true
    }.getOrDefault(false)
    if (launchedDelete) return

    @Suppress("DEPRECATION")
    val uninstallIntent = Intent(Intent.ACTION_UNINSTALL_PACKAGE, pkgUri).apply {
        putExtra(Intent.EXTRA_RETURN_RESULT, false)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val launchedUninstall = runCatching {
        context.startActivity(uninstallIntent)
        true
    }.getOrDefault(false)
    if (launchedUninstall) return

    runCatching {
        val detailsIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(detailsIntent)
    }
}

@Composable
fun AppIconPopupMenu(
    app: LauncherAppInfo,
    anchorOffset: Offset,
    isPinnedHome: Boolean,
    isPinnedDock: Boolean,
    isHidden: Boolean,
    iconPackStyle: IconPackStyle,
    override: AppOverride?,
    externalDrawable: android.graphics.drawable.Drawable? = null,
    notificationBadgesEnabled: Boolean = false,
    badgeCount: Int = 0,
    onIncrementBadge: () -> Unit = {},
    onDecrementBadge: () -> Unit = {},
    onClearBadge: () -> Unit = {},
    onRemoveFromFolder: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onTogglePinHome: () -> Unit,
    onTogglePinDock: () -> Unit,
    onEditIconAndLabel: () -> Unit,
    onToggleHidden: () -> Unit,
    anchorBoundsInRoot: Rect? = null,
    anchorFallbackHeightDp: androidx.compose.ui.unit.Dp = 88.dp,
    removeTargetBoundsInRoot: Rect? = null,
    onRemoveIconAction: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
    ) {
        val screenW = with(density) { maxWidth.toPx() }
        val screenH = with(density) { maxHeight.toPx() }
        val statusTopPx = WindowInsets.statusBars.getTop(density).toFloat()
        val navBottomPx = WindowInsets.navigationBars.getBottom(density).toFloat()
        val menuW = with(density) { 224.dp.toPx() }
        val badgeRows = if (notificationBadgesEnabled && !app.isInternalSettings) {
            if (badgeCount > 0) 3 else 1
        } else {
            0
        }
        val rowCount = 4 + badgeRows + (if (onRemoveFromFolder != null) 1 else 0) + (if (!app.isInternalSettings) 2 else 0)
        val menuEstH = with(density) { (60 + rowCount * 44).dp.toPx() }
        var measuredMenuHeightPx by remember(
            app.key,
            isPinnedHome,
            isPinnedDock,
            isHidden,
            badgeCount,
            onRemoveFromFolder != null
        ) {
            mutableFloatStateOf(0f)
        }
        val pad = with(density) { 12.dp.toPx() }
        val gap = with(density) { 10.dp.toPx() }
        val topSafe = statusTopPx + pad
        val bottomSafe = (screenH - navBottomPx - pad).coerceAtLeast(topSafe + 120f)
        val fallbackTileHeightPx = with(density) { anchorFallbackHeightDp.toPx() }
        val labelClearancePx = with(density) { 26.dp.toPx() }
        val effectiveBounds = anchorBoundsInRoot ?: removeTargetBoundsInRoot
        val hasAnchor = anchorOffset != Offset.Zero || effectiveBounds != null

        val avoidTop = when {
            effectiveBounds != null && anchorOffset != Offset.Zero -> minOf(effectiveBounds.top, anchorOffset.y)
            effectiveBounds != null -> effectiveBounds.top
            else -> anchorOffset.y
        }
        val avoidBottom = when {
            anchorBoundsInRoot != null -> anchorBoundsInRoot.bottom
            removeTargetBoundsInRoot != null -> removeTargetBoundsInRoot.bottom + labelClearancePx
            else -> anchorOffset.y + fallbackTileHeightPx
        }
        val avoidCenterX = when {
            effectiveBounds != null -> effectiveBounds.center.x
            anchorOffset != Offset.Zero -> anchorOffset.x
            else -> screenW / 2f
        }

        val spaceAbove = (avoidTop - gap - topSafe).coerceAtLeast(0f)
        val spaceBelow = (bottomSafe - (avoidBottom + gap)).coerceAtLeast(0f)
        val effectiveMenuH = if (measuredMenuHeightPx > 0f) measuredMenuHeightPx else menuEstH
        val placeAbove = when {
            !hasAnchor -> false
            effectiveMenuH <= spaceAbove -> true
            effectiveMenuH <= spaceBelow -> false
            else -> spaceAbove >= spaceBelow
        }
        val maxAllowedHeightPx = if (!hasAnchor) {
            (bottomSafe - topSafe).coerceAtLeast(160f)
        } else {
            (if (placeAbove) spaceAbove else spaceBelow).coerceAtLeast(140f)
        }
        val clampedMenuH = effectiveMenuH.coerceAtMost(maxAllowedHeightPx)

        val targetX = if (!hasAnchor) {
            ((screenW - menuW) / 2f).coerceAtLeast(pad)
        } else {
            (avoidCenterX - menuW / 2f).coerceIn(pad, (screenW - menuW - pad).coerceAtLeast(pad))
        }
        val targetY = when {
            !hasAnchor ->
                ((screenH - clampedMenuH) / 2f).coerceIn(topSafe, (bottomSafe - clampedMenuH).coerceAtLeast(topSafe))
            placeAbove ->
                (avoidTop - gap - clampedMenuH).coerceAtLeast(topSafe)
            else ->
                (avoidBottom + gap).coerceAtMost((bottomSafe - clampedMenuH).coerceAtLeast(topSafe))
        }

        if (removeTargetBoundsInRoot != null && onRemoveIconAction != null) {
            val hitSizeDp = 40.dp
            val badgeCenterOffsetPx = with(density) { 10.dp.toPx() }
            val hitHalfPx = with(density) { (hitSizeDp / 2).toPx() }
            val hitX = (removeTargetBoundsInRoot.left + badgeCenterOffsetPx - hitHalfPx)
                .coerceIn(0f, (screenW - hitHalfPx * 2f).coerceAtLeast(0f))
            val hitY = (removeTargetBoundsInRoot.top + badgeCenterOffsetPx - hitHalfPx)
                .coerceIn(0f, (screenH - hitHalfPx * 2f).coerceAtLeast(0f))
            Box(
                modifier = Modifier
                    .offset { IntOffset(hitX.roundToInt(), hitY.roundToInt()) }
                    .size(hitSizeDp)
                    .clip(CircleShape)
                    .clickable {
                        onRemoveIconAction()
                        onDismiss()
                    }
                    .testTag("context_menu_icon_remove_hit_target")
            )
        }

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 8.dp,
            shadowElevation = 14.dp,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            ),
            modifier = Modifier
                .offset { IntOffset(targetX.roundToInt(), targetY.roundToInt()) }
                .width(224.dp)
                .heightIn(max = with(density) { maxAllowedHeightPx.toDp() })
                .onSizeChanged { size ->
                    val h = size.height.toFloat()
                    if (h > 0f && kotlin.math.abs(h - measuredMenuHeightPx) > 1f) {
                        measuredMenuHeightPx = h
                    }
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag("app_context_menu_popup")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 6.dp)
            ) {
                // Compact app header + quick App Info icon
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ThemedAppIcon(
                        app = app,
                        iconPackStyle = iconPackStyle,
                        size = 28.dp,
                        override = override,
                        externalDrawable = externalDrawable
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = override?.customLabel ?: app.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (!app.isInternalSettings) {
                        IconButton(
                            onClick = {
                                onDismiss()
                                runCatching {
                                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.fromParts("package", app.key.packageName, null)
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                }
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("context_menu_app_info")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = "App Info",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                if (onRemoveFromFolder != null) {
                    PopupMenuActionRow(
                        icon = Icons.Outlined.FolderOff,
                        label = "Remove from folder",
                        onClick = {
                            onRemoveFromFolder()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("context_menu_remove_from_folder")
                    )
                }

                PopupMenuActionRow(
                    icon = Icons.Outlined.Home,
                    label = if (isPinnedHome) "Remove from Home" else "Add to Home",
                    onClick = {
                        onTogglePinHome()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("context_menu_pin_home")
                )

                PopupMenuActionRow(
                    icon = Icons.Outlined.PushPin,
                    label = if (isPinnedDock) "Remove from Dock" else "Add to Dock",
                    onClick = {
                        onTogglePinDock()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("context_menu_pin_dock")
                )

                PopupMenuActionRow(
                    icon = Icons.Outlined.Edit,
                    label = "Customize",
                    onClick = {
                        onDismiss()
                        onEditIconAndLabel()
                    },
                    modifier = Modifier.testTag("context_menu_customize_icon")
                )

                if (notificationBadgesEnabled && !app.isInternalSettings) {
                    PopupMenuActionRow(
                        icon = Icons.Outlined.NotificationsActive,
                        label = if (badgeCount > 0) "Add Badge (+1)" else "Mark Badge",
                        onClick = {
                            onIncrementBadge()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("context_menu_add_badge")
                    )
                    if (badgeCount > 0) {
                        PopupMenuActionRow(
                            icon = Icons.Outlined.RemoveCircleOutline,
                            label = "Remove 1 Badge (-1)",
                            onClick = {
                                onDecrementBadge()
                                onDismiss()
                            },
                            modifier = Modifier.testTag("context_menu_dec_badge")
                        )
                        PopupMenuActionRow(
                            icon = Icons.Outlined.NotificationsOff,
                            label = "Clear Badge ($badgeCount)",
                            onClick = {
                                onClearBadge()
                                onDismiss()
                            },
                            modifier = Modifier.testTag("context_menu_clear_badge")
                        )
                    }
                }

                if (!app.isInternalSettings) {
                    PopupMenuActionRow(
                        icon = Icons.Outlined.VisibilityOff,
                        label = if (isHidden) "Unhide" else "Hide",
                        onClick = {
                            onToggleHidden()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("context_menu_toggle_hidden")
                    )
                    PopupMenuActionRow(
                        icon = Icons.Outlined.DeleteOutline,
                        label = "Uninstall",
                        isDestructive = true,
                        onClick = {
                            onDismiss()
                            launchAppUninstall(context, app.key.packageName)
                        },
                        modifier = Modifier.testTag("context_menu_uninstall")
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    ListItem(
        headlineContent = { Text(text = label, color = tint) },
        leadingContent = { Icon(imageVector = icon, contentDescription = null, tint = tint) },
        modifier = modifier.clickable(onClick = onClick)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditAppIconDialog(
    app: LauncherAppInfo,
    currentOverride: AppOverride?,
    anchorOffset: Offset = Offset.Zero,
    activeExternalPackLabel: String? = null,
    activePackEntries: List<IconPackDrawableEntry> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (AppOverride?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var label by remember(app.key) { mutableStateOf(currentOverride?.customLabel ?: app.label) }
    var selectedPackDrawable by remember(app.key) { mutableStateOf(currentOverride?.customPackDrawableName) }
    var selectedGlyph by remember(app.key) { mutableStateOf(currentOverride?.customGlyphName) }
    var packSearchQuery by remember(app.key) { mutableStateOf("") }

    fun pushLiveOverride(
        nextLabel: String = label,
        nextPack: String? = selectedPackDrawable,
        nextGlyph: String? = selectedGlyph
    ) {
        val trimmed = nextLabel.trim().takeIf { it.isNotBlank() && it != app.label }
        if (trimmed == null && nextPack == null && nextGlyph == null) {
            onSave(null)
        } else {
            onSave(
                AppOverride(
                    customLabel = trimmed,
                    customGlyphName = nextGlyph,
                    customTintHex = null,
                    customPackDrawableName = nextPack
                )
            )
        }
    }

    val filteredPackEntries = remember(activePackEntries, packSearchQuery) {
        val clean = packSearchQuery.trim()
        if (clean.isEmpty()) {
            activePackEntries
        } else {
            activePackEntries.filter {
                it.displayName.contains(clean, ignoreCase = true) ||
                    it.drawableName.contains(clean, ignoreCase = true)
            }
        }
    }

    val filteredGlyphOptions = remember(packSearchQuery) {
        val clean = packSearchQuery.trim()
        if (clean.isEmpty()) {
            GLYPH_OPTIONS
        } else {
            GLYPH_OPTIONS.filter { (name, _) -> name.contains(clean, ignoreCase = true) }
        }
    }

    val selectedEntryDisplay = remember(activePackEntries, selectedPackDrawable, selectedGlyph) {
        when {
            selectedPackDrawable != null -> {
                activePackEntries.firstOrNull { it.drawableName == selectedPackDrawable }?.displayName
                    ?: selectedPackDrawable!!
            }
            selectedGlyph != null -> selectedGlyph!!
            else -> "Default icon"
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        BackHandler(enabled = packSearchQuery.isNotEmpty()) {
            packSearchQuery = ""
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .testTag("edit_app_panel")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 10.dp, top = 2.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Customize App",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = when {
                            activeExternalPackLabel != null -> if (activePackEntries.isNotEmpty()) {
                                "$activeExternalPackLabel · ${activePackEntries.size} icons"
                            } else {
                                "$activeExternalPackLabel · $selectedEntryDisplay"
                            }
                            app.isInternalSettings -> "Still Icons · $selectedEntryDisplay"
                            activePackEntries.isNotEmpty() -> "System Icons · ${activePackEntries.size} apps"
                            else -> "System Icons active"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(
                    onClick = {
                        label = app.label
                        selectedPackDrawable = null
                        selectedGlyph = null
                        onSave(null)
                        onDismiss()
                    },
                    modifier = Modifier.testTag("edit_app_reset_button")
                ) {
                    Text("Reset")
                }
                TextButton(
                    onClick = {
                        pushLiveOverride()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("edit_app_apply_button")
                ) {
                    Text("Apply")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = {
                        label = it
                        pushLiveOverride(nextLabel = it)
                    },
                    label = { Text("Label") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_app_label_input")
                )

                OutlinedTextField(
                    value = packSearchQuery,
                    onValueChange = { packSearchQuery = it },
                    placeholder = {
                        Text(
                            when {
                                activeExternalPackLabel != null -> "Search $activeExternalPackLabel icons…"
                                app.isInternalSettings -> "Search Still Settings icons…"
                                else -> "Search System Icons…"
                            }
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    leadingIcon = {
                        Icon(Icons.Outlined.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (packSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { packSearchQuery = "" }) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = "Clear search"
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_app_pack_search_input")
                )
            }

            // Expanded vertically scrolling icon drawer
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 20.dp)
                    .testTag("edit_app_icon_pack_menu")
            ) {
                if (activeExternalPackLabel == null && app.isInternalSettings) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 68.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("edit_app_glyph_grid")
                    ) {
                        gridItems(filteredGlyphOptions, key = { it.first }) { (glyphName, glyphVector) ->
                            val isSelected = selectedGlyph == glyphName
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        selectedGlyph = glyphName
                                        selectedPackDrawable = null
                                        pushLiveOverride(nextPack = null, nextGlyph = glyphName)
                                    }
                                    .padding(4.dp)
                                    .testTag("edit_app_glyph_${glyphName.lowercase()}")
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    },
                                    contentColor = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    border = if (isSelected) {
                                        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                                    } else {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                    },
                                    modifier = Modifier.size(54.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                        Icon(
                                            imageVector = glyphVector,
                                            contentDescription = glyphName,
                                            tint = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = glyphName,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else if (filteredPackEntries.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (activePackEntries.isEmpty()) {
                                if (activeExternalPackLabel != null) {
                                    "Loading icons from $activeExternalPackLabel…"
                                } else {
                                    "No icons available in System Icons."
                                }
                            } else {
                                "No matching icons in ${activeExternalPackLabel ?: "System Icons"}."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    val context = androidx.compose.ui.platform.LocalContext.current
                    val cachedPackResources = remember(activeExternalPackLabel, activePackEntries.firstOrNull()?.packPackage) {
                        val pkg = activePackEntries.firstOrNull()?.packPackage
                        if (!pkg.isNullOrBlank()) {
                            runCatching { context.packageManager.getResourcesForApplication(pkg) }.getOrNull()
                        } else null
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 68.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("edit_app_pack_grid")
                    ) {
                        gridItems(filteredPackEntries, key = { it.drawableName }) { entry ->
                            val isSelected = selectedPackDrawable == entry.drawableName
                            val bmp = remember(entry.drawableName, entry.drawableResId, entry.drawable) {
                                val resolvedDrawable = entry.drawable ?: if (entry.drawableResId != 0 && cachedPackResources != null) {
                                    runCatching { cachedPackResources.getDrawable(entry.drawableResId, null) }.getOrNull()
                                } else null
                                resolvedDrawable?.toImageBitmap()
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        selectedPackDrawable = entry.drawableName
                                        selectedGlyph = null
                                        pushLiveOverride(nextPack = entry.drawableName, nextGlyph = null)
                                    }
                                    .padding(4.dp)
                                    .testTag("edit_app_pack_icon_${entry.drawableName}")
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    },
                                    contentColor = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier
                                        .size(56.dp)
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                            },
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(8.dp)
                                    ) {
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp,
                                                contentDescription = entry.displayName,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.size(38.dp)
                                            )
                                        } else {
                                            Text(
                                                text = entry.displayName.take(2),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = entry.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeActionsSheet(
    onDismiss: () -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenPageManager: () -> Unit,
    onOpenWallpapers: () -> Unit,
    onOpenSettings: () -> Unit,
    onAddNewAppsToHome: () -> Unit = {}
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
                .testTag("home_actions_sheet")
        ) {
            Text(
                text = "Customize Home",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
            SheetActionRow(
                icon = Icons.Outlined.Apps,
                label = "Add New Apps to Home",
                modifier = Modifier.testTag("home_action_add_new_apps")
            ) {
                onDismiss()
                onAddNewAppsToHome()
            }
            SheetActionRow(
                icon = Icons.Outlined.Widgets,
                label = "Widgets",
                modifier = Modifier.testTag("home_action_widgets")
            ) {
                onDismiss()
                onOpenWidgets()
            }
            SheetActionRow(
                icon = Icons.Outlined.ViewCarousel,
                label = "Page Manager",
                modifier = Modifier.testTag("home_action_page_manager")
            ) {
                onDismiss()
                onOpenPageManager()
            }
            SheetActionRow(
                icon = Icons.Outlined.Home,
                label = "Wallpaper & Style",
                modifier = Modifier.testTag("home_action_wallpapers")
            ) {
                onDismiss()
                onOpenWallpapers()
            }
            SheetActionRow(
                icon = Icons.Outlined.Settings,
                label = "Still Settings",
                modifier = Modifier.testTag("home_action_settings")
            ) {
                onDismiss()
                onOpenSettings()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetPickerSheet(
    systemWidgets: List<SystemWidgetProviderItem>,
    preferences: LauncherPreferences = LauncherPreferences(),
    quickNoteText: String = preferences.quickNoteText,
    onDismiss: () -> Unit,
    onAddBuiltInWidget: (BuiltInWidgetType) -> Unit,
    onSelectSystemWidget: (SystemWidgetProviderItem) -> Unit
) {
    val context = LocalContext.current
    val headerFocusRequester = remember { FocusRequester() }
    var isSearchFocused by remember { mutableStateOf(false) }
    var dialogImeVisible by remember { mutableStateOf(false) }
    val clearSearchFocusRef = remember { mutableStateOf<() -> Unit>({}) }
    var searchQuery by remember { mutableStateOf("") }
    val isSearching = searchQuery.isNotBlank()
    val dismissKeyboardOnly = dialogImeVisible || isSearchFocused || isSearching
    val currentDismissKeyboardOnly by rememberUpdatedState(dismissKeyboardOnly)
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { target ->
            if (target == SheetValue.Hidden && currentDismissKeyboardOnly) {
                clearSearchFocusRef.value()
                false
            } else {
                true
            }
        }
    )
    val filteredBuiltIns = remember(searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) BuiltInWidgetType.entries
        else BuiltInWidgetType.entries.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.description.contains(q, ignoreCase = true) ||
                "still".contains(q, ignoreCase = true)
        }
    }
    val filteredSystemWidgets = remember(systemWidgets, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) systemWidgets
        else systemWidgets.filter {
            it.widgetLabel.contains(q, ignoreCase = true) || it.appLabel.contains(q, ignoreCase = true)
        }
    }
    val groupedSystemWidgets = remember(filteredSystemWidgets) {
        filteredSystemWidgets
            .groupBy { it.providerInfo.provider.packageName }
            .entries
            .sortedBy { (_, list) -> list.first().appLabel.lowercase() }
    }
    var expandedAppGroups by remember { mutableStateOf<Set<String>>(emptySet()) }

    val blockSheetVerticalDrag = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset = Offset(0f, available.y)

            override suspend fun onPostFling(
                consumed: Velocity,
                available: Velocity
            ): Velocity = Velocity(0f, available.y)
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (currentDismissKeyboardOnly) {
                clearSearchFocusRef.value()
            } else {
                onDismiss()
            }
        },
        properties = ModalBottomSheetProperties(
            shouldDismissOnBackPress = !dismissKeyboardOnly
        ),
        sheetState = sheetState,
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0) },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        val dialogFocusManager = LocalFocusManager.current
        val dialogKeyboardController = LocalSoftwareKeyboardController.current
        val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
        val focusManager = dialogFocusManager
        val keyboardController = dialogKeyboardController
        SideEffect {
            dialogImeVisible = imeVisible
            clearSearchFocusRef.value = {
                dialogKeyboardController?.hide()
                dialogFocusManager.clearFocus(force = true)
                runCatching { headerFocusRequester.requestFocus() }
            }
        }
        BackHandler(enabled = dismissKeyboardOnly) {
            if (dialogImeVisible || isSearchFocused) {
                keyboardController?.hide()
                focusManager.clearFocus(force = true)
                runCatching { headerFocusRequester.requestFocus() }
            } else if (searchQuery.isNotEmpty()) {
                searchQuery = ""
            }
        }
        val coroutineScope = rememberCoroutineScope()
        val sheetDragOffsetY = remember { Animatable(0f) }
        val dismissThresholdPx = with(LocalDensity.current) { 96.dp.toPx() }
        val latestOnDismiss by rememberUpdatedState(onDismiss)
        var topHandleCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

        val topPullToDismissModifier = Modifier
            .onGloballyPositioned { coords ->
                if (coords.isAttached) {
                    topHandleCoords = coords
                }
            }
            .pointerInput(dismissThresholdPx) {
                val slop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true, pass = PointerEventPass.Main)
                    val startRootPos = topHandleCoords
                        ?.takeIf { it.isAttached }
                        ?.localToRoot(down.position)
                        ?: down.position
                    var lastRootY = startRootPos.y
                    var currentOffset = sheetDragOffsetY.value.coerceAtLeast(0f)
                    var draggingDown = false
                    val velocityTracker = VelocityTracker()

                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break

                        val rootPos = topHandleCoords
                            ?.takeIf { it.isAttached }
                            ?.localToRoot(change.position)
                            ?: change.position

                        if (!draggingDown) {
                            val totalDy = rootPos.y - startRootPos.y
                            val totalDx = rootPos.x - startRootPos.x
                            // Ignore upward swipes and horizontal drags completely
                            if (totalDy < -slop || (abs(totalDx) > slop && abs(totalDx) > abs(totalDy))) {
                                break
                            }
                            if (totalDy > slop && totalDy > abs(totalDx)) {
                                draggingDown = true
                                change.consume()
                                velocityTracker.resetTracking()
                                velocityTracker.addPosition(down.uptimeMillis, startRootPos)
                                velocityTracker.addPosition(change.uptimeMillis, rootPos)
                                currentOffset = (currentOffset + (rootPos.y - lastRootY)).coerceAtLeast(0f)
                                lastRootY = rootPos.y
                                val target = currentOffset
                                coroutineScope.launch { sheetDragOffsetY.snapTo(target) }
                            }
                        } else {
                            change.consume()
                            val deltaY = rootPos.y - lastRootY
                            lastRootY = rootPos.y
                            velocityTracker.addPosition(change.uptimeMillis, rootPos)
                            currentOffset = (currentOffset + deltaY).coerceAtLeast(0f)
                            val target = currentOffset
                            coroutineScope.launch { sheetDragOffsetY.snapTo(target) }
                        }
                    }

                    if (draggingDown) {
                        val vy = runCatching { velocityTracker.calculateVelocity().y }.getOrDefault(0f)
                        val shouldDismiss = (currentOffset > dismissThresholdPx && vy >= -150f) ||
                            (vy > 500f && currentOffset > 12f)
                        if (shouldDismiss) {
                            keyboardController?.hide()
                            focusManager.clearFocus(force = true)
                            latestOnDismiss()
                        } else {
                            coroutineScope.launch {
                                sheetDragOffsetY.animateTo(0f, animationSpec = spring(stiffness = 420f))
                            }
                        }
                    }
                }
            }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .graphicsLayer {
                    translationY = sheetDragOffsetY.value.coerceAtLeast(0f)
                }
                .nestedScroll(blockSheetVerticalDrag)
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                    }
                }
                .windowInsetsPadding(WindowInsets.navigationBars)
                .imePadding()
                .testTag("widget_picker_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
            ) {
                // Dedicated top pull-down handle & title header (only swiping down from here exits Widgets)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(topPullToDismissModifier)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .padding(top = 10.dp, bottom = 6.dp)
                            .testTag("widget_picker_top_handle")
                    ) {
                        Box(
                            modifier = Modifier
                                .width(38.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f))
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Add Widget",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 6.dp)
                                .focusRequester(headerFocusRequester)
                                .focusable()
                        )
                        IconButton(
                            onClick = {
                                keyboardController?.hide()
                                focusManager.clearFocus(force = true)
                                onDismiss()
                            },
                            modifier = Modifier.testTag("widget_picker_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Close widgets list",
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Text(
                        text = "Widgets are grouped by app. Tap an app to browse its widgets, then tap a widget to add it to Home.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
                    )
                }
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search apps & widgets…") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear widget search")
                            }
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            keyboardController?.hide()
                            focusManager.clearFocus(force = true)
                            runCatching { headerFocusRequester.requestFocus() }
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                        .onFocusChanged { isSearchFocused = it.hasFocus }
                        .onPreviewKeyEvent { keyEvent ->
                            if (keyEvent.key == Key.Back && isSearchFocused) {
                                if (keyEvent.type == KeyEventType.KeyUp) {
                                    keyboardController?.hide()
                                    focusManager.clearFocus(force = true)
                                    runCatching { headerFocusRequester.requestFocus() }
                                }
                                true
                            } else {
                                false
                            }
                        }
                        .testTag("widget_picker_search")
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("widget_picker_list"),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {

            if (filteredBuiltIns.isNotEmpty()) {
                val stillGroupKey = "__still_builtins__"
                val stillExpanded = isSearching || stillGroupKey in expandedAppGroups
                item(key = "group_header_still") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                expandedAppGroups = if (stillGroupKey in expandedAppGroups) {
                                    expandedAppGroups - stillGroupKey
                                } else {
                                    expandedAppGroups + stillGroupKey
                                }
                            }
                            .testTag("widget_picker_group_still")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(11.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.Widgets,
                                            contentDescription = "Still widgets",
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "Still",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${filteredBuiltIns.size} built-in ${if (filteredBuiltIns.size == 1) "widget" else "widgets"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (stillExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = if (stillExpanded) "Collapse Still widgets" else "Expand Still widgets",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (stillExpanded) {
                    items(filteredBuiltIns, key = { it.name }) { type ->
                        val builtInIcon = when (type) {
                            BuiltInWidgetType.CLOCK -> Icons.Outlined.Schedule
                            BuiltInWidgetType.AT_A_GLANCE -> Icons.Outlined.CalendarToday
                            BuiltInWidgetType.QUICK_NOTE -> Icons.Outlined.EditNote
                            BuiltInWidgetType.DEVICE_VITALS -> Icons.Outlined.BatteryStd
                        }
                        val defaultCols = 2.coerceAtMost(preferences.gridColumns.coerceIn(4, 6))
                        val defaultRows = 1
                        val sampleWidget = remember(type, preferences) {
                            val synced = preferences.syncAllWidgetBackgrounds
                            HomeWidgetItem(
                                id = "preview_${type.name.lowercase()}",
                                builtInType = type,
                                colSpan = defaultCols,
                                rowSpan = defaultRows,
                                backgroundEnabled = if (synced) preferences.dockBackgroundEnabled else false,
                                backgroundColorHex = if (synced) preferences.dockBackgroundColorHex else null,
                                backgroundOpacity = if (synced) preferences.dockBackgroundOpacity else 0.34f,
                                backgroundBlurDp = if (synced) preferences.dockBackgroundBlurDp else 10f,
                                cornerRadiusDp = if (synced) preferences.dockCornerRadiusDp else 22,
                                showBorder = if (synced) preferences.dockShowBorder else false,
                                borderColorHex = if (synced) preferences.dockBorderColorHex else null,
                                borderWidthDp = if (synced) preferences.dockBorderWidthDp else 1f,
                                fontPreset = null
                            )
                        }
                        val previewHeight = if (type == BuiltInWidgetType.CLOCK) 104.dp else 94.dp

                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 28.dp, end = 20.dp, top = 5.dp, bottom = 5.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .clickable {
                                    onDismiss()
                                    onAddBuiltInWidget(type)
                                }
                                .testTag("widget_picker_builtin_${type.name.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier
                                                .size(34.dp)
                                                .testTag("widget_picker_builtin_icon_${type.name.lowercase()}")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = builtInIcon,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = type.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${defaultCols}×${defaultRows} · ${type.description}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = "Customize and add ${type.title}",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }

                                // Live visual widget preview over wallpaper
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(previewHeight)
                                        .clip(RoundedCornerShape(18.dp))
                                        .testTag("widget_picker_preview_${type.name.lowercase()}")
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
                                        BuiltInWidgetPreviewCard(
                                            widget = sampleWidget,
                                            preferences = preferences,
                                            quickNoteText = quickNoteText.ifBlank { "Morning review at 9:30 AM" },
                                            interactive = false,
                                            isPreview = true,
                                            modifier = Modifier
                                                .fillMaxWidth(0.76f)
                                                .fillMaxHeight()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                Text(
                    text = "App Widgets (${groupedSystemWidgets.size} ${if (groupedSystemWidgets.size == 1) "app" else "apps"} · ${filteredSystemWidgets.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .testTag("widget_picker_app_widgets_section")
                )
            }
            if (groupedSystemWidgets.isEmpty()) {
                item {
                    Text(
                        text = if (searchQuery.isNotBlank()) {
                            "No app widgets match \"$searchQuery\"."
                        } else {
                            "No installed app widgets reported on this device."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                    )
                }
            } else {
                groupedSystemWidgets.forEach { (pkg, appWidgets) ->
                    val first = appWidgets.first()
                    val isGroupExpanded = isSearching || pkg in expandedAppGroups
                    item(key = "app_group_header_$pkg") {
                        val groupAppIcon = remember(pkg, first.appIcon) { first.appIcon?.toImageBitmap() }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 6.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    expandedAppGroups = if (pkg in expandedAppGroups) {
                                        expandedAppGroups - pkg
                                    } else {
                                        expandedAppGroups + pkg
                                    }
                                }
                                .testTag("widget_picker_app_group_$pkg")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(11.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("widget_picker_app_icon_$pkg")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(4.dp)
                                        ) {
                                            if (groupAppIcon != null) {
                                                Image(
                                                    bitmap = groupAppIcon,
                                                    contentDescription = first.appLabel,
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .clip(RoundedCornerShape(8.dp))
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Outlined.Widgets,
                                                    contentDescription = first.appLabel,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = first.appLabel,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${appWidgets.size} ${if (appWidgets.size == 1) "widget" else "widgets"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = if (isGroupExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = if (isGroupExpanded) "Collapse ${first.appLabel} widgets" else "Expand ${first.appLabel} widgets",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (isGroupExpanded) {
                        items(appWidgets, key = { it.providerInfo.provider.flattenToShortString() }) { item ->
                            val cols = ((item.providerInfo.minWidth + 30) / 70).coerceIn(1, 4)
                            val rows = ((item.minHeightDp + 30) / 80).coerceIn(1, 4)
                            val appIconBitmap = remember(pkg, item.appIcon) { item.appIcon?.toImageBitmap() }
                            val previewBitmap = remember(item.providerInfo.provider) {
                                runCatching {
                                    item.providerInfo.loadPreviewImage(context, 0)?.toImageBitmap()
                                }.getOrNull()
                            }
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 28.dp, end = 20.dp, top = 5.dp, bottom = 5.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable {
                                        onDismiss()
                                        onSelectSystemWidget(item)
                                    }
                                    .testTag("widget_picker_system_$pkg")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.widgetLabel,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Size ${cols}×${rows}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Outlined.Add,
                                            contentDescription = "Customize and add ${item.widgetLabel}",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    // System widget visual preview area
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(104.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f))
                                            .padding(10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (previewBitmap != null) {
                                            Image(
                                                bitmap = previewBitmap,
                                                contentDescription = "${item.widgetLabel} preview",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                if (appIconBitmap != null) {
                                                    Image(
                                                        bitmap = appIconBitmap,
                                                        contentDescription = item.widgetLabel,
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier
                                                            .size(44.dp)
                                                            .clip(RoundedCornerShape(10.dp))
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Widgets,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(32.dp)
                                                    )
                                                }
                                                Column {
                                                    Text(
                                                        text = item.widgetLabel,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "Size ${cols}×${rows} · Tap to customize",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}
