package com.example.ui.screens

import android.graphics.drawable.Drawable
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.unit.Dp
import kotlin.math.roundToInt
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.BuiltInWidgetType
import com.example.model.DockStyle
import com.example.model.DrawerLayoutMode
import com.example.model.DrawerScrollDirection
import com.example.model.HomeFolderOpenStyle
import com.example.model.HomeWidgetItem
import com.example.model.LauncherAppInfo
import com.example.model.LauncherPreferences
import com.example.model.SearchBarMode
import com.example.model.SearchBarPosition
import com.example.model.SearchBarStyle
import com.example.model.ThemeMode
import com.example.model.defaultClockWidgetItem
import com.example.ui.components.AppLabelText
import com.example.ui.components.FrostedDockContainer
import com.example.ui.components.FrostedDrawerContainer
import com.example.ui.components.FrostedDrawerSearchBarContainer
import com.example.ui.components.FrostedFolderContainer
import com.example.ui.components.FrostedSearchBarContainer
import com.example.ui.components.FrostedWidgetContainer
import com.example.ui.components.ThemedAppIcon
import com.example.ui.components.WallpaperBackground
import com.example.ui.components.adaptiveWallpaperContentColor
import com.example.ui.components.dockContentColor
import com.example.ui.components.effectiveDockShape
import com.example.ui.components.drawerContentColor
import com.example.ui.components.drawerLabelTextStyle
import com.example.ui.components.drawerSearchBarContentColor
import com.example.ui.components.iconLabelTextStyle
import com.example.ui.components.resolveExternalIcon
import com.example.ui.components.searchBarContentColor
import com.example.ui.components.themePreviewTextStyle
import com.example.ui.components.widgetContentColor
import com.example.ui.components.widgetFontFamily

internal enum class HomePreviewElement(val label: String) {
    DOCK("Dock"),
    ICONS("Icons"),
    SEARCH("Search"),
    CLOCK("Widget"),
    FOLDER("Folder")
}

internal enum class AppearancePreviewElement(val label: String) {
    DOCK("Dock"),
    ICONS("Icons"),
    SEARCH("Search"),
    WIDGET("Widget"),
    FOLDER("Folder"),
    TEXT("Text"),
    DOTS("Dots")
}

@Composable
private fun <T> PreviewElementSelectorRow(
    elements: List<T>,
    selected: T,
    labelOf: (T) -> String,
    tagOf: (T) -> String,
    rowTag: String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    if (elements.size <= 1) return
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag(rowTag)
    ) {
        elements.forEach { element ->
            val isSelected = element == selected
            val containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f)
            }
            val contentColor = if (isSelected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
            val borderColor = if (isSelected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            }
            Surface(
                shape = CircleShape,
                color = containerColor,
                contentColor = contentColor,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(32.dp)
                    .clip(CircleShape)
                    .clickable { onSelect(element) }
                    .testTag(tagOf(element))
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    Text(
                        text = labelOf(element),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun TrueScaleSearchBarPreview(
    preferences: LauncherPreferences,
    positionTag: String,
    containerTag: String,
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
    val rawRadiusDp = (
        if (preferences.searchBarMatchDock) preferences.dockCornerRadiusDp else preferences.searchBarCornerRadiusDp
    ).coerceIn(0, 36)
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
                .background(badgeBackground),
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
                    modifier = Modifier.size(iconSize)
                )
            } else {
                val searchTint = preferences.searchBarAppIconColorHex?.let { Color(it) }
                    ?: MaterialTheme.colorScheme.primary
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = "App Search + Web",
                    tint = searchTint,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }

    val positionLabel = when (preferences.searchBarPosition) {
        SearchBarPosition.TOP -> "Top"
        SearchBarPosition.ABOVE_DOCK -> "Above Dock"
        SearchBarPosition.UNDER_DOCK -> "Under Dock"
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag(positionTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            when (style) {
                SearchBarStyle.CIRCLE_BUTTON, SearchBarStyle.SQUIRCLE_BUTTON -> {
                    val targetHeight = 44.dp
                    val badgeSize = (targetHeight * 0.62f).coerceIn(22.dp, 46.dp)
                    val iconSize = (badgeSize * 0.64f).coerceIn(14.dp, 28.dp)
                    FrostedSearchBarContainer(
                        preferences = preferences,
                        shape = containerShape,
                        isPreview = true,
                        modifier = Modifier
                            .size(targetHeight)
                            .testTag(containerTag)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            leadingIcon(badgeSize, iconSize)
                        }
                    }
                }

                SearchBarStyle.MINI_PILL -> {
                    val targetHeight = 40.dp
                    val badgeSize = (targetHeight * 0.56f).coerceIn(20.dp, 40.dp)
                    val iconSize = (badgeSize * 0.64f).coerceIn(12.dp, 24.dp)
                    FrostedSearchBarContainer(
                        preferences = preferences,
                        shape = containerShape,
                        isPreview = true,
                        modifier = Modifier
                            .wrapContentWidth()
                            .height(targetHeight)
                            .testTag(containerTag)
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
                                } else {
                                    null
                                }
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
                        isPreview = true,
                        modifier = barWidthMod
                            .height(barHeight)
                            .testTag(containerTag)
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
                                    } else {
                                        null
                                    }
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
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Text(
                text = "Position: $positionLabel",
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun TrueScaleDockPreview(
    preferences: LauncherPreferences,
    dockApps: List<LauncherAppInfo>,
    externalIconMap: Map<String, Drawable>,
    backdropTag: String,
    iconTagPrefix: String,
    rowTag: String? = null,
    showBadges: Boolean = false,
    modifier: Modifier = Modifier
) {
    val previewDockCols = preferences.dockColumns.coerceIn(3, 12)
    val visibleDockApps = dockApps.take(previewDockCols)
    val visibleSlotsCount = if (visibleDockApps.isNotEmpty()) visibleDockApps.size else previewDockCols.coerceAtMost(4)
    val showDockLabels = preferences.showDockLabels && !preferences.themeHideText
    val labelExtraDp = if (showDockLabels) (preferences.effectiveHomeLabelSizeSp * 1.6f + 12f).roundToInt() else 8
    val dockHorizontalPadding = when {
        previewDockCols >= 10 -> 6.dp
        previewDockCols >= 6 -> 8.dp
        else -> 10.dp
    }
    val dockVerticalPadding = 8.dp
    val shelfBottomLift = if (preferences.dockStyle == DockStyle.SHELF_3D) 14.dp else 0.dp
    val customWidthPercent = preferences.dockWidthPercent
    val customHeightDp = preferences.dockHeightDp

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier.fillMaxWidth()
    ) {
        val targetContainerMaxW = if (customWidthPercent > 0) {
            (maxWidth * (customWidthPercent / 100f)).coerceIn(120.dp, maxWidth)
        } else {
            maxWidth
        }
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
            FrostedDockContainer(
                preferences = preferences,
                shape = effectiveDockShape(preferences),
                isPreview = true,
                modifier = containerWidthMod
                    .height(backdropHeight)
                    .testTag(backdropTag)
            ) {}

            val dockLabelStyle = iconLabelTextStyle(
                preferences = preferences,
                scaleFactor = 1.0f,
                defaultColorOverride = dockContentColor(preferences)
            )
            val rowModifier = Modifier
                .width(preferredIconsRowW)
                .height(singleRowSlotHeight)
                .padding(bottom = shelfBottomLift)
                .let { base -> if (rowTag != null) base.testTag(rowTag) else base }

            Row(
                modifier = rowModifier,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (visibleDockApps.isNotEmpty()) {
                    visibleDockApps.forEachIndexed { idx, app ->
                        val ext = externalIconMap.resolveExternalIcon(app)
                        val displayLabel = preferences.appOverrides[app.key.serialized()]?.customLabel ?: app.label
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(singleRowSlotHeight)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                ThemedAppIcon(
                                    app = app,
                                    iconPackStyle = preferences.iconPackStyle,
                                    size = renderedIconSizeDp.dp,
                                    override = preferences.appOverrides[app.key.serialized()],
                                    externalDrawable = ext,
                                    showNotificationDot = showBadges && preferences.notificationDotsEnabled && idx == 1,
                                    notificationCount = if (showBadges && preferences.notificationDotsEnabled && idx == 1) 2 else 0,
                                    badgeStyle = preferences.notificationBadgeStyle,
                                    badgeColorHex = preferences.notificationBadgeColorHex,
                                    modifier = Modifier.testTag("${iconTagPrefix}_$idx")
                                )
                                if (showDockLabels) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    AppLabelText(
                                        text = displayLabel,
                                        style = dockLabelStyle,
                                        highContrast = preferences.effectiveHomeLabelHighContrast,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                } else {
                    repeat(visibleSlotsCount) { idx ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(singleRowSlotHeight)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(renderedIconSizeDp.dp)
                                    .clip(CircleShape)
                                    .background(
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                                    )
                                    .testTag("${iconTagPrefix}_$idx")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrueScaleHomeIconsPreview(
    preferences: LauncherPreferences,
    homeApps: List<LauncherAppInfo>,
    externalIconMap: Map<String, Drawable>,
    rowTag: String,
    iconTagPrefix: String,
    modifier: Modifier = Modifier
) {
    val labelStyle = iconLabelTextStyle(preferences, scaleFactor = 1.0f)
    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .testTag(rowTag)
    ) {
        val cols = homeApps.size.coerceAtLeast(1)
        val slotSpacing = if (cols >= 7) 2.dp else if (cols >= 5) 4.dp else 6.dp
        val slotMaxWidth = ((maxWidth - slotSpacing * (cols - 1).coerceAtLeast(0)) / cols)
            .coerceAtLeast(24.dp)
        val homePreviewIconSize = preferences.iconSizeDp.coerceIn(32, 84).dp
            .coerceAtMost((slotMaxWidth - 2.dp).coerceAtLeast(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(slotSpacing, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.Top
        ) {
            homeApps.forEachIndexed { idx, app ->
                val ext = externalIconMap.resolveExternalIcon(app)
                val displayLabel = preferences.appOverrides[app.key.serialized()]?.customLabel ?: app.label
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    ThemedAppIcon(
                        app = app,
                        iconPackStyle = preferences.iconPackStyle,
                        size = homePreviewIconSize,
                        override = preferences.appOverrides[app.key.serialized()],
                        externalDrawable = ext,
                        showNotificationDot = preferences.notificationDotsEnabled && idx == 0,
                        notificationCount = if (preferences.notificationDotsEnabled && idx == 0) 3 else 0,
                        badgeStyle = preferences.notificationBadgeStyle,
                        badgeColorHex = preferences.notificationBadgeColorHex,
                        modifier = Modifier.testTag("${iconTagPrefix}_$idx")
                    )
                    if (preferences.showAppLabelsHome && !preferences.themeHideText) {
                        Spacer(modifier = Modifier.height(4.dp))
                        AppLabelText(
                            text = displayLabel,
                            style = labelStyle,
                            highContrast = preferences.effectiveHomeLabelHighContrast,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrueScalePageDotsPreview(
    preferences: LauncherPreferences,
    dotRowTag: String,
    dotCount: Int = 3,
    modifier: Modifier = Modifier
) {
    val navIndicatorColor = when {
        preferences.dynamicColorEnabled && (preferences.navAndPageDotsAutoInvert || preferences.navAndPageDotsColorHex == null) ->
            MaterialTheme.colorScheme.primary
        preferences.navAndPageDotsAutoInvert || preferences.navAndPageDotsColorHex == null ->
            MaterialTheme.colorScheme.onBackground
        else -> Color(preferences.navAndPageDotsColorHex)
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        if (preferences.showDrawerArrow) {
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowUp,
                contentDescription = null,
                tint = navIndicatorColor.copy(alpha = 0.85f),
                modifier = Modifier.size(20.dp)
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.testTag(dotRowTag)
        ) {
            repeat(dotCount.coerceAtLeast(2)) { idx ->
                val isActive = idx == 0
                Box(
                    modifier = Modifier
                        .width(if (isActive) 18.dp else 6.dp)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(
                            if (isActive) {
                                navIndicatorColor.copy(alpha = 0.95f)
                            } else {
                                navIndicatorColor.copy(alpha = 0.42f)
                            }
                        )
                )
            }
        }
    }
}

@Composable
private fun TrueScaleClockWidgetPreview(
    preferences: LauncherPreferences,
    clockWidget: HomeWidgetItem?,
    containerTag: String,
    modifier: Modifier = Modifier
) {
    val widget = clockWidget ?: defaultClockWidgetItem().copy(
        backgroundEnabled = preferences.clockBackgroundEnabled,
        backgroundColorHex = preferences.clockBackgroundColorHex,
        backgroundOpacity = preferences.clockBackgroundOpacity,
        backgroundBlurDp = preferences.clockBackgroundBlurDp,
        cornerRadiusDp = preferences.widgetCornerRadiusDp,
        showBorder = preferences.widgetShowBorder,
        borderColorHex = preferences.widgetBorderColorHex,
        borderWidthDp = preferences.widgetBorderWidthDp
    )
    val clockTypo = com.example.ui.components.resolveWidgetTypography(widget, preferences)
    val actualWidgetRadius = widget.cornerRadiusDp.coerceIn(0, 36).dp
    val baseTimeSp = if (widget.clockShowSeconds) 36f else 44f
    val clockFontSp = (baseTimeSp * clockTypo.textSizeScale).coerceIn(18f, 62f)
    val dateFontSp = (12.5f * clockTypo.textSizeScale).coerceIn(9.5f, 18f)
    val timeSample = when {
        widget.clockUse24Hour && widget.clockShowSeconds -> "09:41:00"
        widget.clockUse24Hour -> "09:41"
        widget.clockShowSeconds -> "9:41:00 AM"
        else -> "9:41 AM"
    }
    FrostedWidgetContainer(
        preferences = preferences,
        backgroundEnabled = widget.backgroundEnabled,
        backgroundColorHex = widget.backgroundColorHex,
        backgroundOpacity = widget.backgroundOpacity,
        backgroundBlurDp = widget.backgroundBlurDp,
        showBorder = widget.showBorder,
        borderColorHex = widget.borderColorHex,
        borderWidthDp = widget.borderWidthDp,
        shape = RoundedCornerShape(actualWidgetRadius),
        isPreview = true,
        modifier = modifier
            .fillMaxWidth()
            .testTag(containerTag)
    ) {
        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp)
        ) {
            Text(
                text = timeSample,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = clockTypo.fontFamily,
                    fontSize = clockFontSp.sp,
                    lineHeight = (clockFontSp * 1.25f).coerceAtLeast(clockFontSp + 6f).sp,
                    fontWeight = if (clockTypo.textBold) FontWeight.ExtraBold else FontWeight.Light,
                    letterSpacing = (-0.8).sp,
                    shadow = clockTypo.textShadow,
                    platformStyle = PlatformTextStyle(includeFontPadding = true)
                ),
                color = clockTypo.contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Saturday, Dec 26",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = clockTypo.fontFamily,
                    fontSize = dateFontSp.sp,
                    lineHeight = (dateFontSp * 1.38f).coerceAtLeast(dateFontSp + 4f).sp,
                    fontWeight = if (clockTypo.textBold) FontWeight.Bold else FontWeight.Medium,
                    shadow = clockTypo.textShadow,
                    platformStyle = PlatformTextStyle(includeFontPadding = true)
                ),
                color = clockTypo.contentColor.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TrueScaleHomeFolderPreview(
    preferences: LauncherPreferences,
    homeApps: List<LauncherAppInfo>,
    externalIconMap: Map<String, Drawable>,
    containerTag: String,
    modifier: Modifier = Modifier
) {
    val folderApps = homeApps.take(4)
    val folderScale = preferences.drawerFolderSizeScale.coerceIn(
        com.example.model.MIN_DRAWER_FOLDER_SIZE_SCALE,
        com.example.model.MAX_DRAWER_FOLDER_SIZE_SCALE
    )
    val roundnessPercent = preferences.drawerFolderCornerRadiusDp.coerceIn(6, 50)
    val folderShape = RoundedCornerShape(percent = roundnessPercent)
    val normalizedScale = (
        (folderScale - com.example.model.MIN_DRAWER_FOLDER_SIZE_SCALE) /
            (com.example.model.MAX_DRAWER_FOLDER_SIZE_SCALE - com.example.model.MIN_DRAWER_FOLDER_SIZE_SCALE)
        ).coerceIn(0f, 1f)
    val tileSide = (46f + 26f * normalizedScale).dp
    val effectiveColor = preferences.drawerFolderColorHex
    val folderBorder = when {
        preferences.drawerFolderBorderColorHex != null -> Color(preferences.drawerFolderBorderColorHex)
        !preferences.drawerFolderBackgroundEnabled && effectiveColor != null -> Color(effectiveColor)
        !preferences.drawerFolderBackgroundEnabled -> adaptiveWallpaperContentColor(
            style = preferences.wallpaperStyle,
            customWallpaperUri = preferences.customWallpaperUri
        ).copy(alpha = 0.80f)
        effectiveColor != null -> Color(effectiveColor).copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    }
    val homeLabelStyle = iconLabelTextStyle(preferences, scaleFactor = 1.0f)

    val isWindowPopup = preferences.homeFolderOpenStyle == HomeFolderOpenStyle.WINDOW_POPUP
    val openBgEnabled = if (isWindowPopup) {
        preferences.drawerFolderBackgroundEnabled
    } else {
        preferences.fullscreenFolderBackgroundEnabled
    }
    val openUseWallpaper = !isWindowPopup && preferences.fullscreenFolderUseWallpaper
    val openColorHex = if (isWindowPopup) preferences.drawerFolderColorHex else preferences.fullscreenFolderColorHex
    val openOpacity = if (isWindowPopup) {
        preferences.drawerFolderBackgroundOpacity.coerceIn(0f, 1f)
    } else {
        preferences.fullscreenFolderBackgroundOpacity.coerceIn(0f, 1f)
    }
    val openBlurDp = if (isWindowPopup) {
        preferences.drawerFolderBackgroundBlurDp.coerceIn(0f, 24f)
    } else {
        preferences.fullscreenFolderBackgroundBlurDp.coerceIn(0f, 24f)
    }
    val openCornerRadiusDp = if (isWindowPopup) 18.dp else preferences.fullscreenFolderCornerRadiusDp.coerceIn(0, 26).dp
    val openShowBorder = if (isWindowPopup) true else preferences.fullscreenFolderShowBorder
    val openBorderColor = if (isWindowPopup) {
        preferences.drawerFolderBorderColorHex?.let { Color(it) }
    } else {
        preferences.fullscreenFolderBorderColorHex?.let { Color(it) }
    }
    val openBorderWidth = if (isWindowPopup) {
        preferences.drawerFolderBorderWidthDp.coerceIn(0.5f, 5f).dp
    } else {
        preferences.fullscreenFolderBorderWidthDp.coerceIn(0.5f, 5f).dp
    }
    val sizeSummary = if (isWindowPopup) {
        "Popup ${preferences.windowFolderWidthPercent}×${preferences.windowFolderHeightPercent}%"
    } else {
        "Full ${preferences.fullscreenFolderWidthPercent}×${preferences.fullscreenFolderHeightPercent}%"
    }
    val openContentColor = when {
        openUseWallpaper -> adaptiveWallpaperContentColor(
            style = preferences.wallpaperStyle,
            customWallpaperUri = preferences.customWallpaperUri
        )
        openBgEnabled && openOpacity > 0.4f && openColorHex != null -> {
            if (Color(openColorHex).luminance() < 0.48f) Color.White else Color(0xFF1A1C19)
        }
        openBgEnabled && openOpacity > 0.4f -> MaterialTheme.colorScheme.onSurface
        else -> adaptiveWallpaperContentColor(
            style = preferences.wallpaperStyle,
            customWallpaperUri = preferences.customWallpaperUri
        )
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .testTag(containerTag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.weight(0.85f)
        ) {
            FrostedFolderContainer(
                preferences = preferences,
                colorHex = effectiveColor,
                backgroundEnabled = preferences.drawerFolderBackgroundEnabled,
                opacity = preferences.drawerFolderBackgroundOpacity.coerceIn(0f, 1f),
                blurDp = preferences.drawerFolderBackgroundBlurDp.coerceIn(0f, 24f),
                shape = folderShape,
                showBorder = preferences.drawerFolderShowBorder,
                borderColor = folderBorder,
                borderWidth = preferences.drawerFolderBorderWidthDp.coerceIn(0.5f, 5f).dp,
                isPreview = true,
                modifier = Modifier.size(tileSide)
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val metrics = resolveDrawerFolderMetrics(
                        availableSide = minOf(maxWidth, maxHeight),
                        folderScale = folderScale,
                        roundnessPercent = roundnessPercent,
                        drawerIconSizeDp = preferences.iconSizeDp,
                        bezelPaddingDp = preferences.drawerFolderPaddingDp
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(metrics.iconSpacing, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(metrics.innerPadding)
                    ) {
                        for (r in 0..1) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(metrics.iconSpacing, Alignment.CenterHorizontally),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                for (c in 0..1) {
                                    val app = folderApps.getOrNull(r * 2 + c)
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.size(metrics.miniIconSize)
                                    ) {
                                        if (app != null) {
                                            ThemedAppIcon(
                                                app = app,
                                                iconPackStyle = preferences.iconPackStyle,
                                                size = metrics.miniIconSize,
                                                override = preferences.appOverrides[app.key.serialized()],
                                                externalDrawable = externalIconMap.resolveExternalIcon(app)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (preferences.showAppLabelsHome && !preferences.themeHideText) {
                Spacer(modifier = Modifier.height(4.dp))
                AppLabelText(
                    text = "Apps",
                    style = homeLabelStyle,
                    highContrast = preferences.effectiveHomeLabelHighContrast,
                    maxLines = 1
                )
            }
        }

        val openShape = RoundedCornerShape(openCornerRadiusDp)
        Box(
            modifier = Modifier
                .weight(1.35f)
                .height(106.dp)
                .clip(openShape)
        ) {
            if (openUseWallpaper) {
                WallpaperBackground(
                    style = preferences.wallpaperStyle,
                    customWallpaperUri = preferences.customWallpaperUri,
                    blurDp = openBlurDp,
                    isPreview = true,
                    modifier = Modifier.matchParentSize()
                )
                if (openColorHex != null && openOpacity > 0.01f) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(Color(openColorHex).copy(alpha = (openOpacity * 0.45f).coerceIn(0f, 0.72f)))
                    )
                }
            }
            FrostedFolderContainer(
                preferences = preferences,
                colorHex = openColorHex,
                backgroundEnabled = !openUseWallpaper && openBgEnabled,
                opacity = openOpacity,
                blurDp = openBlurDp,
                shape = openShape,
                showBorder = openShowBorder,
                borderColor = openBorderColor,
                borderWidth = openBorderWidth,
                isPreview = true,
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Apps",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = openContentColor,
                            maxLines = 1
                        )
                        Surface(
                            shape = CircleShape,
                            color = openContentColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = sizeSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = openContentColor,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        folderApps.forEach { app ->
                            ThemedAppIcon(
                                app = app,
                                iconPackStyle = preferences.iconPackStyle,
                                size = 28.dp,
                                override = preferences.appOverrides[app.key.serialized()],
                                externalDrawable = externalIconMap.resolveExternalIcon(app)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun appearanceElementForSection(sectionKey: String?): AppearancePreviewElement? = when (sectionKey) {
    "settings_icons_section" -> AppearancePreviewElement.ICONS
    "home_text_settings_section" -> AppearancePreviewElement.TEXT
    else -> null
}

@Composable
internal fun AppearanceLivePreviewCard(
    preferences: LauncherPreferences,
    homeApps: List<LauncherAppInfo> = emptyList(),
    dockApps: List<LauncherAppInfo> = emptyList(),
    externalIconMap: Map<String, Drawable> = emptyMap(),
    activeSectionKey: String? = null
) {
    val clockWidget = preferences.widgets.firstOrNull { it.builtInType == BuiltInWidgetType.CLOCK }
    val availableElements = remember(preferences.showDock, preferences.persistentSearchBarEnabled) {
        buildList {
            if (preferences.showDock) add(AppearancePreviewElement.DOCK)
            add(AppearancePreviewElement.ICONS)
            if (preferences.persistentSearchBarEnabled) add(AppearancePreviewElement.SEARCH)
            add(AppearancePreviewElement.WIDGET)
            add(AppearancePreviewElement.FOLDER)
            add(AppearancePreviewElement.TEXT)
            add(AppearancePreviewElement.DOTS)
        }
    }
    var selectedElement by remember {
        mutableStateOf(
            appearanceElementForSection(activeSectionKey)?.takeIf { it in availableElements }
                ?: if (preferences.showDock) AppearancePreviewElement.DOCK else AppearancePreviewElement.ICONS
        )
    }
    var prevActiveSectionKey by remember { mutableStateOf(activeSectionKey) }
    LaunchedEffect(activeSectionKey) {
        if (activeSectionKey != prevActiveSectionKey) {
            prevActiveSectionKey = activeSectionKey
            val mapped = appearanceElementForSection(activeSectionKey)
            if (mapped != null && mapped in availableElements) {
                selectedElement = mapped
            }
        }
    }
    LaunchedEffect(availableElements) {
        if (selectedElement !in availableElements) {
            selectedElement = availableElements.first()
        }
    }

    val dockSnapshot = remember(
        preferences.showDock,
        preferences.dockColumns,
        preferences.dockIconSizeDp,
        preferences.dockIconSizeAuto,
        preferences.dockWidthPercent,
        preferences.dockHeightDp,
        preferences.dockCornerRadiusDp,
        preferences.dockStyle,
        preferences.dockBackgroundEnabled,
        preferences.dockBackgroundColorHex,
        preferences.dockBackgroundOpacity,
        preferences.dockBackgroundBlurDp,
        preferences.dockShowBorder,
        preferences.dockBorderColorHex,
        preferences.dockBorderWidthDp,
        preferences.dockBackgroundOverwrite,
        preferences.universalApplyDock,
        preferences.showDockLabels
    ) {
        listOf(
            preferences.showDock,
            preferences.dockColumns,
            preferences.dockIconSizeDp,
            preferences.dockIconSizeAuto,
            preferences.dockWidthPercent,
            preferences.dockHeightDp,
            preferences.dockCornerRadiusDp,
            preferences.dockStyle,
            preferences.dockBackgroundEnabled,
            preferences.dockBackgroundColorHex,
            preferences.dockBackgroundOpacity,
            preferences.dockBackgroundBlurDp,
            preferences.dockShowBorder,
            preferences.dockBorderColorHex,
            preferences.dockBorderWidthDp,
            preferences.dockBackgroundOverwrite,
            preferences.universalApplyDock,
            preferences.showDockLabels
        )
    }
    var prevDockSnapshot by remember { mutableStateOf(dockSnapshot) }

    val iconsSnapshot = remember(
        preferences.iconSizeDp,
        preferences.gridColumns,
        preferences.gridRows,
        preferences.showAppLabelsHome,
        preferences.notificationDotsEnabled,
        preferences.notificationBadgeStyle,
        preferences.notificationBadgeColorHex,
        preferences.iconPackStyle,
        preferences.externalIconPackPackage,
        preferences.matchUnthemedIconShape,
        preferences.universalApplyHomeScreen
    ) {
        listOf(
            preferences.iconSizeDp,
            preferences.gridColumns,
            preferences.gridRows,
            preferences.showAppLabelsHome,
            preferences.notificationDotsEnabled,
            preferences.notificationBadgeStyle,
            preferences.notificationBadgeColorHex,
            preferences.iconPackStyle,
            preferences.externalIconPackPackage,
            preferences.matchUnthemedIconShape,
            preferences.universalApplyHomeScreen
        )
    }
    var prevIconsSnapshot by remember { mutableStateOf(iconsSnapshot) }

    val searchSnapshot = remember(
        preferences.persistentSearchBarEnabled,
        preferences.searchBarStyle,
        preferences.searchBarPosition,
        preferences.searchBarMode,
        preferences.searchBarCornerRadiusDp,
        preferences.searchBarMatchDock,
        preferences.searchBarBackgroundEnabled,
        preferences.searchBarColorHex,
        preferences.searchBarOpacity,
        preferences.searchBarBlurDp,
        preferences.searchBarShowBorder,
        preferences.searchBarBorderColorHex,
        preferences.searchBarBorderWidthDp,
        preferences.searchBarBackgroundOverwrite,
        preferences.universalApplySearchBars,
        preferences.showSearchBarLabels,
        preferences.searchBarGoogleIconMonochrome,
        preferences.searchBarAppIconColorHex
    ) {
        listOf(
            preferences.persistentSearchBarEnabled,
            preferences.searchBarStyle,
            preferences.searchBarPosition,
            preferences.searchBarMode,
            preferences.searchBarCornerRadiusDp,
            preferences.searchBarMatchDock,
            preferences.searchBarBackgroundEnabled,
            preferences.searchBarColorHex,
            preferences.searchBarOpacity,
            preferences.searchBarBlurDp,
            preferences.searchBarShowBorder,
            preferences.searchBarBorderColorHex,
            preferences.searchBarBorderWidthDp,
            preferences.searchBarBackgroundOverwrite,
            preferences.universalApplySearchBars,
            preferences.showSearchBarLabels,
            preferences.searchBarGoogleIconMonochrome,
            preferences.searchBarAppIconColorHex
        )
    }
    var prevSearchSnapshot by remember { mutableStateOf(searchSnapshot) }

    val widgetSnapshot = remember(
        clockWidget?.cornerRadiusDp,
        clockWidget?.backgroundEnabled,
        clockWidget?.backgroundColorHex,
        clockWidget?.backgroundOpacity,
        clockWidget?.backgroundBlurDp,
        clockWidget?.showBorder,
        clockWidget?.borderColorHex,
        clockWidget?.borderWidthDp,
        clockWidget?.clockUse24Hour,
        clockWidget?.clockShowSeconds,
        clockWidget?.fontPreset,
        clockWidget?.textSizeScale,
        clockWidget?.textBold,
        clockWidget?.textShadowEnabled,
        clockWidget?.textColorHex,
        preferences.clockBackgroundEnabled,
        preferences.clockBackgroundColorHex,
        preferences.clockBackgroundOpacity,
        preferences.clockBackgroundBlurDp,
        preferences.widgetCornerRadiusDp,
        preferences.widgetShowBorder,
        preferences.widgetBorderColorHex,
        preferences.widgetBorderWidthDp,
        preferences.widgetBackgroundOverwrite,
        preferences.universalApplyWidgets
    ) {
        listOf(
            clockWidget?.cornerRadiusDp,
            clockWidget?.backgroundEnabled,
            clockWidget?.backgroundColorHex,
            clockWidget?.backgroundOpacity,
            clockWidget?.backgroundBlurDp,
            clockWidget?.showBorder,
            clockWidget?.borderColorHex,
            clockWidget?.borderWidthDp,
            clockWidget?.clockUse24Hour,
            clockWidget?.clockShowSeconds,
            clockWidget?.fontPreset,
            clockWidget?.textSizeScale,
            clockWidget?.textBold,
            clockWidget?.textShadowEnabled,
            clockWidget?.textColorHex,
            preferences.clockBackgroundEnabled,
            preferences.clockBackgroundColorHex,
            preferences.clockBackgroundOpacity,
            preferences.clockBackgroundBlurDp,
            preferences.widgetCornerRadiusDp,
            preferences.widgetShowBorder,
            preferences.widgetBorderColorHex,
            preferences.widgetBorderWidthDp,
            preferences.widgetBackgroundOverwrite,
            preferences.universalApplyWidgets
        )
    }
    var prevWidgetSnapshot by remember { mutableStateOf(widgetSnapshot) }

    val folderSnapshot = remember(
        preferences.drawerFolderColorHex,
        preferences.drawerFolderSizeScale,
        preferences.drawerFolderCornerRadiusDp,
        preferences.drawerFolderBackgroundEnabled,
        preferences.drawerFolderBackgroundOpacity,
        preferences.drawerFolderBackgroundBlurDp,
        preferences.drawerFolderShowBorder,
        preferences.drawerFolderBorderColorHex,
        preferences.drawerFolderBorderWidthDp,
        preferences.drawerFolderBackgroundOverwrite,
        preferences.universalApplyFolder,
        preferences.homeFolderOpenStyle,
        preferences.windowFolderWidthPercent,
        preferences.windowFolderHeightPercent,
        preferences.fullscreenFolderWidthPercent,
        preferences.fullscreenFolderHeightPercent,
        preferences.fullscreenFolderBackgroundEnabled,
        preferences.fullscreenFolderUseWallpaper,
        preferences.fullscreenFolderColorHex,
        preferences.fullscreenFolderBackgroundOpacity,
        preferences.fullscreenFolderBackgroundBlurDp,
        preferences.fullscreenFolderCornerRadiusDp,
        preferences.fullscreenFolderShowBorder,
        preferences.fullscreenFolderBorderColorHex,
        preferences.fullscreenFolderBorderWidthDp
    ) {
        listOf(
            preferences.drawerFolderColorHex,
            preferences.drawerFolderSizeScale,
            preferences.drawerFolderCornerRadiusDp,
            preferences.drawerFolderBackgroundEnabled,
            preferences.drawerFolderBackgroundOpacity,
            preferences.drawerFolderBackgroundBlurDp,
            preferences.drawerFolderShowBorder,
            preferences.drawerFolderBorderColorHex,
            preferences.drawerFolderBorderWidthDp,
            preferences.drawerFolderBackgroundOverwrite,
            preferences.universalApplyFolder,
            preferences.homeFolderOpenStyle,
            preferences.windowFolderWidthPercent,
            preferences.windowFolderHeightPercent,
            preferences.fullscreenFolderWidthPercent,
            preferences.fullscreenFolderHeightPercent,
            preferences.fullscreenFolderBackgroundEnabled,
            preferences.fullscreenFolderUseWallpaper,
            preferences.fullscreenFolderColorHex,
            preferences.fullscreenFolderBackgroundOpacity,
            preferences.fullscreenFolderBackgroundBlurDp,
            preferences.fullscreenFolderCornerRadiusDp,
            preferences.fullscreenFolderShowBorder,
            preferences.fullscreenFolderBorderColorHex,
            preferences.fullscreenFolderBorderWidthDp
        )
    }
    var prevFolderSnapshot by remember { mutableStateOf(folderSnapshot) }

    val textSnapshot = remember(
        preferences.typographyPreset,
        preferences.themeTextSizeSp,
        preferences.themeTextBold,
        preferences.themeTextShadowEnabled,
        preferences.themeTextHighContrast,
        preferences.themeTextColorHex,
        preferences.themeHideText,
        preferences.iconLabelFontPreset,
        preferences.iconLabelSizeSp,
        preferences.iconLabelBold,
        preferences.iconLabelShadowEnabled,
        preferences.iconLabelHighContrast,
        preferences.iconLabelColorHex
    ) {
        listOf(
            preferences.typographyPreset,
            preferences.themeTextSizeSp,
            preferences.themeTextBold,
            preferences.themeTextShadowEnabled,
            preferences.themeTextHighContrast,
            preferences.themeTextColorHex,
            preferences.themeHideText,
            preferences.iconLabelFontPreset,
            preferences.iconLabelSizeSp,
            preferences.iconLabelBold,
            preferences.iconLabelShadowEnabled,
            preferences.iconLabelHighContrast,
            preferences.iconLabelColorHex
        )
    }
    var prevTextSnapshot by remember { mutableStateOf(textSnapshot) }

    val dotsSnapshot = remember(
        preferences.showDrawerArrow,
        preferences.navAndPageDotsAutoInvert,
        preferences.navAndPageDotsColorHex
    ) {
        listOf(
            preferences.showDrawerArrow,
            preferences.navAndPageDotsAutoInvert,
            preferences.navAndPageDotsColorHex
        )
    }
    var prevDotsSnapshot by remember { mutableStateOf(dotsSnapshot) }
    LaunchedEffect(
        dockSnapshot,
        iconsSnapshot,
        searchSnapshot,
        widgetSnapshot,
        folderSnapshot,
        textSnapshot,
        dotsSnapshot
    ) {
        val changed = mutableListOf<AppearancePreviewElement>()
        if (dockSnapshot != prevDockSnapshot) {
            prevDockSnapshot = dockSnapshot
            if (AppearancePreviewElement.DOCK in availableElements) changed.add(AppearancePreviewElement.DOCK)
        }
        if (iconsSnapshot != prevIconsSnapshot) {
            prevIconsSnapshot = iconsSnapshot
            changed.add(AppearancePreviewElement.ICONS)
        }
        if (searchSnapshot != prevSearchSnapshot) {
            prevSearchSnapshot = searchSnapshot
            if (AppearancePreviewElement.SEARCH in availableElements) changed.add(AppearancePreviewElement.SEARCH)
        }
        if (widgetSnapshot != prevWidgetSnapshot) {
            prevWidgetSnapshot = widgetSnapshot
            changed.add(AppearancePreviewElement.WIDGET)
        }
        if (folderSnapshot != prevFolderSnapshot) {
            prevFolderSnapshot = folderSnapshot
            changed.add(AppearancePreviewElement.FOLDER)
        }
        if (textSnapshot != prevTextSnapshot) {
            prevTextSnapshot = textSnapshot
            changed.add(AppearancePreviewElement.TEXT)
        }
        if (dotsSnapshot != prevDotsSnapshot) {
            prevDotsSnapshot = dotsSnapshot
            changed.add(AppearancePreviewElement.DOTS)
        }
        // Only auto-switch when the user changes a single element group;
        // multi-group updates (like applying a Theme or Universal Backdrop preset)
        // keep the user's currently visible preview element (e.g. Dock, Icons, or Search).
        if (changed.size == 1) {
            selectedElement = changed.first()
        }
    }

    val activeElement = if (selectedElement in availableElements) selectedElement else availableElements.first()
    val sampleTextStyle = themePreviewTextStyle(preferences, scaleFactor = 1.0f)
    val previewMinHeight = 168.dp

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        PreviewElementSelectorRow(
            elements = availableElements,
            selected = activeElement,
            labelOf = { it.label },
            tagOf = { "appearance_preview_tab_${it.name.lowercase()}" },
            rowTag = "appearance_preview_element_selector",
            onSelect = { selectedElement = it }
        )

        Surface(
            shape = RoundedCornerShape(22.dp),
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = previewMinHeight)
                .clip(RoundedCornerShape(22.dp))
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(22.dp)
                )
                .testTag("appearance_live_preview_card")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = previewMinHeight)
            ) {
                Box(modifier = Modifier.matchParentSize()) {
                    WallpaperBackground(
                        style = preferences.wallpaperStyle,
                        customWallpaperUri = preferences.customWallpaperUri,
                        isPreview = true
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = previewMinHeight)
                        .padding(horizontal = 12.dp, vertical = 16.dp)
                ) {
                    when (activeElement) {
                        AppearancePreviewElement.DOCK -> {
                            TrueScaleDockPreview(
                                preferences = preferences,
                                dockApps = dockApps,
                                externalIconMap = externalIconMap,
                                backdropTag = "appearance_preview_dock",
                                iconTagPrefix = "appearance_preview_dock_icon"
                            )
                        }

                        AppearancePreviewElement.ICONS -> {
                            TrueScaleHomeIconsPreview(
                                preferences = preferences,
                                homeApps = homeApps,
                                externalIconMap = externalIconMap,
                                rowTag = "appearance_preview_home_icons_row",
                                iconTagPrefix = "appearance_preview_home_icon"
                            )
                        }

                        AppearancePreviewElement.SEARCH -> {
                            val positionTag = when (preferences.searchBarPosition) {
                                SearchBarPosition.TOP -> "appearance_preview_search_bar_top"
                                SearchBarPosition.ABOVE_DOCK -> "appearance_preview_search_bar_above_dock"
                                SearchBarPosition.UNDER_DOCK -> "appearance_preview_search_bar_under_dock"
                            }
                            TrueScaleSearchBarPreview(
                                preferences = preferences,
                                positionTag = positionTag,
                                containerTag = "appearance_preview_search_bar"
                            )
                        }

                        AppearancePreviewElement.WIDGET -> {
                            TrueScaleClockWidgetPreview(
                                preferences = preferences,
                                clockWidget = clockWidget,
                                containerTag = "appearance_preview_widget"
                            )
                        }

                        AppearancePreviewElement.FOLDER -> {
                            TrueScaleHomeFolderPreview(
                                preferences = preferences,
                                homeApps = homeApps,
                                externalIconMap = externalIconMap,
                                containerTag = "appearance_preview_folder"
                            )
                        }

                        AppearancePreviewElement.TEXT -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.testTag("appearance_preview_text_sample")
                            ) {
                                if (preferences.themeHideText) {
                                    AppLabelText(
                                        text = "Hide Text Active",
                                        style = sampleTextStyle,
                                        highContrast = preferences.themeTextHighContrast,
                                        maxLines = 1,
                                        textAlign = TextAlign.Center
                                    )
                                } else {
                                    AppLabelText(
                                        text = "Still Launcher · ${preferences.typographyPreset.displayName}",
                                        style = sampleTextStyle,
                                        highContrast = preferences.themeTextHighContrast,
                                        maxLines = 1,
                                        textAlign = TextAlign.Center
                                    )
                                    AppLabelText(
                                        text = "${preferences.themeTextSizeSp} sp${if (preferences.themeTextBold) " · Bold" else ""}",
                                        style = themePreviewTextStyle(preferences, scaleFactor = 0.85f),
                                        highContrast = preferences.themeTextHighContrast,
                                        maxLines = 1,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        AppearancePreviewElement.DOTS -> {
                            TrueScalePageDotsPreview(
                                preferences = preferences,
                                dotRowTag = "appearance_preview_page_dots",
                                dotCount = 3
                            )
                        }
                    }
                }
            }
        }
    }
}

enum class AppearancePreviewFocus(val label: String) {
    THEME("Theme"),
    WALLPAPER("Wallpaper"),
    NAV_AND_DOTS("Page Dots")
}

@Composable
internal fun AppearanceFocusedPreviewCard(
    focus: AppearancePreviewFocus,
    preferences: LauncherPreferences,
    homeApps: List<LauncherAppInfo>,
    externalIconMap: Map<String, Drawable>
) {
    if (focus == AppearancePreviewFocus.THEME) return

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("appearance_focused_preview")
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp)
                .clip(RoundedCornerShape(22.dp))
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(22.dp)
                )
        ) {
            Crossfade(
                targetState = focus,
                animationSpec = tween(180),
                label = "appearance_preview_crossfade"
            ) { activeFocus ->
                when (activeFocus) {
                    AppearancePreviewFocus.THEME -> Unit

                    AppearancePreviewFocus.WALLPAPER -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("appearance_preview_wallpaper")
                        ) {
                            WallpaperBackground(
                                style = preferences.wallpaperStyle,
                                customWallpaperUri = preferences.customWallpaperUri,
                                isPreview = true
                            )
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Wallpaper,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = preferences.wallpaperStyle.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    AppearancePreviewFocus.NAV_AND_DOTS -> {
                        val navColor = when {
                            preferences.dynamicColorEnabled && (preferences.navAndPageDotsAutoInvert || preferences.navAndPageDotsColorHex == null) ->
                                MaterialTheme.colorScheme.primary
                            preferences.navAndPageDotsAutoInvert || preferences.navAndPageDotsColorHex == null ->
                                MaterialTheme.colorScheme.onBackground
                            else -> Color(preferences.navAndPageDotsColorHex)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("appearance_preview_nav_and_dots")
                        ) {
                            WallpaperBackground(
                                style = preferences.wallpaperStyle,
                                customWallpaperUri = preferences.customWallpaperUri,
                                isPreview = true
                            )
                            Column(
                                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.KeyboardArrowUp,
                                    contentDescription = null,
                                    tint = navColor.copy(alpha = 0.90f),
                                    modifier = Modifier.size(24.dp)
                                )

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.testTag("preview_page_dots_row")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(20.dp)
                                            .height(7.dp)
                                            .clip(CircleShape)
                                            .background(navColor.copy(alpha = 0.96f))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(navColor.copy(alpha = 0.45f))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(navColor.copy(alpha = 0.45f))
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .width(96.dp)
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(navColor.copy(alpha = 0.85f))
                                        .testTag("preview_system_nav_pill")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun homeElementForSection(sectionKey: String?): HomePreviewElement? = when (sectionKey) {
    "settings_home_layout_section" -> HomePreviewElement.ICONS
    "settings_dock_section" -> HomePreviewElement.DOCK
    "settings_search_bar_section" -> HomePreviewElement.SEARCH
    "home_widget_bg_card" -> HomePreviewElement.CLOCK
    "settings_home_folder_section" -> HomePreviewElement.FOLDER
    else -> null
}

@Composable
internal fun LiveStylePreviewCard(
    preferences: LauncherPreferences,
    homeApps: List<LauncherAppInfo>,
    dockApps: List<LauncherAppInfo>,
    externalIconMap: Map<String, Drawable>,
    activeSectionKey: String? = null
) {
    val clockWidget = preferences.widgets.firstOrNull { it.builtInType == BuiltInWidgetType.CLOCK }
    val availableElements = remember(
        preferences.showDock,
        preferences.persistentSearchBarEnabled
    ) {
        buildList {
            if (preferences.showDock) add(HomePreviewElement.DOCK)
            add(HomePreviewElement.ICONS)
            if (preferences.persistentSearchBarEnabled) add(HomePreviewElement.SEARCH)
            add(HomePreviewElement.CLOCK)
            add(HomePreviewElement.FOLDER)
        }
    }
    var selectedElement by remember {
        mutableStateOf(
            homeElementForSection(activeSectionKey)?.takeIf { it in availableElements }
                ?: if (preferences.showDock) HomePreviewElement.DOCK else HomePreviewElement.ICONS
        )
    }
    var prevActiveSectionKey by remember { mutableStateOf(activeSectionKey) }
    LaunchedEffect(activeSectionKey) {
        if (activeSectionKey != prevActiveSectionKey) {
            prevActiveSectionKey = activeSectionKey
            val mapped = homeElementForSection(activeSectionKey)
            if (mapped != null && mapped in availableElements) {
                selectedElement = mapped
            }
        }
    }
    LaunchedEffect(availableElements) {
        if (selectedElement !in availableElements) {
            selectedElement = availableElements.first()
        }
    }

    val dockSnapshot = remember(
        preferences.showDock,
        preferences.dockColumns,
        preferences.dockIconSizeDp,
        preferences.dockIconSizeAuto,
        preferences.dockWidthPercent,
        preferences.dockHeightDp,
        preferences.dockCornerRadiusDp,
        preferences.dockStyle,
        preferences.dockBackgroundEnabled,
        preferences.dockBackgroundColorHex,
        preferences.dockBackgroundOpacity,
        preferences.dockBackgroundBlurDp,
        preferences.dockShowBorder,
        preferences.dockBorderColorHex,
        preferences.dockBorderWidthDp,
        preferences.dockBackgroundOverwrite,
        preferences.showDockLabels
    ) {
        listOf(
            preferences.showDock,
            preferences.dockColumns,
            preferences.dockIconSizeDp,
            preferences.dockIconSizeAuto,
            preferences.dockWidthPercent,
            preferences.dockHeightDp,
            preferences.dockCornerRadiusDp,
            preferences.dockStyle,
            preferences.dockBackgroundEnabled,
            preferences.dockBackgroundColorHex,
            preferences.dockBackgroundOpacity,
            preferences.dockBackgroundBlurDp,
            preferences.dockShowBorder,
            preferences.dockBorderColorHex,
            preferences.dockBorderWidthDp,
            preferences.dockBackgroundOverwrite,
            preferences.showDockLabels
        )
    }
    var prevDockSnapshot by remember { mutableStateOf(dockSnapshot) }

    val iconsSnapshot = remember(
        preferences.iconSizeDp,
        preferences.gridColumns,
        preferences.gridRows,
        preferences.showAppLabelsHome,
        preferences.showDrawerArrow,
        preferences.notificationDotsEnabled,
        preferences.notificationBadgeStyle,
        preferences.notificationBadgeColorHex,
        preferences.iconPackStyle,
        preferences.externalIconPackPackage,
        preferences.matchUnthemedIconShape
    ) {
        listOf(
            preferences.iconSizeDp,
            preferences.gridColumns,
            preferences.gridRows,
            preferences.showAppLabelsHome,
            preferences.showDrawerArrow,
            preferences.notificationDotsEnabled,
            preferences.notificationBadgeStyle,
            preferences.notificationBadgeColorHex,
            preferences.iconPackStyle,
            preferences.externalIconPackPackage,
            preferences.matchUnthemedIconShape
        )
    }
    var prevIconsSnapshot by remember { mutableStateOf(iconsSnapshot) }

    val searchSnapshot = remember(
        preferences.persistentSearchBarEnabled,
        preferences.searchBarStyle,
        preferences.searchBarPosition,
        preferences.searchBarMode,
        preferences.searchBarCornerRadiusDp,
        preferences.searchBarMatchDock,
        preferences.searchBarBackgroundEnabled,
        preferences.searchBarColorHex,
        preferences.searchBarOpacity,
        preferences.searchBarBlurDp,
        preferences.searchBarShowBorder,
        preferences.searchBarBorderColorHex,
        preferences.searchBarBorderWidthDp,
        preferences.searchBarBackgroundOverwrite,
        preferences.showSearchBarLabels,
        preferences.searchBarGoogleIconMonochrome,
        preferences.searchBarAppIconColorHex
    ) {
        listOf(
            preferences.persistentSearchBarEnabled,
            preferences.searchBarStyle,
            preferences.searchBarPosition,
            preferences.searchBarMode,
            preferences.searchBarCornerRadiusDp,
            preferences.searchBarMatchDock,
            preferences.searchBarBackgroundEnabled,
            preferences.searchBarColorHex,
            preferences.searchBarOpacity,
            preferences.searchBarBlurDp,
            preferences.searchBarShowBorder,
            preferences.searchBarBorderColorHex,
            preferences.searchBarBorderWidthDp,
            preferences.searchBarBackgroundOverwrite,
            preferences.showSearchBarLabels,
            preferences.searchBarGoogleIconMonochrome,
            preferences.searchBarAppIconColorHex
        )
    }
    var prevSearchSnapshot by remember { mutableStateOf(searchSnapshot) }

    val clockSnapshot = remember(
        clockWidget?.cornerRadiusDp,
        clockWidget?.backgroundEnabled,
        clockWidget?.backgroundColorHex,
        clockWidget?.backgroundOpacity,
        clockWidget?.backgroundBlurDp,
        clockWidget?.showBorder,
        clockWidget?.borderColorHex,
        clockWidget?.borderWidthDp,
        clockWidget?.clockUse24Hour,
        clockWidget?.clockShowSeconds,
        clockWidget?.fontPreset,
        clockWidget?.textSizeScale,
        clockWidget?.textBold,
        clockWidget?.textShadowEnabled,
        clockWidget?.textColorHex,
        preferences.clockBackgroundEnabled,
        preferences.clockBackgroundColorHex,
        preferences.clockBackgroundOpacity,
        preferences.clockBackgroundBlurDp,
        preferences.widgetCornerRadiusDp,
        preferences.widgetShowBorder,
        preferences.widgetBorderColorHex,
        preferences.widgetBorderWidthDp,
        preferences.widgetBackgroundOverwrite
    ) {
        listOf(
            clockWidget?.cornerRadiusDp,
            clockWidget?.backgroundEnabled,
            clockWidget?.backgroundColorHex,
            clockWidget?.backgroundOpacity,
            clockWidget?.backgroundBlurDp,
            clockWidget?.showBorder,
            clockWidget?.borderColorHex,
            clockWidget?.borderWidthDp,
            clockWidget?.clockUse24Hour,
            clockWidget?.clockShowSeconds,
            clockWidget?.fontPreset,
            clockWidget?.textSizeScale,
            clockWidget?.textBold,
            clockWidget?.textShadowEnabled,
            clockWidget?.textColorHex,
            preferences.clockBackgroundEnabled,
            preferences.clockBackgroundColorHex,
            preferences.clockBackgroundOpacity,
            preferences.clockBackgroundBlurDp,
            preferences.widgetCornerRadiusDp,
            preferences.widgetShowBorder,
            preferences.widgetBorderColorHex,
            preferences.widgetBorderWidthDp,
            preferences.widgetBackgroundOverwrite
        )
    }
    var prevClockSnapshot by remember { mutableStateOf(clockSnapshot) }

    val folderSnapshot = remember(
        preferences.drawerFolderColorHex,
        preferences.drawerFolderSizeScale,
        preferences.drawerFolderCornerRadiusDp,
        preferences.drawerFolderBackgroundEnabled,
        preferences.drawerFolderBackgroundOpacity,
        preferences.drawerFolderBackgroundBlurDp,
        preferences.drawerFolderShowBorder,
        preferences.drawerFolderBorderColorHex,
        preferences.drawerFolderBorderWidthDp,
        preferences.drawerFolderBackgroundOverwrite,
        preferences.homeFolderOpenStyle,
        preferences.windowFolderWidthPercent,
        preferences.windowFolderHeightPercent,
        preferences.fullscreenFolderWidthPercent,
        preferences.fullscreenFolderHeightPercent,
        preferences.fullscreenFolderBackgroundEnabled,
        preferences.fullscreenFolderUseWallpaper,
        preferences.fullscreenFolderColorHex,
        preferences.fullscreenFolderBackgroundOpacity,
        preferences.fullscreenFolderBackgroundBlurDp,
        preferences.fullscreenFolderCornerRadiusDp,
        preferences.fullscreenFolderShowBorder,
        preferences.fullscreenFolderBorderColorHex,
        preferences.fullscreenFolderBorderWidthDp
    ) {
        listOf(
            preferences.drawerFolderColorHex,
            preferences.drawerFolderSizeScale,
            preferences.drawerFolderCornerRadiusDp,
            preferences.drawerFolderBackgroundEnabled,
            preferences.drawerFolderBackgroundOpacity,
            preferences.drawerFolderBackgroundBlurDp,
            preferences.drawerFolderShowBorder,
            preferences.drawerFolderBorderColorHex,
            preferences.drawerFolderBorderWidthDp,
            preferences.drawerFolderBackgroundOverwrite,
            preferences.homeFolderOpenStyle,
            preferences.windowFolderWidthPercent,
            preferences.windowFolderHeightPercent,
            preferences.fullscreenFolderWidthPercent,
            preferences.fullscreenFolderHeightPercent,
            preferences.fullscreenFolderBackgroundEnabled,
            preferences.fullscreenFolderUseWallpaper,
            preferences.fullscreenFolderColorHex,
            preferences.fullscreenFolderBackgroundOpacity,
            preferences.fullscreenFolderBackgroundBlurDp,
            preferences.fullscreenFolderCornerRadiusDp,
            preferences.fullscreenFolderShowBorder,
            preferences.fullscreenFolderBorderColorHex,
            preferences.fullscreenFolderBorderWidthDp
        )
    }
    var prevFolderSnapshot by remember { mutableStateOf(folderSnapshot) }

    LaunchedEffect(dockSnapshot, iconsSnapshot, searchSnapshot, clockSnapshot, folderSnapshot) {
        val changed = mutableListOf<HomePreviewElement>()
        if (dockSnapshot != prevDockSnapshot) {
            prevDockSnapshot = dockSnapshot
            if (HomePreviewElement.DOCK in availableElements) changed.add(HomePreviewElement.DOCK)
        }
        if (iconsSnapshot != prevIconsSnapshot) {
            prevIconsSnapshot = iconsSnapshot
            changed.add(HomePreviewElement.ICONS)
        }
        if (searchSnapshot != prevSearchSnapshot) {
            prevSearchSnapshot = searchSnapshot
            if (HomePreviewElement.SEARCH in availableElements) changed.add(HomePreviewElement.SEARCH)
        }
        if (clockSnapshot != prevClockSnapshot) {
            prevClockSnapshot = clockSnapshot
            if (HomePreviewElement.CLOCK in availableElements) changed.add(HomePreviewElement.CLOCK)
        }
        if (folderSnapshot != prevFolderSnapshot) {
            prevFolderSnapshot = folderSnapshot
            if (HomePreviewElement.FOLDER in availableElements) changed.add(HomePreviewElement.FOLDER)
        }
        if (changed.size == 1) {
            selectedElement = changed.first()
        } else {
            val sectionTarget = homeElementForSection(activeSectionKey)
            if (sectionTarget != null && sectionTarget in changed && sectionTarget in availableElements) {
                selectedElement = sectionTarget
            }
        }
    }

    val activeElement = if (selectedElement in availableElements) selectedElement else availableElements.first()
    val previewMinHeight = 168.dp

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        PreviewElementSelectorRow(
            elements = availableElements,
            selected = activeElement,
            labelOf = { it.label },
            tagOf = { "home_preview_tab_${it.name.lowercase()}" },
            rowTag = "home_preview_element_selector",
            onSelect = { selectedElement = it }
        )

        Surface(
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = previewMinHeight)
                .clip(RoundedCornerShape(24.dp))
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(24.dp)
                )
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = previewMinHeight)
            ) {
                Box(modifier = Modifier.matchParentSize()) {
                    WallpaperBackground(
                        style = preferences.wallpaperStyle,
                        customWallpaperUri = preferences.customWallpaperUri,
                        isPreview = true
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = previewMinHeight)
                        .padding(horizontal = 12.dp, vertical = 16.dp)
                ) {
                    when (activeElement) {
                        HomePreviewElement.DOCK -> {
                            TrueScaleDockPreview(
                                preferences = preferences,
                                dockApps = dockApps,
                                externalIconMap = externalIconMap,
                                backdropTag = "home_preview_dock_backdrop",
                                iconTagPrefix = "preview_dock_icon",
                                rowTag = "preview_dock_row",
                                showBadges = true
                            )
                        }

                        HomePreviewElement.ICONS -> {
                            TrueScaleHomeIconsPreview(
                                preferences = preferences,
                                homeApps = homeApps,
                                externalIconMap = externalIconMap,
                                rowTag = "preview_home_icons_row",
                                iconTagPrefix = "preview_home_icon"
                            )
                        }

                        HomePreviewElement.SEARCH -> {
                            val positionTag = when (preferences.searchBarPosition) {
                                SearchBarPosition.TOP -> "preview_search_bar_top"
                                SearchBarPosition.ABOVE_DOCK -> "preview_search_bar_above_dock"
                                SearchBarPosition.UNDER_DOCK -> "preview_search_bar_under_dock"
                            }
                            TrueScaleSearchBarPreview(
                                preferences = preferences,
                                positionTag = positionTag,
                                containerTag = "preview_search_bar"
                            )
                        }

                        HomePreviewElement.CLOCK -> {
                            TrueScaleClockWidgetPreview(
                                preferences = preferences,
                                clockWidget = clockWidget,
                                containerTag = "preview_clock_widget"
                            )
                        }

                        HomePreviewElement.FOLDER -> {
                            TrueScaleHomeFolderPreview(
                                preferences = preferences,
                                homeApps = homeApps,
                                externalIconMap = externalIconMap,
                                containerTag = "preview_home_folder"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AppDrawerPreviewCard(
    preferences: LauncherPreferences,
    drawerApps: List<LauncherAppInfo>,
    externalIconMap: Map<String, Drawable>,
    showCategoryFolderBgPreview: Boolean = false,
    previewCategoryFoldersOverride: Boolean = false
) {
    // True-to-scale viewport showing the exact sizes, columns, folders, and typography of AppDrawerScreen
    val previewHeight = 284.dp
    val isGridMode = preferences.drawerLayoutMode == DrawerLayoutMode.CLEAN_GRID
    val cols = if (preferences.drawerGridColumns in 2..8) preferences.drawerGridColumns else 4
    val previewPad = preferences.drawerPaddingDp.coerceIn(0, 32).dp
    val contentTint = drawerContentColor(preferences)
    val gridLabelStyle = drawerLabelTextStyle(preferences)
    val listLabelStyle = drawerLabelTextStyle(
        preferences = preferences,
        scaleFactor = 1.2f,
        textAlign = TextAlign.Start
    )

    val searchPill = @Composable {
        val searchShape = RoundedCornerShape(preferences.drawerSearchBarCornerRadiusDp.coerceIn(0, 36).dp)
        val searchTint = drawerSearchBarContentColor(preferences)
        FrostedDrawerSearchBarContainer(
            preferences = preferences,
            shape = searchShape,
            isPreview = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isGridMode) 8.dp else 0.dp)
                .height(46.dp)
                .testTag(
                    if (preferences.drawerSearchAtBottom) {
                        "preview_drawer_search_bottom"
                    } else {
                        "preview_drawer_search_top"
                    }
                )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = searchTint.copy(alpha = 0.85f),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Search apps…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = searchTint.copy(alpha = 0.68f),
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = null,
                    tint = searchTint.copy(alpha = 0.85f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        tonalElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(previewHeight)
            .clip(RoundedCornerShape(24.dp))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(24.dp)
            )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            WallpaperBackground(
                style = preferences.wallpaperStyle,
                customWallpaperUri = preferences.customWallpaperUri,
                isPreview = true
            )
            val catUseWallpaperPreview = preferences.drawerCategoryBgUseWallpaper
            val catEnabledPreview = preferences.drawerCategoryBgEnabled
            val catOpacityPreview = preferences.drawerCategoryBgOpacity.coerceIn(0f, 1f)
            val catBlurPreview = preferences.drawerCategoryBgBlurDp.coerceIn(0f, 24f)
            val isCategoryClearPreview = !catUseWallpaperPreview && (!catEnabledPreview || catOpacityPreview <= 0.01f)
            val isCategorySolidPreview = !catUseWallpaperPreview && catEnabledPreview && catOpacityPreview > 0.01f && catBlurPreview <= 0.5f
            val hideDrawerBgBehindFolderPreview = showCategoryFolderBgPreview && (isCategorySolidPreview || isCategoryClearPreview)
            val effectiveDrawerBgPrefs = if (hideDrawerBgBehindFolderPreview) {
                preferences.copy(drawerBackgroundEnabled = false)
            } else {
                preferences
            }
            FrostedDrawerContainer(
                preferences = effectiveDrawerBgPrefs,
                shape = RoundedCornerShape(24.dp),
                isPreview = true,
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = previewPad.coerceAtLeast(if (isGridMode) 4.dp else 10.dp),
                            vertical = previewPad.coerceIn(2.dp, 14.dp)
                        )
                        .graphicsLayer { alpha = if (showCategoryFolderBgPreview) 0f else 1f },
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .width(34.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(contentTint.copy(alpha = 0.28f))
                    )

                    if (!preferences.drawerSearchAtBottom) {
                        searchPill()
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        val effectivePreviewMode = if (previewCategoryFoldersOverride) {
                            DrawerLayoutMode.CATEGORY_FOLDERS
                        } else {
                            preferences.drawerLayoutMode
                        }
                        when (effectivePreviewMode) {
                            DrawerLayoutMode.MINIMAL_LIST -> {
                                val actualListIconDp = preferences.drawerIconSizeDp.coerceIn(36, 84).dp
                                val rowVertPad = if (actualListIconDp > 60.dp) 4.dp else 7.dp
                                BoxWithConstraints(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("preview_drawer_list")
                                ) {
                                    val rowHeightEst = (actualListIconDp + rowVertPad * 2 + 2.dp).coerceAtLeast(48.dp)
                                    val rowsToShow = (maxHeight / rowHeightEst).toInt().coerceIn(1, 4)
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        ) {
                                            drawerApps.take(rowsToShow).forEachIndexed { idx, app ->
                                                val override = preferences.appOverrides[app.key.serialized()]
                                                val displayLabel = override?.customLabel ?: app.label
                                                val ext = externalIconMap.resolveExternalIcon(app)
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 10.dp, vertical = rowVertPad)
                                                ) {
                                                    ThemedAppIcon(
                                                        app = app,
                                                        iconPackStyle = preferences.iconPackStyle,
                                                        size = actualListIconDp,
                                                        override = override,
                                                        externalDrawable = ext,
                                                        showNotificationDot = preferences.notificationDotsEnabled && idx == 0,
                                                        notificationCount = if (preferences.notificationDotsEnabled && idx == 0) 3 else 0,
                                                        badgeStyle = preferences.notificationBadgeStyle,
                                                        badgeColorHex = preferences.notificationBadgeColorHex,
                                                        modifier = if (idx == 0) Modifier.testTag("preview_drawer_icon_0") else Modifier
                                                    )
                                                    if (preferences.showAppLabelsDrawer && !preferences.themeHideText) {
                                                        Spacer(modifier = Modifier.width(16.dp))
                                                        AppLabelText(
                                                            text = displayLabel,
                                                            style = listLabelStyle,
                                                            highContrast = preferences.effectiveDrawerLabelHighContrast,
                                                            textAlign = TextAlign.Start
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.SpaceEvenly,
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .padding(vertical = 4.dp, horizontal = 2.dp)
                                                .width(26.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.45f))
                                                .testTag("preview_drawer_vertical_rail")
                                        ) {
                                            listOf("A", "C", "G", "M", "P", "S").forEach { letter ->
                                                Text(
                                                    text = letter,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            DrawerLayoutMode.CATEGORY_FOLDERS -> {
                                val previewCols = if (preferences.drawerGridColumns in 2..8) {
                                    preferences.drawerGridColumns.coerceIn(2, 4)
                                } else {
                                    2
                                }
                                val folders = remember(
                                    drawerApps,
                                    preferences.drawerFolders,
                                    preferences.drawerFoldersCustomized,
                                    preferences.drawerRecentCategoryHidden,
                                    previewCols
                                ) {
                                    resolveEffectiveDrawerFolders(
                                        apps = drawerApps,
                                        preferences = preferences
                                    ).first.take(previewCols)
                                }
                                val folderScale = preferences.drawerFolderSizeScale.coerceIn(
                                    com.example.model.MIN_DRAWER_FOLDER_SIZE_SCALE,
                                    com.example.model.MAX_DRAWER_FOLDER_SIZE_SCALE
                                )
                                val roundnessPercent = preferences.drawerFolderCornerRadiusDp.coerceIn(6, 50)
                                val folderShape = RoundedCornerShape(percent = roundnessPercent)
                                val normalizedFolderScale = (
                                    (folderScale - com.example.model.MIN_DRAWER_FOLDER_SIZE_SCALE) /
                                        (com.example.model.MAX_DRAWER_FOLDER_SIZE_SCALE - com.example.model.MIN_DRAWER_FOLDER_SIZE_SCALE)
                                    ).coerceIn(0f, 1f)
                                val folderWidthFraction = 0.65f + (1.00f - 0.65f) * normalizedFolderScale
                                val gridSpacing = when {
                                    previewCols >= 4 -> 8.dp
                                    folderScale > 1.0f -> (12f - (folderScale - 1.0f) * 40f).coerceIn(8f, 12f).dp
                                    else -> 12.dp
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 2.dp)
                                        .testTag("preview_drawer_folders"),
                                    horizontalArrangement = Arrangement.spacedBy(gridSpacing),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    folders.forEachIndexed { folderIdx, folder ->
                                        val effectiveColor = folder.colorHex ?: preferences.drawerFolderColorHex
                                        val bgOpacity = preferences.drawerFolderBackgroundOpacity.coerceIn(0f, 1f)
                                        val bgBlurDp = preferences.drawerFolderBackgroundBlurDp.coerceIn(0f, 24f)
                                        val folderBorder = when {
                                            preferences.drawerFolderBorderColorHex != null -> Color(preferences.drawerFolderBorderColorHex)
                                            !preferences.drawerFolderBackgroundEnabled && effectiveColor != null -> Color(effectiveColor)
                                            !preferences.drawerFolderBackgroundEnabled -> contentTint.copy(alpha = 0.80f)
                                            effectiveColor != null -> Color(effectiveColor).copy(alpha = 0.55f)
                                            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                        }

                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            FrostedFolderContainer(
                                                preferences = preferences,
                                                colorHex = effectiveColor,
                                                backgroundEnabled = preferences.drawerFolderBackgroundEnabled,
                                                opacity = bgOpacity,
                                                blurDp = bgBlurDp,
                                                shape = folderShape,
                                                showBorder = preferences.drawerFolderShowBorder,
                                                borderColor = folderBorder,
                                                borderWidth = preferences.drawerFolderBorderWidthDp.coerceIn(0.5f, 5f).dp,
                                                isPreview = true,
                                                modifier = Modifier
                                                    .fillMaxWidth(folderWidthFraction)
                                                    .aspectRatio(1f)
                                                    .then(if (folderIdx == 0) Modifier.testTag("preview_drawer_folder_bg_0") else Modifier)
                                            ) {
                                                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                                    val availableSide = minOf(maxWidth, maxHeight)
                                                    val metrics = resolveDrawerFolderMetrics(
                                                        availableSide = availableSide,
                                                        folderScale = folderScale,
                                                        roundnessPercent = roundnessPercent,
                                                        drawerIconSizeDp = preferences.drawerIconSizeDp,
                                                        bezelPaddingDp = preferences.drawerFolderPaddingDp
                                                    )
                                                    val miniIconSize = metrics.miniIconSize
                                                    Column(
                                                        verticalArrangement = Arrangement.spacedBy(
                                                            metrics.iconSpacing,
                                                            Alignment.CenterVertically
                                                        ),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .padding(metrics.innerPadding)
                                                    ) {
                                                        val miniApps = folder.apps.take(4)
                                                        for (r in 0..1) {
                                                            Row(
                                                                horizontalArrangement = Arrangement.spacedBy(
                                                                    metrics.iconSpacing,
                                                                    Alignment.CenterHorizontally
                                                                ),
                                                                modifier = Modifier.fillMaxWidth()
                                                            ) {
                                                                for (c in 0..1) {
                                                                    val slotNum = r * 2 + c
                                                                    val app = miniApps.getOrNull(slotNum)
                                                                    Box(
                                                                        modifier = Modifier.size(miniIconSize),
                                                                        contentAlignment = Alignment.Center
                                                                    ) {
                                                                        if (app != null) {
                                                                            val ext = externalIconMap.resolveExternalIcon(app)
                                                                            ThemedAppIcon(
                                                                                app = app,
                                                                                iconPackStyle = preferences.iconPackStyle,
                                                                                size = miniIconSize,
                                                                                override = preferences.appOverrides[app.key.serialized()],
                                                                                externalDrawable = ext,
                                                                                modifier = if (folderIdx == 0 && slotNum == 0) {
                                                                                    Modifier.testTag("preview_drawer_icon_0")
                                                                                } else {
                                                                                    Modifier
                                                                                }
                                                                            )
                                                                        } else {
                                                                            Spacer(modifier = Modifier.size(miniIconSize))
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            if (preferences.showAppLabelsDrawer && !preferences.themeHideText) {
                                                Spacer(modifier = Modifier.height(6.dp))
                                                AppLabelText(
                                                    text = "${folder.name} (${folder.apps.size})",
                                                    style = gridLabelStyle,
                                                    highContrast = preferences.effectiveDrawerLabelHighContrast,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                    if (folders.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }

                            DrawerLayoutMode.CLEAN_GRID -> {
                                BoxWithConstraints(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("preview_drawer_grid")
                                ) {
                                    val cellWidthEst = ((maxWidth - 8.dp) / cols).coerceAtLeast(40.dp)
                                    val labelExtra = if (preferences.showAppLabelsDrawer && !preferences.themeHideText) (preferences.effectiveDrawerLabelSizeSp * 2 + 6) else 8
                                    val maxFitIconDp = (cellWidthEst.value - 8f).toInt().coerceIn(28, 84)
                                    val gridIconDp = preferences.drawerIconSizeDp.coerceIn(28, maxFitIconDp)
                                    val minCellHeight = (gridIconDp + labelExtra + 12).dp
                                    val rowsToShow = (maxHeight / minCellHeight).toInt().coerceIn(1, 3)
                                    val sortedPreviewApps = remember(drawerApps, preferences.appOverrides) {
                                        drawerApps.sortedBy { app ->
                                            (preferences.appOverrides[app.key.serialized()]?.customLabel ?: app.label).lowercase()
                                        }
                                    }
                                    val rows = sortedPreviewApps.take(cols * rowsToShow).chunked(cols)
                                    Column(
                                        verticalArrangement = Arrangement.SpaceEvenly,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        rows.forEachIndexed { rowIdx, rowApps ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                rowApps.forEachIndexed { colIdx, app ->
                                                    val override = preferences.appOverrides[app.key.serialized()]
                                                    val displayLabel = override?.customLabel ?: app.label
                                                    val ext = externalIconMap.resolveExternalIcon(app)
                                                    Column(
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.Center,
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .padding(vertical = 4.dp, horizontal = 2.dp)
                                                    ) {
                                                        ThemedAppIcon(
                                                            app = app,
                                                            iconPackStyle = preferences.iconPackStyle,
                                                            size = gridIconDp.dp,
                                                            override = override,
                                                            externalDrawable = ext,
                                                            showNotificationDot = preferences.notificationDotsEnabled && rowIdx == 0 && colIdx == 0,
                                                            notificationCount = if (preferences.notificationDotsEnabled && rowIdx == 0 && colIdx == 0) 3 else 0,
                                                            badgeStyle = preferences.notificationBadgeStyle,
                                                            badgeColorHex = preferences.notificationBadgeColorHex,
                                                            modifier = if (rowIdx == 0 && colIdx == 0) {
                                                                Modifier.testTag("preview_drawer_icon_0")
                                                            } else {
                                                                Modifier
                                                            }
                                                        )
                                                        if (preferences.showAppLabelsDrawer && !preferences.themeHideText) {
                                                            Spacer(modifier = Modifier.height(6.dp))
                                                            AppLabelText(
                                                                text = displayLabel,
                                                                style = gridLabelStyle,
                                                                highContrast = preferences.effectiveDrawerLabelHighContrast,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }
                                                repeat(cols - rowApps.size) {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (preferences.drawerLayoutMode == DrawerLayoutMode.CLEAN_GRID &&
                        preferences.drawerScrollDirection == DrawerScrollDirection.HORIZONTAL
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.testTag("preview_drawer_horizontal_dots")
                        ) {
                            repeat(3) { idx ->
                                Box(
                                    modifier = Modifier
                                        .size(width = if (idx == 0) 18.dp else 6.dp, height = 6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (idx == 0) {
                                                contentTint.copy(alpha = 0.92f)
                                            } else {
                                                contentTint.copy(alpha = 0.35f)
                                            }
                                        )
                                )
                            }
                        }
                    }

                    if (preferences.drawerSearchAtBottom) {
                        searchPill()
                    }
                }
            }

            if (showCategoryFolderBgPreview) {
                val useWallpaper = preferences.drawerCategoryBgUseWallpaper
                val bgEnabled = preferences.drawerCategoryBgEnabled
                val categoryOpacity = preferences.drawerCategoryBgOpacity.coerceIn(0f, 1f)
                val categoryBlurDp = preferences.drawerCategoryBgBlurDp.coerceIn(0f, 24f)
                val categoryColorHex = preferences.drawerCategoryBgColorHex
                val hasCustomCategoryWallpaper = !preferences.drawerCategoryBgCustomWallpaperUri.isNullOrBlank()
                val effectiveCategoryWallpaperStyle = if (hasCustomCategoryWallpaper) {
                    com.example.model.WallpaperStyle.CUSTOM_PHOTO
                } else {
                    preferences.wallpaperStyle
                }
                val effectiveCategoryWallpaperUri = if (hasCustomCategoryWallpaper) {
                    preferences.drawerCategoryBgCustomWallpaperUri
                } else {
                    preferences.customWallpaperUri
                }
                val baseOverlayColor = categoryColorHex?.let { Color(it) } ?: MaterialTheme.colorScheme.surface
                val wallpaperIsLight = com.example.ui.components.rememberAdaptiveWallpaperIsLight(
                    style = effectiveCategoryWallpaperStyle,
                    customWallpaperUri = effectiveCategoryWallpaperUri
                )
                val isCategoryClear = !useWallpaper && (!bgEnabled || categoryOpacity <= 0.01f)
                val isCategorySolid = !useWallpaper && bgEnabled && categoryOpacity > 0.01f && categoryBlurDp <= 0.5f
                val underlyingIsDark = if (isCategoryClear || isCategorySolid) {
                    !wallpaperIsLight
                } else {
                    contentTint.luminance() > 0.5f
                }
                val overlayContentColor = if (useWallpaper) {
                    val tintAlpha = if (categoryColorHex != null) (categoryOpacity * 0.45f).coerceIn(0f, 0.72f) else 0f
                    val wpLum = if (wallpaperIsLight) 0.88f else 0.10f
                    val blended = baseOverlayColor.luminance() * tintAlpha + wpLum * (1f - tintAlpha)
                    if (blended < 0.48f) Color.White else Color(0xFF1A1C19)
                } else {
                    val effectiveAlpha = if (bgEnabled) categoryOpacity else 0f
                    val blendedLuminance = baseOverlayColor.luminance() * effectiveAlpha +
                        (if (underlyingIsDark) 0.08f else 0.88f) * (1f - effectiveAlpha)
                    if (blendedLuminance < 0.48f) Color.White else Color(0xFF1A1C19)
                }
                val sampleFolder = remember(
                    drawerApps,
                    preferences.drawerFolders,
                    preferences.drawerFoldersCustomized,
                    preferences.drawerRecentCategoryHidden
                ) {
                    resolveEffectiveDrawerFolders(
                        apps = drawerApps,
                        preferences = preferences
                    ).first.firstOrNull()
                }
                val folderTitle = sampleFolder?.name ?: "Essentials"
                val folderApps = (sampleFolder?.apps?.takeIf { it.isNotEmpty() } ?: drawerApps).take(8)
                val folderLabelStyle = drawerLabelTextStyle(
                    preferences = preferences,
                    colorOverride = overlayContentColor
                )
                val bgModeBadge = when {
                    useWallpaper -> "Custom Wallpaper"
                    !bgEnabled || categoryOpacity <= 0.01f -> "Clear"
                    categoryBlurDp > 0.5f -> "Frosted"
                    else -> "Solid"
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("drawer_preview_open_folder")
                ) {
                    if (useWallpaper) {
                        WallpaperBackground(
                            style = effectiveCategoryWallpaperStyle,
                            customWallpaperUri = effectiveCategoryWallpaperUri,
                            blurDp = categoryBlurDp,
                            isPreview = true,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (categoryColorHex != null && categoryOpacity > 0.01f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        baseOverlayColor.copy(
                                            alpha = (categoryOpacity * 0.45f).coerceIn(0f, 0.72f)
                                        )
                                    )
                            )
                        }
                    } else {
                        FrostedFolderContainer(
                            preferences = preferences,
                            colorHex = categoryColorHex,
                            backgroundEnabled = bgEnabled,
                            opacity = categoryOpacity,
                            blurDp = categoryBlurDp,
                            shape = RoundedCornerShape(24.dp),
                            showBorder = false,
                            isPreview = true,
                            modifier = Modifier.fillMaxSize()
                        ) {}
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 14.dp, end = 14.dp, top = 44.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = folderTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = overlayContentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = overlayContentColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = bgModeBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = overlayContentColor,
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                        .testTag("drawer_preview_folder_bg_badge")
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = null,
                                tint = overlayContentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        HorizontalDivider(color = overlayContentColor.copy(alpha = 0.18f))

                        val openCols = 4
                        val previewRows = folderApps.chunked(openCols).take(2)
                        val iconSize = preferences.drawerIconSizeDp.coerceIn(36, 54).dp
                        Column(
                            verticalArrangement = Arrangement.SpaceEvenly,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            previewRows.forEach { rowApps ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    rowApps.forEach { app ->
                                        val override = preferences.appOverrides[app.key.serialized()]
                                        val displayLabel = override?.customLabel ?: app.label
                                        val ext = externalIconMap.resolveExternalIcon(app)
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            ThemedAppIcon(
                                                app = app,
                                                iconPackStyle = preferences.iconPackStyle,
                                                size = iconSize,
                                                override = override,
                                                externalDrawable = ext
                                            )
                                            if (preferences.showAppLabelsDrawer && !preferences.themeHideText) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                AppLabelText(
                                                    text = displayLabel,
                                                    style = folderLabelStyle,
                                                    highContrast = preferences.effectiveDrawerLabelHighContrast,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                    repeat(openCols - rowApps.size) {
                                        Spacer(modifier = Modifier.weight(1f))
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
