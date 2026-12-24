package com.example.ui.screens

import android.graphics.drawable.Drawable
import androidx.compose.animation.Crossfade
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
import androidx.compose.ui.unit.Dp
import kotlin.math.roundToInt
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.model.LauncherAppInfo
import com.example.model.LauncherPreferences
import com.example.model.SearchBarMode
import com.example.model.SearchBarPosition
import com.example.model.SearchBarStyle
import com.example.model.ThemeMode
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

@Composable
internal fun AppearanceLivePreviewCard(
    preferences: LauncherPreferences,
    dockApps: List<LauncherAppInfo> = emptyList(),
    externalIconMap: Map<String, Drawable> = emptyMap()
) {
    val themeModeIcon = when (preferences.themeMode) {
        ThemeMode.LIGHT -> Icons.Outlined.LightMode
        ThemeMode.DARK -> Icons.Outlined.DarkMode
        ThemeMode.SYSTEM -> Icons.Outlined.SettingsBrightness
    }
    val sampleTextStyle = themePreviewTextStyle(preferences, scaleFactor = 1.0f)
    val pageDotsColor = when {
        preferences.dynamicColorEnabled && (preferences.navAndPageDotsAutoInvert || preferences.navAndPageDotsColorHex == null) ->
            MaterialTheme.colorScheme.primary
        preferences.navAndPageDotsAutoInvert || preferences.navAndPageDotsColorHex == null ->
            MaterialTheme.colorScheme.onBackground
        else -> Color(preferences.navAndPageDotsColorHex)
    }
    val previewHeight = when {
        preferences.persistentSearchBarEnabled && preferences.showDock -> 244.dp
        preferences.persistentSearchBarEnabled || preferences.showDock -> 212.dp
        else -> 176.dp
    }

    val appearancePreviewSearchBar: @Composable (String) -> Unit = { positionTag ->
        val contentTint = searchBarContentColor(preferences)
        val style = preferences.searchBarStyle
        val rawRadius = (
            if (preferences.searchBarMatchDock) preferences.dockCornerRadiusDp else preferences.searchBarCornerRadiusDp
        ).coerceIn(0, 36)
        val effectiveShape = when (style) {
            SearchBarStyle.CIRCLE_BUTTON -> CircleShape
            SearchBarStyle.SQUIRCLE_BUTTON -> RoundedCornerShape(rawRadius.coerceIn(6, 12).dp)
            SearchBarStyle.MINI_PILL -> RoundedCornerShape(50)
            SearchBarStyle.COMPACT_BAR, SearchBarStyle.FULL_BAR -> RoundedCornerShape(rawRadius.dp)
        }
        val showLabel = preferences.showSearchBarLabels && !preferences.themeHideText
        val promptText = when {
            style == SearchBarStyle.MINI_PILL -> "Search"
            preferences.searchBarMode == SearchBarMode.GOOGLE_SEARCH -> "Search Google"
            else -> "Search apps & web"
        }
        val accentTint = preferences.searchBarAppIconColorHex?.let { Color(it) } ?: contentTint
        val previewBarHeight: Dp? = null
        val previewWidthFrac: Float? = null
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(positionTag)
        ) {
            when (style) {
                SearchBarStyle.CIRCLE_BUTTON, SearchBarStyle.SQUIRCLE_BUTTON -> {
                    val h = previewBarHeight ?: 28.dp
                    val sizeMod = if (previewWidthFrac != null) {
                        Modifier.fillMaxWidth(previewWidthFrac).height(h)
                    } else {
                        Modifier.size(h)
                    }
                    FrostedSearchBarContainer(
                        preferences = preferences,
                        shape = effectiveShape,
                        isPreview = true,
                        modifier = sizeMod.testTag("appearance_preview_search_bar")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            if (preferences.searchBarMode == SearchBarMode.GOOGLE_SEARCH) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_google_g_logo),
                                    contentDescription = "Google",
                                    colorFilter = if (preferences.searchBarGoogleIconMonochrome) ColorFilter.tint(contentTint) else null,
                                    modifier = Modifier.size(13.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = null,
                                    tint = accentTint,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
                SearchBarStyle.MINI_PILL -> {
                    val widthMod = if (previewWidthFrac != null) {
                        Modifier.fillMaxWidth(previewWidthFrac)
                    } else {
                        Modifier.wrapContentWidth()
                    }
                    FrostedSearchBarContainer(
                        preferences = preferences,
                        shape = effectiveShape,
                        isPreview = true,
                        modifier = widthMod
                            .height(previewBarHeight ?: 26.dp)
                            .testTag("appearance_preview_search_bar")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (preferences.searchBarMode == SearchBarMode.GOOGLE_SEARCH) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_google_g_logo),
                                    contentDescription = "Google",
                                    colorFilter = if (preferences.searchBarGoogleIconMonochrome) ColorFilter.tint(contentTint) else null,
                                    modifier = Modifier.size(11.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = null,
                                    tint = accentTint,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                            if (showLabel) {
                                Text(
                                    text = promptText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = widgetFontFamily(preferences.effectiveHomeLabelFontPreset),
                                        fontWeight = if (preferences.effectiveHomeLabelBold) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = preferences.effectiveHomeLabelColorHex?.let { Color(it) } ?: accentTint,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                SearchBarStyle.COMPACT_BAR, SearchBarStyle.FULL_BAR -> {
                    val isCompact = style == SearchBarStyle.COMPACT_BAR
                    FrostedSearchBarContainer(
                        preferences = preferences,
                        shape = effectiveShape,
                        isPreview = true,
                        modifier = Modifier
                            .fillMaxWidth(previewWidthFrac ?: if (isCompact) 0.68f else 1f)
                            .height(previewBarHeight ?: if (isCompact) 26.dp else 28.dp)
                            .testTag("appearance_preview_search_bar")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (preferences.searchBarMode == SearchBarMode.GOOGLE_SEARCH) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_google_g_logo),
                                        contentDescription = "Google",
                                        colorFilter = if (preferences.searchBarGoogleIconMonochrome) {
                                            ColorFilter.tint(contentTint)
                                        } else {
                                            null
                                        },
                                        modifier = Modifier.size(12.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = null,
                                        tint = accentTint,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                if (showLabel) {
                                    val searchPromptFamily = widgetFontFamily(preferences.effectiveHomeLabelFontPreset)
                                    val searchPromptWeight = if (preferences.effectiveHomeLabelBold) FontWeight.Bold else FontWeight.Normal
                                    val searchPromptShadow = if (preferences.effectiveHomeLabelShadowEnabled) {
                                        Shadow(color = Color.Black.copy(alpha = 0.55f), offset = Offset(0f, 1.5f), blurRadius = 3f)
                                    } else {
                                        null
                                    }
                                    val searchPromptColor = preferences.effectiveHomeLabelColorHex?.let { Color(it) } ?: accentTint
                                    Text(
                                        text = promptText,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = searchPromptFamily,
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
                                contentDescription = null,
                                tint = accentTint,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = previewHeight)
            .clip(RoundedCornerShape(22.dp))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(22.dp)
            )
            .testTag("appearance_live_preview_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = previewHeight)
        ) {
            Box(modifier = Modifier.matchParentSize()) {
                WallpaperBackground(
                    style = preferences.wallpaperStyle,
                    customWallpaperUri = preferences.customWallpaperUri,
                    isPreview = true
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = previewHeight)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                // Top: Theme summary bar + optional TOP Persistent Search Bar
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("appearance_preview_theme_bar")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = themeModeIcon,
                                    contentDescription = preferences.themeMode.displayName,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = preferences.themeMode.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                        Text(
                                            text = if (preferences.dynamicColorEnabled) "Dynamic" else preferences.accentPalette.displayName,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ) {
                                    Text(
                                        text = preferences.wallpaperStyle.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (preferences.persistentSearchBarEnabled &&
                        preferences.searchBarPosition == SearchBarPosition.TOP
                    ) {
                        appearancePreviewSearchBar("appearance_preview_search_bar_top")
                    }
                }

                // Middle: Live Text & Font sample over wallpaper
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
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

                // Bottom: Page Dots + Dynamic Persistent Search Bar & Dock
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (preferences.showDrawerArrow) {
                        Icon(
                            imageVector = Icons.Outlined.KeyboardArrowUp,
                            contentDescription = null,
                            tint = pageDotsColor.copy(alpha = 0.88f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.testTag("appearance_preview_page_dots")
                    ) {
                        Box(
                            modifier = Modifier
                                .width(18.dp)
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(pageDotsColor.copy(alpha = 0.96f))
                        )
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(pageDotsColor.copy(alpha = 0.45f))
                        )
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(pageDotsColor.copy(alpha = 0.45f))
                        )
                    }

                    if (preferences.persistentSearchBarEnabled &&
                        preferences.searchBarPosition == SearchBarPosition.ABOVE_DOCK
                    ) {
                        appearancePreviewSearchBar("appearance_preview_search_bar_above_dock")
                    }

                    if (preferences.showDock) {
                        val previewDockCols = preferences.dockColumns.coerceIn(3, 12)
                        val visibleDockApps = dockApps.take(previewDockCols)
                        val widthFraction = if (preferences.dockWidthPercent > 0) {
                            (preferences.dockWidthPercent / 100f).coerceIn(0.4f, 1f)
                        } else {
                            1f
                        }
                        val previewDockWidthMod = if (preferences.dockWidthPercent > 0) {
                            Modifier.fillMaxWidth(widthFraction)
                        } else {
                            Modifier.wrapContentWidth()
                        }
                        val previewDockHeightMod = if (preferences.dockHeightDp > 0) {
                            Modifier.heightIn(min = (preferences.dockHeightDp * 0.48f).coerceIn(30f, 90f).dp)
                        } else {
                            Modifier
                        }
                        val previewShelfLift = if (preferences.dockStyle == DockStyle.SHELF_3D) 8.dp else 0.dp
                        BoxWithConstraints(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val hPad = if (previewDockCols >= 8) 5.dp else 10.dp
                            val spacing = if (previewDockCols >= 9) 2.dp else if (previewDockCols >= 7) 4.dp else 8.dp
                            val availDockWidth = (maxWidth * widthFraction - hPad * 2 - spacing * (previewDockCols - 1).coerceAtLeast(0))
                                .coerceAtLeast(14.dp * previewDockCols)
                            val slotMaxWidth = (availDockWidth / previewDockCols).coerceAtLeast(14.dp)
                            val desiredDockIconDp = 18f + ((preferences.dockIconSizeDp.coerceIn(36, 84) - 36f) / 48f) * 24f
                            val dockPreviewIconSize = desiredDockIconDp.dp.coerceAtMost((slotMaxWidth - 2.dp).coerceAtLeast(14.dp))
                            FrostedDockContainer(
                                preferences = preferences,
                                shape = effectiveDockShape(preferences),
                                isPreview = true,
                                modifier = previewDockWidthMod
                                    .then(previewDockHeightMod)
                                    .testTag("appearance_preview_dock")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .then(if (preferences.dockWidthPercent > 0) Modifier.fillMaxWidth() else Modifier.wrapContentWidth())
                                        .padding(
                                            start = hPad,
                                            end = hPad,
                                            top = 5.dp,
                                            bottom = 5.dp + previewShelfLift
                                        ),
                                    horizontalArrangement = Arrangement.spacedBy(spacing, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (visibleDockApps.isNotEmpty()) {
                                        val showPreviewDockLabels = preferences.showDockLabels && !preferences.themeHideText
                                        val dockLabelStyle = iconLabelTextStyle(
                                            preferences = preferences,
                                            scaleFactor = 0.68f,
                                            defaultColorOverride = dockContentColor(preferences)
                                        )
                                        visibleDockApps.forEachIndexed { idx, app ->
                                            val ext = externalIconMap.resolveExternalIcon(app)
                                            val displayLabel = preferences.appOverrides[app.key.serialized()]?.customLabel ?: app.label
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = if (preferences.dockWidthPercent > 0) {
                                                    Modifier.weight(1f)
                                                } else {
                                                    Modifier.widthIn(
                                                        min = dockPreviewIconSize + if (previewDockCols >= 9) 2.dp else 6.dp,
                                                        max = slotMaxWidth
                                                    )
                                                }
                                            ) {
                                                ThemedAppIcon(
                                                    app = app,
                                                    iconPackStyle = preferences.iconPackStyle,
                                                    size = dockPreviewIconSize,
                                                    override = preferences.appOverrides[app.key.serialized()],
                                                    externalDrawable = ext,
                                                    modifier = Modifier.testTag("appearance_preview_dock_icon_$idx")
                                                )
                                                if (showPreviewDockLabels) {
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    AppLabelText(
                                                        text = displayLabel,
                                                        style = dockLabelStyle,
                                                        highContrast = preferences.effectiveHomeLabelHighContrast
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        repeat(previewDockCols.coerceAtMost(4)) { idx ->
                                            Box(
                                                modifier = Modifier
                                                    .size(dockPreviewIconSize)
                                                    .clip(CircleShape)
                                                    .background(
                                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                                                    )
                                                    .testTag("appearance_preview_dock_icon_$idx")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (preferences.persistentSearchBarEnabled &&
                        preferences.searchBarPosition == SearchBarPosition.UNDER_DOCK
                    ) {
                        appearancePreviewSearchBar("appearance_preview_search_bar_under_dock")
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

@Composable
internal fun LiveStylePreviewCard(
    preferences: LauncherPreferences,
    homeApps: List<LauncherAppInfo>,
    dockApps: List<LauncherAppInfo>,
    externalIconMap: Map<String, Drawable>
) {
    val clockWidget = preferences.widgets.firstOrNull { it.builtInType == BuiltInWidgetType.CLOCK }
    val hasClockWidget = clockWidget != null
    val previewHeight = when {
        preferences.persistentSearchBarEnabled && preferences.showDock -> 244.dp
        preferences.persistentSearchBarEnabled -> 212.dp
        else -> 210.dp
    }
    val desiredHomeIconDp = 20f + ((preferences.iconSizeDp.coerceIn(40, 84) - 40f) / 44f) * 20f
    val labelStyle = iconLabelTextStyle(preferences, scaleFactor = 0.78f)

    val previewSearchBar: @Composable (String) -> Unit = { positionTag ->
        val contentTint = searchBarContentColor(preferences)
        val style = preferences.searchBarStyle
        val rawRadius = (
            if (preferences.searchBarMatchDock) preferences.dockCornerRadiusDp else preferences.searchBarCornerRadiusDp
        ).coerceIn(0, 36)
        val effectiveShape = when (style) {
            SearchBarStyle.CIRCLE_BUTTON -> CircleShape
            SearchBarStyle.SQUIRCLE_BUTTON -> RoundedCornerShape(rawRadius.coerceIn(6, 12).dp)
            SearchBarStyle.MINI_PILL -> RoundedCornerShape(50)
            SearchBarStyle.COMPACT_BAR, SearchBarStyle.FULL_BAR -> RoundedCornerShape(rawRadius.dp)
        }
        val showLabel = preferences.showSearchBarLabels && !preferences.themeHideText
        val promptText = when {
            style == SearchBarStyle.MINI_PILL -> "Search"
            preferences.searchBarMode == SearchBarMode.GOOGLE_SEARCH -> "Search Google"
            else -> "Search apps & web"
        }
        val accentTint = preferences.searchBarAppIconColorHex?.let { Color(it) } ?: contentTint
        val previewBarHeight: Dp? = null
        val previewWidthFrac: Float? = null
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(positionTag)
        ) {
            when (style) {
                SearchBarStyle.CIRCLE_BUTTON, SearchBarStyle.SQUIRCLE_BUTTON -> {
                    val h = previewBarHeight ?: 30.dp
                    val sizeMod = if (previewWidthFrac != null) {
                        Modifier.fillMaxWidth(previewWidthFrac).height(h)
                    } else {
                        Modifier.size(h)
                    }
                    FrostedSearchBarContainer(
                        preferences = preferences,
                        shape = effectiveShape,
                        isPreview = true,
                        modifier = sizeMod.testTag("preview_search_bar")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            if (preferences.searchBarMode == SearchBarMode.GOOGLE_SEARCH) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_google_g_logo),
                                    contentDescription = "Google",
                                    colorFilter = if (preferences.searchBarGoogleIconMonochrome) ColorFilter.tint(contentTint) else null,
                                    modifier = Modifier.size(14.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = null,
                                    tint = accentTint,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
                SearchBarStyle.MINI_PILL -> {
                    val widthMod = if (previewWidthFrac != null) {
                        Modifier.fillMaxWidth(previewWidthFrac)
                    } else {
                        Modifier.wrapContentWidth()
                    }
                    FrostedSearchBarContainer(
                        preferences = preferences,
                        shape = effectiveShape,
                        isPreview = true,
                        modifier = widthMod
                            .height(previewBarHeight ?: 28.dp)
                            .testTag("preview_search_bar")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (preferences.searchBarMode == SearchBarMode.GOOGLE_SEARCH) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_google_g_logo),
                                    contentDescription = "Google",
                                    colorFilter = if (preferences.searchBarGoogleIconMonochrome) ColorFilter.tint(contentTint) else null,
                                    modifier = Modifier.size(12.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = null,
                                    tint = accentTint,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            if (showLabel) {
                                Text(
                                    text = promptText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = widgetFontFamily(preferences.effectiveHomeLabelFontPreset),
                                        fontWeight = if (preferences.effectiveHomeLabelBold) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = preferences.effectiveHomeLabelColorHex?.let { Color(it) } ?: accentTint,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                SearchBarStyle.COMPACT_BAR, SearchBarStyle.FULL_BAR -> {
                    val isCompact = style == SearchBarStyle.COMPACT_BAR
                    FrostedSearchBarContainer(
                        preferences = preferences,
                        shape = effectiveShape,
                        isPreview = true,
                        modifier = Modifier
                            .fillMaxWidth(previewWidthFrac ?: if (isCompact) 0.68f else 1f)
                            .height(previewBarHeight ?: if (isCompact) 28.dp else 30.dp)
                            .testTag("preview_search_bar")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (preferences.searchBarMode == SearchBarMode.GOOGLE_SEARCH) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_google_g_logo),
                                        contentDescription = "Google",
                                        colorFilter = if (preferences.searchBarGoogleIconMonochrome) {
                                            ColorFilter.tint(contentTint)
                                        } else {
                                            null
                                        },
                                        modifier = Modifier.size(13.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = null,
                                        tint = accentTint,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                if (showLabel) {
                                    val searchPromptFamily = widgetFontFamily(preferences.effectiveHomeLabelFontPreset)
                                    val searchPromptWeight = if (preferences.effectiveHomeLabelBold) FontWeight.Bold else FontWeight.Normal
                                    val searchPromptShadow = if (preferences.effectiveHomeLabelShadowEnabled) {
                                        Shadow(color = Color.Black.copy(alpha = 0.55f), offset = Offset(0f, 1.5f), blurRadius = 3f)
                                    } else null
                                    val searchPromptColor = preferences.effectiveHomeLabelColorHex?.let { Color(it) } ?: accentTint

                                    Text(
                                        text = promptText,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = searchPromptFamily,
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
                                contentDescription = null,
                                tint = accentTint,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        tonalElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = previewHeight)
            .clip(RoundedCornerShape(24.dp))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(24.dp)
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = previewHeight)
        ) {
            Box(modifier = Modifier.matchParentSize()) {
                WallpaperBackground(
                    style = preferences.wallpaperStyle,
                    customWallpaperUri = preferences.customWallpaperUri,
                    isPreview = true
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = previewHeight)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (preferences.persistentSearchBarEnabled &&
                        preferences.searchBarPosition == SearchBarPosition.TOP
                    ) {
                        previewSearchBar("preview_search_bar_top")
                    }

                    if (hasClockWidget && clockWidget != null) {
                        val clockTypo = com.example.ui.components.resolveWidgetTypography(clockWidget, preferences)
                        val previewWidgetRadius = (clockWidget.cornerRadiusDp.coerceIn(0, 36) * 0.72f)
                            .roundToInt()
                            .coerceIn(0, 26)
                            .dp
                        FrostedWidgetContainer(
                            preferences = preferences,
                            backgroundEnabled = clockWidget.backgroundEnabled,
                            backgroundColorHex = clockWidget.backgroundColorHex,
                            backgroundOpacity = clockWidget.backgroundOpacity,
                            backgroundBlurDp = clockWidget.backgroundBlurDp,
                            showBorder = clockWidget.showBorder,
                            borderColorHex = clockWidget.borderColorHex,
                            borderWidthDp = clockWidget.borderWidthDp,
                            shape = RoundedCornerShape(previewWidgetRadius),
                            isPreview = true,
                            modifier = Modifier
                                .fillMaxWidth(0.76f)
                                .testTag("preview_clock_widget")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (clockWidget.clockUse24Hour) "09:41" else "9:41 AM",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = clockTypo.fontFamily,
                                        fontWeight = if (clockTypo.textBold) FontWeight.ExtraBold else FontWeight.Light,
                                        shadow = clockTypo.textShadow
                                    ),
                                    color = clockTypo.contentColor
                                )
                            }
                        }
                    } else if (!preferences.persistentSearchBarEnabled ||
                        preferences.searchBarPosition != SearchBarPosition.TOP
                    ) {
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                        .testTag("preview_home_icons_row")
                ) {
                    val cols = homeApps.size.coerceAtLeast(1)
                    val slotSpacing = if (cols >= 7) 2.dp else if (cols >= 5) 4.dp else 6.dp
                    val slotMaxWidth = ((maxWidth - slotSpacing * (cols - 1).coerceAtLeast(0)) / cols)
                        .coerceAtLeast(16.dp)
                    val homePreviewIconSize = desiredHomeIconDp.dp
                        .coerceAtMost((slotMaxWidth - 2.dp).coerceAtLeast(14.dp))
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
                                    modifier = Modifier.testTag("preview_home_icon_$idx")
                                )
                                if (preferences.showAppLabelsHome && !preferences.themeHideText) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    AppLabelText(
                                        text = displayLabel,
                                        style = labelStyle,
                                        highContrast = preferences.effectiveHomeLabelHighContrast
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val navIndicatorColor = when {
                        preferences.dynamicColorEnabled && (preferences.navAndPageDotsAutoInvert || preferences.navAndPageDotsColorHex == null) ->
                            MaterialTheme.colorScheme.primary
                        preferences.navAndPageDotsAutoInvert || preferences.navAndPageDotsColorHex == null ->
                            MaterialTheme.colorScheme.onBackground
                        else -> Color(preferences.navAndPageDotsColorHex)
                    }

                    if (preferences.showDrawerArrow) {
                        Icon(
                            imageVector = Icons.Outlined.KeyboardArrowUp,
                            contentDescription = null,
                            tint = navIndicatorColor.copy(alpha = 0.85f),
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.testTag("preview_page_dots_row")
                    ) {
                        Box(
                            modifier = Modifier
                                .width(12.dp)
                                .height(4.5.dp)
                                .clip(CircleShape)
                                .background(navIndicatorColor.copy(alpha = 0.95f))
                        )
                        Box(
                            modifier = Modifier
                                .size(4.5.dp)
                                .clip(CircleShape)
                                .background(navIndicatorColor.copy(alpha = 0.45f))
                        )
                    }

                    if (preferences.persistentSearchBarEnabled &&
                        preferences.searchBarPosition == SearchBarPosition.ABOVE_DOCK
                    ) {
                        previewSearchBar("preview_search_bar_above_dock")
                    }

                    if (preferences.showDock) {
                        val previewDockCols = preferences.dockColumns.coerceIn(3, 12)
                        val widthFraction = if (preferences.dockWidthPercent > 0) {
                            (preferences.dockWidthPercent / 100f).coerceIn(0.4f, 1f)
                        } else {
                            1f
                        }
                        val previewDockWidthMod = if (preferences.dockWidthPercent > 0) {
                            Modifier.fillMaxWidth(widthFraction)
                        } else {
                            Modifier.wrapContentWidth()
                        }
                        val previewDockHeightMod = if (preferences.dockHeightDp > 0) {
                            Modifier.heightIn(min = (preferences.dockHeightDp * 0.48f).coerceIn(30f, 90f).dp)
                        } else {
                            Modifier
                        }
                        val previewShelfLift = if (preferences.dockStyle == DockStyle.SHELF_3D) 8.dp else 0.dp
                        BoxWithConstraints(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val hPad = if (previewDockCols >= 8) 4.dp else if (previewDockCols >= 6) 6.dp else 10.dp
                            val spacing = if (previewDockCols >= 9) 2.dp else if (previewDockCols >= 6) 4.dp else 8.dp
                            val availDockWidth = (maxWidth * widthFraction - hPad * 2 - spacing * (previewDockCols - 1).coerceAtLeast(0))
                                .coerceAtLeast(14.dp * previewDockCols)
                            val slotMaxWidth = (availDockWidth / previewDockCols).coerceAtLeast(14.dp)
                            val desiredDockIconDp = 18f + ((preferences.dockIconSizeDp.coerceIn(36, 84) - 36f) / 48f) * 24f
                            val dockPreviewIconSize = desiredDockIconDp.dp.coerceAtMost((slotMaxWidth - 2.dp).coerceAtLeast(14.dp))
                            FrostedDockContainer(
                                preferences = preferences,
                                shape = effectiveDockShape(preferences),
                                isPreview = true,
                                modifier = previewDockWidthMod.then(previewDockHeightMod)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .then(if (preferences.dockWidthPercent > 0) Modifier.fillMaxWidth() else Modifier.wrapContentWidth())
                                        .padding(
                                            start = hPad,
                                            end = hPad,
                                            top = 5.dp,
                                            bottom = 5.dp + previewShelfLift
                                        )
                                        .testTag("preview_dock_row"),
                                    horizontalArrangement = Arrangement.spacedBy(spacing, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val showPreviewDockLabels = preferences.showDockLabels && !preferences.themeHideText
                                    val previewDockLabelStyle = iconLabelTextStyle(
                                        preferences = preferences,
                                        scaleFactor = 0.78f,
                                        defaultColorOverride = dockContentColor(preferences)
                                    )
                                    dockApps.take(previewDockCols).forEachIndexed { idx, app ->
                                        val ext = externalIconMap.resolveExternalIcon(app)
                                        val displayLabel = preferences.appOverrides[app.key.serialized()]?.customLabel ?: app.label
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = if (preferences.dockWidthPercent > 0) {
                                                Modifier.weight(1f)
                                            } else {
                                                Modifier.widthIn(
                                                    min = dockPreviewIconSize + if (previewDockCols >= 9) 2.dp else 6.dp,
                                                    max = slotMaxWidth
                                                )
                                            }
                                        ) {
                                            ThemedAppIcon(
                                                app = app,
                                                iconPackStyle = preferences.iconPackStyle,
                                                size = dockPreviewIconSize,
                                                override = preferences.appOverrides[app.key.serialized()],
                                                externalDrawable = ext,
                                                showNotificationDot = preferences.notificationDotsEnabled && idx == 1,
                                                notificationCount = if (preferences.notificationDotsEnabled && idx == 1) 2 else 0,
                                                badgeStyle = preferences.notificationBadgeStyle,
                                                badgeColorHex = preferences.notificationBadgeColorHex,
                                                modifier = Modifier.testTag("preview_dock_icon_$idx")
                                            )
                                            if (showPreviewDockLabels) {
                                                Spacer(modifier = Modifier.height(2.dp))
                                                AppLabelText(
                                                    text = displayLabel,
                                                    style = previewDockLabelStyle,
                                                    highContrast = preferences.effectiveHomeLabelHighContrast
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (preferences.persistentSearchBarEnabled &&
                        preferences.searchBarPosition == SearchBarPosition.UNDER_DOCK
                    ) {
                        previewSearchBar("preview_search_bar_under_dock")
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
    showCategoryFolderBgPreview: Boolean = false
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
                        when (preferences.drawerLayoutMode) {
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
                                val folderScale = preferences.drawerFolderSizeScale.coerceIn(0.65f, 1.10f)
                                val roundnessPercent = preferences.drawerFolderCornerRadiusDp.coerceIn(6, 50)
                                val folderShape = RoundedCornerShape(percent = roundnessPercent)
                                val normalizedFolderScale = ((folderScale - 0.65f) / (1.10f - 0.65f)).coerceIn(0f, 1f)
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

                    if (preferences.showDock && preferences.showDockInDrawer) {
                        val previewDockCols = preferences.dockColumns.coerceIn(3, 12)
                        val miniDockApps = drawerApps.take(previewDockCols)
                        val widthFraction = if (preferences.dockWidthPercent > 0) {
                            (preferences.dockWidthPercent / 100f).coerceIn(0.4f, 1f)
                        } else {
                            1f
                        }
                        BoxWithConstraints(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val hPad = if (previewDockCols >= 8) 4.dp else 6.dp
                            val spacing = if (previewDockCols >= 9) 2.dp else 4.dp
                            val availDockWidth = (maxWidth * widthFraction - hPad * 2 - spacing * (previewDockCols - 1).coerceAtLeast(0))
                                .coerceAtLeast(12.dp * previewDockCols)
                            val slotMaxWidth = (availDockWidth / previewDockCols).coerceAtLeast(12.dp)
                            val desiredMiniDockIconDp = 15f + ((preferences.dockIconSizeDp.coerceIn(36, 84) - 36f) / 48f) * 15f
                            val miniDockIconSize = desiredMiniDockIconDp.dp.coerceAtMost((slotMaxWidth - 2.dp).coerceAtLeast(12.dp))
                            FrostedDockContainer(
                                preferences = preferences,
                                shape = effectiveDockShape(preferences),
                                isPreview = true,
                                modifier = Modifier
                                    .fillMaxWidth(widthFraction)
                                    .heightIn(min = (miniDockIconSize + 10.dp).coerceAtLeast(34.dp))
                                    .testTag("preview_drawer_dock")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(spacing, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    miniDockApps.forEachIndexed { idx, app ->
                                        val ext = externalIconMap.resolveExternalIcon(app)
                                        ThemedAppIcon(
                                            app = app,
                                            iconPackStyle = preferences.iconPackStyle,
                                            size = miniDockIconSize,
                                            externalDrawable = ext,
                                            modifier = Modifier.testTag("preview_drawer_dock_icon_$idx")
                                        )
                                    }
                                }
                            }
                        }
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
