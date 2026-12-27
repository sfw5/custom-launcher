package com.example.viewmodel

import android.app.Application
import android.app.WallpaperManager
import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppWidgetController
import com.example.data.InstalledAppsRepository
import com.example.data.PreferencesRepository
import com.example.data.StillNotificationListenerService
import com.example.data.SystemWidgetProviderItem
import com.example.model.AccentPalette
import com.example.ui.theme.WallpaperPalette
import com.example.ui.theme.WallpaperPaletteExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.model.AppKey
import com.example.model.AppOverride
import com.example.model.BuiltInWidgetType
import com.example.model.ConfigProfile
import com.example.model.DeviceLayoutProfile
import com.example.model.DockStyle
import com.example.model.DrawerFolderItem
import com.example.model.DrawerLayoutMode
import com.example.model.DrawerScrollDirection
import com.example.model.FeedConnectionMode
import com.example.model.ExternalIconPackInfo
import com.example.model.GestureBinding
import com.example.model.GlobalStylePreset
import com.example.model.HomeFolderItem
import com.example.model.HomeFolderOpenStyle
import com.example.model.HomeWidgetItem
import com.example.model.IconPackDrawableEntry
import com.example.model.IconPackStyle
import com.example.model.LauncherAppInfo
import com.example.model.LauncherPreferences
import com.example.model.NotificationBadgeStyle
import com.example.model.ResolvedWidgetBackdrop
import com.example.model.SavedCustomTheme
import com.example.model.SearchBarMode
import com.example.model.SearchBarPosition
import com.example.model.ThemeMode
import com.example.model.SearchBarStyle
import com.example.model.TypographyPreset
import com.example.model.UniversalBackdropTarget
import com.example.model.WallpaperStyle
import com.example.model.defaultClockWidgetItem
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.example.ui.screens.findRecentlyUpdatedApps

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val preferencesRepository = PreferencesRepository(application)
    private val appsRepository = InstalledAppsRepository(application)
    val widgetController = AppWidgetController(application)

    val preferences: StateFlow<LauncherPreferences> = combine(
        preferencesRepository.preferencesFlow,
        StillNotificationListenerService.liveNotificationCounts
    ) { prefs, liveCounts ->
        prefs.copy(appBadgeCounts = liveCounts)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = LauncherPreferences()
    )

    val savedProfiles: StateFlow<List<ConfigProfile>> = preferencesRepository.savedProfilesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    val savedCustomThemes: StateFlow<List<SavedCustomTheme>> = preferencesRepository.savedCustomThemesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    val installedApps: StateFlow<List<LauncherAppInfo>> = appsRepository.observeInstalledApps()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    private val _externalIconPacks = MutableStateFlow<List<ExternalIconPackInfo>>(emptyList())
    val externalIconPacks: StateFlow<List<ExternalIconPackInfo>> = _externalIconPacks.asStateFlow()

    private val _externalIconMap = MutableStateFlow<Map<String, Drawable>>(emptyMap())
    val externalIconMap: StateFlow<Map<String, Drawable>> = _externalIconMap.asStateFlow()

    private val _activeIconPackEntries = MutableStateFlow<List<IconPackDrawableEntry>>(emptyList())
    val activeIconPackEntries: StateFlow<List<IconPackDrawableEntry>> = _activeIconPackEntries.asStateFlow()

    private var loadedIconPackEntriesPackage: String? = null

    private val _availableSystemWidgets = MutableStateFlow<List<SystemWidgetProviderItem>>(emptyList())
    val availableSystemWidgets: StateFlow<List<SystemWidgetProviderItem>> = _availableSystemWidgets.asStateFlow()

    private val _homePressedEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val homePressedEvent: SharedFlow<Unit> = _homePressedEvent.asSharedFlow()

    private val _feedReconnectEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val feedReconnectEvent: SharedFlow<Unit> = _feedReconnectEvent.asSharedFlow()

    fun requestFeedReconnect() {
        _feedReconnectEvent.tryEmit(Unit)
    }

    private val _preferencesLoaded = MutableStateFlow(false)
    val preferencesLoaded: StateFlow<Boolean> = _preferencesLoaded.asStateFlow()

    @Volatile
    private var hasLoadedPersistedPreferences = false

    @Volatile
    private var isHostStarted = false

    @Volatile
    private var wasHostStopped = false

    private val uiPositionPrefs = application.getSharedPreferences(
        "still_ui_position_state",
        android.content.Context.MODE_PRIVATE
    )

    @Volatile
    var lastSettingsTabName: String = uiPositionPrefs.getString("settings_last_tab", "HOME")
        ?.takeIf { it.isNotBlank() }
        ?: "HOME"
        private set

    private val settingsScrollPositions: MutableMap<String, Pair<Int, Int>> = run {
        val map = mutableMapOf<String, Pair<Int, Int>>()
        val raw = uiPositionPrefs.getString("settings_scroll_positions", null)
        if (!raw.isNullOrBlank()) {
            runCatching {
                val obj = org.json.JSONObject(raw)
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val pair = obj.optJSONArray(key)
                    if (pair != null && pair.length() >= 2) {
                        map[key] = pair.optInt(0, 0).coerceAtLeast(0) to pair.optInt(1, 0).coerceAtLeast(0)
                    }
                }
            }
        }
        map
    }

    private val settingsExpandedSections: MutableMap<String, Boolean> = run {
        val map = mutableMapOf<String, Boolean>()
        val raw = uiPositionPrefs.getString("settings_expanded_sections", null)
        if (!raw.isNullOrBlank()) {
            runCatching {
                val obj = org.json.JSONObject(raw)
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    map[key] = obj.optBoolean(key, false)
                }
            }
        }
        map
    }

    @Volatile
    private var rememberedHomePageIndex: Int = uiPositionPrefs.getInt("home_page_index", -1)

    @Volatile
    private var rememberedDockPageIndex: Int = uiPositionPrefs.getInt("home_dock_page_index", 0).coerceAtLeast(0)

    fun saveSettingsPosition(tabName: String, firstVisibleIndex: Int, scrollOffset: Int) {
        val safeIndex = firstVisibleIndex.coerceAtLeast(0)
        val safeOffset = scrollOffset.coerceAtLeast(0)
        val newPos = safeIndex to safeOffset
        if (lastSettingsTabName == tabName && settingsScrollPositions[tabName] == newPos) return
        lastSettingsTabName = tabName
        settingsScrollPositions[tabName] = newPos
        val encoded = org.json.JSONObject().apply {
            settingsScrollPositions.forEach { (k, v) ->
                put(k, org.json.JSONArray().put(v.first).put(v.second))
            }
        }.toString()
        uiPositionPrefs.edit()
            .putString("settings_last_tab", tabName)
            .putString("settings_scroll_positions", encoded)
            .apply()
    }

    fun getSettingsScrollPosition(tabName: String): Pair<Int, Int> {
        return settingsScrollPositions[tabName] ?: (0 to 0)
    }

    fun setSettingsSectionExpanded(sectionTag: String, expanded: Boolean) {
        if (sectionTag.isBlank()) return
        if (settingsExpandedSections[sectionTag] == expanded) return
        settingsExpandedSections[sectionTag] = expanded
        val encoded = org.json.JSONObject().apply {
            settingsExpandedSections.forEach { (k, v) -> put(k, v) }
        }.toString()
        uiPositionPrefs.edit()
            .putString("settings_expanded_sections", encoded)
            .apply()
    }

    fun getSettingsSectionExpanded(sectionTag: String): Boolean? {
        return settingsExpandedSections[sectionTag]
    }

    fun saveHomePageIndex(pageIndex: Int) {
        val safePage = pageIndex.coerceAtLeast(0)
        if (rememberedHomePageIndex == safePage) return
        rememberedHomePageIndex = safePage
        uiPositionPrefs.edit()
            .putInt("home_page_index", safePage)
            .apply()
    }

    fun getRememberedHomePageIndex(): Int? {
        return rememberedHomePageIndex.takeIf { it >= 0 }
    }

    fun saveDockPageIndex(pageIndex: Int) {
        val safePage = pageIndex.coerceAtLeast(0)
        if (rememberedDockPageIndex == safePage) return
        rememberedDockPageIndex = safePage
        uiPositionPrefs.edit()
            .putInt("home_dock_page_index", safePage)
            .apply()
    }

    fun getRememberedDockPageIndex(): Int {
        return rememberedDockPageIndex
    }

    internal fun clearRememberedUiPositions() {
        lastSettingsTabName = "HOME"
        settingsScrollPositions.clear()
        settingsExpandedSections.clear()
        rememberedHomePageIndex = -1
        rememberedDockPageIndex = 0
        uiPositionPrefs.edit().clear().apply()
    }

    fun resetAllCustomAppIcons() = updatePref { prefs ->
        val updatedOverrides = buildMap {
            prefs.appOverrides.forEach { (key, ov) ->
                val cleaned = ov.copy(
                    customPackDrawableName = null,
                    customGlyphName = null,
                    customTintHex = null
                )
                if (!cleaned.customLabel.isNullOrBlank()) {
                    put(key, cleaned)
                }
            }
        }
        prefs.copy(appOverrides = updatedOverrides)
    }

    private val _wallpaperPalette = MutableStateFlow(
        WallpaperPaletteExtractor.extract(
            context = application,
            style = WallpaperStyle.ALPINE_DAWN,
            customWallpaperUri = null
        )
    )
    val wallpaperPalette: StateFlow<WallpaperPalette> = _wallpaperPalette.asStateFlow()

    private var wallpaperColorsListener: Any? = null

    init {
        // Ensure saved config profiles remain synced with durable backup storage across updates
        viewModelScope.launch {
            runCatching { preferencesRepository.syncSavedProfilesMirror() }
        }

        // Ensure live notification listener state matches system access on startup
        StillNotificationListenerService.syncAccessState(application)

        // Keep dynamic wallpaper palette synchronized with wallpaper selection and system wallpaper changes
        viewModelScope.launch {
            preferences
                .map { Triple(it.wallpaperStyle, it.customWallpaperUri, it.accentPalette) }
                .distinctUntilChanged()
                .collect { (style, customUri, accent) ->
                    val extracted = withContext(Dispatchers.IO) {
                        WallpaperPaletteExtractor.extract(
                            context = getApplication(),
                            style = style,
                            customWallpaperUri = customUri,
                            fallbackAccent = accent,
                            fallbackDark = preferences.value.themeMode == ThemeMode.DARK
                        )
                    }
                    _wallpaperPalette.value = extracted
                    val activePreset = activeGlobalStylePresetOrNull(preferences.value)
                    if (activePreset?.isDynamicWallpaperTheme == true) {
                        reapplyActiveDynamicWallpaperTheme(extracted)
                    }
                }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            val wm = runCatching { WallpaperManager.getInstance(application) }.getOrNull()
            val listener = WallpaperManager.OnColorsChangedListener { colors, which ->
                if (colors != null && (which and WallpaperManager.FLAG_SYSTEM) != 0) {
                    if (preferences.value.wallpaperStyle == WallpaperStyle.SYSTEM_LIVE) {
                        val extracted = WallpaperPaletteExtractor.fromWallpaperColors(colors)
                        _wallpaperPalette.value = extracted
                        val activePreset = activeGlobalStylePresetOrNull(preferences.value)
                        if (activePreset?.isDynamicWallpaperTheme == true) {
                            reapplyActiveDynamicWallpaperTheme(extracted)
                        }
                    }
                }
            }
            wallpaperColorsListener = listener
            runCatching {
                wm?.addOnColorsChangedListener(listener, Handler(Looper.getMainLooper()))
            }
        }

        // Seed initial default home & dock apps and default Clock widget once
        viewModelScope.launch {
            combine(installedApps, preferences) { apps, prefs -> apps to prefs }
                .collect { (apps, prefs) ->
                    val needsAppsSeed = !prefs.initializedDefaults && apps.size > 1
                    val needsClockSeed = !prefs.clockWidgetSeeded
                    if (needsAppsSeed || needsClockSeed) {
                        val defaultDock = if (needsAppsSeed) appsRepository.pickDefaultDockKeys(apps) else prefs.dockKeys
                        val defaultHome = if (needsAppsSeed) {
                            appsRepository.pickDefaultHomeKeys(apps, defaultDock, prefs.gridColumns)
                        } else {
                            prefs.pinnedHomeKeys
                        }
                        preferencesRepository.update { current ->
                            val hasClock = current.widgets.any { it.builtInType == BuiltInWidgetType.CLOCK }
                            val rawWidgets = if (!current.clockWidgetSeeded && !hasClock) {
                                val wb = resolveDefaultWidgetBackdrop(current)
                                val seededClock = defaultClockWidgetItem(pageIndex = 0).copy(
                                    backgroundEnabled = wb.backgroundEnabled,
                                    backgroundColorHex = wb.backgroundColorHex,
                                    backgroundOpacity = wb.backgroundOpacity,
                                    backgroundBlurDp = wb.backgroundBlurDp,
                                    cornerRadiusDp = wb.cornerRadiusDp,
                                    showBorder = wb.showBorder,
                                    borderColorHex = wb.borderColorHex,
                                    borderWidthDp = wb.borderWidthDp
                                )
                                listOf(seededClock) + current.widgets
                            } else {
                                current.widgets
                            }
                            val currentPages = current.effectiveHomePages.map { it.toMutableList() }.toMutableList()
                            if (currentPages[0].isEmpty() && needsAppsSeed) {
                                currentPages[0] = defaultHome.toMutableList()
                            }
                            val cols = current.gridColumns.coerceIn(3, 8)
                            val rows = current.gridRows.coerceIn(4, 8)
                            val resolvedWidgets = resolveWidgetOverlaps(rawWidgets, currentPages, cols, rows)
                            val trimmedPages = currentPages.map { trimTrailingBlankSlots(it) }
                            current.copy(
                                dockKeys = if (current.dockKeys.isEmpty() && needsAppsSeed) defaultDock else current.dockKeys,
                                pinnedHomeKeys = trimmedPages[0],
                                homePages = trimmedPages,
                                widgets = resolvedWidgets,
                                initializedDefaults = current.initializedDefaults || needsAppsSeed,
                                clockWidgetSeeded = true
                            )
                        }
                    }
                }
        }

        // Automatically add newly installed apps to the home screen if preference is enabled
        viewModelScope.launch {
            var previousKeys: Set<String>? = null
            installedApps.collect { apps ->
                if (apps.isEmpty()) return@collect
                val currentKeys = apps.map { it.key.serialized() }.toSet()
                val prev = previousKeys
                previousKeys = currentKeys
                if (prev != null) {
                    val currentPrefs = preferences.value
                    if (currentPrefs.installNewAppsToHomeScreen && currentPrefs.initializedDefaults) {
                        val newApps = apps.filter {
                            it.key.serialized() !in prev && !it.isInternalSettings
                        }
                        if (newApps.isNotEmpty()) {
                            val homeKeys = currentPrefs.effectiveHomePages.flatten().filter { it.isNotBlank() }.toSet() + currentPrefs.dockKeys.toSet()
                            newApps.forEach { newApp ->
                                if (newApp.key.serialized() !in homeKeys) {
                                    pinAppFromDrawerToHome(newApp.key)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Keep AppWidgetHost clean only AFTER real persisted preferences load from DataStore
        viewModelScope.launch {
            preferencesRepository.preferencesFlow
                .map { it.allReferencedAppWidgetIds() }
                .distinctUntilChanged()
                .collect { savedSystemIds ->
                    hasLoadedPersistedPreferences = true
                    _preferencesLoaded.value = true
                    widgetController.pruneOrphanedWidgets(savedSystemIds)
                    val invalidSavedIds = savedSystemIds.filter { widgetController.getProviderInfo(it) == null }.toSet()
                    if (invalidSavedIds.isNotEmpty()) {
                        invalidSavedIds.forEach { widgetController.deleteWidgetId(it) }
                        preferencesRepository.update { current ->
                            current.copy(
                                widgets = current.widgets.filterNot { it.appWidgetId in invalidSavedIds },
                                phoneLayoutSnapshot = current.phoneLayoutSnapshot?.copy(
                                    widgets = current.phoneLayoutSnapshot.widgets.filterNot { it.appWidgetId in invalidSavedIds }
                                ),
                                tabletLayoutSnapshot = current.tabletLayoutSnapshot?.copy(
                                    widgets = current.tabletLayoutSnapshot.widgets.filterNot { it.appWidgetId in invalidSavedIds }
                                )
                            )
                        }
                    } else if (isHostStarted) {
                        widgetController.startListening(savedSystemIds, allowPrune = true)
                    }
                }
        }

        // Automatically detect installed icon packs in real time
        viewModelScope.launch {
            appsRepository.observeExternalIconPacks().collect { packs ->
                _externalIconPacks.value = packs
                val activePkg = preferences.value.externalIconPackPackage
                if (!activePkg.isNullOrBlank() && packs.none { it.packageName == activePkg }) {
                    preferencesRepository.update { it.copy(externalIconPackPackage = null) }
                }
            }
        }

        // Load system widget providers
        viewModelScope.launch {
            _availableSystemWidgets.value = widgetController.getAvailableSystemWidgets()
        }

        // Reload icon map whenever externalIconPackPackage, appOverrides, matchUnthemedIconShape, or installedApps changes
        viewModelScope.launch {
            combine(
                preferences.map {
                    Triple(it.externalIconPackPackage, it.appOverrides, it.matchUnthemedIconShape)
                }.distinctUntilChanged(),
                installedApps
            ) { triple, appsList ->
                triple to appsList
            }.collect { (triple, appsList) ->
                val (packPkg, overrides, includeUnthemedBg) = triple
                if (!packPkg.isNullOrBlank()) {
                    _externalIconMap.value = appsRepository.loadExternalIconPackMap(
                        packPackage = packPkg,
                        installedAppsList = appsList,
                        appOverrides = overrides,
                        includeUnthemedBackground = includeUnthemedBg
                    )
                    if (loadedIconPackEntriesPackage != packPkg) {
                        loadedIconPackEntriesPackage = null
                        _activeIconPackEntries.value = emptyList()
                    }
                } else {
                        val systemOverrides = buildMap<String, Drawable> {
                            overrides.forEach { (serializedKey, ov) ->
                                val chosen = ov.customPackDrawableName ?: return@forEach
                                if (chosen.startsWith("system_app:")) {
                                    val srcKey = chosen.removePrefix("system_app:")
                                    val srcIcon = appsList.firstOrNull { it.key.serialized() == srcKey }?.icon
                                    val parsedKey = AppKey.parse(serializedKey)
                                    if (srcIcon != null && parsedKey != null) {
                                        put("ComponentInfo{${parsedKey.packageName}/${parsedKey.activityName}}", srcIcon)
                                        put(serializedKey, srcIcon)
                                    }
                                }
                            }
                        }
                        _externalIconMap.value = systemOverrides
                        if (loadedIconPackEntriesPackage != "__SYSTEM__") {
                            loadedIconPackEntriesPackage = null
                            _activeIconPackEntries.value = emptyList()
                        }
                    }
                }
        }
    }

    fun notifyHomeButtonPressed() {
        _homePressedEvent.tryEmit(Unit)
    }

    fun onSystemWallpaperChanged() {
        updatePref { prefs ->
            prefs.copy(wallpaperStyle = WallpaperStyle.SYSTEM_LIVE)
        }
    }

    fun loadActiveIconPackEntriesIfNeeded() {
        val packPkg = preferences.value.externalIconPackPackage
        if (packPkg.isNullOrBlank()) {
            val appsEntries = installedApps.value
                .filter { !it.isInternalSettings }
                .sortedBy { it.label.lowercase() }
                .map { app ->
                    IconPackDrawableEntry(
                        drawableName = "system_app:${app.key.serialized()}",
                        displayName = app.label,
                        drawable = app.icon
                    )
                }
            loadedIconPackEntriesPackage = "__SYSTEM__"
            _activeIconPackEntries.value = appsEntries
            return
        }
        if (loadedIconPackEntriesPackage == packPkg && _activeIconPackEntries.value.isNotEmpty()) {
            return
        }
        viewModelScope.launch {
            val entries = appsRepository.loadExternalIconPackEntries(packPkg)
            loadedIconPackEntriesPackage = packPkg
            _activeIconPackEntries.value = entries
        }
    }

    fun refreshExternalIconPacks() {
        viewModelScope.launch {
            val packs = appsRepository.discoverExternalIconPacks()
            _externalIconPacks.value = packs
            val activePkg = preferences.value.externalIconPackPackage
            if (!activePkg.isNullOrBlank() && packs.none { it.packageName == activePkg }) {
                preferencesRepository.update { it.copy(externalIconPackPackage = null) }
            }
        }
    }

    fun refreshSystemWidgets() {
        viewModelScope.launch {
            _availableSystemWidgets.value = widgetController.getAvailableSystemWidgets()
            _externalIconPacks.value = appsRepository.discoverExternalIconPacks()
        }
    }

    fun launchApp(
        app: LauncherAppInfo,
        sourceView: android.view.View? = null,
        sourceBounds: android.graphics.Rect? = null,
        onOpenSettings: () -> Unit
    ) {
        if (app.isInternalSettings || app.key == AppKey.STILL_SETTINGS) {
            onOpenSettings()
        } else {
            recordRecentAppLaunch(app.key.serialized())
            appsRepository.launchApp(app.key, sourceView, sourceBounds)
        }
    }

    private fun recordRecentAppLaunch(serializedKey: String) = updatePref { prefs ->
        val updated = buildList {
            add(serializedKey)
            prefs.recentAppKeys.forEach { existing ->
                if (existing != serializedKey && size < 12) add(existing)
            }
        }
        if (updated == prefs.recentAppKeys) prefs else prefs.copy(recentAppKeys = updated)
    }

    // --- Home Pages & Page Manager ---
    private fun trimTrailingBlankSlots(slots: MutableList<String>): List<String> {
        while (slots.isNotEmpty() && slots.last().isBlank()) {
            slots.removeAt(slots.lastIndex)
        }
        return slots
    }

    private fun isCellBlockedByWidget(
        pageIndex: Int,
        slotIndex: Int,
        cols: Int,
        rows: Int,
        widgets: List<HomeWidgetItem>
    ): Boolean {
        val col = slotIndex % cols
        val row = slotIndex / cols
        return widgets.any { w ->
            w.pageIndex == pageIndex && w.occupiesCell(col, row, cols, rows)
        }
    }

    private fun findFirstFreeAppSlotOrNull(
        pageIndex: Int,
        slots: List<String>,
        cols: Int,
        rows: Int,
        widgets: List<HomeWidgetItem>
    ): Int? {
        val capacity = cols * rows
        for (idx in 0 until capacity) {
            val occupied = slots.getOrNull(idx)?.isNotBlank() == true
            if (!occupied && !isCellBlockedByWidget(pageIndex, idx, cols, rows, widgets)) {
                return idx
            }
        }
        return null
    }

    private fun findFirstFreeAppSlot(
        pageIndex: Int,
        slots: List<String>,
        cols: Int,
        rows: Int,
        widgets: List<HomeWidgetItem>
    ): Int {
        val capacity = cols * rows
        return findFirstFreeAppSlotOrNull(pageIndex, slots, cols, rows, widgets)
            ?: (capacity - 1).coerceAtLeast(0)
    }

    fun addHomePage(insertAt: Int? = null, onAdded: (Int) -> Unit = {}) {
        viewModelScope.launch {
            var createdIndex = 0
            preferencesRepository.update { prefs ->
                val pages = prefs.effectiveHomePages.toMutableList()
                if (pages.size >= 9) {
                    createdIndex = pages.lastIndex
                    return@update prefs
                }
                val idx = (insertAt ?: pages.size).coerceIn(0, pages.size)
                pages.add(idx, emptyList())
                createdIndex = idx
                val shiftedWidgets = prefs.widgets.map { w ->
                    if (w.pageIndex >= idx) w.copy(pageIndex = w.pageIndex + 1) else w
                }
                val nextDefault = if (prefs.safeDefaultHomePageIndex >= idx && insertAt != null) {
                    (prefs.safeDefaultHomePageIndex + 1).coerceIn(0, pages.lastIndex)
                } else {
                    prefs.safeDefaultHomePageIndex.coerceIn(0, pages.lastIndex)
                }
                prefs.copy(
                    homePages = pages,
                    pinnedHomeKeys = pages.first(),
                    defaultHomePageIndex = nextDefault,
                    widgets = shiftedWidgets
                )
            }
            onAdded(createdIndex)
        }
    }

    fun removeHomePage(pageIndex: Int) {
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                val pages = prefs.effectiveHomePages.toMutableList()
                if (pages.size <= 1 || pageIndex !in pages.indices) return@update prefs
                val removedPage = pages.removeAt(pageIndex)
                val removedFolderIds = removedPage.mapNotNull { HomeFolderItem.folderIdFromSlot(it) }.toSet()
                val remainingFolders = prefs.homeFolders.filterKeys { it !in removedFolderIds }
                // Clean up system widget IDs on removed page only if the other form-factor profile doesn't still use them
                val otherProfileIds = prefs.otherProfileAppWidgetIds()
                val widgetsToRemove = prefs.widgets.filter { it.pageIndex == pageIndex }
                widgetsToRemove.forEach { w ->
                    w.appWidgetId?.takeIf { it !in otherProfileIds }?.let { widgetController.deleteWidgetId(it) }
                }
                val updatedWidgets = prefs.widgets
                    .filterNot { it.pageIndex == pageIndex }
                    .map { w -> if (w.pageIndex > pageIndex) w.copy(pageIndex = w.pageIndex - 1) else w }
                val nextDefault = when {
                    prefs.safeDefaultHomePageIndex == pageIndex -> (pageIndex - 1).coerceAtLeast(0)
                    prefs.safeDefaultHomePageIndex > pageIndex -> prefs.safeDefaultHomePageIndex - 1
                    else -> prefs.safeDefaultHomePageIndex
                }.coerceIn(0, pages.lastIndex)
                prefs.copy(
                    homePages = pages,
                    pinnedHomeKeys = pages.first(),
                    homeFolders = remainingFolders,
                    defaultHomePageIndex = nextDefault,
                    widgets = updatedWidgets
                )
            }
        }
    }

    fun moveHomePage(fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                val pages = prefs.effectiveHomePages.toMutableList()
                if (fromIndex !in pages.indices || toIndex !in pages.indices || fromIndex == toIndex) {
                    return@update prefs
                }
                val movedPage = pages.removeAt(fromIndex)
                pages.add(toIndex, movedPage)

                fun remapIndex(idx: Int): Int = when {
                    idx == fromIndex -> toIndex
                    fromIndex < toIndex && idx in (fromIndex + 1)..toIndex -> idx - 1
                    toIndex < fromIndex && idx in toIndex until fromIndex -> idx + 1
                    else -> idx
                }

                val remappedWidgets = prefs.widgets.map { w -> w.copy(pageIndex = remapIndex(w.pageIndex)) }
                val remappedDefault = remapIndex(prefs.safeDefaultHomePageIndex).coerceIn(0, pages.lastIndex)
                prefs.copy(
                    homePages = pages,
                    pinnedHomeKeys = pages.first(),
                    defaultHomePageIndex = remappedDefault,
                    widgets = remappedWidgets
                )
            }
        }
    }

    fun setDefaultHomePage(pageIndex: Int) {
        updatePref { prefs ->
            val clamped = pageIndex.coerceIn(0, (prefs.effectiveHomePages.size - 1).coerceAtLeast(0))
            prefs.copy(defaultHomePageIndex = clamped)
        }
    }

    fun togglePinToHome(appKey: AppKey, activePageIndex: Int = 0) {
        val raw = appKey.serialized()
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                val cols = prefs.gridColumns.coerceIn(3, 8)
                val rows = prefs.gridRows.coerceIn(4, 8)
                val pages = prefs.effectiveHomePages.map { it.toMutableList() }.toMutableList()
                val folders = prefs.homeFolders.toMutableMap()

                // Check direct home slot
                val existingPageIdx = pages.indexOfFirst { page -> raw in page }
                if (existingPageIdx >= 0) {
                    val slotIdx = pages[existingPageIdx].indexOf(raw)
                    if (slotIdx >= 0) {
                        pages[existingPageIdx][slotIdx] = ""
                        pages[existingPageIdx] = trimTrailingBlankSlots(pages[existingPageIdx]).toMutableList()
                    }
                    return@update prefs.copy(
                        homePages = pages,
                        pinnedHomeKeys = pages.first(),
                        homeFolders = folders
                    )
                }

                // Check inside any Home folder
                val folderEntry = folders.entries.firstOrNull { raw in it.value.appKeys }
                if (folderEntry != null) {
                    val updatedApps = folderEntry.value.appKeys.filterNot { it == raw }
                    val token = HomeFolderItem.folderSlotToken(folderEntry.key)
                    if (updatedApps.size <= 1) {
                        val replacement = updatedApps.firstOrNull().orEmpty()
                        folders.remove(folderEntry.key)
                        for (pIdx in pages.indices) {
                            val sIdx = pages[pIdx].indexOf(token)
                            if (sIdx >= 0) {
                                pages[pIdx][sIdx] = replacement
                                pages[pIdx] = trimTrailingBlankSlots(pages[pIdx]).toMutableList()
                            }
                        }
                    } else {
                        folders[folderEntry.key] = folderEntry.value.copy(appKeys = updatedApps)
                    }
                    return@update prefs.copy(
                        homePages = pages,
                        pinnedHomeKeys = pages.first(),
                        homeFolders = folders
                    )
                }

                // Otherwise pin to first free slot on active page
                val targetPage = activePageIndex.coerceIn(0, pages.lastIndex)
                val freeSlot = findFirstFreeAppSlot(targetPage, pages[targetPage], cols, rows, prefs.widgets)
                while (pages[targetPage].size <= freeSlot) {
                    pages[targetPage].add("")
                }
                pages[targetPage][freeSlot] = raw
                pages[targetPage] = trimTrailingBlankSlots(pages[targetPage]).toMutableList()
                prefs.copy(
                    homePages = pages,
                    pinnedHomeKeys = pages.first(),
                    homeFolders = folders
                )
            }
        }
    }

    fun removeAppFromHomePage(appKey: AppKey, pageIndex: Int) {
        val raw = appKey.serialized()
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                val pages = prefs.effectiveHomePages.map { it.toMutableList() }.toMutableList()
                val safePage = pageIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
                val page = pages.getOrNull(safePage) ?: return@update prefs
                var changed = false
                for (i in page.indices) {
                    if (page[i] == raw) {
                        page[i] = ""
                        changed = true
                    }
                }
                if (!changed) return@update prefs
                pages[safePage] = trimTrailingBlankSlots(page).toMutableList()
                prefs.copy(
                    homePages = pages,
                    pinnedHomeKeys = pages.first()
                )
            }
        }
    }

    fun pinAppToHomeAt(appKey: AppKey, targetIndex: Int? = null, pageIndex: Int = 0) {
        moveAppToHomePageSlot(
            appKey = appKey,
            pageIndex = pageIndex,
            targetSlot = targetIndex,
            removeFromDock = false,
            allowFolderMerge = true
        )
    }

    /**
     * Places an app dragged from the App Drawer onto the Home Screen.
     * - If dropped onto a free cell at [targetIndex], places it there.
     * - If dropped directly onto an existing app/folder when [allowMergeAtTarget] is true, merges into a folder.
     * - Otherwise (or if the target is blocked by a widget / null / page full), places it in the
     *   first free space available on [pageIndex], falling back to another page or creating a new page.
     */
    fun pinAppFromDrawerToHome(
        appKey: AppKey,
        pageIndex: Int = 0,
        targetIndex: Int? = null,
        allowMergeAtTarget: Boolean = false
    ) {
        val raw = appKey.serialized()
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                val cols = prefs.gridColumns.coerceIn(3, 8)
                val rows = prefs.gridRows.coerceIn(4, 8)
                val capacity = cols * rows
                val pages = prefs.effectiveHomePages.map { p ->
                    MutableList(capacity) { idx -> p.getOrNull(idx)?.takeIf { it.isNotBlank() } ?: "" }
                }.toMutableList()
                val folders = prefs.homeFolders.toMutableMap()

                val safePageIdx = pageIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0))

                // If app already sits on a Home page, remove from old slot when moving to a new free slot
                var fromPageIdx = -1
                var fromSlotIdx = -1
                for (pIdx in pages.indices) {
                    val sIdx = pages[pIdx].indexOf(raw)
                    if (sIdx >= 0) {
                        fromPageIdx = pIdx
                        fromSlotIdx = sIdx
                        break
                    }
                }

                // Check if user dropped directly onto a specific valid slot on safePageIdx
                val explicitSlot = targetIndex?.coerceIn(0, capacity - 1)
                if (explicitSlot != null && !isCellBlockedByWidget(safePageIdx, explicitSlot, cols, rows, prefs.widgets)) {
                    val occupant = pages[safePageIdx][explicitSlot]
                    if (occupant.isBlank()) {
                        if (fromPageIdx >= 0 && fromSlotIdx >= 0) {
                            pages[fromPageIdx][fromSlotIdx] = ""
                        }
                        pages[safePageIdx][explicitSlot] = raw
                        val trimmed = pages.map { trimTrailingBlankSlots(it) }
                        return@update prefs.copy(
                            homePages = trimmed,
                            pinnedHomeKeys = trimmed.first(),
                            homeFolders = folders,
                            hiddenKeys = prefs.hiddenKeys - raw
                        )
                    } else if (allowMergeAtTarget && occupant != raw) {
                        val occupantFolderId = HomeFolderItem.folderIdFromSlot(occupant)
                        if (occupantFolderId != null) {
                            val targetFolder = folders[occupantFolderId]
                            if (targetFolder != null) {
                                if (fromPageIdx >= 0 && fromSlotIdx >= 0) {
                                    pages[fromPageIdx][fromSlotIdx] = ""
                                }
                                if (raw !in targetFolder.appKeys) {
                                    folders[occupantFolderId] = targetFolder.copy(appKeys = targetFolder.appKeys + raw)
                                }
                                val trimmed = pages.map { trimTrailingBlankSlots(it) }
                                return@update prefs.copy(
                                    homePages = trimmed,
                                    pinnedHomeKeys = trimmed.first(),
                                    homeFolders = folders,
                                    hiddenKeys = prefs.hiddenKeys - raw
                                )
                            } else {
                                // Orphan/deleted folder token in an empty space -> overwrite cleanly
                                if (fromPageIdx >= 0 && fromSlotIdx >= 0) {
                                    pages[fromPageIdx][fromSlotIdx] = ""
                                }
                                pages[safePageIdx][explicitSlot] = raw
                                val trimmed = pages.map { trimTrailingBlankSlots(it) }
                                return@update prefs.copy(
                                    homePages = trimmed,
                                    pinnedHomeKeys = trimmed.first(),
                                    homeFolders = folders,
                                    hiddenKeys = prefs.hiddenKeys - raw
                                )
                            }
                        } else if (!isValidFolderMergeOccupant(occupant, raw, folders)) {
                            // Uninstalled/orphan app token in an empty space -> overwrite cleanly without creating a folder
                            if (fromPageIdx >= 0 && fromSlotIdx >= 0) {
                                pages[fromPageIdx][fromSlotIdx] = ""
                            }
                            pages[safePageIdx][explicitSlot] = raw
                            val trimmed = pages.map { trimTrailingBlankSlots(it) }
                            return@update prefs.copy(
                                homePages = trimmed,
                                pinnedHomeKeys = trimmed.first(),
                                homeFolders = folders,
                                hiddenKeys = prefs.hiddenKeys - raw
                            )
                        } else {
                            if (fromPageIdx >= 0 && fromSlotIdx >= 0) {
                                pages[fromPageIdx][fromSlotIdx] = ""
                            }
                            val newFolderId = "hf_${System.currentTimeMillis()}"
                            folders[newFolderId] = HomeFolderItem(
                                id = newFolderId,
                                name = "Folder",
                                appKeys = listOf(occupant, raw)
                            )
                            pages[safePageIdx][explicitSlot] = HomeFolderItem.folderSlotToken(newFolderId)
                            val trimmed = pages.map { trimTrailingBlankSlots(it) }
                            return@update prefs.copy(
                                homePages = trimmed,
                                pinnedHomeKeys = trimmed.first(),
                                homeFolders = folders,
                                hiddenKeys = prefs.hiddenKeys - raw
                            )
                        }
                    }
                }

                // Otherwise find the very first free space available starting on safePageIdx,
                // then remaining pages, or create a fresh page if all pages are full.
                var destPage = safePageIdx
                var destSlot = findFirstFreeAppSlotOrNull(safePageIdx, pages[safePageIdx], cols, rows, prefs.widgets)
                if (destSlot == null) {
                    for (pIdx in pages.indices) {
                        if (pIdx == safePageIdx) continue
                        val candidate = findFirstFreeAppSlotOrNull(pIdx, pages[pIdx], cols, rows, prefs.widgets)
                        if (candidate != null) {
                            destPage = pIdx
                            destSlot = candidate
                            break
                        }
                    }
                }
                if (destSlot == null && pages.size < 9) {
                    pages.add(MutableList(capacity) { "" })
                    destPage = pages.lastIndex
                    destSlot = 0
                }

                val finalSlot = destSlot ?: (capacity - 1).coerceAtLeast(0)
                if (fromPageIdx >= 0 && fromSlotIdx >= 0 && (fromPageIdx != destPage || fromSlotIdx != finalSlot)) {
                    pages[fromPageIdx][fromSlotIdx] = ""
                }
                pages[destPage][finalSlot] = raw
                val trimmed = pages.map { trimTrailingBlankSlots(it) }
                prefs.copy(
                    homePages = trimmed,
                    pinnedHomeKeys = trimmed.first(),
                    homeFolders = folders,
                    hiddenKeys = prefs.hiddenKeys - raw
                )
            }
        }
    }

    /**
     * Finds newly installed or recently updated apps that are not yet placed on any
     * home screen page (or dock) and pins them into free spaces on [pageIndex].
     * Returns the count of newly pinned apps.
     */
    fun addNewAppsToHome(pageIndex: Int = 0): Int {
        val currentApps = installedApps.value
        if (currentApps.isEmpty()) return 0
        val prefs = preferences.value
        val allHomeKeys = prefs.effectiveHomePages.flatten().filter { it.isNotBlank() }.toSet() + prefs.dockKeys.toSet()
        val recentApps = findRecentlyUpdatedApps(currentApps)
        val candidates = recentApps.filter { !it.isInternalSettings && it.key.serialized() !in allHomeKeys }
        val toAdd = if (candidates.isNotEmpty()) candidates else {
            currentApps.filter { !it.isInternalSettings && it.key.serialized() !in allHomeKeys }
                .sortedByDescending { maxOf(it.firstInstallTimeMs, it.lastUpdateTimeMs) }
                .take(4)
        }
        if (toAdd.isEmpty()) return 0
        toAdd.forEach { app ->
            pinAppFromDrawerToHome(app.key, pageIndex = pageIndex)
        }
        return toAdd.size
    }

    fun moveAppToHomeSlot(
        appKey: AppKey,
        targetSlot: Int? = null,
        removeFromDock: Boolean = true,
        pageIndex: Int = 0
    ) {
        moveAppToHomePageSlot(
            appKey = appKey,
            pageIndex = pageIndex,
            targetSlot = targetSlot,
            removeFromDock = removeFromDock,
            allowFolderMerge = true
        )
    }

    private fun isValidFolderMergeOccupant(
        occupant: String,
        raw: String,
        folders: Map<String, HomeFolderItem>
    ): Boolean {
        if (occupant.isBlank() || occupant == raw) return false
        val occupantFolderId = HomeFolderItem.folderIdFromSlot(occupant)
        if (occupantFolderId != null) return folders.containsKey(occupantFolderId)
        val knownApps = installedApps.value
        return knownApps.isEmpty() || knownApps.any { it.key.serialized() == occupant }
    }

    fun moveAppToHomePageSlot(
        appKey: AppKey,
        pageIndex: Int,
        targetSlot: Int? = null,
        removeFromDock: Boolean = true,
        allowFolderMerge: Boolean = false
    ) {
        val raw = appKey.serialized()
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                val cols = prefs.gridColumns.coerceIn(3, 8)
                val rows = prefs.gridRows.coerceIn(4, 8)
                val capacity = cols * rows
                val pages = prefs.effectiveHomePages.map { p ->
                    MutableList(capacity) { idx -> p.getOrNull(idx)?.takeIf { it.isNotBlank() } ?: "" }
                }.toMutableList()
                val folders = prefs.homeFolders.toMutableMap()

                val safePageIdx = pageIndex.coerceIn(0, 8)
                while (pages.size <= safePageIdx) {
                    pages.add(MutableList(capacity) { "" })
                }

                // Locate existing copy of this app on any Home page or inside a Home folder
                var fromPageIdx = -1
                var fromSlotIdx = -1
                for (pIdx in pages.indices) {
                    val sIdx = pages[pIdx].indexOf(raw)
                    if (sIdx >= 0) {
                        fromPageIdx = pIdx
                        fromSlotIdx = sIdx
                        break
                    }
                }
                val sourceFolderEntry = folders.entries.firstOrNull { raw in it.value.appKeys }

                val targetSlots = pages[safePageIdx]
                val desiredSlot = when {
                    targetSlot != null -> targetSlot.coerceIn(0, capacity - 1)
                    fromPageIdx == safePageIdx && fromSlotIdx >= 0 -> fromSlotIdx
                    else -> findFirstFreeAppSlot(safePageIdx, targetSlots, cols, rows, prefs.widgets)
                }

                val destIdx = if (isCellBlockedByWidget(safePageIdx, desiredSlot, cols, rows, prefs.widgets)) {
                    findFirstFreeAppSlot(safePageIdx, targetSlots, cols, rows, prefs.widgets)
                } else {
                    desiredSlot
                }

                if (fromPageIdx == safePageIdx && fromSlotIdx == destIdx) {
                    val updatedDock = if (removeFromDock) prefs.dockKeys.filterNot { it == raw } else prefs.dockKeys
                    val trimmedPages = pages.map { trimTrailingBlankSlots(it) }
                    return@update prefs.copy(
                        homePages = trimmedPages,
                        pinnedHomeKeys = trimmedPages.first(),
                        homeFolders = folders,
                        dockKeys = updatedDock,
                        hiddenKeys = prefs.hiddenKeys - raw
                    )
                }

                // Helper to remove raw from its source Home folder (dissolving if <= 1 app remains)
                fun detachFromSourceFolder() {
                    if (sourceFolderEntry == null) return
                    val currentFolder = folders[sourceFolderEntry.key] ?: return
                    val remaining = currentFolder.appKeys.filterNot { it == raw }
                    val token = HomeFolderItem.folderSlotToken(currentFolder.id)
                    if (remaining.size <= 1) {
                        val replacement = remaining.firstOrNull().orEmpty()
                        folders.remove(currentFolder.id)
                        for (pIdx in pages.indices) {
                            val sIdx = pages[pIdx].indexOf(token)
                            if (sIdx >= 0) {
                                pages[pIdx][sIdx] = replacement
                            }
                        }
                    } else {
                        folders[currentFolder.id] = currentFolder.copy(appKeys = remaining)
                    }
                }

                val occupant = targetSlots[destIdx]
                val occupantFolderId = HomeFolderItem.folderIdFromSlot(occupant)

                if (allowFolderMerge && targetSlot != null && occupantFolderId != null) {
                    // Drop onto an existing Home Folder -> add app into that folder
                    val targetFolder = folders[occupantFolderId]
                    if (targetFolder != null) {
                        if (sourceFolderEntry?.key != occupantFolderId) {
                            detachFromSourceFolder()
                        }
                        if (fromPageIdx >= 0 && fromSlotIdx >= 0) {
                            pages[fromPageIdx][fromSlotIdx] = ""
                        }
                        if (raw !in targetFolder.appKeys) {
                            folders[occupantFolderId] = targetFolder.copy(appKeys = targetFolder.appKeys + raw)
                        }
                    }
                } else if (allowFolderMerge && targetSlot != null && isValidFolderMergeOccupant(occupant, raw, folders)) {
                    // Drop onto another Home App -> create a new Home Folder combining both apps!
                    detachFromSourceFolder()
                    if (fromPageIdx >= 0 && fromSlotIdx >= 0) {
                        pages[fromPageIdx][fromSlotIdx] = ""
                    }
                    val newFolderId = "hf_${System.currentTimeMillis()}"
                    folders[newFolderId] = HomeFolderItem(
                        id = newFolderId,
                        name = "Folder",
                        appKeys = listOf(occupant, raw)
                    )
                    targetSlots[destIdx] = HomeFolderItem.folderSlotToken(newFolderId)
                } else {
                    // Empty slot, orphan/unrendered token, or non-merge placement: shift icons out of the way
                    detachFromSourceFolder()
                    if (fromPageIdx >= 0 && fromSlotIdx >= 0) {
                        pages[fromPageIdx][fromSlotIdx] = ""
                    }
                    if (occupant.isNotBlank() && !isValidFolderMergeOccupant(occupant, raw, folders)) {
                        targetSlots[destIdx] = ""
                    }
                    placeItemWithShift(
                        targetSlots = targetSlots,
                        item = raw,
                        destIdx = destIdx,
                        pageIdx = safePageIdx,
                        cols = cols,
                        rows = rows,
                        widgets = prefs.widgets
                    )
                }

                val updatedDock = if (removeFromDock) {
                    prefs.dockKeys.filterNot { it == raw }
                } else {
                    prefs.dockKeys
                }
                val trimmedPages = pages.map { trimTrailingBlankSlots(it) }
                prefs.copy(
                    homePages = trimmedPages,
                    pinnedHomeKeys = trimmedPages.first(),
                    homeFolders = folders,
                    dockKeys = updatedDock,
                    hiddenKeys = prefs.hiddenKeys - raw
                )
            }
        }
    }

    fun moveHomeFolderToSlot(folderId: String, pageIndex: Int, targetSlot: Int? = null) {
        val token = HomeFolderItem.folderSlotToken(folderId)
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                if (!prefs.homeFolders.containsKey(folderId)) return@update prefs
                val cols = prefs.gridColumns.coerceIn(3, 8)
                val rows = prefs.gridRows.coerceIn(4, 8)
                val capacity = cols * rows
                val pages = prefs.effectiveHomePages.map { p ->
                    MutableList(capacity) { idx -> p.getOrNull(idx)?.takeIf { it.isNotBlank() } ?: "" }
                }.toMutableList()
                val safePageIdx = pageIndex.coerceIn(0, 8)
                while (pages.size <= safePageIdx) {
                    pages.add(MutableList(capacity) { "" })
                }

                var fromPageIdx = -1
                var fromSlotIdx = -1
                for (pIdx in pages.indices) {
                    val sIdx = pages[pIdx].indexOf(token)
                    if (sIdx >= 0) {
                        fromPageIdx = pIdx
                        fromSlotIdx = sIdx
                        break
                    }
                }
                if (fromPageIdx < 0 || fromSlotIdx < 0) return@update prefs

                val desired = when {
                    targetSlot != null -> targetSlot.coerceIn(0, capacity - 1)
                    fromPageIdx == safePageIdx -> fromSlotIdx
                    else -> findFirstFreeAppSlot(safePageIdx, pages[safePageIdx], cols, rows, prefs.widgets)
                }
                val destIdx = if (isCellBlockedByWidget(safePageIdx, desired, cols, rows, prefs.widgets)) {
                    findFirstFreeAppSlot(safePageIdx, pages[safePageIdx], cols, rows, prefs.widgets)
                } else {
                    desired
                }

                if (fromPageIdx == safePageIdx && fromSlotIdx == destIdx) return@update prefs
                if (fromPageIdx >= 0 && fromSlotIdx >= 0) {
                    pages[fromPageIdx][fromSlotIdx] = ""
                }
                placeItemWithShift(
                    targetSlots = pages[safePageIdx],
                    item = token,
                    destIdx = destIdx,
                    pageIdx = safePageIdx,
                    cols = cols,
                    rows = rows,
                    widgets = prefs.widgets
                )

                val trimmedPages = pages.map { trimTrailingBlankSlots(it) }
                prefs.copy(
                    homePages = trimmedPages,
                    pinnedHomeKeys = trimmedPages.first()
                )
            }
        }
    }

    private fun placeItemWithShift(
        targetSlots: MutableList<String>,
        item: String,
        destIdx: Int,
        pageIdx: Int,
        cols: Int,
        rows: Int,
        widgets: List<HomeWidgetItem>
    ) {
        val occupant = targetSlots.getOrNull(destIdx).orEmpty()
        if (occupant.isBlank() || occupant == item) {
            if (destIdx in targetSlots.indices) {
                targetSlots[destIdx] = item
            }
            return
        }
        val capacity = cols * rows
        var freeIdx = -1
        // Search forward from destIdx + 1
        for (i in (destIdx + 1) until capacity) {
            if (targetSlots.getOrNull(i).isNullOrBlank() && !isCellBlockedByWidget(pageIdx, i, cols, rows, widgets)) {
                freeIdx = i
                break
            }
        }
        // If not found forward, search backward from destIdx - 1
        if (freeIdx == -1) {
            for (i in (destIdx - 1) downTo 0) {
                if (targetSlots.getOrNull(i).isNullOrBlank() && !isCellBlockedByWidget(pageIdx, i, cols, rows, widgets)) {
                    freeIdx = i
                    break
                }
            }
        }

        if (freeIdx != -1) {
            if (freeIdx > destIdx) {
                for (k in freeIdx downTo (destIdx + 1)) {
                    targetSlots[k] = targetSlots[k - 1]
                }
            } else {
                for (k in freeIdx until destIdx) {
                    targetSlots[k] = targetSlots[k + 1]
                }
            }
            targetSlots[destIdx] = item
        } else {
            targetSlots[destIdx] = item
        }
    }

    fun renameHomeFolder(folderId: String, newName: String) {
        val clean = newName.trim().ifBlank { "Folder" }
        updatePref { prefs ->
            val folder = prefs.homeFolders[folderId] ?: return@updatePref prefs
            prefs.copy(homeFolders = prefs.homeFolders + (folderId to folder.copy(name = clean)))
        }
    }

    fun setHomeFolderColor(folderId: String, colorHex: Long?) {
        updatePref { prefs ->
            val folder = prefs.homeFolders[folderId] ?: return@updatePref prefs
            prefs.copy(homeFolders = prefs.homeFolders + (folderId to folder.copy(colorHex = colorHex)))
        }
    }

    fun setHomeFolderOpenStyle(folderId: String, openStyle: HomeFolderOpenStyle) {
        updatePref { prefs ->
            val folder = prefs.homeFolders[folderId]
            val nextFolders = if (folder != null) {
                prefs.homeFolders + (folderId to folder.copy(openStyle = openStyle))
            } else {
                prefs.homeFolders
            }
            prefs.copy(
                homeFolderOpenStyle = openStyle,
                homeFolders = nextFolders
            )
        }
    }

    fun setWindowFolderWidthPercent(percent: Int) = updatePref {
        it.copy(windowFolderWidthPercent = percent.coerceIn(48, 92))
    }

    fun setWindowFolderHeightPercent(percent: Int) = updatePref {
        it.copy(windowFolderHeightPercent = percent.coerceIn(28, 76))
    }

    fun setFullscreenFolderWidthPercent(percent: Int) = updatePref {
        it.copy(fullscreenFolderWidthPercent = percent.coerceIn(65, 100))
    }

    fun setFullscreenFolderHeightPercent(percent: Int) = updatePref {
        it.copy(fullscreenFolderHeightPercent = percent.coerceIn(50, 100))
    }

    fun pinDrawerCategoryToHome(
        name: String,
        appKeys: List<String>,
        colorHex: Long?,
        pageIndex: Int = 0,
        slotIndex: Int? = null
    ) {
        val cleanKeys = appKeys.filter { it.isNotBlank() }.distinct()
        if (cleanKeys.isEmpty()) return
        val cleanName = name.trim().ifBlank { "Folder" }
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                val cols = prefs.gridColumns.coerceIn(3, 8)
                val rows = prefs.gridRows.coerceIn(4, 8)
                val capacity = cols * rows
                val pages = prefs.effectiveHomePages.map { p ->
                    MutableList(capacity) { idx -> p.getOrNull(idx)?.takeIf { it.isNotBlank() } ?: "" }
                }.toMutableList()
                val folders = prefs.homeFolders.toMutableMap()
                val newFolderId = "hf_${System.currentTimeMillis()}"
                val token = HomeFolderItem.folderSlotToken(newFolderId)
                folders[newFolderId] = HomeFolderItem(
                    id = newFolderId,
                    name = cleanName,
                    appKeys = cleanKeys,
                    colorHex = colorHex
                )

                val safePageIdx = pageIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
                val explicitSlot = slotIndex?.coerceIn(0, capacity - 1)
                var placed = false
                if (explicitSlot != null && !isCellBlockedByWidget(safePageIdx, explicitSlot, cols, rows, prefs.widgets)) {
                    val occupant = pages[safePageIdx][explicitSlot]
                    if (occupant.isBlank()) {
                        pages[safePageIdx][explicitSlot] = token
                        placed = true
                    }
                }
                if (!placed) {
                    var destPage = safePageIdx
                    var destSlot = findFirstFreeAppSlotOrNull(safePageIdx, pages[safePageIdx], cols, rows, prefs.widgets)
                    if (destSlot == null) {
                        for (pIdx in pages.indices) {
                            if (pIdx == safePageIdx) continue
                            val candidate = findFirstFreeAppSlotOrNull(pIdx, pages[pIdx], cols, rows, prefs.widgets)
                            if (candidate != null) {
                                destPage = pIdx
                                destSlot = candidate
                                break
                            }
                        }
                    }
                    if (destSlot == null && pages.size < 9) {
                        pages.add(MutableList(capacity) { "" })
                        destPage = pages.lastIndex
                        destSlot = 0
                    }
                    val finalSlot = destSlot ?: (capacity - 1).coerceAtLeast(0)
                    pages[destPage][finalSlot] = token
                }

                val trimmedPages = pages.map { trimTrailingBlankSlots(it) }
                prefs.copy(
                    homePages = trimmedPages,
                    pinnedHomeKeys = trimmedPages.first(),
                    homeFolders = folders
                )
            }
        }
    }

    fun removeAppFromHomeFolder(folderId: String, appKey: AppKey, placeOnHomePageIndex: Int? = null) {
        val raw = appKey.serialized()
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                val folder = prefs.homeFolders[folderId] ?: return@update prefs
                val updatedApps = folder.appKeys.filterNot { it == raw }
                val cols = prefs.gridColumns.coerceIn(3, 8)
                val rows = prefs.gridRows.coerceIn(4, 8)
                val pages = prefs.effectiveHomePages.map { it.toMutableList() }.toMutableList()
                val folders = prefs.homeFolders.toMutableMap()
                val token = HomeFolderItem.folderSlotToken(folderId)

                if (updatedApps.size <= 1) {
                    val replacement = updatedApps.firstOrNull().orEmpty()
                    folders.remove(folderId)
                    for (pIdx in pages.indices) {
                        val sIdx = pages[pIdx].indexOf(token)
                        if (sIdx >= 0) {
                            pages[pIdx][sIdx] = replacement
                        }
                    }
                } else {
                    folders[folderId] = folder.copy(appKeys = updatedApps)
                }

                if (placeOnHomePageIndex != null) {
                    val targetPage = placeOnHomePageIndex.coerceIn(0, pages.lastIndex)
                    val freeSlot = findFirstFreeAppSlot(targetPage, pages[targetPage], cols, rows, prefs.widgets)
                    while (pages[targetPage].size <= freeSlot) {
                        pages[targetPage].add("")
                    }
                    pages[targetPage][freeSlot] = raw
                }

                val trimmedPages = pages.map { trimTrailingBlankSlots(it) }
                prefs.copy(
                    homePages = trimmedPages,
                    pinnedHomeKeys = trimmedPages.first(),
                    homeFolders = folders
                )
            }
        }
    }

    fun moveAppFromHomeFolderToHomeSlot(
        folderId: String,
        appKey: AppKey,
        pageIndex: Int,
        slotIndex: Int,
        allowFolderMerge: Boolean = false
    ) {
        val raw = appKey.serialized()
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                val folder = prefs.homeFolders[folderId] ?: return@update prefs
                val updatedApps = folder.appKeys.filterNot { it == raw }
                val cols = prefs.gridColumns.coerceIn(3, 8)
                val rows = prefs.gridRows.coerceIn(4, 8)
                val maxSlots = cols * rows
                val pages = prefs.effectiveHomePages.map { it.toMutableList() }.toMutableList()
                val folders = prefs.homeFolders.toMutableMap()
                val token = HomeFolderItem.folderSlotToken(folderId)

                if (updatedApps.size <= 1) {
                    val replacement = updatedApps.firstOrNull().orEmpty()
                    folders.remove(folderId)
                    for (pIdx in pages.indices) {
                        val sIdx = pages[pIdx].indexOf(token)
                        if (sIdx >= 0) {
                            pages[pIdx][sIdx] = replacement
                        }
                    }
                } else {
                    folders[folderId] = folder.copy(appKeys = updatedApps)
                }

                val targetPage = pageIndex.coerceIn(0, pages.lastIndex)
                val clampedSlot = slotIndex.coerceIn(0, maxSlots - 1)
                val targetCol = clampedSlot % cols
                val targetRow = clampedSlot / cols
                val hitsWidget = prefs.widgets.any { w ->
                    w.pageIndex == targetPage && w.occupiesCell(targetCol, targetRow, cols, rows)
                }
                val finalSlot = if (hitsWidget) {
                    findFirstFreeAppSlot(targetPage, pages[targetPage], cols, rows, prefs.widgets)
                } else {
                    clampedSlot
                }

                while (pages[targetPage].size <= finalSlot) {
                    pages[targetPage].add("")
                }
                val existing = pages[targetPage][finalSlot]
                val existingFolderId = HomeFolderItem.folderIdFromSlot(existing)
                if (allowFolderMerge && !hitsWidget && existingFolderId != null) {
                    val targetFolder = folders[existingFolderId]
                    if (targetFolder != null) {
                        if (raw !in targetFolder.appKeys) {
                            folders[existingFolderId] = targetFolder.copy(appKeys = targetFolder.appKeys + raw)
                        }
                    } else {
                        pages[targetPage][finalSlot] = raw
                    }
                } else if (allowFolderMerge && !hitsWidget && isValidFolderMergeOccupant(existing, raw, folders)) {
                    val newFolderId = "hf_${System.currentTimeMillis()}"
                    folders[newFolderId] = HomeFolderItem(
                        id = newFolderId,
                        name = "Folder",
                        appKeys = listOf(existing, raw)
                    )
                    pages[targetPage][finalSlot] = HomeFolderItem.folderSlotToken(newFolderId)
                } else {
                    pages[targetPage][finalSlot] = raw
                    if (isValidFolderMergeOccupant(existing, raw, folders)) {
                        val displacedSlot = findFirstFreeAppSlot(targetPage, pages[targetPage], cols, rows, prefs.widgets)
                        while (pages[targetPage].size <= displacedSlot) {
                            pages[targetPage].add("")
                        }
                        if (pages[targetPage][displacedSlot].isBlank()) {
                            pages[targetPage][displacedSlot] = existing
                        }
                    }
                }

                val trimmedPages = pages.map { trimTrailingBlankSlots(it) }
                prefs.copy(
                    homePages = trimmedPages,
                    pinnedHomeKeys = trimmedPages.first(),
                    homeFolders = folders
                )
            }
        }
    }

    fun moveAppFromHomeFolderToDockSlot(
        folderId: String,
        appKey: AppKey,
        dockIndex: Int
    ) {
        val raw = appKey.serialized()
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                val folder = prefs.homeFolders[folderId] ?: return@update prefs
                val updatedApps = folder.appKeys.filterNot { it == raw }
                val pages = prefs.effectiveHomePages.map { it.toMutableList() }.toMutableList()
                val folders = prefs.homeFolders.toMutableMap()
                val token = HomeFolderItem.folderSlotToken(folderId)

                if (updatedApps.size <= 1) {
                    val replacement = updatedApps.firstOrNull().orEmpty()
                    folders.remove(folderId)
                    for (pIdx in pages.indices) {
                        val sIdx = pages[pIdx].indexOf(token)
                        if (sIdx >= 0) {
                            pages[pIdx][sIdx] = replacement
                        }
                    }
                } else {
                    folders[folderId] = folder.copy(appKeys = updatedApps)
                }

                val dockCap = prefs.dockColumns.coerceIn(3, 12)
                val nextDock = prefs.dockKeys.toMutableList()
                val safeDockIdx = dockIndex.coerceIn(0, dockCap - 1)
                while (nextDock.size <= safeDockIdx) {
                    nextDock.add("")
                }
                nextDock[safeDockIdx] = raw

                val trimmedPages = pages.map { trimTrailingBlankSlots(it) }
                prefs.copy(
                    homePages = trimmedPages,
                    pinnedHomeKeys = trimmedPages.first(),
                    dockKeys = nextDock.take(dockCap),
                    homeFolders = folders
                )
            }
        }
    }

    fun dissolveHomeFolder(folderId: String) {
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                val folder = prefs.homeFolders[folderId] ?: return@update prefs
                val cols = prefs.gridColumns.coerceIn(3, 8)
                val rows = prefs.gridRows.coerceIn(4, 8)
                val pages = prefs.effectiveHomePages.map { it.toMutableList() }.toMutableList()
                val token = HomeFolderItem.folderSlotToken(folderId)
                var hostPageIdx = 0
                var hostSlotIdx = -1
                for (pIdx in pages.indices) {
                    val sIdx = pages[pIdx].indexOf(token)
                    if (sIdx >= 0) {
                        hostPageIdx = pIdx
                        hostSlotIdx = sIdx
                        break
                    }
                }
                if (hostSlotIdx >= 0) {
                    pages[hostPageIdx][hostSlotIdx] = folder.appKeys.firstOrNull().orEmpty()
                    folder.appKeys.drop(1).forEach { appRaw ->
                        val freeSlot = findFirstFreeAppSlot(hostPageIdx, pages[hostPageIdx], cols, rows, prefs.widgets)
                        while (pages[hostPageIdx].size <= freeSlot) {
                            pages[hostPageIdx].add("")
                        }
                        if (pages[hostPageIdx][freeSlot].isBlank()) {
                            pages[hostPageIdx][freeSlot] = appRaw
                        }
                    }
                }
                val trimmedPages = pages.map { trimTrailingBlankSlots(it) }
                prefs.copy(
                    homePages = trimmedPages,
                    pinnedHomeKeys = trimmedPages.first(),
                    homeFolders = prefs.homeFolders - folderId
                )
            }
        }
    }

    fun deleteHomeFolder(folderId: String) {
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                val token = HomeFolderItem.folderSlotToken(folderId)
                val pages = prefs.effectiveHomePages.map { page ->
                    val mutable = page.map { if (it == token) "" else it }.toMutableList()
                    trimTrailingBlankSlots(mutable)
                }
                prefs.copy(
                    homePages = pages,
                    pinnedHomeKeys = pages.first(),
                    homeFolders = prefs.homeFolders - folderId
                )
            }
        }
    }

    // --- Customizable App Drawer Folders ---
    fun saveDrawerFolders(folders: List<DrawerFolderItem>) {
        updatePref { prefs ->
            prefs.copy(
                drawerFolders = folders,
                drawerFoldersCustomized = true
            )
        }
    }

    fun createDrawerFolder(
        name: String,
        appKeys: List<String>,
        colorHex: Long?,
        seedIfUncustomized: List<DrawerFolderItem>
    ) {
        val cleanName = name.trim().ifBlank { "New Folder" }
        updatePref { prefs ->
            val base = if (prefs.drawerFoldersCustomized) prefs.drawerFolders else seedIfUncustomized
            val newFolder = DrawerFolderItem(
                id = "df_${System.currentTimeMillis()}",
                name = cleanName,
                appKeys = appKeys.distinct(),
                colorHex = colorHex
            )
            prefs.copy(
                drawerFolders = base + newFolder,
                drawerFoldersCustomized = true
            )
        }
    }

    fun updateDrawerFolder(
        folderId: String,
        name: String,
        appKeys: List<String>,
        colorHex: Long?,
        seedIfUncustomized: List<DrawerFolderItem>
    ) {
        val cleanName = name.trim().ifBlank { "Folder" }
        updatePref { prefs ->
            val base = if (prefs.drawerFoldersCustomized) prefs.drawerFolders else seedIfUncustomized
            val persistedKeys = if (folderId == com.example.ui.screens.RECENTLY_UPDATED_FOLDER_ID) {
                emptyList()
            } else {
                appKeys.distinct()
            }
            val updated = if (base.any { it.id == folderId }) {
                base.map { folder ->
                    if (folder.id == folderId) {
                        folder.copy(name = cleanName, appKeys = persistedKeys, colorHex = colorHex)
                    } else {
                        folder
                    }
                }
            } else {
                val created = DrawerFolderItem(
                    id = folderId,
                    name = cleanName,
                    appKeys = persistedKeys,
                    colorHex = colorHex
                )
                if (folderId == com.example.ui.screens.RECENTLY_UPDATED_FOLDER_ID) {
                    listOf(created) + base
                } else {
                    base + created
                }
            }
            prefs.copy(
                drawerFolders = updated,
                drawerFoldersCustomized = true
            )
        }
    }

    fun deleteDrawerFolder(folderId: String, seedIfUncustomized: List<DrawerFolderItem>) {
        updatePref { prefs ->
            val base = if (prefs.drawerFoldersCustomized) prefs.drawerFolders else seedIfUncustomized
            val isRecentAuto = folderId == com.example.ui.screens.RECENTLY_UPDATED_FOLDER_ID
            prefs.copy(
                drawerFolders = base.filterNot { it.id == folderId },
                drawerFoldersCustomized = true,
                drawerRecentCategoryHidden = prefs.drawerRecentCategoryHidden || isRecentAuto
            )
        }
    }

    fun resetDrawerFoldersToAuto() {
        updatePref { prefs ->
            prefs.copy(
                drawerFolders = emptyList(),
                drawerFoldersCustomized = false,
                drawerRecentCategoryHidden = false
            )
        }
    }

    fun removeAllDrawerFolders() {
        updatePref { prefs ->
            prefs.copy(
                drawerFolders = emptyList(),
                drawerFoldersCustomized = true,
                drawerRecentCategoryHidden = true
            )
        }
    }

    fun renameDrawerFolder(
        folderId: String,
        newName: String,
        seedIfUncustomized: List<DrawerFolderItem>
    ) {
        val cleanName = newName.trim().ifBlank { "Folder" }
        updatePref { prefs ->
            val base = if (prefs.drawerFoldersCustomized) prefs.drawerFolders else seedIfUncustomized
            val updated = if (base.any { it.id == folderId }) {
                base.map { folder ->
                    if (folder.id == folderId) folder.copy(name = cleanName) else folder
                }
            } else {
                val created = DrawerFolderItem(
                    id = folderId,
                    name = cleanName,
                    appKeys = emptyList(),
                    colorHex = null
                )
                if (folderId == com.example.ui.screens.RECENTLY_UPDATED_FOLDER_ID) {
                    listOf(created) + base
                } else {
                    base + created
                }
            }
            prefs.copy(
                drawerFolders = updated,
                drawerFoldersCustomized = true
            )
        }
    }

    fun moveAppToDockSlot(appKey: AppKey, targetIndex: Int? = null) {
        val raw = appKey.serialized()
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                val maxDock = prefs.dockColumns.coerceIn(3, 12)
                val dockList = prefs.dockKeys.filter { it.isNotBlank() }.toMutableList()
                val pages = prefs.effectiveHomePages.map { it.toMutableList() }.toMutableList()

                var fromPageIdx = -1
                var fromSlotIdx = -1
                for (pIdx in pages.indices) {
                    val sIdx = pages[pIdx].indexOf(raw)
                    if (sIdx >= 0) {
                        fromPageIdx = pIdx
                        fromSlotIdx = sIdx
                        break
                    }
                }
                val fromDockIdx = dockList.indexOf(raw)

                if (fromDockIdx >= 0) {
                    dockList.removeAt(fromDockIdx)
                    val insertAt = (targetIndex ?: dockList.size).coerceIn(0, dockList.size)
                    dockList.add(insertAt, raw)
                } else {
                    val destIdx = targetIndex?.coerceIn(0, maxDock - 1)
                    if (destIdx != null && destIdx < dockList.size && dockList.size >= maxDock) {
                        val displaced = dockList[destIdx]
                        dockList[destIdx] = raw
                        if (fromPageIdx >= 0 && fromSlotIdx >= 0) {
                            pages[fromPageIdx][fromSlotIdx] = displaced
                        }
                    } else {
                        if (dockList.size >= maxDock) {
                            val displaced = dockList.removeAt(dockList.lastIndex)
                            if (fromPageIdx >= 0 && fromSlotIdx >= 0) {
                                pages[fromPageIdx][fromSlotIdx] = displaced
                            }
                        } else if (fromPageIdx >= 0 && fromSlotIdx >= 0) {
                            pages[fromPageIdx][fromSlotIdx] = ""
                        }
                        val insertAt = (destIdx ?: dockList.size).coerceIn(0, dockList.size)
                        dockList.add(insertAt, raw)
                    }
                }

                val trimmedPages = pages.map { trimTrailingBlankSlots(it) }
                prefs.copy(
                    homePages = trimmedPages,
                    pinnedHomeKeys = trimmedPages.first(),
                    dockKeys = dockList.take(maxDock),
                    hiddenKeys = prefs.hiddenKeys - raw
                )
            }
        }
    }

    fun applyExternalIconPackFromIntent(packageName: String) {
        val clean = packageName.trim()
        if (clean.isEmpty() || clean == getApplication<Application>().packageName) return
        viewModelScope.launch {
            val packs = appsRepository.discoverExternalIconPacks()
            _externalIconPacks.value = packs
            preferencesRepository.update { it.copy(externalIconPackPackage = clean) }
        }
    }

    fun togglePinToDock(appKey: AppKey) {
        val raw = appKey.serialized()
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                val maxDock = prefs.dockColumns.coerceIn(3, 12)
                val list = prefs.dockKeys.toMutableList()
                if (raw in list) {
                    list.remove(raw)
                } else {
                    while (list.size >= maxDock) list.removeAt(0)
                    list.add(raw)
                }
                prefs.copy(dockKeys = list)
            }
        }
    }

    fun toggleHideApp(appKey: AppKey) {
        val raw = appKey.serialized()
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                val hidden = prefs.hiddenKeys.toMutableSet()
                if (raw in hidden) {
                    hidden.remove(raw)
                } else {
                    hidden.add(raw)
                }
                val cleanedPages = prefs.effectiveHomePages.map { page ->
                    val mutable = page.map { if (it in hidden) "" else it }.toMutableList()
                    trimTrailingBlankSlots(mutable)
                }
                prefs.copy(
                    hiddenKeys = hidden,
                    homePages = cleanedPages,
                    pinnedHomeKeys = cleanedPages.first(),
                    dockKeys = prefs.dockKeys.filterNot { it in hidden }
                )
            }
        }
    }

    fun updateAppOverride(appKey: AppKey, override: AppOverride?) {
        val raw = appKey.serialized()
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                val map = prefs.appOverrides.toMutableMap()
                if (override == null ||
                    (override.customLabel.isNullOrBlank() &&
                        override.customGlyphName.isNullOrBlank() &&
                        override.customTintHex == null &&
                        override.customPackDrawableName.isNullOrBlank())
                ) {
                    map.remove(raw)
                } else {
                    map[raw] = override
                }
                prefs.copy(appOverrides = map)
            }
        }
    }

    // --- Grid-based Widgets (Strictly Non-Overlapping) ---
    private fun findFreeCellOnPage(
        pageIndex: Int,
        colSpan: Int,
        rowSpan: Int,
        cols: Int,
        rows: Int,
        widgets: List<HomeWidgetItem>,
        pageSlots: List<String>
    ): Pair<Int, Int>? {
        val clampedColSpan = colSpan.coerceIn(1, cols)
        val clampedRowSpan = rowSpan.coerceIn(1, rows)

        fun isRectFree(c: Int, r: Int, ignoreApps: Boolean): Boolean {
            val hitsWidget = widgets.any { w ->
                w.pageIndex == pageIndex && w.overlapsRect(c, r, clampedColSpan, clampedRowSpan, cols, rows)
            }
            if (hitsWidget) return false
            if (!ignoreApps) {
                for (rr in r until (r + clampedRowSpan)) {
                    for (cc in c until (c + clampedColSpan)) {
                        val slotIdx = rr * cols + cc
                        if (pageSlots.getOrNull(slotIdx)?.isNotBlank() == true) return false
                    }
                }
            }
            return true
        }

        // Find a completely empty area (no widgets and no apps)
        for (r in 0..(rows - clampedRowSpan)) {
            for (c in 0..(cols - clampedColSpan)) {
                if (isRectFree(c, r, ignoreApps = false)) return c to r
            }
        }
        return null
    }

    /**
     * Finds a guaranteed non-overlapping `(pageIndex, cellCol, cellRow)` placement for a widget.
     * Checks the requested page first, then subsequent/other existing pages, and automatically
     * appends a new Home page (up to 9 pages) if all existing pages are full.
     */
    private fun findFreeWidgetPlacement(
        preferredPage: Int,
        colSpan: Int,
        rowSpan: Int,
        cols: Int,
        rows: Int,
        widgets: List<HomeWidgetItem>,
        pages: MutableList<MutableList<String>>
    ): Triple<Int, Int, Int> {
        if (pages.isEmpty()) pages.add(mutableListOf())
        val safePreferred = preferredPage.coerceIn(0, pages.lastIndex)
        val candidateOrder = buildList {
            add(safePreferred)
            for (p in (safePreferred + 1) until pages.size) add(p)
            for (p in 0 until safePreferred) add(p)
        }
        for (pIdx in candidateOrder) {
            val cell = findFreeCellOnPage(pIdx, colSpan, rowSpan, cols, rows, widgets, pages[pIdx])
            if (cell != null) {
                return Triple(pIdx, cell.first, cell.second)
            }
        }
        // No existing page had non-overlapping space -> create a fresh Home page so widgets never overlap
        if (pages.size < 9) {
            val newPageIdx = pages.size
            pages.add(mutableListOf())
            return Triple(newPageIdx, 0, 0)
        }
        // Even if max pages reached, try shrinking span to 1x1 on any page before giving up
        for (pIdx in candidateOrder) {
            val cell = findFreeCellOnPage(pIdx, 1, 1, cols, rows, widgets, pages[pIdx])
            if (cell != null) {
                return Triple(pIdx, cell.first, cell.second)
            }
        }
        return Triple(safePreferred, 0, 0)
    }

    private fun findNearestFreeAppSlotOrNull(
        pageIndex: Int,
        originCol: Int,
        originRow: Int,
        slots: List<String>,
        cols: Int,
        rows: Int,
        widgets: List<HomeWidgetItem>
    ): Int? {
        val capacity = cols * rows
        var bestSlot: Int? = null
        var bestDist = Int.MAX_VALUE
        for (idx in 0 until capacity) {
            val occupied = slots.getOrNull(idx)?.isNotBlank() == true
            if (!occupied && !isCellBlockedByWidget(pageIndex, idx, cols, rows, widgets)) {
                val c = idx % cols
                val r = idx / cols
                val dist = kotlin.math.abs(c - originCol) + kotlin.math.abs(r - originRow)
                if (dist < bestDist) {
                    bestDist = dist
                    bestSlot = idx
                }
            }
        }
        return bestSlot
    }

    private fun displaceAppsUnderWidget(
        pageIndex: Int,
        cellCol: Int,
        cellRow: Int,
        colSpan: Int,
        rowSpan: Int,
        cols: Int,
        rows: Int,
        pages: MutableList<MutableList<String>>,
        allWidgets: List<HomeWidgetItem>
    ) {
        if (pageIndex !in pages.indices) return
        val pageSlots = pages[pageIndex]
        val displaced = mutableListOf<Triple<String, Int, Int>>()
        for (r in cellRow until (cellRow + rowSpan).coerceAtMost(rows)) {
            for (c in cellCol until (cellCol + colSpan).coerceAtMost(cols)) {
                val sIdx = r * cols + c
                if (sIdx < pageSlots.size && pageSlots[sIdx].isNotBlank()) {
                    displaced.add(Triple(pageSlots[sIdx], c, r))
                    pageSlots[sIdx] = ""
                }
            }
        }
        displaced.forEach { (itemRaw, origC, origR) ->
            // 1. Prefer the nearest free slot on the same page
            val localFree = findNearestFreeAppSlotOrNull(pageIndex, origC, origR, pageSlots, cols, rows, allWidgets)
            if (localFree != null) {
                while (pageSlots.size <= localFree) pageSlots.add("")
                pageSlots[localFree] = itemRaw
                return@forEach
            }
            // 2. Otherwise find the first free slot on any other existing page
            var placedElsewhere = false
            for (otherIdx in pages.indices) {
                if (otherIdx == pageIndex) continue
                val otherFree = findFirstFreeAppSlotOrNull(otherIdx, pages[otherIdx], cols, rows, allWidgets)
                if (otherFree != null) {
                    while (pages[otherIdx].size <= otherFree) pages[otherIdx].add("")
                    pages[otherIdx][otherFree] = itemRaw
                    placedElsewhere = true
                    break
                }
            }
            // 3. Otherwise create a new Home page (up to 9) so displaced icons are never lost
            if (!placedElsewhere && pages.size < 9) {
                pages.add(mutableListOf(itemRaw))
            }
        }
    }

    private fun resolveWidgetOverlaps(
        widgets: List<HomeWidgetItem>,
        pages: MutableList<MutableList<String>>,
        cols: Int,
        rows: Int
    ): List<HomeWidgetItem> {
        if (pages.isEmpty()) pages.add(mutableListOf())
        val placed = mutableListOf<HomeWidgetItem>()
        for (w in widgets) {
            val desiredPage = w.pageIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
            val safeCol = w.cellCol.coerceIn(0, cols - 1)
            val safeRow = w.cellRow.coerceIn(0, rows - 1)
            val safeColSpan = w.colSpan.coerceIn(1, cols - safeCol)
            val safeRowSpan = w.rowSpan.coerceIn(1, rows - safeRow)
            val overlapsExisting = placed.any { existing ->
                existing.pageIndex == desiredPage &&
                    existing.overlapsRect(safeCol, safeRow, safeColSpan, safeRowSpan, cols, rows)
            }
            val resolved = if (!overlapsExisting) {
                w.copy(
                    pageIndex = desiredPage,
                    cellCol = safeCol,
                    cellRow = safeRow,
                    colSpan = safeColSpan,
                    rowSpan = safeRowSpan,
                    widthFraction = (safeColSpan.toFloat() / cols.toFloat()).coerceIn(0.20f, 1f),
                    heightDp = (safeRowSpan * 84).coerceIn(72, 460)
                )
            } else {
                val targetColSpan = w.colSpan.coerceIn(1, cols)
                val targetRowSpan = w.rowSpan.coerceIn(1, rows)
                val (newPage, newCol, newRow) = findFreeWidgetPlacement(
                    preferredPage = desiredPage,
                    colSpan = targetColSpan,
                    rowSpan = targetRowSpan,
                    cols = cols,
                    rows = rows,
                    widgets = placed,
                    pages = pages
                )
                val finalColSpan = targetColSpan.coerceIn(1, cols - newCol)
                val finalRowSpan = targetRowSpan.coerceIn(1, rows - newRow)
                w.copy(
                    pageIndex = newPage,
                    cellCol = newCol,
                    cellRow = newRow,
                    colSpan = finalColSpan,
                    rowSpan = finalRowSpan,
                    widthFraction = (finalColSpan.toFloat() / cols.toFloat()).coerceIn(0.20f, 1f),
                    heightDp = (finalRowSpan * 84).coerceIn(72, 460)
                )
            }
            placed.add(resolved)
        }
        return placed
    }

    fun addBuiltInWidget(type: BuiltInWidgetType, pageIndex: Int = 0) {
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                val cols = prefs.gridColumns.coerceIn(3, 8)
                val rows = prefs.gridRows.coerceIn(4, 8)
                val pages = prefs.effectiveHomePages.map { it.toMutableList() }.toMutableList()
                val defaultColSpan = 2.coerceAtMost(cols)
                val defaultRowSpan = 1
                val (targetPage, cellCol, cellRow) = findFreeWidgetPlacement(
                    preferredPage = pageIndex,
                    colSpan = defaultColSpan,
                    rowSpan = defaultRowSpan,
                    cols = cols,
                    rows = rows,
                    widgets = prefs.widgets,
                    pages = pages
                )
                val finalColSpan = defaultColSpan.coerceIn(1, cols - cellCol)
                val finalRowSpan = defaultRowSpan.coerceIn(1, rows - cellRow)
                val defaultHeight = when (type) {
                    BuiltInWidgetType.CLOCK -> 88
                    BuiltInWidgetType.AT_A_GLANCE -> 84
                    BuiltInWidgetType.QUICK_NOTE -> 90
                    BuiltInWidgetType.DEVICE_VITALS -> 84
                }
                val wb = resolveDefaultWidgetBackdrop(prefs)
                val item = HomeWidgetItem(
                    id = "builtin_${type.name}_${System.currentTimeMillis()}",
                    builtInType = type,
                    pageIndex = targetPage,
                    cellCol = cellCol,
                    cellRow = cellRow,
                    colSpan = finalColSpan,
                    rowSpan = finalRowSpan,
                    widthFraction = (finalColSpan.toFloat() / cols.toFloat()).coerceIn(0.20f, 1f),
                    heightDp = defaultHeight,
                    backgroundEnabled = wb.backgroundEnabled,
                    backgroundColorHex = wb.backgroundColorHex,
                    backgroundOpacity = wb.backgroundOpacity,
                    backgroundBlurDp = wb.backgroundBlurDp,
                    cornerRadiusDp = wb.cornerRadiusDp,
                    showBorder = wb.showBorder,
                    borderColorHex = wb.borderColorHex,
                    borderWidthDp = wb.borderWidthDp
                )
                val nextWidgets = prefs.widgets + item
                val trimmedPages = pages.map { trimTrailingBlankSlots(it) }
                prefs.copy(
                    widgets = nextWidgets,
                    homePages = trimmedPages,
                    pinnedHomeKeys = trimmedPages.first(),
                    clockWidgetSeeded = true
                )
            }
        }
    }

    fun addCustomizedBuiltInWidget(draft: HomeWidgetItem) {
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                val cols = prefs.gridColumns.coerceIn(3, 8)
                val rows = prefs.gridRows.coerceIn(4, 8)
                val pages = prefs.effectiveHomePages.map { it.toMutableList() }.toMutableList()
                val requestedColSpan = draft.colSpan.coerceIn(1, cols)
                val requestedRowSpan = draft.rowSpan.coerceIn(1, rows)
                val (targetPage, cellCol, cellRow) = findFreeWidgetPlacement(
                    preferredPage = draft.pageIndex,
                    colSpan = requestedColSpan,
                    rowSpan = requestedRowSpan,
                    cols = cols,
                    rows = rows,
                    widgets = prefs.widgets,
                    pages = pages
                )
                val safeColSpan = requestedColSpan.coerceIn(1, cols - cellCol)
                val safeRowSpan = requestedRowSpan.coerceIn(1, rows - cellRow)
                val item = draft.copy(
                    id = "builtin_${draft.builtInType?.name ?: "widget"}_${System.currentTimeMillis()}",
                    pageIndex = targetPage,
                    cellCol = cellCol,
                    cellRow = cellRow,
                    colSpan = safeColSpan,
                    rowSpan = safeRowSpan,
                    widthFraction = (safeColSpan.toFloat() / cols.toFloat()).coerceIn(0.20f, 1f),
                    heightDp = (safeRowSpan * 84).coerceIn(72, 460)
                )
                val nextWidgets = prefs.widgets + item
                val trimmedPages = pages.map { trimTrailingBlankSlots(it) }
                prefs.copy(
                    widgets = nextWidgets,
                    homePages = trimmedPages,
                    pinnedHomeKeys = trimmedPages.first(),
                    clockWidgetSeeded = true
                )
            }
        }
    }

    fun updateWidgetItem(widgetId: String, transform: (HomeWidgetItem) -> HomeWidgetItem) {
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                prefs.copy(
                    widgets = prefs.widgets.map { w ->
                        if (w.id == widgetId) transform(w) else w
                    }
                )
            }
        }
    }

    fun toggleWidgetBackground(widgetId: String) {
        _lastFocusedSurface.value = SyncSource.WIDGET
        _lastFocusedWidgetId = widgetId
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                prefs.copy(
                    widgets = prefs.widgets.map { w ->
                        if (w.id == widgetId) {
                            val nextEnabled = !w.backgroundEnabled
                            if (nextEnabled) {
                                val nextOpacity = if (w.backgroundOpacity <= 0.01f && w.backgroundBlurDp <= 0.5f) {
                                    0.34f
                                } else {
                                    w.backgroundOpacity
                                }
                                val nextBlur = if (w.backgroundOpacity <= 0.01f && w.backgroundBlurDp <= 0.5f) {
                                    10f
                                } else {
                                    w.backgroundBlurDp
                                }
                                w.copy(
                                    backgroundEnabled = true,
                                    backgroundOpacity = nextOpacity,
                                    backgroundBlurDp = nextBlur
                                )
                            } else {
                                w.copy(
                                    backgroundEnabled = false,
                                    backgroundOpacity = 0f,
                                    backgroundBlurDp = 0f,
                                    showBorder = false
                                )
                            }
                        } else {
                            w
                        }
                    }
                )
            }
        }
    }

    fun refreshNotificationBadges() {
        StillNotificationListenerService.syncAccessState(getApplication())
    }

    fun onHostStart() {
        isHostStarted = true
        refreshNotificationBadges()
        if (wasHostStopped) {
            wasHostStopped = false
            appsRepository.refreshInstalledApps()
        }
        if (!hasLoadedPersistedPreferences) return
        val activeIds = preferences.value.allReferencedAppWidgetIds()
        widgetController.startListening(activeIds, allowPrune = true)
    }

    fun onHostStop() {
        wasHostStopped = true
        isHostStarted = false
        widgetController.stopListening()
    }

    fun addSystemWidget(
        appWidgetId: Int,
        provider: SystemWidgetProviderItem,
        pageIndex: Int = 0,
        draftOverride: HomeWidgetItem? = null
    ) {
        if (widgetController.getProviderInfo(appWidgetId) == null) {
            widgetController.deleteWidgetId(appWidgetId)
            return
        }
        viewModelScope.launch {
            var nextIds: Set<Int> = emptySet()
            preferencesRepository.update { prefs ->
                val cols = prefs.gridColumns.coerceIn(3, 8)
                val rows = prefs.gridRows.coerceIn(4, 8)
                val pages = prefs.effectiveHomePages.map { it.toMutableList() }.toMutableList()
                val estCols = if (draftOverride != null) {
                    draftOverride.colSpan.coerceIn(1, cols)
                } else {
                    ((provider.providerInfo.minWidth + 30) / 70).coerceIn(1, minOf(cols, 3))
                }
                val estRows = if (draftOverride != null) {
                    draftOverride.rowSpan.coerceIn(1, rows)
                } else {
                    ((provider.minHeightDp + 30) / 80).coerceIn(1, 2)
                }
                val (targetPage, cellCol, cellRow) = findFreeWidgetPlacement(
                    preferredPage = draftOverride?.pageIndex ?: pageIndex,
                    colSpan = estCols,
                    rowSpan = estRows,
                    cols = cols,
                    rows = rows,
                    widgets = prefs.widgets,
                    pages = pages
                )
                val finalCols = estCols.coerceIn(1, cols - cellCol)
                val finalRows = estRows.coerceIn(1, rows - cellRow)
                val wb = resolveDefaultWidgetBackdrop(prefs)
                val item = (draftOverride ?: HomeWidgetItem(
                    id = "sys_$appWidgetId",
                    backgroundEnabled = wb.backgroundEnabled,
                    backgroundColorHex = wb.backgroundColorHex,
                    backgroundOpacity = wb.backgroundOpacity,
                    backgroundBlurDp = wb.backgroundBlurDp,
                    cornerRadiusDp = wb.cornerRadiusDp,
                    showBorder = wb.showBorder,
                    borderColorHex = wb.borderColorHex,
                    borderWidthDp = wb.borderWidthDp
                )).copy(
                    id = "sys_$appWidgetId",
                    builtInType = null,
                    appWidgetId = appWidgetId,
                    providerPackage = provider.providerInfo.provider.packageName,
                    providerLabel = provider.widgetLabel,
                    pageIndex = targetPage,
                    cellCol = cellCol,
                    cellRow = cellRow,
                    colSpan = finalCols,
                    rowSpan = finalRows,
                    widthFraction = (finalCols.toFloat() / cols.toFloat()).coerceIn(0.20f, 1f),
                    heightDp = (finalRows * 84).coerceIn(72, 460)
                )
                val nextWidgets = prefs.widgets + item
                nextIds = prefs.allReferencedAppWidgetIds() + nextWidgets.mapNotNull { it.appWidgetId }
                val trimmedPages = pages.map { trimTrailingBlankSlots(it) }
                prefs.copy(
                    widgets = nextWidgets,
                    homePages = trimmedPages,
                    pinnedHomeKeys = trimmedPages.first()
                )
            }
            widgetController.setPendingBindWidgetId(null)
            if (isHostStarted) {
                widgetController.startListening(nextIds, allowPrune = true)
            }
        }
    }

    fun removeWidget(widget: HomeWidgetItem) {
        viewModelScope.launch {
            var shouldDeleteId: Int? = null
            preferencesRepository.update { prefs ->
                val remaining = prefs.widgets.filterNot { it.id == widget.id }
                val candidateId = widget.appWidgetId
                if (candidateId != null &&
                    candidateId !in prefs.otherProfileAppWidgetIds() &&
                    remaining.none { it.appWidgetId == candidateId }
                ) {
                    shouldDeleteId = candidateId
                }
                prefs.copy(
                    widgets = remaining,
                    clockWidgetSeeded = true
                )
            }
            shouldDeleteId?.let { widgetController.deleteWidgetId(it) }
        }
    }

    fun setWidgetGridBounds(
        widgetId: String,
        pageIndex: Int,
        cellCol: Int,
        cellRow: Int,
        colSpan: Int,
        rowSpan: Int
    ) {
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                val cols = prefs.gridColumns.coerceIn(3, 8)
                val rows = prefs.gridRows.coerceIn(4, 8)
                val safePage = pageIndex.coerceIn(0, prefs.effectiveHomePages.lastIndex)
                val safeCol = cellCol.coerceIn(0, cols - 1)
                val safeRow = cellRow.coerceIn(0, rows - 1)
                val safeColSpan = colSpan.coerceIn(1, cols - safeCol)
                val safeRowSpan = rowSpan.coerceIn(1, rows - safeRow)

                // Strictly reject moves/resizes that would overlap any other widget on this page
                val collidesWithAnotherWidget = prefs.widgets.any { other ->
                    other.id != widgetId &&
                        other.pageIndex == safePage &&
                        other.overlapsRect(safeCol, safeRow, safeColSpan, safeRowSpan, cols, rows)
                }
                if (collidesWithAnotherWidget) {
                    return@update prefs
                }

                val updatedWidgets = prefs.widgets.map { w ->
                    if (w.id == widgetId) {
                        w.copy(
                            pageIndex = safePage,
                            cellCol = safeCol,
                            cellRow = safeRow,
                            colSpan = safeColSpan,
                            rowSpan = safeRowSpan,
                            widthFraction = (safeColSpan.toFloat() / cols.toFloat()).coerceIn(0.20f, 1f),
                            heightDp = (safeRowSpan * 84).coerceIn(72, 460)
                        )
                    } else w
                }
                val pages = prefs.effectiveHomePages.map { it.toMutableList() }.toMutableList()
                displaceAppsUnderWidget(safePage, safeCol, safeRow, safeColSpan, safeRowSpan, cols, rows, pages, updatedWidgets)
                val trimmedPages = pages.map { trimTrailingBlankSlots(it) }
                prefs.copy(
                    widgets = updatedWidgets,
                    homePages = trimmedPages,
                    pinnedHomeKeys = trimmedPages.first()
                )
            }
        }
    }

    fun setWidgetSize(widgetId: String, heightDp: Int, widthFraction: Float) {
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                val cols = prefs.gridColumns.coerceIn(3, 8)
                val rows = prefs.gridRows.coerceIn(4, 8)
                val target = prefs.widgets.firstOrNull { it.id == widgetId } ?: return@update prefs
                val safeCol = target.cellCol.coerceIn(0, cols - 1)
                val safeRow = target.cellRow.coerceIn(0, rows - 1)
                val newColSpan = (widthFraction * cols).toInt().coerceIn(1, cols - safeCol)
                val newRowSpan = ((heightDp + 32) / 84).coerceIn(1, rows - safeRow)
                val collides = prefs.widgets.any { other ->
                    other.id != widgetId &&
                        other.pageIndex == target.pageIndex &&
                        other.overlapsRect(safeCol, safeRow, newColSpan, newRowSpan, cols, rows)
                }
                if (collides) return@update prefs
                val updatedWidgets = prefs.widgets.map { w ->
                    if (w.id == widgetId) {
                        w.copy(
                            colSpan = newColSpan,
                            rowSpan = newRowSpan,
                            heightDp = heightDp.coerceIn(72, 340),
                            widthFraction = widthFraction.coerceIn(0.25f, 1f)
                        )
                    } else w
                }
                val pages = prefs.effectiveHomePages.map { it.toMutableList() }.toMutableList()
                displaceAppsUnderWidget(target.pageIndex, safeCol, safeRow, newColSpan, newRowSpan, cols, rows, pages, updatedWidgets)
                val trimmedPages = pages.map { trimTrailingBlankSlots(it) }
                prefs.copy(
                    widgets = updatedWidgets,
                    homePages = trimmedPages,
                    pinnedHomeKeys = trimmedPages.first()
                )
            }
        }
    }

    // --- Sync Backgrounds (Widgets, Dock, Persistent Search Bar, Drawer Search Bar, Home & Drawer Folders) ---
    private fun applyBackgroundToAllElements(
        prefs: LauncherPreferences,
        backgroundEnabled: Boolean,
        backgroundColorHex: Long?,
        backgroundOpacity: Float,
        backgroundBlurDp: Float,
        syncEnabled: Boolean = prefs.syncAllWidgetBackgrounds,
        cornerRadiusDp: Int? = null,
        showBorder: Boolean? = null,
        borderColorHex: Long? = null,
        updateBorderColor: Boolean = false,
        borderWidthDp: Float? = null
    ): LauncherPreferences {
        val clampedOpacity = backgroundOpacity.coerceIn(0f, 1f)
        val clampedBlur = backgroundBlurDp.coerceIn(0f, 24f)
        val clampedRadius = cornerRadiusDp?.coerceIn(0, 36)
        val clampedBorderWidth = borderWidthDp?.coerceIn(0.5f, 5f)
        val folderRadiusPct = clampedRadius?.let { ((it / 36f) * 44f + 6f).roundToInt().coerceIn(6, 50) }
        val isOutline = (showBorder == true) && (!backgroundEnabled || (clampedOpacity <= 0.01f && clampedBlur <= 0.5f))
        return prefs.copy(
            syncAllWidgetBackgrounds = syncEnabled,
            widgets = prefs.widgets.map { w ->
                w.copy(
                    backgroundEnabled = backgroundEnabled,
                    backgroundColorHex = backgroundColorHex,
                    backgroundOpacity = clampedOpacity,
                    backgroundBlurDp = clampedBlur,
                    cornerRadiusDp = clampedRadius ?: w.cornerRadiusDp,
                    showBorder = showBorder ?: w.showBorder,
                    borderColorHex = if (updateBorderColor) borderColorHex else w.borderColorHex,
                    borderWidthDp = clampedBorderWidth ?: w.borderWidthDp
                )
            },
            clockBackgroundEnabled = backgroundEnabled,
            clockBackgroundColorHex = backgroundColorHex,
            clockBackgroundOpacity = clampedOpacity,
            clockBackgroundBlurDp = clampedBlur,
            dockBackgroundEnabled = backgroundEnabled,
            dockBackgroundColorHex = backgroundColorHex,
            dockBackgroundOpacity = clampedOpacity,
            dockBackgroundBlurDp = clampedBlur,
            dockCornerRadiusDp = clampedRadius ?: prefs.dockCornerRadiusDp,
            dockShowBorder = showBorder ?: prefs.dockShowBorder,
            dockBorderColorHex = if (updateBorderColor) borderColorHex else prefs.dockBorderColorHex,
            dockBorderWidthDp = clampedBorderWidth ?: prefs.dockBorderWidthDp,
            searchBarBackgroundEnabled = backgroundEnabled,
            searchBarMatchDock = false,
            searchBarColorHex = backgroundColorHex,
            searchBarOpacity = clampedOpacity,
            searchBarBlurDp = clampedBlur,
            searchBarCornerRadiusDp = clampedRadius ?: prefs.searchBarCornerRadiusDp,
            searchBarShowBorder = showBorder ?: prefs.searchBarShowBorder,
            searchBarBorderColorHex = if (updateBorderColor) borderColorHex else prefs.searchBarBorderColorHex,
            searchBarBorderWidthDp = clampedBorderWidth ?: prefs.searchBarBorderWidthDp,
            drawerFolderCustomBackground = false,
            drawerFolderBackgroundEnabled = if (isOutline) false else backgroundEnabled,
            drawerFolderColorHex = backgroundColorHex,
            drawerFolderBackgroundOpacity = if (isOutline) 0f else clampedOpacity,
            drawerFolderBackgroundBlurDp = if (isOutline) 0f else clampedBlur,
            drawerFolderCornerRadiusDp = folderRadiusPct ?: prefs.drawerFolderCornerRadiusDp,
            drawerFolderShowBorder = showBorder ?: prefs.drawerFolderShowBorder,
            drawerFolderBorderColorHex = if (updateBorderColor) borderColorHex else prefs.drawerFolderBorderColorHex,
            drawerFolderBorderWidthDp = clampedBorderWidth ?: prefs.drawerFolderBorderWidthDp,
            drawerSearchBarBackgroundEnabled = backgroundEnabled,
            drawerSearchBarColorHex = backgroundColorHex,
            drawerSearchBarOpacity = clampedOpacity,
            drawerSearchBarBlurDp = clampedBlur,
            drawerSearchBarCornerRadiusDp = clampedRadius ?: prefs.drawerSearchBarCornerRadiusDp,
            drawerSearchBarShowBorder = showBorder ?: prefs.drawerSearchBarShowBorder,
            drawerSearchBarBorderColorHex = if (updateBorderColor) borderColorHex else prefs.drawerSearchBarBorderColorHex,
            drawerSearchBarBorderWidthDp = clampedBorderWidth ?: prefs.drawerSearchBarBorderWidthDp,
            fullscreenFolderBackgroundEnabled = backgroundEnabled,
            fullscreenFolderUseWallpaper = false,
            fullscreenFolderColorHex = backgroundColorHex,
            fullscreenFolderBackgroundOpacity = clampedOpacity,
            fullscreenFolderBackgroundBlurDp = clampedBlur,
            fullscreenFolderShowBorder = showBorder ?: prefs.fullscreenFolderShowBorder,
            fullscreenFolderBorderColorHex = if (updateBorderColor) borderColorHex else prefs.fullscreenFolderBorderColorHex,
            fullscreenFolderBorderWidthDp = clampedBorderWidth ?: prefs.fullscreenFolderBorderWidthDp,
            homeFolders = prefs.homeFolders.mapValues { (_, folder) -> folder.copy(colorHex = null) }
        )
    }

    private fun applyBackgroundToHomescreenElements(
        prefs: LauncherPreferences,
        backgroundEnabled: Boolean,
        backgroundColorHex: Long?,
        backgroundOpacity: Float,
        backgroundBlurDp: Float,
        cornerRadiusDp: Int? = null,
        showBorder: Boolean? = null,
        borderColorHex: Long? = null,
        updateBorderColor: Boolean = false,
        borderWidthDp: Float? = null
    ): LauncherPreferences {
        val clampedOpacity = backgroundOpacity.coerceIn(0f, 1f)
        val clampedBlur = backgroundBlurDp.coerceIn(0f, 24f)
        val clampedRadius = cornerRadiusDp?.coerceIn(0, 36)
        val clampedBorderWidth = borderWidthDp?.coerceIn(0.5f, 5f)
        return prefs.copy(
            syncAllWidgetBackgrounds = false,
            widgets = prefs.widgets.map { w ->
                w.copy(
                    backgroundEnabled = backgroundEnabled,
                    backgroundColorHex = backgroundColorHex,
                    backgroundOpacity = clampedOpacity,
                    backgroundBlurDp = clampedBlur,
                    cornerRadiusDp = clampedRadius ?: w.cornerRadiusDp,
                    showBorder = showBorder ?: w.showBorder,
                    borderColorHex = if (updateBorderColor) borderColorHex else w.borderColorHex,
                    borderWidthDp = clampedBorderWidth ?: w.borderWidthDp
                )
            },
            clockBackgroundEnabled = backgroundEnabled,
            clockBackgroundColorHex = backgroundColorHex,
            clockBackgroundOpacity = clampedOpacity,
            clockBackgroundBlurDp = clampedBlur,
            dockBackgroundEnabled = backgroundEnabled,
            dockBackgroundColorHex = backgroundColorHex,
            dockBackgroundOpacity = clampedOpacity,
            dockBackgroundBlurDp = clampedBlur,
            dockCornerRadiusDp = clampedRadius ?: prefs.dockCornerRadiusDp,
            dockShowBorder = showBorder ?: prefs.dockShowBorder,
            dockBorderColorHex = if (updateBorderColor) borderColorHex else prefs.dockBorderColorHex,
            dockBorderWidthDp = clampedBorderWidth ?: prefs.dockBorderWidthDp,
            searchBarBackgroundEnabled = backgroundEnabled,
            searchBarMatchDock = false,
            searchBarColorHex = backgroundColorHex,
            searchBarOpacity = clampedOpacity,
            searchBarBlurDp = clampedBlur,
            searchBarCornerRadiusDp = clampedRadius ?: prefs.searchBarCornerRadiusDp,
            searchBarShowBorder = showBorder ?: prefs.searchBarShowBorder,
            searchBarBorderColorHex = if (updateBorderColor) borderColorHex else prefs.searchBarBorderColorHex,
            searchBarBorderWidthDp = clampedBorderWidth ?: prefs.searchBarBorderWidthDp
        )
    }

    private fun applySyncedBackgroundState(
        prefs: LauncherPreferences,
        backgroundEnabled: Boolean = prefs.dockBackgroundEnabled,
        backgroundColorHex: Long? = prefs.dockBackgroundColorHex,
        backgroundOpacity: Float = prefs.dockBackgroundOpacity,
        backgroundBlurDp: Float = prefs.dockBackgroundBlurDp,
        cornerRadiusDp: Int = prefs.dockCornerRadiusDp,
        showBorder: Boolean = prefs.dockShowBorder,
        borderColorHex: Long? = prefs.dockBorderColorHex,
        borderWidthDp: Float = prefs.dockBorderWidthDp,
        syncDrawerCategoriesAndSearch: Boolean = true
    ): LauncherPreferences {
        val clampedOpacity = backgroundOpacity.coerceIn(0f, 1f)
        val clampedBlur = backgroundBlurDp.coerceIn(0f, 24f)
        val clampedRadius = cornerRadiusDp.coerceIn(0, 36)
        val clampedBorderWidth = borderWidthDp.coerceIn(0.5f, 5f)
        val isOutline = showBorder && (!backgroundEnabled || (clampedOpacity <= 0.01f && clampedBlur <= 0.5f))
        val folderRadiusPct = ((clampedRadius / 36f) * 44f + 6f).roundToInt().coerceIn(6, 50)

        val updatedHomeAndWidgets = prefs.copy(
            dockBackgroundEnabled = backgroundEnabled,
            dockBackgroundColorHex = backgroundColorHex,
            dockBackgroundOpacity = clampedOpacity,
            dockBackgroundBlurDp = clampedBlur,
            dockCornerRadiusDp = clampedRadius,
            dockShowBorder = showBorder,
            dockBorderColorHex = borderColorHex,
            dockBorderWidthDp = clampedBorderWidth,
            searchBarMatchDock = false,
            searchBarBackgroundEnabled = backgroundEnabled,
            searchBarColorHex = backgroundColorHex,
            searchBarOpacity = clampedOpacity,
            searchBarBlurDp = clampedBlur,
            searchBarCornerRadiusDp = clampedRadius,
            searchBarShowBorder = showBorder,
            searchBarBorderColorHex = borderColorHex,
            searchBarBorderWidthDp = clampedBorderWidth,
            clockBackgroundEnabled = backgroundEnabled,
            clockBackgroundColorHex = backgroundColorHex,
            clockBackgroundOpacity = clampedOpacity,
            clockBackgroundBlurDp = clampedBlur,
            widgetCornerRadiusDp = clampedRadius,
            widgetShowBorder = showBorder,
            widgetBorderColorHex = borderColorHex,
            widgetBorderWidthDp = clampedBorderWidth,
            widgets = prefs.widgets.map { w ->
                w.copy(
                    backgroundEnabled = backgroundEnabled,
                    backgroundColorHex = backgroundColorHex,
                    backgroundOpacity = clampedOpacity,
                    backgroundBlurDp = clampedBlur,
                    cornerRadiusDp = clampedRadius,
                    showBorder = showBorder,
                    borderColorHex = borderColorHex,
                    borderWidthDp = clampedBorderWidth
                )
            }
        )

        return if (syncDrawerCategoriesAndSearch) {
            updatedHomeAndWidgets.copy(
                drawerFolderCustomBackground = false,
                drawerFolderBackgroundEnabled = if (isOutline) false else backgroundEnabled,
                drawerFolderColorHex = backgroundColorHex,
                drawerFolderBackgroundOpacity = if (isOutline) 0f else clampedOpacity,
                drawerFolderBackgroundBlurDp = if (isOutline) 0f else clampedBlur,
                drawerFolderCornerRadiusDp = folderRadiusPct,
                drawerFolderShowBorder = showBorder,
                drawerFolderBorderColorHex = borderColorHex,
                drawerFolderBorderWidthDp = clampedBorderWidth,
                drawerSearchBarBackgroundEnabled = backgroundEnabled,
                drawerSearchBarColorHex = backgroundColorHex,
                drawerSearchBarOpacity = clampedOpacity,
                drawerSearchBarBlurDp = clampedBlur,
                drawerSearchBarCornerRadiusDp = clampedRadius,
                drawerSearchBarShowBorder = showBorder,
                drawerSearchBarBorderColorHex = borderColorHex,
                drawerSearchBarBorderWidthDp = clampedBorderWidth
            )
        } else {
            updatedHomeAndWidgets
        }
    }

    enum class SyncSource {
        DOCK,
        SEARCH_BAR,
        WIDGET
    }

    private val _lastFocusedSurface = MutableStateFlow<SyncSource?>(null)
    val lastFocusedSurface: StateFlow<SyncSource?> = _lastFocusedSurface.asStateFlow()

    @Volatile
    private var _lastFocusedWidgetId: String? = null

    fun setFocusedSurface(source: SyncSource, widgetId: String? = null) {
        _lastFocusedSurface.value = source
        if (source == SyncSource.WIDGET && widgetId != null) {
            _lastFocusedWidgetId = widgetId
        }
    }

    fun syncAllFromDesign(
        backgroundEnabled: Boolean,
        backgroundColorHex: Long?,
        backgroundOpacity: Float,
        backgroundBlurDp: Float,
        cornerRadiusDp: Int,
        showBorder: Boolean,
        borderColorHex: Long?,
        borderWidthDp: Float = 1.5f,
        syncText: Boolean = false,
        textColorHex: Long? = null,
        fontPreset: TypographyPreset? = null,
        textSizeScale: Float = 1.0f,
        textBold: Boolean = false,
        textShadowEnabled: Boolean = false,
        textHighContrast: Boolean = false
    ) {
        updatePref { prefs ->
            val synced = applyBackgroundToAllElements(
                prefs = prefs,
                backgroundEnabled = backgroundEnabled,
                backgroundColorHex = backgroundColorHex,
                backgroundOpacity = backgroundOpacity,
                backgroundBlurDp = backgroundBlurDp,
                syncEnabled = false,
                cornerRadiusDp = cornerRadiusDp,
                showBorder = showBorder,
                borderColorHex = borderColorHex,
                updateBorderColor = true,
                borderWidthDp = borderWidthDp
            )
            if (syncText) {
                val targetFont = fontPreset ?: prefs.typographyPreset
                val targetSize = (12f * textSizeScale).roundToInt().coerceIn(9, 18)
                synced.copy(
                    appearanceHomeSyncEnabled = true,
                    drawerCategorySearchSyncEnabled = true,
                    themeHideText = false,
                    typographyPreset = targetFont,
                    themeTextSizeSp = targetSize,
                    themeTextBold = textBold,
                    themeTextShadowEnabled = textShadowEnabled,
                    themeTextColorHex = textColorHex,
                    themeTextHighContrast = textHighContrast,
                    searchBarAppIconColorHex = textColorHex,
                    iconLabelUseTheme = true,
                    iconLabelFontPreset = targetFont,
                    iconLabelSizeSp = targetSize,
                    iconLabelBold = textBold,
                    iconLabelShadowEnabled = textShadowEnabled,
                    iconLabelColorHex = textColorHex,
                    iconLabelHighContrast = textHighContrast,
                    drawerLabelUseTheme = true,
                    drawerLabelFontPreset = targetFont,
                    drawerLabelSizeSp = targetSize,
                    drawerLabelBold = textBold,
                    drawerLabelShadowEnabled = textShadowEnabled,
                    drawerLabelColorHex = textColorHex,
                    drawerLabelHighContrast = textHighContrast,
                    widgets = synced.widgets.map { w ->
                        w.copy(
                            fontPreset = null,
                            textColorHex = textColorHex,
                            textSizeScale = textSizeScale,
                            textBold = textBold,
                            textShadowEnabled = textShadowEnabled,
                            textHighContrast = textHighContrast
                        )
                    }
                )
            } else {
                synced.copy(
                    appearanceHomeSyncEnabled = true,
                    drawerCategorySearchSyncEnabled = true
                )
            }
        }
    }

    fun syncHomescreenBackgrounds(explicitSource: SyncSource? = null) {
        updatePref { prefs ->
            val source = explicitSource ?: _lastFocusedSurface.value ?: when {
                prefs.dockBackgroundEnabled -> SyncSource.DOCK
                prefs.searchBarBackgroundEnabled -> SyncSource.SEARCH_BAR
                prefs.widgets.any { it.backgroundEnabled } -> SyncSource.WIDGET
                else -> SyncSource.DOCK
            }

            when (source) {
                SyncSource.DOCK -> applyBackgroundToHomescreenElements(
                    prefs = prefs,
                    backgroundEnabled = prefs.dockBackgroundEnabled,
                    backgroundColorHex = prefs.dockBackgroundColorHex,
                    backgroundOpacity = prefs.dockBackgroundOpacity,
                    backgroundBlurDp = prefs.dockBackgroundBlurDp,
                    cornerRadiusDp = prefs.dockCornerRadiusDp,
                    showBorder = prefs.dockShowBorder,
                    borderColorHex = prefs.dockBorderColorHex,
                    updateBorderColor = true,
                    borderWidthDp = prefs.dockBorderWidthDp
                )
                SyncSource.SEARCH_BAR -> {
                    val bgEnabled = if (prefs.searchBarMatchDock) prefs.dockBackgroundEnabled else prefs.searchBarBackgroundEnabled
                    val colorHex = if (prefs.searchBarMatchDock) prefs.dockBackgroundColorHex else prefs.searchBarColorHex
                    val opacity = if (prefs.searchBarMatchDock) prefs.dockBackgroundOpacity else prefs.searchBarOpacity
                    val blurDp = if (prefs.searchBarMatchDock) prefs.dockBackgroundBlurDp else prefs.searchBarBlurDp
                    val cornerRadius = if (prefs.searchBarMatchDock) prefs.dockCornerRadiusDp else prefs.searchBarCornerRadiusDp
                    val showBorder = if (prefs.searchBarMatchDock) prefs.dockShowBorder else prefs.searchBarShowBorder
                    val borderColor = if (prefs.searchBarMatchDock) prefs.dockBorderColorHex else prefs.searchBarBorderColorHex
                    val borderWidth = if (prefs.searchBarMatchDock) prefs.dockBorderWidthDp else prefs.searchBarBorderWidthDp

                    applyBackgroundToHomescreenElements(
                        prefs = prefs,
                        backgroundEnabled = bgEnabled,
                        backgroundColorHex = colorHex,
                        backgroundOpacity = opacity,
                        backgroundBlurDp = blurDp,
                        cornerRadiusDp = cornerRadius,
                        showBorder = showBorder,
                        borderColorHex = borderColor,
                        updateBorderColor = true,
                        borderWidthDp = borderWidth
                    )
                }
                SyncSource.WIDGET -> {
                    val widgetSource = _lastFocusedWidgetId?.let { targetId ->
                        prefs.widgets.firstOrNull { it.id == targetId }
                    }
                        ?: prefs.widgets.firstOrNull { it.builtInType == BuiltInWidgetType.CLOCK }
                        ?: prefs.widgets.firstOrNull()
                    if (widgetSource != null) {
                        applyBackgroundToHomescreenElements(
                            prefs = prefs,
                            backgroundEnabled = widgetSource.backgroundEnabled,
                            backgroundColorHex = widgetSource.backgroundColorHex,
                            backgroundOpacity = widgetSource.backgroundOpacity,
                            backgroundBlurDp = widgetSource.backgroundBlurDp,
                            cornerRadiusDp = widgetSource.cornerRadiusDp,
                            showBorder = widgetSource.showBorder,
                            borderColorHex = widgetSource.borderColorHex,
                            updateBorderColor = true,
                            borderWidthDp = widgetSource.borderWidthDp
                        )
                    } else {
                        prefs
                    }
                }
            }
        }
    }

    fun syncAllElse(explicitSource: SyncSource? = null) {
        syncHomescreenBackgrounds(explicitSource)
    }

    fun setSyncAllWidgetBackgrounds(enabled: Boolean) {
        updatePref { prefs ->
            if (enabled) {
                applyBackgroundToAllElements(
                    prefs = prefs,
                    backgroundEnabled = true,
                    backgroundColorHex = prefs.dockBackgroundColorHex,
                    backgroundOpacity = prefs.dockBackgroundOpacity,
                    backgroundBlurDp = prefs.dockBackgroundBlurDp,
                    syncEnabled = true,
                    cornerRadiusDp = prefs.dockCornerRadiusDp,
                    showBorder = prefs.dockShowBorder,
                    borderColorHex = prefs.dockBorderColorHex,
                    updateBorderColor = true,
                    borderWidthDp = prefs.dockBorderWidthDp
                )
            } else {
                prefs.copy(syncAllWidgetBackgrounds = false)
            }
        }
    }

    fun applyBackgroundToAllAndSync(
        backgroundEnabled: Boolean,
        backgroundColorHex: Long?,
        backgroundOpacity: Float,
        backgroundBlurDp: Float,
        syncEnabled: Boolean = true
    ) {
        updatePref { prefs ->
            applyBackgroundToAllElements(
                prefs = prefs,
                backgroundEnabled = backgroundEnabled,
                backgroundColorHex = backgroundColorHex,
                backgroundOpacity = backgroundOpacity,
                backgroundBlurDp = backgroundBlurDp,
                syncEnabled = syncEnabled
            )
        }
    }

    fun setAllBackgroundsEnabled(enabled: Boolean) = updatePref { prefs ->
        applyBackgroundToAllElements(
            prefs = prefs,
            backgroundEnabled = enabled,
            backgroundColorHex = prefs.dockBackgroundColorHex,
            backgroundOpacity = prefs.dockBackgroundOpacity,
            backgroundBlurDp = prefs.dockBackgroundBlurDp,
            syncEnabled = true
        )
    }

    fun setAllBackgroundsColorHex(hex: Long?) = updatePref { prefs ->
        applyBackgroundToAllElements(
            prefs = prefs,
            backgroundEnabled = true,
            backgroundColorHex = hex,
            backgroundOpacity = prefs.dockBackgroundOpacity,
            backgroundBlurDp = prefs.dockBackgroundBlurDp,
            syncEnabled = true
        )
    }

    fun setAllBackgroundsOpacity(opacity: Float) = updatePref { prefs ->
        applyBackgroundToAllElements(
            prefs = prefs,
            backgroundEnabled = true,
            backgroundColorHex = prefs.dockBackgroundColorHex,
            backgroundOpacity = opacity,
            backgroundBlurDp = prefs.dockBackgroundBlurDp,
            syncEnabled = true
        )
    }

    fun setAllBackgroundsBlurDp(blur: Float) = updatePref { prefs ->
        applyBackgroundToAllElements(
            prefs = prefs,
            backgroundEnabled = true,
            backgroundColorHex = prefs.dockBackgroundColorHex,
            backgroundOpacity = prefs.dockBackgroundOpacity,
            backgroundBlurDp = blur,
            syncEnabled = true
        )
    }

    fun resetAllBackgrounds() {
        updatePref { prefs ->
            val defaults = LauncherPreferences()
            prefs.copy(
                syncAllWidgetBackgrounds = false,
                dockBackgroundEnabled = defaults.dockBackgroundEnabled,
                dockBackgroundColorHex = defaults.dockBackgroundColorHex,
                dockBackgroundOpacity = defaults.dockBackgroundOpacity,
                dockBackgroundBlurDp = defaults.dockBackgroundBlurDp,
                dockCornerRadiusDp = defaults.dockCornerRadiusDp,
                dockShowBorder = defaults.dockShowBorder,
                dockBorderColorHex = defaults.dockBorderColorHex,
                dockBorderWidthDp = defaults.dockBorderWidthDp,
                drawerCustomBackground = defaults.drawerCustomBackground,
                drawerBackgroundEnabled = defaults.drawerBackgroundEnabled,
                drawerBackgroundColorHex = defaults.drawerBackgroundColorHex,
                drawerBackgroundOpacity = defaults.drawerBackgroundOpacity,
                drawerBackgroundBlurDp = defaults.drawerBackgroundBlurDp,
                drawerBackgroundShowBorder = defaults.drawerBackgroundShowBorder,
                drawerBackgroundBorderWidthDp = defaults.drawerBackgroundBorderWidthDp,
                searchBarBackgroundEnabled = defaults.searchBarBackgroundEnabled,
                searchBarMatchDock = defaults.searchBarMatchDock,
                searchBarColorHex = defaults.searchBarColorHex,
                searchBarOpacity = defaults.searchBarOpacity,
                searchBarBlurDp = defaults.searchBarBlurDp,
                searchBarCornerRadiusDp = defaults.searchBarCornerRadiusDp,
                searchBarShowBorder = defaults.searchBarShowBorder,
                searchBarBorderColorHex = defaults.searchBarBorderColorHex,
                searchBarBorderWidthDp = defaults.searchBarBorderWidthDp,
                drawerSearchBarBackgroundEnabled = defaults.drawerSearchBarBackgroundEnabled,
                drawerSearchBarColorHex = defaults.drawerSearchBarColorHex,
                drawerSearchBarOpacity = defaults.drawerSearchBarOpacity,
                drawerSearchBarBlurDp = defaults.drawerSearchBarBlurDp,
                drawerSearchBarCornerRadiusDp = defaults.drawerSearchBarCornerRadiusDp,
                drawerSearchBarShowBorder = defaults.drawerSearchBarShowBorder,
                drawerSearchBarBorderColorHex = defaults.drawerSearchBarBorderColorHex,
                drawerSearchBarBorderWidthDp = defaults.drawerSearchBarBorderWidthDp,
                drawerFolderCustomBackground = defaults.drawerFolderCustomBackground,
                drawerFolderBackgroundEnabled = defaults.drawerFolderBackgroundEnabled,
                drawerFolderColorHex = defaults.drawerFolderColorHex,
                drawerFolderBackgroundOpacity = defaults.drawerFolderBackgroundOpacity,
                drawerFolderBackgroundBlurDp = defaults.drawerFolderBackgroundBlurDp,
                drawerFolderCornerRadiusDp = defaults.drawerFolderCornerRadiusDp,
                drawerFolderShowBorder = defaults.drawerFolderShowBorder,
                drawerFolderBorderColorHex = defaults.drawerFolderBorderColorHex,
                drawerFolderBorderWidthDp = defaults.drawerFolderBorderWidthDp,
                drawerCategoryBgEnabled = defaults.drawerCategoryBgEnabled,
                drawerCategoryBgUseWallpaper = defaults.drawerCategoryBgUseWallpaper,
                drawerCategoryBgCustomWallpaperUri = defaults.drawerCategoryBgCustomWallpaperUri,
                drawerCategoryBgColorHex = defaults.drawerCategoryBgColorHex,
                drawerCategoryBgOpacity = defaults.drawerCategoryBgOpacity,
                drawerCategoryBgBlurDp = defaults.drawerCategoryBgBlurDp,
                fullscreenFolderBackgroundEnabled = defaults.fullscreenFolderBackgroundEnabled,
                fullscreenFolderUseWallpaper = defaults.fullscreenFolderUseWallpaper,
                fullscreenFolderColorHex = defaults.fullscreenFolderColorHex,
                fullscreenFolderBackgroundOpacity = defaults.fullscreenFolderBackgroundOpacity,
                fullscreenFolderBackgroundBlurDp = defaults.fullscreenFolderBackgroundBlurDp,
                fullscreenFolderCornerRadiusDp = defaults.fullscreenFolderCornerRadiusDp,
                fullscreenFolderShowBorder = defaults.fullscreenFolderShowBorder,
                fullscreenFolderBorderColorHex = defaults.fullscreenFolderBorderColorHex,
                fullscreenFolderBorderWidthDp = defaults.fullscreenFolderBorderWidthDp,
                clockBackgroundEnabled = defaults.clockBackgroundEnabled,
                clockBackgroundColorHex = defaults.clockBackgroundColorHex,
                clockBackgroundOpacity = defaults.clockBackgroundOpacity,
                clockBackgroundBlurDp = defaults.clockBackgroundBlurDp,
                widgets = prefs.widgets.map { w ->
                    val isClock = w.builtInType == BuiltInWidgetType.CLOCK
                    w.copy(
                        backgroundEnabled = false,
                        backgroundColorHex = null,
                        backgroundOpacity = 0.34f,
                        backgroundBlurDp = 10f,
                        cornerRadiusDp = 22,
                        showBorder = false,
                        borderColorHex = null,
                        borderWidthDp = 1.5f
                    )
                }
            )
        }
    }

    private fun mutateWidgetAtomically(
        widgetId: String,
        syncClockPrefs: Boolean = false,
        trackBackgroundFocus: Boolean = false,
        transform: (HomeWidgetItem) -> HomeWidgetItem
    ) {
        if (trackBackgroundFocus) {
            _lastFocusedSurface.value = SyncSource.WIDGET
            _lastFocusedWidgetId = widgetId
        }
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                var updatedClockWidget: HomeWidgetItem? = null
                val nextWidgets = prefs.widgets.map { w ->
                    if (w.id == widgetId) {
                        val updated = transform(w)
                        if (updated.builtInType == BuiltInWidgetType.CLOCK) {
                            updatedClockWidget = updated
                        }
                        updated
                    } else {
                        w
                    }
                }
                val clock = if (syncClockPrefs) updatedClockWidget else null
                if (clock != null) {
                    prefs.copy(
                        widgets = nextWidgets,
                        clockBackgroundEnabled = clock.backgroundEnabled,
                        clockBackgroundColorHex = clock.backgroundColorHex,
                        clockBackgroundOpacity = clock.backgroundOpacity,
                        clockBackgroundBlurDp = clock.backgroundBlurDp
                    )
                } else {
                    prefs.copy(widgets = nextWidgets)
                }
            }
        }
    }

    fun setWidgetItemBackgroundEnabled(widgetId: String, enabled: Boolean) {
        mutateWidgetAtomically(widgetId, syncClockPrefs = true, trackBackgroundFocus = true) { w ->
            if (!enabled) {
                w.copy(
                    backgroundEnabled = false,
                    backgroundOpacity = 0f,
                    backgroundBlurDp = 0f,
                    showBorder = false
                )
            } else {
                val needsFrostedRestore = w.backgroundOpacity <= 0.01f && w.backgroundBlurDp <= 0.5f
                w.copy(
                    backgroundEnabled = true,
                    backgroundOpacity = if (needsFrostedRestore) 0.34f else w.backgroundOpacity,
                    backgroundBlurDp = if (needsFrostedRestore) 10f else w.backgroundBlurDp
                )
            }
        }
    }

    fun setWidgetItemBackgroundColorHex(widgetId: String, hex: Long?) {
        mutateWidgetAtomically(widgetId, syncClockPrefs = true, trackBackgroundFocus = true) { w ->
            w.copy(backgroundColorHex = hex)
        }
    }

    fun setWidgetItemBackgroundOpacity(widgetId: String, opacity: Float) {
        val clamped = opacity.coerceIn(0f, 1f)
        mutateWidgetAtomically(widgetId, syncClockPrefs = true, trackBackgroundFocus = true) { w ->
            w.copy(backgroundOpacity = clamped)
        }
    }

    fun setWidgetItemBackgroundBlurDp(widgetId: String, blurDp: Float) {
        val clamped = blurDp.coerceIn(0f, 24f)
        mutateWidgetAtomically(widgetId, syncClockPrefs = true, trackBackgroundFocus = true) { w ->
            w.copy(backgroundBlurDp = clamped)
        }
    }

    fun setWidgetItemCornerRadiusDp(widgetId: String, cornerRadiusDp: Int) {
        val clamped = cornerRadiusDp.coerceIn(0, 36)
        mutateWidgetAtomically(widgetId, trackBackgroundFocus = true) { w ->
            w.copy(cornerRadiusDp = clamped)
        }
    }

    fun setWidgetItemShowBorder(widgetId: String, showBorder: Boolean) {
        mutateWidgetAtomically(widgetId, trackBackgroundFocus = true) { w ->
            w.copy(showBorder = showBorder)
        }
    }

    fun setWidgetItemBorderColorHex(widgetId: String, hex: Long?) {
        mutateWidgetAtomically(widgetId, trackBackgroundFocus = true) { w ->
            w.copy(borderColorHex = hex)
        }
    }

    fun setWidgetItemBorderWidthDp(widgetId: String, widthDp: Float) {
        val clamped = widthDp.coerceIn(0.5f, 5f)
        mutateWidgetAtomically(widgetId, trackBackgroundFocus = true) { w ->
            w.copy(borderWidthDp = clamped)
        }
    }

    fun applyWidgetDesignPreset(
        widgetId: String,
        backgroundEnabled: Boolean,
        opacity: Float,
        blurDp: Float,
        cornerRadiusDp: Int,
        showBorder: Boolean
    ) {
        val clampedOpacity = opacity.coerceIn(0f, 1f)
        val clampedBlur = blurDp.coerceIn(0f, 24f)
        val clampedRadius = cornerRadiusDp.coerceIn(0, 36)
        mutateWidgetAtomically(widgetId, syncClockPrefs = true, trackBackgroundFocus = true) { w ->
            w.copy(
                backgroundEnabled = backgroundEnabled,
                backgroundOpacity = clampedOpacity,
                backgroundBlurDp = clampedBlur,
                cornerRadiusDp = clampedRadius,
                showBorder = showBorder
            )
        }
    }

    fun syncAllFromWidget(widgetId: String) {
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                val source = prefs.widgets.firstOrNull { it.id == widgetId } ?: return@update prefs
                val synced = applyBackgroundToAllElements(
                    prefs = prefs,
                    backgroundEnabled = source.backgroundEnabled,
                    backgroundColorHex = source.backgroundColorHex,
                    backgroundOpacity = source.backgroundOpacity,
                    backgroundBlurDp = source.backgroundBlurDp,
                    syncEnabled = false,
                    cornerRadiusDp = source.cornerRadiusDp,
                    showBorder = source.showBorder,
                    borderColorHex = source.borderColorHex,
                    updateBorderColor = true,
                    borderWidthDp = source.borderWidthDp
                )
                val targetFontPreset = source.fontPreset ?: prefs.typographyPreset
                val targetLabelSizeSp = (12f * source.textSizeScale).roundToInt().coerceIn(9, 16)
                synced.copy(
                    appearanceHomeSyncEnabled = true,
                    drawerCategorySearchSyncEnabled = true,
                    themeHideText = false,
                    typographyPreset = targetFontPreset,
                    themeTextSizeSp = targetLabelSizeSp,
                    themeTextBold = source.textBold,
                    themeTextShadowEnabled = source.textShadowEnabled,
                    themeTextColorHex = source.textColorHex,
                    themeTextHighContrast = source.textHighContrast,
                    widgets = synced.widgets.map { w ->
                        w.copy(
                            fontPreset = null,
                            textColorHex = source.textColorHex,
                            textSizeScale = source.textSizeScale,
                            textBold = source.textBold,
                            textShadowEnabled = source.textShadowEnabled,
                            textHighContrast = source.textHighContrast
                        )
                    },
                    searchBarAppIconColorHex = source.textColorHex,
                    iconLabelUseTheme = true,
                    iconLabelFontPreset = targetFontPreset,
                    iconLabelSizeSp = targetLabelSizeSp,
                    iconLabelBold = source.textBold,
                    iconLabelShadowEnabled = source.textShadowEnabled,
                    iconLabelColorHex = source.textColorHex,
                    iconLabelHighContrast = source.textHighContrast,
                    drawerLabelUseTheme = true,
                    drawerLabelFontPreset = targetFontPreset,
                    drawerLabelSizeSp = targetLabelSizeSp,
                    drawerLabelBold = source.textBold,
                    drawerLabelShadowEnabled = source.textShadowEnabled,
                    drawerLabelColorHex = source.textColorHex,
                    drawerLabelHighContrast = source.textHighContrast
                )
            }
        }
    }

    fun setWidgetItemFontPreset(widgetId: String, fontPreset: TypographyPreset?) {
        mutateWidgetAtomically(widgetId) { w ->
            w.copy(fontPreset = fontPreset)
        }
    }

    fun setWidgetItemTextColorHex(widgetId: String, hex: Long?) {
        mutateWidgetAtomically(widgetId) { w ->
            w.copy(textColorHex = hex)
        }
    }

    fun setWidgetItemTextSizeScale(widgetId: String, scale: Float) {
        val clamped = scale.coerceIn(0.8f, 1.4f)
        mutateWidgetAtomically(widgetId) { w ->
            w.copy(textSizeScale = clamped)
        }
    }

    fun setWidgetItemTextBold(widgetId: String, bold: Boolean) {
        mutateWidgetAtomically(widgetId) { w ->
            w.copy(textBold = bold)
        }
    }

    fun setWidgetItemTextShadowEnabled(widgetId: String, shadowEnabled: Boolean) {
        mutateWidgetAtomically(widgetId) { w ->
            w.copy(textShadowEnabled = shadowEnabled)
        }
    }

    fun setWidgetItemTextHighContrast(widgetId: String, highContrast: Boolean) {
        mutateWidgetAtomically(widgetId) { w ->
            w.copy(textHighContrast = highContrast)
        }
    }

    fun resetWidgetStyle(widgetId: String) {
        updatePref { prefs ->
            val wb = resolveDefaultWidgetBackdrop(prefs)
            prefs.copy(
                widgets = prefs.widgets.map { w ->
                    if (w.id != widgetId) {
                        w
                    } else {
                        w.copy(
                            backgroundEnabled = wb.backgroundEnabled,
                            backgroundColorHex = wb.backgroundColorHex,
                            backgroundOpacity = wb.backgroundOpacity,
                            backgroundBlurDp = wb.backgroundBlurDp,
                            cornerRadiusDp = wb.cornerRadiusDp,
                            showBorder = wb.showBorder,
                            borderColorHex = wb.borderColorHex,
                            borderWidthDp = wb.borderWidthDp,
                            fontPreset = null,
                            textColorHex = null,
                            textSizeScale = 1f,
                            textBold = false,
                            textShadowEnabled = false,
                            textHighContrast = false
                        )
                    }
                }
            )
        }
    }

    fun updateWidgetAppearance(
        widgetId: String,
        backgroundEnabled: Boolean,
        backgroundColorHex: Long?,
        backgroundOpacity: Float,
        backgroundBlurDp: Float
    ) {
        _lastFocusedSurface.value = SyncSource.WIDGET
        _lastFocusedWidgetId = widgetId
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                if (prefs.syncAllWidgetBackgrounds) {
                    return@update applyBackgroundToAllElements(
                        prefs = prefs,
                        backgroundEnabled = backgroundEnabled,
                        backgroundColorHex = backgroundColorHex,
                        backgroundOpacity = backgroundOpacity,
                        backgroundBlurDp = backgroundBlurDp,
                        syncEnabled = true
                    )
                }
                var updatedClock = false
                val nextWidgets = prefs.widgets.map { w ->
                    if (w.id == widgetId) {
                        if (w.builtInType == BuiltInWidgetType.CLOCK) {
                            updatedClock = true
                        }
                        w.copy(
                            backgroundEnabled = backgroundEnabled,
                            backgroundColorHex = backgroundColorHex,
                            backgroundOpacity = backgroundOpacity.coerceIn(0f, 1f),
                            backgroundBlurDp = backgroundBlurDp.coerceIn(0f, 24f)
                        )
                    } else {
                        w
                    }
                }
                if (updatedClock) {
                    prefs.copy(
                        widgets = nextWidgets,
                        clockBackgroundEnabled = backgroundEnabled,
                        clockBackgroundColorHex = backgroundColorHex,
                        clockBackgroundOpacity = backgroundOpacity.coerceIn(0f, 1f),
                        clockBackgroundBlurDp = backgroundBlurDp.coerceIn(0f, 24f)
                    )
                } else {
                    prefs.copy(widgets = nextWidgets)
                }
            }
        }
    }

    fun updateWidgetTextStyle(
        widgetId: String,
        fontPreset: TypographyPreset?,
        textColorHex: Long?,
        textSizeScale: Float,
        textBold: Boolean,
        textShadowEnabled: Boolean,
        textHighContrast: Boolean
    ) {
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                val nextWidgets = prefs.widgets.map { w ->
                    if (w.id == widgetId) {
                        w.copy(
                            fontPreset = fontPreset,
                            textColorHex = textColorHex,
                            textSizeScale = textSizeScale.coerceIn(0.8f, 1.4f),
                            textBold = textBold,
                            textShadowEnabled = textShadowEnabled,
                            textHighContrast = textHighContrast
                        )
                    } else {
                        w
                    }
                }
                prefs.copy(widgets = nextWidgets)
            }
        }
    }

    fun updateQuickNote(text: String) {
        viewModelScope.launch {
            preferencesRepository.update { it.copy(quickNoteText = text) }
        }
    }

    // --- Settings mutations ---
    fun setThemeMode(mode: ThemeMode, markCustomStyle: Boolean = true) =
        updatePref(markCustomStyleIfChanged = markCustomStyle) { it.copy(themeMode = mode) }
    fun setAppearanceHomeSyncEnabled(enabled: Boolean) = updatePref { it.copy(appearanceHomeSyncEnabled = enabled) }

    private data class GlobalPresetSurfaceStyle(
        val themeMode: ThemeMode,
        val accentPalette: AccentPalette,
        val typographyPreset: TypographyPreset,
        val dynamicColorEnabled: Boolean? = null,
        val wallpaperStyle: WallpaperStyle? = null,
        val bgEnabled: Boolean,
        val colorHex: Long?,
        val opacity: Float,
        val blurDp: Float,
        val cornerRadiusDp: Int,
        val showBorder: Boolean,
        val borderColorHex: Long?,
        val borderWidthDp: Float,
        val folderColorHex: Long?,
        val folderCornerRadiusDp: Int,
        val drawerBgEnabled: Boolean,
        val drawerBgColorHex: Long?,
        val drawerBgOpacity: Float,
        val drawerBgBlurDp: Float,
        val textSizeSp: Int = 12,
        val textBold: Boolean = false,
        val textShadow: Boolean = true,
        val textHighContrast: Boolean = false,
        val textColorHex: Long? = 0xFFFFFFFFL,
        val hideText: Boolean = false,
        val showHomeLabels: Boolean = true,
        val showDockLabels: Boolean = false,
        val widgetBgEnabled: Boolean = bgEnabled,
        val widgetColorHex: Long? = colorHex,
        val widgetOpacity: Float = opacity,
        val widgetBlurDp: Float = blurDp,
        val widgetCornerRadiusDp: Int = cornerRadiusDp,
        val widgetShowBorder: Boolean = showBorder,
        val widgetBorderColorHex: Long? = borderColorHex,
        val widgetBorderWidthDp: Float = borderWidthDp
    )

    private fun extractCurrentWallpaperPalette(prefs: LauncherPreferences): WallpaperPalette {
        return WallpaperPaletteExtractor.extract(
            context = getApplication(),
            style = prefs.wallpaperStyle,
            customWallpaperUri = prefs.customWallpaperUri,
            fallbackAccent = prefs.accentPalette,
            fallbackDark = prefs.themeMode == ThemeMode.DARK
        ).also { _wallpaperPalette.value = it }
    }

    private fun globalPresetSurfaceStyle(
        preset: GlobalStylePreset,
        prefs: LauncherPreferences,
        wallpaperPaletteOverride: WallpaperPalette? = null
    ): GlobalPresetSurfaceStyle {
        val d = LauncherPreferences()
        return when (preset) {
            GlobalStylePreset.WALLPAPER_FROST -> {
                val wp = wallpaperPaletteOverride ?: extractCurrentWallpaperPalette(prefs)
                GlobalPresetSurfaceStyle(
                    themeMode = wp.suggestedThemeMode,
                    accentPalette = wp.closestAccentPalette,
                    typographyPreset = preset.textFontPreset,
                    dynamicColorEnabled = true,
                    bgEnabled = true,
                    colorHex = wp.surfaceTintArgb,
                    opacity = if (wp.isLightWallpaper) 0.48f else 0.42f,
                    blurDp = 12f,
                    cornerRadiusDp = 24,
                    showBorder = true,
                    borderColorHex = wp.borderArgb,
                    borderWidthDp = 1.2f,
                    folderColorHex = wp.folderSurfaceArgb,
                    folderCornerRadiusDp = 24,
                    drawerBgEnabled = true,
                    drawerBgColorHex = wp.drawerSurfaceArgb,
                    drawerBgOpacity = if (wp.isLightWallpaper) 0.68f else 0.78f,
                    drawerBgBlurDp = 14f,
                    textSizeSp = preset.textSizeSp,
                    textBold = preset.textBold,
                    textShadow = !wp.isLightWallpaper,
                    textHighContrast = wp.isLightWallpaper,
                    textColorHex = wp.textArgb
                )
            }
            GlobalStylePreset.WALLPAPER_MATTE -> {
                val wp = wallpaperPaletteOverride ?: extractCurrentWallpaperPalette(prefs)
                GlobalPresetSurfaceStyle(
                    themeMode = wp.suggestedThemeMode,
                    accentPalette = wp.closestAccentPalette,
                    typographyPreset = preset.textFontPreset,
                    dynamicColorEnabled = true,
                    bgEnabled = true,
                    colorHex = wp.matteSurfaceArgb,
                    opacity = 0.94f,
                    blurDp = 0f,
                    cornerRadiusDp = 18,
                    showBorder = true,
                    borderColorHex = wp.primaryArgb,
                    borderWidthDp = 1.2f,
                    folderColorHex = wp.matteSurfaceArgb,
                    folderCornerRadiusDp = 20,
                    drawerBgEnabled = true,
                    drawerBgColorHex = wp.drawerSurfaceArgb,
                    drawerBgOpacity = 0.94f,
                    drawerBgBlurDp = 0f,
                    textSizeSp = preset.textSizeSp,
                    textBold = preset.textBold,
                    textShadow = false,
                    textHighContrast = true,
                    textColorHex = wp.matteTextArgb
                )
            }
            GlobalStylePreset.WALLPAPER_EDITORIAL -> {
                val wp = wallpaperPaletteOverride ?: extractCurrentWallpaperPalette(prefs)
                GlobalPresetSurfaceStyle(
                    themeMode = wp.suggestedThemeMode,
                    accentPalette = wp.closestAccentPalette,
                    typographyPreset = preset.textFontPreset,
                    dynamicColorEnabled = true,
                    bgEnabled = true,
                    colorHex = wp.surfaceTintArgb,
                    opacity = if (wp.isLightWallpaper) 0.56f else 0.48f,
                    blurDp = 10f,
                    cornerRadiusDp = 22,
                    showBorder = true,
                    borderColorHex = wp.secondaryArgb,
                    borderWidthDp = 1.5f,
                    folderColorHex = wp.folderSurfaceArgb,
                    folderCornerRadiusDp = 24,
                    drawerBgEnabled = true,
                    drawerBgColorHex = wp.drawerSurfaceArgb,
                    drawerBgOpacity = if (wp.isLightWallpaper) 0.74f else 0.84f,
                    drawerBgBlurDp = 12f,
                    textSizeSp = preset.textSizeSp,
                    textBold = preset.textBold,
                    textShadow = true,
                    textHighContrast = wp.isLightWallpaper,
                    textColorHex = wp.textArgb
                )
            }
            GlobalStylePreset.CUSTOM -> GlobalPresetSurfaceStyle(
                themeMode = prefs.themeMode,
                accentPalette = prefs.accentPalette,
                typographyPreset = prefs.typographyPreset,
                wallpaperStyle = prefs.wallpaperStyle,
                bgEnabled = prefs.universalBackgroundEnabled,
                colorHex = prefs.universalBackgroundColorHex,
                opacity = prefs.universalBackgroundOpacity,
                blurDp = prefs.universalBackgroundBlurDp,
                cornerRadiusDp = prefs.universalBackgroundCornerRadiusDp,
                showBorder = prefs.universalBackgroundShowBorder,
                borderColorHex = prefs.universalBackgroundBorderColorHex,
                borderWidthDp = prefs.universalBackgroundBorderWidthDp,
                folderColorHex = prefs.universalBackgroundColorHex,
                folderCornerRadiusDp = prefs.universalBackgroundCornerRadiusDp,
                drawerBgEnabled = prefs.universalBackgroundEnabled,
                drawerBgColorHex = prefs.universalBackgroundColorHex,
                drawerBgOpacity = prefs.universalBackgroundOpacity,
                drawerBgBlurDp = prefs.universalBackgroundBlurDp,
                textSizeSp = prefs.themeTextSizeSp,
                textBold = prefs.themeTextBold,
                textShadow = prefs.themeTextShadowEnabled,
                textHighContrast = prefs.themeTextHighContrast,
                textColorHex = prefs.themeTextColorHex,
                hideText = prefs.themeHideText
            )
            GlobalStylePreset.DEFAULT -> GlobalPresetSurfaceStyle(
                themeMode = d.themeMode,
                accentPalette = d.accentPalette,
                typographyPreset = preset.textFontPreset,
                wallpaperStyle = d.wallpaperStyle,
                bgEnabled = d.dockBackgroundEnabled,
                colorHex = d.dockBackgroundColorHex,
                opacity = d.dockBackgroundOpacity,
                blurDp = d.dockBackgroundBlurDp,
                cornerRadiusDp = d.dockCornerRadiusDp,
                showBorder = d.dockShowBorder,
                borderColorHex = d.dockBorderColorHex,
                borderWidthDp = d.dockBorderWidthDp,
                folderColorHex = d.drawerFolderColorHex,
                folderCornerRadiusDp = d.drawerFolderCornerRadiusDp,
                drawerBgEnabled = d.drawerBackgroundEnabled,
                drawerBgColorHex = d.drawerBackgroundColorHex,
                drawerBgOpacity = d.drawerBackgroundOpacity,
                drawerBgBlurDp = d.drawerBackgroundBlurDp,
                textSizeSp = preset.textSizeSp,
                textBold = preset.textBold,
                textShadow = preset.textShadow,
                textHighContrast = preset.textHighContrast,
                textColorHex = preset.textColorHex,
                widgetBgEnabled = d.clockBackgroundEnabled,
                widgetColorHex = d.clockBackgroundColorHex,
                widgetOpacity = d.clockBackgroundOpacity,
                widgetBlurDp = d.clockBackgroundBlurDp,
                widgetCornerRadiusDp = d.widgetCornerRadiusDp,
                widgetShowBorder = d.widgetShowBorder,
                widgetBorderColorHex = d.widgetBorderColorHex,
                widgetBorderWidthDp = d.widgetBorderWidthDp
            )
            GlobalStylePreset.FROSTED_CLEAR -> GlobalPresetSurfaceStyle(
                themeMode = ThemeMode.SYSTEM,
                accentPalette = AccentPalette.SLATE,
                typographyPreset = preset.textFontPreset,
                bgEnabled = true,
                colorHex = 0xFFFFFFFFL,
                opacity = 0.14f,
                blurDp = 6f,
                cornerRadiusDp = 22,
                showBorder = true,
                borderColorHex = 0xFFFFFFFFL,
                borderWidthDp = 1.0f,
                folderColorHex = 0xFFFFFFFFL,
                folderCornerRadiusDp = 24,
                drawerBgEnabled = false,
                drawerBgColorHex = null,
                drawerBgOpacity = 0f,
                drawerBgBlurDp = 0f,
                textSizeSp = preset.textSizeSp,
                textBold = preset.textBold,
                textShadow = preset.textShadow,
                textHighContrast = preset.textHighContrast,
                textColorHex = preset.textColorHex
            )
            GlobalStylePreset.ROUNDED -> GlobalPresetSurfaceStyle(
                themeMode = ThemeMode.SYSTEM,
                accentPalette = AccentPalette.SLATE,
                typographyPreset = preset.textFontPreset,
                bgEnabled = true,
                colorHex = null,
                opacity = 0.42f,
                blurDp = 6f,
                cornerRadiusDp = 34,
                showBorder = false,
                borderColorHex = null,
                borderWidthDp = 1.0f,
                folderColorHex = 0xFFF4F1EAL,
                folderCornerRadiusDp = 38,
                drawerBgEnabled = true,
                drawerBgColorHex = null,
                drawerBgOpacity = 0.22f,
                drawerBgBlurDp = 0f,
                textSizeSp = preset.textSizeSp,
                textBold = preset.textBold,
                textShadow = preset.textShadow,
                textHighContrast = preset.textHighContrast,
                textColorHex = preset.textColorHex
            )
            GlobalStylePreset.MATTE_SOLID -> GlobalPresetSurfaceStyle(
                themeMode = ThemeMode.SYSTEM,
                accentPalette = AccentPalette.SAND,
                typographyPreset = preset.textFontPreset,
                bgEnabled = true,
                colorHex = null,
                opacity = 0.94f,
                blurDp = 0f,
                cornerRadiusDp = 16,
                showBorder = true,
                borderColorHex = null,
                borderWidthDp = 1.0f,
                folderColorHex = 0xFFF4F1EAL,
                folderCornerRadiusDp = 18,
                drawerBgEnabled = true,
                drawerBgColorHex = null,
                drawerBgOpacity = 0.94f,
                drawerBgBlurDp = 0f,
                textSizeSp = preset.textSizeSp,
                textBold = preset.textBold,
                textShadow = preset.textShadow,
                textHighContrast = preset.textHighContrast,
                textColorHex = preset.textColorHex
            )
            GlobalStylePreset.NEON_CYBER -> GlobalPresetSurfaceStyle(
                themeMode = ThemeMode.DARK,
                accentPalette = AccentPalette.SLATE,
                typographyPreset = preset.textFontPreset,
                bgEnabled = true,
                colorHex = 0xFF00E5FFL,
                opacity = 0.28f,
                blurDp = 14f,
                cornerRadiusDp = 20,
                showBorder = true,
                borderColorHex = 0xFF00E5FFL,
                borderWidthDp = 2.0f,
                folderColorHex = 0xFF003344L,
                folderCornerRadiusDp = 22,
                drawerBgEnabled = true,
                drawerBgColorHex = 0xFF001122L,
                drawerBgOpacity = 0.85f,
                drawerBgBlurDp = 16f,
                textSizeSp = preset.textSizeSp,
                textBold = preset.textBold,
                textShadow = preset.textShadow,
                textHighContrast = preset.textHighContrast,
                textColorHex = preset.textColorHex
            )
            GlobalStylePreset.MIDNIGHT_AMOLED -> GlobalPresetSurfaceStyle(
                themeMode = ThemeMode.DARK,
                accentPalette = AccentPalette.SLATE,
                typographyPreset = preset.textFontPreset,
                bgEnabled = true,
                colorHex = 0xFF0A0A0AL,
                opacity = 0.98f,
                blurDp = 0f,
                cornerRadiusDp = 18,
                showBorder = true,
                borderColorHex = 0xFF333333L,
                borderWidthDp = 1.0f,
                folderColorHex = 0xFF141414L,
                folderCornerRadiusDp = 20,
                drawerBgEnabled = true,
                drawerBgColorHex = 0xFF000000L,
                drawerBgOpacity = 0.98f,
                drawerBgBlurDp = 0f,
                textSizeSp = preset.textSizeSp,
                textBold = preset.textBold,
                textShadow = preset.textShadow,
                textHighContrast = preset.textHighContrast,
                textColorHex = preset.textColorHex
            )
            GlobalStylePreset.SUNSET_GLOW -> GlobalPresetSurfaceStyle(
                themeMode = ThemeMode.LIGHT,
                accentPalette = AccentPalette.SAND,
                typographyPreset = preset.textFontPreset,
                bgEnabled = true,
                colorHex = 0xFFFF7043L,
                opacity = 0.32f,
                blurDp = 10f,
                cornerRadiusDp = 26,
                showBorder = true,
                borderColorHex = 0xFFFFAB91L,
                borderWidthDp = 1.5f,
                folderColorHex = 0xFFFFCCBCL,
                folderCornerRadiusDp = 28,
                drawerBgEnabled = true,
                drawerBgColorHex = 0xFFFFF3E0L,
                drawerBgOpacity = 0.78f,
                drawerBgBlurDp = 12f,
                textSizeSp = preset.textSizeSp,
                textBold = preset.textBold,
                textShadow = preset.textShadow,
                textHighContrast = preset.textHighContrast,
                textColorHex = preset.textColorHex
            )
            GlobalStylePreset.ARCTIC_FROST -> GlobalPresetSurfaceStyle(
                themeMode = ThemeMode.LIGHT,
                accentPalette = AccentPalette.SLATE,
                typographyPreset = preset.textFontPreset,
                bgEnabled = true,
                colorHex = 0xFFE0F7FAL,
                opacity = 0.45f,
                blurDp = 12f,
                cornerRadiusDp = 24,
                showBorder = true,
                borderColorHex = 0xFF80D8FFL,
                borderWidthDp = 1.2f,
                folderColorHex = 0xFFB2EBF2L,
                folderCornerRadiusDp = 24,
                drawerBgEnabled = true,
                drawerBgColorHex = 0xFFE0F7FAL,
                drawerBgOpacity = 0.65f,
                drawerBgBlurDp = 14f,
                textSizeSp = preset.textSizeSp,
                textBold = preset.textBold,
                textShadow = preset.textShadow,
                textHighContrast = preset.textHighContrast,
                textColorHex = preset.textColorHex
            )
            GlobalStylePreset.EMERALD_HAZE -> GlobalPresetSurfaceStyle(
                themeMode = ThemeMode.DARK,
                accentPalette = AccentPalette.SAGE,
                typographyPreset = preset.textFontPreset,
                bgEnabled = true,
                colorHex = 0xFF004D40L,
                opacity = 0.42f,
                blurDp = 10f,
                cornerRadiusDp = 22,
                showBorder = true,
                borderColorHex = 0xFF00C853L,
                borderWidthDp = 1.5f,
                folderColorHex = 0xFF00332CL,
                folderCornerRadiusDp = 22,
                drawerBgEnabled = true,
                drawerBgColorHex = 0xFF00251AL,
                drawerBgOpacity = 0.82f,
                drawerBgBlurDp = 12f,
                textSizeSp = preset.textSizeSp,
                textBold = preset.textBold,
                textShadow = preset.textShadow,
                textHighContrast = preset.textHighContrast,
                textColorHex = preset.textColorHex
            )
            GlobalStylePreset.ROYAL_AMETHYST -> GlobalPresetSurfaceStyle(
                themeMode = ThemeMode.DARK,
                accentPalette = AccentPalette.SLATE,
                typographyPreset = preset.textFontPreset,
                bgEnabled = true,
                colorHex = 0xFF311B92L,
                opacity = 0.45f,
                blurDp = 12f,
                cornerRadiusDp = 22,
                showBorder = true,
                borderColorHex = 0xFF7C4DFFL,
                borderWidthDp = 1.5f,
                folderColorHex = 0xFF211155L,
                folderCornerRadiusDp = 24,
                drawerBgEnabled = true,
                drawerBgColorHex = 0xFF120831L,
                drawerBgOpacity = 0.88f,
                drawerBgBlurDp = 14f,
                textSizeSp = preset.textSizeSp,
                textBold = preset.textBold,
                textShadow = preset.textShadow,
                textHighContrast = preset.textHighContrast,
                textColorHex = preset.textColorHex
            )
            GlobalStylePreset.VINTAGE_SEPIA -> GlobalPresetSurfaceStyle(
                themeMode = ThemeMode.LIGHT,
                accentPalette = AccentPalette.SAND,
                typographyPreset = preset.textFontPreset,
                bgEnabled = true,
                colorHex = 0xFFD7CCC8L,
                opacity = 0.60f,
                blurDp = 6f,
                cornerRadiusDp = 20,
                showBorder = true,
                borderColorHex = 0xFF8D6E63L,
                borderWidthDp = 1.0f,
                folderColorHex = 0xFFEFEBE9L,
                folderCornerRadiusDp = 22,
                drawerBgEnabled = true,
                drawerBgColorHex = 0xFFEFEBE9L,
                drawerBgOpacity = 0.82f,
                drawerBgBlurDp = 8f,
                textSizeSp = preset.textSizeSp,
                textBold = preset.textBold,
                textShadow = preset.textShadow,
                textHighContrast = preset.textHighContrast,
                textColorHex = preset.textColorHex
            )
            GlobalStylePreset.OBSIDIAN_GOLD -> GlobalPresetSurfaceStyle(
                themeMode = ThemeMode.DARK,
                accentPalette = AccentPalette.SAND,
                typographyPreset = preset.textFontPreset,
                bgEnabled = true,
                colorHex = 0xFF1A1A1AL,
                opacity = 0.90f,
                blurDp = 0f,
                cornerRadiusDp = 20,
                showBorder = true,
                borderColorHex = 0xFFFFD700L,
                borderWidthDp = 1.5f,
                folderColorHex = 0xFF2A2A2AL,
                folderCornerRadiusDp = 22,
                drawerBgEnabled = true,
                drawerBgColorHex = 0xFF0F0F0FL,
                drawerBgOpacity = 0.95f,
                drawerBgBlurDp = 0f,
                textSizeSp = preset.textSizeSp,
                textBold = preset.textBold,
                textShadow = preset.textShadow,
                textHighContrast = preset.textHighContrast,
                textColorHex = preset.textColorHex
            )
        }
    }

    private fun activeGlobalStylePresetOrNull(prefs: LauncherPreferences): GlobalStylePreset? {
        val raw = prefs.activeGlobalStylePreset?.takeIf { it.isNotBlank() } ?: return null
        return runCatching { GlobalStylePreset.valueOf(raw) }.getOrNull()
    }

    /**
     * Resolves the default backdrop for newly added or reset widgets:
     * uses the active Universal Backdrop preset unless Widget Overwrite is enabled,
     * otherwise uses the Widget section settings.
     */
    fun resolveDefaultWidgetBackdrop(
        prefs: LauncherPreferences = preferences.value,
        useCachedPalette: Boolean = false
    ): ResolvedWidgetBackdrop {
        val activePreset = activeGlobalStylePresetOrNull(prefs)
        return if (activePreset != null && !prefs.widgetBackgroundOverwrite) {
            val paletteOverride = if (useCachedPalette) _wallpaperPalette.value else null
            val s = globalPresetSurfaceStyle(
                preset = activePreset,
                prefs = prefs,
                wallpaperPaletteOverride = paletteOverride
            )
            ResolvedWidgetBackdrop(
                backgroundEnabled = s.widgetBgEnabled,
                backgroundColorHex = s.widgetColorHex,
                backgroundOpacity = s.widgetOpacity,
                backgroundBlurDp = s.widgetBlurDp,
                cornerRadiusDp = s.widgetCornerRadiusDp,
                showBorder = s.widgetShowBorder,
                borderColorHex = s.widgetBorderColorHex,
                borderWidthDp = s.widgetBorderWidthDp
            )
        } else {
            ResolvedWidgetBackdrop(
                backgroundEnabled = prefs.clockBackgroundEnabled,
                backgroundColorHex = prefs.clockBackgroundColorHex,
                backgroundOpacity = prefs.clockBackgroundOpacity,
                backgroundBlurDp = prefs.clockBackgroundBlurDp,
                cornerRadiusDp = prefs.widgetCornerRadiusDp,
                showBorder = prefs.widgetShowBorder,
                borderColorHex = prefs.widgetBorderColorHex,
                borderWidthDp = prefs.widgetBorderWidthDp
            )
        }
    }

    private fun applySurfaceStyleToPrefs(
        prefs: LauncherPreferences,
        s: GlobalPresetSurfaceStyle,
        respectSectionOverwrites: Boolean = false
    ): LauncherPreferences {
        val clampedTextSize = s.textSizeSp.coerceIn(9, 18)
        val applyHome = prefs.universalApplyHomeScreen
        val applyDock = prefs.universalApplyDock && (!respectSectionOverwrites || !prefs.dockBackgroundOverwrite)
        val applySearchBar = prefs.universalApplySearchBars && (!respectSectionOverwrites || !prefs.searchBarBackgroundOverwrite)
        val applyWidgets = prefs.universalApplyWidgets && (!respectSectionOverwrites || !prefs.widgetBackgroundOverwrite)
        val applyDrawerBg = prefs.universalApplyDrawer && (!respectSectionOverwrites || !prefs.drawerBackgroundOverwrite)
        val applyCategory = prefs.universalApplyCategory && (!respectSectionOverwrites || !prefs.drawerCategoryBgOverwrite)
        val applyDrawerFolder = prefs.universalApplyCategory && (!respectSectionOverwrites || !prefs.drawerFolderBackgroundOverwrite)
        val applyFolder = prefs.universalApplyFolder
        return prefs.copy(
            themeMode = if (applyHome) s.themeMode else prefs.themeMode,
            accentPalette = if (applyHome) s.accentPalette else prefs.accentPalette,
            dynamicColorEnabled = if (applyHome) (s.dynamicColorEnabled ?: prefs.dynamicColorEnabled) else prefs.dynamicColorEnabled,
            typographyPreset = if (applyHome) s.typographyPreset else prefs.typographyPreset,
            wallpaperStyle = if (applyHome) (s.wallpaperStyle ?: prefs.wallpaperStyle) else prefs.wallpaperStyle,
            showAppLabelsHome = if (applyHome) s.showHomeLabels else prefs.showAppLabelsHome,
            showDockLabels = if (applyDock) s.showDockLabels else prefs.showDockLabels,
            showSearchBarLabels = if (applySearchBar) true else prefs.showSearchBarLabels,
            showAppLabelsDrawer = if (applyDrawerBg) true else prefs.showAppLabelsDrawer,
            themeHideText = if (applyHome) s.hideText else prefs.themeHideText,
            themeTextSizeSp = if (applyHome) clampedTextSize else prefs.themeTextSizeSp,
            themeTextBold = if (applyHome) s.textBold else prefs.themeTextBold,
            themeTextShadowEnabled = if (applyHome) s.textShadow else prefs.themeTextShadowEnabled,
            themeTextHighContrast = if (applyHome) s.textHighContrast else prefs.themeTextHighContrast,
            themeTextColorHex = if (applyHome) s.textColorHex else prefs.themeTextColorHex,
            iconLabelUseTheme = if (applyHome) true else prefs.iconLabelUseTheme,
            iconLabelFontPreset = if (applyHome) s.typographyPreset else prefs.iconLabelFontPreset,
            iconLabelSizeSp = if (applyHome) clampedTextSize else prefs.iconLabelSizeSp,
            iconLabelBold = if (applyHome) s.textBold else prefs.iconLabelBold,
            iconLabelShadowEnabled = if (applyHome) s.textShadow else prefs.iconLabelShadowEnabled,
            iconLabelHighContrast = if (applyHome) s.textHighContrast else prefs.iconLabelHighContrast,
            iconLabelColorHex = if (applyHome) s.textColorHex else prefs.iconLabelColorHex,
            drawerLabelUseTheme = if (applyDrawerBg) true else prefs.drawerLabelUseTheme,
            drawerLabelFontPreset = if (applyDrawerBg) s.typographyPreset else prefs.drawerLabelFontPreset,
            drawerLabelSizeSp = if (applyDrawerBg) clampedTextSize else prefs.drawerLabelSizeSp,
            drawerLabelBold = if (applyDrawerBg) s.textBold else prefs.drawerLabelBold,
            drawerLabelShadowEnabled = if (applyDrawerBg) s.textShadow else prefs.drawerLabelShadowEnabled,
            drawerLabelHighContrast = if (applyDrawerBg) s.textHighContrast else prefs.drawerLabelHighContrast,
            drawerLabelColorHex = if (applyDrawerBg) s.textColorHex else prefs.drawerLabelColorHex,
            // Dock
            dockBackgroundEnabled = if (applyDock) s.bgEnabled else prefs.dockBackgroundEnabled,
            dockBackgroundColorHex = if (applyDock) s.colorHex else prefs.dockBackgroundColorHex,
            dockBackgroundOpacity = if (applyDock) s.opacity else prefs.dockBackgroundOpacity,
            dockBackgroundBlurDp = if (applyDock) s.blurDp else prefs.dockBackgroundBlurDp,
            dockCornerRadiusDp = if (applyDock) s.cornerRadiusDp else prefs.dockCornerRadiusDp,
            dockShowBorder = if (applyDock) s.showBorder else prefs.dockShowBorder,
            dockBorderColorHex = if (applyDock) s.borderColorHex else prefs.dockBorderColorHex,
            dockBorderWidthDp = if (applyDock) s.borderWidthDp else prefs.dockBorderWidthDp,
            // Persistent Search Bar
            searchBarMatchDock = if (applySearchBar) false else prefs.searchBarMatchDock,
            searchBarBackgroundEnabled = if (applySearchBar) s.bgEnabled else prefs.searchBarBackgroundEnabled,
            searchBarColorHex = if (applySearchBar) s.colorHex else prefs.searchBarColorHex,
            searchBarOpacity = if (applySearchBar) s.opacity else prefs.searchBarOpacity,
            searchBarBlurDp = if (applySearchBar) s.blurDp else prefs.searchBarBlurDp,
            searchBarCornerRadiusDp = if (applySearchBar) s.cornerRadiusDp else prefs.searchBarCornerRadiusDp,
            searchBarShowBorder = if (applySearchBar) s.showBorder else prefs.searchBarShowBorder,
            searchBarBorderColorHex = if (applySearchBar) s.borderColorHex else prefs.searchBarBorderColorHex,
            searchBarBorderWidthDp = if (applySearchBar) s.borderWidthDp else prefs.searchBarBorderWidthDp,
            // Drawer Search Bar
            drawerSearchBarBackgroundEnabled = if (applySearchBar) s.bgEnabled else prefs.drawerSearchBarBackgroundEnabled,
            drawerSearchBarColorHex = if (applySearchBar) s.colorHex else prefs.drawerSearchBarColorHex,
            drawerSearchBarOpacity = if (applySearchBar) s.opacity else prefs.drawerSearchBarOpacity,
            drawerSearchBarBlurDp = if (applySearchBar) s.blurDp else prefs.drawerSearchBarBlurDp,
            drawerSearchBarCornerRadiusDp = if (applySearchBar) s.cornerRadiusDp else prefs.drawerSearchBarCornerRadiusDp,
            drawerSearchBarShowBorder = if (applySearchBar) s.showBorder else prefs.drawerSearchBarShowBorder,
            drawerSearchBarBorderColorHex = if (applySearchBar) s.borderColorHex else prefs.drawerSearchBarBorderColorHex,
            drawerSearchBarBorderWidthDp = if (applySearchBar) s.borderWidthDp else prefs.drawerSearchBarBorderWidthDp,
            // Home Widget Style + all existing widgets
            clockBackgroundEnabled = if (applyWidgets) s.widgetBgEnabled else prefs.clockBackgroundEnabled,
            clockBackgroundColorHex = if (applyWidgets) s.widgetColorHex else prefs.clockBackgroundColorHex,
            clockBackgroundOpacity = if (applyWidgets) s.widgetOpacity else prefs.clockBackgroundOpacity,
            clockBackgroundBlurDp = if (applyWidgets) s.widgetBlurDp else prefs.clockBackgroundBlurDp,
            widgetCornerRadiusDp = if (applyWidgets) s.widgetCornerRadiusDp else prefs.widgetCornerRadiusDp,
            widgetShowBorder = if (applyWidgets) s.widgetShowBorder else prefs.widgetShowBorder,
            widgetBorderColorHex = if (applyWidgets) s.widgetBorderColorHex else prefs.widgetBorderColorHex,
            widgetBorderWidthDp = if (applyWidgets) s.widgetBorderWidthDp else prefs.widgetBorderWidthDp,
            widgets = if (applyWidgets) {
                prefs.widgets.map { w ->
                    w.copy(
                        backgroundEnabled = s.widgetBgEnabled,
                        backgroundColorHex = s.widgetColorHex,
                        backgroundOpacity = s.widgetOpacity,
                        backgroundBlurDp = s.widgetBlurDp,
                        cornerRadiusDp = s.widgetCornerRadiusDp,
                        showBorder = s.widgetShowBorder,
                        borderColorHex = s.widgetBorderColorHex,
                        borderWidthDp = s.widgetBorderWidthDp,
                        fontPreset = null,
                        textColorHex = null
                    )
                }
            } else {
                prefs.widgets
            },
            // Drawer Category Tiles & Category Backdrop
            drawerFolderBackgroundEnabled = if (applyDrawerFolder) s.bgEnabled else prefs.drawerFolderBackgroundEnabled,
            drawerFolderColorHex = if (applyDrawerFolder) s.folderColorHex else prefs.drawerFolderColorHex,
            drawerFolderBackgroundOpacity = if (applyDrawerFolder) s.opacity else prefs.drawerFolderBackgroundOpacity,
            drawerFolderBackgroundBlurDp = if (applyDrawerFolder) s.blurDp else prefs.drawerFolderBackgroundBlurDp,
            drawerFolderCornerRadiusDp = if (applyDrawerFolder) s.folderCornerRadiusDp else prefs.drawerFolderCornerRadiusDp,
            drawerFolderShowBorder = if (applyDrawerFolder) s.showBorder else prefs.drawerFolderShowBorder,
            drawerFolderBorderColorHex = if (applyDrawerFolder) s.borderColorHex else prefs.drawerFolderBorderColorHex,
            drawerFolderBorderWidthDp = if (applyDrawerFolder) s.borderWidthDp else prefs.drawerFolderBorderWidthDp,
            drawerCategoryBgEnabled = if (applyCategory) s.drawerBgEnabled else prefs.drawerCategoryBgEnabled,
            drawerCategoryBgColorHex = if (applyCategory) s.drawerBgColorHex else prefs.drawerCategoryBgColorHex,
            drawerCategoryBgOpacity = if (applyCategory) s.drawerBgOpacity else prefs.drawerCategoryBgOpacity,
            drawerCategoryBgBlurDp = if (applyCategory) s.drawerBgBlurDp else prefs.drawerCategoryBgBlurDp,
            // Home Folder Backdrop
            fullscreenFolderBackgroundEnabled = if (applyFolder) s.bgEnabled else prefs.fullscreenFolderBackgroundEnabled,
            fullscreenFolderColorHex = if (applyFolder) s.folderColorHex else prefs.fullscreenFolderColorHex,
            fullscreenFolderBackgroundOpacity = if (applyFolder) s.opacity else prefs.fullscreenFolderBackgroundOpacity,
            fullscreenFolderBackgroundBlurDp = if (applyFolder) s.blurDp else prefs.fullscreenFolderBackgroundBlurDp,
            fullscreenFolderCornerRadiusDp = if (applyFolder) s.folderCornerRadiusDp else prefs.fullscreenFolderCornerRadiusDp,
            fullscreenFolderShowBorder = if (applyFolder) s.showBorder else prefs.fullscreenFolderShowBorder,
            fullscreenFolderBorderColorHex = if (applyFolder) s.borderColorHex else prefs.fullscreenFolderBorderColorHex,
            fullscreenFolderBorderWidthDp = if (applyFolder) s.borderWidthDp else prefs.fullscreenFolderBorderWidthDp,
            // Drawer Background
            drawerBackgroundEnabled = if (applyDrawerBg) s.drawerBgEnabled else prefs.drawerBackgroundEnabled,
            drawerBackgroundColorHex = if (applyDrawerBg) s.drawerBgColorHex else prefs.drawerBackgroundColorHex,
            drawerBackgroundOpacity = if (applyDrawerBg) s.drawerBgOpacity else prefs.drawerBackgroundOpacity,
            drawerBackgroundBlurDp = if (applyDrawerBg) s.drawerBgBlurDp else prefs.drawerBackgroundBlurDp
        )
    }

    private fun clearUniversalBackdropOverwrites(prefs: LauncherPreferences): LauncherPreferences = prefs.copy(
        dockBackgroundOverwrite = false,
        searchBarBackgroundOverwrite = false,
        widgetBackgroundOverwrite = false,
        drawerBackgroundOverwrite = false,
        drawerFolderBackgroundOverwrite = false,
        drawerCategoryBgOverwrite = false
    )

    private fun reapplyActiveDynamicWallpaperTheme(palette: WallpaperPalette) {
        updatePref(markCustomStyleIfChanged = false) { current ->
            val preset = activeGlobalStylePresetOrNull(current)
            if (preset?.isDynamicWallpaperTheme == true && !current.universalThemeCustomStylesDirty) {
                val s = globalPresetSurfaceStyle(preset, current, wallpaperPaletteOverride = palette)
                applySurfaceStyleToPrefs(current, s, respectSectionOverwrites = true)
            } else {
                current
            }
        }
    }

    fun previewPreferencesForGlobalPreset(
        preset: GlobalStylePreset,
        prefs: LauncherPreferences,
        wallpaperPaletteOverride: WallpaperPalette? = null
    ): LauncherPreferences {
        val interim = prefs.copy(
            activeGlobalStylePreset = preset.name,
            universalThemeCustomStylesDirty = false,
            activeSectionPresets = emptyMap()
        )
        val s = globalPresetSurfaceStyle(preset, interim, wallpaperPaletteOverride = wallpaperPaletteOverride)
        return applySurfaceStyleToPrefs(interim, s)
    }

    private fun encodeUniversalBackdropCustomSnapshot(prefs: LauncherPreferences): String {
        val obj = org.json.JSONObject()
        fun putNullableLong(key: String, value: Long?) {
            if (value != null) obj.put(key, value.toString()) else obj.put(key, org.json.JSONObject.NULL)
        }
        obj.put("themeMode", prefs.themeMode.name)
        obj.put("accentPalette", prefs.accentPalette.name)
        obj.put("dynamicColorEnabled", prefs.dynamicColorEnabled)
        obj.put("typographyPreset", prefs.typographyPreset.name)
        obj.put("wallpaperStyle", prefs.wallpaperStyle.name)
        obj.put("showAppLabelsHome", prefs.showAppLabelsHome)
        obj.put("showDockLabels", prefs.showDockLabels)
        obj.put("showSearchBarLabels", prefs.showSearchBarLabels)
        obj.put("showAppLabelsDrawer", prefs.showAppLabelsDrawer)
        obj.put("themeHideText", prefs.themeHideText)
        obj.put("themeTextSizeSp", prefs.themeTextSizeSp)
        obj.put("themeTextBold", prefs.themeTextBold)
        obj.put("themeTextShadowEnabled", prefs.themeTextShadowEnabled)
        obj.put("themeTextHighContrast", prefs.themeTextHighContrast)
        putNullableLong("themeTextColorHex", prefs.themeTextColorHex)
        obj.put("iconLabelUseTheme", prefs.iconLabelUseTheme)
        obj.put("iconLabelFontPreset", prefs.iconLabelFontPreset.name)
        obj.put("iconLabelSizeSp", prefs.iconLabelSizeSp)
        obj.put("iconLabelBold", prefs.iconLabelBold)
        obj.put("iconLabelShadowEnabled", prefs.iconLabelShadowEnabled)
        obj.put("iconLabelHighContrast", prefs.iconLabelHighContrast)
        putNullableLong("iconLabelColorHex", prefs.iconLabelColorHex)
        obj.put("drawerLabelUseTheme", prefs.drawerLabelUseTheme)
        obj.put("drawerLabelFontPreset", prefs.drawerLabelFontPreset.name)
        obj.put("drawerLabelSizeSp", prefs.drawerLabelSizeSp)
        obj.put("drawerLabelBold", prefs.drawerLabelBold)
        obj.put("drawerLabelShadowEnabled", prefs.drawerLabelShadowEnabled)
        obj.put("drawerLabelHighContrast", prefs.drawerLabelHighContrast)
        putNullableLong("drawerLabelColorHex", prefs.drawerLabelColorHex)
        obj.put("dockBackgroundEnabled", prefs.dockBackgroundEnabled)
        putNullableLong("dockBackgroundColorHex", prefs.dockBackgroundColorHex)
        obj.put("dockBackgroundOpacity", prefs.dockBackgroundOpacity.toDouble())
        obj.put("dockBackgroundBlurDp", prefs.dockBackgroundBlurDp.toDouble())
        obj.put("dockCornerRadiusDp", prefs.dockCornerRadiusDp)
        obj.put("dockShowBorder", prefs.dockShowBorder)
        putNullableLong("dockBorderColorHex", prefs.dockBorderColorHex)
        obj.put("dockBorderWidthDp", prefs.dockBorderWidthDp.toDouble())
        obj.put("searchBarMatchDock", prefs.searchBarMatchDock)
        obj.put("searchBarBackgroundEnabled", prefs.searchBarBackgroundEnabled)
        putNullableLong("searchBarColorHex", prefs.searchBarColorHex)
        obj.put("searchBarOpacity", prefs.searchBarOpacity.toDouble())
        obj.put("searchBarBlurDp", prefs.searchBarBlurDp.toDouble())
        obj.put("searchBarCornerRadiusDp", prefs.searchBarCornerRadiusDp)
        obj.put("searchBarShowBorder", prefs.searchBarShowBorder)
        putNullableLong("searchBarBorderColorHex", prefs.searchBarBorderColorHex)
        obj.put("searchBarBorderWidthDp", prefs.searchBarBorderWidthDp.toDouble())
        obj.put("drawerSearchBarBackgroundEnabled", prefs.drawerSearchBarBackgroundEnabled)
        putNullableLong("drawerSearchBarColorHex", prefs.drawerSearchBarColorHex)
        obj.put("drawerSearchBarOpacity", prefs.drawerSearchBarOpacity.toDouble())
        obj.put("drawerSearchBarBlurDp", prefs.drawerSearchBarBlurDp.toDouble())
        obj.put("drawerSearchBarCornerRadiusDp", prefs.drawerSearchBarCornerRadiusDp)
        obj.put("drawerSearchBarShowBorder", prefs.drawerSearchBarShowBorder)
        putNullableLong("drawerSearchBarBorderColorHex", prefs.drawerSearchBarBorderColorHex)
        obj.put("drawerSearchBarBorderWidthDp", prefs.drawerSearchBarBorderWidthDp.toDouble())
        obj.put("clockBackgroundEnabled", prefs.clockBackgroundEnabled)
        putNullableLong("clockBackgroundColorHex", prefs.clockBackgroundColorHex)
        obj.put("clockBackgroundOpacity", prefs.clockBackgroundOpacity.toDouble())
        obj.put("clockBackgroundBlurDp", prefs.clockBackgroundBlurDp.toDouble())
        obj.put("widgetCornerRadiusDp", prefs.widgetCornerRadiusDp)
        obj.put("widgetShowBorder", prefs.widgetShowBorder)
        putNullableLong("widgetBorderColorHex", prefs.widgetBorderColorHex)
        obj.put("widgetBorderWidthDp", prefs.widgetBorderWidthDp.toDouble())
        obj.put("drawerFolderBackgroundEnabled", prefs.drawerFolderBackgroundEnabled)
        putNullableLong("drawerFolderColorHex", prefs.drawerFolderColorHex)
        obj.put("drawerFolderBackgroundOpacity", prefs.drawerFolderBackgroundOpacity.toDouble())
        obj.put("drawerFolderBackgroundBlurDp", prefs.drawerFolderBackgroundBlurDp.toDouble())
        obj.put("drawerFolderCornerRadiusDp", prefs.drawerFolderCornerRadiusDp)
        obj.put("drawerFolderShowBorder", prefs.drawerFolderShowBorder)
        putNullableLong("drawerFolderBorderColorHex", prefs.drawerFolderBorderColorHex)
        obj.put("drawerFolderBorderWidthDp", prefs.drawerFolderBorderWidthDp.toDouble())
        obj.put("drawerBackgroundEnabled", prefs.drawerBackgroundEnabled)
        putNullableLong("drawerBackgroundColorHex", prefs.drawerBackgroundColorHex)
        obj.put("drawerBackgroundOpacity", prefs.drawerBackgroundOpacity.toDouble())
        obj.put("drawerBackgroundBlurDp", prefs.drawerBackgroundBlurDp.toDouble())
        val widgetsArr = org.json.JSONArray()
        prefs.widgets.forEach { w ->
            val wObj = org.json.JSONObject()
            wObj.put("id", w.id)
            wObj.put("backgroundEnabled", w.backgroundEnabled)
            if (w.backgroundColorHex != null) wObj.put("backgroundColorHex", w.backgroundColorHex.toString()) else wObj.put("backgroundColorHex", org.json.JSONObject.NULL)
            wObj.put("backgroundOpacity", w.backgroundOpacity.toDouble())
            wObj.put("backgroundBlurDp", w.backgroundBlurDp.toDouble())
            wObj.put("cornerRadiusDp", w.cornerRadiusDp)
            wObj.put("showBorder", w.showBorder)
            if (w.borderColorHex != null) wObj.put("borderColorHex", w.borderColorHex.toString()) else wObj.put("borderColorHex", org.json.JSONObject.NULL)
            wObj.put("borderWidthDp", w.borderWidthDp.toDouble())
            if (w.fontPreset != null) wObj.put("fontPreset", w.fontPreset.name) else wObj.put("fontPreset", org.json.JSONObject.NULL)
            if (w.textColorHex != null) wObj.put("textColorHex", w.textColorHex.toString()) else wObj.put("textColorHex", org.json.JSONObject.NULL)
            widgetsArr.put(wObj)
        }
        obj.put("widgets", widgetsArr)
        return obj.toString()
    }

    private fun restoreUniversalBackdropCustomSnapshot(
        prefs: LauncherPreferences,
        rawJson: String
    ): LauncherPreferences = runCatching {
        val obj = org.json.JSONObject(rawJson)
        fun optNullableLong(key: String, fallback: Long?): Long? {
            if (!obj.has(key)) return fallback
            if (obj.isNull(key)) return null
            return obj.optString(key).toLongOrNull()
        }
        fun <T : Enum<T>> optEnum(key: String, fallback: T, parser: (String) -> T): T {
            val raw = obj.optString(key, "")
            return if (raw.isBlank()) fallback else runCatching { parser(raw) }.getOrDefault(fallback)
        }
        val widgetOverrides = mutableMapOf<String, org.json.JSONObject>()
        val widgetsArr = obj.optJSONArray("widgets")
        if (widgetsArr != null) {
            for (i in 0 until widgetsArr.length()) {
                val wObj = widgetsArr.optJSONObject(i) ?: continue
                val id = wObj.optString("id", "")
                if (id.isNotBlank()) widgetOverrides[id] = wObj
            }
        }
        val restoredWidgets = prefs.widgets.map { w ->
            val wObj = widgetOverrides[w.id] ?: return@map w
            fun wOptNullableLong(k: String, fb: Long?): Long? {
                if (!wObj.has(k)) return fb
                if (wObj.isNull(k)) return null
                return wObj.optString(k).toLongOrNull()
            }
            val fontPreset = if (!wObj.has("fontPreset")) {
                w.fontPreset
            } else if (wObj.isNull("fontPreset")) {
                null
            } else {
                runCatching { TypographyPreset.valueOf(wObj.optString("fontPreset")) }.getOrNull()
            }
            w.copy(
                backgroundEnabled = wObj.optBoolean("backgroundEnabled", w.backgroundEnabled),
                backgroundColorHex = wOptNullableLong("backgroundColorHex", w.backgroundColorHex),
                backgroundOpacity = wObj.optDouble("backgroundOpacity", w.backgroundOpacity.toDouble()).toFloat(),
                backgroundBlurDp = wObj.optDouble("backgroundBlurDp", w.backgroundBlurDp.toDouble()).toFloat(),
                cornerRadiusDp = wObj.optInt("cornerRadiusDp", w.cornerRadiusDp),
                showBorder = wObj.optBoolean("showBorder", w.showBorder),
                borderColorHex = wOptNullableLong("borderColorHex", w.borderColorHex),
                borderWidthDp = wObj.optDouble("borderWidthDp", w.borderWidthDp.toDouble()).toFloat(),
                fontPreset = fontPreset,
                textColorHex = wOptNullableLong("textColorHex", w.textColorHex)
            )
        }
        prefs.copy(
            themeMode = optEnum("themeMode", prefs.themeMode, ThemeMode::valueOf),
            accentPalette = optEnum("accentPalette", prefs.accentPalette, AccentPalette::valueOf),
            dynamicColorEnabled = obj.optBoolean("dynamicColorEnabled", prefs.dynamicColorEnabled),
            typographyPreset = optEnum("typographyPreset", prefs.typographyPreset, TypographyPreset::valueOf),
            wallpaperStyle = optEnum("wallpaperStyle", prefs.wallpaperStyle, WallpaperStyle::valueOf),
            showAppLabelsHome = obj.optBoolean("showAppLabelsHome", prefs.showAppLabelsHome),
            showDockLabels = obj.optBoolean("showDockLabels", prefs.showDockLabels),
            showSearchBarLabels = obj.optBoolean("showSearchBarLabels", prefs.showSearchBarLabels),
            showAppLabelsDrawer = obj.optBoolean("showAppLabelsDrawer", prefs.showAppLabelsDrawer),
            themeHideText = obj.optBoolean("themeHideText", prefs.themeHideText),
            themeTextSizeSp = obj.optInt("themeTextSizeSp", prefs.themeTextSizeSp),
            themeTextBold = obj.optBoolean("themeTextBold", prefs.themeTextBold),
            themeTextShadowEnabled = obj.optBoolean("themeTextShadowEnabled", prefs.themeTextShadowEnabled),
            themeTextHighContrast = obj.optBoolean("themeTextHighContrast", prefs.themeTextHighContrast),
            themeTextColorHex = optNullableLong("themeTextColorHex", prefs.themeTextColorHex),
            iconLabelUseTheme = obj.optBoolean("iconLabelUseTheme", prefs.iconLabelUseTheme),
            iconLabelFontPreset = optEnum("iconLabelFontPreset", prefs.iconLabelFontPreset, TypographyPreset::valueOf),
            iconLabelSizeSp = obj.optInt("iconLabelSizeSp", prefs.iconLabelSizeSp),
            iconLabelBold = obj.optBoolean("iconLabelBold", prefs.iconLabelBold),
            iconLabelShadowEnabled = obj.optBoolean("iconLabelShadowEnabled", prefs.iconLabelShadowEnabled),
            iconLabelHighContrast = obj.optBoolean("iconLabelHighContrast", prefs.iconLabelHighContrast),
            iconLabelColorHex = optNullableLong("iconLabelColorHex", prefs.iconLabelColorHex),
            drawerLabelUseTheme = obj.optBoolean("drawerLabelUseTheme", prefs.drawerLabelUseTheme),
            drawerLabelFontPreset = optEnum("drawerLabelFontPreset", prefs.drawerLabelFontPreset, TypographyPreset::valueOf),
            drawerLabelSizeSp = obj.optInt("drawerLabelSizeSp", prefs.drawerLabelSizeSp),
            drawerLabelBold = obj.optBoolean("drawerLabelBold", prefs.drawerLabelBold),
            drawerLabelShadowEnabled = obj.optBoolean("drawerLabelShadowEnabled", prefs.drawerLabelShadowEnabled),
            drawerLabelHighContrast = obj.optBoolean("drawerLabelHighContrast", prefs.drawerLabelHighContrast),
            drawerLabelColorHex = optNullableLong("drawerLabelColorHex", prefs.drawerLabelColorHex),
            dockBackgroundEnabled = obj.optBoolean("dockBackgroundEnabled", prefs.dockBackgroundEnabled),
            dockBackgroundColorHex = optNullableLong("dockBackgroundColorHex", prefs.dockBackgroundColorHex),
            dockBackgroundOpacity = obj.optDouble("dockBackgroundOpacity", prefs.dockBackgroundOpacity.toDouble()).toFloat(),
            dockBackgroundBlurDp = obj.optDouble("dockBackgroundBlurDp", prefs.dockBackgroundBlurDp.toDouble()).toFloat(),
            dockCornerRadiusDp = obj.optInt("dockCornerRadiusDp", prefs.dockCornerRadiusDp),
            dockShowBorder = obj.optBoolean("dockShowBorder", prefs.dockShowBorder),
            dockBorderColorHex = optNullableLong("dockBorderColorHex", prefs.dockBorderColorHex),
            dockBorderWidthDp = obj.optDouble("dockBorderWidthDp", prefs.dockBorderWidthDp.toDouble()).toFloat(),
            searchBarMatchDock = obj.optBoolean("searchBarMatchDock", prefs.searchBarMatchDock),
            searchBarBackgroundEnabled = obj.optBoolean("searchBarBackgroundEnabled", prefs.searchBarBackgroundEnabled),
            searchBarColorHex = optNullableLong("searchBarColorHex", prefs.searchBarColorHex),
            searchBarOpacity = obj.optDouble("searchBarOpacity", prefs.searchBarOpacity.toDouble()).toFloat(),
            searchBarBlurDp = obj.optDouble("searchBarBlurDp", prefs.searchBarBlurDp.toDouble()).toFloat(),
            searchBarCornerRadiusDp = obj.optInt("searchBarCornerRadiusDp", prefs.searchBarCornerRadiusDp),
            searchBarShowBorder = obj.optBoolean("searchBarShowBorder", prefs.searchBarShowBorder),
            searchBarBorderColorHex = optNullableLong("searchBarBorderColorHex", prefs.searchBarBorderColorHex),
            searchBarBorderWidthDp = obj.optDouble("searchBarBorderWidthDp", prefs.searchBarBorderWidthDp.toDouble()).toFloat(),
            drawerSearchBarBackgroundEnabled = obj.optBoolean("drawerSearchBarBackgroundEnabled", prefs.drawerSearchBarBackgroundEnabled),
            drawerSearchBarColorHex = optNullableLong("drawerSearchBarColorHex", prefs.drawerSearchBarColorHex),
            drawerSearchBarOpacity = obj.optDouble("drawerSearchBarOpacity", prefs.drawerSearchBarOpacity.toDouble()).toFloat(),
            drawerSearchBarBlurDp = obj.optDouble("drawerSearchBarBlurDp", prefs.drawerSearchBarBlurDp.toDouble()).toFloat(),
            drawerSearchBarCornerRadiusDp = obj.optInt("drawerSearchBarCornerRadiusDp", prefs.drawerSearchBarCornerRadiusDp),
            drawerSearchBarShowBorder = obj.optBoolean("drawerSearchBarShowBorder", prefs.drawerSearchBarShowBorder),
            drawerSearchBarBorderColorHex = optNullableLong("drawerSearchBarBorderColorHex", prefs.drawerSearchBarBorderColorHex),
            drawerSearchBarBorderWidthDp = obj.optDouble("drawerSearchBarBorderWidthDp", prefs.drawerSearchBarBorderWidthDp.toDouble()).toFloat(),
            clockBackgroundEnabled = obj.optBoolean("clockBackgroundEnabled", prefs.clockBackgroundEnabled),
            clockBackgroundColorHex = optNullableLong("clockBackgroundColorHex", prefs.clockBackgroundColorHex),
            clockBackgroundOpacity = obj.optDouble("clockBackgroundOpacity", prefs.clockBackgroundOpacity.toDouble()).toFloat(),
            clockBackgroundBlurDp = obj.optDouble("clockBackgroundBlurDp", prefs.clockBackgroundBlurDp.toDouble()).toFloat(),
            widgetCornerRadiusDp = obj.optInt("widgetCornerRadiusDp", prefs.widgetCornerRadiusDp),
            widgetShowBorder = obj.optBoolean("widgetShowBorder", prefs.widgetShowBorder),
            widgetBorderColorHex = optNullableLong("widgetBorderColorHex", prefs.widgetBorderColorHex),
            widgetBorderWidthDp = obj.optDouble("widgetBorderWidthDp", prefs.widgetBorderWidthDp.toDouble()).toFloat(),
            drawerFolderBackgroundEnabled = obj.optBoolean("drawerFolderBackgroundEnabled", prefs.drawerFolderBackgroundEnabled),
            drawerFolderColorHex = optNullableLong("drawerFolderColorHex", prefs.drawerFolderColorHex),
            drawerFolderBackgroundOpacity = obj.optDouble("drawerFolderBackgroundOpacity", prefs.drawerFolderBackgroundOpacity.toDouble()).toFloat(),
            drawerFolderBackgroundBlurDp = obj.optDouble("drawerFolderBackgroundBlurDp", prefs.drawerFolderBackgroundBlurDp.toDouble()).toFloat(),
            drawerFolderCornerRadiusDp = obj.optInt("drawerFolderCornerRadiusDp", prefs.drawerFolderCornerRadiusDp),
            drawerFolderShowBorder = obj.optBoolean("drawerFolderShowBorder", prefs.drawerFolderShowBorder),
            drawerFolderBorderColorHex = optNullableLong("drawerFolderBorderColorHex", prefs.drawerFolderBorderColorHex),
            drawerFolderBorderWidthDp = obj.optDouble("drawerFolderBorderWidthDp", prefs.drawerFolderBorderWidthDp.toDouble()).toFloat(),
            drawerBackgroundEnabled = obj.optBoolean("drawerBackgroundEnabled", prefs.drawerBackgroundEnabled),
            drawerBackgroundColorHex = optNullableLong("drawerBackgroundColorHex", prefs.drawerBackgroundColorHex),
            drawerBackgroundOpacity = obj.optDouble("drawerBackgroundOpacity", prefs.drawerBackgroundOpacity.toDouble()).toFloat(),
            drawerBackgroundBlurDp = obj.optDouble("drawerBackgroundBlurDp", prefs.drawerBackgroundBlurDp.toDouble()).toFloat(),
            widgets = restoredWidgets
        )
    }.getOrDefault(prefs)

    private fun nextUniversalBackdropSnapshot(prefs: LauncherPreferences): String {
        val existing = prefs.universalBackdropSavedCustomSnapshot
        val shouldCapture = prefs.activeGlobalStylePreset.isNullOrBlank() ||
            prefs.universalThemeCustomStylesDirty ||
            existing.isNullOrBlank()
        return if (shouldCapture) {
            encodeUniversalBackdropCustomSnapshot(prefs)
        } else {
            existing
        }
    }

    fun applyGlobalStylePreset(preset: GlobalStylePreset) = updatePref(markCustomStyleIfChanged = false) { prefs ->
        val savedSnapshot = nextUniversalBackdropSnapshot(prefs)
        val interim = clearUniversalBackdropOverwrites(prefs).copy(
            activeGlobalStylePreset = preset.name,
            universalThemeCustomStylesDirty = false,
            universalBackdropSavedCustomSnapshot = savedSnapshot,
            activeSectionPresets = emptyMap()
        )
        val s = globalPresetSurfaceStyle(preset, interim)
        applySurfaceStyleToPrefs(interim, s)
    }

    fun toggleGlobalStylePreset(preset: GlobalStylePreset) = updatePref(markCustomStyleIfChanged = false) { prefs ->
        if (prefs.activeGlobalStylePreset == preset.name) {
            val savedSnapshot = prefs.universalBackdropSavedCustomSnapshot
            val restored = if (!savedSnapshot.isNullOrBlank()) {
                restoreUniversalBackdropCustomSnapshot(prefs, savedSnapshot)
            } else {
                prefs
            }
            clearUniversalBackdropOverwrites(restored).copy(
                activeGlobalStylePreset = null,
                universalThemeCustomStylesDirty = false,
                universalBackdropSavedCustomSnapshot = null
            )
        } else {
            val savedSnapshot = nextUniversalBackdropSnapshot(prefs)
            val interim = clearUniversalBackdropOverwrites(prefs).copy(
                activeGlobalStylePreset = preset.name,
                universalThemeCustomStylesDirty = false,
                universalBackdropSavedCustomSnapshot = savedSnapshot,
                activeSectionPresets = emptyMap()
            )
            val s = globalPresetSurfaceStyle(preset, interim)
            applySurfaceStyleToPrefs(interim, s)
        }
    }

    fun setDockBackgroundOverwrite(overwrite: Boolean) = updatePref(markCustomStyleIfChanged = false) { prefs ->
        if (overwrite) {
            prefs.copy(dockBackgroundOverwrite = true)
        } else {
            val preset = activeGlobalStylePresetOrNull(prefs)
            if (preset != null) {
                val s = globalPresetSurfaceStyle(preset, prefs)
                prefs.copy(
                    dockBackgroundOverwrite = false,
                    dockBackgroundEnabled = s.bgEnabled,
                    dockBackgroundColorHex = s.colorHex,
                    dockBackgroundOpacity = s.opacity,
                    dockBackgroundBlurDp = s.blurDp,
                    dockCornerRadiusDp = s.cornerRadiusDp,
                    dockShowBorder = s.showBorder,
                    dockBorderColorHex = s.borderColorHex,
                    dockBorderWidthDp = s.borderWidthDp
                )
            } else {
                prefs.copy(dockBackgroundOverwrite = false)
            }
        }
    }

    fun setSearchBarBackgroundOverwrite(overwrite: Boolean) = updatePref(markCustomStyleIfChanged = false) { prefs ->
        if (overwrite) {
            prefs.copy(searchBarBackgroundOverwrite = true)
        } else {
            val preset = activeGlobalStylePresetOrNull(prefs)
            if (preset != null) {
                val s = globalPresetSurfaceStyle(preset, prefs)
                prefs.copy(
                    searchBarBackgroundOverwrite = false,
                    searchBarMatchDock = false,
                    searchBarBackgroundEnabled = s.bgEnabled,
                    searchBarColorHex = s.colorHex,
                    searchBarOpacity = s.opacity,
                    searchBarBlurDp = s.blurDp,
                    searchBarCornerRadiusDp = s.cornerRadiusDp,
                    searchBarShowBorder = s.showBorder,
                    searchBarBorderColorHex = s.borderColorHex,
                    searchBarBorderWidthDp = s.borderWidthDp
                )
            } else {
                prefs.copy(searchBarBackgroundOverwrite = false)
            }
        }
    }

    fun setWidgetBackgroundOverwrite(overwrite: Boolean) = updatePref(markCustomStyleIfChanged = false) { prefs ->
        if (overwrite) {
            prefs.copy(widgetBackgroundOverwrite = true)
        } else {
            val preset = activeGlobalStylePresetOrNull(prefs)
            if (preset != null) {
                val s = globalPresetSurfaceStyle(preset, prefs)
                prefs.copy(
                    widgetBackgroundOverwrite = false,
                    clockBackgroundEnabled = s.widgetBgEnabled,
                    clockBackgroundColorHex = s.widgetColorHex,
                    clockBackgroundOpacity = s.widgetOpacity,
                    clockBackgroundBlurDp = s.widgetBlurDp,
                    widgetCornerRadiusDp = s.widgetCornerRadiusDp,
                    widgetShowBorder = s.widgetShowBorder,
                    widgetBorderColorHex = s.widgetBorderColorHex,
                    widgetBorderWidthDp = s.widgetBorderWidthDp,
                    widgets = prefs.widgets.map { w ->
                        w.copy(
                            backgroundEnabled = s.widgetBgEnabled,
                            backgroundColorHex = s.widgetColorHex,
                            backgroundOpacity = s.widgetOpacity,
                            backgroundBlurDp = s.widgetBlurDp,
                            cornerRadiusDp = s.widgetCornerRadiusDp,
                            showBorder = s.widgetShowBorder,
                            borderColorHex = s.widgetBorderColorHex,
                            borderWidthDp = s.widgetBorderWidthDp
                        )
                    }
                )
            } else {
                prefs.copy(widgetBackgroundOverwrite = false)
            }
        }
    }

    fun setDrawerBackgroundOverwrite(overwrite: Boolean) = updatePref(markCustomStyleIfChanged = false) { prefs ->
        if (overwrite) {
            prefs.copy(drawerBackgroundOverwrite = true)
        } else {
            val preset = activeGlobalStylePresetOrNull(prefs)
            if (preset != null) {
                val s = globalPresetSurfaceStyle(preset, prefs)
                prefs.copy(
                    drawerBackgroundOverwrite = false,
                    drawerBackgroundEnabled = s.drawerBgEnabled,
                    drawerBackgroundColorHex = s.drawerBgColorHex,
                    drawerBackgroundOpacity = s.drawerBgOpacity,
                    drawerBackgroundBlurDp = s.drawerBgBlurDp
                )
            } else {
                prefs.copy(drawerBackgroundOverwrite = false)
            }
        }
    }

    fun setDrawerFolderBackgroundOverwrite(overwrite: Boolean) = updatePref(markCustomStyleIfChanged = false) { prefs ->
        if (overwrite) {
            prefs.copy(drawerFolderBackgroundOverwrite = true)
        } else {
            val preset = activeGlobalStylePresetOrNull(prefs)
            if (preset != null) {
                val s = globalPresetSurfaceStyle(preset, prefs)
                prefs.copy(
                    drawerFolderBackgroundOverwrite = false,
                    drawerFolderBackgroundEnabled = s.bgEnabled,
                    drawerFolderColorHex = s.folderColorHex,
                    drawerFolderBackgroundOpacity = s.opacity,
                    drawerFolderBackgroundBlurDp = s.blurDp,
                    drawerFolderCornerRadiusDp = s.folderCornerRadiusDp,
                    drawerFolderShowBorder = s.showBorder,
                    drawerFolderBorderColorHex = s.borderColorHex,
                    drawerFolderBorderWidthDp = s.borderWidthDp,
                    drawerSearchBarBackgroundEnabled = s.bgEnabled,
                    drawerSearchBarColorHex = s.colorHex,
                    drawerSearchBarOpacity = s.opacity,
                    drawerSearchBarBlurDp = s.blurDp,
                    drawerSearchBarCornerRadiusDp = s.cornerRadiusDp,
                    drawerSearchBarShowBorder = s.showBorder,
                    drawerSearchBarBorderColorHex = s.borderColorHex,
                    drawerSearchBarBorderWidthDp = s.borderWidthDp
                )
            } else {
                prefs.copy(drawerFolderBackgroundOverwrite = false)
            }
        }
    }

    fun setDrawerCategoryBgOverwrite(overwrite: Boolean) = updatePref(markCustomStyleIfChanged = false) { prefs ->
        if (overwrite) {
            prefs.copy(drawerCategoryBgOverwrite = true)
        } else {
            val preset = activeGlobalStylePresetOrNull(prefs)
            if (preset != null) {
                val s = globalPresetSurfaceStyle(preset, prefs)
                prefs.copy(
                    drawerCategoryBgOverwrite = false,
                    drawerCategoryBgEnabled = s.drawerBgEnabled,
                    drawerCategoryBgUseWallpaper = false,
                    drawerCategoryBgCustomWallpaperUri = null,
                    drawerCategoryBgColorHex = s.drawerBgColorHex,
                    drawerCategoryBgOpacity = s.drawerBgOpacity,
                    drawerCategoryBgBlurDp = s.drawerBgBlurDp
                )
            } else {
                prefs.copy(drawerCategoryBgOverwrite = false)
            }
        }
    }

    fun activateSectionPreset(sectionId: String, presetId: String) = updatePref { prefs ->
        prefs.copy(activeSectionPresets = prefs.activeSectionPresets + (sectionId to presetId))
    }

    fun deactivateSectionPreset(sectionId: String) = updatePref { prefs ->
        if (sectionId !in prefs.activeSectionPresets) {
            prefs
        } else {
            prefs.copy(activeSectionPresets = prefs.activeSectionPresets - sectionId)
        }
    }

    fun setPresetListSection(sectionId: String, enabled: Boolean) = updatePref { prefs ->
        val next = if (enabled) prefs.presetListSections + sectionId else prefs.presetListSections - sectionId
        if (next == prefs.presetListSections) prefs else prefs.copy(presetListSections = next)
    }

    private fun applyCustomUniversalBackgroundIfActive(updated: LauncherPreferences): LauncherPreferences {
        return if (updated.activeGlobalStylePreset == GlobalStylePreset.CUSTOM.name) {
            val s = globalPresetSurfaceStyle(GlobalStylePreset.CUSTOM, updated)
            applySurfaceStyleToPrefs(updated, s, respectSectionOverwrites = true)
        } else {
            updated
        }
    }

    fun setUniversalBackgroundEnabled(enabled: Boolean) = updatePref(markCustomStyleIfChanged = false) {
        applyCustomUniversalBackgroundIfActive(it.copy(universalBackgroundEnabled = enabled))
    }
    fun setUniversalBackgroundColorHex(colorHex: Long?) = updatePref(markCustomStyleIfChanged = false) {
        applyCustomUniversalBackgroundIfActive(it.copy(universalBackgroundColorHex = colorHex))
    }
    fun setUniversalBackgroundOpacity(opacity: Float) = updatePref(markCustomStyleIfChanged = false) {
        applyCustomUniversalBackgroundIfActive(it.copy(universalBackgroundOpacity = opacity.coerceIn(0f, 1f)))
    }
    fun setUniversalBackgroundBlurDp(blurDp: Float) = updatePref(markCustomStyleIfChanged = false) {
        applyCustomUniversalBackgroundIfActive(it.copy(universalBackgroundBlurDp = blurDp.coerceIn(0f, 24f)))
    }
    fun setUniversalBackgroundCornerRadiusDp(radius: Int) = updatePref(markCustomStyleIfChanged = false) {
        applyCustomUniversalBackgroundIfActive(it.copy(universalBackgroundCornerRadiusDp = radius.coerceIn(0, 36)))
    }
    fun setUniversalBackgroundShowBorder(show: Boolean) = updatePref(markCustomStyleIfChanged = false) {
        applyCustomUniversalBackgroundIfActive(it.copy(universalBackgroundShowBorder = show))
    }
    fun setUniversalBackgroundBorderColorHex(colorHex: Long?) = updatePref(markCustomStyleIfChanged = false) {
        applyCustomUniversalBackgroundIfActive(it.copy(universalBackgroundBorderColorHex = colorHex))
    }
    fun setUniversalBackgroundBorderWidthDp(width: Float) = updatePref(markCustomStyleIfChanged = false) {
        applyCustomUniversalBackgroundIfActive(it.copy(universalBackgroundBorderWidthDp = width.coerceIn(0.5f, 5f)))
    }

    fun applyUniversalBackgroundDesignPreset(
        backgroundEnabled: Boolean,
        opacity: Float,
        blurDp: Float,
        cornerRadiusDp: Int?,
        showBorder: Boolean,
        colorHex: Long?,
        updateColor: Boolean
    ) = updatePref(markCustomStyleIfChanged = false) { prefs ->
        applyCustomUniversalBackgroundIfActive(
            prefs.copy(
                universalBackgroundEnabled = backgroundEnabled,
                universalBackgroundOpacity = opacity,
                universalBackgroundBlurDp = blurDp,
                universalBackgroundCornerRadiusDp = cornerRadiusDp ?: prefs.universalBackgroundCornerRadiusDp,
                universalBackgroundShowBorder = showBorder,
                universalBackgroundColorHex = if (updateColor) colorHex else prefs.universalBackgroundColorHex
            )
        )
    }

    fun resetUniversalBackgroundStyle() = updatePref(markCustomStyleIfChanged = false) { prefs ->
        val d = LauncherPreferences()
        applyCustomUniversalBackgroundIfActive(
            prefs.copy(
                universalBackgroundEnabled = d.universalBackgroundEnabled,
                universalBackgroundColorHex = d.universalBackgroundColorHex,
                universalBackgroundOpacity = d.universalBackgroundOpacity,
                universalBackgroundBlurDp = d.universalBackgroundBlurDp,
                universalBackgroundCornerRadiusDp = d.universalBackgroundCornerRadiusDp,
                universalBackgroundShowBorder = d.universalBackgroundShowBorder,
                universalBackgroundBorderColorHex = d.universalBackgroundBorderColorHex,
                universalBackgroundBorderWidthDp = d.universalBackgroundBorderWidthDp
            )
        )
    }

    fun clearGlobalStylePreset() = updatePref(markCustomStyleIfChanged = false) { prefs ->
        val savedSnapshot = prefs.universalBackdropSavedCustomSnapshot
        val restored = if (!savedSnapshot.isNullOrBlank()) {
            restoreUniversalBackdropCustomSnapshot(prefs, savedSnapshot)
        } else {
            prefs
        }
        clearUniversalBackdropOverwrites(restored).copy(
            activeGlobalStylePreset = null,
            universalThemeCustomStylesDirty = false,
            universalBackdropSavedCustomSnapshot = null
        )
    }

    fun setUniversalApplyTarget(target: UniversalBackdropTarget, enabled: Boolean) =
        updatePref(markCustomStyleIfChanged = false) { prefs ->
            val updated = when (target) {
                UniversalBackdropTarget.HOME_SCREEN -> prefs.copy(universalApplyHomeScreen = enabled)
                UniversalBackdropTarget.DOCK -> prefs.copy(universalApplyDock = enabled)
                UniversalBackdropTarget.SEARCH_BARS -> prefs.copy(universalApplySearchBars = enabled)
                UniversalBackdropTarget.WIDGETS -> prefs.copy(universalApplyWidgets = enabled)
                UniversalBackdropTarget.DRAWER -> prefs.copy(universalApplyDrawer = enabled)
                UniversalBackdropTarget.CATEGORY -> prefs.copy(universalApplyCategory = enabled)
                UniversalBackdropTarget.FOLDER -> prefs.copy(universalApplyFolder = enabled)
            }
            val activePreset = activeGlobalStylePresetOrNull(updated)
            if (enabled && activePreset != null) {
                val s = globalPresetSurfaceStyle(activePreset, updated)
                applySurfaceStyleToPrefs(updated, s, respectSectionOverwrites = true)
            } else {
                updated
            }
        }

    fun applyHomeLayoutPreset(
        showLabels: Boolean,
        showDrawerArrow: Boolean,
        installNewAppsToHome: Boolean? = null
    ) = updatePref { prefs ->
        prefs.copy(
            showAppLabelsHome = showLabels,
            showDrawerArrow = showDrawerArrow,
            installNewAppsToHomeScreen = installNewAppsToHome ?: prefs.installNewAppsToHomeScreen
        )
    }

    fun applyDockPreset(
        style: DockStyle,
        columns: Int? = null,
        showLabels: Boolean,
        backgroundEnabled: Boolean,
        opacity: Float,
        blurDp: Float,
        cornerRadiusDp: Int,
        showBorder: Boolean,
        colorHex: Long? = null,
        updateColor: Boolean = false
    ) = updatePref { prefs ->
        val nextCols = columns?.coerceIn(3, 12) ?: prefs.dockColumns
        prefs.copy(
            showDock = true,
            dockStyle = style,
            dockColumns = nextCols,
            showDockLabels = showLabels,
            dockBackgroundEnabled = backgroundEnabled,
            dockBackgroundOpacity = opacity.coerceIn(0f, 1f),
            dockBackgroundBlurDp = blurDp.coerceIn(0f, 24f),
            dockCornerRadiusDp = cornerRadiusDp.coerceIn(0, 36),
            dockShowBorder = showBorder,
            dockBackgroundColorHex = if (updateColor) colorHex else prefs.dockBackgroundColorHex
        )
    }

    fun applySearchBarPreset(
        style: SearchBarStyle,
        showLabels: Boolean,
        backgroundEnabled: Boolean,
        opacity: Float,
        blurDp: Float,
        cornerRadiusDp: Int,
        showBorder: Boolean,
        colorHex: Long? = null,
        updateColor: Boolean = false
    ) = updatePref { prefs ->
        prefs.copy(
            persistentSearchBarEnabled = true,
            searchBarStyle = style,
            showSearchBarLabels = showLabels,
            searchBarMatchDock = false,
            searchBarBackgroundEnabled = backgroundEnabled,
            searchBarOpacity = opacity.coerceIn(0f, 1f),
            searchBarBlurDp = blurDp.coerceIn(0f, 24f),
            searchBarCornerRadiusDp = cornerRadiusDp.coerceIn(0, 36),
            searchBarShowBorder = showBorder,
            searchBarColorHex = if (updateColor) colorHex else prefs.searchBarColorHex
        )
    }

    fun applyIconsPreset(
        iconSizeDp: Int,
        badgesEnabled: Boolean,
        badgeStyle: NotificationBadgeStyle
    ) = updatePref { prefs ->
        prefs.copy(
            iconSizeDp = iconSizeDp.coerceIn(40, 84),
            notificationDotsEnabled = badgesEnabled,
            notificationBadgeStyle = badgeStyle
        )
    }

    fun applyColorsPreset(
        themeMode: ThemeMode,
        dynamicColor: Boolean,
        accentPalette: AccentPalette,
        navDotsColorHex: Long?
    ) = updatePref { prefs ->
        prefs.copy(
            themeMode = themeMode,
            dynamicColorEnabled = dynamicColor,
            accentPalette = accentPalette,
            navAndPageDotsColorHex = navDotsColorHex,
            navAndPageDotsAutoInvert = navDotsColorHex == null
        )
    }

    fun applyTextPreset(
        font: TypographyPreset,
        sizeSp: Int,
        bold: Boolean,
        shadow: Boolean,
        highContrast: Boolean,
        colorHex: Long?
    ) = updatePref { prefs ->
        val clampedSize = sizeSp.coerceIn(9, 18)
        prefs.copy(
            themeHideText = false,
            typographyPreset = font,
            themeTextSizeSp = clampedSize,
            themeTextBold = bold,
            themeTextShadowEnabled = shadow,
            themeTextHighContrast = highContrast,
            themeTextColorHex = colorHex,
            iconLabelUseTheme = true,
            iconLabelFontPreset = font,
            iconLabelSizeSp = clampedSize,
            iconLabelBold = bold,
            iconLabelShadowEnabled = shadow,
            iconLabelHighContrast = highContrast,
            iconLabelColorHex = colorHex,
            drawerLabelUseTheme = true,
            drawerLabelFontPreset = font,
            drawerLabelSizeSp = clampedSize,
            drawerLabelBold = bold,
            drawerLabelShadowEnabled = shadow,
            drawerLabelHighContrast = highContrast,
            drawerLabelColorHex = colorHex
        )
    }

    fun applyDrawerLayoutPreset(
        mode: DrawerLayoutMode,
        scrollDirection: DrawerScrollDirection,
        searchAtBottom: Boolean
    ) = updatePref { prefs ->
        prefs.copy(
            drawerLayoutMode = mode,
            drawerScrollDirection = scrollDirection,
            drawerSearchAtBottom = searchAtBottom
        )
    }

    fun applyDrawerStylePreset(
        mode: DrawerLayoutMode,
        scrollDirection: DrawerScrollDirection,
        searchAtBottom: Boolean,
        drawerBgEnabled: Boolean,
        drawerBgColorHex: Long?,
        drawerBgOpacity: Float,
        drawerBgBlurDp: Float,
        folderBgEnabled: Boolean,
        folderColorHex: Long?,
        folderOpacity: Float,
        folderBlurDp: Float,
        folderCornerRadiusDp: Int,
        folderShowBorder: Boolean,
        categoryBgEnabled: Boolean,
        categoryBgUseWallpaper: Boolean,
        categoryBgColorHex: Long?,
        categoryBgOpacity: Float,
        categoryBgBlurDp: Float
    ) = updatePref { prefs ->
        val clampedFolderOpacity = folderOpacity.coerceIn(0f, 1f)
        val clampedFolderBlur = folderBlurDp.coerceIn(0f, 24f)
        val isSolidFolder = folderBgEnabled && clampedFolderOpacity > 0.01f && clampedFolderBlur <= 0.5f
        val nextFolderBorderHex = if (isSolidFolder && folderShowBorder) {
            val currentBorder = prefs.drawerFolderBorderColorHex
            if (currentBorder == null || currentBorder == folderColorHex) {
                pickContrastingFolderBorderHex(folderColorHex)
            } else {
                currentBorder
            }
        } else {
            prefs.drawerFolderBorderColorHex
        }
        val clampedCorner = folderCornerRadiusDp.coerceIn(6, 50)
        prefs.copy(
            drawerLayoutMode = mode,
            drawerScrollDirection = scrollDirection,
            drawerSearchAtBottom = searchAtBottom,
            drawerCustomBackground = false,
            drawerBackgroundEnabled = drawerBgEnabled,
            drawerBackgroundColorHex = drawerBgColorHex,
            drawerBackgroundOpacity = drawerBgOpacity.coerceIn(0f, 1f),
            drawerBackgroundBlurDp = drawerBgBlurDp.coerceIn(0f, 24f),
            drawerBackgroundShowBorder = false,
            drawerCategorySearchSyncEnabled = false,
            drawerFolderCustomBackground = false,
            drawerFolderBackgroundEnabled = folderBgEnabled,
            drawerFolderColorHex = folderColorHex,
            drawerFolderBackgroundOpacity = clampedFolderOpacity,
            drawerFolderBackgroundBlurDp = clampedFolderBlur,
            drawerFolderCornerRadiusDp = clampedCorner,
            drawerFolderShowBorder = folderShowBorder,
            drawerFolderBorderColorHex = nextFolderBorderHex,
            drawerSearchBarBackgroundEnabled = folderBgEnabled,
            drawerSearchBarColorHex = folderColorHex,
            drawerSearchBarOpacity = clampedFolderOpacity,
            drawerSearchBarBlurDp = clampedFolderBlur,
            drawerSearchBarCornerRadiusDp = clampedCorner.coerceIn(0, 36),
            drawerSearchBarShowBorder = folderShowBorder,
            drawerCategoryBgEnabled = categoryBgEnabled,
            drawerCategoryBgUseWallpaper = categoryBgUseWallpaper,
            drawerCategoryBgColorHex = categoryBgColorHex,
            drawerCategoryBgOpacity = categoryBgOpacity.coerceIn(0f, 1f),
            drawerCategoryBgBlurDp = categoryBgBlurDp.coerceIn(0f, 24f)
        )
    }

    fun applyDrawerIconsPreset(
        iconSizeDp: Int,
        showLabels: Boolean
    ) = updatePref { prefs ->
        prefs.copy(
            drawerIconSizeDp = iconSizeDp.coerceIn(36, 84),
            showAppLabelsDrawer = showLabels,
            themeHideText = if (showLabels) false else prefs.themeHideText
        )
    }

    fun applyDrawerFolderTilePreset(
        backgroundEnabled: Boolean,
        opacity: Float,
        blurDp: Float,
        cornerRadiusDp: Int,
        showBorder: Boolean,
        colorHex: Long? = null,
        updateColor: Boolean = false
    ) {
        applyDrawerFolderStylePreset(
            backgroundEnabled = backgroundEnabled,
            opacity = opacity,
            blurDp = blurDp,
            showBorder = showBorder,
            colorHex = colorHex,
            updateColor = updateColor
        )
        setDrawerFolderCornerRadiusDp(cornerRadiusDp, syncDrawerSearchBar = true)
    }

    fun setInstallNewAppsToHomeScreen(enabled: Boolean) = updatePref {
        it.copy(installNewAppsToHomeScreen = enabled)
    }
    fun setDrawerCategorySearchSyncEnabled(enabled: Boolean) = updatePref { prefs ->
        if (enabled) {
            val synced = applySyncedBackgroundState(
                prefs = prefs,
                syncDrawerCategoriesAndSearch = true
            )
            synced.copy(
                appearanceHomeSyncEnabled = true,
                drawerCategorySearchSyncEnabled = true
            )
        } else {
            prefs.copy(drawerCategorySearchSyncEnabled = false)
        }
    }
    fun setSyncedBackgroundEnabled(enabled: Boolean) {
        _lastFocusedSurface.value = SyncSource.DOCK
        updatePref { prefs ->
            if (!enabled) {
                applySyncedBackgroundState(
                    prefs = prefs,
                    backgroundEnabled = false,
                    backgroundOpacity = 0f,
                    backgroundBlurDp = 0f,
                    showBorder = false
                )
            } else {
                val needsFrostedRestore = !prefs.dockBackgroundEnabled ||
                    (prefs.dockBackgroundOpacity <= 0.01f && prefs.dockBackgroundBlurDp <= 0.5f)
                applySyncedBackgroundState(
                    prefs = prefs,
                    backgroundEnabled = true,
                    backgroundOpacity = if (needsFrostedRestore) 0.34f else prefs.dockBackgroundOpacity,
                    backgroundBlurDp = if (needsFrostedRestore) 10f else prefs.dockBackgroundBlurDp,
                    showBorder = if (!prefs.dockBackgroundEnabled && !prefs.dockShowBorder) true else prefs.dockShowBorder
                )
            }
        }
    }
    fun setSyncedBackgroundColorHex(hex: Long?) {
        _lastFocusedSurface.value = SyncSource.DOCK
        updatePref { prefs ->
            val isOutline = prefs.dockShowBorder &&
                (!prefs.dockBackgroundEnabled ||
                    (prefs.dockBackgroundOpacity <= 0.01f && prefs.dockBackgroundBlurDp <= 0.5f))
            if (isOutline) {
                applySyncedBackgroundState(
                    prefs = prefs,
                    backgroundColorHex = hex,
                    borderColorHex = hex
                )
            } else {
                val isSolid = prefs.dockBackgroundEnabled &&
                    prefs.dockBackgroundOpacity > 0.01f &&
                    prefs.dockBackgroundBlurDp <= 0.5f
                val nextBorderHex = if (isSolid && prefs.dockShowBorder && hex != null && prefs.dockBorderColorHex == hex) {
                    pickContrastingFolderBorderHex(hex)
                } else {
                    prefs.dockBorderColorHex
                }
                applySyncedBackgroundState(
                    prefs = prefs,
                    backgroundEnabled = true,
                    backgroundColorHex = hex,
                    borderColorHex = nextBorderHex
                )
            }
        }
    }
    fun setSyncedBackgroundOpacity(opacity: Float) {
        _lastFocusedSurface.value = SyncSource.DOCK
        updatePref { prefs ->
            applySyncedBackgroundState(
                prefs = prefs,
                backgroundEnabled = true,
                backgroundOpacity = opacity.coerceIn(0f, 1f)
            )
        }
    }
    fun setSyncedBackgroundBlurDp(blur: Float) {
        _lastFocusedSurface.value = SyncSource.DOCK
        updatePref { prefs ->
            applySyncedBackgroundState(
                prefs = prefs,
                backgroundEnabled = true,
                backgroundBlurDp = blur.coerceIn(0f, 24f)
            )
        }
    }
    fun setSyncedCornerRadiusDp(radiusDp: Int) {
        _lastFocusedSurface.value = SyncSource.DOCK
        updatePref { prefs ->
            applySyncedBackgroundState(
                prefs = prefs,
                cornerRadiusDp = radiusDp.coerceIn(0, 36)
            )
        }
    }
    fun setSyncedShowBorder(showBorder: Boolean) {
        _lastFocusedSurface.value = SyncSource.DOCK
        updatePref { prefs ->
            val isSolid = prefs.dockBackgroundEnabled &&
                prefs.dockBackgroundOpacity > 0.01f &&
                prefs.dockBackgroundBlurDp <= 0.5f
            val nextBorderHex = if (showBorder && isSolid &&
                (prefs.dockBorderColorHex == null || prefs.dockBorderColorHex == prefs.dockBackgroundColorHex)
            ) {
                pickContrastingFolderBorderHex(prefs.dockBackgroundColorHex)
            } else {
                prefs.dockBorderColorHex
            }
            applySyncedBackgroundState(
                prefs = prefs,
                showBorder = showBorder,
                borderColorHex = nextBorderHex
            )
        }
    }
    fun setSyncedBorderColorHex(hex: Long?) {
        _lastFocusedSurface.value = SyncSource.DOCK
        updatePref { prefs ->
            val isSolid = prefs.dockBackgroundEnabled &&
                prefs.dockBackgroundOpacity > 0.01f &&
                prefs.dockBackgroundBlurDp <= 0.5f
            if (isSolid && hex != null && hex == prefs.dockBackgroundColorHex) {
                prefs
            } else {
                applySyncedBackgroundState(
                    prefs = prefs,
                    borderColorHex = hex
                )
            }
        }
    }
    fun setSyncedBorderWidthDp(widthDp: Float) {
        _lastFocusedSurface.value = SyncSource.DOCK
        updatePref { prefs ->
            applySyncedBackgroundState(
                prefs = prefs,
                borderWidthDp = widthDp.coerceIn(0.5f, 5f)
            )
        }
    }
    fun applySyncedDesignPreset(
        backgroundEnabled: Boolean,
        opacity: Float,
        blurDp: Float,
        cornerRadiusDp: Int? = null,
        showBorder: Boolean,
        colorHex: Long? = null,
        updateColor: Boolean = false
    ) {
        _lastFocusedSurface.value = SyncSource.DOCK
        updatePref { prefs ->
            val nextColorHex = if (updateColor) colorHex else prefs.dockBackgroundColorHex
            val isSolid = backgroundEnabled && opacity > 0.01f && blurDp <= 0.5f
            val nextBorderHex = if (isSolid && showBorder &&
                (prefs.dockBorderColorHex == null || prefs.dockBorderColorHex == nextColorHex)
            ) {
                pickContrastingFolderBorderHex(nextColorHex)
            } else {
                prefs.dockBorderColorHex
            }
            applySyncedBackgroundState(
                prefs = prefs,
                backgroundEnabled = backgroundEnabled,
                backgroundColorHex = nextColorHex,
                backgroundOpacity = opacity,
                backgroundBlurDp = blurDp,
                cornerRadiusDp = cornerRadiusDp ?: prefs.dockCornerRadiusDp,
                showBorder = showBorder,
                borderColorHex = nextBorderHex
            )
        }
    }
    fun resetSyncedStyle() {
        _lastFocusedSurface.value = SyncSource.DOCK
        updatePref { prefs ->
            val d = LauncherPreferences()
            applySyncedBackgroundState(
                prefs = prefs,
                backgroundEnabled = d.dockBackgroundEnabled,
                backgroundColorHex = d.dockBackgroundColorHex,
                backgroundOpacity = d.dockBackgroundOpacity,
                backgroundBlurDp = d.dockBackgroundBlurDp,
                cornerRadiusDp = d.dockCornerRadiusDp,
                showBorder = d.dockShowBorder,
                borderColorHex = d.dockBorderColorHex,
                borderWidthDp = d.dockBorderWidthDp
            )
        }
    }
    fun setAppearanceThemeSyncEnabled(enabled: Boolean) = updatePref { it.copy(appearanceThemeSyncEnabled = enabled) }
    fun setAppearanceTextSyncEnabled(enabled: Boolean) = updatePref { it.copy(appearanceTextSyncEnabled = enabled) }
    fun setAppearanceDockSyncEnabled(enabled: Boolean) = updatePref { it.copy(appearanceDockSyncEnabled = enabled) }
    fun setAppearanceSearchSyncEnabled(enabled: Boolean) = updatePref { it.copy(appearanceSearchSyncEnabled = enabled) }
    fun setAppearanceWallpaperSyncEnabled(enabled: Boolean) = updatePref { it.copy(appearanceWallpaperSyncEnabled = enabled) }
    fun setAppearancePageDotsSyncEnabled(enabled: Boolean) = updatePref { it.copy(appearancePageDotsSyncEnabled = enabled) }
    fun setAccentPalette(palette: AccentPalette, markCustomStyle: Boolean = true) =
        updatePref(markCustomStyleIfChanged = markCustomStyle) {
            it.copy(accentPalette = palette, dynamicColorEnabled = false)
        }
    fun setDynamicColorEnabled(enabled: Boolean, markCustomStyle: Boolean = true) =
        updatePref(markCustomStyleIfChanged = markCustomStyle) { prefs ->
            if (enabled) {
                prefs.copy(
                    dynamicColorEnabled = true,
                    navAndPageDotsAutoInvert = true,
                    navAndPageDotsColorHex = null
                )
            } else {
                prefs.copy(dynamicColorEnabled = false)
            }
        }
    fun setTypographyPreset(preset: TypographyPreset, markCustomStyle: Boolean = true) =
        updatePref(markCustomStyleIfChanged = markCustomStyle) { prefs ->
            if (prefs.themeHideText) {
                prefs.copy(
                    typographyPreset = preset,
                    iconLabelUseTheme = true,
                    iconLabelFontPreset = preset,
                    drawerLabelUseTheme = true,
                    drawerLabelFontPreset = preset,
                    themeHideText = false,
                    showAppLabelsHome = true,
                    showAppLabelsDrawer = true,
                    showSearchBarLabels = true
                )
            } else {
                prefs.copy(
                    typographyPreset = preset,
                    iconLabelUseTheme = true,
                    iconLabelFontPreset = preset,
                    drawerLabelUseTheme = true,
                    drawerLabelFontPreset = preset
                )
            }
        }
    fun setThemeHideText(hide: Boolean) = updatePref { prefs ->
        if (hide) {
            prefs.copy(
                themeHideText = true,
                showAppLabelsHome = false,
                showDockLabels = false,
                showSearchBarLabels = false,
                showAppLabelsDrawer = false
            )
        } else {
            prefs.copy(
                themeHideText = false,
                showAppLabelsHome = true,
                showSearchBarLabels = true,
                showAppLabelsDrawer = true
            )
        }
    }
    fun setHomeLayoutLocked(locked: Boolean) = updatePref { it.copy(homeLayoutLocked = locked) }
    fun setThemeTextSizeSp(sizeSp: Int, markCustomStyle: Boolean = true) =
        updatePref(markCustomStyleIfChanged = markCustomStyle) {
            val clamped = sizeSp.coerceIn(9, 18)
            it.copy(
                themeTextSizeSp = clamped,
                iconLabelUseTheme = true,
                iconLabelSizeSp = clamped,
                drawerLabelUseTheme = true,
                drawerLabelSizeSp = clamped
            )
        }
    fun setThemeTextBold(bold: Boolean, markCustomStyle: Boolean = true) =
        updatePref(markCustomStyleIfChanged = markCustomStyle) {
            it.copy(
                themeTextBold = bold,
                iconLabelUseTheme = true,
                iconLabelBold = bold,
                drawerLabelUseTheme = true,
                drawerLabelBold = bold
            )
        }
    fun setThemeTextShadowEnabled(enabled: Boolean, markCustomStyle: Boolean = true) =
        updatePref(markCustomStyleIfChanged = markCustomStyle) {
            it.copy(
                themeTextShadowEnabled = enabled,
                iconLabelUseTheme = true,
                iconLabelShadowEnabled = enabled,
                drawerLabelUseTheme = true,
                drawerLabelShadowEnabled = enabled
            )
        }
    fun setThemeTextColorHex(hex: Long?, markCustomStyle: Boolean = true) =
        updatePref(markCustomStyleIfChanged = markCustomStyle) {
            it.copy(
                themeTextColorHex = hex,
                iconLabelUseTheme = true,
                iconLabelColorHex = hex,
                drawerLabelUseTheme = true,
                drawerLabelColorHex = hex
            )
        }
    fun setThemeTextHighContrast(enabled: Boolean, markCustomStyle: Boolean = true) =
        updatePref(markCustomStyleIfChanged = markCustomStyle) {
            it.copy(
                themeTextHighContrast = enabled,
                iconLabelUseTheme = true,
                iconLabelHighContrast = enabled,
                drawerLabelUseTheme = true,
                drawerLabelHighContrast = enabled
            )
        }
    fun setWallpaperStyle(style: WallpaperStyle) = updatePref(markCustomStyleIfChanged = false) { prefs ->
        val updated = prefs.copy(wallpaperStyle = style)
        val palette = extractCurrentWallpaperPalette(updated)
        val activePreset = activeGlobalStylePresetOrNull(updated)
        if (activePreset?.isDynamicWallpaperTheme == true && !updated.universalThemeCustomStylesDirty) {
            val s = globalPresetSurfaceStyle(activePreset, updated, wallpaperPaletteOverride = palette)
            applySurfaceStyleToPrefs(updated, s)
        } else {
            updated
        }
    }
    fun setCustomWallpaperUri(uri: String?) = updatePref(markCustomStyleIfChanged = false) { prefs ->
        WallpaperPaletteExtractor.clearCacheForUri(uri)
        val updated = prefs.copy(
            wallpaperStyle = if (uri != null) WallpaperStyle.CUSTOM_PHOTO else WallpaperStyle.MIST,
            customWallpaperUri = uri
        )
        val palette = extractCurrentWallpaperPalette(updated)
        val activePreset = activeGlobalStylePresetOrNull(updated)
        if (activePreset?.isDynamicWallpaperTheme == true && !updated.universalThemeCustomStylesDirty) {
            val s = globalPresetSurfaceStyle(activePreset, updated, wallpaperPaletteOverride = palette)
            applySurfaceStyleToPrefs(updated, s)
        } else {
            updated
        }
    }
    fun setIconPackStyle(style: IconPackStyle) = updatePref {
        it.copy(iconPackStyle = style, externalIconPackPackage = null)
    }
    fun setExternalIconPack(packageName: String?) = updatePref {
        it.copy(externalIconPackPackage = packageName)
    }
    fun setMatchUnthemedIconShape(enabled: Boolean) = updatePref { it.copy(matchUnthemedIconShape = enabled) }

    fun setIconSizeDp(size: Int) = updatePref { it.copy(iconSizeDp = size.coerceIn(40, 84)) }
    fun setDockIconSizeDp(size: Int) = updatePref {
        it.copy(dockIconSizeDp = size.coerceIn(36, 84), dockIconSizeAuto = false)
    }
    fun setDockIconSizeAuto(auto: Boolean) = updatePref { it.copy(dockIconSizeAuto = auto) }
    fun setFeedPluginEnabled(enabled: Boolean) = updatePref { it.copy(feedPluginEnabled = enabled) }
    fun setFeedConnectionMode(mode: FeedConnectionMode) = updatePref { it.copy(feedConnectionMode = mode) }
    fun setShowAppLabelsHome(show: Boolean) = updatePref {
        it.copy(
            showAppLabelsHome = show,
            themeHideText = if (show) false else it.themeHideText
        )
    }
    fun setShowDockLabels(show: Boolean) = updatePref {
        it.copy(
            showDockLabels = show,
            themeHideText = if (show) false else it.themeHideText
        )
    }
    fun setShowSearchBarLabels(show: Boolean) = updatePref {
        it.copy(
            showSearchBarLabels = show,
            themeHideText = if (show) false else it.themeHideText
        )
    }
    fun setIconLabelUseTheme(useTheme: Boolean) = updatePref { prefs ->
        prefs.copy(iconLabelUseTheme = useTheme)
    }
    fun setIconLabelFontPreset(preset: TypographyPreset) = updatePref {
        it.copy(iconLabelUseTheme = false, iconLabelFontPreset = preset)
    }
    fun setIconLabelSizeSp(sizeSp: Int) = updatePref {
        it.copy(iconLabelUseTheme = false, iconLabelSizeSp = sizeSp.coerceIn(9, 18))
    }
    fun setIconLabelBold(bold: Boolean) = updatePref {
        it.copy(iconLabelUseTheme = false, iconLabelBold = bold)
    }
    fun setIconLabelShadowEnabled(enabled: Boolean) = updatePref {
        it.copy(iconLabelUseTheme = false, iconLabelShadowEnabled = enabled)
    }
    fun setIconLabelColorHex(hex: Long?) = updatePref {
        it.copy(iconLabelUseTheme = false, iconLabelColorHex = hex)
    }
    fun setIconLabelHighContrast(enabled: Boolean) = updatePref {
        it.copy(iconLabelUseTheme = false, iconLabelHighContrast = enabled)
    }
    fun setShowAppLabelsDrawer(show: Boolean) = updatePref { prefs ->
        prefs.copy(
            showAppLabelsDrawer = show,
            themeHideText = if (show) false else prefs.themeHideText
        )
    }
    private fun applyGridSize(prefs: LauncherPreferences, cols: Int, rows: Int): LauncherPreferences {
        val safeCols = cols.coerceIn(3, 8)
        val safeRows = rows.coerceIn(4, 8)
        val pages = prefs.effectiveHomePages.map { it.toMutableList() }.toMutableList()
        val resolvedWidgets = resolveWidgetOverlaps(prefs.widgets, pages, safeCols, safeRows)
        resolvedWidgets.forEach { w ->
            displaceAppsUnderWidget(w.pageIndex, w.cellCol, w.cellRow, w.colSpan, w.rowSpan, safeCols, safeRows, pages, resolvedWidgets)
        }
        val trimmedPages = pages.map { trimTrailingBlankSlots(it) }
        return prefs.copy(
            gridColumns = safeCols,
            gridRows = safeRows,
            widgets = resolvedWidgets,
            homePages = trimmedPages,
            pinnedHomeKeys = trimmedPages.first()
        )
    }

    fun setGridSize(cols: Int, rows: Int) = updatePref { prefs ->
        applyGridSize(prefs, cols, rows)
    }

    fun setGridColumns(cols: Int) = updatePref { prefs ->
        applyGridSize(prefs, cols, prefs.gridRows)
    }

    fun setGridRows(rows: Int) = updatePref { prefs ->
        applyGridSize(prefs, prefs.gridColumns, rows)
    }
    fun setNotificationDotsEnabled(enabled: Boolean) = updatePref { it.copy(notificationDotsEnabled = enabled) }
    fun setNotificationBadgeStyle(style: NotificationBadgeStyle) = updatePref { it.copy(notificationBadgeStyle = style) }
    fun setNotificationBadgeColorHex(hex: Long?) = updatePref { it.copy(notificationBadgeColorHex = hex) }
    fun applyNotificationBadgeThemePreset(style: NotificationBadgeStyle, colorHex: Long?) = updatePref {
        it.copy(
            notificationDotsEnabled = true,
            notificationBadgeStyle = style,
            notificationBadgeColorHex = colorHex
        )
    }

    fun dismissHelpTip(tipKey: String) {
        val key = tipKey.trim()
        if (key.isEmpty()) return
        updatePref { prefs ->
            if (key in prefs.dismissedHelpTips) prefs
            else prefs.copy(dismissedHelpTips = prefs.dismissedHelpTips + key)
        }
    }
    fun setPersistentSearchBarEnabled(enabled: Boolean) = updatePref { it.copy(persistentSearchBarEnabled = enabled) }
    fun setSearchBarMode(mode: SearchBarMode) = updatePref { it.copy(searchBarMode = mode) }
    fun setSearchBarStyle(style: SearchBarStyle) = updatePref { it.copy(searchBarStyle = style) }
    fun setSearchBarGoogleIconMonochrome(monochrome: Boolean) =
        updatePref { it.copy(searchBarGoogleIconMonochrome = monochrome) }
    fun setSearchBarAppIconColorHex(hex: Long?) =
        updatePref { it.copy(searchBarAppIconColorHex = hex) }
    fun setSearchBarPosition(position: SearchBarPosition) = updatePref { it.copy(searchBarPosition = position) }
    fun setSearchBarBackgroundEnabled(enabled: Boolean) {
        _lastFocusedSurface.value = SyncSource.SEARCH_BAR
        updatePref { prefs ->
            prefs.copy(
                searchBarBackgroundEnabled = enabled,
                searchBarMatchDock = false,
                syncAllWidgetBackgrounds = false
            )
        }
    }
    fun setSearchBarMatchDock(match: Boolean) = updatePref { it.copy(searchBarMatchDock = match) }
    fun setSearchBarColorHex(hex: Long?) {
        _lastFocusedSurface.value = SyncSource.SEARCH_BAR
        updatePref { prefs ->
            prefs.copy(
                searchBarMatchDock = false,
                syncAllWidgetBackgrounds = false,
                searchBarColorHex = hex
            )
        }
    }
    fun setSearchBarOpacity(opacity: Float) {
        _lastFocusedSurface.value = SyncSource.SEARCH_BAR
        updatePref { prefs ->
            val clamped = opacity.coerceIn(0f, 1f)
            prefs.copy(
                searchBarMatchDock = false,
                syncAllWidgetBackgrounds = false,
                searchBarOpacity = clamped
            )
        }
    }
    fun setSearchBarBlurDp(blur: Float) {
        _lastFocusedSurface.value = SyncSource.SEARCH_BAR
        updatePref { prefs ->
            val clamped = blur.coerceIn(0f, 24f)
            prefs.copy(
                searchBarMatchDock = false,
                syncAllWidgetBackgrounds = false,
                searchBarBlurDp = clamped
            )
        }
    }
    fun setSearchBarCornerRadiusDp(radiusDp: Int) {
        _lastFocusedSurface.value = SyncSource.SEARCH_BAR
        updatePref {
            it.copy(searchBarMatchDock = false, searchBarCornerRadiusDp = radiusDp.coerceIn(0, 36))
        }
    }
    fun setSearchBarShowBorder(showBorder: Boolean) {
        _lastFocusedSurface.value = SyncSource.SEARCH_BAR
        updatePref {
            it.copy(searchBarMatchDock = false, searchBarShowBorder = showBorder)
        }
    }
    fun setSearchBarBorderColorHex(hex: Long?) {
        _lastFocusedSurface.value = SyncSource.SEARCH_BAR
        updatePref {
            it.copy(searchBarMatchDock = false, searchBarBorderColorHex = hex)
        }
    }
    fun setSearchBarBorderWidthDp(widthDp: Float) {
        _lastFocusedSurface.value = SyncSource.SEARCH_BAR
        updatePref {
            it.copy(searchBarMatchDock = false, searchBarBorderWidthDp = widthDp.coerceIn(0.5f, 5f))
        }
    }
    fun applySearchBarDesignPreset(
        backgroundEnabled: Boolean,
        opacity: Float,
        blurDp: Float,
        cornerRadiusDp: Int? = null,
        showBorder: Boolean,
        colorHex: Long? = null,
        updateColor: Boolean = false
    ) {
        _lastFocusedSurface.value = SyncSource.SEARCH_BAR
        updatePref { prefs ->
            prefs.copy(
                searchBarMatchDock = false,
                searchBarBackgroundEnabled = backgroundEnabled,
                searchBarColorHex = if (updateColor) colorHex else prefs.searchBarColorHex,
                searchBarOpacity = opacity.coerceIn(0f, 1f),
                searchBarBlurDp = blurDp.coerceIn(0f, 24f),
                searchBarCornerRadiusDp = (cornerRadiusDp ?: prefs.searchBarCornerRadiusDp).coerceIn(0, 36),
                searchBarShowBorder = showBorder
            )
        }
    }
    fun resetSearchBarStyle() {
        _lastFocusedSurface.value = SyncSource.SEARCH_BAR
        updatePref { prefs ->
            val d = LauncherPreferences()
            prefs.copy(
                searchBarBackgroundEnabled = d.searchBarBackgroundEnabled,
                searchBarMatchDock = d.searchBarMatchDock,
                searchBarColorHex = d.searchBarColorHex,
                searchBarOpacity = d.searchBarOpacity,
                searchBarBlurDp = d.searchBarBlurDp,
                searchBarCornerRadiusDp = d.searchBarCornerRadiusDp,
                searchBarShowBorder = d.searchBarShowBorder,
                searchBarBorderColorHex = d.searchBarBorderColorHex,
                searchBarBorderWidthDp = d.searchBarBorderWidthDp
            )
        }
    }
    fun setShowDrawerArrow(show: Boolean) = updatePref { it.copy(showDrawerArrow = show) }
    fun setDrawerAsLastPage(enabled: Boolean) = updatePref { it.copy(drawerAsLastPage = enabled) }
    fun setShowDock(show: Boolean) = updatePref { it.copy(showDock = show) }
    fun setDockColumns(cols: Int) = updatePref { prefs ->
        val maxCols = if (prefs.activeLayoutProfile == DeviceLayoutProfile.TABLET) 12 else 8
        val clamped = cols.coerceIn(3, maxCols)
        prefs.copy(dockColumns = clamped)
    }
    fun setDockStyle(style: DockStyle) {
        _lastFocusedSurface.value = SyncSource.DOCK
        updatePref { it.copy(dockStyle = style) }
    }
    fun setDockWidthPercent(percent: Int) = updatePref {
        it.copy(dockWidthPercent = if (percent <= 0) 0 else percent.coerceIn(40, 100))
    }
    fun setDockHeightDp(heightDp: Int) = updatePref {
        it.copy(dockHeightDp = if (heightDp <= 0) 0 else heightDp.coerceIn(52, 180))
    }
    fun setDockBackgroundEnabled(enabled: Boolean) {
        _lastFocusedSurface.value = SyncSource.DOCK
        updatePref { prefs ->
            prefs.copy(
                dockBackgroundEnabled = enabled,
                syncAllWidgetBackgrounds = false
            )
        }
    }
    fun setDockBackgroundColorHex(hex: Long?) {
        _lastFocusedSurface.value = SyncSource.DOCK
        updatePref { prefs ->
            prefs.copy(
                dockBackgroundColorHex = hex,
                syncAllWidgetBackgrounds = false
            )
        }
    }
    fun setDockBackgroundOpacity(opacity: Float) {
        _lastFocusedSurface.value = SyncSource.DOCK
        updatePref { prefs ->
            val clamped = opacity.coerceIn(0f, 1f)
            prefs.copy(
                dockBackgroundOpacity = clamped,
                syncAllWidgetBackgrounds = false
            )
        }
    }
    fun setDockBackgroundBlurDp(blur: Float) {
        _lastFocusedSurface.value = SyncSource.DOCK
        updatePref { prefs ->
            val clamped = blur.coerceIn(0f, 24f)
            prefs.copy(
                dockBackgroundBlurDp = clamped,
                syncAllWidgetBackgrounds = false
            )
        }
    }
    fun setDockCornerRadiusDp(radiusDp: Int) {
        _lastFocusedSurface.value = SyncSource.DOCK
        updatePref {
            it.copy(dockCornerRadiusDp = radiusDp.coerceIn(0, 36))
        }
    }
    fun setDockShowBorder(showBorder: Boolean) {
        _lastFocusedSurface.value = SyncSource.DOCK
        updatePref {
            it.copy(dockShowBorder = showBorder)
        }
    }
    fun setDockBorderColorHex(hex: Long?) {
        _lastFocusedSurface.value = SyncSource.DOCK
        updatePref {
            it.copy(dockBorderColorHex = hex)
        }
    }
    fun setDockBorderWidthDp(widthDp: Float) {
        _lastFocusedSurface.value = SyncSource.DOCK
        updatePref {
            it.copy(dockBorderWidthDp = widthDp.coerceIn(0.5f, 5f))
        }
    }
    fun applyDockDesignPreset(
        backgroundEnabled: Boolean,
        opacity: Float,
        blurDp: Float,
        cornerRadiusDp: Int? = null,
        showBorder: Boolean,
        colorHex: Long? = null,
        updateColor: Boolean = false
    ) {
        _lastFocusedSurface.value = SyncSource.DOCK
        updatePref { prefs ->
            prefs.copy(
                dockBackgroundEnabled = backgroundEnabled,
                dockBackgroundColorHex = if (updateColor) colorHex else prefs.dockBackgroundColorHex,
                dockBackgroundOpacity = opacity.coerceIn(0f, 1f),
                dockBackgroundBlurDp = blurDp.coerceIn(0f, 24f),
                dockCornerRadiusDp = (cornerRadiusDp ?: prefs.dockCornerRadiusDp).coerceIn(0, 36),
                dockShowBorder = showBorder
            )
        }
    }
    fun resetDockStyle() {
        _lastFocusedSurface.value = SyncSource.DOCK
        updatePref { prefs ->
            val d = LauncherPreferences()
            prefs.copy(
                dockStyle = d.dockStyle,
                dockBackgroundEnabled = d.dockBackgroundEnabled,
                dockBackgroundColorHex = d.dockBackgroundColorHex,
                dockBackgroundOpacity = d.dockBackgroundOpacity,
                dockBackgroundBlurDp = d.dockBackgroundBlurDp,
                dockCornerRadiusDp = d.dockCornerRadiusDp,
                dockShowBorder = d.dockShowBorder,
                dockBorderColorHex = d.dockBorderColorHex,
                dockBorderWidthDp = d.dockBorderWidthDp
            )
        }
    }

    // Global Widget Background settings (Appearance tab)
    fun setWidgetBackgroundEnabled(enabled: Boolean) {
        _lastFocusedSurface.value = SyncSource.WIDGET
        updatePref { prefs ->
            if (prefs.syncAllWidgetBackgrounds) {
                applyBackgroundToAllElements(
                    prefs = prefs,
                    backgroundEnabled = enabled,
                    backgroundColorHex = prefs.clockBackgroundColorHex,
                    backgroundOpacity = prefs.clockBackgroundOpacity,
                    backgroundBlurDp = prefs.clockBackgroundBlurDp,
                    syncEnabled = true
                )
            } else {
                prefs.copy(
                    clockBackgroundEnabled = enabled,
                    widgets = prefs.widgets.map { it.copy(backgroundEnabled = enabled) }
                )
            }
        }
    }

    fun setWidgetBackgroundColorHex(hex: Long?) {
        _lastFocusedSurface.value = SyncSource.WIDGET
        updatePref { prefs ->
            if (prefs.syncAllWidgetBackgrounds) {
                applyBackgroundToAllElements(
                    prefs = prefs,
                    backgroundEnabled = prefs.clockBackgroundEnabled,
                    backgroundColorHex = hex,
                    backgroundOpacity = prefs.clockBackgroundOpacity,
                    backgroundBlurDp = prefs.clockBackgroundBlurDp,
                    syncEnabled = true
                )
            } else {
                prefs.copy(
                    clockBackgroundColorHex = hex,
                    widgets = prefs.widgets.map { it.copy(backgroundColorHex = hex) }
                )
            }
        }
    }

    fun setWidgetBackgroundOpacity(opacity: Float) {
        _lastFocusedSurface.value = SyncSource.WIDGET
        updatePref { prefs ->
            val clamped = opacity.coerceIn(0f, 1f)
            if (prefs.syncAllWidgetBackgrounds) {
                applyBackgroundToAllElements(
                    prefs = prefs,
                    backgroundEnabled = prefs.clockBackgroundEnabled,
                    backgroundColorHex = prefs.clockBackgroundColorHex,
                    backgroundOpacity = clamped,
                    backgroundBlurDp = prefs.clockBackgroundBlurDp,
                    syncEnabled = true
                )
            } else {
                prefs.copy(
                    clockBackgroundOpacity = clamped,
                    widgets = prefs.widgets.map { it.copy(backgroundOpacity = clamped) }
                )
            }
        }
    }

    fun setWidgetBackgroundBlurDp(blur: Float) {
        _lastFocusedSurface.value = SyncSource.WIDGET
        updatePref { prefs ->
            val clamped = blur.coerceIn(0f, 24f)
            if (prefs.syncAllWidgetBackgrounds) {
                applyBackgroundToAllElements(
                    prefs = prefs,
                    backgroundEnabled = prefs.clockBackgroundEnabled,
                    backgroundColorHex = prefs.clockBackgroundColorHex,
                    backgroundOpacity = prefs.clockBackgroundOpacity,
                    backgroundBlurDp = clamped,
                    syncEnabled = true
                )
            } else {
                prefs.copy(
                    clockBackgroundBlurDp = clamped,
                    widgets = prefs.widgets.map { it.copy(backgroundBlurDp = clamped) }
                )
            }
        }
    }

    fun setWidgetCornerRadiusDp(radiusDp: Int) {
        _lastFocusedSurface.value = SyncSource.WIDGET
        val clamped = radiusDp.coerceIn(0, 36)
        updatePref { prefs ->
            prefs.copy(
                widgetCornerRadiusDp = clamped,
                widgets = prefs.widgets.map { it.copy(cornerRadiusDp = clamped) }
            )
        }
    }

    fun setWidgetShowBorder(showBorder: Boolean) {
        _lastFocusedSurface.value = SyncSource.WIDGET
        updatePref { prefs ->
            val isSolid = prefs.clockBackgroundEnabled &&
                prefs.clockBackgroundOpacity > 0.01f &&
                prefs.clockBackgroundBlurDp <= 0.5f
            val nextBorderHex = if (showBorder && isSolid &&
                (prefs.widgetBorderColorHex == null || prefs.widgetBorderColorHex == prefs.clockBackgroundColorHex)
            ) {
                pickContrastingFolderBorderHex(prefs.clockBackgroundColorHex)
            } else {
                prefs.widgetBorderColorHex
            }
            prefs.copy(
                widgetShowBorder = showBorder,
                widgetBorderColorHex = nextBorderHex,
                widgets = prefs.widgets.map {
                    it.copy(showBorder = showBorder, borderColorHex = nextBorderHex)
                }
            )
        }
    }

    fun setWidgetBorderColorHex(hex: Long?) {
        _lastFocusedSurface.value = SyncSource.WIDGET
        updatePref { prefs ->
            val isSolid = prefs.clockBackgroundEnabled &&
                prefs.clockBackgroundOpacity > 0.01f &&
                prefs.clockBackgroundBlurDp <= 0.5f
            if (isSolid && hex != null && hex == prefs.clockBackgroundColorHex) {
                prefs
            } else {
                prefs.copy(
                    widgetBorderColorHex = hex,
                    widgets = prefs.widgets.map { it.copy(borderColorHex = hex) }
                )
            }
        }
    }

    fun setWidgetBorderWidthDp(widthDp: Float) {
        _lastFocusedSurface.value = SyncSource.WIDGET
        val clamped = widthDp.coerceIn(0.5f, 5f)
        updatePref { prefs ->
            prefs.copy(
                widgetBorderWidthDp = clamped,
                widgets = prefs.widgets.map { it.copy(borderWidthDp = clamped) }
            )
        }
    }

    fun applyWidgetDesignPreset(
        backgroundEnabled: Boolean,
        opacity: Float,
        blurDp: Float,
        cornerRadiusDp: Int? = null,
        showBorder: Boolean,
        colorHex: Long? = null,
        updateColor: Boolean = false
    ) {
        _lastFocusedSurface.value = SyncSource.WIDGET
        updatePref { prefs ->
            val nextColorHex = if (updateColor) colorHex else prefs.clockBackgroundColorHex
            val clampedOpacity = opacity.coerceIn(0f, 1f)
            val clampedBlur = blurDp.coerceIn(0f, 24f)
            val nextRadius = (cornerRadiusDp ?: prefs.widgetCornerRadiusDp).coerceIn(0, 36)
            val isSolid = backgroundEnabled && clampedOpacity > 0.01f && clampedBlur <= 0.5f
            val nextBorderHex = if (isSolid && showBorder &&
                (prefs.widgetBorderColorHex == null || prefs.widgetBorderColorHex == nextColorHex)
            ) {
                pickContrastingFolderBorderHex(nextColorHex)
            } else {
                prefs.widgetBorderColorHex
            }
            prefs.copy(
                clockBackgroundEnabled = backgroundEnabled,
                clockBackgroundColorHex = nextColorHex,
                clockBackgroundOpacity = clampedOpacity,
                clockBackgroundBlurDp = clampedBlur,
                widgetCornerRadiusDp = nextRadius,
                widgetShowBorder = showBorder,
                widgetBorderColorHex = nextBorderHex,
                widgets = prefs.widgets.map {
                    it.copy(
                        backgroundEnabled = backgroundEnabled,
                        backgroundColorHex = nextColorHex,
                        backgroundOpacity = clampedOpacity,
                        backgroundBlurDp = clampedBlur,
                        cornerRadiusDp = nextRadius,
                        showBorder = showBorder,
                        borderColorHex = nextBorderHex
                    )
                }
            )
        }
    }

    fun resetWidgetStyle() {
        _lastFocusedSurface.value = SyncSource.WIDGET
        updatePref { prefs ->
            val activePreset = activeGlobalStylePresetOrNull(prefs)
            val wb = if (activePreset != null && !prefs.widgetBackgroundOverwrite) {
                resolveDefaultWidgetBackdrop(prefs)
            } else {
                val d = LauncherPreferences()
                ResolvedWidgetBackdrop(
                    backgroundEnabled = d.clockBackgroundEnabled,
                    backgroundColorHex = d.clockBackgroundColorHex,
                    backgroundOpacity = d.clockBackgroundOpacity,
                    backgroundBlurDp = d.clockBackgroundBlurDp,
                    cornerRadiusDp = d.widgetCornerRadiusDp,
                    showBorder = d.widgetShowBorder,
                    borderColorHex = d.widgetBorderColorHex,
                    borderWidthDp = d.widgetBorderWidthDp
                )
            }
            prefs.copy(
                clockBackgroundEnabled = wb.backgroundEnabled,
                clockBackgroundColorHex = wb.backgroundColorHex,
                clockBackgroundOpacity = wb.backgroundOpacity,
                clockBackgroundBlurDp = wb.backgroundBlurDp,
                widgetCornerRadiusDp = wb.cornerRadiusDp,
                widgetShowBorder = wb.showBorder,
                widgetBorderColorHex = wb.borderColorHex,
                widgetBorderWidthDp = wb.borderWidthDp,
                widgets = prefs.widgets.map {
                    it.copy(
                        backgroundEnabled = wb.backgroundEnabled,
                        backgroundColorHex = wb.backgroundColorHex,
                        backgroundOpacity = wb.backgroundOpacity,
                        backgroundBlurDp = wb.backgroundBlurDp,
                        cornerRadiusDp = wb.cornerRadiusDp,
                        showBorder = wb.showBorder,
                        borderColorHex = wb.borderColorHex,
                        borderWidthDp = wb.borderWidthDp
                    )
                }
            )
        }
    }

    // App Drawer Background & Text settings (independent from Home Sync Backgrounds)
    fun setDrawerBackgroundEnabled(enabled: Boolean) = updatePref { prefs ->
        prefs.copy(drawerBackgroundEnabled = enabled)
    }
    fun setDrawerCustomBackground(enabled: Boolean) = updatePref { prefs ->
        if (enabled) {
            prefs.copy(
                drawerCustomBackground = true,
                drawerBackgroundEnabled = true,
                drawerBackgroundOpacity = if (prefs.drawerBackgroundOpacity < 0.05f) 0.25f else prefs.drawerBackgroundOpacity
            )
        } else {
            val d = LauncherPreferences()
            prefs.copy(
                drawerCustomBackground = false,
                drawerBackgroundEnabled = d.drawerBackgroundEnabled,
                drawerBackgroundColorHex = d.drawerBackgroundColorHex,
                drawerBackgroundOpacity = d.drawerBackgroundOpacity,
                drawerBackgroundBlurDp = d.drawerBackgroundBlurDp,
                drawerBackgroundShowBorder = d.drawerBackgroundShowBorder
            )
        }
    }
    fun setDrawerBackgroundColorHex(hex: Long?, enableCustom: Boolean = false) = updatePref { prefs ->
        prefs.copy(
            drawerBackgroundColorHex = hex,
            drawerCustomBackground = enableCustom,
            drawerBackgroundEnabled = true
        )
    }
    fun setDrawerBackgroundOpacity(
        opacity: Float,
        activateCustom: Boolean = false,
        markCustomStyle: Boolean = true
    ) = updatePref(markCustomStyleIfChanged = markCustomStyle) { prefs ->
        prefs.copy(
            drawerBackgroundOpacity = opacity.coerceIn(0f, 1f),
            drawerCustomBackground = if (activateCustom) true else false,
            drawerBackgroundEnabled = true
        )
    }
    fun setDrawerBackgroundBlurDp(blur: Float, activateCustom: Boolean = false) = updatePref { prefs ->
        prefs.copy(
            drawerBackgroundBlurDp = blur.coerceIn(0f, 24f),
            drawerCustomBackground = if (activateCustom) true else false,
            drawerBackgroundEnabled = true
        )
    }
    fun setDrawerBackgroundShowBorder(showBorder: Boolean) = updatePref { prefs ->
        prefs.copy(drawerBackgroundShowBorder = false)
    }
    fun setDrawerBackgroundBorderWidthDp(widthDp: Float) = updatePref { prefs ->
        prefs.copy(drawerBackgroundBorderWidthDp = widthDp.coerceIn(0.5f, 5f))
    }
    fun applyDrawerBackgroundPreset(
        backgroundEnabled: Boolean,
        opacity: Float,
        blurDp: Float,
        showBorder: Boolean = false,
        colorHex: Long? = null,
        updateColor: Boolean = false,
        markCustomStyle: Boolean = true
    ) = updatePref(markCustomStyleIfChanged = markCustomStyle) { prefs ->
        prefs.copy(
            drawerCustomBackground = false,
            drawerBackgroundEnabled = backgroundEnabled,
            drawerBackgroundColorHex = if (updateColor) colorHex else prefs.drawerBackgroundColorHex,
            drawerBackgroundOpacity = opacity.coerceIn(0f, 1f),
            drawerBackgroundBlurDp = blurDp.coerceIn(0f, 24f),
            drawerBackgroundShowBorder = false
        )
    }
    fun setDrawerLabelUseTheme(useTheme: Boolean) = updatePref {
        it.copy(drawerLabelUseTheme = useTheme)
    }
    fun setDrawerLabelFontPreset(preset: TypographyPreset) = updatePref {
        it.copy(drawerLabelUseTheme = false, drawerLabelFontPreset = preset)
    }
    fun setDrawerLabelSizeSp(sizeSp: Int) = updatePref {
        it.copy(drawerLabelUseTheme = false, drawerLabelSizeSp = sizeSp.coerceIn(9, 18))
    }
    fun setDrawerLabelBold(bold: Boolean) = updatePref {
        it.copy(drawerLabelUseTheme = false, drawerLabelBold = bold)
    }
    fun setDrawerLabelShadowEnabled(enabled: Boolean) = updatePref {
        it.copy(drawerLabelUseTheme = false, drawerLabelShadowEnabled = enabled)
    }
    fun setDrawerLabelColorHex(hex: Long?) = updatePref {
        it.copy(drawerLabelUseTheme = false, drawerLabelColorHex = hex)
    }
    fun setDrawerLabelHighContrast(enabled: Boolean) = updatePref {
        it.copy(drawerLabelUseTheme = false, drawerLabelHighContrast = enabled)
    }
    fun setDrawerRememberPosition(enabled: Boolean) = updatePref { it.copy(drawerRememberPosition = enabled) }
    private fun pickContrastingFolderBorderHex(folderHex: Long?): Long {
        return when (folderHex) {
            0xFFF4F1EAL, 0xFFFFFFFFL -> 0xFF1F2220L
            else -> 0xFFFFFFFFL
        }
    }

    fun setDrawerFolderColorHex(hex: Long?, syncDrawerSearchBar: Boolean = false) = updatePref { prefs ->
        val isSolid = prefs.drawerFolderBackgroundEnabled &&
            prefs.drawerFolderBackgroundOpacity > 0.01f &&
            prefs.drawerFolderBackgroundBlurDp <= 0.5f
        val nextBorderHex = if (isSolid && prefs.drawerFolderShowBorder && hex != null && prefs.drawerFolderBorderColorHex == hex) {
            pickContrastingFolderBorderHex(hex)
        } else {
            prefs.drawerFolderBorderColorHex
        }
        prefs.copy(
            drawerCategorySearchSyncEnabled = false,
            drawerFolderColorHex = hex,
            drawerFolderBorderColorHex = nextBorderHex,
            drawerSearchBarColorHex = if (syncDrawerSearchBar) hex else prefs.drawerSearchBarColorHex,
            drawerSearchBarBorderColorHex = if (syncDrawerSearchBar) nextBorderHex else prefs.drawerSearchBarBorderColorHex
        )
    }
    fun setDrawerFolderSizeScale(scale: Float) = updatePref {
        it.copy(
            drawerFolderSizeScale = scale.coerceIn(
                com.example.model.MIN_DRAWER_FOLDER_SIZE_SCALE,
                com.example.model.MAX_DRAWER_FOLDER_SIZE_SCALE
            )
        )
    }
    fun setDrawerFolderPaddingDp(paddingDp: Int) = updatePref { it.copy(drawerFolderPaddingDp = paddingDp.coerceIn(2, 24)) }
    fun setDrawerFolderCornerRadiusDp(
        radiusDp: Int,
        syncDrawerSearchBar: Boolean = false,
        markCustomStyle: Boolean = true
    ) = updatePref(markCustomStyleIfChanged = markCustomStyle) { prefs ->
        val clampedPct = radiusDp.coerceIn(6, 50)
        val searchDp = (((clampedPct - 6) / 44f) * 36f).roundToInt().coerceIn(0, 36)
        prefs.copy(
            drawerCategorySearchSyncEnabled = false,
            drawerFolderCornerRadiusDp = clampedPct,
            drawerSearchBarCornerRadiusDp = if (syncDrawerSearchBar) searchDp else prefs.drawerSearchBarCornerRadiusDp
        )
    }
    fun setDrawerFolderBackgroundEnabled(enabled: Boolean, syncDrawerSearchBar: Boolean = false) = updatePref { prefs ->
        prefs.copy(
            drawerCategorySearchSyncEnabled = false,
            drawerFolderBackgroundEnabled = enabled,
            drawerSearchBarBackgroundEnabled = if (syncDrawerSearchBar) enabled else prefs.drawerSearchBarBackgroundEnabled
        )
    }
    fun setDrawerFolderCustomBackground(enabled: Boolean) = updatePref { prefs ->
        if (enabled) {
            prefs.copy(
                drawerCategorySearchSyncEnabled = false,
                drawerFolderCustomBackground = true,
                drawerFolderBackgroundEnabled = true,
                drawerFolderBackgroundOpacity = if (prefs.drawerFolderBackgroundOpacity < 0.05f) 0.35f else prefs.drawerFolderBackgroundOpacity
            )
        } else {
            prefs.copy(
                drawerCategorySearchSyncEnabled = false,
                drawerFolderCustomBackground = false,
                drawerFolderBackgroundEnabled = true,
                drawerFolderBackgroundOpacity = 0.35f,
                drawerFolderBackgroundBlurDp = 10f,
                drawerFolderShowBorder = true
            )
        }
    }
    fun setDrawerFolderBackgroundOpacity(opacity: Float, activateCustom: Boolean = false, syncDrawerSearchBar: Boolean = false) = updatePref { prefs ->
        val clamped = opacity.coerceIn(0f, 1f)
        prefs.copy(
            drawerCategorySearchSyncEnabled = false,
            drawerFolderBackgroundOpacity = clamped,
            drawerFolderCustomBackground = if (activateCustom) true else false,
            drawerFolderBackgroundEnabled = true,
            drawerSearchBarOpacity = if (syncDrawerSearchBar) clamped else prefs.drawerSearchBarOpacity,
            drawerSearchBarBackgroundEnabled = if (syncDrawerSearchBar) true else prefs.drawerSearchBarBackgroundEnabled
        )
    }
    fun setDrawerFolderBackgroundBlurDp(blur: Float, activateCustom: Boolean = false, syncDrawerSearchBar: Boolean = false) = updatePref { prefs ->
        val clamped = blur.coerceIn(0f, 24f)
        prefs.copy(
            drawerCategorySearchSyncEnabled = false,
            drawerFolderBackgroundBlurDp = clamped,
            drawerFolderCustomBackground = if (activateCustom) true else false,
            drawerFolderBackgroundEnabled = true,
            drawerSearchBarBlurDp = if (syncDrawerSearchBar) clamped else prefs.drawerSearchBarBlurDp,
            drawerSearchBarBackgroundEnabled = if (syncDrawerSearchBar) true else prefs.drawerSearchBarBackgroundEnabled
        )
    }
    fun setDrawerFolderShowBorder(
        showBorder: Boolean,
        syncDrawerSearchBar: Boolean = false,
        markCustomStyle: Boolean = true
    ) = updatePref(markCustomStyleIfChanged = markCustomStyle) { prefs ->
        val isSolid = prefs.drawerFolderBackgroundEnabled &&
            prefs.drawerFolderBackgroundOpacity > 0.01f &&
            prefs.drawerFolderBackgroundBlurDp <= 0.5f
        val nextBorderHex = if (showBorder && isSolid) {
            val currentBorder = prefs.drawerFolderBorderColorHex
            if (currentBorder == null || currentBorder == prefs.drawerFolderColorHex) {
                pickContrastingFolderBorderHex(prefs.drawerFolderColorHex)
            } else {
                currentBorder
            }
        } else {
            prefs.drawerFolderBorderColorHex
        }
        prefs.copy(
            drawerCategorySearchSyncEnabled = false,
            drawerFolderShowBorder = showBorder,
            drawerFolderBorderColorHex = nextBorderHex,
            drawerSearchBarShowBorder = if (syncDrawerSearchBar) showBorder else prefs.drawerSearchBarShowBorder,
            drawerSearchBarBorderColorHex = if (syncDrawerSearchBar) nextBorderHex else prefs.drawerSearchBarBorderColorHex
        )
    }
    fun setDrawerFolderBorderColorHex(hex: Long?, syncDrawerSearchBar: Boolean = false) = updatePref { prefs ->
        val isSolid = prefs.drawerFolderBackgroundEnabled &&
            prefs.drawerFolderBackgroundOpacity > 0.01f &&
            prefs.drawerFolderBackgroundBlurDp <= 0.5f
        if (isSolid && hex != null && hex == prefs.drawerFolderColorHex) {
            prefs
        } else {
            prefs.copy(
                drawerCategorySearchSyncEnabled = false,
                drawerFolderBorderColorHex = hex,
                drawerSearchBarBorderColorHex = if (syncDrawerSearchBar) hex else prefs.drawerSearchBarBorderColorHex
            )
        }
    }
    fun setDrawerFolderBorderWidthDp(widthDp: Float, syncDrawerSearchBar: Boolean = false) = updatePref { prefs ->
        val clamped = widthDp.coerceIn(0.5f, 5f)
        prefs.copy(
            drawerCategorySearchSyncEnabled = false,
            drawerFolderBorderWidthDp = clamped,
            drawerSearchBarBorderWidthDp = if (syncDrawerSearchBar) clamped else prefs.drawerSearchBarBorderWidthDp
        )
    }
    fun applyDrawerFolderStylePreset(
        backgroundEnabled: Boolean,
        opacity: Float,
        blurDp: Float,
        showBorder: Boolean,
        colorHex: Long? = null,
        updateColor: Boolean = false
    ) = updatePref { prefs ->
        val nextColorHex = if (updateColor) colorHex else prefs.drawerFolderColorHex
        val clampedOpacity = opacity.coerceIn(0f, 1f)
        val clampedBlur = blurDp.coerceIn(0f, 24f)
        val isSolid = backgroundEnabled && clampedOpacity > 0.01f && clampedBlur <= 0.5f
        val nextBorderHex = if (isSolid && showBorder) {
            val currentBorder = prefs.drawerFolderBorderColorHex
            if (currentBorder == null || currentBorder == nextColorHex) {
                pickContrastingFolderBorderHex(nextColorHex)
            } else {
                currentBorder
            }
        } else {
            prefs.drawerFolderBorderColorHex
        }
        prefs.copy(
            drawerCategorySearchSyncEnabled = false,
            drawerFolderCustomBackground = false,
            drawerFolderBackgroundEnabled = backgroundEnabled,
            drawerFolderColorHex = nextColorHex,
            drawerFolderBackgroundOpacity = clampedOpacity,
            drawerFolderBackgroundBlurDp = clampedBlur,
            drawerFolderShowBorder = showBorder,
            drawerFolderBorderColorHex = nextBorderHex,
            drawerSearchBarBackgroundEnabled = backgroundEnabled,
            drawerSearchBarColorHex = nextColorHex,
            drawerSearchBarOpacity = clampedOpacity,
            drawerSearchBarBlurDp = clampedBlur,
            drawerSearchBarShowBorder = showBorder,
            drawerSearchBarBorderColorHex = nextBorderHex
        )
    }
    fun applyFolderDesignPreset(
        backgroundEnabled: Boolean,
        opacity: Float,
        blurDp: Float,
        cornerRadiusPct: Int? = null,
        showBorder: Boolean,
        colorHex: Long? = null,
        updateColor: Boolean = false
    ) = updatePref { prefs ->
        val nextColorHex = if (updateColor) colorHex else prefs.drawerFolderColorHex
        val isSolid = backgroundEnabled && opacity > 0.01f && blurDp <= 0.5f
        val nextBorderHex = if (isSolid && showBorder) {
            val currentBorder = prefs.drawerFolderBorderColorHex
            if (currentBorder == null || currentBorder == nextColorHex) {
                pickContrastingFolderBorderHex(nextColorHex)
            } else {
                currentBorder
            }
        } else {
            prefs.drawerFolderBorderColorHex
        }
        prefs.copy(
            drawerCategorySearchSyncEnabled = false,
            drawerFolderCustomBackground = false,
            drawerFolderBackgroundEnabled = backgroundEnabled,
            drawerFolderColorHex = nextColorHex,
            drawerFolderBackgroundOpacity = opacity.coerceIn(0f, 1f),
            drawerFolderBackgroundBlurDp = blurDp.coerceIn(0f, 24f),
            drawerFolderCornerRadiusDp = cornerRadiusPct?.coerceIn(6, 50) ?: prefs.drawerFolderCornerRadiusDp,
            drawerFolderShowBorder = showBorder,
            drawerFolderBorderColorHex = nextBorderHex
        )
    }

    // Drawer Search Bar individual customization (touch-and-hold popup in App Drawer)
    fun setDrawerSearchBarBackgroundEnabled(enabled: Boolean) = updatePref { prefs ->
        prefs.copy(
            drawerCategorySearchSyncEnabled = false,
            drawerSearchBarBackgroundEnabled = enabled
        )
    }
    fun setDrawerSearchBarColorHex(hex: Long?) = updatePref { prefs ->
        prefs.copy(
            drawerCategorySearchSyncEnabled = false,
            drawerSearchBarColorHex = hex
        )
    }
    fun setDrawerSearchBarOpacity(opacity: Float) = updatePref { prefs ->
        prefs.copy(
            drawerCategorySearchSyncEnabled = false,
            drawerSearchBarOpacity = opacity.coerceIn(0f, 1f)
        )
    }
    fun setDrawerSearchBarBlurDp(blurDp: Float) = updatePref { prefs ->
        prefs.copy(
            drawerCategorySearchSyncEnabled = false,
            drawerSearchBarBlurDp = blurDp.coerceIn(0f, 24f)
        )
    }
    fun setDrawerSearchBarCornerRadiusDp(radiusDp: Int) = updatePref { prefs ->
        prefs.copy(
            drawerCategorySearchSyncEnabled = false,
            drawerSearchBarCornerRadiusDp = radiusDp.coerceIn(0, 36)
        )
    }
    fun setDrawerSearchBarShowBorder(showBorder: Boolean) = updatePref { prefs ->
        prefs.copy(
            drawerCategorySearchSyncEnabled = false,
            drawerSearchBarShowBorder = showBorder
        )
    }
    fun setDrawerSearchBarBorderColorHex(hex: Long?) = updatePref { prefs ->
        prefs.copy(
            drawerCategorySearchSyncEnabled = false,
            drawerSearchBarBorderColorHex = hex
        )
    }
    fun setDrawerSearchBarBorderWidthDp(widthDp: Float) = updatePref { prefs ->
        prefs.copy(
            drawerCategorySearchSyncEnabled = false,
            drawerSearchBarBorderWidthDp = widthDp.coerceIn(0.5f, 5f)
        )
    }
    fun applyDrawerSearchBarDesignPreset(
        backgroundEnabled: Boolean,
        opacity: Float,
        blurDp: Float,
        cornerRadiusDp: Int,
        showBorder: Boolean,
        colorHex: Long? = null,
        updateColor: Boolean = false
    ) = updatePref { prefs ->
        prefs.copy(
            drawerCategorySearchSyncEnabled = false,
            drawerSearchBarBackgroundEnabled = backgroundEnabled,
            drawerSearchBarColorHex = if (updateColor) colorHex else prefs.drawerSearchBarColorHex,
            drawerSearchBarOpacity = opacity.coerceIn(0f, 1f),
            drawerSearchBarBlurDp = blurDp.coerceIn(0f, 24f),
            drawerSearchBarCornerRadiusDp = cornerRadiusDp.coerceIn(0, 36),
            drawerSearchBarShowBorder = showBorder
        )
    }
    fun resetDrawerSearchBarStyle() = updatePref { prefs ->
        val d = LauncherPreferences()
        prefs.copy(
            drawerCategorySearchSyncEnabled = false,
            drawerSearchBarBackgroundEnabled = d.drawerSearchBarBackgroundEnabled,
            drawerSearchBarColorHex = d.drawerSearchBarColorHex,
            drawerSearchBarOpacity = d.drawerSearchBarOpacity,
            drawerSearchBarBlurDp = d.drawerSearchBarBlurDp,
            drawerSearchBarCornerRadiusDp = d.drawerSearchBarCornerRadiusDp,
            drawerSearchBarShowBorder = d.drawerSearchBarShowBorder,
            drawerSearchBarBorderColorHex = d.drawerSearchBarBorderColorHex,
            drawerSearchBarBorderWidthDp = d.drawerSearchBarBorderWidthDp
        )
    }

    fun setNavAndPageDotsAutoInvert(enabled: Boolean) = updatePref {
        it.copy(
            navAndPageDotsAutoInvert = enabled,
            navAndPageDotsColorHex = if (!enabled && it.navAndPageDotsColorHex == null) 0xFFFFFFFFL else it.navAndPageDotsColorHex
        )
    }
    fun setNavAndPageDotsColorHex(hex: Long?) = updatePref {
        it.copy(
            navAndPageDotsAutoInvert = (hex == null),
            navAndPageDotsColorHex = hex
        )
    }
    fun resetDrawerFolderStyle(syncDrawerSearchBar: Boolean = false) = updatePref {
        val d = LauncherPreferences()
        it.copy(
            drawerCategorySearchSyncEnabled = false,
            drawerFolderColorHex = d.drawerFolderColorHex,
            drawerFolderSizeScale = d.drawerFolderSizeScale,
            drawerFolderPaddingDp = d.drawerFolderPaddingDp,
            drawerFolderCornerRadiusDp = d.drawerFolderCornerRadiusDp,
            drawerFolderCustomBackground = d.drawerFolderCustomBackground,
            drawerFolderBackgroundEnabled = d.drawerFolderBackgroundEnabled,
            drawerFolderBackgroundOpacity = d.drawerFolderBackgroundOpacity,
            drawerFolderBackgroundBlurDp = d.drawerFolderBackgroundBlurDp,
            drawerFolderShowBorder = d.drawerFolderShowBorder,
            drawerFolderBorderColorHex = d.drawerFolderBorderColorHex,
            drawerFolderBorderWidthDp = d.drawerFolderBorderWidthDp,
            drawerSearchBarBackgroundEnabled = if (syncDrawerSearchBar) d.drawerSearchBarBackgroundEnabled else it.drawerSearchBarBackgroundEnabled,
            drawerSearchBarColorHex = if (syncDrawerSearchBar) d.drawerSearchBarColorHex else it.drawerSearchBarColorHex,
            drawerSearchBarOpacity = if (syncDrawerSearchBar) d.drawerSearchBarOpacity else it.drawerSearchBarOpacity,
            drawerSearchBarBlurDp = if (syncDrawerSearchBar) d.drawerSearchBarBlurDp else it.drawerSearchBarBlurDp,
            drawerSearchBarCornerRadiusDp = if (syncDrawerSearchBar) d.drawerSearchBarCornerRadiusDp else it.drawerSearchBarCornerRadiusDp,
            drawerSearchBarShowBorder = if (syncDrawerSearchBar) d.drawerSearchBarShowBorder else it.drawerSearchBarShowBorder,
            drawerSearchBarBorderColorHex = if (syncDrawerSearchBar) d.drawerSearchBarBorderColorHex else it.drawerSearchBarBorderColorHex,
            drawerSearchBarBorderWidthDp = if (syncDrawerSearchBar) d.drawerSearchBarBorderWidthDp else it.drawerSearchBarBorderWidthDp,
            homeFolders = it.homeFolders.mapValues { (_, f) -> f.copy(colorHex = null) },
            drawerFolders = it.drawerFolders.map { f -> f.copy(colorHex = null) }
        )
    }

    // Selected Category Folder Modal Background settings
    fun setDrawerCategoryBgEnabled(enabled: Boolean) = updatePref {
        it.copy(drawerCategoryBgEnabled = enabled, drawerCategoryBgUseWallpaper = false)
    }
    fun setDrawerCategoryBgUseWallpaper(useWallpaper: Boolean) = updatePref {
        it.copy(
            drawerCategoryBgUseWallpaper = useWallpaper,
            drawerCategoryBgEnabled = true
        )
    }
    fun setDrawerCategoryBgCustomWallpaperUri(uri: String?) = updatePref {
        it.copy(
            drawerCategoryBgCustomWallpaperUri = uri,
            drawerCategoryBgUseWallpaper = if (uri != null) true else it.drawerCategoryBgUseWallpaper,
            drawerCategoryBgEnabled = true
        )
    }
    fun setDrawerCategoryBgColorHex(hex: Long?) = updatePref {
        it.copy(drawerCategoryBgColorHex = hex, drawerCategoryBgEnabled = true)
    }
    fun setDrawerCategoryBgOpacity(opacity: Float) = updatePref {
        it.copy(drawerCategoryBgOpacity = opacity.coerceIn(0f, 1f), drawerCategoryBgEnabled = true)
    }
    fun setDrawerCategoryBgBlurDp(blurDp: Float) = updatePref {
        it.copy(drawerCategoryBgBlurDp = blurDp.coerceIn(0f, 24f), drawerCategoryBgEnabled = true)
    }
    fun applyDrawerCategoryBgPreset(
        backgroundEnabled: Boolean,
        useWallpaper: Boolean,
        opacity: Float,
        blurDp: Float
    ) = updatePref {
        it.copy(
            drawerCategoryBgEnabled = backgroundEnabled,
            drawerCategoryBgUseWallpaper = useWallpaper,
            drawerCategoryBgOpacity = opacity.coerceIn(0f, 1f),
            drawerCategoryBgBlurDp = blurDp.coerceIn(0f, 24f)
        )
    }
    fun resetDrawerCategoryBgStyle() = updatePref {
        val d = LauncherPreferences()
        it.copy(
            drawerCategoryBgEnabled = d.drawerCategoryBgEnabled,
            drawerCategoryBgUseWallpaper = d.drawerCategoryBgUseWallpaper,
            drawerCategoryBgCustomWallpaperUri = d.drawerCategoryBgCustomWallpaperUri,
            drawerCategoryBgColorHex = d.drawerCategoryBgColorHex,
            drawerCategoryBgOpacity = d.drawerCategoryBgOpacity,
            drawerCategoryBgBlurDp = d.drawerCategoryBgBlurDp
        )
    }

    // Fullscreen Home Folder Background & Preset settings
    fun setFullscreenFolderBackgroundEnabled(enabled: Boolean) = updatePref {
        it.copy(
            fullscreenFolderBackgroundEnabled = enabled,
            fullscreenFolderUseWallpaper = if (!enabled) false else it.fullscreenFolderUseWallpaper
        )
    }
    fun setFullscreenFolderUseWallpaper(useWallpaper: Boolean) = updatePref {
        it.copy(
            fullscreenFolderUseWallpaper = useWallpaper,
            fullscreenFolderBackgroundEnabled = true
        )
    }
    fun setFullscreenFolderColorHex(hex: Long?) = updatePref {
        it.copy(fullscreenFolderColorHex = hex)
    }
    fun setFullscreenFolderBackgroundOpacity(opacity: Float) = updatePref {
        it.copy(fullscreenFolderBackgroundOpacity = opacity.coerceIn(0f, 1f), fullscreenFolderBackgroundEnabled = true)
    }
    fun setFullscreenFolderBackgroundBlurDp(blurDp: Float) = updatePref {
        it.copy(fullscreenFolderBackgroundBlurDp = blurDp.coerceIn(0f, 24f), fullscreenFolderBackgroundEnabled = true)
    }
    fun setFullscreenFolderCornerRadiusDp(radiusDp: Int) = updatePref {
        it.copy(fullscreenFolderCornerRadiusDp = radiusDp.coerceIn(0, 36))
    }
    fun setFullscreenFolderShowBorder(showBorder: Boolean) = updatePref { prefs ->
        val isSolid = prefs.fullscreenFolderBackgroundEnabled &&
            !prefs.fullscreenFolderUseWallpaper &&
            prefs.fullscreenFolderBackgroundBlurDp <= 0.5f &&
            prefs.fullscreenFolderBackgroundOpacity > 0.01f
        val nextBorderHex = if (showBorder && isSolid) {
            val currentBorder = prefs.fullscreenFolderBorderColorHex
            if (currentBorder == null || currentBorder == prefs.fullscreenFolderColorHex) {
                pickContrastingFolderBorderHex(prefs.fullscreenFolderColorHex)
            } else {
                currentBorder
            }
        } else {
            prefs.fullscreenFolderBorderColorHex
        }
        prefs.copy(
            fullscreenFolderShowBorder = showBorder,
            fullscreenFolderBorderColorHex = nextBorderHex
        )
    }
    fun setFullscreenFolderBorderColorHex(hex: Long?) = updatePref { prefs ->
        val isSolid = prefs.fullscreenFolderBackgroundEnabled &&
            !prefs.fullscreenFolderUseWallpaper &&
            prefs.fullscreenFolderBackgroundBlurDp <= 0.5f &&
            prefs.fullscreenFolderBackgroundOpacity > 0.01f
        if (isSolid && hex != null && hex == prefs.fullscreenFolderColorHex) {
            prefs
        } else {
            prefs.copy(fullscreenFolderBorderColorHex = hex)
        }
    }
    fun setFullscreenFolderBorderWidthDp(widthDp: Float) = updatePref {
        it.copy(fullscreenFolderBorderWidthDp = widthDp.coerceIn(0.5f, 5f))
    }
    fun applyFullscreenFolderDesignPreset(
        backgroundEnabled: Boolean,
        useWallpaper: Boolean,
        opacity: Float,
        blurDp: Float,
        cornerRadiusDp: Int,
        showBorder: Boolean
    ) = updatePref { prefs ->
        val isSolid = backgroundEnabled && !useWallpaper && blurDp <= 0.5f && opacity > 0.01f
        val nextBorderHex = if (isSolid && showBorder) {
            val currentBorder = prefs.fullscreenFolderBorderColorHex
            if (currentBorder == null || currentBorder == prefs.fullscreenFolderColorHex) {
                pickContrastingFolderBorderHex(prefs.fullscreenFolderColorHex)
            } else {
                currentBorder
            }
        } else {
            prefs.fullscreenFolderBorderColorHex
        }
        prefs.copy(
            fullscreenFolderBackgroundEnabled = backgroundEnabled,
            fullscreenFolderUseWallpaper = useWallpaper,
            fullscreenFolderBackgroundOpacity = opacity.coerceIn(0f, 1f),
            fullscreenFolderBackgroundBlurDp = blurDp.coerceIn(0f, 24f),
            fullscreenFolderCornerRadiusDp = cornerRadiusDp.coerceIn(0, 36),
            fullscreenFolderShowBorder = showBorder,
            fullscreenFolderBorderColorHex = nextBorderHex
        )
    }
    fun resetFullscreenFolderStyle() = updatePref {
        val d = LauncherPreferences()
        it.copy(
            fullscreenFolderBackgroundEnabled = d.fullscreenFolderBackgroundEnabled,
            fullscreenFolderUseWallpaper = d.fullscreenFolderUseWallpaper,
            fullscreenFolderColorHex = d.fullscreenFolderColorHex,
            fullscreenFolderBackgroundOpacity = d.fullscreenFolderBackgroundOpacity,
            fullscreenFolderBackgroundBlurDp = d.fullscreenFolderBackgroundBlurDp,
            fullscreenFolderCornerRadiusDp = d.fullscreenFolderCornerRadiusDp,
            fullscreenFolderShowBorder = d.fullscreenFolderShowBorder,
            fullscreenFolderBorderColorHex = d.fullscreenFolderBorderColorHex,
            fullscreenFolderBorderWidthDp = d.fullscreenFolderBorderWidthDp
        )
    }

    fun setDrawerLayoutMode(mode: DrawerLayoutMode) = updatePref { prefs ->
        if (mode == DrawerLayoutMode.MINIMAL_LIST) {
            prefs.copy(
                drawerLayoutMode = mode,
                drawerScrollDirection = DrawerScrollDirection.VERTICAL,
                showAppLabelsDrawer = true
            )
        } else {
            prefs.copy(drawerLayoutMode = mode)
        }
    }
    fun setDrawerScrollDirection(direction: DrawerScrollDirection) = updatePref { prefs ->
        val safeDirection = if (prefs.drawerLayoutMode == DrawerLayoutMode.MINIMAL_LIST) {
            DrawerScrollDirection.VERTICAL
        } else {
            direction
        }
        prefs.copy(drawerScrollDirection = safeDirection)
    }
    fun setDrawerGridColumns(cols: Int) = updatePref {
        it.copy(drawerGridColumns = com.example.model.normalizeDrawerColumns(cols))
    }
    fun setDrawerIconSizeDp(size: Int) = updatePref { it.copy(drawerIconSizeDp = size.coerceIn(36, 84)) }
    fun setDrawerPaddingDp(paddingDp: Int) = updatePref { it.copy(drawerPaddingDp = paddingDp.coerceIn(0, 32)) }
    fun setDrawerSearchAtBottom(bottom: Boolean) = updatePref { it.copy(drawerSearchAtBottom = bottom) }
    fun setSwipeUpAction(binding: GestureBinding) = updatePref { it.copy(swipeUpAction = binding) }
    fun setSwipeDownAction(binding: GestureBinding) = updatePref { it.copy(swipeDownAction = binding) }
    fun setSwipeRightAction(binding: GestureBinding) = updatePref { it.copy(swipeRightAction = binding) }
    fun setDoubleTapAction(binding: GestureBinding) = updatePref { it.copy(doubleTapAction = binding) }
    fun setTwoFingerSwipeUpAction(binding: GestureBinding) = updatePref { it.copy(twoFingerSwipeUpAction = binding) }
    fun setTwoFingerSwipeDownAction(binding: GestureBinding) = updatePref { it.copy(twoFingerSwipeDownAction = binding) }
    fun setPinchInAction(binding: GestureBinding) = updatePref { it.copy(pinchInAction = binding) }
    fun setPinchOutAction(binding: GestureBinding) = updatePref { it.copy(pinchOutAction = binding) }

    fun recordGoogleSearch(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        updatePref { prefs ->
            val updated = buildList {
                add(clean)
                prefs.googleSearchHistory
                    .filterNot { it.equals(clean, ignoreCase = true) }
                    .take(14)
                    .forEach { add(it) }
            }
            prefs.copy(googleSearchHistory = updated)
        }
    }

    fun removeGoogleSearchHistoryItem(query: String) {
        updatePref { prefs ->
            prefs.copy(
                googleSearchHistory = prefs.googleSearchHistory.filterNot {
                    it.equals(query, ignoreCase = true)
                }
            )
        }
    }

    fun clearGoogleSearchHistory() {
        updatePref { it.copy(googleSearchHistory = emptyList()) }
    }

    fun resetAppearanceDefaults() {
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                LauncherPreferences(
                    pinnedHomeKeys = prefs.pinnedHomeKeys,
                    homePages = prefs.effectiveHomePages,
                    homeFolders = prefs.homeFolders,
                    drawerFolders = prefs.drawerFolders,
                    drawerFoldersCustomized = prefs.drawerFoldersCustomized,
                    drawerRecentCategoryHidden = prefs.drawerRecentCategoryHidden,
                    feedPluginEnabled = prefs.feedPluginEnabled,
                    defaultHomePageIndex = prefs.safeDefaultHomePageIndex,
                    dockKeys = prefs.dockKeys,
                    hiddenKeys = prefs.hiddenKeys,
                    widgets = prefs.widgets,
                    quickNoteText = prefs.quickNoteText,
                    googleSearchHistory = prefs.googleSearchHistory,
                    initializedDefaults = prefs.initializedDefaults,
                    clockWidgetSeeded = prefs.clockWidgetSeeded
                )
            }
        }
    }

    fun syncAllBackgrounds() = updatePref { prefs ->
        applyBackgroundToAllElements(
            prefs = prefs,
            backgroundEnabled = prefs.dockBackgroundEnabled,
            backgroundColorHex = prefs.dockBackgroundColorHex,
            backgroundOpacity = prefs.dockBackgroundOpacity,
            backgroundBlurDp = prefs.dockBackgroundBlurDp,
            syncEnabled = false,
            cornerRadiusDp = prefs.dockCornerRadiusDp,
            showBorder = prefs.dockShowBorder,
            borderColorHex = prefs.dockBorderColorHex,
            updateBorderColor = true,
            borderWidthDp = prefs.dockBorderWidthDp
        )
    }

    fun moveWidgetToPage(widgetId: String, targetPage: Int) = updatePref { prefs ->
        val safePage = targetPage.coerceIn(0, prefs.effectiveHomePages.lastIndex)
        val cols = prefs.gridColumns.coerceIn(3, 8)
        val rows = prefs.gridRows.coerceIn(4, 8)
        prefs.copy(
            widgets = prefs.widgets.map { w ->
                if (w.id == widgetId) {
                    val safeCol = w.cellCol.coerceIn(0, (cols - w.colSpan).coerceAtLeast(0))
                    val safeRow = w.cellRow.coerceIn(0, (rows - w.rowSpan).coerceAtLeast(0))
                    w.copy(pageIndex = safePage, cellCol = safeCol, cellRow = safeRow)
                } else {
                    w
                }
            }
        )
    }

    /**
     * Moves a widget to (targetPage, targetCol, targetRow) during drag-and-drop.
     * Supports both same-page repositioning and cross-page dragging; if the exact dropped cell
     * overlaps another widget on a different target page, automatically finds the closest
     * non-overlapping cell on that page and displaces any apps underneath.
     */
    fun moveWidgetToGridPosition(
        widgetId: String,
        targetPage: Int,
        targetCol: Int,
        targetRow: Int
    ) {
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                val targetWidget = prefs.widgets.firstOrNull { it.id == widgetId } ?: return@update prefs
                val cols = prefs.gridColumns.coerceIn(3, 8)
                val rows = prefs.gridRows.coerceIn(4, 8)
                val safePage = targetPage.coerceIn(0, prefs.effectiveHomePages.lastIndex)
                val spanCols = targetWidget.colSpan.coerceIn(1, cols)
                val spanRows = targetWidget.rowSpan.coerceIn(1, rows)
                val maxCol = (cols - spanCols).coerceAtLeast(0)
                val maxRow = (rows - spanRows).coerceAtLeast(0)
                val desiredCol = targetCol.coerceIn(0, maxCol)
                val desiredRow = targetRow.coerceIn(0, maxRow)

                val pageOthers = prefs.widgets.filter { it.id != widgetId && it.pageIndex == safePage }
                fun isFree(col: Int, row: Int): Boolean =
                    pageOthers.none { other -> other.overlapsRect(col, row, spanCols, spanRows, cols, rows) }

                val resolvedCell: Pair<Int, Int>? = if (isFree(desiredCol, desiredRow)) {
                    desiredCol to desiredRow
                } else if (safePage != targetWidget.pageIndex) {
                    // Cross-page drop: find the nearest free cell on the target page
                    buildList {
                        for (r in 0..maxRow) {
                            for (c in 0..maxCol) {
                                if (isFree(c, r)) add(c to r)
                            }
                        }
                    }.minByOrNull { (c, r) ->
                        val dc = c - desiredCol
                        val dr = r - desiredRow
                        dc * dc + dr * dr
                    }
                } else {
                    null
                }

                val (finalCol, finalRow) = resolvedCell ?: return@update prefs
                val updatedWidgets = prefs.widgets.map { w ->
                    if (w.id == widgetId) {
                        w.copy(
                            pageIndex = safePage,
                            cellCol = finalCol,
                            cellRow = finalRow,
                            colSpan = spanCols,
                            rowSpan = spanRows,
                            widthFraction = (spanCols.toFloat() / cols.toFloat()).coerceIn(0.20f, 1f),
                            heightDp = (spanRows * 84).coerceIn(72, 460)
                        )
                    } else w
                }
                val pages = prefs.effectiveHomePages.map { it.toMutableList() }.toMutableList()
                displaceAppsUnderWidget(safePage, finalCol, finalRow, spanCols, spanRows, cols, rows, pages, updatedWidgets)
                val trimmedPages = pages.map { trimTrailingBlankSlots(it) }
                prefs.copy(
                    widgets = updatedWidgets,
                    homePages = trimmedPages,
                    pinnedHomeKeys = trimmedPages.first()
                )
            }
        }
    }

    private fun hasUniversalManagedStyleChanged(
        before: LauncherPreferences,
        after: LauncherPreferences
    ): Boolean {
        if (before === after) return false
        if (before.themeMode != after.themeMode ||
            before.accentPalette != after.accentPalette ||
            before.dynamicColorEnabled != after.dynamicColorEnabled ||
            before.typographyPreset != after.typographyPreset ||
            before.themeHideText != after.themeHideText ||
            before.themeTextSizeSp != after.themeTextSizeSp ||
            before.themeTextBold != after.themeTextBold ||
            before.themeTextShadowEnabled != after.themeTextShadowEnabled ||
            before.themeTextHighContrast != after.themeTextHighContrast ||
            before.themeTextColorHex != after.themeTextColorHex ||
            before.showAppLabelsHome != after.showAppLabelsHome ||
            before.showDockLabels != after.showDockLabels ||
            before.showSearchBarLabels != after.showSearchBarLabels ||
            before.showAppLabelsDrawer != after.showAppLabelsDrawer ||
            before.iconLabelUseTheme != after.iconLabelUseTheme ||
            before.iconLabelFontPreset != after.iconLabelFontPreset ||
            before.iconLabelSizeSp != after.iconLabelSizeSp ||
            before.iconLabelBold != after.iconLabelBold ||
            before.iconLabelShadowEnabled != after.iconLabelShadowEnabled ||
            before.iconLabelHighContrast != after.iconLabelHighContrast ||
            before.iconLabelColorHex != after.iconLabelColorHex ||
            before.drawerLabelUseTheme != after.drawerLabelUseTheme ||
            before.drawerLabelFontPreset != after.drawerLabelFontPreset ||
            before.drawerLabelSizeSp != after.drawerLabelSizeSp ||
            before.drawerLabelBold != after.drawerLabelBold ||
            before.drawerLabelShadowEnabled != after.drawerLabelShadowEnabled ||
            before.drawerLabelHighContrast != after.drawerLabelHighContrast ||
            before.drawerLabelColorHex != after.drawerLabelColorHex ||
            before.dockStyle != after.dockStyle ||
            before.dockBackgroundEnabled != after.dockBackgroundEnabled ||
            before.dockBackgroundColorHex != after.dockBackgroundColorHex ||
            before.dockBackgroundOpacity != after.dockBackgroundOpacity ||
            before.dockBackgroundBlurDp != after.dockBackgroundBlurDp ||
            before.dockCornerRadiusDp != after.dockCornerRadiusDp ||
            before.dockShowBorder != after.dockShowBorder ||
            before.dockBorderColorHex != after.dockBorderColorHex ||
            before.dockBorderWidthDp != after.dockBorderWidthDp ||
            before.navAndPageDotsColorHex != after.navAndPageDotsColorHex ||
            before.navAndPageDotsAutoInvert != after.navAndPageDotsAutoInvert ||
            before.searchBarMatchDock != after.searchBarMatchDock ||
            before.searchBarBackgroundEnabled != after.searchBarBackgroundEnabled ||
            before.searchBarColorHex != after.searchBarColorHex ||
            before.searchBarOpacity != after.searchBarOpacity ||
            before.searchBarBlurDp != after.searchBarBlurDp ||
            before.searchBarCornerRadiusDp != after.searchBarCornerRadiusDp ||
            before.searchBarShowBorder != after.searchBarShowBorder ||
            before.searchBarBorderColorHex != after.searchBarBorderColorHex ||
            before.searchBarBorderWidthDp != after.searchBarBorderWidthDp ||
            before.drawerSearchBarBackgroundEnabled != after.drawerSearchBarBackgroundEnabled ||
            before.drawerSearchBarColorHex != after.drawerSearchBarColorHex ||
            before.drawerSearchBarOpacity != after.drawerSearchBarOpacity ||
            before.drawerSearchBarBlurDp != after.drawerSearchBarBlurDp ||
            before.drawerSearchBarCornerRadiusDp != after.drawerSearchBarCornerRadiusDp ||
            before.drawerSearchBarShowBorder != after.drawerSearchBarShowBorder ||
            before.drawerSearchBarBorderColorHex != after.drawerSearchBarBorderColorHex ||
            before.drawerSearchBarBorderWidthDp != after.drawerSearchBarBorderWidthDp ||
            before.clockBackgroundEnabled != after.clockBackgroundEnabled ||
            before.clockBackgroundColorHex != after.clockBackgroundColorHex ||
            before.clockBackgroundOpacity != after.clockBackgroundOpacity ||
            before.clockBackgroundBlurDp != after.clockBackgroundBlurDp ||
            before.widgetCornerRadiusDp != after.widgetCornerRadiusDp ||
            before.widgetShowBorder != after.widgetShowBorder ||
            before.widgetBorderColorHex != after.widgetBorderColorHex ||
            before.widgetBorderWidthDp != after.widgetBorderWidthDp ||
            before.drawerFolderBackgroundEnabled != after.drawerFolderBackgroundEnabled ||
            before.drawerFolderColorHex != after.drawerFolderColorHex ||
            before.drawerFolderBackgroundOpacity != after.drawerFolderBackgroundOpacity ||
            before.drawerFolderBackgroundBlurDp != after.drawerFolderBackgroundBlurDp ||
            before.drawerFolderCornerRadiusDp != after.drawerFolderCornerRadiusDp ||
            before.drawerFolderShowBorder != after.drawerFolderShowBorder ||
            before.drawerFolderBorderColorHex != after.drawerFolderBorderColorHex ||
            before.drawerFolderBorderWidthDp != after.drawerFolderBorderWidthDp ||
            before.drawerBackgroundEnabled != after.drawerBackgroundEnabled ||
            before.drawerBackgroundColorHex != after.drawerBackgroundColorHex ||
            before.drawerBackgroundOpacity != after.drawerBackgroundOpacity ||
            before.drawerBackgroundBlurDp != after.drawerBackgroundBlurDp ||
            before.drawerCategoryBgEnabled != after.drawerCategoryBgEnabled ||
            before.drawerCategoryBgUseWallpaper != after.drawerCategoryBgUseWallpaper ||
            before.drawerCategoryBgColorHex != after.drawerCategoryBgColorHex ||
            before.drawerCategoryBgOpacity != after.drawerCategoryBgOpacity ||
            before.drawerCategoryBgBlurDp != after.drawerCategoryBgBlurDp ||
            (before.activeSectionPresets != after.activeSectionPresets && after.activeSectionPresets.isNotEmpty())
        ) {
            return true
        }
        val beforeWidgetsById = before.widgets.associateBy { it.id }
        return after.widgets.any { afterWidget ->
            val beforeWidget = beforeWidgetsById[afterWidget.id] ?: return@any false
            beforeWidget.backgroundEnabled != afterWidget.backgroundEnabled ||
                beforeWidget.backgroundColorHex != afterWidget.backgroundColorHex ||
                beforeWidget.backgroundOpacity != afterWidget.backgroundOpacity ||
                beforeWidget.backgroundBlurDp != afterWidget.backgroundBlurDp ||
                beforeWidget.cornerRadiusDp != afterWidget.cornerRadiusDp ||
                beforeWidget.showBorder != afterWidget.showBorder ||
                beforeWidget.borderColorHex != afterWidget.borderColorHex ||
                beforeWidget.borderWidthDp != afterWidget.borderWidthDp ||
                beforeWidget.fontPreset != afterWidget.fontPreset ||
                beforeWidget.textColorHex != afterWidget.textColorHex
        }
    }

    private fun updatePref(
        markCustomStyleIfChanged: Boolean = true,
        transform: (LauncherPreferences) -> LauncherPreferences
    ) {
        viewModelScope.launch {
            preferencesRepository.update { current ->
                val next = transform(current)
                if (markCustomStyleIfChanged &&
                    !next.universalThemeCustomStylesDirty &&
                    hasUniversalManagedStyleChanged(current, next)
                ) {
                    next.copy(universalThemeCustomStylesDirty = true)
                } else {
                    next
                }
            }
        }
    }

    fun saveConfigProfile(name: String, onResult: (ConfigProfile?) -> Unit = {}) {
        viewModelScope.launch {
            val saved = runCatching { preferencesRepository.saveConfigProfile(name) }.getOrNull()
            onResult(saved)
        }
    }

    fun overwriteConfigProfile(profileId: String, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val updated = runCatching { preferencesRepository.overwriteConfigProfile(profileId) }
                .getOrDefault(false)
            onResult(updated)
        }
    }

    fun applyConfigProfile(profileId: String, onResult: (Result<String>) -> Unit = {}) {
        viewModelScope.launch {
            val result = preferencesRepository.applyConfigProfile(profileId)
            onResult(result)
        }
    }

    fun deleteConfigProfile(profileId: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching { preferencesRepository.deleteConfigProfile(profileId) }
            onComplete()
        }
    }

    fun saveCustomTheme(name: String, onResult: (SavedCustomTheme?) -> Unit = {}) {
        viewModelScope.launch {
            val saved = runCatching { preferencesRepository.saveCustomTheme(name) }.getOrNull()
            onResult(saved)
        }
    }

    fun overwriteCustomTheme(themeId: String, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val updated = runCatching { preferencesRepository.overwriteCustomTheme(themeId) }
                .getOrDefault(false)
            onResult(updated)
        }
    }

    fun applyCustomTheme(themeId: String, onResult: (Result<String>) -> Unit = {}) {
        viewModelScope.launch {
            val result = preferencesRepository.applyCustomTheme(themeId)
            onResult(result)
        }
    }

    fun deleteCustomTheme(themeId: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching { preferencesRepository.deleteCustomTheme(themeId) }
            onComplete()
        }
    }

    fun previewPreferencesForCustomTheme(
        theme: SavedCustomTheme,
        prefs: LauncherPreferences
    ): LauncherPreferences {
        return PreferencesRepository.applyThemeSnapshotToPreferences(prefs, theme.themeSnapshotJson)
    }

    fun exportFullBackupJson(onResult: (Result<String>) -> Unit) {
        viewModelScope.launch {
            val result = runCatching { preferencesRepository.exportFullBackupJson() }
            onResult(result)
        }
    }

    fun importFullBackupJson(rawJson: String, onResult: (Result<Int>) -> Unit) {
        viewModelScope.launch {
            val result = preferencesRepository.importFullBackupJson(rawJson)
            onResult(result)
        }
    }

    fun onDetectedLayoutProfile(detected: DeviceLayoutProfile) = updatePref(markCustomStyleIfChanged = false) { prefs ->
        if (prefs.activeLayoutProfile == detected) {
            return@updatePref prefs
        }
        val outgoingSnapshot = prefs.toLayoutSnapshot()
        val existingTarget = when (detected) {
            DeviceLayoutProfile.PHONE -> prefs.phoneLayoutSnapshot
            DeviceLayoutProfile.TABLET -> prefs.tabletLayoutSnapshot
        }
        val incomingSnapshot = existingTarget ?: outgoingSnapshot.withDefaultsFor(detected)
        val updatedPhone = if (prefs.activeLayoutProfile == DeviceLayoutProfile.PHONE) {
            outgoingSnapshot
        } else {
            incomingSnapshot
        }
        val updatedTablet = if (prefs.activeLayoutProfile == DeviceLayoutProfile.TABLET) {
            outgoingSnapshot
        } else {
            incomingSnapshot
        }
        prefs.applyLayoutSnapshot(incomingSnapshot).copy(
            separateTabletLayoutEnabled = true,
            activeLayoutProfile = detected,
            phoneLayoutSnapshot = updatedPhone,
            tabletLayoutSnapshot = updatedTablet
        )
    }

    fun resetHomeAndDrawerLayout() = updatePref { prefs ->
        val defaultPinned = listOf(
            AppKey("com.android.settings", "SettingsActivity").serialized(),
            AppKey("com.google.android.googlequicksearchbox", "SearchActivity").serialized()
        )
        val isTablet = prefs.activeLayoutProfile == DeviceLayoutProfile.TABLET
        prefs.copy(
            separateTabletLayoutEnabled = true,
            gridColumns = if (isTablet) 6 else 4,
            gridRows = 5,
            iconSizeDp = if (isTablet) 56 else 52,
            dockColumns = 5,
            dockIconSizeDp = 52,
            drawerGridColumns = 0,
            drawerIconSizeDp = if (isTablet) 58 else 56,
            searchBarStyle = SearchBarStyle.COMPACT_BAR,
            homePages = listOf(emptyList()),
            pinnedHomeKeys = defaultPinned,
            homeFolders = emptyMap(),
            drawerFolders = emptyList(),
            drawerFoldersCustomized = false,
            drawerLayoutMode = DrawerLayoutMode.CLEAN_GRID,
            appOverrides = emptyMap()
        )
    }

    override fun onCleared() {
        super.onCleared()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            val listener = wallpaperColorsListener as? WallpaperManager.OnColorsChangedListener
            if (listener != null) {
                runCatching {
                    WallpaperManager.getInstance(getApplication()).removeOnColorsChangedListener(listener)
                }
            }
            wallpaperColorsListener = null
        }
    }
}
