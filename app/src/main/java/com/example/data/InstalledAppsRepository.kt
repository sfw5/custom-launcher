package com.example.data

import android.app.ActivityOptions
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.AppKey
import com.example.model.AppOverride
import com.example.model.ExternalIconPackInfo
import com.example.model.IconPackDrawableEntry
import com.example.model.LauncherAppInfo
import com.example.ui.components.toImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader

private data class IconPackMaskData(
    val compToDrawable: Map<String, String>,
    val iconBackName: String? = null,
    val iconMaskName: String? = null,
    val iconUponName: String? = null,
    val scaleFactor: Float = 0.78f
)

class InstalledAppsRepository(private val context: Context) {

    private val refreshTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    fun refreshInstalledApps() {
        refreshTrigger.tryEmit(Unit)
    }

    fun observeInstalledApps(): Flow<List<LauncherAppInfo>> = callbackFlow {
        val initial = loadInstalledApps()
        trySend(initial)

        val refreshJob = launch(Dispatchers.IO) {
            refreshTrigger.collect {
                trySend(loadAppsSync())
            }
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                trySend(loadAppsSync())
            }
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }

        awaitClose {
            refreshJob.cancel()
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    fun observeExternalIconPacks(): Flow<List<ExternalIconPackInfo>> = callbackFlow {
        trySend(discoverExternalIconPacksSync())

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                trySend(discoverExternalIconPacksSync())
            }
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }

        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    suspend fun loadInstalledApps(): List<LauncherAppInfo> = withContext(Dispatchers.IO) {
        loadAppsSync()
    }

    private fun loadAppsSync(): List<LauncherAppInfo> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val activities = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }

        val selfPackage = context.packageName
        val pkgInfoCache = mutableMapOf<String, PackageInfo?>()
        val systemApps = activities
            .mapNotNull { info ->
                val activityInfo = info.activityInfo ?: return@mapNotNull null
                val pkg = activityInfo.packageName
                if (pkg == selfPackage) return@mapNotNull null
                val label = info.loadLabel(pm).toString().trim().ifEmpty { pkg }
                val icon = runCatching { info.loadIcon(pm) }.getOrNull()?.also { it.toImageBitmap() }
                val pkgInfo = pkgInfoCache.getOrPut(pkg) {
                    runCatching {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0L))
                        } else {
                            @Suppress("DEPRECATION")
                            pm.getPackageInfo(pkg, 0)
                        }
                    }.getOrNull()
                }
                val appFlags = pkgInfo?.applicationInfo?.flags ?: activityInfo.applicationInfo?.flags ?: 0
                val isSystem = (appFlags and ApplicationInfo.FLAG_SYSTEM) != 0
                val isUpdatedSystem = (appFlags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                val appCategory = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    pkgInfo?.applicationInfo?.category
                        ?: activityInfo.applicationInfo?.category
                        ?: ApplicationInfo.CATEGORY_UNDEFINED
                } else {
                    ApplicationInfo.CATEGORY_UNDEFINED
                }
                LauncherAppInfo(
                    key = AppKey(pkg, activityInfo.name),
                    label = label,
                    icon = icon,
                    isInternalSettings = false,
                    firstInstallTimeMs = pkgInfo?.firstInstallTime ?: 0L,
                    lastUpdateTimeMs = pkgInfo?.lastUpdateTime ?: 0L,
                    isSystemApp = isSystem,
                    isUpdatedSystemApp = isUpdatedSystem,
                    appCategory = appCategory
                )
            }
            .distinctBy { it.key }

        val settingsEntry = LauncherAppInfo(
            key = AppKey.STILL_SETTINGS,
            label = "Still Settings",
            icon = null,
            isInternalSettings = true
        )

        return (systemApps + settingsEntry).sortedBy { it.label.lowercase() }
    }

    fun launchApp(
        appKey: AppKey,
        sourceView: View? = null,
        sourceBounds: Rect? = null
    ): Boolean {
        if (appKey == AppKey.STILL_SETTINGS) return false
        val optionsBundle = buildLaunchOptionsBundle(sourceView, sourceBounds)
        return runCatching {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = ComponentName(appKey.packageName, appKey.activityName)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            }
            if (optionsBundle != null) {
                context.startActivity(intent, optionsBundle)
            } else {
                context.startActivity(intent)
            }
            true
        }.getOrElse {
            runCatching {
                val fallback = context.packageManager.getLaunchIntentForPackage(appKey.packageName)
                if (fallback != null) {
                    fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    if (optionsBundle != null) {
                        context.startActivity(fallback, optionsBundle)
                    } else {
                        context.startActivity(fallback)
                    }
                    true
                } else false
            }.getOrDefault(false)
        }
    }

    private fun buildLaunchOptionsBundle(sourceView: View?, sourceBounds: Rect?): Bundle? {
        if (sourceView != null && sourceBounds != null &&
            sourceBounds.width() > 0 && sourceBounds.height() > 0
        ) {
            val revealBundle = runCatching {
                val options = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    ActivityOptions.makeClipRevealAnimation(
                        sourceView,
                        sourceBounds.left,
                        sourceBounds.top,
                        sourceBounds.width(),
                        sourceBounds.height()
                    )
                } else {
                    ActivityOptions.makeScaleUpAnimation(
                        sourceView,
                        sourceBounds.left,
                        sourceBounds.top,
                        sourceBounds.width(),
                        sourceBounds.height()
                    )
                }
                options.toBundle()
            }.getOrNull()
            if (revealBundle != null) return revealBundle
        }
        return runCatching {
            ActivityOptions.makeCustomAnimation(
                context,
                android.R.anim.fade_in,
                android.R.anim.fade_out
            ).toBundle()
        }.getOrNull()
    }

    suspend fun discoverExternalIconPacks(): List<ExternalIconPackInfo> = withContext(Dispatchers.IO) {
        discoverExternalIconPacksSync()
    }

    private fun discoverExternalIconPacksSync(): List<ExternalIconPackInfo> {
        val pm = context.packageManager
        val actions = listOf(
            "org.adw.launcher.THEMES",
            "com.novalauncher.THEME",
            "com.anddoes.launcher.THEME",
            "com.gau.go.launcherex.theme",
            "com.teslacoilsw.launcher.THEME",
            "com.dlto.atom.launcher.THEME",
            "com.sonymobile.home.ICON_PACK"
        )
        val seen = mutableSetOf<String>()
        val selfPackage = context.packageName

        return buildList {
            for (action in actions) {
                val intent = Intent(action)
                val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.queryIntentActivities(intent, 0)
                }
                for (r in resolved) {
                    val pkg = r.activityInfo?.packageName ?: continue
                    if (pkg != selfPackage && seen.add(pkg)) {
                        val label = r.loadLabel(pm).toString().trim().ifEmpty { pkg }
                        val icon = runCatching { r.loadIcon(pm) }.getOrNull()
                        add(
                            ExternalIconPackInfo(
                                packageName = pkg,
                                label = label,
                                icon = icon
                            )
                        )
                    }
                }
            }
        }.sortedBy { it.label.lowercase() }
    }

    suspend fun loadExternalIconPackMap(
        packPackage: String,
        installedAppsList: List<LauncherAppInfo> = emptyList(),
        appOverrides: Map<String, AppOverride> = emptyMap(),
        includeUnthemedBackground: Boolean = true
    ): Map<String, Drawable> = withContext(Dispatchers.IO) {
        runCatching {
            val pm = context.packageManager
            val res = pm.getResourcesForApplication(packPackage)
            parseIconPackFromResources(
                res = res,
                packPackage = packPackage,
                installedAppsList = installedAppsList,
                appOverrides = appOverrides,
                includeUnthemedBackground = includeUnthemedBackground
            ).also { map ->
                map.values.forEach { it.toImageBitmap() }
            }
        }.getOrDefault(emptyMap())
    }

    /**
     * Loads all browsable drawables from the currently active external icon pack
     * (drawable.xml + assets + arrays + appfilter.xml) with lazy drawable resolution.
     */
    suspend fun loadExternalIconPackEntries(
        packPackage: String,
        maxEntries: Int = Int.MAX_VALUE
    ): List<IconPackDrawableEntry> = withContext(Dispatchers.IO) {
        runCatching {
            val pm = context.packageManager
            val res = pm.getResourcesForApplication(packPackage)
            val drawableNames = linkedSetOf<String>()

            // 1. Parse drawable.xml & icon_pack string-array catalogs
            collectDrawableCatalogNames(res, packPackage, drawableNames)

            // 2. Also include drawables referenced in appfilter.xml
            val maskData = collectAppFilterData(res, packPackage)
            maskData.compToDrawable.values.forEach { name ->
                if (name.isNotBlank()) drawableNames.add(name)
            }

            drawableNames
                .asSequence()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .sorted()
                .take(maxEntries)
                .mapNotNull { name ->
                    val resId = res.getIdentifier(name, "drawable", packPackage)
                    if (resId == 0) return@mapNotNull null
                    val cleanName = name
                        .replace('_', ' ')
                        .replace('-', ' ')
                        .trim()
                        .split(' ')
                        .filter { it.isNotBlank() }
                        .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
                        .ifBlank { name }
                    IconPackDrawableEntry(
                        drawableName = name,
                        displayName = cleanName,
                        drawable = null,
                        packPackage = packPackage,
                        drawableResId = resId
                    )
                }
                .toList()
        }.getOrDefault(emptyList())
    }

    private fun collectDrawableCatalogNames(
        res: Resources,
        packPackage: String,
        sink: MutableSet<String>
    ) {
        fun parseParser(parser: XmlPullParser) {
            while (parser.eventType != XmlPullParser.END_DOCUMENT) {
                if (parser.eventType == XmlPullParser.START_TAG && parser.name == "item") {
                    val drawableName = parser.getAttributeValue(null, "drawable")
                    if (!drawableName.isNullOrBlank()) {
                        sink.add(drawableName)
                    }
                }
                parser.next()
            }
        }
        val xmlId = res.getIdentifier("drawable", "xml", packPackage)
        if (xmlId != 0) {
            runCatching { parseParser(res.getXml(xmlId)) }
        }
        val assetsXml = runCatching {
            res.assets.open("drawable.xml").bufferedReader().use { it.readText() }
        }.getOrNull()
        if (assetsXml != null) {
            runCatching {
                val parser = XmlPullParserFactory.newInstance().newPullParser()
                parser.setInput(StringReader(assetsXml))
                parseParser(parser)
            }
        }
        val arrayId = res.getIdentifier("icon_pack", "array", packPackage)
        if (arrayId != 0) {
            runCatching {
                res.getStringArray(arrayId).forEach { name ->
                    if (name.isNotBlank()) sink.add(name)
                }
            }
        }
    }

    private fun collectAppFilterData(
        res: Resources,
        packPackage: String
    ): IconPackMaskData {
        val xmlId = res.getIdentifier("appfilter", "xml", packPackage)
        if (xmlId != 0) {
            val parser = res.getXml(xmlId)
            return parseAppFilterFromPullParser(parser)
        }
        val assetsXml = runCatching {
            res.assets.open("appfilter.xml").bufferedReader().use { it.readText() }
        }.getOrNull()
        if (assetsXml != null) {
            val factory = XmlPullParserFactory.newInstance()
            val parser = factory.newPullParser()
            parser.setInput(StringReader(assetsXml))
            return parseAppFilterFromPullParser(parser)
        }
        return IconPackMaskData(emptyMap())
    }

    private fun parseAppFilterFromPullParser(parser: XmlPullParser): IconPackMaskData {
        val compMap = mutableMapOf<String, String>()
        var iconBack: String? = null
        var iconMask: String? = null
        var iconUpon: String? = null
        var scale = 0.78f

        while (parser.eventType != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == XmlPullParser.START_TAG) {
                when (parser.name) {
                    "item" -> {
                        val comp = parser.getAttributeValue(null, "component")
                        val drawableName = parser.getAttributeValue(null, "drawable")
                        if (!comp.isNullOrBlank() && !drawableName.isNullOrBlank()) {
                            compMap[comp] = drawableName
                        }
                    }
                    "iconback" -> {
                        if (iconBack == null) {
                            iconBack = parser.getAttributeValue(null, "img1")
                                ?: parser.getAttributeValue(null, "img0")
                                ?: if (parser.attributeCount > 0) parser.getAttributeValue(0) else null
                        }
                    }
                    "iconmask" -> {
                        if (iconMask == null) {
                            iconMask = parser.getAttributeValue(null, "img1")
                                ?: parser.getAttributeValue(null, "img0")
                                ?: if (parser.attributeCount > 0) parser.getAttributeValue(0) else null
                        }
                    }
                    "iconupon" -> {
                        if (iconUpon == null) {
                            iconUpon = parser.getAttributeValue(null, "img1")
                                ?: parser.getAttributeValue(null, "img0")
                                ?: if (parser.attributeCount > 0) parser.getAttributeValue(0) else null
                        }
                    }
                    "scale" -> {
                        parser.getAttributeValue(null, "factor")?.toFloatOrNull()?.let { f ->
                            scale = f.coerceIn(0.45f, 1.1f)
                        }
                    }
                }
            }
            parser.next()
        }
        return IconPackMaskData(
            compToDrawable = compMap,
            iconBackName = iconBack,
            iconMaskName = iconMask,
            iconUponName = iconUpon,
            scaleFactor = scale
        )
    }

    internal fun parseIconPackFromResources(
        res: Resources,
        packPackage: String,
        installedAppsList: List<LauncherAppInfo>,
        appOverrides: Map<String, AppOverride>,
        includeUnthemedBackground: Boolean = true
    ): Map<String, Drawable> {
        val maskData = collectAppFilterData(res, packPackage)
        val installedPkgs = installedAppsList.map { it.key.packageName }.toSet()

        fun loadPackDrawable(name: String?): Drawable? {
            if (name.isNullOrBlank()) return null
            val resId = res.getIdentifier(name, "drawable", packPackage)
            if (resId == 0) return null
            return runCatching { res.getDrawable(resId, null) }.getOrNull()
        }

        val result = mutableMapOf<String, Drawable>()
        maskData.compToDrawable.forEach { (comp, drawableName) ->
            val pkg = extractPackageFromComponent(comp)
            if (installedPkgs.isNotEmpty() && pkg != null && pkg !in installedPkgs) {
                return@forEach
            }
            loadPackDrawable(drawableName)?.let { d ->
                result[comp] = d
                pkg?.let { result.putIfAbsent(it, d) }
            }
        }

        val iconBack = loadPackDrawable(maskData.iconBackName)
        val iconMask = loadPackDrawable(maskData.iconMaskName)
        val iconUpon = loadPackDrawable(maskData.iconUponName)
        if (includeUnthemedBackground && (iconBack != null || iconMask != null)) {
            installedAppsList.forEach { app ->
                val compKey = "ComponentInfo{${app.key.packageName}/${app.key.activityName}}"
                val serializedKey = app.key.serialized()
                val alreadyMapped = if (app.isInternalSettings) {
                    result.containsKey(compKey) || result.containsKey(serializedKey)
                } else {
                    result.containsKey(compKey) || result.containsKey(app.key.packageName)
                }
                if (!alreadyMapped) {
                    val originalDrawable = app.icon ?: if (app.isInternalSettings) {
                        resolveInternalSettingsGlyphDrawable(iconBack)
                    } else {
                        null
                    }
                    if (originalDrawable != null) {
                        composeMaskedIcon(
                            original = originalDrawable,
                            iconBack = iconBack,
                            iconMask = iconMask,
                            iconUpon = iconUpon,
                            scale = if (app.isInternalSettings) {
                                (maskData.scaleFactor * 0.8f).coerceIn(0.42f, 0.72f)
                            } else {
                                maskData.scaleFactor
                            }
                        )?.let { composed ->
                            result[compKey] = composed
                            if (app.isInternalSettings) {
                                result.putIfAbsent(serializedKey, composed)
                            } else {
                                result.putIfAbsent(app.key.packageName, composed)
                            }
                        }
                    }
                }
            }
        }

        // Apply per-app manual overrides picked from the active icon pack or system apps (highest priority)
        val installedBySerialized = installedAppsList.associateBy { it.key.serialized() }
        appOverrides.forEach { (serializedKey, override) ->
            val chosenName = override.customPackDrawableName?.takeIf { it.isNotBlank() } ?: return@forEach
            val parsedKey = AppKey.parse(serializedKey) ?: return@forEach
            val compKey = "ComponentInfo{${parsedKey.packageName}/${parsedKey.activityName}}"
            if (chosenName.startsWith("system_app:")) {
                val srcKey = chosenName.removePrefix("system_app:")
                installedBySerialized[srcKey]?.icon?.let { d ->
                    result[compKey] = d
                    result[serializedKey] = d
                }
            } else {
                loadPackDrawable(chosenName)?.let { d ->
                    result[compKey] = d
                    result[serializedKey] = d
                }
            }
        }

        return result
    }

    private fun composeMaskedIcon(
        original: Drawable,
        iconBack: Drawable?,
        iconMask: Drawable?,
        iconUpon: Drawable?,
        scale: Float
    ): Drawable? {
        return runCatching {
            val size = 192
            val outBmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(outBmp)

            iconBack?.let { back ->
                back.setBounds(0, 0, size, size)
                back.draw(canvas)
            }

            val iconLayer = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val iconCanvas = Canvas(iconLayer)
            val inset = ((1f - scale) * size / 2f).toInt().coerceIn(0, size / 3)
            original.setBounds(inset, inset, size - inset, size - inset)
            original.draw(iconCanvas)

            iconMask?.let { mask ->
                val maskBmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                val maskCanvas = Canvas(maskBmp)
                mask.setBounds(0, 0, size, size)
                mask.draw(maskCanvas)

                val centerAlpha = (maskBmp.getPixel(size / 2, size / 2) ushr 24) and 0xFF
                val mode = if (centerAlpha < 128) PorterDuff.Mode.DST_OUT else PorterDuff.Mode.DST_IN
                val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    xfermode = PorterDuffXfermode(mode)
                }
                iconCanvas.drawBitmap(maskBmp, 0f, 0f, maskPaint)
                maskBmp.recycle()
            }

            canvas.drawBitmap(iconLayer, 0f, 0f, null)
            iconLayer.recycle()

            iconUpon?.let { upon ->
                upon.setBounds(0, 0, size, size)
                upon.draw(canvas)
            }

            BitmapDrawable(context.resources, outBmp)
        }.getOrNull()
    }

    private fun resolveInternalSettingsGlyphDrawable(iconBack: Drawable?): Drawable? {
        val glyph = ContextCompat.getDrawable(context, R.drawable.ic_still_settings_glyph)
            ?.mutate()
            ?: return null
        val isDarkBackground = if (iconBack != null) {
            runCatching {
                val sampleSize = 24
                val bmp = Bitmap.createBitmap(sampleSize, sampleSize, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                iconBack.setBounds(0, 0, sampleSize, sampleSize)
                iconBack.draw(canvas)
                var lumSum = 0.0
                var weightSum = 0.0
                for (y in 6 until 18 step 3) {
                    for (x in 6 until 18 step 3) {
                        val px = bmp.getPixel(x, y)
                        val alpha = Color.alpha(px) / 255.0
                        if (alpha > 0.1) {
                            val r = Color.red(px) / 255.0
                            val g = Color.green(px) / 255.0
                            val b = Color.blue(px) / 255.0
                            lumSum += (0.2126 * r + 0.7152 * g + 0.0722 * b) * alpha
                            weightSum += alpha
                        }
                    }
                }
                bmp.recycle()
                if (weightSum > 0.0) {
                    (lumSum / weightSum) < 0.52
                } else {
                    (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                        Configuration.UI_MODE_NIGHT_YES
                }
            }.getOrDefault(true)
        } else {
            (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        }
        val tintColor = if (isDarkBackground) Color.parseColor("#F5F7FA") else Color.parseColor("#1C2026")
        glyph.setTint(tintColor)
        return glyph
    }

    private fun extractPackageFromComponent(component: String): String? {
        val start = component.indexOf('{')
        val slash = component.indexOf('/')
        return if (start >= 0 && slash > start + 1) {
            component.substring(start + 1, slash)
        } else null
    }

    fun pickDefaultDockKeys(apps: List<LauncherAppInfo>): List<String> {
        val patterns = listOf(
            listOf("dialer", "phone", "telecom"),
            listOf("messaging", "messages", "mms", "sms"),
            listOf("chrome", "browser", "webview"),
            listOf("camera")
        )
        val picked = mutableListOf<String>()
        for (group in patterns) {
            val match = apps.firstOrNull { app ->
                val lower = "${app.key.packageName} ${app.label}".lowercase()
                group.any { lower.contains(it) } && app.key.serialized() !in picked
            }
            if (match != null) {
                picked.add(match.key.serialized())
            }
        }
        if (picked.size < 4) {
            for (app in apps) {
                if (picked.size >= 4) break
                val s = app.key.serialized()
                if (s !in picked && !app.isInternalSettings) {
                    picked.add(s)
                }
            }
        }
        return picked
    }

    fun pickDefaultHomeKeys(apps: List<LauncherAppInfo>, dockKeys: List<String>, gridCols: Int = 4): List<String> {
        val desired = listOf("clock", "calendar", "photos", "gallery", "maps", "notes", "play")
        val picked = mutableListOf<String>()
        for (keyword in desired) {
            if (picked.size >= 3) break
            val match = apps.firstOrNull { app ->
                val lower = "${app.key.packageName} ${app.label}".lowercase()
                lower.contains(keyword) && app.key.serialized() !in dockKeys && app.key.serialized() !in picked
            }
            if (match != null) {
                picked.add(match.key.serialized())
            }
        }
        picked.add(AppKey.STILL_SETTINGS.serialized())
        // Place default apps on Row 2 (below the default 4x2 Clock widget occupying rows 0..1)
        val startOffset = gridCols.coerceIn(4, 5) * 2
        val slots = MutableList(startOffset) { "" }
        slots.addAll(picked.distinct())
        return slots
    }
}
