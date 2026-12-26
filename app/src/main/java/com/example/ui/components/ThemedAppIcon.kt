package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AppOverride
import com.example.model.IconPackStyle
import com.example.model.LauncherAppInfo
import com.example.model.LauncherPreferences
import com.example.model.NotificationBadgeStyle
import com.example.model.TypographyPreset
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaSansFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val GLYPH_OPTIONS: List<Pair<String, ImageVector>> = listOf(
    "phone" to Icons.Outlined.Call,
    "chat" to Icons.Outlined.ChatBubbleOutline,
    "mail" to Icons.Outlined.Email,
    "web" to Icons.Outlined.Language,
    "camera" to Icons.Outlined.PhotoCamera,
    "photos" to Icons.Outlined.PhotoLibrary,
    "music" to Icons.Outlined.MusicNote,
    "video" to Icons.Outlined.PlayArrow,
    "videocam" to Icons.Outlined.Videocam,
    "maps" to Icons.Outlined.Map,
    "calendar" to Icons.Outlined.CalendarMonth,
    "clock" to Icons.Outlined.Alarm,
    "calculator" to Icons.Outlined.Calculate,
    "notes" to Icons.Outlined.EditNote,
    "files" to Icons.Outlined.Folder,
    "settings" to Icons.Outlined.Settings,
    "store" to Icons.Outlined.ShoppingBag,
    "contacts" to Icons.Outlined.Contacts,
    "search" to Icons.Outlined.Search,
    "wallet" to Icons.Outlined.AccountBalanceWallet,
    "book" to Icons.Outlined.Book,
    "health" to Icons.Outlined.FavoriteBorder,
    "terminal" to Icons.Outlined.Terminal,
    "weather" to Icons.Outlined.Cloud,
    "news" to Icons.AutoMirrored.Outlined.Article,
    "tune" to Icons.Outlined.Tune,
    "apps" to Icons.Outlined.Apps
)

fun resolveGlyphForApp(app: LauncherAppInfo, overrideGlyph: String?): ImageVector? {
    if (!overrideGlyph.isNullOrBlank()) {
        GLYPH_OPTIONS.firstOrNull { it.first == overrideGlyph }?.let { return it.second }
    }
    if (app.isInternalSettings) return Icons.Outlined.Tune
    val text = "${app.key.packageName} ${app.label}".lowercase()
    return when {
        "dialer" in text || "phone" in text || "telecom" in text -> Icons.Outlined.Call
        "messaging" in text || "messages" in text || "mms" in text || "sms" in text || "whatsapp" in text || "telegram" in text || "signal" in text -> Icons.Outlined.ChatBubbleOutline
        "mail" in text || "gmail" in text || "outlook" in text -> Icons.Outlined.Email
        "chrome" in text || "browser" in text || "firefox" in text || "opera" in text || "webview" in text -> Icons.Outlined.Language
        "camera" in text -> Icons.Outlined.PhotoCamera
        "photos" in text || "gallery" in text -> Icons.Outlined.PhotoLibrary
        "music" in text || "spotify" in text || "audio" in text -> Icons.Outlined.MusicNote
        "youtube" in text || "netflix" in text || "video" in text || "vlc" in text -> Icons.Outlined.PlayArrow
        "maps" in text || "waze" in text || "navigation" in text -> Icons.Outlined.Map
        "calendar" in text -> Icons.Outlined.CalendarMonth
        "clock" in text || "alarm" in text || "deskclock" in text -> Icons.Outlined.Alarm
        "calculator" in text -> Icons.Outlined.Calculate
        "note" in text || "keep" in text || "obsidian" in text -> Icons.Outlined.EditNote
        "files" in text || "documents" in text || "drive" in text -> Icons.Outlined.Folder
        "settings" in text -> Icons.Outlined.Settings
        "vending" in text || "play store" in text || "store" in text -> Icons.Outlined.ShoppingBag
        "contacts" in text -> Icons.Outlined.Contacts
        "search" in text || "googlequicksearch" in text -> Icons.Outlined.Search
        "wallet" in text || "bank" in text || "pay" in text -> Icons.Outlined.AccountBalanceWallet
        "book" in text || "kindle" in text || "read" in text -> Icons.Outlined.Book
        "health" in text || "fit" in text -> Icons.Outlined.FavoriteBorder
        "term" in text || "code" in text || "git" in text -> Icons.Outlined.Terminal
        "weather" in text -> Icons.Outlined.Cloud
        "news" in text || "reddit" in text -> Icons.AutoMirrored.Outlined.Article
        else -> null
    }
}

fun Map<String, Drawable>.resolveExternalIcon(app: LauncherAppInfo): Drawable? {
    val compKey = "ComponentInfo{${app.key.packageName}/${app.key.activityName}}"
    return this[compKey]
        ?: this[app.key.serialized()]
        ?: if (!app.isInternalSettings) this[app.key.packageName] else null
}

private val monochromeIconColorFilter: ColorFilter = ColorFilter.colorMatrix(
    ColorMatrix().apply { setToSaturation(0f) }
)
private val glassIconColorFilter: ColorFilter = ColorFilter.colorMatrix(
    ColorMatrix().apply { setToSaturation(0.84f) }
)
private val pastelClayIconColorFilter: ColorFilter = ColorFilter.colorMatrix(
    ColorMatrix().apply { setToSaturation(0.68f) }
)

private val iconBitmapCacheLock = Any()
private val iconBitmapCache = java.util.WeakHashMap<Drawable, ImageBitmap>()

@Composable
fun ThemedAppIcon(
    app: LauncherAppInfo,
    iconPackStyle: IconPackStyle,
    size: Dp,
    override: AppOverride? = null,
    externalDrawable: Drawable? = null,
    showNotificationDot: Boolean = false,
    notificationCount: Int = 0,
    badgeStyle: NotificationBadgeStyle = NotificationBadgeStyle.DOT,
    badgeColorHex: Long? = null,
    showRemoveButton: Boolean = false,
    onRemoveClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val effectiveBuiltInStyle = if (externalDrawable != null) IconPackStyle.SYSTEM else iconPackStyle
    val containerShape = remember(effectiveBuiltInStyle) {
        when (effectiveBuiltInStyle) {
            IconPackStyle.CIRCULAR -> CircleShape
            IconPackStyle.MONOCHROME -> RoundedCornerShape(percent = 26)
            IconPackStyle.DARK_SLATE -> RoundedCornerShape(percent = 26)
            else -> RoundedCornerShape(percent = 28)
        }
    }
    val customTint = override?.customTintHex?.let { Color(it) }
    val customGlyph = override?.customGlyphName

    val effectiveDrawable = externalDrawable ?: app.icon
    val imageBitmap = remember(effectiveDrawable) {
        effectiveDrawable?.toImageBitmap()
    }

    val hasExternalDrawable = externalDrawable != null
    val hasGlyphOverride = !customGlyph.isNullOrBlank() || (app.isInternalSettings && !hasExternalDrawable)
    val isFallbackGlyph = imageBitmap == null && !hasGlyphOverride
    val usesGlyphBadge = hasGlyphOverride || isFallbackGlyph
    val usesBuiltInTileFrame = !usesGlyphBadge && effectiveBuiltInStyle != IconPackStyle.SYSTEM

    val primaryColor = MaterialTheme.colorScheme.primary
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val effectiveContainerColor = when {
        customTint != null && usesGlyphBadge -> customTint
        usesGlyphBadge -> when (effectiveBuiltInStyle) {
            IconPackStyle.MONOCHROME -> MaterialTheme.colorScheme.surfaceContainerHighest
            IconPackStyle.MATERIAL_TONAL -> MaterialTheme.colorScheme.primaryContainer
            IconPackStyle.GLASS -> MaterialTheme.colorScheme.surface.copy(alpha = 0.28f)
            IconPackStyle.DARK_SLATE -> MaterialTheme.colorScheme.scrim.copy(alpha = 0.86f)
            IconPackStyle.PASTEL_CLAY -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.92f)
            else -> if (hasGlyphOverride) {
                MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.90f)
            } else {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f)
            }
        }
        effectiveBuiltInStyle == IconPackStyle.MONOCHROME -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f)
        effectiveBuiltInStyle == IconPackStyle.MATERIAL_TONAL -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.90f)
        effectiveBuiltInStyle == IconPackStyle.GLASS -> MaterialTheme.colorScheme.surface.copy(alpha = 0.24f)
        effectiveBuiltInStyle == IconPackStyle.DARK_SLATE -> MaterialTheme.colorScheme.scrim.copy(alpha = 0.88f)
        effectiveBuiltInStyle == IconPackStyle.PASTEL_CLAY -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.90f)
        effectiveBuiltInStyle == IconPackStyle.CIRCULAR -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.45f)
        else -> Color.Transparent
    }
    val contentTint = when {
        customTint != null -> MaterialTheme.colorScheme.onPrimary
        effectiveBuiltInStyle == IconPackStyle.MONOCHROME -> onSurfaceColor
        effectiveBuiltInStyle == IconPackStyle.MATERIAL_TONAL -> MaterialTheme.colorScheme.onPrimaryContainer
        effectiveBuiltInStyle == IconPackStyle.GLASS -> onSurfaceColor
        effectiveBuiltInStyle == IconPackStyle.DARK_SLATE -> MaterialTheme.colorScheme.inverseOnSurface
        effectiveBuiltInStyle == IconPackStyle.PASTEL_CLAY -> MaterialTheme.colorScheme.onTertiaryContainer
        hasGlyphOverride -> primaryColor
        else -> MaterialTheme.colorScheme.onSecondaryContainer
    }
    val effectiveBorderColor = when {
        usesGlyphBadge -> MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
        effectiveBuiltInStyle == IconPackStyle.MONOCHROME -> onSurfaceColor.copy(alpha = 0.24f)
        effectiveBuiltInStyle == IconPackStyle.MATERIAL_TONAL -> primaryColor.copy(alpha = 0.30f)
        effectiveBuiltInStyle == IconPackStyle.GLASS -> onSurfaceColor.copy(alpha = 0.34f)
        effectiveBuiltInStyle == IconPackStyle.DARK_SLATE -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f)
        effectiveBuiltInStyle == IconPackStyle.PASTEL_CLAY -> MaterialTheme.colorScheme.outline.copy(alpha = 0.20f)
        effectiveBuiltInStyle == IconPackStyle.CIRCULAR -> MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)
        else -> null
    }
    val imageColorFilter = remember(effectiveBuiltInStyle, primaryColor) {
        when (effectiveBuiltInStyle) {
            IconPackStyle.MONOCHROME -> monochromeIconColorFilter
            IconPackStyle.MATERIAL_TONAL -> {
                val r = (primaryColor.red * 0.72f + 0.28f).coerceIn(0.2f, 1.15f)
                val g = (primaryColor.green * 0.72f + 0.28f).coerceIn(0.2f, 1.15f)
                val b = (primaryColor.blue * 0.72f + 0.28f).coerceIn(0.2f, 1.15f)
                ColorFilter.colorMatrix(
                    ColorMatrix(
                        floatArrayOf(
                            0.299f * r, 0.587f * r, 0.114f * r, 0f, primaryColor.red * 28f,
                            0.299f * g, 0.587f * g, 0.114f * g, 0f, primaryColor.green * 28f,
                            0.299f * b, 0.587f * b, 0.114f * b, 0f, primaryColor.blue * 28f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            IconPackStyle.GLASS -> glassIconColorFilter
            IconPackStyle.PASTEL_CLAY -> pastelClayIconColorFilter
            else -> null
        }
    }
    val innerIconPadding = when (effectiveBuiltInStyle) {
        IconPackStyle.GLASS -> size * 0.10f
        IconPackStyle.DARK_SLATE -> size * 0.11f
        IconPackStyle.PASTEL_CLAY -> size * 0.09f
        IconPackStyle.MATERIAL_TONAL -> size * 0.07f
        else -> 0.dp
    }

    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (usesGlyphBadge || usesBuiltInTileFrame) {
                        Modifier
                            .clip(containerShape)
                            .background(effectiveContainerColor)
                    } else {
                        Modifier
                    }
                )
                .then(
                    if (effectiveBorderColor != null) {
                        Modifier.border(width = 1.dp, color = effectiveBorderColor, shape = containerShape)
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            val glyphVector = remember(app.key, customGlyph, app.isInternalSettings, isFallbackGlyph) {
                if (usesGlyphBadge) resolveGlyphForApp(app, customGlyph) else null
            }

            when {
                // 0. Per-app custom glyph override or internal Still Settings icon
                glyphVector != null && hasGlyphOverride -> {
                    Icon(
                        imageVector = glyphVector,
                        contentDescription = stringResource(R.string.cd_app_icon, app.label),
                        tint = contentTint,
                        modifier = Modifier.size(size * 0.48f)
                    )
                }

                // 1. Native system icon, built-in themed icon pack, or external icon pack drawable
                imageBitmap != null -> {
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = stringResource(R.string.cd_app_icon, app.label),
                        contentScale = if (effectiveBuiltInStyle == IconPackStyle.CIRCULAR) ContentScale.Crop else ContentScale.Fit,
                        colorFilter = imageColorFilter,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerIconPadding)
                            .then(
                                if (innerIconPadding > 0.dp) {
                                    Modifier.clip(RoundedCornerShape(percent = 22))
                                } else {
                                    Modifier
                                }
                            )
                    )
                }

                // 2. Fallback vector glyph when no drawable is available
                else -> {
                    Icon(
                        imageVector = glyphVector ?: Icons.Outlined.Apps,
                        contentDescription = stringResource(R.string.cd_app_icon, app.label),
                        tint = contentTint,
                        modifier = Modifier.size(size * 0.48f)
                    )
                }
            }
        }

        if (showNotificationDot || notificationCount > 0) {
            NotificationBadgeIndicator(
                count = notificationCount,
                style = badgeStyle,
                colorHex = badgeColorHex,
                modifier = Modifier.align(Alignment.TopEnd)
            )
        }

        if (showRemoveButton && onRemoveClick != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error)
                    .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    .clickable(onClick = onRemoveClick)
                    .testTag("app_icon_remove_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Remove app",
                    tint = MaterialTheme.colorScheme.onError,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
fun NotificationBadgeIndicator(
    count: Int,
    style: NotificationBadgeStyle,
    colorHex: Long? = null,
    modifier: Modifier = Modifier
) {
    val badgeBg = colorHex?.let { Color(it) } ?: MaterialTheme.colorScheme.error
    val badgeFg = if (badgeBg.luminance() > 0.55f) Color(0xFF141614) else Color.White
    val showNumber = style == NotificationBadgeStyle.NUMBER && count > 0

    if (showNumber) {
        val label = if (count > 99) "99+" else count.toString()
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(badgeBg)
                .border(
                    width = 1.5.dp,
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(9.dp)
                )
                .padding(horizontal = 4.dp, vertical = 1.dp)
                .testTag("app_notification_badge")
        ) {
            Text(
                text = label,
                color = badgeFg,
                fontSize = 10.sp,
                lineHeight = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    } else {
        Box(
            modifier = modifier
                .size(11.dp)
                .clip(CircleShape)
                .background(badgeBg)
                .border(
                    width = 1.5.dp,
                    color = MaterialTheme.colorScheme.surface,
                    shape = CircleShape
                )
                .testTag("app_notification_badge")
        )
    }
}

@Composable
fun AppLabelText(
    text: String,
    style: TextStyle,
    highContrast: Boolean,
    maxLines: Int = 1,
    textAlign: TextAlign = TextAlign.Center,
    modifier: Modifier = Modifier
) {
    if (highContrast) {
        val textIsLight = style.color.luminance() >= 0.22f
        val pillBg = if (textIsLight) {
            Color(0xFF0E1012).copy(alpha = 0.78f)
        } else {
            Color(0xFFFFFFFF).copy(alpha = 0.88f)
        }
        val pillBorder = if (textIsLight) {
            Color.White.copy(alpha = 0.22f)
        } else {
            Color.Black.copy(alpha = 0.16f)
        }
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(8.dp))
                .background(pillBg)
                .border(0.75.dp, pillBorder, RoundedCornerShape(8.dp))
                .padding(horizontal = 6.dp, vertical = 1.5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = style,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
                textAlign = textAlign
            )
        }
    } else {
        Text(
            text = text,
            style = style,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            textAlign = textAlign,
            modifier = modifier
        )
    }
}

@Composable
fun iconLabelTextStyle(
    preferences: LauncherPreferences,
    scaleFactor: Float = 1f,
    defaultColorOverride: Color? = null
): TextStyle {
    val adaptiveDefault = defaultColorOverride ?: adaptiveWallpaperContentColor(
        style = preferences.wallpaperStyle,
        customWallpaperUri = preferences.customWallpaperUri
    )
    return buildLabelTextStyle(
        preset = preferences.effectiveHomeLabelFontPreset,
        baseSizeSp = preferences.effectiveHomeLabelSizeSp,
        bold = preferences.effectiveHomeLabelBold,
        shadowEnabled = preferences.effectiveHomeLabelShadowEnabled,
        customColorHex = preferences.effectiveHomeLabelColorHex,
        highContrast = preferences.effectiveHomeLabelHighContrast,
        defaultColor = adaptiveDefault,
        scaleFactor = scaleFactor
    )
}

@Composable
fun themePreviewTextStyle(
    preferences: LauncherPreferences,
    scaleFactor: Float = 1f
): TextStyle {
    val adaptiveDefault = adaptiveWallpaperContentColor(
        style = preferences.wallpaperStyle,
        customWallpaperUri = preferences.customWallpaperUri
    )
    return buildLabelTextStyle(
        preset = preferences.typographyPreset,
        baseSizeSp = preferences.themeTextSizeSp,
        bold = preferences.themeTextBold,
        shadowEnabled = preferences.themeTextShadowEnabled,
        customColorHex = preferences.themeTextColorHex,
        highContrast = preferences.themeTextHighContrast,
        defaultColor = adaptiveDefault,
        scaleFactor = scaleFactor
    )
}

@Composable
fun drawerLabelTextStyle(
    preferences: LauncherPreferences,
    scaleFactor: Float = 1f,
    textAlign: TextAlign = TextAlign.Center,
    colorOverride: Color? = null
): TextStyle {
    return buildLabelTextStyle(
        preset = preferences.effectiveDrawerLabelFontPreset,
        baseSizeSp = preferences.effectiveDrawerLabelSizeSp,
        bold = preferences.effectiveDrawerLabelBold,
        shadowEnabled = preferences.effectiveDrawerLabelShadowEnabled,
        customColorHex = if (colorOverride != null) null else preferences.effectiveDrawerLabelColorHex,
        highContrast = preferences.effectiveDrawerLabelHighContrast,
        defaultColor = colorOverride ?: drawerContentColor(preferences),
        scaleFactor = scaleFactor,
        textAlign = textAlign
    )
}

@Composable
fun globalTextStyle(
    preferences: LauncherPreferences,
    defaultColor: Color,
    baseSizeSp: Float = preferences.effectiveHomeLabelSizeSp.toFloat(),
    textAlign: TextAlign = TextAlign.Start,
    boldOverride: Boolean? = null,
    enforceDefaultColorContrast: Boolean = false
): TextStyle {
    val sizeRatio = (preferences.effectiveHomeLabelSizeSp / 11f).coerceIn(0.82f, 1.45f)
    val scaledSp = (baseSizeSp * sizeRatio).coerceIn(9f, 34f)
    val fontFamily = when (preferences.effectiveHomeLabelFontPreset) {
        TypographyPreset.GEOMETRIC_SANS -> PlusJakartaSansFamily
        TypographyPreset.EDITORIAL_SERIF -> PlayfairDisplayFamily
        TypographyPreset.TECHNICAL_MONO -> JetBrainsMonoFamily
    }
    val isBold = boldOverride ?: preferences.effectiveHomeLabelBold
    val weight = if (isBold) FontWeight.Bold else FontWeight.Normal
    val customColor = preferences.effectiveHomeLabelColorHex?.let { Color(it) }
    val resolvedColor = if (customColor != null && enforceDefaultColorContrast) {
        val defaultIsLight = defaultColor.luminance() >= 0.22f
        val customIsLight = customColor.luminance() >= 0.22f
        if (defaultIsLight != customIsLight) defaultColor else customColor
    } else {
        customColor ?: defaultColor
    }
    val finalColor = if (preferences.effectiveHomeLabelHighContrast && customColor == null) {
        if (defaultColor.luminance() >= 0.22f) Color.White else Color(0xFF0A0C0E)
    } else {
        resolvedColor
    }
    val textIsLight = finalColor.luminance() >= 0.22f
    val shadow = when {
        preferences.effectiveHomeLabelHighContrast -> Shadow(
            color = if (textIsLight) Color.Black.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.85f),
            offset = Offset(0f, 1.5f),
            blurRadius = 3f
        )
        preferences.effectiveHomeLabelShadowEnabled -> Shadow(
            color = if (textIsLight) Color.Black.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.55f),
            offset = Offset(0f, 1.5f),
            blurRadius = if (textIsLight) 5f else 4f
        )
        else -> null
    }
    return TextStyle(
        fontFamily = fontFamily,
        fontSize = scaledSp.sp,
        lineHeight = (scaledSp * 1.42f).coerceAtLeast(scaledSp + 6f).sp,
        fontWeight = weight,
        color = finalColor,
        textAlign = textAlign,
        shadow = shadow,
        platformStyle = PlatformTextStyle(includeFontPadding = true),
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.None
        )
    )
}

private fun buildLabelTextStyle(
    preset: TypographyPreset,
    baseSizeSp: Int,
    bold: Boolean,
    shadowEnabled: Boolean,
    customColorHex: Long?,
    highContrast: Boolean,
    defaultColor: Color,
    scaleFactor: Float,
    textAlign: TextAlign = TextAlign.Center
): TextStyle {
    val fontFamily = when (preset) {
        TypographyPreset.GEOMETRIC_SANS -> PlusJakartaSansFamily
        TypographyPreset.EDITORIAL_SERIF -> PlayfairDisplayFamily
        TypographyPreset.TECHNICAL_MONO -> JetBrainsMonoFamily
    }
    val sizeSp = (baseSizeSp * scaleFactor).coerceIn(7.5f, 22f)
    val weight = if (bold) FontWeight.ExtraBold else FontWeight.Normal
    val resolvedColor = customColorHex?.let { Color(it) } ?: defaultColor
    val finalColor = if (highContrast && customColorHex == null) {
        if (defaultColor.luminance() >= 0.22f) Color.White else Color(0xFF0A0C0E)
    } else {
        resolvedColor
    }
    val textIsLight = finalColor.luminance() >= 0.22f
    val shadow = when {
        highContrast -> Shadow(
            color = if (textIsLight) Color.Black.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.85f),
            offset = Offset(0f, 1.5f),
            blurRadius = 3f
        )
        shadowEnabled -> Shadow(
            color = if (textIsLight) Color.Black.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.55f),
            offset = Offset(0f, 1.5f),
            blurRadius = if (textIsLight) 5f else 4f
        )
        else -> null
    }
    return TextStyle(
        fontFamily = fontFamily,
        fontSize = sizeSp.sp,
        lineHeight = (sizeSp * 1.45f).coerceAtLeast(sizeSp + 6f).sp,
        fontWeight = weight,
        color = finalColor,
        textAlign = textAlign,
        shadow = shadow,
        platformStyle = PlatformTextStyle(includeFontPadding = true),
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.None
        )
    )
}

fun Drawable.toImageBitmap(): ImageBitmap? {
    synchronized(iconBitmapCacheLock) {
        iconBitmapCache[this]?.let { return it }
    }
    val rasterized = runCatching {
        if (this is BitmapDrawable && bitmap != null && !bitmap.isRecycled) {
            bitmap.asImageBitmap()
        } else {
            val width = intrinsicWidth.takeIf { it > 0 } ?: 128
            val height = intrinsicHeight.takeIf { it > 0 } ?: 128
            val safeW = width.coerceIn(64, 160)
            val safeH = height.coerceIn(64, 160)
            val bmp = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            setBounds(0, 0, canvas.width, canvas.height)
            draw(canvas)
            bmp.asImageBitmap()
        }
    }.getOrNull() ?: return null
    synchronized(iconBitmapCacheLock) {
        iconBitmapCache[this] = rasterized
    }
    return rasterized
}

suspend fun prewarmAppIconBitmaps(
    apps: List<LauncherAppInfo>,
    externalIconMap: Map<String, Drawable>,
    maxCount: Int = 48
) {
    if (apps.isEmpty() || maxCount <= 0) return
    withContext(Dispatchers.Default) {
        var count = 0
        for (app in apps) {
            if (count >= maxCount) break
            val drawable = externalIconMap.resolveExternalIcon(app) ?: app.icon ?: continue
            val alreadyCached = synchronized(iconBitmapCacheLock) {
                iconBitmapCache.containsKey(drawable)
            }
            if (!alreadyCached) {
                drawable.toImageBitmap()
            }
            count++
        }
    }
}
