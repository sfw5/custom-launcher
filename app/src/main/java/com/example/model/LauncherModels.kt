package com.example.model

import android.graphics.drawable.Drawable

enum class ThemeMode(val displayName: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System Default")
}

enum class AccentPalette(val displayName: String, val swatchHex: Long) {
    SAGE("Sage", 0xFF548264),
    TERRACOTTA("Terracotta", 0xFFB55D45),
    SLATE("Slate", 0xFF4A6F94),
    SAND("Sand", 0xFF93733F),
    LAVENDER("Lavender", 0xFF72649E),
    MONOCHROME("Ink", 0xFF3A3C38)
}

enum class TypographyPreset(val displayName: String, val subtitle: String) {
    GEOMETRIC_SANS("Geometric", "Plus Jakarta Sans"),
    EDITORIAL_SERIF("Editorial", "Playfair Display"),
    TECHNICAL_MONO("Focus Mono", "JetBrains Mono")
}

enum class GlobalStylePreset(
    val displayName: String,
    val subtitle: String,
    val previewAccentHex: Long,
    val previewCornerDp: Int,
    val textFontPreset: TypographyPreset,
    val textSizeSp: Int,
    val textBold: Boolean,
    val textShadow: Boolean,
    val textHighContrast: Boolean,
    val textColorHex: Long?,
    val textStyleSummary: String,
    val isDynamicWallpaperTheme: Boolean = false
) {
    DEFAULT(
        displayName = "Still Default",
        subtitle = "Balanced frosted glass & sage",
        previewAccentHex = 0xFF548264L,
        previewCornerDp = 22,
        textFontPreset = TypographyPreset.GEOMETRIC_SANS,
        textSizeSp = 12,
        textBold = false,
        textShadow = true,
        textHighContrast = false,
        textColorHex = 0xFFFFFFFFL,
        textStyleSummary = "Geometric · 12 sp"
    ),
    WALLPAPER_FROST(
        displayName = "Wallpaper Frost",
        subtitle = "Dynamic glass from wallpaper",
        previewAccentHex = 0xFF5B8FA8L,
        previewCornerDp = 24,
        textFontPreset = TypographyPreset.GEOMETRIC_SANS,
        textSizeSp = 12,
        textBold = false,
        textShadow = true,
        textHighContrast = false,
        textColorHex = null,
        textStyleSummary = "Dynamic · Sans",
        isDynamicWallpaperTheme = true
    ),
    WALLPAPER_MATTE(
        displayName = "Wallpaper Matte",
        subtitle = "Dynamic solid cards from wallpaper",
        previewAccentHex = 0xFF6B7B8CL,
        previewCornerDp = 18,
        textFontPreset = TypographyPreset.GEOMETRIC_SANS,
        textSizeSp = 12,
        textBold = true,
        textShadow = false,
        textHighContrast = true,
        textColorHex = null,
        textStyleSummary = "Dynamic · Bold",
        isDynamicWallpaperTheme = true
    ),
    WALLPAPER_EDITORIAL(
        displayName = "Wallpaper Editorial",
        subtitle = "Dynamic serif & wallpaper glow",
        previewAccentHex = 0xFF8C6FA8L,
        previewCornerDp = 22,
        textFontPreset = TypographyPreset.EDITORIAL_SERIF,
        textSizeSp = 13,
        textBold = false,
        textShadow = true,
        textHighContrast = false,
        textColorHex = null,
        textStyleSummary = "Dynamic · Serif",
        isDynamicWallpaperTheme = true
    ),
    FROSTED_CLEAR(
        displayName = "Frosted Clear",
        subtitle = "Low-opacity translucent mist",
        previewAccentHex = 0xFF7FA393L,
        previewCornerDp = 22,
        textFontPreset = TypographyPreset.GEOMETRIC_SANS,
        textSizeSp = 12,
        textBold = false,
        textShadow = true,
        textHighContrast = false,
        textColorHex = 0xFFFFFFFFL,
        textStyleSummary = "Geometric · Shadow"
    ),
    ROUNDED(
        displayName = "Rounded Pill",
        subtitle = "Soft pill corners & clean tint",
        previewAccentHex = 0xFF4A6F94L,
        previewCornerDp = 34,
        textFontPreset = TypographyPreset.GEOMETRIC_SANS,
        textSizeSp = 12,
        textBold = true,
        textShadow = true,
        textHighContrast = false,
        textColorHex = 0xFFFFFFFFL,
        textStyleSummary = "Geometric · Bold"
    ),
    MATTE_SOLID(
        displayName = "Matte Solid",
        subtitle = "Opaque cards, fastest render",
        previewAccentHex = 0xFF93733FL,
        previewCornerDp = 16,
        textFontPreset = TypographyPreset.GEOMETRIC_SANS,
        textSizeSp = 12,
        textBold = true,
        textShadow = false,
        textHighContrast = true,
        textColorHex = 0xFFFFFFFFL,
        textStyleSummary = "Bold · Contrast"
    ),
    NEON_CYBER(
        displayName = "Neon Cyber",
        subtitle = "Vibrant glowing neon glass",
        previewAccentHex = 0xFF00E5FFL,
        previewCornerDp = 20,
        textFontPreset = TypographyPreset.TECHNICAL_MONO,
        textSizeSp = 11,
        textBold = true,
        textShadow = true,
        textHighContrast = false,
        textColorHex = 0xFF80F6FFL,
        textStyleSummary = "Mono · Neon"
    ),
    MIDNIGHT_AMOLED(
        displayName = "Midnight AMOLED",
        subtitle = "Deep obsidian black solid",
        previewAccentHex = 0xFF121212L,
        previewCornerDp = 18,
        textFontPreset = TypographyPreset.GEOMETRIC_SANS,
        textSizeSp = 12,
        textBold = true,
        textShadow = false,
        textHighContrast = false,
        textColorHex = 0xFFFFFFFFL,
        textStyleSummary = "Geometric · Crisp"
    ),
    SUNSET_GLOW(
        displayName = "Sunset Glow",
        subtitle = "Warm amber and coral tint",
        previewAccentHex = 0xFFFF7043L,
        previewCornerDp = 26,
        textFontPreset = TypographyPreset.EDITORIAL_SERIF,
        textSizeSp = 13,
        textBold = false,
        textShadow = true,
        textHighContrast = false,
        textColorHex = 0xFFFFF3E0L,
        textStyleSummary = "Editorial · Warm"
    ),
    ARCTIC_FROST(
        displayName = "Arctic Frost",
        subtitle = "Ice blue translucent glass",
        previewAccentHex = 0xFF80D8FFL,
        previewCornerDp = 24,
        textFontPreset = TypographyPreset.GEOMETRIC_SANS,
        textSizeSp = 12,
        textBold = false,
        textShadow = true,
        textHighContrast = true,
        textColorHex = 0xFF0F2938L,
        textStyleSummary = "Geometric · Frost"
    ),
    EMERALD_HAZE(
        displayName = "Emerald Haze",
        subtitle = "Rich forest green frost",
        previewAccentHex = 0xFF00C853L,
        previewCornerDp = 22,
        textFontPreset = TypographyPreset.GEOMETRIC_SANS,
        textSizeSp = 12,
        textBold = true,
        textShadow = true,
        textHighContrast = false,
        textColorHex = 0xFFE8F5E9L,
        textStyleSummary = "Geometric · Mint"
    ),
    ROYAL_AMETHYST(
        displayName = "Royal Amethyst",
        subtitle = "Deep purple luxury tint",
        previewAccentHex = 0xFF7C4DFFL,
        previewCornerDp = 22,
        textFontPreset = TypographyPreset.EDITORIAL_SERIF,
        textSizeSp = 13,
        textBold = true,
        textShadow = true,
        textHighContrast = false,
        textColorHex = 0xFFEDE7F6L,
        textStyleSummary = "Editorial · Bold"
    ),
    VINTAGE_SEPIA(
        displayName = "Vintage Sepia",
        subtitle = "Warm nostalgic parchment",
        previewAccentHex = 0xFFD7CCC8L,
        previewCornerDp = 20,
        textFontPreset = TypographyPreset.EDITORIAL_SERIF,
        textSizeSp = 13,
        textBold = false,
        textShadow = false,
        textHighContrast = true,
        textColorHex = 0xFF3E2723L,
        textStyleSummary = "Editorial · Sepia"
    ),
    OBSIDIAN_GOLD(
        displayName = "Obsidian Gold",
        subtitle = "Dark luxury gold accent",
        previewAccentHex = 0xFFFFD700L,
        previewCornerDp = 20,
        textFontPreset = TypographyPreset.EDITORIAL_SERIF,
        textSizeSp = 13,
        textBold = true,
        textShadow = true,
        textHighContrast = false,
        textColorHex = 0xFFFFD700L,
        textStyleSummary = "Editorial · Gold"
    ),
    CUSTOM(
        displayName = "Custom",
        subtitle = "Personalized surfaces & text",
        previewAccentHex = 0xFF6C7A89L,
        previewCornerDp = 22,
        textFontPreset = TypographyPreset.GEOMETRIC_SANS,
        textSizeSp = 12,
        textBold = false,
        textShadow = true,
        textHighContrast = false,
        textColorHex = 0xFFFFFFFFL,
        textStyleSummary = "Custom text"
    );

    companion object {
        val corePresets = listOf(DEFAULT, FROSTED_CLEAR, MATTE_SOLID, MIDNIGHT_AMOLED, WALLPAPER_MATTE, CUSTOM)
    }
}

enum class WallpaperStyle(val displayName: String) {
    SYSTEM_LIVE("System Wallpaper"),
    ALPINE_DAWN("Alpine Dawn"),
    ZEN_DUNES("Zen Dunes"),
    BOTANICAL_GLASS("Dew Conservatory"),
    COSMIC_SILK("Obsidian Silk"),
    MIST("Warm Mist"),
    DUSK("Obsidian Dusk"),
    SAGE("Botanical Shade"),
    SOLID_MATTE("Matte Theme"),
    GRADIENT_DUSK("Twilight Gradient"),
    CUSTOM_PHOTO("Custom Photo")
}

enum class IconPackStyle(val displayName: String, val description: String) {
    SYSTEM("System", "Original app icons"),
    MONOCHROME("Monochrome", "Minimalist grayscale ink"),
    MATERIAL_TONAL("Material You", "Tinted to your theme palette"),
    GLASS("Frosted Glass", "Translucent soft-rim tiles"),
    DARK_SLATE("Obsidian", "Deep carbon dark tiles"),
    PASTEL_CLAY("Soft Clay", "Warm muted ceramic tiles"),
    CIRCULAR("Pure Circle", "Uniform circular icons")
}

enum class DrawerLayoutMode(val displayName: String) {
    MINIMAL_LIST("Minimal List"),
    CLEAN_GRID("Clean Grid"),
    CATEGORY_FOLDERS("Category Folders")
}

enum class DrawerScrollDirection(val displayName: String) {
    VERTICAL("Vertical"),
    HORIZONTAL("Horizontal Pages")
}

enum class SearchBarPosition(val displayName: String) {
    TOP("Top of Screen"),
    ABOVE_DOCK("Above Dock"),
    UNDER_DOCK("Under Dock")
}

enum class SearchBarMode(val displayName: String) {
    GOOGLE_SEARCH("Google Search"),
    APP_SEARCH("App Search + Web")
}

enum class SearchBarStyle(val displayName: String) {
    COMPACT_BAR("Compact Bar"),
    MINI_PILL("Mini Pill"),
    CIRCLE_BUTTON("Circle Button"),
    SQUIRCLE_BUTTON("Rounded Button"),
    FULL_BAR("Full Bar")
}

enum class DeviceLayoutProfile(val displayName: String) {
    PHONE("Phone"),
    TABLET("Tablet")
}

enum class DockStyle(val displayName: String) {
    ROUNDED("Rounded"),
    RECTANGLE("Rectangle"),
    SHELF_3D("3D Shelf"),
    NONE("No Backdrop")
}

enum class FeedConnectionMode(val displayName: String) {
    AUTO("Auto"),
    DIRECT_GOOGLE("Direct"),
    COMPANION_BRIDGE("Bridge")
}

enum class GestureActionCategory(val displayName: String) {
    SHORTCUTS("Android Shortcuts"),
    SYSTEM_CONTROLS("System Controls")
}

enum class GestureAction(
    val displayName: String,
    val category: GestureActionCategory?
) {
    NONE("None", null),

    // Android & Launcher Shortcuts
    OPEN_DRAWER("Open App Drawer", GestureActionCategory.SHORTCUTS),
    OPEN_FEED("Still Feed Companion", GestureActionCategory.SHORTCUTS),
    OPEN_GOOGLE_APP("Open Google App", GestureActionCategory.SHORTCUTS),
    GOOGLE_SEARCH("Google Search", GestureActionCategory.SHORTCUTS),
    VOICE_SEARCH("Voice Search", GestureActionCategory.SHORTCUTS),
    QUICK_SEARCH("Quick App Search", GestureActionCategory.SHORTCUTS),
    OPEN_SETTINGS("Still Settings", GestureActionCategory.SHORTCUTS),
    OPEN_CAMERA("Camera", GestureActionCategory.SHORTCUTS),
    OPEN_DIALER("Phone Dialer", GestureActionCategory.SHORTCUTS),
    OPEN_MESSAGES("Messages", GestureActionCategory.SHORTCUTS),
    OPEN_CALENDAR("Calendar", GestureActionCategory.SHORTCUTS),
    OPEN_CLOCK("Alarms & Clock", GestureActionCategory.SHORTCUTS),
    OPEN_CALCULATOR("Calculator", GestureActionCategory.SHORTCUTS),

    // System Controls
    EXPAND_NOTIFICATIONS("Expand Notifications", GestureActionCategory.SYSTEM_CONTROLS),
    EXPAND_QUICK_SETTINGS("Expand Quick Settings", GestureActionCategory.SYSTEM_CONTROLS),
    TOGGLE_FLASHLIGHT("Toggle Flashlight", GestureActionCategory.SYSTEM_CONTROLS),
    VOLUME_PANEL("Volume Controls", GestureActionCategory.SYSTEM_CONTROLS),
    MEDIA_PLAY_PAUSE("Play / Pause Media", GestureActionCategory.SYSTEM_CONTROLS),
    WIFI_PANEL("Internet & Wi-Fi", GestureActionCategory.SYSTEM_CONTROLS),
    BLUETOOTH_SETTINGS("Bluetooth Settings", GestureActionCategory.SYSTEM_CONTROLS),
    DISPLAY_SETTINGS("Display & Brightness", GestureActionCategory.SYSTEM_CONTROLS),
    SYSTEM_SETTINGS("Android Settings", GestureActionCategory.SYSTEM_CONTROLS),

    // Launch Installed App
    LAUNCH_APP("Launch App", null)
}

data class GestureBinding(
    val action: GestureAction = GestureAction.NONE,
    val appKey: String? = null
) {
    fun serialize(): String = if (action == GestureAction.LAUNCH_APP && !appKey.isNullOrBlank()) {
        "APP:$appKey"
    } else {
        action.name
    }

    companion object {
        fun app(appKey: AppKey): GestureBinding = GestureBinding(
            action = GestureAction.LAUNCH_APP,
            appKey = appKey.serialized()
        )

        fun parse(raw: String?, default: GestureBinding): GestureBinding {
            if (raw.isNullOrBlank()) return default
            if (raw.startsWith("APP:")) {
                val key = raw.removePrefix("APP:")
                if (key.isNotBlank()) return GestureBinding(GestureAction.LAUNCH_APP, key)
            }
            val parsed = runCatching { GestureAction.valueOf(raw) }.getOrNull()
            return if (parsed != null) GestureBinding(parsed) else default
        }
    }
}

enum class NotificationBadgeStyle(val displayName: String) {
    DOT("Dot"),
    NUMBER("Number")
}

enum class BuiltInWidgetType(val title: String, val description: String) {
    CLOCK("Clock", "Clean time and date widget"),
    AT_A_GLANCE("At a Glance", "Day, date, and quiet status summary"),
    QUICK_NOTE("Quick Note", "Single ephemeral scratchpad on home"),
    DEVICE_VITALS("Device Vitals", "Battery and network calm readout")
}

data class HomeWidgetItem(
    val id: String,
    val builtInType: BuiltInWidgetType? = null,
    val appWidgetId: Int? = null,
    val providerPackage: String? = null,
    val providerLabel: String? = null,
    val pageIndex: Int = 0,
    val cellCol: Int = 0,
    val cellRow: Int = 0,
    val colSpan: Int = 4,
    val rowSpan: Int = 2,
    val heightDp: Int = 148,
    val widthFraction: Float = 1f,
    val backgroundEnabled: Boolean = false,
    val backgroundColorHex: Long? = null,
    val backgroundOpacity: Float = 0f,
    val backgroundBlurDp: Float = 0f,
    val cornerRadiusDp: Int = 22,
    val showBorder: Boolean = false,
    val borderColorHex: Long? = null,
    val borderWidthDp: Float = 1.5f,
    val fontPreset: TypographyPreset? = null,
    val textColorHex: Long? = null,
    val textSizeScale: Float = 1.0f,
    val textBold: Boolean = false,
    val textShadowEnabled: Boolean = false,
    val textHighContrast: Boolean = false,
    val clockUse24Hour: Boolean = true,
    val clockShowSeconds: Boolean = false,
    val quickNoteCompleted: Boolean = false,
    val atAGlanceFocusMode: String = "Calm",
    val vitalsExpanded: Boolean = false
) {
    fun occupiesCell(col: Int, row: Int, gridCols: Int, gridRows: Int): Boolean {
        val safeCol = cellCol.coerceIn(0, (gridCols - 1).coerceAtLeast(0))
        val safeRow = cellRow.coerceIn(0, (gridRows - 1).coerceAtLeast(0))
        val safeColSpan = colSpan.coerceIn(1, (gridCols - safeCol).coerceAtLeast(1))
        val safeRowSpan = rowSpan.coerceIn(1, (gridRows - safeRow).coerceAtLeast(1))
        return col in safeCol until (safeCol + safeColSpan) &&
            row in safeRow until (safeRow + safeRowSpan)
    }

    fun overlapsRect(
        col: Int,
        row: Int,
        spanCols: Int,
        spanRows: Int,
        gridCols: Int,
        gridRows: Int
    ): Boolean {
        val aLeft = cellCol.coerceIn(0, (gridCols - 1).coerceAtLeast(0))
        val aTop = cellRow.coerceIn(0, (gridRows - 1).coerceAtLeast(0))
        val aRight = aLeft + colSpan.coerceIn(1, (gridCols - aLeft).coerceAtLeast(1))
        val aBottom = aTop + rowSpan.coerceIn(1, (gridRows - aTop).coerceAtLeast(1))

        val bLeft = col.coerceIn(0, (gridCols - 1).coerceAtLeast(0))
        val bTop = row.coerceIn(0, (gridRows - 1).coerceAtLeast(0))
        val bRight = bLeft + spanCols.coerceIn(1, (gridCols - bLeft).coerceAtLeast(1))
        val bBottom = bTop + spanRows.coerceIn(1, (gridRows - bTop).coerceAtLeast(1))

        return aLeft < bRight && aRight > bLeft && aTop < bBottom && aBottom > bTop
    }

    fun overlaps(other: HomeWidgetItem, gridCols: Int, gridRows: Int): Boolean {
        if (pageIndex != other.pageIndex) return false
        return overlapsRect(other.cellCol, other.cellRow, other.colSpan, other.rowSpan, gridCols, gridRows)
    }
}

data class ResolvedWidgetBackdrop(
    val backgroundEnabled: Boolean,
    val backgroundColorHex: Long?,
    val backgroundOpacity: Float,
    val backgroundBlurDp: Float,
    val cornerRadiusDp: Int,
    val showBorder: Boolean,
    val borderColorHex: Long?,
    val borderWidthDp: Float
)

fun defaultClockWidgetItem(pageIndex: Int = 0): HomeWidgetItem = HomeWidgetItem(
    id = "builtin_clock_default",
    builtInType = BuiltInWidgetType.CLOCK,
    pageIndex = pageIndex,
    cellCol = 0,
    cellRow = 0,
    colSpan = 4,
    rowSpan = 2,
    heightDp = 160,
    widthFraction = 1.0f,
    backgroundEnabled = false,
    backgroundColorHex = null,
    backgroundOpacity = 0f,
    backgroundBlurDp = 0f,
    cornerRadiusDp = 22,
    showBorder = false,
    borderColorHex = null,
    borderWidthDp = 1.5f,
    fontPreset = null,
    textColorHex = null,
    textSizeScale = 1.0f,
    textBold = false,
    textShadowEnabled = false,
    textHighContrast = false
)

data class AppKey(
    val packageName: String,
    val activityName: String
) {
    fun serialized(): String = "$packageName/$activityName"

    companion object {
        const val INTERNAL_SETTINGS_PACKAGE = "com.example.internal.still_settings"
        const val INTERNAL_SETTINGS_ACTIVITY = "StillSettings"
        val STILL_SETTINGS = AppKey(INTERNAL_SETTINGS_PACKAGE, INTERNAL_SETTINGS_ACTIVITY)

        fun parse(raw: String): AppKey? {
            val idx = raw.indexOf('/')
            if (idx <= 0 || idx >= raw.length - 1) return null
            return AppKey(raw.substring(0, idx), raw.substring(idx + 1))
        }
    }
}

data class LauncherAppInfo(
    val key: AppKey,
    val label: String,
    val icon: Drawable? = null,
    val isInternalSettings: Boolean = false,
    val firstInstallTimeMs: Long = 0L,
    val lastUpdateTimeMs: Long = 0L,
    val isSystemApp: Boolean = false,
    val isUpdatedSystemApp: Boolean = false,
    val appCategory: Int = -1
)

data class AppOverride(
    val customLabel: String? = null,
    val customGlyphName: String? = null,
    val customTintHex: Long? = null,
    val customPackDrawableName: String? = null
)

data class ExternalIconPackInfo(
    val packageName: String,
    val label: String,
    val icon: Drawable? = null
)

data class IconPackDrawableEntry(
    val drawableName: String,
    val displayName: String,
    val drawable: Drawable? = null,
    val packPackage: String? = null,
    val drawableResId: Int = 0
)

enum class HomeFolderOpenStyle(val displayName: String) {
    IMMERSIVE_FULL_SCREEN("Fullscreen"),
    WINDOW_POPUP("Window Popup")
}

data class HomeFolderItem(
    val id: String,
    val name: String,
    val appKeys: List<String>,
    val colorHex: Long? = null,
    val openStyle: HomeFolderOpenStyle? = null
) {
    companion object {
        const val FOLDER_SLOT_PREFIX = "folder:"

        fun isFolderSlot(raw: String?): Boolean =
            !raw.isNullOrBlank() && raw.startsWith(FOLDER_SLOT_PREFIX)

        fun folderIdFromSlot(raw: String?): String? =
            if (isFolderSlot(raw)) raw!!.removePrefix(FOLDER_SLOT_PREFIX).takeIf { it.isNotBlank() } else null

        fun folderSlotToken(folderId: String): String = "$FOLDER_SLOT_PREFIX$folderId"
    }
}

data class DrawerFolderItem(
    val id: String,
    val name: String,
    val appKeys: List<String>,
    val colorHex: Long? = null
)

data class ConfigProfile(
    val id: String,
    val name: String,
    val savedAtMs: Long,
    val snapshotJson: String
) {
    fun getThemeSummary(): String {
        val root = runCatching { org.json.JSONObject(snapshotJson) }.getOrNull() ?: return "Theme"
        val globalPresetName = root.optJSONObject("active_global_style_preset")?.optString("v")
        if (!globalPresetName.isNullOrBlank() && globalPresetName != "NONE") {
            val preset = runCatching { GlobalStylePreset.valueOf(globalPresetName) }.getOrNull()
            if (preset != null) {
                return preset.displayName
            }
        }
        val wallpaperName = root.optJSONObject("wallpaper_style")?.optString("v")
        if (!wallpaperName.isNullOrBlank()) {
            val wallpaper = runCatching { WallpaperStyle.valueOf(wallpaperName) }.getOrNull()
            if (wallpaper != null) {
                return wallpaper.displayName
            }
        }
        return "Custom Theme"
    }
}

data class SavedCustomTheme(
    val id: String,
    val name: String,
    val savedAtMs: Long,
    val themeSnapshotJson: String,
    val previewAccentHex: Long = AccentPalette.SAGE.swatchHex,
    val previewSurfaceHex: Long? = null,
    val previewBorderHex: Long? = null,
    val previewTextHex: Long? = 0xFFFFFFFFL,
    val previewCornerDp: Int = 22,
    val previewOpacity: Float = 0.34f,
    val previewBlurDp: Float = 10f,
    val previewShowBorder: Boolean = true,
    val previewTypographyName: String = TypographyPreset.GEOMETRIC_SANS.name,
    val previewTextBold: Boolean = false,
    val previewTextShadow: Boolean = true,
    val previewTextHighContrast: Boolean = false,
    val previewThemeModeName: String = ThemeMode.SYSTEM.name,
    val previewWallpaperName: String = WallpaperStyle.ALPINE_DAWN.name
) {
    val previewTypographyPreset: TypographyPreset
        get() = runCatching { TypographyPreset.valueOf(previewTypographyName) }
            .getOrDefault(TypographyPreset.GEOMETRIC_SANS)

    val previewThemeMode: ThemeMode
        get() = runCatching { ThemeMode.valueOf(previewThemeModeName) }
            .getOrDefault(ThemeMode.SYSTEM)

    fun summarySubtitle(): String {
        val modeLabel = when (previewThemeMode) {
            ThemeMode.LIGHT -> "Light"
            ThemeMode.DARK -> "Dark"
            ThemeMode.SYSTEM -> "System"
        }
        val fontLabel = previewTypographyPreset.displayName
        val styleLabel = when {
            previewOpacity <= 0.05f -> "Clear"
            previewBlurDp > 1f && previewOpacity < 0.85f -> "Frosted"
            else -> "Matte"
        }
        return "$modeLabel · $styleLabel · $fontLabel"
    }
}

data class FormFactorLayoutSnapshot(
    val gridColumns: Int = 4,
    val gridRows: Int = 5,
    val iconSizeDp: Int = 52,
    val dockColumns: Int = 5,
    val dockIconSizeDp: Int = 52,
    val dockIconSizeAuto: Boolean = false,
    val dockWidthPercent: Int = 0,
    val dockHeightDp: Int = 0,
    val drawerGridColumns: Int = 0,
    val drawerIconSizeDp: Int = 56,
    val searchBarStyle: SearchBarStyle = SearchBarStyle.COMPACT_BAR,
    val searchBarPosition: SearchBarPosition = SearchBarPosition.ABOVE_DOCK,
    val pinnedHomeKeys: List<String> = emptyList(),
    val homePages: List<List<String>> = listOf(emptyList()),
    val homeFolders: Map<String, HomeFolderItem> = emptyMap(),
    val defaultHomePageIndex: Int = 0,
    val dockKeys: List<String> = emptyList(),
    val widgets: List<HomeWidgetItem> = listOf(defaultClockWidgetItem()),
    val clockWidgetSeeded: Boolean = false
) {
    val effectiveHomePages: List<List<String>>
        get() = if (homePages.isNotEmpty()) homePages else listOf(pinnedHomeKeys)

    fun withDefaultsFor(target: DeviceLayoutProfile): FormFactorLayoutSnapshot {
        val nextCols = if (target == DeviceLayoutProfile.TABLET) 6 else 4
        val nextRows = 5
        val clampedWidgets = widgets.map { widget ->
            val safeColSpan = widget.colSpan.coerceIn(1, nextCols)
            val safeRowSpan = widget.rowSpan.coerceIn(1, nextRows)
            val safeCol = widget.cellCol.coerceIn(0, (nextCols - safeColSpan).coerceAtLeast(0))
            val safeRow = widget.cellRow.coerceIn(0, (nextRows - safeRowSpan).coerceAtLeast(0))
            widget.copy(
                cellCol = safeCol,
                cellRow = safeRow,
                colSpan = safeColSpan,
                rowSpan = safeRowSpan,
                widthFraction = (safeColSpan.toFloat() / nextCols.toFloat()).coerceIn(0.20f, 1f)
            )
        }
        return copy(
            gridColumns = nextCols,
            gridRows = nextRows,
            iconSizeDp = if (target == DeviceLayoutProfile.TABLET) 56 else 52,
            dockColumns = 5,
            dockIconSizeDp = 52,
            drawerGridColumns = normalizeDrawerColumns(drawerGridColumns),
            drawerIconSizeDp = if (target == DeviceLayoutProfile.TABLET) 58 else 56,
            searchBarStyle = SearchBarStyle.COMPACT_BAR,
            widgets = clampedWidgets
        )
    }
}

fun normalizeDrawerColumns(value: Int): Int = if (value <= 0) 0 else value.coerceIn(2, 8)

const val MIN_DRAWER_FOLDER_SIZE_SCALE = 0.65f
const val MAX_DRAWER_FOLDER_SIZE_SCALE = 1.50f

enum class UniversalBackdropTarget(val label: String, val key: String) {
    HOME_SCREEN("Home screen", "home_screen"),
    DOCK("Dock", "dock"),
    SEARCH_BARS("Search Bars", "search_bars"),
    WIDGETS("Widgets", "widgets"),
    DRAWER("Drawer", "drawer"),
    CATEGORY("Category", "category"),
    FOLDER("Folder", "folder")
}

data class LauncherPreferences(
    val activeGlobalStylePreset: String? = null,
    val universalThemeCustomStylesDirty: Boolean = false,
    val universalBackdropSavedCustomSnapshot: String? = null,
    val universalApplyHomeScreen: Boolean = true,
    val universalApplyDock: Boolean = true,
    val universalApplySearchBars: Boolean = true,
    val universalApplyWidgets: Boolean = true,
    val universalApplyDrawer: Boolean = true,
    val universalApplyCategory: Boolean = true,
    val universalApplyFolder: Boolean = true,
    val activeSectionPresets: Map<String, String> = emptyMap(),
    val presetListSections: Set<String> = emptySet(),
    val separateTabletLayoutEnabled: Boolean = true,
    val activeLayoutProfile: DeviceLayoutProfile = DeviceLayoutProfile.PHONE,
    val phoneLayoutSnapshot: FormFactorLayoutSnapshot? = null,
    val tabletLayoutSnapshot: FormFactorLayoutSnapshot? = null,
    val appearanceHomeSyncEnabled: Boolean = false,
    val appearanceThemeSyncEnabled: Boolean = true,
    val appearanceTextSyncEnabled: Boolean = true,
    val appearanceDockSyncEnabled: Boolean = true,
    val appearanceSearchSyncEnabled: Boolean = true,
    val appearanceWallpaperSyncEnabled: Boolean = true,
    val appearancePageDotsSyncEnabled: Boolean = true,
    val drawerCategorySearchSyncEnabled: Boolean = false,
    val installNewAppsToHomeScreen: Boolean = true,

    val universalBackgroundEnabled: Boolean = true,
    val universalBackgroundColorHex: Long? = null,
    val universalBackgroundOpacity: Float = 0.34f,
    val universalBackgroundBlurDp: Float = 10f,
    val universalBackgroundCornerRadiusDp: Int = 22,
    val universalBackgroundShowBorder: Boolean = true,
    val universalBackgroundBorderColorHex: Long? = null,
    val universalBackgroundBorderWidthDp: Float = 1.5f,

    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentPalette: AccentPalette = AccentPalette.SAGE,
    val dynamicColorEnabled: Boolean = false,
    val typographyPreset: TypographyPreset = TypographyPreset.GEOMETRIC_SANS,
    val themeTextSizeSp: Int = 12,
    val themeTextBold: Boolean = false,
    val themeTextShadowEnabled: Boolean = true,
    val themeTextColorHex: Long? = 0xFFFFFFFFL,
    val themeTextHighContrast: Boolean = false,
    val themeHideText: Boolean = false,
    val wallpaperStyle: WallpaperStyle = WallpaperStyle.ALPINE_DAWN,
    val customWallpaperUri: String? = null,
    val iconPackStyle: IconPackStyle = IconPackStyle.SYSTEM,
    val externalIconPackPackage: String? = null,
    val iconSizeDp: Int = 52,
    val showAppLabelsHome: Boolean = true,
    val showDockLabels: Boolean = false,
    val showSearchBarLabels: Boolean = true,
    val iconLabelUseTheme: Boolean = true,
    val iconLabelFontPreset: TypographyPreset = TypographyPreset.GEOMETRIC_SANS,
    val iconLabelSizeSp: Int = 12,
    val iconLabelBold: Boolean = false,
    val iconLabelShadowEnabled: Boolean = true,
    val iconLabelColorHex: Long? = null,
    val iconLabelHighContrast: Boolean = false,
    val showAppLabelsDrawer: Boolean = true,
    val gridColumns: Int = 4,
    val gridRows: Int = 5,
    val homeLayoutLocked: Boolean = false,
    val notificationDotsEnabled: Boolean = false,
    val notificationBadgeStyle: NotificationBadgeStyle = NotificationBadgeStyle.DOT,
    val notificationBadgeColorHex: Long? = null,
    val notificationBadgeAutoClear: Boolean = true,
    val appBadgeCounts: Map<String, Int> = emptyMap(),
    val persistentSearchBarEnabled: Boolean = true,
    val searchBarMode: SearchBarMode = SearchBarMode.GOOGLE_SEARCH,
    val searchBarStyle: SearchBarStyle = SearchBarStyle.COMPACT_BAR,
    val searchBarGoogleIconMonochrome: Boolean = false,
    val searchBarAppIconColorHex: Long? = null,
    val searchBarPosition: SearchBarPosition = SearchBarPosition.ABOVE_DOCK,
    val searchBarBackgroundEnabled: Boolean = true,
    val searchBarMatchDock: Boolean = false,
    val searchBarColorHex: Long? = null,
    val searchBarOpacity: Float = 0.34f,
    val searchBarBlurDp: Float = 10f,
    val searchBarCornerRadiusDp: Int = 22,
    val searchBarShowBorder: Boolean = true,
    val searchBarBorderColorHex: Long? = null,
    val searchBarBorderWidthDp: Float = 1.5f,
    val searchBarBackgroundOverwrite: Boolean = false,
    val showDrawerArrow: Boolean = true,
    val showDock: Boolean = true,
    val showDockInDrawer: Boolean = false,
    val dockStyle: DockStyle = DockStyle.ROUNDED,
    val dockColumns: Int = 5,
    val dockIconSizeDp: Int = 52,
    val dockIconSizeAuto: Boolean = false,
    val dockWidthPercent: Int = 0,
    val dockHeightDp: Int = 0,
    val dockBackgroundEnabled: Boolean = true,
    val dockBackgroundColorHex: Long? = null,
    val dockBackgroundOpacity: Float = 0.34f,
    val dockBackgroundBlurDp: Float = 10f,
    val dockCornerRadiusDp: Int = 22,
    val dockShowBorder: Boolean = true,
    val dockBorderColorHex: Long? = null,
    val dockBorderWidthDp: Float = 1.5f,
    val dockBackgroundOverwrite: Boolean = false,
    val clockBackgroundEnabled: Boolean = false,
    val clockBackgroundColorHex: Long? = null,
    val clockBackgroundOpacity: Float = 0f,
    val clockBackgroundBlurDp: Float = 0f,
    val widgetCornerRadiusDp: Int = 22,
    val widgetShowBorder: Boolean = false,
    val widgetBorderColorHex: Long? = null,
    val widgetBorderWidthDp: Float = 1.5f,
    val widgetBackgroundOverwrite: Boolean = false,
    val syncAllWidgetBackgrounds: Boolean = false,
    val drawerLayoutMode: DrawerLayoutMode = DrawerLayoutMode.CLEAN_GRID,
    val drawerScrollDirection: DrawerScrollDirection = DrawerScrollDirection.VERTICAL,
    val drawerGridColumns: Int = 0,
    val drawerIconSizeDp: Int = 56,
    val drawerPaddingDp: Int = 4,
    val drawerSearchAtBottom: Boolean = false,
    val drawerSearchBarBackgroundEnabled: Boolean = true,
    val drawerSearchBarColorHex: Long? = null,
    val drawerSearchBarOpacity: Float = 0.34f,
    val drawerSearchBarBlurDp: Float = 10f,
    val drawerSearchBarCornerRadiusDp: Int = 22,
    val drawerSearchBarShowBorder: Boolean = true,
    val drawerSearchBarBorderColorHex: Long? = null,
    val drawerSearchBarBorderWidthDp: Float = 1.5f,
    val drawerRememberPosition: Boolean = false,
    val drawerAsLastPage: Boolean = false,
    val drawerBackgroundEnabled: Boolean = true,
    val drawerCustomBackground: Boolean = false,
    val drawerBackgroundColorHex: Long? = null,
    val drawerBackgroundOpacity: Float = 0.25f,
    val drawerBackgroundBlurDp: Float = 10f,
    val drawerBackgroundShowBorder: Boolean = false,
    val drawerBackgroundBorderWidthDp: Float = 1.5f,
    val drawerBackgroundOverwrite: Boolean = false,
    val drawerLabelUseTheme: Boolean = true,
    val drawerLabelFontPreset: TypographyPreset = TypographyPreset.GEOMETRIC_SANS,
    val drawerLabelSizeSp: Int = 12,
    val drawerLabelBold: Boolean = false,
    val drawerLabelShadowEnabled: Boolean = false,
    val drawerLabelColorHex: Long? = null,
    val drawerLabelHighContrast: Boolean = false,
    val drawerFolderColorHex: Long? = 0xFFFFFFFFL,
    val drawerFolderSizeScale: Float = 0.85f,
    val drawerFolderPaddingDp: Int = 4,
    val drawerFolderCornerRadiusDp: Int = 24,
    val drawerFolderBackgroundEnabled: Boolean = true,
    val drawerFolderCustomBackground: Boolean = false,
    val drawerFolderBackgroundOpacity: Float = 0.34f,
    val drawerFolderBackgroundBlurDp: Float = 10f,
    val drawerFolderShowBorder: Boolean = true,
    val drawerFolderBorderColorHex: Long? = null,
    val drawerFolderBorderWidthDp: Float = 1.5f,
    val drawerFolderBackgroundOverwrite: Boolean = false,
    val drawerCategoryBgEnabled: Boolean = false,
    val drawerCategoryBgUseWallpaper: Boolean = false,
    val drawerCategoryBgCustomWallpaperUri: String? = null,
    val matchUnthemedIconShape: Boolean = true,
    val drawerCategoryBgColorHex: Long? = null,
    val drawerCategoryBgOpacity: Float = 0f,
    val drawerCategoryBgBlurDp: Float = 0f,
    val drawerCategoryBgOverwrite: Boolean = false,
    val fullscreenFolderBackgroundEnabled: Boolean = false,
    val fullscreenFolderUseWallpaper: Boolean = false,
    val fullscreenFolderColorHex: Long? = null,
    val fullscreenFolderBackgroundOpacity: Float = 0f,
    val fullscreenFolderBackgroundBlurDp: Float = 0f,
    val fullscreenFolderCornerRadiusDp: Int = 0,
    val fullscreenFolderShowBorder: Boolean = false,
    val fullscreenFolderBorderColorHex: Long? = null,
    val fullscreenFolderBorderWidthDp: Float = 1.5f,
    val homeFolderOpenStyle: HomeFolderOpenStyle = HomeFolderOpenStyle.IMMERSIVE_FULL_SCREEN,
    val windowFolderWidthPercent: Int = 68,
    val windowFolderHeightPercent: Int = 48,
    val fullscreenFolderWidthPercent: Int = 100,
    val fullscreenFolderHeightPercent: Int = 100,
    val navAndPageDotsAutoInvert: Boolean = true,
    val navAndPageDotsColorHex: Long? = null,
    val googleSearchHistory: List<String> = emptyList(),
    val swipeUpAction: GestureBinding = GestureBinding(GestureAction.OPEN_DRAWER),
    val swipeDownAction: GestureBinding = GestureBinding(GestureAction.EXPAND_NOTIFICATIONS),
    val swipeRightAction: GestureBinding = GestureBinding(GestureAction.NONE),
    val doubleTapAction: GestureBinding = GestureBinding(GestureAction.NONE),
    val twoFingerSwipeUpAction: GestureBinding = GestureBinding(GestureAction.NONE),
    val twoFingerSwipeDownAction: GestureBinding = GestureBinding(GestureAction.NONE),
    val pinchInAction: GestureBinding = GestureBinding(GestureAction.NONE),
    val pinchOutAction: GestureBinding = GestureBinding(GestureAction.NONE),
    val quickNoteText: String = "",
    val pinnedHomeKeys: List<String> = emptyList(),
    val homePages: List<List<String>> = listOf(emptyList()),
    val homeFolders: Map<String, HomeFolderItem> = emptyMap(),
    val drawerFolders: List<DrawerFolderItem> = emptyList(),
    val drawerFoldersCustomized: Boolean = false,
    val drawerRecentCategoryHidden: Boolean = false,
    val recentAppKeys: List<String> = emptyList(),
    val feedPluginEnabled: Boolean = true,
    val feedConnectionMode: FeedConnectionMode = FeedConnectionMode.AUTO,
    val defaultHomePageIndex: Int = 0,
    val dockKeys: List<String> = emptyList(),
    val hiddenKeys: Set<String> = emptySet(),
    val dismissedHelpTips: Set<String> = emptySet(),
    val widgets: List<HomeWidgetItem> = listOf(defaultClockWidgetItem()),
    val appOverrides: Map<String, AppOverride> = emptyMap(),
    val initializedDefaults: Boolean = false,
    val clockWidgetSeeded: Boolean = false
) {
    val effectiveHomeLabelFontPreset: TypographyPreset
        get() = if (iconLabelUseTheme) typographyPreset else iconLabelFontPreset

    val effectiveHomeLabelSizeSp: Int
        get() = if (iconLabelUseTheme) themeTextSizeSp else iconLabelSizeSp

    val effectiveHomeLabelBold: Boolean
        get() = if (iconLabelUseTheme) themeTextBold else iconLabelBold

    val effectiveHomeLabelShadowEnabled: Boolean
        get() = if (iconLabelUseTheme) themeTextShadowEnabled else iconLabelShadowEnabled

    val effectiveHomeLabelColorHex: Long?
        get() = if (iconLabelUseTheme) themeTextColorHex else iconLabelColorHex

    val effectiveHomeLabelHighContrast: Boolean
        get() = if (iconLabelUseTheme) themeTextHighContrast else iconLabelHighContrast

    val effectiveDrawerLabelFontPreset: TypographyPreset
        get() = if (drawerLabelUseTheme) typographyPreset else drawerLabelFontPreset

    val effectiveDrawerLabelSizeSp: Int
        get() = if (drawerLabelUseTheme) themeTextSizeSp else drawerLabelSizeSp

    val effectiveDrawerLabelBold: Boolean
        get() = if (drawerLabelUseTheme) themeTextBold else drawerLabelBold

    val effectiveDrawerLabelShadowEnabled: Boolean
        get() = if (drawerLabelUseTheme) themeTextShadowEnabled else drawerLabelShadowEnabled

    val effectiveDrawerLabelColorHex: Long?
        get() = if (drawerLabelUseTheme) themeTextColorHex else drawerLabelColorHex

    val effectiveDrawerLabelHighContrast: Boolean
        get() = if (drawerLabelUseTheme) themeTextHighContrast else drawerLabelHighContrast

    val effectiveHomePages: List<List<String>>
        get() = if (homePages.isNotEmpty()) homePages else listOf(pinnedHomeKeys)

    val safeDefaultHomePageIndex: Int
        get() = defaultHomePageIndex.coerceIn(0, (effectiveHomePages.size - 1).coerceAtLeast(0))

    fun toLayoutSnapshot(): FormFactorLayoutSnapshot {
        val pages = effectiveHomePages
        return FormFactorLayoutSnapshot(
            gridColumns = gridColumns.coerceIn(3, 8),
            gridRows = gridRows.coerceIn(4, 8),
            iconSizeDp = iconSizeDp.coerceIn(40, 84),
            dockColumns = dockColumns.coerceIn(3, 12),
            dockIconSizeDp = dockIconSizeDp.coerceIn(36, 84),
            dockIconSizeAuto = dockIconSizeAuto,
            dockWidthPercent = dockWidthPercent.let { if (it <= 0) 0 else it.coerceIn(40, 100) },
            dockHeightDp = dockHeightDp.let { if (it <= 0) 0 else it.coerceIn(52, 180) },
            drawerGridColumns = normalizeDrawerColumns(drawerGridColumns),
            drawerIconSizeDp = drawerIconSizeDp.coerceIn(40, 84),
            searchBarStyle = searchBarStyle,
            searchBarPosition = searchBarPosition,
            pinnedHomeKeys = pages.firstOrNull().orEmpty(),
            homePages = pages,
            homeFolders = homeFolders,
            defaultHomePageIndex = safeDefaultHomePageIndex,
            dockKeys = dockKeys,
            widgets = widgets,
            clockWidgetSeeded = clockWidgetSeeded
        )
    }

    fun applyLayoutSnapshot(snapshot: FormFactorLayoutSnapshot): LauncherPreferences {
        val pages = snapshot.effectiveHomePages.ifEmpty { listOf(emptyList()) }
        val safeDefault = snapshot.defaultHomePageIndex.coerceIn(0, pages.lastIndex)
        return copy(
            gridColumns = snapshot.gridColumns.coerceIn(3, 8),
            gridRows = snapshot.gridRows.coerceIn(4, 8),
            iconSizeDp = snapshot.iconSizeDp.coerceIn(40, 84),
            dockColumns = snapshot.dockColumns.coerceIn(3, 12),
            dockIconSizeDp = snapshot.dockIconSizeDp.coerceIn(36, 84),
            dockIconSizeAuto = snapshot.dockIconSizeAuto,
            dockWidthPercent = snapshot.dockWidthPercent.let { if (it <= 0) 0 else it.coerceIn(40, 100) },
            dockHeightDp = snapshot.dockHeightDp.let { if (it <= 0) 0 else it.coerceIn(52, 180) },
            drawerGridColumns = normalizeDrawerColumns(snapshot.drawerGridColumns),
            drawerIconSizeDp = snapshot.drawerIconSizeDp.coerceIn(40, 84),
            searchBarStyle = snapshot.searchBarStyle,
            searchBarPosition = snapshot.searchBarPosition,
            pinnedHomeKeys = pages.firstOrNull().orEmpty(),
            homePages = pages,
            homeFolders = snapshot.homeFolders,
            defaultHomePageIndex = safeDefault,
            dockKeys = snapshot.dockKeys,
            widgets = snapshot.widgets,
            clockWidgetSeeded = snapshot.clockWidgetSeeded
        )
    }

    fun otherProfileAppWidgetIds(): Set<Int> {
        val other = when (activeLayoutProfile) {
            DeviceLayoutProfile.PHONE -> tabletLayoutSnapshot
            DeviceLayoutProfile.TABLET -> phoneLayoutSnapshot
        }
        return other?.widgets?.mapNotNull { it.appWidgetId }?.toSet().orEmpty()
    }

    fun allReferencedAppWidgetIds(): Set<Int> {
        return buildSet {
            widgets.mapNotNullTo(this) { it.appWidgetId }
            phoneLayoutSnapshot?.widgets?.mapNotNullTo(this) { it.appWidgetId }
            tabletLayoutSnapshot?.widgets?.mapNotNullTo(this) { it.appWidgetId }
        }
    }

    fun isPinnedOnAnyHomePage(rawKey: String): Boolean {
        val directPin = effectiveHomePages.any { page -> page.any { it == rawKey } }
        if (directPin) return true
        return effectiveHomePages.any { page ->
            page.any { slot ->
                val folderId = HomeFolderItem.folderIdFromSlot(slot)
                folderId != null && homeFolders[folderId]?.appKeys?.contains(rawKey) == true
            }
        }
    }

    fun badgeCountForPackage(packageName: String): Int {
        if (!notificationDotsEnabled) return 0
        return (appBadgeCounts[packageName] ?: 0).coerceAtLeast(0)
    }
}

object HelpTipKeys {
    const val DRAWER_ADD_TO_HOME = "drawer_add_to_home_tip"
    const val CUSTOMIZE_BACKDROPS = "customize_backdrops_helpful_tip"
    const val HOME_FOLDER_EDIT = "home_folder_edit_tip"
    const val DRAWER_FOLDER_EDIT = "drawer_folder_edit_tip"
}
