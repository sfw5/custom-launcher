package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AccentPalette
import com.example.model.AppOverride
import com.example.model.BuiltInWidgetType
import com.example.model.ConfigProfile
import com.example.model.DeviceLayoutProfile
import com.example.model.DrawerFolderItem
import com.example.model.DrawerLayoutMode
import com.example.model.DockStyle
import com.example.model.DrawerScrollDirection
import com.example.model.FeedConnectionMode
import com.example.model.FormFactorLayoutSnapshot
import com.example.model.normalizeDrawerColumns
import com.example.model.GestureAction
import com.example.model.GestureBinding
import com.example.model.GlobalStylePreset
import com.example.model.HomeFolderItem
import com.example.model.HomeFolderOpenStyle
import com.example.model.HomeWidgetItem
import com.example.model.IconPackStyle
import com.example.model.LauncherPreferences
import com.example.model.NotificationBadgeStyle
import com.example.model.SearchBarMode
import com.example.model.SearchBarPosition
import com.example.model.SearchBarStyle
import com.example.model.ThemeMode
import com.example.model.TypographyPreset
import com.example.model.WallpaperStyle
import com.example.model.defaultClockWidgetItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(name = "still_launcher_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val APPEARANCE_HOME_SYNC_ENABLED = booleanPreferencesKey("appearance_home_sync_enabled")
        val LEGACY_BACKGROUND_PROFILES_JSON = stringPreferencesKey("background_profiles_json")
        val SAVED_PROFILES_JSON = stringPreferencesKey("saved_config_profiles_json")
        val DRAWER_CATEGORY_SEARCH_SYNC_ENABLED = booleanPreferencesKey("drawer_category_search_sync_enabled")
        val INSTALL_NEW_APPS_TO_HOME_SCREEN = booleanPreferencesKey("install_new_apps_to_home_screen")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val DYNAMIC_COLOR_ENABLED = booleanPreferencesKey("dynamic_color_enabled")
        val TYPOGRAPHY_PRESET = stringPreferencesKey("typography_preset")
        val WALLPAPER_STYLE = stringPreferencesKey("wallpaper_style")
        val CUSTOM_WALLPAPER_URI = stringPreferencesKey("custom_wallpaper_uri")
        val THEME_TEXT_SIZE_SP = intPreferencesKey("theme_text_size_sp")
        val THEME_TEXT_BOLD = booleanPreferencesKey("theme_text_bold")
        val THEME_TEXT_SHADOW = booleanPreferencesKey("theme_text_shadow")
        val THEME_TEXT_COLOR_HEX = stringPreferencesKey("theme_text_color_hex")
        val THEME_TEXT_HIGH_CONTRAST = booleanPreferencesKey("theme_text_high_contrast")
        val THEME_HIDE_TEXT = booleanPreferencesKey("theme_hide_text")
        val ICON_PACK_STYLE = stringPreferencesKey("icon_pack_style")
        val EXTERNAL_ICON_PACK = stringPreferencesKey("external_icon_pack")
        val ICON_SIZE_DP = intPreferencesKey("icon_size_dp")
        val SHOW_LABELS_HOME = booleanPreferencesKey("show_labels_home")
        val SHOW_DOCK_LABELS = booleanPreferencesKey("show_dock_labels")
        val SHOW_SEARCH_BAR_LABELS = booleanPreferencesKey("show_search_bar_labels")
        val ICON_LABEL_USE_THEME = booleanPreferencesKey("icon_label_use_theme")
        val ICON_LABEL_FONT_PRESET = stringPreferencesKey("icon_label_font_preset")
        val ICON_LABEL_SIZE_SP = intPreferencesKey("icon_label_size_sp")
        val ICON_LABEL_BOLD = booleanPreferencesKey("icon_label_bold")
        val ICON_LABEL_SHADOW = booleanPreferencesKey("icon_label_shadow")
        val ICON_LABEL_COLOR_HEX = stringPreferencesKey("icon_label_color_hex")
        val ICON_LABEL_HIGH_CONTRAST = booleanPreferencesKey("icon_label_high_contrast")
        val SHOW_LABELS_DRAWER = booleanPreferencesKey("show_labels_drawer")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val GRID_ROWS = intPreferencesKey("grid_rows")
        val HOME_LAYOUT_LOCKED = booleanPreferencesKey("home_layout_locked")
        val NOTIFICATION_DOTS = booleanPreferencesKey("notification_dots")
        val NOTIFICATION_BADGE_STYLE = stringPreferencesKey("notification_badge_style")
        val NOTIFICATION_BADGE_COLOR_HEX = stringPreferencesKey("notification_badge_color_hex")
        val NOTIFICATION_BADGE_AUTO_CLEAR = booleanPreferencesKey("notification_badge_auto_clear")
        val APP_BADGE_COUNTS_JSON = stringPreferencesKey("app_badge_counts_json")
        val PERSISTENT_SEARCH_BAR = booleanPreferencesKey("persistent_search_bar")
        val SEARCH_BAR_MODE = stringPreferencesKey("search_bar_mode")
        val SEARCH_BAR_STYLE = stringPreferencesKey("search_bar_style")
        val SEARCH_BAR_GOOGLE_ICON_MONOCHROME = booleanPreferencesKey("search_bar_google_icon_monochrome")
        val SEARCH_BAR_APP_ICON_COLOR_HEX = stringPreferencesKey("search_bar_app_icon_color_hex")
        val SEARCH_BAR_POSITION = stringPreferencesKey("search_bar_position")
        val SEARCH_BAR_BG_ENABLED = booleanPreferencesKey("search_bar_bg_enabled")
        val SEARCH_BAR_MATCH_DOCK = booleanPreferencesKey("search_bar_match_dock")
        val SEARCH_BAR_COLOR_HEX = stringPreferencesKey("search_bar_color_hex")
        val SEARCH_BAR_OPACITY = floatPreferencesKey("search_bar_opacity")
        val SEARCH_BAR_BLUR_DP = floatPreferencesKey("search_bar_blur_dp")
        val SEARCH_BAR_CORNER_RADIUS_DP = intPreferencesKey("search_bar_corner_radius_dp")
        val SEARCH_BAR_SHOW_BORDER = booleanPreferencesKey("search_bar_show_border")
        val SEARCH_BAR_BORDER_COLOR_HEX = stringPreferencesKey("search_bar_border_color_hex")
        val SEARCH_BAR_BORDER_WIDTH_DP = floatPreferencesKey("search_bar_border_width_dp")
        val SHOW_DRAWER_ARROW = booleanPreferencesKey("show_drawer_arrow")
        val SHOW_DOCK = booleanPreferencesKey("show_dock")
        val SHOW_DOCK_IN_DRAWER = booleanPreferencesKey("show_dock_in_drawer")
        val DOCK_STYLE = stringPreferencesKey("dock_style")
        val DOCK_COLUMNS = intPreferencesKey("dock_columns")
        val DOCK_ICON_SIZE_DP = intPreferencesKey("dock_icon_size_dp")
        val DOCK_ICON_SIZE_AUTO = booleanPreferencesKey("dock_icon_size_auto")
        val DOCK_WIDTH_PERCENT = intPreferencesKey("dock_width_percent")
        val DOCK_HEIGHT_DP = intPreferencesKey("dock_height_dp")
        val DOCK_BG_ENABLED = booleanPreferencesKey("dock_bg_enabled")
        val DOCK_BG_COLOR_HEX = stringPreferencesKey("dock_bg_color_hex")
        val DOCK_BG_OPACITY = floatPreferencesKey("dock_bg_opacity")
        val DOCK_BG_BLUR_DP = floatPreferencesKey("dock_bg_blur_dp")
        val DOCK_CORNER_RADIUS_DP = intPreferencesKey("dock_corner_radius_dp")
        val DOCK_SHOW_BORDER = booleanPreferencesKey("dock_show_border")
        val DOCK_BORDER_COLOR_HEX = stringPreferencesKey("dock_border_color_hex")
        val DOCK_BORDER_WIDTH_DP = floatPreferencesKey("dock_border_width_dp")
        val CLOCK_BG_ENABLED = booleanPreferencesKey("clock_bg_enabled")
        val CLOCK_BG_COLOR_HEX = stringPreferencesKey("clock_bg_color_hex")
        val CLOCK_BG_OPACITY = floatPreferencesKey("clock_bg_opacity")
        val CLOCK_BG_BLUR_DP = floatPreferencesKey("clock_bg_blur_dp")
        val WIDGET_CORNER_RADIUS_DP = intPreferencesKey("widget_corner_radius_dp")
        val WIDGET_SHOW_BORDER = booleanPreferencesKey("widget_show_border")
        val WIDGET_BORDER_COLOR_HEX = stringPreferencesKey("widget_border_color_hex")
        val WIDGET_BORDER_WIDTH_DP = floatPreferencesKey("widget_border_width_dp")
        val WIDGET_BG_OVERWRITE = booleanPreferencesKey("widget_bg_overwrite")
        val SEARCH_BAR_BG_OVERWRITE = booleanPreferencesKey("search_bar_bg_overwrite")
        val DOCK_BG_OVERWRITE = booleanPreferencesKey("dock_bg_overwrite")
        val SYNC_ALL_WIDGET_BACKGROUNDS = booleanPreferencesKey("sync_all_widget_backgrounds")
        val DRAWER_LAYOUT_MODE = stringPreferencesKey("drawer_layout_mode")
        val DRAWER_SCROLL_DIRECTION = stringPreferencesKey("drawer_scroll_direction")
        val DRAWER_GRID_COLUMNS = intPreferencesKey("drawer_grid_columns")
        val DRAWER_ICON_SIZE_DP = intPreferencesKey("drawer_icon_size_dp")
        val DRAWER_PADDING_DP = intPreferencesKey("drawer_padding_dp")
        val DRAWER_SEARCH_BOTTOM = booleanPreferencesKey("drawer_search_bottom")
        val DRAWER_SEARCH_BAR_BG_ENABLED = booleanPreferencesKey("drawer_search_bar_bg_enabled")
        val DRAWER_SEARCH_BAR_COLOR_HEX = stringPreferencesKey("drawer_search_bar_color_hex")
        val DRAWER_SEARCH_BAR_OPACITY = floatPreferencesKey("drawer_search_bar_opacity")
        val DRAWER_SEARCH_BAR_BLUR_DP = floatPreferencesKey("drawer_search_bar_blur_dp")
        val DRAWER_SEARCH_BAR_CORNER_RADIUS_DP = intPreferencesKey("drawer_search_bar_corner_radius_dp")
        val DRAWER_SEARCH_BAR_SHOW_BORDER = booleanPreferencesKey("drawer_search_bar_show_border")
        val DRAWER_SEARCH_BAR_BORDER_COLOR_HEX = stringPreferencesKey("drawer_search_bar_border_color_hex")
        val DRAWER_SEARCH_BAR_BORDER_WIDTH_DP = floatPreferencesKey("drawer_search_bar_border_width_dp")
        val DRAWER_REMEMBER_POSITION = booleanPreferencesKey("drawer_remember_position")
        val DRAWER_BG_ENABLED = booleanPreferencesKey("drawer_bg_enabled")
        val DRAWER_CUSTOM_BG = booleanPreferencesKey("drawer_custom_bg")
        val DRAWER_BG_COLOR_HEX = stringPreferencesKey("drawer_bg_color_hex")
        val DRAWER_BG_OPACITY = floatPreferencesKey("drawer_bg_opacity")
        val DRAWER_BG_BLUR_DP = floatPreferencesKey("drawer_bg_blur_dp")
        val DRAWER_BG_SHOW_BORDER = booleanPreferencesKey("drawer_bg_show_border")
        val DRAWER_BG_BORDER_WIDTH_DP = floatPreferencesKey("drawer_bg_border_width_dp")
        val DRAWER_BG_OVERWRITE = booleanPreferencesKey("drawer_bg_overwrite")
        val DRAWER_LABEL_USE_THEME = booleanPreferencesKey("drawer_label_use_theme")
        val DRAWER_LABEL_FONT_PRESET = stringPreferencesKey("drawer_label_font_preset")
        val DRAWER_LABEL_SIZE_SP = intPreferencesKey("drawer_label_size_sp")
        val DRAWER_LABEL_BOLD = booleanPreferencesKey("drawer_label_bold")
        val DRAWER_LABEL_SHADOW = booleanPreferencesKey("drawer_label_shadow")
        val DRAWER_LABEL_COLOR_HEX = stringPreferencesKey("drawer_label_color_hex")
        val DRAWER_LABEL_HIGH_CONTRAST = booleanPreferencesKey("drawer_label_high_contrast")
        val DRAWER_FOLDER_COLOR_HEX = stringPreferencesKey("drawer_folder_color_hex")
        val DRAWER_FOLDER_SIZE_SCALE = floatPreferencesKey("drawer_folder_size_scale")
        val DRAWER_FOLDER_PADDING_DP = intPreferencesKey("drawer_folder_padding_dp")
        val DRAWER_FOLDER_CORNER_RADIUS_DP = intPreferencesKey("drawer_folder_corner_radius_dp")
        val DRAWER_FOLDER_BG_ENABLED = booleanPreferencesKey("drawer_folder_bg_enabled")
        val DRAWER_FOLDER_CUSTOM_BG = booleanPreferencesKey("drawer_folder_custom_bg")
        val DRAWER_FOLDER_BG_OPACITY = floatPreferencesKey("drawer_folder_bg_opacity")
        val DRAWER_FOLDER_BG_BLUR_DP = floatPreferencesKey("drawer_folder_bg_blur_dp")
        val DRAWER_FOLDER_SHOW_BORDER = booleanPreferencesKey("drawer_folder_show_border")
        val DRAWER_FOLDER_BORDER_COLOR_HEX = stringPreferencesKey("drawer_folder_border_color_hex")
        val DRAWER_FOLDER_BORDER_WIDTH_DP = floatPreferencesKey("drawer_folder_border_width_dp")
        val DRAWER_FOLDER_BG_OVERWRITE = booleanPreferencesKey("drawer_folder_bg_overwrite")
        val DRAWER_CATEGORY_BG_ENABLED = booleanPreferencesKey("drawer_category_bg_enabled")
        val DRAWER_CATEGORY_BG_USE_WALLPAPER = booleanPreferencesKey("drawer_category_bg_use_wallpaper")
        val DRAWER_CATEGORY_BG_CUSTOM_WALLPAPER_URI = stringPreferencesKey("drawer_category_bg_custom_wallpaper_uri")
        val DRAWER_CATEGORY_BG_COLOR_HEX = stringPreferencesKey("drawer_category_bg_color_hex")
        val DRAWER_CATEGORY_BG_OPACITY = floatPreferencesKey("drawer_category_bg_opacity")
        val DRAWER_CATEGORY_BG_BLUR_DP = floatPreferencesKey("drawer_category_bg_blur_dp")
        val FULLSCREEN_FOLDER_BG_ENABLED = booleanPreferencesKey("fullscreen_folder_bg_enabled")
        val FULLSCREEN_FOLDER_USE_WALLPAPER = booleanPreferencesKey("fullscreen_folder_use_wallpaper")
        val FULLSCREEN_FOLDER_COLOR_HEX = stringPreferencesKey("fullscreen_folder_color_hex")
        val FULLSCREEN_FOLDER_BG_OPACITY = floatPreferencesKey("fullscreen_folder_bg_opacity")
        val FULLSCREEN_FOLDER_BG_BLUR_DP = floatPreferencesKey("fullscreen_folder_bg_blur_dp")
        val FULLSCREEN_FOLDER_CORNER_RADIUS_DP = intPreferencesKey("fullscreen_folder_corner_radius_dp")
        val FULLSCREEN_FOLDER_SHOW_BORDER = booleanPreferencesKey("fullscreen_folder_show_border")
        val FULLSCREEN_FOLDER_BORDER_COLOR_HEX = stringPreferencesKey("fullscreen_folder_border_color_hex")
        val FULLSCREEN_FOLDER_BORDER_WIDTH_DP = floatPreferencesKey("fullscreen_folder_border_width_dp")
        val HOME_FOLDER_OPEN_STYLE = stringPreferencesKey("home_folder_open_style")
        val WINDOW_FOLDER_WIDTH_PERCENT = intPreferencesKey("window_folder_width_percent")
        val WINDOW_FOLDER_HEIGHT_PERCENT = intPreferencesKey("window_folder_height_percent")
        val FULLSCREEN_FOLDER_WIDTH_PERCENT = intPreferencesKey("fullscreen_folder_width_percent")
        val FULLSCREEN_FOLDER_HEIGHT_PERCENT = intPreferencesKey("fullscreen_folder_height_percent")
        val NAV_AND_PAGE_DOTS_AUTO_INVERT = booleanPreferencesKey("nav_and_page_dots_auto_invert")
        val MATCH_UNTHEMED_ICON_SHAPE = booleanPreferencesKey("match_unthemed_icon_shape")
        val ICON_AUTOGEN_VERSION = intPreferencesKey("icon_autogen_version")
        val NAV_AND_PAGE_DOTS_COLOR_HEX = stringPreferencesKey("nav_and_page_dots_color_hex")
        val GOOGLE_SEARCH_HISTORY = stringPreferencesKey("google_search_history")
        val SWIPE_UP_ACTION = stringPreferencesKey("swipe_up_action")
        val SWIPE_DOWN_ACTION = stringPreferencesKey("swipe_down_action")
        val SWIPE_RIGHT_ACTION = stringPreferencesKey("swipe_right_action")
        val DOUBLE_TAP_ACTION = stringPreferencesKey("double_tap_action")
        val TWO_FINGER_SWIPE_UP_ACTION = stringPreferencesKey("two_finger_swipe_up_action")
        val TWO_FINGER_SWIPE_DOWN_ACTION = stringPreferencesKey("two_finger_swipe_down_action")
        val PINCH_IN_ACTION = stringPreferencesKey("pinch_in_action")
        val PINCH_OUT_ACTION = stringPreferencesKey("pinch_out_action")
        val QUICK_NOTE_TEXT = stringPreferencesKey("quick_note_text")
        val PINNED_HOME_KEYS = stringPreferencesKey("pinned_home_keys")
        val HOME_PAGES_JSON = stringPreferencesKey("home_pages_json")
        val HOME_FOLDERS_JSON = stringPreferencesKey("home_folders_json")
        val DRAWER_FOLDERS_JSON = stringPreferencesKey("drawer_folders_json")
        val DRAWER_FOLDERS_CUSTOMIZED = booleanPreferencesKey("drawer_folders_customized")
        val DRAWER_RECENT_CATEGORY_HIDDEN = booleanPreferencesKey("drawer_recent_category_hidden")
        val RECENT_APP_KEYS = stringPreferencesKey("recent_app_keys")
        val FEED_PLUGIN_ENABLED = booleanPreferencesKey("feed_plugin_enabled")
        val FEED_CONNECTION_MODE = stringPreferencesKey("feed_connection_mode")
        val DEFAULT_HOME_PAGE_INDEX = intPreferencesKey("default_home_page_index")
        val DOCK_KEYS = stringPreferencesKey("dock_keys")
        val HIDDEN_KEYS = stringPreferencesKey("hidden_keys")
        val WIDGETS_JSON = stringPreferencesKey("widgets_json")
        val APP_OVERRIDES_JSON = stringPreferencesKey("app_overrides_json")
        val INITIALIZED_DEFAULTS = booleanPreferencesKey("initialized_defaults")
        val CLOCK_WIDGET_SEEDED = booleanPreferencesKey("clock_widget_seeded")
        val ACTIVE_GLOBAL_STYLE_PRESET = stringPreferencesKey("active_global_style_preset")
        val UNIVERSAL_THEME_CUSTOM_STYLES_DIRTY = booleanPreferencesKey("universal_theme_custom_styles_dirty")
        val ACTIVE_SECTION_PRESETS = stringPreferencesKey("active_section_presets")
        val PRESET_LIST_SECTIONS = stringSetPreferencesKey("preset_list_sections")
        val SEPARATE_TABLET_LAYOUT_ENABLED = booleanPreferencesKey("separate_tablet_layout_enabled")
        val ACTIVE_LAYOUT_PROFILE = stringPreferencesKey("active_layout_profile")
        val PHONE_LAYOUT_SNAPSHOT_JSON = stringPreferencesKey("phone_layout_snapshot_json")
        val TABLET_LAYOUT_SNAPSHOT_JSON = stringPreferencesKey("tablet_layout_snapshot_json")
        val UNIVERSAL_BG_ENABLED = booleanPreferencesKey("universal_bg_enabled")
        val UNIVERSAL_BG_COLOR_HEX = stringPreferencesKey("universal_bg_color_hex")
        val UNIVERSAL_BG_OPACITY = floatPreferencesKey("universal_bg_opacity")
        val UNIVERSAL_BG_BLUR_DP = floatPreferencesKey("universal_bg_blur_dp")
        val UNIVERSAL_BG_CORNER_RADIUS_DP = intPreferencesKey("universal_bg_corner_radius_dp")
        val UNIVERSAL_BG_SHOW_BORDER = booleanPreferencesKey("universal_bg_show_border")
        val UNIVERSAL_BG_BORDER_COLOR_HEX = stringPreferencesKey("universal_bg_border_color_hex")
        val UNIVERSAL_BG_BORDER_WIDTH_DP = floatPreferencesKey("universal_bg_border_width_dp")
    }

    val preferencesFlow: Flow<LauncherPreferences> = context.launcherDataStore.data.map { prefs ->
        buildPreferences(prefs)
    }

    val savedProfilesFlow: Flow<List<ConfigProfile>> = context.launcherDataStore.data.map { prefs ->
        resolveEffectiveProfiles(prefs)
    }

    suspend fun syncSavedProfilesMirror() = withContext(Dispatchers.IO) {
        context.launcherDataStore.edit { prefs ->
            val raw = prefs[Keys.SAVED_PROFILES_JSON]
            val fromDataStore = parseConfigProfilesOrNull(raw)
            val fromDisk = readProfilesFromDisk()
            when {
                fromDataStore == null && !fromDisk.isNullOrEmpty() -> {
                    prefs[Keys.SAVED_PROFILES_JSON] = encodeConfigProfiles(fromDisk)
                }
                fromDataStore != null && fromDisk == null -> {
                    writeProfilesToDisk(fromDataStore)
                }
                fromDataStore != null && fromDataStore.isEmpty() && !fromDisk.isNullOrEmpty() && raw.isNullOrBlank() -> {
                    prefs[Keys.SAVED_PROFILES_JSON] = encodeConfigProfiles(fromDisk)
                }
            }
        }
        Unit
    }

    suspend fun update(transform: (LauncherPreferences) -> LauncherPreferences) = withContext(Dispatchers.IO) {
        context.launcherDataStore.edit { prefs ->
            val current = buildPreferences(prefs)
            val next = transform(current)
            val normalizedPages = next.effectiveHomePages
            val pageZero = normalizedPages.firstOrNull().orEmpty()
            if (!next.activeGlobalStylePreset.isNullOrBlank()) {
                prefs[Keys.ACTIVE_GLOBAL_STYLE_PRESET] = next.activeGlobalStylePreset
            } else {
                prefs[Keys.ACTIVE_GLOBAL_STYLE_PRESET] = "NONE"
            }
            prefs[Keys.UNIVERSAL_THEME_CUSTOM_STYLES_DIRTY] = next.universalThemeCustomStylesDirty
            if (next.activeSectionPresets.isNotEmpty()) {
                val sectionObj = JSONObject()
                next.activeSectionPresets.forEach { (sectionKey, presetId) ->
                    if (sectionKey.isNotBlank() && presetId.isNotBlank()) {
                        sectionObj.put(sectionKey, presetId)
                    }
                }
                prefs[Keys.ACTIVE_SECTION_PRESETS] = sectionObj.toString()
            } else {
                prefs.remove(Keys.ACTIVE_SECTION_PRESETS)
            }
            if (next.presetListSections.isNotEmpty()) {
                prefs[Keys.PRESET_LIST_SECTIONS] = next.presetListSections
            } else {
                prefs.remove(Keys.PRESET_LIST_SECTIONS)
            }
            prefs[Keys.UNIVERSAL_BG_ENABLED] = next.universalBackgroundEnabled
            if (next.universalBackgroundColorHex != null) {
                prefs[Keys.UNIVERSAL_BG_COLOR_HEX] = next.universalBackgroundColorHex.toString()
            } else {
                prefs.remove(Keys.UNIVERSAL_BG_COLOR_HEX)
            }
            prefs[Keys.UNIVERSAL_BG_OPACITY] = next.universalBackgroundOpacity
            prefs[Keys.UNIVERSAL_BG_BLUR_DP] = next.universalBackgroundBlurDp
            prefs[Keys.UNIVERSAL_BG_CORNER_RADIUS_DP] = next.universalBackgroundCornerRadiusDp
            prefs[Keys.UNIVERSAL_BG_SHOW_BORDER] = next.universalBackgroundShowBorder
            if (next.universalBackgroundBorderColorHex != null) {
                prefs[Keys.UNIVERSAL_BG_BORDER_COLOR_HEX] = next.universalBackgroundBorderColorHex.toString()
            } else {
                prefs.remove(Keys.UNIVERSAL_BG_BORDER_COLOR_HEX)
            }
            prefs[Keys.UNIVERSAL_BG_BORDER_WIDTH_DP] = next.universalBackgroundBorderWidthDp
            prefs[Keys.SEPARATE_TABLET_LAYOUT_ENABLED] = next.separateTabletLayoutEnabled
            prefs[Keys.ACTIVE_LAYOUT_PROFILE] = next.activeLayoutProfile.name
            val activeSnapshot = next.toLayoutSnapshot()
            val phoneToSave = if (next.activeLayoutProfile == DeviceLayoutProfile.PHONE) {
                activeSnapshot
            } else {
                next.phoneLayoutSnapshot
            }
            val tabletToSave = if (next.activeLayoutProfile == DeviceLayoutProfile.TABLET) {
                activeSnapshot
            } else {
                next.tabletLayoutSnapshot
            }
            if (phoneToSave != null) {
                prefs[Keys.PHONE_LAYOUT_SNAPSHOT_JSON] = encodeLayoutSnapshot(phoneToSave)
            } else {
                prefs.remove(Keys.PHONE_LAYOUT_SNAPSHOT_JSON)
            }
            if (tabletToSave != null) {
                prefs[Keys.TABLET_LAYOUT_SNAPSHOT_JSON] = encodeLayoutSnapshot(tabletToSave)
            } else {
                prefs.remove(Keys.TABLET_LAYOUT_SNAPSHOT_JSON)
            }
            prefs[Keys.APPEARANCE_HOME_SYNC_ENABLED] = next.appearanceHomeSyncEnabled
            prefs.remove(Keys.LEGACY_BACKGROUND_PROFILES_JSON)
            prefs[Keys.DRAWER_CATEGORY_SEARCH_SYNC_ENABLED] = next.drawerCategorySearchSyncEnabled
            prefs[Keys.INSTALL_NEW_APPS_TO_HOME_SCREEN] = next.installNewAppsToHomeScreen
            prefs[Keys.THEME_MODE] = next.themeMode.name
            prefs[Keys.ACCENT_PALETTE] = next.accentPalette.name
            prefs[Keys.DYNAMIC_COLOR_ENABLED] = next.dynamicColorEnabled
            prefs[Keys.TYPOGRAPHY_PRESET] = next.typographyPreset.name
            prefs[Keys.THEME_TEXT_SIZE_SP] = next.themeTextSizeSp
            prefs[Keys.THEME_TEXT_BOLD] = next.themeTextBold
            prefs[Keys.THEME_TEXT_SHADOW] = next.themeTextShadowEnabled
            prefs[Keys.THEME_TEXT_COLOR_HEX] = next.themeTextColorHex?.toString() ?: "AUTO"
            prefs[Keys.THEME_TEXT_HIGH_CONTRAST] = next.themeTextHighContrast
            prefs[Keys.THEME_HIDE_TEXT] = next.themeHideText
            prefs[Keys.WALLPAPER_STYLE] = next.wallpaperStyle.name
            if (next.customWallpaperUri != null) {
                prefs[Keys.CUSTOM_WALLPAPER_URI] = next.customWallpaperUri
            } else {
                prefs.remove(Keys.CUSTOM_WALLPAPER_URI)
            }
            prefs[Keys.ICON_PACK_STYLE] = next.iconPackStyle.name
            if (next.externalIconPackPackage != null) {
                prefs[Keys.EXTERNAL_ICON_PACK] = next.externalIconPackPackage
            } else {
                prefs.remove(Keys.EXTERNAL_ICON_PACK)
            }
            prefs[Keys.ICON_SIZE_DP] = next.iconSizeDp
            prefs[Keys.SHOW_LABELS_HOME] = next.showAppLabelsHome
            prefs[Keys.SHOW_DOCK_LABELS] = next.showDockLabels
            prefs[Keys.SHOW_SEARCH_BAR_LABELS] = next.showSearchBarLabels
            prefs[Keys.ICON_LABEL_USE_THEME] = next.iconLabelUseTheme
            prefs[Keys.ICON_LABEL_FONT_PRESET] = next.iconLabelFontPreset.name
            prefs[Keys.ICON_LABEL_SIZE_SP] = next.iconLabelSizeSp
            prefs[Keys.ICON_LABEL_BOLD] = next.iconLabelBold
            prefs[Keys.ICON_LABEL_SHADOW] = next.iconLabelShadowEnabled
            if (next.iconLabelColorHex != null) {
                prefs[Keys.ICON_LABEL_COLOR_HEX] = next.iconLabelColorHex.toString()
            } else {
                prefs.remove(Keys.ICON_LABEL_COLOR_HEX)
            }
            prefs[Keys.ICON_LABEL_HIGH_CONTRAST] = next.iconLabelHighContrast
            prefs[Keys.SHOW_LABELS_DRAWER] = next.showAppLabelsDrawer
            prefs[Keys.GRID_COLUMNS] = next.gridColumns
            prefs[Keys.GRID_ROWS] = next.gridRows
            prefs[Keys.HOME_LAYOUT_LOCKED] = next.homeLayoutLocked
            prefs[Keys.NOTIFICATION_DOTS] = next.notificationDotsEnabled
            prefs[Keys.NOTIFICATION_BADGE_STYLE] = next.notificationBadgeStyle.name
            if (next.notificationBadgeColorHex != null) {
                prefs[Keys.NOTIFICATION_BADGE_COLOR_HEX] = next.notificationBadgeColorHex.toString()
            } else {
                prefs.remove(Keys.NOTIFICATION_BADGE_COLOR_HEX)
            }
            prefs[Keys.NOTIFICATION_BADGE_AUTO_CLEAR] = next.notificationBadgeAutoClear
            prefs[Keys.APP_BADGE_COUNTS_JSON] = encodeAppBadgeCounts(next.appBadgeCounts)
            prefs[Keys.PERSISTENT_SEARCH_BAR] = next.persistentSearchBarEnabled
            prefs[Keys.SEARCH_BAR_MODE] = next.searchBarMode.name
            prefs[Keys.SEARCH_BAR_STYLE] = next.searchBarStyle.name
            prefs[Keys.SEARCH_BAR_GOOGLE_ICON_MONOCHROME] = next.searchBarGoogleIconMonochrome
            if (next.searchBarAppIconColorHex != null) {
                prefs[Keys.SEARCH_BAR_APP_ICON_COLOR_HEX] = next.searchBarAppIconColorHex.toString()
            } else {
                prefs.remove(Keys.SEARCH_BAR_APP_ICON_COLOR_HEX)
            }
            prefs[Keys.SEARCH_BAR_POSITION] = next.searchBarPosition.name
            prefs[Keys.SEARCH_BAR_BG_ENABLED] = next.searchBarBackgroundEnabled
            prefs[Keys.SEARCH_BAR_MATCH_DOCK] = next.searchBarMatchDock
            if (next.searchBarColorHex != null) {
                prefs[Keys.SEARCH_BAR_COLOR_HEX] = next.searchBarColorHex.toString()
            } else {
                prefs.remove(Keys.SEARCH_BAR_COLOR_HEX)
            }
            prefs[Keys.SEARCH_BAR_OPACITY] = next.searchBarOpacity
            prefs[Keys.SEARCH_BAR_BLUR_DP] = next.searchBarBlurDp
            prefs[Keys.SEARCH_BAR_CORNER_RADIUS_DP] = next.searchBarCornerRadiusDp.coerceIn(0, 36)
            prefs[Keys.SEARCH_BAR_SHOW_BORDER] = next.searchBarShowBorder
            if (next.searchBarBorderColorHex != null) {
                prefs[Keys.SEARCH_BAR_BORDER_COLOR_HEX] = next.searchBarBorderColorHex.toString()
            } else {
                prefs.remove(Keys.SEARCH_BAR_BORDER_COLOR_HEX)
            }
            prefs[Keys.SEARCH_BAR_BORDER_WIDTH_DP] = next.searchBarBorderWidthDp.coerceIn(0.5f, 5f)
            prefs[Keys.SEARCH_BAR_BG_OVERWRITE] = next.searchBarBackgroundOverwrite
            prefs[Keys.SHOW_DRAWER_ARROW] = next.showDrawerArrow
            prefs[Keys.SHOW_DOCK] = next.showDock
            prefs[Keys.SHOW_DOCK_IN_DRAWER] = next.showDockInDrawer
            prefs[Keys.DOCK_STYLE] = next.dockStyle.name
            prefs[Keys.DOCK_COLUMNS] = next.dockColumns.coerceIn(3, 12)
            prefs[Keys.DOCK_ICON_SIZE_DP] = next.dockIconSizeDp.coerceIn(36, 84)
            prefs[Keys.DOCK_ICON_SIZE_AUTO] = next.dockIconSizeAuto
            prefs[Keys.DOCK_WIDTH_PERCENT] = if (next.dockWidthPercent <= 0) 0 else next.dockWidthPercent.coerceIn(40, 100)
            prefs[Keys.DOCK_HEIGHT_DP] = if (next.dockHeightDp <= 0) 0 else next.dockHeightDp.coerceIn(52, 180)
            prefs[Keys.DOCK_BG_ENABLED] = next.dockBackgroundEnabled
            if (next.dockBackgroundColorHex != null) {
                prefs[Keys.DOCK_BG_COLOR_HEX] = next.dockBackgroundColorHex.toString()
            } else {
                prefs.remove(Keys.DOCK_BG_COLOR_HEX)
            }
            prefs[Keys.DOCK_BG_OPACITY] = next.dockBackgroundOpacity
            prefs[Keys.DOCK_BG_BLUR_DP] = next.dockBackgroundBlurDp
            prefs[Keys.DOCK_CORNER_RADIUS_DP] = next.dockCornerRadiusDp.coerceIn(0, 36)
            prefs[Keys.DOCK_SHOW_BORDER] = next.dockShowBorder
            if (next.dockBorderColorHex != null) {
                prefs[Keys.DOCK_BORDER_COLOR_HEX] = next.dockBorderColorHex.toString()
            } else {
                prefs.remove(Keys.DOCK_BORDER_COLOR_HEX)
            }
            prefs[Keys.DOCK_BORDER_WIDTH_DP] = next.dockBorderWidthDp.coerceIn(0.5f, 5f)
            prefs[Keys.DOCK_BG_OVERWRITE] = next.dockBackgroundOverwrite
            prefs[Keys.CLOCK_BG_ENABLED] = next.clockBackgroundEnabled
            if (next.clockBackgroundColorHex != null) {
                prefs[Keys.CLOCK_BG_COLOR_HEX] = next.clockBackgroundColorHex.toString()
            } else {
                prefs.remove(Keys.CLOCK_BG_COLOR_HEX)
            }
            prefs[Keys.CLOCK_BG_OPACITY] = next.clockBackgroundOpacity
            prefs[Keys.CLOCK_BG_BLUR_DP] = next.clockBackgroundBlurDp
            prefs[Keys.WIDGET_CORNER_RADIUS_DP] = next.widgetCornerRadiusDp.coerceIn(0, 36)
            prefs[Keys.WIDGET_SHOW_BORDER] = next.widgetShowBorder
            if (next.widgetBorderColorHex != null) {
                prefs[Keys.WIDGET_BORDER_COLOR_HEX] = next.widgetBorderColorHex.toString()
            } else {
                prefs.remove(Keys.WIDGET_BORDER_COLOR_HEX)
            }
            prefs[Keys.WIDGET_BORDER_WIDTH_DP] = next.widgetBorderWidthDp.coerceIn(0.5f, 5f)
            prefs[Keys.WIDGET_BG_OVERWRITE] = next.widgetBackgroundOverwrite
            prefs[Keys.SYNC_ALL_WIDGET_BACKGROUNDS] = next.syncAllWidgetBackgrounds
            prefs[Keys.DRAWER_LAYOUT_MODE] = next.drawerLayoutMode.name
            prefs[Keys.DRAWER_SCROLL_DIRECTION] = next.drawerScrollDirection.name
            prefs[Keys.DRAWER_GRID_COLUMNS] = next.drawerGridColumns
            prefs[Keys.DRAWER_ICON_SIZE_DP] = next.drawerIconSizeDp
            prefs[Keys.DRAWER_PADDING_DP] = next.drawerPaddingDp.coerceIn(0, 32)
            prefs[Keys.DRAWER_SEARCH_BOTTOM] = next.drawerSearchAtBottom
            prefs[Keys.DRAWER_SEARCH_BAR_BG_ENABLED] = next.drawerSearchBarBackgroundEnabled
            if (next.drawerSearchBarColorHex != null) {
                prefs[Keys.DRAWER_SEARCH_BAR_COLOR_HEX] = next.drawerSearchBarColorHex.toString()
            } else {
                prefs.remove(Keys.DRAWER_SEARCH_BAR_COLOR_HEX)
            }
            prefs[Keys.DRAWER_SEARCH_BAR_OPACITY] = next.drawerSearchBarOpacity
            prefs[Keys.DRAWER_SEARCH_BAR_BLUR_DP] = next.drawerSearchBarBlurDp
            prefs[Keys.DRAWER_SEARCH_BAR_CORNER_RADIUS_DP] = next.drawerSearchBarCornerRadiusDp.coerceIn(0, 36)
            prefs[Keys.DRAWER_SEARCH_BAR_SHOW_BORDER] = next.drawerSearchBarShowBorder
            if (next.drawerSearchBarBorderColorHex != null) {
                prefs[Keys.DRAWER_SEARCH_BAR_BORDER_COLOR_HEX] = next.drawerSearchBarBorderColorHex.toString()
            } else {
                prefs.remove(Keys.DRAWER_SEARCH_BAR_BORDER_COLOR_HEX)
            }
            prefs[Keys.DRAWER_SEARCH_BAR_BORDER_WIDTH_DP] = next.drawerSearchBarBorderWidthDp.coerceIn(0.5f, 5f)
            prefs[Keys.DRAWER_REMEMBER_POSITION] = next.drawerRememberPosition
            prefs[Keys.DRAWER_BG_ENABLED] = next.drawerBackgroundEnabled
            prefs[Keys.DRAWER_CUSTOM_BG] = next.drawerCustomBackground
            if (next.drawerBackgroundColorHex != null) {
                prefs[Keys.DRAWER_BG_COLOR_HEX] = next.drawerBackgroundColorHex.toString()
            } else {
                prefs.remove(Keys.DRAWER_BG_COLOR_HEX)
            }
            prefs[Keys.DRAWER_BG_OPACITY] = next.drawerBackgroundOpacity
            prefs[Keys.DRAWER_BG_BLUR_DP] = next.drawerBackgroundBlurDp
            prefs[Keys.DRAWER_BG_SHOW_BORDER] = next.drawerBackgroundShowBorder
            prefs[Keys.DRAWER_BG_BORDER_WIDTH_DP] = next.drawerBackgroundBorderWidthDp.coerceIn(0.5f, 5f)
            prefs[Keys.DRAWER_BG_OVERWRITE] = next.drawerBackgroundOverwrite
            prefs[Keys.DRAWER_LABEL_USE_THEME] = next.drawerLabelUseTheme
            prefs[Keys.DRAWER_LABEL_FONT_PRESET] = next.drawerLabelFontPreset.name
            prefs[Keys.DRAWER_LABEL_SIZE_SP] = next.drawerLabelSizeSp
            prefs[Keys.DRAWER_LABEL_BOLD] = next.drawerLabelBold
            prefs[Keys.DRAWER_LABEL_SHADOW] = next.drawerLabelShadowEnabled
            if (next.drawerLabelColorHex != null) {
                prefs[Keys.DRAWER_LABEL_COLOR_HEX] = next.drawerLabelColorHex.toString()
            } else {
                prefs.remove(Keys.DRAWER_LABEL_COLOR_HEX)
            }
            prefs[Keys.DRAWER_LABEL_HIGH_CONTRAST] = next.drawerLabelHighContrast
            if (next.drawerFolderColorHex != null) {
                prefs[Keys.DRAWER_FOLDER_COLOR_HEX] = next.drawerFolderColorHex.toString()
            } else {
                prefs[Keys.DRAWER_FOLDER_COLOR_HEX] = "THEME"
            }
            prefs[Keys.DRAWER_FOLDER_SIZE_SCALE] = next.drawerFolderSizeScale
            prefs[Keys.DRAWER_FOLDER_PADDING_DP] = next.drawerFolderPaddingDp
            prefs[Keys.DRAWER_FOLDER_CORNER_RADIUS_DP] = next.drawerFolderCornerRadiusDp
            prefs[Keys.DRAWER_FOLDER_BG_ENABLED] = next.drawerFolderBackgroundEnabled
            prefs[Keys.DRAWER_FOLDER_CUSTOM_BG] = next.drawerFolderCustomBackground
            prefs[Keys.DRAWER_FOLDER_BG_OPACITY] = next.drawerFolderBackgroundOpacity
            prefs[Keys.DRAWER_FOLDER_BG_BLUR_DP] = next.drawerFolderBackgroundBlurDp
            prefs[Keys.DRAWER_FOLDER_SHOW_BORDER] = next.drawerFolderShowBorder
            if (next.drawerFolderBorderColorHex != null) {
                prefs[Keys.DRAWER_FOLDER_BORDER_COLOR_HEX] = next.drawerFolderBorderColorHex.toString()
            } else {
                prefs.remove(Keys.DRAWER_FOLDER_BORDER_COLOR_HEX)
            }
            prefs[Keys.DRAWER_FOLDER_BORDER_WIDTH_DP] = next.drawerFolderBorderWidthDp.coerceIn(0.5f, 5f)
            prefs[Keys.DRAWER_FOLDER_BG_OVERWRITE] = next.drawerFolderBackgroundOverwrite
            prefs[Keys.DRAWER_CATEGORY_BG_ENABLED] = next.drawerCategoryBgEnabled
            prefs[Keys.DRAWER_CATEGORY_BG_USE_WALLPAPER] = next.drawerCategoryBgUseWallpaper
            if (!next.drawerCategoryBgCustomWallpaperUri.isNullOrBlank()) {
                prefs[Keys.DRAWER_CATEGORY_BG_CUSTOM_WALLPAPER_URI] = next.drawerCategoryBgCustomWallpaperUri
            } else {
                prefs.remove(Keys.DRAWER_CATEGORY_BG_CUSTOM_WALLPAPER_URI)
            }
            if (next.drawerCategoryBgColorHex != null) {
                prefs[Keys.DRAWER_CATEGORY_BG_COLOR_HEX] = next.drawerCategoryBgColorHex.toString()
            } else {
                prefs.remove(Keys.DRAWER_CATEGORY_BG_COLOR_HEX)
            }
            prefs[Keys.DRAWER_CATEGORY_BG_OPACITY] = next.drawerCategoryBgOpacity.coerceIn(0f, 1f)
            prefs[Keys.DRAWER_CATEGORY_BG_BLUR_DP] = next.drawerCategoryBgBlurDp.coerceIn(0f, 24f)
            prefs[Keys.FULLSCREEN_FOLDER_BG_ENABLED] = next.fullscreenFolderBackgroundEnabled
            prefs[Keys.FULLSCREEN_FOLDER_USE_WALLPAPER] = next.fullscreenFolderUseWallpaper
            if (next.fullscreenFolderColorHex != null) {
                prefs[Keys.FULLSCREEN_FOLDER_COLOR_HEX] = next.fullscreenFolderColorHex.toString()
            } else {
                prefs.remove(Keys.FULLSCREEN_FOLDER_COLOR_HEX)
            }
            prefs[Keys.FULLSCREEN_FOLDER_BG_OPACITY] = next.fullscreenFolderBackgroundOpacity.coerceIn(0f, 1f)
            prefs[Keys.FULLSCREEN_FOLDER_BG_BLUR_DP] = next.fullscreenFolderBackgroundBlurDp.coerceIn(0f, 24f)
            prefs[Keys.FULLSCREEN_FOLDER_CORNER_RADIUS_DP] = next.fullscreenFolderCornerRadiusDp.coerceIn(0, 36)
            prefs[Keys.FULLSCREEN_FOLDER_SHOW_BORDER] = next.fullscreenFolderShowBorder
            if (next.fullscreenFolderBorderColorHex != null) {
                prefs[Keys.FULLSCREEN_FOLDER_BORDER_COLOR_HEX] = next.fullscreenFolderBorderColorHex.toString()
            } else {
                prefs.remove(Keys.FULLSCREEN_FOLDER_BORDER_COLOR_HEX)
            }
            prefs[Keys.FULLSCREEN_FOLDER_BORDER_WIDTH_DP] = next.fullscreenFolderBorderWidthDp.coerceIn(0.5f, 5f)
            prefs[Keys.HOME_FOLDER_OPEN_STYLE] = next.homeFolderOpenStyle.name
            prefs[Keys.WINDOW_FOLDER_WIDTH_PERCENT] = next.windowFolderWidthPercent.coerceIn(60, 100)
            prefs[Keys.WINDOW_FOLDER_HEIGHT_PERCENT] = next.windowFolderHeightPercent.coerceIn(35, 95)
            prefs[Keys.FULLSCREEN_FOLDER_WIDTH_PERCENT] = next.fullscreenFolderWidthPercent.coerceIn(65, 100)
            prefs[Keys.FULLSCREEN_FOLDER_HEIGHT_PERCENT] = next.fullscreenFolderHeightPercent.coerceIn(50, 100)
            prefs[Keys.NAV_AND_PAGE_DOTS_AUTO_INVERT] = next.navAndPageDotsAutoInvert
            prefs[Keys.MATCH_UNTHEMED_ICON_SHAPE] = next.matchUnthemedIconShape
            prefs[Keys.ICON_AUTOGEN_VERSION] = next.iconAutogenVersion
            if (next.navAndPageDotsColorHex != null) {
                prefs[Keys.NAV_AND_PAGE_DOTS_COLOR_HEX] = next.navAndPageDotsColorHex.toString()
            } else {
                prefs.remove(Keys.NAV_AND_PAGE_DOTS_COLOR_HEX)
            }
            prefs[Keys.GOOGLE_SEARCH_HISTORY] = encodeStringList(next.googleSearchHistory)
            prefs[Keys.SWIPE_UP_ACTION] = next.swipeUpAction.serialize()
            prefs[Keys.SWIPE_DOWN_ACTION] = next.swipeDownAction.serialize()
            prefs[Keys.SWIPE_RIGHT_ACTION] = next.swipeRightAction.serialize()
            prefs[Keys.DOUBLE_TAP_ACTION] = next.doubleTapAction.serialize()
            prefs[Keys.TWO_FINGER_SWIPE_UP_ACTION] = next.twoFingerSwipeUpAction.serialize()
            prefs[Keys.TWO_FINGER_SWIPE_DOWN_ACTION] = next.twoFingerSwipeDownAction.serialize()
            prefs[Keys.PINCH_IN_ACTION] = next.pinchInAction.serialize()
            prefs[Keys.PINCH_OUT_ACTION] = next.pinchOutAction.serialize()
            prefs[Keys.QUICK_NOTE_TEXT] = next.quickNoteText
            prefs[Keys.PINNED_HOME_KEYS] = encodeStringList(pageZero)
            prefs[Keys.HOME_PAGES_JSON] = encodeHomePages(normalizedPages)
            prefs[Keys.HOME_FOLDERS_JSON] = encodeHomeFolders(next.homeFolders)
            prefs[Keys.DRAWER_FOLDERS_JSON] = encodeDrawerFolders(next.drawerFolders)
            prefs[Keys.DRAWER_FOLDERS_CUSTOMIZED] = next.drawerFoldersCustomized
            prefs[Keys.DRAWER_RECENT_CATEGORY_HIDDEN] = next.drawerRecentCategoryHidden
            prefs[Keys.RECENT_APP_KEYS] = encodeStringList(next.recentAppKeys.take(12))
            prefs[Keys.FEED_PLUGIN_ENABLED] = next.feedPluginEnabled
            prefs[Keys.FEED_CONNECTION_MODE] = next.feedConnectionMode.name
            prefs[Keys.DEFAULT_HOME_PAGE_INDEX] = next.safeDefaultHomePageIndex
            prefs[Keys.DOCK_KEYS] = encodeStringList(next.dockKeys)
            prefs[Keys.HIDDEN_KEYS] = encodeStringList(next.hiddenKeys.toList())
            prefs[Keys.WIDGETS_JSON] = encodeWidgets(next.widgets)
            prefs[Keys.APP_OVERRIDES_JSON] = encodeOverrides(next.appOverrides)
            prefs[Keys.INITIALIZED_DEFAULTS] = next.initializedDefaults
            prefs[Keys.CLOCK_WIDGET_SEEDED] = next.clockWidgetSeeded
        }
        Unit
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        context.launcherDataStore.edit { prefs ->
            val preservedProfiles = resolveEffectiveProfiles(prefs)
            val preservedRaw = if (prefs[Keys.SAVED_PROFILES_JSON] != null || preservedProfiles.isNotEmpty()) {
                encodeConfigProfiles(preservedProfiles)
            } else {
                null
            }
            prefs.clear()
            if (preservedRaw != null) {
                prefs[Keys.SAVED_PROFILES_JSON] = preservedRaw
                writeProfilesToDisk(preservedProfiles)
            }
        }
        Unit
    }

    suspend fun saveConfigProfile(name: String): ConfigProfile = withContext(Dispatchers.IO) {
        val cleanName = name.trim().ifBlank { "Saved Profile" }
        var created = ConfigProfile(
            id = "cfg_${System.currentTimeMillis()}",
            name = cleanName,
            savedAtMs = System.currentTimeMillis(),
            snapshotJson = "{}"
        )
        context.launcherDataStore.edit { prefs ->
            val snapshot = encodeRawPreferencesMap(prefs)
            created = created.copy(snapshotJson = snapshot.toString())
            val existing = resolveEffectiveProfiles(prefs).toMutableList()
            existing.add(0, created)
            prefs[Keys.SAVED_PROFILES_JSON] = encodeConfigProfiles(existing)
            writeProfilesToDisk(existing)
        }
        created
    }

    suspend fun overwriteConfigProfile(profileId: String): Boolean = withContext(Dispatchers.IO) {
        var updated = false
        context.launcherDataStore.edit { prefs ->
            val existing = resolveEffectiveProfiles(prefs)
            val idx = existing.indexOfFirst { it.id == profileId }
            if (idx >= 0) {
                val snapshot = encodeRawPreferencesMap(prefs).toString()
                val next = existing.toMutableList()
                next[idx] = next[idx].copy(
                    savedAtMs = System.currentTimeMillis(),
                    snapshotJson = snapshot
                )
                prefs[Keys.SAVED_PROFILES_JSON] = encodeConfigProfiles(next)
                writeProfilesToDisk(next)
                updated = true
            }
        }
        updated
    }

    suspend fun applyConfigProfile(profileId: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            var appliedName: String? = null
            context.launcherDataStore.edit { prefs ->
                val existing = resolveEffectiveProfiles(prefs)
                val target = existing.firstOrNull { it.id == profileId }
                    ?: error("Profile not found")
                val entriesObj = JSONObject(target.snapshotJson)
                val encodedProfiles = encodeConfigProfiles(existing)
                prefs.clear()
                restoreRawPreferencesMap(prefs, entriesObj)
                prefs[Keys.SAVED_PROFILES_JSON] = encodedProfiles
                writeProfilesToDisk(existing)
                appliedName = target.name
            }
            appliedName ?: error("Profile not found")
        }
    }

    suspend fun deleteConfigProfile(profileId: String) = withContext(Dispatchers.IO) {
        context.launcherDataStore.edit { prefs ->
            val next = resolveEffectiveProfiles(prefs)
                .filterNot { it.id == profileId }
            prefs[Keys.SAVED_PROFILES_JSON] = encodeConfigProfiles(next)
            writeProfilesToDisk(next)
        }
        Unit
    }

    suspend fun exportFullBackupJson(): String = withContext(Dispatchers.IO) {
        var jsonOut = "{}"
        context.launcherDataStore.edit { prefs ->
            val savedProfiles = resolveEffectiveProfiles(prefs)
            val root = JSONObject().apply {
                put("format", BACKUP_FORMAT_ID)
                put("schemaVersion", BACKUP_SCHEMA_VERSION)
                put("exportedAtMs", System.currentTimeMillis())
                put("entries", encodeRawPreferencesMap(prefs))
                put("savedProfiles", JSONArray(encodeConfigProfiles(savedProfiles)))
            }
            jsonOut = root.toString(2)
        }
        jsonOut
    }

    suspend fun importFullBackupJson(rawJson: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = rawJson.trim()
            require(trimmed.isNotEmpty()) { "Backup file is empty." }
            val root = JSONObject(trimmed)
            val format = root.optString("format", "")
            require(format == BACKUP_FORMAT_ID || root.has("entries")) {
                "Invalid Still backup file."
            }
            val entriesObj = root.optJSONObject("entries")
                ?: error("Backup is missing configuration data.")
            var restoredCount = 0
            var importedProfilesCount = 0
            val importedProfiles = if (root.has("savedProfiles") && !root.isNull("savedProfiles")) {
                parseConfigProfilesOrNull(root.optJSONArray("savedProfiles")?.toString()) ?: emptyList()
            } else {
                null
            }
            context.launcherDataStore.edit { prefs ->
                val previousSavedProfiles = resolveEffectiveProfiles(prefs)
                val hadPreviousProfiles = prefs[Keys.SAVED_PROFILES_JSON] != null || previousSavedProfiles.isNotEmpty()
                prefs.clear()
                restoredCount = restoreRawPreferencesMap(prefs, entriesObj)
                if (importedProfiles != null) {
                    prefs[Keys.SAVED_PROFILES_JSON] = encodeConfigProfiles(importedProfiles)
                    writeProfilesToDisk(importedProfiles)
                    importedProfilesCount = importedProfiles.size
                } else if (hadPreviousProfiles) {
                    prefs[Keys.SAVED_PROFILES_JSON] = encodeConfigProfiles(previousSavedProfiles)
                    writeProfilesToDisk(previousSavedProfiles)
                }
            }
            require(restoredCount > 0 || importedProfilesCount > 0) {
                "Backup contained no recognizable settings."
            }
            restoredCount
        }
    }

    private fun buildPreferences(prefs: Preferences): LauncherPreferences {
        val legacyPageZero = parseHomeSlotList(prefs[Keys.PINNED_HOME_KEYS])
        val parsedPages = parseHomePages(prefs[Keys.HOME_PAGES_JSON])
            ?: listOf(legacyPageZero)
        val safePages = parsedPages.ifEmpty { listOf(emptyList()) }
        val defaultPageIdx = (prefs[Keys.DEFAULT_HOME_PAGE_INDEX] ?: 0).coerceIn(0, safePages.lastIndex)

        return LauncherPreferences(
            activeGlobalStylePreset = prefs[Keys.ACTIVE_GLOBAL_STYLE_PRESET]
                ?.takeIf { it.isNotBlank() && it != "NONE" },
            universalThemeCustomStylesDirty = prefs[Keys.UNIVERSAL_THEME_CUSTOM_STYLES_DIRTY] ?: false,
            activeSectionPresets = parseActiveSectionPresets(prefs[Keys.ACTIVE_SECTION_PRESETS]),
            presetListSections = prefs[Keys.PRESET_LIST_SECTIONS] ?: emptySet(),
            separateTabletLayoutEnabled = prefs[Keys.SEPARATE_TABLET_LAYOUT_ENABLED] ?: true,
            activeLayoutProfile = enumOrDefault(prefs[Keys.ACTIVE_LAYOUT_PROFILE], DeviceLayoutProfile.PHONE),
            phoneLayoutSnapshot = parseLayoutSnapshot(prefs[Keys.PHONE_LAYOUT_SNAPSHOT_JSON]),
            tabletLayoutSnapshot = parseLayoutSnapshot(prefs[Keys.TABLET_LAYOUT_SNAPSHOT_JSON]),
            appearanceHomeSyncEnabled = prefs[Keys.APPEARANCE_HOME_SYNC_ENABLED] ?: false,
            drawerCategorySearchSyncEnabled = prefs[Keys.DRAWER_CATEGORY_SEARCH_SYNC_ENABLED] ?: false,
            installNewAppsToHomeScreen = prefs[Keys.INSTALL_NEW_APPS_TO_HOME_SCREEN] ?: true,
            universalBackgroundEnabled = prefs[Keys.UNIVERSAL_BG_ENABLED] ?: true,
            universalBackgroundColorHex = prefs[Keys.UNIVERSAL_BG_COLOR_HEX]?.toLongOrNull(),
            universalBackgroundOpacity = prefs[Keys.UNIVERSAL_BG_OPACITY] ?: 0.34f,
            universalBackgroundBlurDp = prefs[Keys.UNIVERSAL_BG_BLUR_DP] ?: 10f,
            universalBackgroundCornerRadiusDp = (prefs[Keys.UNIVERSAL_BG_CORNER_RADIUS_DP] ?: 22).coerceIn(0, 36),
            universalBackgroundShowBorder = prefs[Keys.UNIVERSAL_BG_SHOW_BORDER] ?: true,
            universalBackgroundBorderColorHex = prefs[Keys.UNIVERSAL_BG_BORDER_COLOR_HEX]?.toLongOrNull(),
            universalBackgroundBorderWidthDp = (prefs[Keys.UNIVERSAL_BG_BORDER_WIDTH_DP] ?: 1.5f).coerceIn(0.5f, 5f),
            themeMode = enumOrDefault(prefs[Keys.THEME_MODE], ThemeMode.SYSTEM),
            accentPalette = enumOrDefault(prefs[Keys.ACCENT_PALETTE], AccentPalette.SAGE),
            dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR_ENABLED] ?: false,
            typographyPreset = enumOrDefault(prefs[Keys.TYPOGRAPHY_PRESET], TypographyPreset.GEOMETRIC_SANS),
            themeTextSizeSp = (prefs[Keys.THEME_TEXT_SIZE_SP] ?: 12).coerceIn(9, 18),
            themeTextBold = prefs[Keys.THEME_TEXT_BOLD] ?: false,
            themeTextShadowEnabled = prefs[Keys.THEME_TEXT_SHADOW] ?: true,
            themeTextColorHex = when (val rawTextColor = prefs[Keys.THEME_TEXT_COLOR_HEX]) {
                null -> 0xFFFFFFFFL
                "AUTO" -> null
                else -> rawTextColor.toLongOrNull() ?: 0xFFFFFFFFL
            },
            themeTextHighContrast = prefs[Keys.THEME_TEXT_HIGH_CONTRAST] ?: false,
            themeHideText = prefs[Keys.THEME_HIDE_TEXT] ?: false,
            wallpaperStyle = enumOrDefault(prefs[Keys.WALLPAPER_STYLE], WallpaperStyle.ALPINE_DAWN),
            customWallpaperUri = prefs[Keys.CUSTOM_WALLPAPER_URI],
            iconPackStyle = enumOrDefault(prefs[Keys.ICON_PACK_STYLE], IconPackStyle.SYSTEM),
            externalIconPackPackage = prefs[Keys.EXTERNAL_ICON_PACK],
            iconSizeDp = (prefs[Keys.ICON_SIZE_DP] ?: 52).coerceIn(40, 84),
            showAppLabelsHome = prefs[Keys.SHOW_LABELS_HOME] ?: true,
            showDockLabels = prefs[Keys.SHOW_DOCK_LABELS] ?: false,
            showSearchBarLabels = prefs[Keys.SHOW_SEARCH_BAR_LABELS] ?: true,
            iconLabelUseTheme = prefs[Keys.ICON_LABEL_USE_THEME] ?: true,
            iconLabelFontPreset = enumOrDefault(prefs[Keys.ICON_LABEL_FONT_PRESET], TypographyPreset.GEOMETRIC_SANS),
            iconLabelSizeSp = (prefs[Keys.ICON_LABEL_SIZE_SP] ?: 12).coerceIn(9, 18),
            iconLabelBold = prefs[Keys.ICON_LABEL_BOLD] ?: false,
            iconLabelShadowEnabled = prefs[Keys.ICON_LABEL_SHADOW] ?: true,
            iconLabelColorHex = prefs[Keys.ICON_LABEL_COLOR_HEX]?.toLongOrNull(),
            iconLabelHighContrast = prefs[Keys.ICON_LABEL_HIGH_CONTRAST] ?: false,
            showAppLabelsDrawer = prefs[Keys.SHOW_LABELS_DRAWER] ?: true,
            gridColumns = (prefs[Keys.GRID_COLUMNS] ?: 4).coerceIn(3, 8),
            gridRows = (prefs[Keys.GRID_ROWS] ?: 5).coerceIn(4, 8),
            homeLayoutLocked = prefs[Keys.HOME_LAYOUT_LOCKED] ?: false,
            notificationDotsEnabled = prefs[Keys.NOTIFICATION_DOTS] ?: false,
            notificationBadgeStyle = enumOrDefault(prefs[Keys.NOTIFICATION_BADGE_STYLE], NotificationBadgeStyle.DOT),
            notificationBadgeColorHex = prefs[Keys.NOTIFICATION_BADGE_COLOR_HEX]?.toLongOrNull(),
            notificationBadgeAutoClear = prefs[Keys.NOTIFICATION_BADGE_AUTO_CLEAR] ?: true,
            appBadgeCounts = parseAppBadgeCounts(prefs[Keys.APP_BADGE_COUNTS_JSON]),
            persistentSearchBarEnabled = prefs[Keys.PERSISTENT_SEARCH_BAR] ?: true,
            searchBarMode = enumOrDefault(prefs[Keys.SEARCH_BAR_MODE], SearchBarMode.GOOGLE_SEARCH),
            searchBarStyle = enumOrDefault(prefs[Keys.SEARCH_BAR_STYLE], SearchBarStyle.COMPACT_BAR),
            searchBarGoogleIconMonochrome = prefs[Keys.SEARCH_BAR_GOOGLE_ICON_MONOCHROME] ?: false,
            searchBarAppIconColorHex = prefs[Keys.SEARCH_BAR_APP_ICON_COLOR_HEX]?.toLongOrNull(),
            searchBarPosition = enumOrDefault(prefs[Keys.SEARCH_BAR_POSITION], SearchBarPosition.ABOVE_DOCK),
            searchBarBackgroundEnabled = prefs[Keys.SEARCH_BAR_BG_ENABLED] ?: true,
            searchBarMatchDock = prefs[Keys.SEARCH_BAR_MATCH_DOCK] ?: false,
            searchBarColorHex = prefs[Keys.SEARCH_BAR_COLOR_HEX]?.toLongOrNull(),
            searchBarOpacity = prefs[Keys.SEARCH_BAR_OPACITY] ?: 0.34f,
            searchBarBlurDp = prefs[Keys.SEARCH_BAR_BLUR_DP] ?: 10f,
            searchBarCornerRadiusDp = (prefs[Keys.SEARCH_BAR_CORNER_RADIUS_DP] ?: 22).coerceIn(0, 36),
            searchBarShowBorder = prefs[Keys.SEARCH_BAR_SHOW_BORDER] ?: true,
            searchBarBorderColorHex = prefs[Keys.SEARCH_BAR_BORDER_COLOR_HEX]?.toLongOrNull(),
            searchBarBorderWidthDp = (prefs[Keys.SEARCH_BAR_BORDER_WIDTH_DP] ?: 1.5f).coerceIn(0.5f, 5f),
            searchBarBackgroundOverwrite = prefs[Keys.SEARCH_BAR_BG_OVERWRITE] ?: false,
            showDrawerArrow = prefs[Keys.SHOW_DRAWER_ARROW] ?: true,
            showDock = prefs[Keys.SHOW_DOCK] ?: true,
            showDockInDrawer = prefs[Keys.SHOW_DOCK_IN_DRAWER] ?: true,
            dockStyle = enumOrDefault(prefs[Keys.DOCK_STYLE], DockStyle.ROUNDED),
            dockColumns = (prefs[Keys.DOCK_COLUMNS] ?: 5).coerceIn(3, 12),
            dockIconSizeDp = (prefs[Keys.DOCK_ICON_SIZE_DP] ?: (prefs[Keys.ICON_SIZE_DP] ?: 52)).coerceIn(36, 84),
            dockIconSizeAuto = prefs[Keys.DOCK_ICON_SIZE_AUTO] ?: true,
            dockWidthPercent = (prefs[Keys.DOCK_WIDTH_PERCENT] ?: 0).let { if (it <= 0) 0 else it.coerceIn(40, 100) },
            dockHeightDp = (prefs[Keys.DOCK_HEIGHT_DP] ?: 0).let { if (it <= 0) 0 else it.coerceIn(52, 180) },
            dockBackgroundEnabled = prefs[Keys.DOCK_BG_ENABLED] ?: true,
            dockBackgroundColorHex = prefs[Keys.DOCK_BG_COLOR_HEX]?.toLongOrNull(),
            dockBackgroundOpacity = prefs[Keys.DOCK_BG_OPACITY] ?: 0.34f,
            dockBackgroundBlurDp = prefs[Keys.DOCK_BG_BLUR_DP] ?: 10f,
            dockCornerRadiusDp = (prefs[Keys.DOCK_CORNER_RADIUS_DP] ?: 22).coerceIn(0, 36),
            dockShowBorder = prefs[Keys.DOCK_SHOW_BORDER] ?: true,
            dockBorderColorHex = prefs[Keys.DOCK_BORDER_COLOR_HEX]?.toLongOrNull(),
            dockBorderWidthDp = (prefs[Keys.DOCK_BORDER_WIDTH_DP] ?: 1.5f).coerceIn(0.5f, 5f),
            dockBackgroundOverwrite = prefs[Keys.DOCK_BG_OVERWRITE] ?: false,
            clockBackgroundEnabled = prefs[Keys.CLOCK_BG_ENABLED] ?: false,
            clockBackgroundColorHex = prefs[Keys.CLOCK_BG_COLOR_HEX]?.toLongOrNull(),
            clockBackgroundOpacity = prefs[Keys.CLOCK_BG_OPACITY] ?: 0.34f,
            clockBackgroundBlurDp = prefs[Keys.CLOCK_BG_BLUR_DP] ?: 10f,
            widgetCornerRadiusDp = (prefs[Keys.WIDGET_CORNER_RADIUS_DP] ?: 22).coerceIn(0, 36),
            widgetShowBorder = prefs[Keys.WIDGET_SHOW_BORDER] ?: false,
            widgetBorderColorHex = prefs[Keys.WIDGET_BORDER_COLOR_HEX]?.toLongOrNull(),
            widgetBorderWidthDp = (prefs[Keys.WIDGET_BORDER_WIDTH_DP] ?: 1.5f).coerceIn(0.5f, 5f),
            widgetBackgroundOverwrite = prefs[Keys.WIDGET_BG_OVERWRITE] ?: false,
            syncAllWidgetBackgrounds = prefs[Keys.SYNC_ALL_WIDGET_BACKGROUNDS] ?: false,
            drawerLayoutMode = enumOrDefault(prefs[Keys.DRAWER_LAYOUT_MODE], DrawerLayoutMode.CLEAN_GRID),
            drawerScrollDirection = enumOrDefault(prefs[Keys.DRAWER_SCROLL_DIRECTION], DrawerScrollDirection.VERTICAL),
            drawerGridColumns = normalizeDrawerColumns(prefs[Keys.DRAWER_GRID_COLUMNS] ?: 0),
            drawerIconSizeDp = (prefs[Keys.DRAWER_ICON_SIZE_DP] ?: 56).coerceIn(36, 84),
            drawerPaddingDp = (prefs[Keys.DRAWER_PADDING_DP] ?: 4).coerceIn(0, 32),
            drawerSearchAtBottom = prefs[Keys.DRAWER_SEARCH_BOTTOM] ?: false,
            drawerSearchBarBackgroundEnabled = prefs[Keys.DRAWER_SEARCH_BAR_BG_ENABLED] ?: true,
            drawerSearchBarColorHex = prefs[Keys.DRAWER_SEARCH_BAR_COLOR_HEX]?.toLongOrNull(),
            drawerSearchBarOpacity = (prefs[Keys.DRAWER_SEARCH_BAR_OPACITY] ?: 0.34f).coerceIn(0f, 1f),
            drawerSearchBarBlurDp = (prefs[Keys.DRAWER_SEARCH_BAR_BLUR_DP] ?: 10f).coerceIn(0f, 24f),
            drawerSearchBarCornerRadiusDp = (prefs[Keys.DRAWER_SEARCH_BAR_CORNER_RADIUS_DP] ?: 22).coerceIn(0, 36),
            drawerSearchBarShowBorder = prefs[Keys.DRAWER_SEARCH_BAR_SHOW_BORDER] ?: true,
            drawerSearchBarBorderColorHex = prefs[Keys.DRAWER_SEARCH_BAR_BORDER_COLOR_HEX]?.toLongOrNull(),
            drawerSearchBarBorderWidthDp = (prefs[Keys.DRAWER_SEARCH_BAR_BORDER_WIDTH_DP] ?: 1.5f).coerceIn(0.5f, 5f),
            drawerRememberPosition = prefs[Keys.DRAWER_REMEMBER_POSITION] ?: false,
            drawerBackgroundEnabled = prefs[Keys.DRAWER_BG_ENABLED] ?: true,
            drawerCustomBackground = prefs[Keys.DRAWER_CUSTOM_BG] ?: false,
            drawerBackgroundColorHex = prefs[Keys.DRAWER_BG_COLOR_HEX]?.toLongOrNull(),
            drawerBackgroundOpacity = (prefs[Keys.DRAWER_BG_OPACITY] ?: 0.25f).coerceIn(0f, 1f),
            drawerBackgroundBlurDp = (prefs[Keys.DRAWER_BG_BLUR_DP] ?: 10f).coerceIn(0f, 24f),
            drawerBackgroundShowBorder = prefs[Keys.DRAWER_BG_SHOW_BORDER] ?: false,
            drawerBackgroundBorderWidthDp = (prefs[Keys.DRAWER_BG_BORDER_WIDTH_DP] ?: 1.5f).coerceIn(0.5f, 5f),
            drawerBackgroundOverwrite = prefs[Keys.DRAWER_BG_OVERWRITE] ?: false,
            drawerLabelUseTheme = prefs[Keys.DRAWER_LABEL_USE_THEME] ?: true,
            drawerLabelFontPreset = enumOrDefault(prefs[Keys.DRAWER_LABEL_FONT_PRESET], TypographyPreset.GEOMETRIC_SANS),
            drawerLabelSizeSp = (prefs[Keys.DRAWER_LABEL_SIZE_SP] ?: 12).coerceIn(9, 18),
            drawerLabelBold = prefs[Keys.DRAWER_LABEL_BOLD] ?: false,
            drawerLabelShadowEnabled = prefs[Keys.DRAWER_LABEL_SHADOW] ?: false,
            drawerLabelColorHex = prefs[Keys.DRAWER_LABEL_COLOR_HEX]?.toLongOrNull(),
            drawerLabelHighContrast = prefs[Keys.DRAWER_LABEL_HIGH_CONTRAST] ?: false,
            drawerFolderColorHex = when (val rawFolderColor = prefs[Keys.DRAWER_FOLDER_COLOR_HEX]) {
                null -> 0xFFFFFFFFL
                "THEME" -> null
                else -> rawFolderColor.toLongOrNull()
            },
            drawerFolderSizeScale = (prefs[Keys.DRAWER_FOLDER_SIZE_SCALE] ?: 0.85f).coerceIn(0.65f, 1.10f),
            drawerFolderPaddingDp = (prefs[Keys.DRAWER_FOLDER_PADDING_DP] ?: 4).coerceIn(2, 24),
            drawerFolderCornerRadiusDp = (prefs[Keys.DRAWER_FOLDER_CORNER_RADIUS_DP] ?: 24).coerceIn(6, 50),
            drawerFolderBackgroundEnabled = prefs[Keys.DRAWER_FOLDER_BG_ENABLED] ?: true,
            drawerFolderCustomBackground = prefs[Keys.DRAWER_FOLDER_CUSTOM_BG] ?: false,
            drawerFolderBackgroundOpacity = (prefs[Keys.DRAWER_FOLDER_BG_OPACITY] ?: 0.34f).coerceIn(0f, 1f),
            drawerFolderBackgroundBlurDp = (prefs[Keys.DRAWER_FOLDER_BG_BLUR_DP] ?: 10f).coerceIn(0f, 24f),
            drawerFolderShowBorder = prefs[Keys.DRAWER_FOLDER_SHOW_BORDER] ?: true,
            drawerFolderBorderColorHex = prefs[Keys.DRAWER_FOLDER_BORDER_COLOR_HEX]?.toLongOrNull(),
            drawerFolderBorderWidthDp = (prefs[Keys.DRAWER_FOLDER_BORDER_WIDTH_DP] ?: 1.5f).coerceIn(0.5f, 5f),
            drawerFolderBackgroundOverwrite = prefs[Keys.DRAWER_FOLDER_BG_OVERWRITE] ?: false,
            drawerCategoryBgEnabled = prefs[Keys.DRAWER_CATEGORY_BG_ENABLED] ?: false,
            drawerCategoryBgUseWallpaper = prefs[Keys.DRAWER_CATEGORY_BG_USE_WALLPAPER] ?: false,
            drawerCategoryBgCustomWallpaperUri = prefs[Keys.DRAWER_CATEGORY_BG_CUSTOM_WALLPAPER_URI],
            drawerCategoryBgColorHex = prefs[Keys.DRAWER_CATEGORY_BG_COLOR_HEX]?.toLongOrNull(),
            drawerCategoryBgOpacity = (prefs[Keys.DRAWER_CATEGORY_BG_OPACITY] ?: 0f).coerceIn(0f, 1f),
            drawerCategoryBgBlurDp = (prefs[Keys.DRAWER_CATEGORY_BG_BLUR_DP] ?: 0f).coerceIn(0f, 24f),
            fullscreenFolderBackgroundEnabled = prefs[Keys.FULLSCREEN_FOLDER_BG_ENABLED] ?: false,
            fullscreenFolderUseWallpaper = prefs[Keys.FULLSCREEN_FOLDER_USE_WALLPAPER] ?: false,
            fullscreenFolderColorHex = prefs[Keys.FULLSCREEN_FOLDER_COLOR_HEX]?.toLongOrNull(),
            fullscreenFolderBackgroundOpacity = (prefs[Keys.FULLSCREEN_FOLDER_BG_OPACITY] ?: 0f).coerceIn(0f, 1f),
            fullscreenFolderBackgroundBlurDp = (prefs[Keys.FULLSCREEN_FOLDER_BG_BLUR_DP] ?: 0f).coerceIn(0f, 24f),
            fullscreenFolderCornerRadiusDp = (prefs[Keys.FULLSCREEN_FOLDER_CORNER_RADIUS_DP] ?: 0).coerceIn(0, 36),
            fullscreenFolderShowBorder = prefs[Keys.FULLSCREEN_FOLDER_SHOW_BORDER] ?: false,
            fullscreenFolderBorderColorHex = prefs[Keys.FULLSCREEN_FOLDER_BORDER_COLOR_HEX]?.toLongOrNull(),
            fullscreenFolderBorderWidthDp = (prefs[Keys.FULLSCREEN_FOLDER_BORDER_WIDTH_DP] ?: 1.5f).coerceIn(0.5f, 5f),
            homeFolderOpenStyle = enumOrDefault(prefs[Keys.HOME_FOLDER_OPEN_STYLE], HomeFolderOpenStyle.IMMERSIVE_FULL_SCREEN),
            windowFolderWidthPercent = (prefs[Keys.WINDOW_FOLDER_WIDTH_PERCENT] ?: 92).coerceIn(60, 100),
            windowFolderHeightPercent = (prefs[Keys.WINDOW_FOLDER_HEIGHT_PERCENT] ?: 72).coerceIn(35, 95),
            fullscreenFolderWidthPercent = (prefs[Keys.FULLSCREEN_FOLDER_WIDTH_PERCENT] ?: 100).coerceIn(65, 100),
            fullscreenFolderHeightPercent = (prefs[Keys.FULLSCREEN_FOLDER_HEIGHT_PERCENT] ?: 100).coerceIn(50, 100),
            navAndPageDotsAutoInvert = prefs[Keys.NAV_AND_PAGE_DOTS_AUTO_INVERT]
                ?: (prefs[Keys.NAV_AND_PAGE_DOTS_COLOR_HEX] == null),
            matchUnthemedIconShape = prefs[Keys.MATCH_UNTHEMED_ICON_SHAPE] ?: true,
            iconAutogenVersion = prefs[Keys.ICON_AUTOGEN_VERSION] ?: 0,
            navAndPageDotsColorHex = prefs[Keys.NAV_AND_PAGE_DOTS_COLOR_HEX]?.toLongOrNull(),
            googleSearchHistory = parseStringList(prefs[Keys.GOOGLE_SEARCH_HISTORY]),
            swipeUpAction = GestureBinding.parse(prefs[Keys.SWIPE_UP_ACTION], GestureBinding(GestureAction.OPEN_DRAWER)),
            swipeDownAction = GestureBinding.parse(prefs[Keys.SWIPE_DOWN_ACTION], GestureBinding(GestureAction.EXPAND_NOTIFICATIONS)),
            swipeRightAction = GestureBinding.parse(prefs[Keys.SWIPE_RIGHT_ACTION], GestureBinding(GestureAction.OPEN_GOOGLE_APP)),
            doubleTapAction = GestureBinding.parse(prefs[Keys.DOUBLE_TAP_ACTION], GestureBinding(GestureAction.NONE)),
            twoFingerSwipeUpAction = GestureBinding.parse(prefs[Keys.TWO_FINGER_SWIPE_UP_ACTION], GestureBinding(GestureAction.NONE)),
            twoFingerSwipeDownAction = GestureBinding.parse(prefs[Keys.TWO_FINGER_SWIPE_DOWN_ACTION], GestureBinding(GestureAction.NONE)),
            pinchInAction = GestureBinding.parse(prefs[Keys.PINCH_IN_ACTION], GestureBinding(GestureAction.NONE)),
            pinchOutAction = GestureBinding.parse(prefs[Keys.PINCH_OUT_ACTION], GestureBinding(GestureAction.NONE)),
            quickNoteText = prefs[Keys.QUICK_NOTE_TEXT] ?: "",
            pinnedHomeKeys = safePages.first(),
            homePages = safePages,
            homeFolders = parseHomeFolders(prefs[Keys.HOME_FOLDERS_JSON]),
            drawerFolders = parseDrawerFolders(prefs[Keys.DRAWER_FOLDERS_JSON]),
            drawerFoldersCustomized = prefs[Keys.DRAWER_FOLDERS_CUSTOMIZED] ?: false,
            drawerRecentCategoryHidden = prefs[Keys.DRAWER_RECENT_CATEGORY_HIDDEN] ?: false,
            recentAppKeys = parseStringList(prefs[Keys.RECENT_APP_KEYS]).take(12),
            feedPluginEnabled = prefs[Keys.FEED_PLUGIN_ENABLED] ?: true,
            feedConnectionMode = enumOrDefault(prefs[Keys.FEED_CONNECTION_MODE], FeedConnectionMode.AUTO),
            defaultHomePageIndex = defaultPageIdx,
            dockKeys = parseStringList(prefs[Keys.DOCK_KEYS]),
            hiddenKeys = parseStringList(prefs[Keys.HIDDEN_KEYS]).toSet(),
            widgets = run {
                val seeded = prefs[Keys.CLOCK_WIDGET_SEEDED] ?: false
                val rawWidgets = prefs[Keys.WIDGETS_JSON]
                if (rawWidgets == null && !seeded) {
                    listOf(defaultClockWidgetItem())
                } else {
                    parseWidgets(rawWidgets)
                }
            },
            appOverrides = parseOverrides(prefs[Keys.APP_OVERRIDES_JSON]),
            initializedDefaults = prefs[Keys.INITIALIZED_DEFAULTS] ?: false,
            clockWidgetSeeded = prefs[Keys.CLOCK_WIDGET_SEEDED] ?: false
        )
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw == null) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }

    private fun parseStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { index -> array.optString(index) }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    private fun parseHomeSlotList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            val slots = MutableList(array.length()) { index -> array.optString(index) }
            while (slots.isNotEmpty() && slots.last().isBlank()) {
                slots.removeAt(slots.lastIndex)
            }
            slots
        }.getOrDefault(emptyList())
    }

    private fun parseHomePages(raw: String?): List<List<String>>? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val outer = JSONArray(raw)
            List(outer.length()) { pIdx ->
                val pageArr = outer.optJSONArray(pIdx) ?: JSONArray()
                val slots = MutableList(pageArr.length()) { idx -> pageArr.optString(idx) }
                while (slots.isNotEmpty() && slots.last().isBlank()) {
                    slots.removeAt(slots.lastIndex)
                }
                slots
            }
        }.getOrNull()
    }

    private fun encodeHomePages(pages: List<List<String>>): String {
        val outer = JSONArray()
        pages.forEach { page ->
            val arr = JSONArray()
            page.forEach { arr.put(it) }
            outer.put(arr)
        }
        return outer.toString()
    }

    private fun encodeStringList(list: List<String>): String {
        val array = JSONArray()
        list.forEach { array.put(it) }
        return array.toString()
    }

    private fun parseWidgets(raw: String?): List<HomeWidgetItem> {
        if (raw == null) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val builtInName = obj.optString("builtInType", "").takeIf { it.isNotBlank() }
                    val builtIn = builtInName?.let { runCatching { BuiltInWidgetType.valueOf(it) }.getOrNull() }
                    val appWidgetId = if (obj.has("appWidgetId")) obj.optInt("appWidgetId") else null
                    val defaultOpacity = if (builtIn == BuiltInWidgetType.CLOCK) 0.48 else 0.72
                    val bgColorHex = if (obj.has("backgroundColorHex") && !obj.isNull("backgroundColorHex")) {
                        obj.optLong("backgroundColorHex")
                    } else {
                        null
                    }
                    val fontPresetName = obj.optString("fontPreset", "").takeIf { it.isNotBlank() }
                    val parsedFontPreset = fontPresetName?.let {
                        runCatching { TypographyPreset.valueOf(it) }.getOrNull()
                    }
                    val textColorHex = if (obj.has("textColorHex") && !obj.isNull("textColorHex")) {
                        obj.optLong("textColorHex")
                    } else {
                        null
                    }
                    val borderColorHex = if (obj.has("borderColorHex") && !obj.isNull("borderColorHex")) {
                        obj.optLong("borderColorHex")
                    } else {
                        null
                    }
                    val defaultRowSpan = 1
                    add(
                        HomeWidgetItem(
                            id = obj.optString("id", "w_$i"),
                            builtInType = builtIn,
                            appWidgetId = appWidgetId,
                            providerPackage = obj.optString("providerPackage", "").takeIf { it.isNotBlank() },
                            providerLabel = obj.optString("providerLabel", "").takeIf { it.isNotBlank() },
                            pageIndex = obj.optInt("pageIndex", 0).coerceAtLeast(0),
                            cellCol = obj.optInt("cellCol", 0).coerceIn(0, 7),
                            cellRow = obj.optInt("cellRow", (i * 2).coerceAtMost(4)).coerceIn(0, 7),
                            colSpan = obj.optInt("colSpan", 2).coerceIn(1, 8),
                            rowSpan = obj.optInt("rowSpan", defaultRowSpan).coerceIn(1, 8),
                            heightDp = obj.optInt("heightDp", if (builtIn == BuiltInWidgetType.CLOCK) 88 else 84),
                            widthFraction = obj.optDouble("widthFraction", 0.5).toFloat().coerceIn(0.20f, 1f),
                            backgroundEnabled = obj.optBoolean("backgroundEnabled", false),
                            backgroundColorHex = bgColorHex,
                            backgroundOpacity = obj.optDouble("backgroundOpacity", 0.34).toFloat().coerceIn(0f, 1f),
                            backgroundBlurDp = obj.optDouble("backgroundBlurDp", 18.0).toFloat().coerceIn(0f, 24f),
                            cornerRadiusDp = obj.optInt("cornerRadiusDp", 22).coerceIn(0, 36),
                            showBorder = obj.optBoolean("showBorder", false),
                            borderColorHex = borderColorHex,
                            borderWidthDp = obj.optDouble("borderWidthDp", 1.5).toFloat().coerceIn(0.5f, 5f),
                            fontPreset = parsedFontPreset,
                            textColorHex = textColorHex,
                            textSizeScale = obj.optDouble("textSizeScale", 1.0).toFloat().coerceIn(0.8f, 1.4f),
                            textBold = obj.optBoolean("textBold", false),
                            textShadowEnabled = obj.optBoolean("textShadowEnabled", false),
                            textHighContrast = obj.optBoolean("textHighContrast", false),
                            clockUse24Hour = obj.optBoolean("clockUse24Hour", true),
                            clockShowSeconds = obj.optBoolean("clockShowSeconds", false),
                            quickNoteCompleted = obj.optBoolean("quickNoteCompleted", false),
                            atAGlanceFocusMode = obj.optString("atAGlanceFocusMode", "Calm").ifBlank { "Calm" },
                            vitalsExpanded = obj.optBoolean("vitalsExpanded", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeWidgets(widgets: List<HomeWidgetItem>): String {
        val array = JSONArray()
        widgets.forEach { widget ->
            val obj = JSONObject()
            obj.put("id", widget.id)
            widget.builtInType?.let { obj.put("builtInType", it.name) }
            widget.appWidgetId?.let { obj.put("appWidgetId", it) }
            widget.providerPackage?.let { obj.put("providerPackage", it) }
            widget.providerLabel?.let { obj.put("providerLabel", it) }
            obj.put("pageIndex", widget.pageIndex)
            obj.put("cellCol", widget.cellCol)
            obj.put("cellRow", widget.cellRow)
            obj.put("colSpan", widget.colSpan)
            obj.put("rowSpan", widget.rowSpan)
            obj.put("heightDp", widget.heightDp)
            obj.put("widthFraction", widget.widthFraction.toDouble())
            obj.put("backgroundEnabled", widget.backgroundEnabled)
            widget.backgroundColorHex?.let { obj.put("backgroundColorHex", it) }
            obj.put("backgroundOpacity", widget.backgroundOpacity.toDouble())
            obj.put("backgroundBlurDp", widget.backgroundBlurDp.toDouble())
            obj.put("cornerRadiusDp", widget.cornerRadiusDp)
            obj.put("showBorder", widget.showBorder)
            widget.borderColorHex?.let { obj.put("borderColorHex", it) }
            obj.put("borderWidthDp", widget.borderWidthDp.toDouble())
            obj.put("fontPreset", widget.fontPreset?.name ?: "")
            widget.textColorHex?.let { obj.put("textColorHex", it) }
            obj.put("textSizeScale", widget.textSizeScale.toDouble())
            obj.put("textBold", widget.textBold)
            obj.put("textShadowEnabled", widget.textShadowEnabled)
            obj.put("textHighContrast", widget.textHighContrast)
            obj.put("clockUse24Hour", widget.clockUse24Hour)
            obj.put("clockShowSeconds", widget.clockShowSeconds)
            obj.put("quickNoteCompleted", widget.quickNoteCompleted)
            obj.put("atAGlanceFocusMode", widget.atAGlanceFocusMode)
            obj.put("vitalsExpanded", widget.vitalsExpanded)
            array.put(obj)
        }
        return array.toString()
    }

    private fun parseOverrides(raw: String?): Map<String, AppOverride> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val item = obj.getJSONObject(key)
                    put(
                        key,
                        AppOverride(
                            customLabel = item.optString("label", "").takeIf { it.isNotBlank() },
                            customGlyphName = item.optString("glyph", "").takeIf { it.isNotBlank() },
                            customTintHex = if (item.has("tint")) item.optLong("tint") else null,
                            customPackDrawableName = item.optString("packDrawable", "").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun encodeOverrides(overrides: Map<String, AppOverride>): String {
        val root = JSONObject()
        overrides.forEach { (key, value) ->
            val item = JSONObject()
            value.customLabel?.let { item.put("label", it) }
            value.customGlyphName?.let { item.put("glyph", it) }
            value.customTintHex?.let { item.put("tint", it) }
            value.customPackDrawableName?.let { item.put("packDrawable", it) }
            root.put(key, item)
        }
        return root.toString()
    }

    private fun parseAppBadgeCounts(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val pkg = keys.next()
                    val count = obj.optInt(pkg, 0)
                    if (pkg.isNotBlank() && count > 0) {
                        put(pkg, count.coerceAtMost(999))
                    }
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun encodeAppBadgeCounts(counts: Map<String, Int>): String {
        val obj = JSONObject()
        counts.forEach { (pkg, count) ->
            if (pkg.isNotBlank() && count > 0) {
                obj.put(pkg, count.coerceAtMost(999))
            }
        }
        return obj.toString()
    }

    private fun parseHomeFolders(raw: String?): Map<String, HomeFolderItem> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            buildMap {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val id = keys.next()
                    val obj = root.optJSONObject(id) ?: continue
                    val name = obj.optString("name", "Folder").ifBlank { "Folder" }
                    val appsArr = obj.optJSONArray("appKeys") ?: JSONArray()
                    val apps = List(appsArr.length()) { appsArr.optString(it) }.filter { it.isNotBlank() }
                    val colorHex = if (obj.has("colorHex") && !obj.isNull("colorHex")) obj.optLong("colorHex") else null
                    val openStyleRaw = obj.optString("openStyle", "").takeIf { it.isNotBlank() }
                    val openStyle = openStyleRaw?.let { runCatching { HomeFolderOpenStyle.valueOf(it) }.getOrNull() }
                    if (apps.isNotEmpty()) {
                        put(
                            id,
                            HomeFolderItem(
                                id = id,
                                name = name,
                                appKeys = apps,
                                colorHex = colorHex,
                                openStyle = openStyle
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun encodeHomeFolders(folders: Map<String, HomeFolderItem>): String {
        val root = JSONObject()
        folders.forEach { (id, folder) ->
            val obj = JSONObject()
            obj.put("name", folder.name)
            obj.put("appKeys", JSONArray(folder.appKeys))
            folder.colorHex?.let { obj.put("colorHex", it) }
            folder.openStyle?.let { obj.put("openStyle", it.name) }
            root.put(id, obj)
        }
        return root.toString()
    }

    private fun parseDrawerFolders(raw: String?): List<DrawerFolderItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id", "df_$i").ifBlank { "df_$i" }
                    val name = obj.optString("name", "Folder").ifBlank { "Folder" }
                    val appsArr = obj.optJSONArray("appKeys") ?: JSONArray()
                    val apps = List(appsArr.length()) { appsArr.optString(it) }.filter { it.isNotBlank() }
                    val colorHex = if (obj.has("colorHex") && !obj.isNull("colorHex")) obj.optLong("colorHex") else null
                    add(DrawerFolderItem(id = id, name = name, appKeys = apps, colorHex = colorHex))
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeDrawerFolders(folders: List<DrawerFolderItem>): String {
        val array = JSONArray()
        folders.forEach { folder ->
            val obj = JSONObject()
            obj.put("id", folder.id)
            obj.put("name", folder.name)
            obj.put("appKeys", JSONArray(folder.appKeys))
            folder.colorHex?.let { obj.put("colorHex", it) }
            array.put(obj)
        }
        return array.toString()
    }

    suspend fun updateDockIconSize(sizeDp: Int) {
        update { it.copy(dockIconSizeDp = sizeDp.coerceIn(36, 84)) }
    }

    suspend fun updateDockIconSizeAuto(auto: Boolean) {
        update { it.copy(dockIconSizeAuto = auto) }
    }

    suspend fun updateFeedPluginEnabled(enabled: Boolean) {
        update { it.copy(feedPluginEnabled = enabled) }
    }

    suspend fun updateFeedConnectionMode(mode: FeedConnectionMode) {
        update { it.copy(feedConnectionMode = mode) }
    }

    private fun encodeRawPreferencesMap(prefs: Preferences): JSONObject {
        val out = JSONObject()
        prefs.asMap().forEach { (key, value) ->
            val name = key.name
            if (name == Keys.SAVED_PROFILES_JSON.name || name == Keys.LEGACY_BACKGROUND_PROFILES_JSON.name) {
                return@forEach
            }
            val wrapped = when (value) {
                is Boolean -> JSONObject().put("t", "b").put("v", value)
                is Int -> JSONObject().put("t", "i").put("v", value)
                is Long -> JSONObject().put("t", "l").put("v", value)
                is Float -> JSONObject().put("t", "f").put("v", value.toDouble())
                is Double -> JSONObject().put("t", "f").put("v", value)
                is String -> JSONObject().put("t", "s").put("v", value)
                is Set<*> -> {
                    val arr = JSONArray()
                    value.filterIsInstance<String>().forEach { arr.put(it) }
                    JSONObject().put("t", "ss").put("v", arr)
                }
                else -> null
            }
            if (wrapped != null) {
                out.put(name, wrapped)
            }
        }
        return out
    }

    private fun restoreRawPreferencesMap(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        entries: JSONObject
    ): Int {
        var count = 0
        val keys = entries.keys()
        while (keys.hasNext()) {
            val name = keys.next()
            if (name == Keys.SAVED_PROFILES_JSON.name || name == Keys.LEGACY_BACKGROUND_PROFILES_JSON.name) {
                continue
            }
            val wrapped = entries.optJSONObject(name) ?: continue
            val type = wrapped.optString("t", "")
            when (type) {
                "b" -> if (wrapped.has("v")) {
                    prefs[booleanPreferencesKey(name)] = wrapped.optBoolean("v")
                    count++
                }
                "i" -> if (wrapped.has("v")) {
                    prefs[intPreferencesKey(name)] = wrapped.optInt("v")
                    count++
                }
                "l" -> if (wrapped.has("v")) {
                    prefs[androidx.datastore.preferences.core.longPreferencesKey(name)] = wrapped.optLong("v")
                    count++
                }
                "f" -> if (wrapped.has("v")) {
                    prefs[floatPreferencesKey(name)] = wrapped.optDouble("v").toFloat()
                    count++
                }
                "s" -> if (wrapped.has("v") && !wrapped.isNull("v")) {
                    prefs[stringPreferencesKey(name)] = wrapped.optString("v")
                    count++
                }
                "ss" -> {
                    val arr = wrapped.optJSONArray("v") ?: continue
                    val set = buildSet {
                        for (i in 0 until arr.length()) {
                            arr.optString(i).takeIf { it.isNotEmpty() }?.let(::add)
                        }
                    }
                    prefs[androidx.datastore.preferences.core.stringSetPreferencesKey(name)] = set
                    count++
                }
            }
        }
        return count
    }

    private fun savedProfilesMirrorFile(): File = File(context.filesDir, SAVED_PROFILES_FILE_NAME)

    private fun readProfilesFromDisk(): List<ConfigProfile>? {
        val file = savedProfilesMirrorFile()
        if (!file.exists()) return null
        return runCatching {
            parseConfigProfilesOrNull(file.readText(Charsets.UTF_8))
        }.getOrNull()
    }

    private fun writeProfilesToDisk(profiles: List<ConfigProfile>) {
        val encoded = encodeConfigProfiles(profiles)
        val target = savedProfilesMirrorFile()
        val temp = File(context.filesDir, "$SAVED_PROFILES_FILE_NAME.tmp")
        runCatching {
            target.parentFile?.mkdirs()
            temp.writeText(encoded, Charsets.UTF_8)
            if (!temp.renameTo(target)) {
                target.writeText(encoded, Charsets.UTF_8)
                temp.delete()
            }
        }.onFailure {
            runCatching { target.writeText(encoded, Charsets.UTF_8) }
            runCatching { temp.delete() }
        }
    }

    private fun resolveEffectiveProfiles(prefs: Preferences): List<ConfigProfile> {
        val fromDataStore = parseConfigProfilesOrNull(prefs[Keys.SAVED_PROFILES_JSON])
        if (fromDataStore != null) {
            return fromDataStore
        }
        return readProfilesFromDisk() ?: emptyList()
    }

    private fun encodeConfigProfiles(profiles: List<ConfigProfile>): String {
        val arr = JSONArray()
        for (p in profiles) {
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("savedAtMs", p.savedAtMs)
                    put("snapshotJson", p.snapshotJson)
                }
            )
        }
        return arr.toString()
    }

    private fun parseConfigProfilesOrNull(raw: String?): List<ConfigProfile>? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id", "").takeIf { it.isNotBlank() } ?: "cfg_$i"
                    val name = obj.optString("name", "").takeIf { it.isNotBlank() } ?: "Saved Profile"
                    val snapshot = obj.optString("snapshotJson", "{}")
                    if (snapshot.isBlank()) continue
                    val validSnapshot = runCatching { JSONObject(snapshot); true }.getOrDefault(false)
                    if (!validSnapshot) continue
                    add(
                        ConfigProfile(
                            id = id,
                            name = name,
                            savedAtMs = obj.optLong("savedAtMs", 0L),
                            snapshotJson = snapshot
                        )
                    )
                }
            }
        }.getOrNull()
    }

    companion object {
        const val BACKUP_FORMAT_ID = "still_launcher_backup"
        const val BACKUP_SCHEMA_VERSION = 1
        const val SAVED_PROFILES_FILE_NAME = "still_saved_profiles.json"
    }

    private fun encodeLayoutSnapshot(snapshot: FormFactorLayoutSnapshot): String {
        val pages = snapshot.effectiveHomePages
        return JSONObject().apply {
            put("gridColumns", snapshot.gridColumns.coerceIn(3, 8))
            put("gridRows", snapshot.gridRows.coerceIn(4, 8))
            put("iconSizeDp", snapshot.iconSizeDp.coerceIn(40, 84))
            put("dockColumns", snapshot.dockColumns.coerceIn(3, 12))
            put("dockIconSizeDp", snapshot.dockIconSizeDp.coerceIn(36, 84))
            put("dockIconSizeAuto", snapshot.dockIconSizeAuto)
            put("dockWidthPercent", if (snapshot.dockWidthPercent <= 0) 0 else snapshot.dockWidthPercent.coerceIn(40, 100))
            put("dockHeightDp", if (snapshot.dockHeightDp <= 0) 0 else snapshot.dockHeightDp.coerceIn(52, 180))
            put("drawerGridColumns", normalizeDrawerColumns(snapshot.drawerGridColumns))
            put("drawerIconSizeDp", snapshot.drawerIconSizeDp.coerceIn(40, 84))
            put("searchBarStyle", snapshot.searchBarStyle.name)
            put("searchBarPosition", snapshot.searchBarPosition.name)
            put("homePages", JSONArray(encodeHomePages(pages)))
            put("homeFolders", JSONObject(encodeHomeFolders(snapshot.homeFolders)))
            put("defaultHomePageIndex", snapshot.defaultHomePageIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0)))
            put("dockKeys", JSONArray(encodeStringList(snapshot.dockKeys)))
            put("widgets", JSONArray(encodeWidgets(snapshot.widgets)))
            put("clockWidgetSeeded", snapshot.clockWidgetSeeded)
        }.toString()
    }

    private fun parseLayoutSnapshot(raw: String?): FormFactorLayoutSnapshot? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val obj = JSONObject(raw)
            val pagesRaw = obj.optJSONArray("homePages")?.toString()
            val pages = parseHomePages(pagesRaw)?.ifEmpty { listOf(emptyList()) } ?: listOf(emptyList())
            val foldersRaw = obj.optJSONObject("homeFolders")?.toString()
            val dockRaw = obj.optJSONArray("dockKeys")?.toString()
            val widgetsRaw = obj.optJSONArray("widgets")?.toString()
            val seeded = obj.optBoolean("clockWidgetSeeded", false)
            val widgets = if (widgetsRaw == null && !seeded) {
                listOf(defaultClockWidgetItem())
            } else {
                parseWidgets(widgetsRaw)
            }
            FormFactorLayoutSnapshot(
                gridColumns = obj.optInt("gridColumns", 4).coerceIn(3, 8),
                gridRows = obj.optInt("gridRows", 5).coerceIn(4, 8),
                iconSizeDp = obj.optInt("iconSizeDp", 52).coerceIn(40, 84),
                dockColumns = obj.optInt("dockColumns", 5).coerceIn(3, 12),
                dockIconSizeDp = obj.optInt("dockIconSizeDp", 52).coerceIn(36, 84),
                dockIconSizeAuto = obj.optBoolean("dockIconSizeAuto", true),
                dockWidthPercent = obj.optInt("dockWidthPercent", 0).let { if (it <= 0) 0 else it.coerceIn(40, 100) },
                dockHeightDp = obj.optInt("dockHeightDp", 0).let { if (it <= 0) 0 else it.coerceIn(52, 180) },
                drawerGridColumns = normalizeDrawerColumns(obj.optInt("drawerGridColumns", 0)),
                drawerIconSizeDp = obj.optInt("drawerIconSizeDp", 56).coerceIn(40, 84),
                searchBarStyle = enumOrDefault(obj.optString("searchBarStyle", "").takeIf { it.isNotBlank() }, SearchBarStyle.COMPACT_BAR),
                searchBarPosition = enumOrDefault(obj.optString("searchBarPosition", "").takeIf { it.isNotBlank() }, SearchBarPosition.ABOVE_DOCK),
                pinnedHomeKeys = pages.firstOrNull().orEmpty(),
                homePages = pages,
                homeFolders = parseHomeFolders(foldersRaw),
                defaultHomePageIndex = obj.optInt("defaultHomePageIndex", 0).coerceIn(0, (pages.size - 1).coerceAtLeast(0)),
                dockKeys = parseStringList(dockRaw),
                widgets = widgets,
                clockWidgetSeeded = seeded
            )
        }.getOrNull()
    }

    private fun parseActiveSectionPresets(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val value = obj.optString(key)
                    if (key.isNotBlank() && value.isNotBlank()) {
                        put(key, value)
                    }
                }
            }
        }.getOrDefault(emptyMap())
    }
}
