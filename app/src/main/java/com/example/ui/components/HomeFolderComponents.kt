package com.example.ui.components

import android.graphics.drawable.Drawable
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.drag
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.example.ui.theme.calculateAdaptiveLayoutMetrics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppKey
import com.example.model.HelpTipKeys
import com.example.model.HomeFolderItem
import com.example.model.HomeFolderOpenStyle
import com.example.model.LauncherAppInfo
import com.example.model.LauncherPreferences
import com.example.model.TypographyPreset
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaSansFamily
import kotlin.math.roundToInt

val FOLDER_COLOR_SWATCHES: List<Long?> = listOf(
    null,
    0xFFF4F1EA,
    0xFF548264,
    0xFF4A6F94,
    0xFFB55D45,
    0xFF72649E,
    0xFF93733F,
    0xFF2F353B,
    0xFFFFFFFF
)

@Composable
fun HomeFolderGridTile(
    folder: HomeFolderItem,
    apps: List<LauncherAppInfo>,
    preferences: LauncherPreferences,
    externalIconMap: Map<String, Drawable>,
    isDropTarget: Boolean,
    isBeingDragged: Boolean,
    onOpen: () -> Unit,
    onLongPressMenu: (Offset) -> Unit,
    onStartDrag: (Offset) -> Unit,
    onDragMove: (Offset) -> Unit,
    onDragEnd: (Offset) -> Unit,
    onChildTouchChanged: (Boolean) -> Unit = {},
    maxFolderSizeDp: Int? = null,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val tilePosition = remember { mutableStateOf(Offset.Zero) }
    val tileSize = remember { mutableStateOf(Offset(120f, 120f)) }
    val currentOnOpen = rememberUpdatedState(onOpen)
    val currentOnLongPressMenu = rememberUpdatedState(onLongPressMenu)
    val currentOnStartDrag = rememberUpdatedState(onStartDrag)
    val currentOnDragMove = rememberUpdatedState(onDragMove)
    val currentOnDragEnd = rememberUpdatedState(onDragEnd)
    val currentOnChildTouch = rememberUpdatedState(onChildTouchChanged)
    val latestHomeLayoutLocked by rememberUpdatedState(preferences.homeLayoutLocked)

    var isPressedDown by remember(folder.id) { mutableStateOf(false) }
    var isWiggling by remember(folder.id) { mutableStateOf(false) }
    val wiggleTransition = rememberInfiniteTransition(label = "folder_wiggle")
    val wiggleAngle by wiggleTransition.animateFloat(
        initialValue = -3.4f,
        targetValue = 3.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 120, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "folder_wiggle_angle"
    )
    val animatedTileScale by animateFloatAsState(
        targetValue = when {
            isDropTarget -> 1.13f
            isWiggling -> 1.06f
            isPressedDown -> 0.91f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 560f),
        label = "home_folder_tile_scale"
    )

    val labelStyle = iconLabelTextStyle(preferences)
    val iconDp = preferences.iconSizeDp.dp
    val effectiveFolderColorHex = folder.colorHex ?: preferences.drawerFolderColorHex
    val adaptiveOutlineTint = adaptiveWallpaperContentColor(
        style = preferences.wallpaperStyle,
        customWallpaperUri = preferences.customWallpaperUri
    )
    val borderColor = when {
        isDropTarget -> MaterialTheme.colorScheme.primary
        preferences.drawerFolderBorderColorHex != null -> Color(preferences.drawerFolderBorderColorHex)
        !preferences.drawerFolderBackgroundEnabled && effectiveFolderColorHex != null -> Color(effectiveFolderColorHex)
        !preferences.drawerFolderBackgroundEnabled -> adaptiveOutlineTint.copy(alpha = 0.82f)
        effectiveFolderColorHex != null -> Color(effectiveFolderColorHex).copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .semantics(mergeDescendants = true) {
                onClick {
                    currentOnOpen.value()
                    true
                }
            }
            .onGloballyPositioned { coords ->
                tilePosition.value = coords.positionInRoot()
                tileSize.value = Offset(coords.size.width.toFloat(), coords.size.height.toFloat())
            }
            .graphicsLayer {
                rotationZ = if (isWiggling) wiggleAngle else 0f
                scaleX = animatedTileScale
                scaleY = animatedTileScale
            }
            .alpha(if (isBeingDragged) 0.22f else 1f)
            .pointerInput(folder.id) {
                val moveSlopPx = with(density) { 10.dp.toPx() }
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isPressedDown = true
                    currentOnChildTouch.value(true)
                    try {
                        val longPress = awaitLongPressOrCancellation(down.id)
                        if (longPress != null) {
                            longPress.consume()
                            isPressedDown = false
                            if (!latestHomeLayoutLocked) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                isWiggling = true
                                val startRoot = tilePosition.value + longPress.position
                                var lastRoot = startRoot
                                var hasDragged = false
                                drag(longPress.id) { change ->
                                    change.consume()
                                    lastRoot = tilePosition.value + change.position
                                    if (!hasDragged && (lastRoot - startRoot).getDistance() > moveSlopPx) {
                                        hasDragged = true
                                        currentOnStartDrag.value(lastRoot)
                                    }
                                    if (hasDragged) {
                                        currentOnDragMove.value(lastRoot)
                                    }
                                }
                                isWiggling = false
                                if (hasDragged) {
                                    currentOnDragEnd.value(lastRoot)
                                } else {
                                    val anchorCenter = Offset(
                                        x = tilePosition.value.x + tileSize.value.x / 2f,
                                        y = tilePosition.value.y
                                    )
                                    currentOnLongPressMenu.value(anchorCenter)
                                }
                            }
                        } else {
                            val currentChange = currentEvent.changes.firstOrNull { it.id == down.id }
                            if (currentChange != null && !currentChange.isConsumed && !currentChange.pressed) {
                                val dist = (currentChange.position - down.position).getDistance()
                                if (dist < viewConfiguration.touchSlop) {
                                    currentChange.consume()
                                    currentOnOpen.value()
                                }
                            }
                        }
                    } finally {
                        isPressedDown = false
                        isWiggling = false
                        currentOnChildTouch.value(false)
                    }
                }
            }
            .testTag("home_folder_${folder.id}")
    ) {
        val folderScale = preferences.drawerFolderSizeScale.coerceIn(
            com.example.model.MIN_DRAWER_FOLDER_SIZE_SCALE,
            com.example.model.MAX_DRAWER_FOLDER_SIZE_SCALE
        )
        val roundnessPercent = preferences.drawerFolderCornerRadiusDp.coerceIn(6, 50)
        val maxFitDp = (maxFolderSizeDp ?: 76).coerceIn(36, 84)
        val effectiveIconDp = preferences.iconSizeDp.coerceIn(32, maxFitDp)
        val normalizedSize = ((folderScale - com.example.model.MIN_DRAWER_FOLDER_SIZE_SCALE) /
            (com.example.model.MAX_DRAWER_FOLDER_SIZE_SCALE - com.example.model.MIN_DRAWER_FOLDER_SIZE_SCALE))
            .coerceIn(0f, 1f)
        val extraRoundPad = if (roundnessPercent >= 40) 2.dp else 0.dp
        val tilePadding = (1.5f + 4.5f * normalizedSize).dp + extraRoundPad
        val miniGap = (1.5f + 2.5f * normalizedSize).dp
        // Keep mini icons proportional to iconSizeDp, yielding only when compact folderScale needs room to shrink
        val baseMiniDp = ((effectiveIconDp - 16) / 2f).coerceIn(12f, 26f)
        val targetFolderTileDp = (effectiveIconDp * folderScale)
            .coerceIn(36f, maxOf(36f, maxFitDp.toFloat()))
        val maxMiniForTile = ((targetFolderTileDp - (tilePadding.value * 2f) - miniGap.value) / 2f)
            .coerceAtLeast(10f)
        val miniSize = minOf(baseMiniDp, maxMiniForTile).dp
        val minBgForIcons = (miniSize.value * 2f) + (tilePadding.value * 2f) + miniGap.value
        val folderTileDp = maxOf(targetFolderTileDp, minBgForIcons)
            .coerceAtMost(maxOf(minBgForIcons, maxFitDp.toFloat()))
            .dp

        val folderBadgeTotal = if (preferences.notificationDotsEnabled) {
            apps.asSequence()
                .filterNot { it.isInternalSettings }
                .distinctBy { it.key.packageName }
                .sumOf { app -> preferences.badgeCountForPackage(app.key.packageName) }
        } else {
            0
        }

        Box(modifier = Modifier.size(folderTileDp)) {
            FrostedFolderContainer(
                preferences = preferences,
                colorHex = effectiveFolderColorHex,
                backgroundEnabled = preferences.drawerFolderBackgroundEnabled,
                opacity = preferences.drawerFolderBackgroundOpacity.coerceIn(0f, 1f),
                blurDp = preferences.drawerFolderBackgroundBlurDp.coerceIn(0f, 24f),
                shape = RoundedCornerShape(percent = roundnessPercent),
                showBorder = isDropTarget || preferences.drawerFolderShowBorder,
                borderColor = borderColor,
                borderWidth = if (isDropTarget) {
                    2.5.dp
                } else {
                    preferences.drawerFolderBorderWidthDp.coerceIn(0.5f, 5f).dp
                },
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(tilePadding)
                ) {
                    val previewApps = apps.take(4)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(miniGap, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        for (r in 0..1) {
                            Row(horizontalArrangement = Arrangement.spacedBy(miniGap)) {
                                for (c in 0..1) {
                                    val app = previewApps.getOrNull(r * 2 + c)
                                    if (app != null) {
                                        ThemedAppIcon(
                                            app = app,
                                            iconPackStyle = preferences.iconPackStyle,
                                            size = miniSize,
                                            override = preferences.appOverrides[app.key.serialized()],
                                            externalDrawable = externalIconMap.resolveExternalIcon(app)
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.size(miniSize))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (folderBadgeTotal > 0) {
                NotificationBadgeIndicator(
                    count = folderBadgeTotal,
                    style = preferences.notificationBadgeStyle,
                    colorHex = preferences.notificationBadgeColorHex,
                    modifier = Modifier.align(Alignment.TopEnd)
                )
            }
        }
        if (preferences.showAppLabelsHome && !preferences.themeHideText) {
            Spacer(modifier = Modifier.height(5.dp))
            AppLabelText(
                text = folder.name,
                style = labelStyle,
                highContrast = preferences.effectiveHomeLabelHighContrast,
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun HomeFolderOverlay(
    folder: HomeFolderItem,
    apps: List<LauncherAppInfo>,
    preferences: LauncherPreferences,
    externalIconMap: Map<String, Drawable>,
    onDismiss: () -> Unit,
    onLaunchApp: (LauncherAppInfo) -> Unit,
    onLongPressApp: (LauncherAppInfo, Offset) -> Unit,
    onLongPressAppWithBounds: ((LauncherAppInfo, Offset, Rect?) -> Unit)? = null,
    contextMenuAppKey: AppKey? = null,
    onRemoveContextApp: ((LauncherAppInfo) -> Unit)? = null,
    onDragAppOut: (LauncherAppInfo, Offset) -> Unit,
    onStartDragAppOut: (LauncherAppInfo, Offset) -> Unit = onDragAppOut,
    onUpdateDragAppOut: (Offset) -> Unit = {},
    onEndDragAppOut: (Boolean) -> Unit = {},
    isDraggingAppOut: Boolean = false,
    onRenameFolder: (String) -> Unit,
    onSelectColor: (Long?) -> Unit,
    onDissolveFolder: () -> Unit,
    onCustomizeFolder: () -> Unit = {},
    onDismissHelpTip: (String) -> Unit = {},
    isInteractive: Boolean = true,
    cardModifier: Modifier = Modifier
) {
    val layoutLocked = preferences.homeLayoutLocked
    var editingName by remember(folder.id) { mutableStateOf(false) }
    var nameDraft by remember(folder.id, folder.name) { mutableStateOf(folder.name) }
    val openStyle = folder.openStyle ?: preferences.homeFolderOpenStyle
    val overlayVisibilityModifier = if (isDraggingAppOut) Modifier.alpha(0f) else Modifier
    val latestIsInteractive by rememberUpdatedState(isInteractive && !isDraggingAppOut)

    LaunchedEffect(layoutLocked) {
        if (layoutLocked) {
            editingName = false
        }
    }

    fun commitRenameIfEditing() {
        if (editingName) {
            onRenameFolder(nameDraft)
            editingName = false
        }
    }

    BackHandler(enabled = latestIsInteractive) {
        if (editingName) {
            onRenameFolder(nameDraft)
            editingName = false
        } else {
            onDismiss()
        }
    }

    LaunchedEffect(apps.size, latestIsInteractive) {
        if (latestIsInteractive && apps.isEmpty()) onDismiss()
    }

    @Composable
    fun resolveFolderPopupContentColor(
        backgroundEnabled: Boolean,
        backgroundColorHex: Long?,
        backgroundOpacity: Float,
        scrimAlpha: Float
    ): Color {
        val wallpaperText = adaptiveWallpaperContentColor(
            style = preferences.wallpaperStyle,
            customWallpaperUri = preferences.customWallpaperUri
        )
        val wallpaperLum = if (wallpaperText.luminance() > 0.5f) 0.12f else 0.85f
        val scrimmedBgLum = wallpaperLum * (1f - scrimAlpha.coerceIn(0f, 1f))
        val effectiveAlpha = if (backgroundEnabled) backgroundOpacity.coerceIn(0f, 1f) else 0f
        val cardBaseColor = backgroundColorHex?.let { Color(it) } ?: MaterialTheme.colorScheme.surface
        val blendedLum = cardBaseColor.luminance() * effectiveAlpha + scrimmedBgLum * (1f - effectiveAlpha)
        return if (blendedLum < 0.50f) Color.White else Color(0xFF1A1C19)
    }

    if (openStyle == HomeFolderOpenStyle.WINDOW_POPUP) {
        val effectiveFolderColorHex = folder.colorHex ?: preferences.drawerFolderColorHex
        val popupCornerDp = (((preferences.drawerFolderCornerRadiusDp - 6).coerceAtLeast(0) / 44f) * 16f + 28f)
            .roundToInt().coerceIn(24, 40).dp
        val isPopupOutlineStyle = !preferences.drawerFolderBackgroundEnabled ||
            (preferences.drawerFolderShowBorder &&
                preferences.drawerFolderBackgroundOpacity <= 0.01f &&
                preferences.drawerFolderBackgroundBlurDp <= 0.5f)
        val popupBorderColor = when {
            preferences.drawerFolderBorderColorHex != null -> Color(preferences.drawerFolderBorderColorHex)
            isPopupOutlineStyle && effectiveFolderColorHex != null -> Color(effectiveFolderColorHex)
            isPopupOutlineStyle -> Color.White.copy(alpha = 0.82f)
            effectiveFolderColorHex != null -> Color(effectiveFolderColorHex).copy(alpha = 0.55f)
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        }
        val isPopupClear = !preferences.drawerFolderBackgroundEnabled ||
            preferences.drawerFolderBackgroundOpacity <= 0.01f
        val popupScrimAlpha = if (isPopupClear) 0f else 0.52f
        val popupContentColor = resolveFolderPopupContentColor(
            backgroundEnabled = preferences.drawerFolderBackgroundEnabled,
            backgroundColorHex = effectiveFolderColorHex,
            backgroundOpacity = preferences.drawerFolderBackgroundOpacity,
            scrimAlpha = popupScrimAlpha
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .then(overlayVisibilityModifier)
                .testTag("home_folder_modal"),
            contentAlignment = Alignment.Center
        ) {
            val adaptive = remember(maxWidth, maxHeight) {
                calculateAdaptiveLayoutMetrics(maxWidth, maxHeight)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (popupScrimAlpha > 0f) Color.Black.copy(alpha = popupScrimAlpha) else Color.Transparent)
                    .clickable(
                        enabled = latestIsInteractive,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            commitRenameIfEditing()
                            onDismiss()
                        }
                    )
                    .testTag("home_folder_background_dismiss")
            )
            val widthFrac = (preferences.windowFolderWidthPercent.coerceIn(50, 100) / 100f).coerceAtMost(0.82f)
            val heightFrac = (preferences.windowFolderHeightPercent.coerceIn(30, 95) / 100f).coerceAtMost(0.70f)
            val popupMaxWidth = (maxWidth * widthFrac).coerceIn(200.dp, 380.dp)
            val maxPopupHeight = (maxHeight * heightFrac).coerceIn(200.dp, 560.dp)
            val popupHorizPad = when {
                preferences.windowFolderWidthPercent >= 98 -> 6.dp
                adaptive.isTablet -> 24.dp
                else -> 12.dp
            }
            FrostedFolderContainer(
                preferences = preferences,
                colorHex = effectiveFolderColorHex,
                backgroundEnabled = preferences.drawerFolderBackgroundEnabled,
                opacity = preferences.drawerFolderBackgroundOpacity.coerceIn(0f, 1f),
                blurDp = preferences.drawerFolderBackgroundBlurDp.coerceIn(0f, 24f),
                shape = RoundedCornerShape(popupCornerDp),
                showBorder = preferences.drawerFolderShowBorder,
                borderColor = popupBorderColor,
                borderWidth = preferences.drawerFolderBorderWidthDp.coerceIn(0.5f, 5f).dp,
                modifier = cardModifier
                    .padding(horizontal = popupHorizPad, vertical = 16.dp)
                    .fillMaxWidth(widthFrac)
                    .widthIn(max = popupMaxWidth)
                    .heightIn(min = 220.dp, max = maxPopupHeight)
                    .clickable(
                        enabled = latestIsInteractive,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            commitRenameIfEditing()
                        }
                    )
                    .testTag("home_folder_window_popup")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (editingName) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {}
                                    ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = nameDraft,
                                    onValueChange = { nameDraft = it },
                                    singleLine = true,
                                    label = { Text("Title", color = popupContentColor.copy(alpha = 0.78f)) },
                                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = popupContentColor,
                                        unfocusedTextColor = popupContentColor,
                                        focusedBorderColor = popupContentColor.copy(alpha = 0.85f),
                                        unfocusedBorderColor = popupContentColor.copy(alpha = 0.45f),
                                        cursorColor = popupContentColor
                                    ),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(
                                        onDone = { commitRenameIfEditing() }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_folder_name_input")
                                )
                                IconButton(
                                    onClick = { commitRenameIfEditing() },
                                    modifier = Modifier.testTag("home_folder_save_name")
                                ) {
                                    Icon(
                                        Icons.Outlined.Check,
                                        contentDescription = "Save name",
                                        tint = popupContentColor
                                    )
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .then(if (!layoutLocked) Modifier.clickable { editingName = true } else Modifier)
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                                    .testTag("home_folder_title_button")
                            ) {
                                val popupTitleStyle = globalTextStyle(
                                    preferences = preferences,
                                    defaultColor = popupContentColor,
                                    baseSizeSp = 20f,
                                    boldOverride = true,
                                    enforceDefaultColorContrast = true
                                )
                                val popupSubStyle = globalTextStyle(
                                    preferences = preferences,
                                    defaultColor = popupContentColor.copy(alpha = 0.78f),
                                    baseSizeSp = 12f,
                                    enforceDefaultColorContrast = true
                                )
                                Text(
                                    text = folder.name,
                                    style = popupTitleStyle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("home_folder_page_title")
                                )
                                Text(
                                    text = "${apps.size} ${if (apps.size == 1) "app" else "apps"}",
                                    style = popupSubStyle
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (!layoutLocked) {
                                IconButton(
                                    onClick = {
                                        commitRenameIfEditing()
                                        onCustomizeFolder()
                                    },
                                    modifier = Modifier.testTag("home_folder_customize_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = "Edit folder",
                                        tint = popupContentColor
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    commitRenameIfEditing()
                                    onDismiss()
                                },
                                modifier = Modifier.testTag("home_folder_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Close",
                                    tint = popupContentColor
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = popupContentColor.copy(alpha = 0.22f))
                    Spacer(modifier = Modifier.height(10.dp))

                    // Helpful contextual tip
                    if (HelpTipKeys.HOME_FOLDER_EDIT !in preferences.dismissedHelpTips) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = popupContentColor.copy(alpha = 0.08f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_folder_edit_tip")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(start = 10.dp, end = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = null,
                                    tint = popupContentColor.copy(alpha = 0.75f),
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Click Edit Icon to edit folders.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = popupContentColor.copy(alpha = 0.75f),
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onDismissHelpTip(HelpTipKeys.HOME_FOLDER_EDIT) },
                                    modifier = Modifier.testTag("home_folder_edit_tip_dismiss")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Dismiss tip",
                                        tint = popupContentColor.copy(alpha = 0.7f),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    HomeFolderAppGrid(
                        apps = apps,
                        columns = adaptive.homeFolderPopupColumns,
                        preferences = preferences,
                        externalIconMap = externalIconMap,
                        labelColor = popupContentColor,
                        isInteractive = latestIsInteractive,
                        onDismiss = onDismiss,
                        onBackgroundTap = {
                            commitRenameIfEditing()
                        },
                        onLaunchApp = onLaunchApp,
                        onLongPressApp = onLongPressApp,
                        onLongPressAppWithBounds = onLongPressAppWithBounds,
                        contextMenuAppKey = contextMenuAppKey,
                        onRemoveContextApp = onRemoveContextApp,
                        onStartDragAppOut = onStartDragAppOut,
                        onUpdateDragAppOut = onUpdateDragAppOut,
                        onEndDragAppOut = onEndDragAppOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                    )
                }
            }
        }
        return
    }

    // Fullscreen folder page — uses dedicated standard background, preset, corner, border & Wallpaper settings
    val useWallpaper = preferences.fullscreenFolderUseWallpaper
    val bgEnabled = preferences.fullscreenFolderBackgroundEnabled
    val effectiveFullscreenColorHex = preferences.fullscreenFolderColorHex ?: folder.colorHex
    val effectiveFullscreenOpacity = preferences.fullscreenFolderBackgroundOpacity.coerceIn(0f, 1f)
    val effectiveFullscreenBlur = preferences.fullscreenFolderBackgroundBlurDp.coerceIn(0f, 24f)
    val fullscreenShape = RoundedCornerShape(preferences.fullscreenFolderCornerRadiusDp.coerceIn(0, 36).dp)
    val fullscreenShowBorder = preferences.fullscreenFolderShowBorder
    val fullscreenBorderColor = preferences.fullscreenFolderBorderColorHex?.let { Color(it) }
    val fullscreenBorderWidth = preferences.fullscreenFolderBorderWidthDp.coerceIn(0.5f, 5f).dp
    val fullscreenContentColor = if (useWallpaper) {
        resolveFolderPopupContentColor(
            backgroundEnabled = effectiveFullscreenColorHex != null,
            backgroundColorHex = effectiveFullscreenColorHex,
            backgroundOpacity = effectiveFullscreenOpacity * 0.55f,
            scrimAlpha = 0f
        )
    } else {
        resolveFolderPopupContentColor(
            backgroundEnabled = bgEnabled,
            backgroundColorHex = effectiveFullscreenColorHex,
            backgroundOpacity = effectiveFullscreenOpacity,
            scrimAlpha = 0f
        )
    }
    val fullscreenTitleStyle = globalTextStyle(
        preferences = preferences,
        defaultColor = fullscreenContentColor,
        baseSizeSp = 26f,
        boldOverride = true,
        enforceDefaultColorContrast = true
    )
    val fullscreenCountStyle = globalTextStyle(
        preferences = preferences,
        defaultColor = fullscreenContentColor.copy(alpha = 0.78f),
        baseSizeSp = 13f,
        enforceDefaultColorContrast = true
    )

    val fullscreenWidthFrac = preferences.fullscreenFolderWidthPercent.coerceIn(65, 100) / 100f
    val fullscreenHeightFrac = preferences.fullscreenFolderHeightPercent.coerceIn(50, 100) / 100f
    val isResizedFullscreen = preferences.fullscreenFolderWidthPercent < 100 || preferences.fullscreenFolderHeightPercent < 100
    val isFullscreenClear = !useWallpaper && (!bgEnabled || effectiveFullscreenOpacity <= 0.01f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(overlayVisibilityModifier),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (isResizedFullscreen && !isFullscreenClear) Color.Black.copy(alpha = 0.45f) else Color.Transparent)
                .clickable(
                    enabled = latestIsInteractive,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        commitRenameIfEditing()
                        onDismiss()
                    }
                )
                .testTag("home_folder_background_dismiss")
        )
        Box(
            modifier = cardModifier
                .fillMaxWidth(fullscreenWidthFrac)
                .fillMaxHeight(fullscreenHeightFrac)
                .clip(fullscreenShape)
                .testTag("home_folder_modal")
        ) {
            if (useWallpaper) {
                val wallpaperBorderTint = fullscreenBorderColor
                    ?: adaptiveWallpaperContentColor(
                        style = preferences.wallpaperStyle,
                        customWallpaperUri = preferences.customWallpaperUri
                    ).copy(alpha = 0.55f)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(fullscreenShape)
                        .then(
                            if (fullscreenShowBorder) {
                                Modifier.border(
                                    width = fullscreenBorderWidth,
                                    color = wallpaperBorderTint,
                                    shape = fullscreenShape
                                )
                            } else {
                                Modifier
                            }
                        )
                        .testTag("home_folder_wallpaper_backdrop")
                ) {
                    WallpaperBackground(
                        style = preferences.wallpaperStyle,
                        customWallpaperUri = preferences.customWallpaperUri,
                        blurDp = effectiveFullscreenBlur,
                        opaqueSystemLiveBackdrop = true,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (effectiveFullscreenColorHex != null && effectiveFullscreenOpacity > 0.01f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Color(effectiveFullscreenColorHex).copy(
                                        alpha = (effectiveFullscreenOpacity * 0.55f).coerceIn(0f, 0.85f)
                                    )
                                )
                        )
                    }
                }
            } else {
                FrostedFolderContainer(
                    preferences = preferences,
                    colorHex = effectiveFullscreenColorHex,
                    backgroundEnabled = bgEnabled,
                    opacity = effectiveFullscreenOpacity,
                    blurDp = effectiveFullscreenBlur,
                    shape = fullscreenShape,
                    showBorder = fullscreenShowBorder,
                    borderColor = fullscreenBorderColor,
                    borderWidth = fullscreenBorderWidth,
                    modifier = Modifier.fillMaxSize()
                ) {}
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        enabled = latestIsInteractive,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            commitRenameIfEditing()
                            onDismiss()
                        }
                    )
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .testTag("home_folder_immersive_view"),
                contentAlignment = Alignment.TopCenter
            ) {
                val adaptive = remember(maxWidth, maxHeight) {
                    calculateAdaptiveLayoutMetrics(maxWidth, maxHeight)
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = adaptive.homeFolderFullscreenMaxWidth)
                        .padding(
                            horizontal = if (adaptive.isTablet) 28.dp else 16.dp,
                            vertical = if (adaptive.isTablet) 18.dp else 10.dp
                        )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                    ) {
                        if (!layoutLocked) {
                            Surface(
                                onClick = {
                                    commitRenameIfEditing()
                                    onCustomizeFolder()
                                },
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f),
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("home_folder_customize_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = "Edit folder",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Edit",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = {
                                commitRenameIfEditing()
                                onDismiss()
                            },
                            modifier = Modifier.testTag("home_folder_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Close folder",
                                tint = fullscreenContentColor
                            )
                        }
                    }

                Spacer(modifier = Modifier.height(6.dp))

                if (editingName) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = nameDraft,
                            onValueChange = { nameDraft = it },
                            singleLine = true,
                            label = { Text("Title", color = fullscreenContentColor.copy(alpha = 0.78f)) },
                            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                focusedTextColor = fullscreenContentColor,
                                unfocusedTextColor = fullscreenContentColor,
                                focusedBorderColor = fullscreenContentColor.copy(alpha = 0.85f),
                                unfocusedBorderColor = fullscreenContentColor.copy(alpha = 0.45f),
                                cursorColor = fullscreenContentColor
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = { commitRenameIfEditing() }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_folder_name_input")
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = { commitRenameIfEditing() },
                            modifier = Modifier.testTag("home_folder_save_name")
                        ) {
                            Icon(
                                Icons.Outlined.Check,
                                contentDescription = "Save name",
                                tint = fullscreenContentColor
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .then(if (!layoutLocked) Modifier.clickable { editingName = true } else Modifier)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("home_folder_title_button")
                    ) {
                        Text(
                            text = folder.name,
                            style = fullscreenTitleStyle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("home_folder_page_title")
                        )
                        Text(
                            text = "${apps.size} ${if (apps.size == 1) "app" else "apps"}",
                            style = fullscreenCountStyle,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = fullscreenContentColor.copy(alpha = 0.24f))
                Spacer(modifier = Modifier.height(10.dp))

                if (HelpTipKeys.HOME_FOLDER_EDIT !in preferences.dismissedHelpTips) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = fullscreenContentColor.copy(alpha = 0.08f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_fullscreen_folder_edit_tip")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(start = 10.dp, end = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = null,
                                tint = fullscreenContentColor.copy(alpha = 0.75f),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Click Edit Icon to edit folders.",
                                style = MaterialTheme.typography.labelSmall,
                                color = fullscreenContentColor.copy(alpha = 0.75f),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onDismissHelpTip(HelpTipKeys.HOME_FOLDER_EDIT) },
                                modifier = Modifier.testTag("home_fullscreen_folder_edit_tip_dismiss")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Dismiss tip",
                                    tint = fullscreenContentColor.copy(alpha = 0.7f),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                HomeFolderAppGrid(
                    apps = apps,
                    columns = adaptive.homeFolderFullscreenColumns,
                    preferences = preferences,
                    externalIconMap = externalIconMap,
                    labelColor = fullscreenContentColor,
                    isInteractive = latestIsInteractive,
                    onDismiss = onDismiss,
                    onBackgroundTap = {
                        commitRenameIfEditing()
                        onDismiss()
                    },
                    onLaunchApp = onLaunchApp,
                    onLongPressApp = onLongPressApp,
                    onLongPressAppWithBounds = onLongPressAppWithBounds,
                    contextMenuAppKey = contextMenuAppKey,
                    onRemoveContextApp = onRemoveContextApp,
                    onStartDragAppOut = onStartDragAppOut,
                    onUpdateDragAppOut = onUpdateDragAppOut,
                    onEndDragAppOut = onEndDragAppOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }
        }
    }
}

@Composable
private fun HomeFolderAppGrid(
    apps: List<LauncherAppInfo>,
    columns: Int,
    preferences: LauncherPreferences,
    externalIconMap: Map<String, Drawable>,
    labelColor: Color = MaterialTheme.colorScheme.onSurface,
    isInteractive: Boolean = true,
    onDismiss: () -> Unit,
    onBackgroundTap: () -> Unit = onDismiss,
    onLaunchApp: (LauncherAppInfo) -> Unit,
    onLongPressApp: (LauncherAppInfo, Offset) -> Unit,
    onLongPressAppWithBounds: ((LauncherAppInfo, Offset, Rect?) -> Unit)? = null,
    contextMenuAppKey: AppKey? = null,
    onRemoveContextApp: ((LauncherAppInfo) -> Unit)? = null,
    onStartDragAppOut: (LauncherAppInfo, Offset) -> Unit,
    onUpdateDragAppOut: (Offset) -> Unit,
    onEndDragAppOut: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val hostView = LocalView.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val launchOriginRecorder = LocalLaunchOriginRecorder.current
    val latestHomeLayoutLocked by rememberUpdatedState(preferences.homeLayoutLocked)
    val latestIsInteractive by rememberUpdatedState(isInteractive)
    val latestOnBackgroundTap by rememberUpdatedState(onBackgroundTap)

    Box(
        modifier = modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = true)
                if (!latestIsInteractive) return@awaitEachGesture
                val touchSlop = viewConfiguration.touchSlop
                var moved = false
                while (true) {
                    val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Main)
                    if (event.changes.count { it.pressed } > 1) moved = true
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (change.isConsumed || (change.position - down.position).getDistance() > touchSlop) {
                        moved = true
                    }
                    if (!change.pressed) {
                        if (!moved && !change.isConsumed && latestIsInteractive) {
                            change.consume()
                            latestOnBackgroundTap()
                        }
                        break
                    }
                }
            }
        }
    ) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(apps, key = { it.key.serialized() }) { app ->
            val itemPos = remember(app.key.serialized()) { mutableStateOf(Offset.Zero) }
            val itemSize = remember(app.key.serialized()) { mutableStateOf(Offset(100f, 100f)) }
            val iconBoundsInRoot = remember(app.key.serialized()) { mutableStateOf<Rect?>(null) }
            val moveSlopPx = with(density) { 14.dp.toPx() }
            val override = preferences.appOverrides[app.key.serialized()]
            val badgeCount = if (app.isInternalSettings) 0 else preferences.badgeCountForPackage(app.key.packageName)
            val interactionSource = remember(app.key.serialized()) { MutableInteractionSource() }
            var appPressed by remember(app.key.serialized()) { mutableStateOf(false) }

            val currentApp by rememberUpdatedState(app)
            val currentOnDismiss by rememberUpdatedState(onDismiss)
            val currentOnLaunchApp by rememberUpdatedState(onLaunchApp)
            val currentOnLongPressApp by rememberUpdatedState(onLongPressApp)
            val currentOnLongPressAppWithBounds by rememberUpdatedState(onLongPressAppWithBounds)
            val currentOnStartDragAppOut by rememberUpdatedState(onStartDragAppOut)
            val currentOnUpdateDragAppOut by rememberUpdatedState(onUpdateDragAppOut)
            val currentOnEndDragAppOut by rememberUpdatedState(onEndDragAppOut)

            val appScale by animateFloatAsState(
                targetValue = if (appPressed) 0.90f else 1f,
                animationSpec = spring(dampingRatio = 0.62f, stiffness = 560f),
                label = "folder_app_scale"
            )
            val appLabelStyle = globalTextStyle(
                preferences = preferences,
                defaultColor = labelColor,
                baseSizeSp = preferences.effectiveHomeLabelSizeSp.toFloat(),
                textAlign = TextAlign.Center,
                enforceDefaultColorContrast = true
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .widthIn(min = 48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .graphicsLayer {
                        scaleX = appScale
                        scaleY = appScale
                    }
                    .onGloballyPositioned { coords ->
                        itemPos.value = coords.positionInRoot()
                        itemSize.value = Offset(coords.size.width.toFloat(), coords.size.height.toFloat())
                    }
                    .indication(interactionSource, LocalIndication.current)
                    .semantics(mergeDescendants = true) {
                        onClick {
                            launchOriginRecorder?.record(hostView, itemPos.value, itemSize.value)
                            currentOnLaunchApp(currentApp)
                            currentOnDismiss()
                            true
                        }
                    }
                    .pointerInput(app.key.serialized()) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = true)
                            val downInBounds = down.position.x in 0f..size.width.toFloat() &&
                                down.position.y in 0f..size.height.toFloat()
                            if (!downInBounds) return@awaitEachGesture
                            appPressed = true
                            val press = PressInteraction.Press(down.position)
                            coroutineScope.launch { interactionSource.emit(press) }
                            val touchSlop = viewConfiguration.touchSlop
                            val longPressTimeout = viewConfiguration.longPressTimeoutMillis

                            var tapped = false
                            var lastPos = down.position
                            var startedDragOut = false
                            var dragCompleted = false

                            try {
                                val beforeTimeout = withTimeoutOrNull(longPressTimeout) {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        lastPos = change.position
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
                                        if ((change.position - down.position).getDistance() > touchSlop) {
                                            break
                                        }
                                    }
                                    true
                                }

                                if (tapped) {
                                    appPressed = false
                                    coroutineScope.launch {
                                        interactionSource.emit(PressInteraction.Release(press))
                                    }
                                    launchOriginRecorder?.record(hostView, itemPos.value, itemSize.value)
                                    currentOnLaunchApp(currentApp)
                                    currentOnDismiss()
                                } else if (beforeTimeout == null && !latestHomeLayoutLocked) {
                                    // Long-press fired: drag continuously out onto Home/Dock or release for app options menu
                                    appPressed = false
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    coroutineScope.launch {
                                        interactionSource.emit(PressInteraction.Cancel(press))
                                    }
                                    val startRoot = itemPos.value + lastPos
                                    var lastRoot = startRoot
                                    val completed = drag(down.id) { change ->
                                        change.consume()
                                        lastRoot = itemPos.value + change.position
                                        if (!startedDragOut && (lastRoot - startRoot).getDistance() > moveSlopPx) {
                                            startedDragOut = true
                                            currentOnStartDragAppOut(currentApp, lastRoot)
                                        } else if (startedDragOut) {
                                            currentOnUpdateDragAppOut(lastRoot)
                                        }
                                    }
                                    if (startedDragOut) {
                                        dragCompleted = true
                                        currentOnEndDragAppOut(!completed)
                                    } else {
                                        val anchor = Offset(
                                            itemPos.value.x + itemSize.value.x / 2f,
                                            itemPos.value.y
                                        )
                                        val handler = currentOnLongPressAppWithBounds
                                        if (handler != null) {
                                            handler(currentApp, anchor, iconBoundsInRoot.value)
                                        } else {
                                            currentOnLongPressApp(currentApp, anchor)
                                        }
                                    }
                                } else {
                                    coroutineScope.launch {
                                        interactionSource.emit(PressInteraction.Cancel(press))
                                    }
                                }
                            } finally {
                                appPressed = false
                                if (startedDragOut && !dragCompleted) {
                                    currentOnEndDragAppOut(true)
                                }
                            }
                        }
                    }
                    .padding(vertical = 4.dp, horizontal = 2.dp)
                    .testTag("home_folder_app_${app.key.packageName}")
            ) {
                ThemedAppIcon(
                    app = app,
                    iconPackStyle = preferences.iconPackStyle,
                    size = preferences.iconSizeDp.coerceIn(44, 68).dp,
                    override = override,
                    externalDrawable = externalIconMap.resolveExternalIcon(app),
                    showNotificationDot = badgeCount > 0,
                    notificationCount = badgeCount,
                    badgeStyle = preferences.notificationBadgeStyle,
                    badgeColorHex = preferences.notificationBadgeColorHex,
                    showRemoveButton = !preferences.homeLayoutLocked && contextMenuAppKey == app.key && onRemoveContextApp != null,
                    onRemoveClick = { onRemoveContextApp?.invoke(app) },
                    modifier = Modifier.onGloballyPositioned { coords ->
                        if (coords.isAttached) {
                            iconBoundsInRoot.value = coords.boundsInRoot()
                        }
                    }
                )
                if (preferences.showAppLabelsHome && !preferences.themeHideText) {
                    Spacer(modifier = Modifier.height(6.dp))
                    AppLabelText(
                        text = override?.customLabel ?: app.label,
                        style = appLabelStyle,
                        highContrast = preferences.effectiveHomeLabelHighContrast,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                }
            }
            }
        }
    }
    }
}

@Composable
fun HomeFolderPopupMenu(
    folder: HomeFolderItem,
    anchorOffset: Offset,
    onDismiss: () -> Unit,
    onOpenAndRename: () -> Unit,
    onCustomize: (() -> Unit)? = null,
    onDissolve: () -> Unit,
    onDelete: () -> Unit
) {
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
        val menuW = with(density) { 210.dp.toPx() }
        val menuEstH = with(density) { 232.dp.toPx() }
        val pad = with(density) { 12.dp.toPx() }
        val gap = with(density) { 10.dp.toPx() }

        val targetX = (anchorOffset.x - menuW / 2f).coerceIn(pad, (screenW - menuW - pad).coerceAtLeast(pad))
        val placeAbove = anchorOffset.y - menuEstH - gap >= pad
        val targetY = if (placeAbove) {
            (anchorOffset.y - menuEstH - gap).coerceAtLeast(pad)
        } else {
            (anchorOffset.y + with(density) { 64.dp.toPx() }).coerceAtMost((screenH - menuEstH - pad).coerceAtLeast(pad))
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 8.dp,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier
                .offset { IntOffset(targetX.roundToInt(), targetY.roundToInt()) }
                .width(210.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag("home_folder_popup")
        ) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                if (onCustomize != null) {
                    PopupMenuActionRow(
                        icon = Icons.Outlined.Tune,
                        label = "Customize",
                        onClick = { onDismiss(); onCustomize() },
                        modifier = Modifier.testTag("home_folder_popup_customize")
                    )
                }
                PopupMenuActionRow(
                    icon = Icons.Outlined.Edit,
                    label = "Edit folder",
                    onClick = { onDismiss(); onOpenAndRename() },
                    modifier = Modifier.testTag("home_folder_popup_edit")
                )
                PopupMenuActionRow(
                    icon = Icons.Outlined.FolderOff,
                    label = "Ungroup apps",
                    onClick = { onDismiss(); onDissolve() },
                    modifier = Modifier.testTag("home_folder_popup_dissolve")
                )
                PopupMenuActionRow(
                    icon = Icons.Outlined.DeleteOutline,
                    label = "Remove folder",
                    isDestructive = true,
                    onClick = { onDismiss(); onDelete() },
                    modifier = Modifier.testTag("home_folder_popup_delete")
                )
            }
        }
    }
}

@Composable
internal fun PopupMenuActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 44.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
