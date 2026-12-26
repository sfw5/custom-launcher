package com.example.ui.screens

import android.graphics.drawable.Drawable
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.ui.theme.calculateAdaptiveLayoutMetrics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.launch
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.luminance
import com.example.model.DrawerFolderItem
import com.example.model.HomeFolderOpenStyle
import com.example.model.LauncherAppInfo
import com.example.model.LauncherPreferences
import com.example.ui.components.AppLabelText
import com.example.ui.components.FOLDER_COLOR_SWATCHES
import com.example.ui.components.FrostedDrawerContainer
import com.example.ui.components.FrostedFolderContainer
import com.example.ui.components.NotificationBadgeIndicator
import com.example.ui.components.ThemedAppIcon
import com.example.ui.components.drawerContentColor
import com.example.ui.components.drawerLabelTextStyle
import kotlin.math.roundToInt

private val STANDARD_DRAWER_FOLDER_CORNER_RADIUS = 22.dp
private val STANDARD_DRAWER_FOLDER_PADDING = 4.dp
internal data class DrawerFolderVisualMetrics(
    val miniIconSize: Dp,
    val innerPadding: Dp,
    val iconSpacing: Dp
)

internal fun resolveDrawerFolderMiniIconDp(
    drawerIconSizeDp: Int,
    cardFitRatio: Float = 1f
): Dp = (drawerIconSizeDp.coerceIn(36, 84) * 1.04f * cardFitRatio.coerceIn(0.55f, 1.55f))
    .coerceAtLeast(16f)
    .dp

/**
 * Keeps Folder Size (`folderScale`) and Drawer Icon Size (`drawerIconSizeDp`) strictly independent:
 * - `drawerIconSizeDp` + screen/card proportions (`cardFitRatio`) set the 2x2 app icon size inside folders.
 * - `folderScale` scales only the folder container and surrounding padding/gap.
 * Defaults to a tight, small bezel between the category box edge and the 2x2 app icons.
 * Padding yields before icons ever shrink so changing Folder Size never alters icon sizes.
 */
internal fun resolveDrawerFolderMetrics(
    availableSide: Dp,
    folderScale: Float,
    roundnessPercent: Int,
    drawerIconSizeDp: Int,
    cardFitRatio: Float = 1f,
    bezelPaddingDp: Int = 4
): DrawerFolderVisualMetrics {
    val desiredMiniIcon = resolveDrawerFolderMiniIconDp(drawerIconSizeDp, cardFitRatio = cardFitRatio)
    val extraRoundPad = ((roundnessPercent.coerceIn(6, 50) - 38).coerceAtLeast(0) * 0.12f).dp
    val padRatio = cardFitRatio.coerceIn(0.65f, 1.0f)
    val baseBezel = bezelPaddingDp.coerceIn(2, 24).toFloat()
    val targetInnerPad = (baseBezel * padRatio).dp + extraRoundPad * padRatio
    val targetGap = ((baseBezel * 0.85f).coerceIn(2f, 8f) * padRatio).dp
    val targetOverhead = targetInnerPad * 2 + targetGap
    val leftover = (availableSide - desiredMiniIcon * 2).coerceAtLeast(2.dp)
    val padScale = if (targetOverhead > leftover && targetOverhead > 0.dp) {
        (leftover / targetOverhead).coerceIn(0f, 1f)
    } else {
        1f
    }
    val effectiveInnerPadding = targetInnerPad * padScale
    val effectiveIconSpacing = targetGap * padScale
    val maxFitIcon = ((availableSide - effectiveInnerPadding * 2 - effectiveIconSpacing) / 2f)
        .coerceAtLeast(16.dp)
    val miniIconSize = minOf(desiredMiniIcon, maxFitIcon)
    return DrawerFolderVisualMetrics(
        miniIconSize = miniIconSize,
        innerPadding = effectiveInnerPadding,
        iconSpacing = effectiveIconSpacing
    )
}
private val STANDARD_DRAWER_FOLDER_ICON_SPACING = 4.dp

const val RECENTLY_UPDATED_FOLDER_ID = "auto_recently_updated"
const val RECENTLY_UPDATED_FOLDER_NAME = "Recent & Updated"
internal const val RECENT_APP_WINDOW_MS = 14L * 24L * 60L * 60L * 1000L

data class DrawerCategoryFolder(
    val id: String,
    val name: String,
    val apps: List<LauncherAppInfo>,
    val colorHex: Long? = null
)

fun isRecentlyInstalledOrUpdated(
    app: LauncherAppInfo,
    nowMs: Long = System.currentTimeMillis(),
    windowMs: Long = RECENT_APP_WINDOW_MS
): Boolean {
    if (app.isInternalSettings) return false
    val recentTs = maxOf(app.firstInstallTimeMs, app.lastUpdateTimeMs)
    if (recentTs <= 0L) return false
    val isEligibleOrigin = !app.isSystemApp ||
        app.isUpdatedSystemApp ||
        (app.firstInstallTimeMs > 0L && app.lastUpdateTimeMs > app.firstInstallTimeMs + 60_000L)
    if (!isEligibleOrigin) return false
    val ageMs = nowMs - recentTs
    return ageMs in -60_000L..windowMs
}

fun findRecentlyUpdatedApps(
    apps: List<LauncherAppInfo>,
    nowMs: Long = System.currentTimeMillis(),
    windowMs: Long = RECENT_APP_WINDOW_MS
): List<LauncherAppInfo> {
    return apps
        .filter { isRecentlyInstalledOrUpdated(it, nowMs = nowMs, windowMs = windowMs) }
        .sortedWith(
            compareByDescending<LauncherAppInfo> { maxOf(it.firstInstallTimeMs, it.lastUpdateTimeMs) }
                .thenBy { it.label.lowercase() }
        )
        .take(10)
}

fun categorizeDrawerApps(
    apps: List<LauncherAppInfo>,
    nowMs: Long = System.currentTimeMillis()
): List<DrawerCategoryFolder> {
    val recentApps = findRecentlyUpdatedApps(apps, nowMs = nowMs)
    val buckets = linkedMapOf<String, MutableList<LauncherAppInfo>>(
        "Communication" to mutableListOf(),
        "Social" to mutableListOf(),
        "Google & Web" to mutableListOf(),
        "Photography & Video" to mutableListOf(),
        "Music & Entertainment" to mutableListOf(),
        "Productivity" to mutableListOf(),
        "Finance & Shopping" to mutableListOf(),
        "Travel & Navigation" to mutableListOf(),
        "Health & Fitness" to mutableListOf(),
        "News & Reading" to mutableListOf(),
        "Games" to mutableListOf(),
        "Tools & System" to mutableListOf(),
        "Other" to mutableListOf()
    )

    fun matchesAny(pkg: String, label: String, keywords: List<String>): Boolean =
        keywords.any { kw -> kw in pkg || kw in label }

    val communicationKeywords = listOf(
        "dialer", "phone", "messaging", "mms", "sms", "contacts", "mail", "gmail", "outlook",
        "yahoo", "proton", "whatsapp", "telegram", "signal", "slack", "discord", "chat",
        "meet", "zoom", "teams", "skype", "viber", "wechat", "messenger", "voice", "voicemail",
        "facetime", "call", "inbox", "textnow", "groupme", "threema", "element"
    )
    val socialKeywords = listOf(
        "instagram", "facebook", "threads", "twitter", "tiktok", "snapchat", "reddit",
        "pinterest", "linkedin", "tumblr", "mastodon", "bluesky", "bereal", "nextdoor",
        "quora", "twitch", "bumble", "hinge", "tinder", "social", "clubhouse", "lemon8",
        "goodreads", "letterboxd", "meetup", "x.com"
    )
    val googleWebKeywords = listOf(
        "chrome", "browser", "firefox", "opera", "brave", "duckduckgo", "vivaldi", "edge",
        "sbrowser", "kiwi", "torbrowser", "webview", "googlequicksearchbox", "assistant",
        "gemini", "translate", "earth", "search", "lens", "google.android.apps.bard"
    )
    val photoVideoKeywords = listOf(
        "camera", "gallery", "photos", "lightroom", "snapseed", "vsco", "pixlr", "canva",
        "capcut", "inshot", "filmora", "photoshop", "photo", "selfie", "collage", "camscanner",
        "retouch", "lensa", "facetune", "gcam", "opencamera", "imgur", "giphy", "wallpaper"
    )
    val mediaEntertainmentKeywords = listOf(
        "music", "spotify", "youtube", "video", "netflix", "hulu", "disney", "primevideo",
        "avod", "hbo", "peacock", "paramount", "applemusic", "tidal", "deezer", "soundcloud",
        "pandora", "shazam", "podcast", "vlc", "plex", "mxplayer", "radio", "audio", "media",
        "recorder", "tv", "cinema", "movie", "imdb", "ticketmaster", "fandango", "crunchyroll",
        "tubi", "pluto", "roku", "chromecast", "sonos", "audiobook", "audible", "bandcamp"
    )
    val productivityKeywords = listOf(
        "calendar", "docs", "sheets", "slides", "drive", "keep", "notes", "notion", "evernote",
        "onenote", "todo", "tasks", "ticktick", "trello", "asana", "jira", "office", "word",
        "excel", "powerpoint", "dropbox", "onedrive", "pdf", "acrobat", "files", "documents",
        "filemanager", "zarchiver", "zip", "scan", "docusign", "classroom", "canvas",
        "blackboard", "quizlet", "duolingo", "anki", "study", "work", "business", "forms",
        "obsidian", "logseq", "craft", "miro", "figma", "github", "gitlab", "term", "code",
        "editor", "notebook", "planner", "schedule", "remind", "habit", "focus", "pomodoro"
    )
    val financeShoppingKeywords = listOf(
        "amazon", "ebay", "walmart", "target", "etsy", "shopify", "shop", "aliexpress", "temu",
        "shein", "bestbuy", "costco", "homedepot", "lowes", "ikea", "instacart", "doordash",
        "ubereats", "grubhub", "postmates", "starbucks", "mcdonalds", "chipotle", "yelp",
        "opentable", "bank", "chase", "wellsfargo", "citi", "capitalone", "amex", "discover",
        "paypal", "venmo", "cashapp", "zelle", "robinhood", "coinbase", "fidelity", "schwab",
        "vanguard", "mint", "creditkarma", "wallet", "pay", "finance", "money", "budget",
        "invest", "stock", "crypto", "market", "deal", "coupon", "cart", "grocery", "food",
        "delivery", "store", "order", "receipt", "invoice", "tax", "turbotax", "klarna", "affirm"
    )
    val travelNavigationKeywords = listOf(
        "maps", "waze", "uber", "lyft", "transit", "moovit", "citymapper", "airbnb", "vrbo",
        "booking", "expedia", "kayak", "hopper", "tripadvisor", "delta", "united", "southwest",
        "flight", "airline", "hotel", "marriott", "hilton", "hyatt", "parking", "gasbuddy",
        "plugshare", "tesla", "ford", "toyota", "androidauto", "nav", "gps", "alltrails",
        "komoot", "trip", "travel", "rail", "train", "bus", "metro", "scooter", "lime", "bird"
    )
    val healthFitnessKeywords = listOf(
        "health", "fitness", "fit", "workout", "gym", "strava", "peloton", "fitbit", "garmin",
        "whoop", "oura", "myfitnesspal", "loseit", "calm", "headspace", "sleep", "meditate",
        "yoga", "period", "flo", "clue", "medical", "doctor", "mychart", "pharmacy", "cvs",
        "walgreens", "pedometer", "step", "nutrition", "fasting", "wellness", "run", "cycling",
        "swim", "nike.plus", "adidas", "allergy", "heart", "blood", "therapy", "betterhelp"
    )
    val newsReadingKeywords = listOf(
        "news", "nytimes", "wsj", "washingtonpost", "bbc", "cnn", "reuters", "apnews",
        "guardian", "flipboard", "feedly", "pocket", "substack", "medium", "kindle", "books",
        "libby", "overdrive", "wattpad", "comic", "manga", "webtoon", "wikipedia", "dictionary",
        "bible", "reader", "epub", "magazine", "journal", "blog", "rss", "audible", "scribd",
        "kobo", "nook", "story", "article", "press", "times", "post", "daily"
    )
    val gamesKeywords = listOf(
        "game", "roblox", "minecraft", "pubg", "fortnite", "clash", "candy", "chess", "sudoku",
        "solitaire", "wordle", "puzzle", "arcade", "casino", "poker", "trivia", "pokemon",
        "nintendo", "xbox", "playstation", "steam", "epicgames", "supercell", "zynga",
        "niantic", "hoyoverse", "genshin", "brawl", "royale", "racer", "racing", "quest",
        "saga", "crush", "blast", "shooter", "sniper", "zombie", "dragon", "empire", "kingdom",
        "craft", "simcity", "amongus", "tetris", "crossword", "mahjong", "billiards", "golf"
    )
    val toolsSystemKeywords = listOf(
        "settings", "clock", "deskclock", "alarm", "timer", "calculator", "weather", "play",
        "vending", "security", "antivirus", "vpn", "authenticator", "1password", "bitwarden",
        "lastpass", "dashlane", "keepass", "system", "toolkit", "compass", "flashlight",
        "terminal", "termux", "shizuku", "backup", "transfer", "smartswitch", "bluetooth",
        "wifi", "network", "speedtest", "qrcode", "barcode", "measure", "ruler", "remote",
        "nest", "alexa", "smartthings", "hue", "ring", "wyze", "printer", "keyboard", "gboard",
        "swiftkey", "launcher", "widget", "theme", "icon", "carrier", "support", "tips",
        "feedback", "setup", "device", "battery", "storage", "cleaner", "utility", "tool",
        "home", "smart", "control", "manager", "monitor", "info", "diagnos", "mirror"
    )

    apps.forEach { app ->
        val pkg = app.key.packageName.lowercase()
        val label = app.label.lowercase()
        val category = when {
            app.isInternalSettings -> "Tools & System"
            app.appCategory == android.content.pm.ApplicationInfo.CATEGORY_GAME ||
                matchesAny(pkg, label, gamesKeywords) -> "Games"
            matchesAny(pkg, label, communicationKeywords) -> "Communication"
            app.appCategory == android.content.pm.ApplicationInfo.CATEGORY_SOCIAL ||
                matchesAny(pkg, label, socialKeywords) -> "Social"
            app.appCategory == android.content.pm.ApplicationInfo.CATEGORY_MAPS ||
                matchesAny(pkg, label, travelNavigationKeywords) -> "Travel & Navigation"
            matchesAny(pkg, label, googleWebKeywords) -> "Google & Web"
            app.appCategory == android.content.pm.ApplicationInfo.CATEGORY_IMAGE ||
                matchesAny(pkg, label, photoVideoKeywords) -> "Photography & Video"
            app.appCategory == android.content.pm.ApplicationInfo.CATEGORY_AUDIO ||
                app.appCategory == android.content.pm.ApplicationInfo.CATEGORY_VIDEO ||
                matchesAny(pkg, label, mediaEntertainmentKeywords) -> "Music & Entertainment"
            app.appCategory == android.content.pm.ApplicationInfo.CATEGORY_NEWS ||
                matchesAny(pkg, label, newsReadingKeywords) -> "News & Reading"
            matchesAny(pkg, label, financeShoppingKeywords) -> "Finance & Shopping"
            matchesAny(pkg, label, healthFitnessKeywords) -> "Health & Fitness"
            app.appCategory == android.content.pm.ApplicationInfo.CATEGORY_PRODUCTIVITY ||
                matchesAny(pkg, label, productivityKeywords) -> "Productivity"
            app.appCategory == android.content.pm.ApplicationInfo.CATEGORY_ACCESSIBILITY ||
                matchesAny(pkg, label, toolsSystemKeywords) -> "Tools & System"
            pkg.startsWith("com.google.") -> "Google & Web"
            pkg.startsWith("com.android.") || pkg.startsWith("android.") -> "Tools & System"
            else -> "Other"
        }
        buckets.getValue(category).add(app)
    }

    val topicFolders = buckets.entries
        .filter { it.value.isNotEmpty() }
        .map { (name, list) ->
            DrawerCategoryFolder(
                id = "auto_${name.lowercase().replace(Regex("[^a-z0-9]+"), "_")}",
                name = name,
                apps = list,
                colorHex = null
            )
        }

    return if (recentApps.isNotEmpty()) {
        listOf(
            DrawerCategoryFolder(
                id = RECENTLY_UPDATED_FOLDER_ID,
                name = RECENTLY_UPDATED_FOLDER_NAME,
                apps = recentApps,
                colorHex = null
            )
        ) + topicFolders
    } else {
        topicFolders
    }
}

fun resolveEffectiveDrawerFolders(
    apps: List<LauncherAppInfo>,
    preferences: LauncherPreferences,
    nowMs: Long = System.currentTimeMillis()
): Pair<List<DrawerCategoryFolder>, List<DrawerFolderItem>> {
    val autoFolders = categorizeDrawerApps(apps, nowMs = nowMs)
    val recentApps = findRecentlyUpdatedApps(apps, nowMs = nowMs)
    val filteredAutoFolders = if (preferences.drawerRecentCategoryHidden) {
        autoFolders.filterNot { it.id == RECENTLY_UPDATED_FOLDER_ID }
    } else {
        autoFolders
    }
    val autoSeed = filteredAutoFolders.map { folder ->
        DrawerFolderItem(
            id = folder.id,
            name = folder.name,
            appKeys = if (folder.id == RECENTLY_UPDATED_FOLDER_ID) emptyList() else folder.apps.map { it.key.serialized() },
            colorHex = folder.colorHex
        )
    }
    if (!preferences.drawerFoldersCustomized) {
        return filteredAutoFolders to autoSeed
    }
    val appsByKey = apps.associateBy { it.key.serialized() }
    val resolvedPersisted = preferences.drawerFolders.mapNotNull { persisted ->
        if (persisted.id == RECENTLY_UPDATED_FOLDER_ID) {
            if (preferences.drawerRecentCategoryHidden || recentApps.isEmpty()) {
                null
            } else {
                DrawerCategoryFolder(
                    id = persisted.id,
                    name = persisted.name,
                    apps = recentApps,
                    colorHex = persisted.colorHex
                )
            }
        } else {
            DrawerCategoryFolder(
                id = persisted.id,
                name = persisted.name,
                apps = persisted.appKeys.mapNotNull { appsByKey[it] },
                colorHex = persisted.colorHex
            )
        }
    }
    val hasPersistedRecent = preferences.drawerFolders.any { it.id == RECENTLY_UPDATED_FOLDER_ID }
    val resolvedBase = if (!preferences.drawerRecentCategoryHidden && !hasPersistedRecent && recentApps.isNotEmpty()) {
        listOf(
            DrawerCategoryFolder(
                id = RECENTLY_UPDATED_FOLDER_ID,
                name = RECENTLY_UPDATED_FOLDER_NAME,
                apps = recentApps,
                colorHex = null
            )
        ) + resolvedPersisted
    } else {
        resolvedPersisted
    }

    if (resolvedBase.isEmpty()) {
        return emptyList<DrawerCategoryFolder>() to autoSeed
    }

    val assignedKeys = resolvedBase.flatMap { folder ->
        if (folder.id == RECENTLY_UPDATED_FOLDER_ID) emptyList() else folder.apps.map { it.key.serialized() }
    }.toSet()

    val unassignedApps = apps.filter { !it.isInternalSettings && it.key.serialized() !in assignedKeys }
    val resolved = if (unassignedApps.isNotEmpty()) {
        val otherIndex = resolvedBase.indexOfFirst { it.name.equals("Other", ignoreCase = true) || it.id == "other" }
        if (otherIndex >= 0) {
            val existingOther = resolvedBase[otherIndex]
            val updatedOther = existingOther.copy(apps = existingOther.apps + unassignedApps.filter { app -> app !in existingOther.apps })
            resolvedBase.toMutableList().apply { set(otherIndex, updatedOther) }
        } else {
            resolvedBase
        }
    } else {
        resolvedBase
    }

    return resolved to autoSeed
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerCategoryFoldersGrid(
    apps: List<LauncherAppInfo>,
    preferences: LauncherPreferences,
    externalIconMap: Map<String, Drawable>,
    gridState: LazyGridState,
    folderScrollState: ScrollState = rememberScrollState(),
    preResolvedFolders: List<DrawerCategoryFolder>? = null,
    onOpenFolder: (DrawerCategoryFolder) -> Unit,
    onCustomizeFolder: (DrawerCategoryFolder, Rect?) -> Unit = { _, _ -> },
    onStartCategoryDrag: ((DrawerCategoryFolder, Offset) -> Unit)? = null,
    onUpdateCategoryDrag: ((Offset) -> Unit)? = null,
    onEndCategoryDrag: ((Boolean) -> Unit)? = null,
    isDraggingCategory: Boolean = false,
    onCreateNewFolder: (() -> Unit)? = null,
    onResetAutoFolders: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val folders = preResolvedFolders ?: remember(
        apps,
        preferences.drawerFolders,
        preferences.drawerFoldersCustomized,
        preferences.drawerRecentCategoryHidden
    ) {
        resolveEffectiveDrawerFolders(apps, preferences).first
    }
    val contentTint = drawerContentColor(preferences)
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val roundnessPercent = preferences.drawerFolderCornerRadiusDp.coerceIn(6, 50)
    val folderShape = RoundedCornerShape(percent = roundnessPercent)
    val latestHomeLayoutLocked by rememberUpdatedState(preferences.homeLayoutLocked)

    BoxWithConstraints(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .fillMaxSize()
            .testTag("drawer_category_folders_grid")
    ) {
        val adaptive = remember(maxWidth, maxHeight) {
            calculateAdaptiveLayoutMetrics(maxWidth, maxHeight)
        }
        val folderScale = preferences.drawerFolderSizeScale.coerceIn(
            com.example.model.MIN_DRAWER_FOLDER_SIZE_SCALE,
            com.example.model.MAX_DRAWER_FOLDER_SIZE_SCALE
        )
        val targetCols = adaptive.effectiveDrawerCategoryColumns(preferences.drawerGridColumns)
        val minGridSpacing = adaptive.adaptiveDrawerGridGap(targetCols, preferences.drawerPaddingDp)
            .coerceAtLeast(if (targetCols >= 6) 6.dp else 8.dp)
        val availableW = maxWidth.coerceAtLeast(140.dp)
        val widthBasedSide = ((availableW - (minGridSpacing * (targetCols - 1))) / targetCols)
            .coerceAtLeast(44.dp)
        val showLabels = preferences.showAppLabelsDrawer && !preferences.themeHideText
        val labelReserve = if (showLabels) (preferences.effectiveDrawerLabelSizeSp * 1.55f + 14f).dp else 0.dp
        val rowCount = ((folders.size + targetCols - 1) / targetCols).coerceAtLeast(1)
        val desiredVisibleRows = if (adaptive.isLandscapeLike) {
            rowCount.coerceIn(1, 3)
        } else {
            rowCount.coerceIn(2, 4)
        }
        val baseTopPad = (preferences.drawerPaddingDp.coerceIn(0, 32) / 2f + 4f).dp
        val baseBottomPad = (preferences.drawerPaddingDp.coerceIn(0, 32) / 2f + 8f).dp
        val rawHeightBasedSide = if (maxHeight.value.isFinite()) {
            val usableH = (maxHeight - baseTopPad - baseBottomPad - (minGridSpacing * (desiredVisibleRows - 1)))
                .coerceAtLeast(140.dp)
            ((usableH / desiredVisibleRows) - labelReserve)
                .coerceAtLeast(44.dp)
        } else {
            adaptive.drawerCategoryCardMaxSide
        }
        val adaptiveMaxSide = if (targetCols <= 2 && !adaptive.isTablet) {
            widthBasedSide.coerceAtMost(320.dp)
        } else {
            adaptive.drawerCategoryCardMaxSide
        }
        val baseCardSide = minOf(
            widthBasedSide / 1.10f,
            rawHeightBasedSide,
            minOf(adaptiveMaxSide, 260.dp) / 1.10f
        ).coerceAtLeast(40.dp)
        val cardVisualSide = (baseCardSide * folderScale)
            .coerceIn(40.dp, minOf(widthBasedSide, adaptiveMaxSide))
        val computedCardSide = maxOf(baseCardSide, cardVisualSide)
            .coerceIn(minOf(48.dp, widthBasedSide), widthBasedSide)
        val cardFitRatio = (baseCardSide.value / 128f).coerceIn(0.50f, 1.55f)

        // Uniform column width and parallel row spacing
        val expandedRowSpacing = if (targetCols > 1) {
            val remainingW = (availableW - computedCardSide * targetCols).coerceAtLeast(0.dp)
            val fullSpanGap = (remainingW / (targetCols - 1)).coerceAtLeast(minGridSpacing)
            if (fullSpanGap > minGridSpacing * 2.2f) {
                (remainingW / (targetCols + 1)).coerceAtLeast(minGridSpacing)
            } else {
                fullSpanGap
            }
        } else {
            0.dp
        }

        // Parallel uniform row block height: every card + fixed label slot matches across the grid
        val rowBlockHeight = maxOf(cardVisualSide + labelReserve, 48.dp)
        val minAllRowsHeight = (rowBlockHeight * rowCount) + (minGridSpacing * (rowCount - 1).coerceAtLeast(0))
        val verticalSpaceAvailable = if (maxHeight.value.isFinite()) {
            (maxHeight - baseTopPad - baseBottomPad).coerceAtLeast(rowBlockHeight)
        } else {
            minAllRowsHeight
        }
        val fitsOnOneScreen = maxHeight.value.isFinite() && minAllRowsHeight <= verticalSpaceAvailable
        val evenVerticalGap = if (fitsOnOneScreen && rowCount > 1) {
            val rawExtra = (maxHeight - (rowBlockHeight * rowCount)).coerceAtLeast(0.dp)
            val balanced = rawExtra / (rowCount + 1)
            if (balanced >= minGridSpacing) {
                balanced.coerceAtMost(48.dp)
            } else {
                ((maxHeight - baseTopPad - baseBottomPad - (rowBlockHeight * rowCount)) / (rowCount - 1))
                    .coerceAtLeast(minGridSpacing)
            }
        } else {
            minGridSpacing
        }
        val effectiveTopPad = if (fitsOnOneScreen) {
            if (rowCount > 1) evenVerticalGap.coerceIn(baseTopPad, 32.dp)
            else ((maxHeight - rowBlockHeight) / 2f).coerceAtLeast(baseTopPad)
        } else {
            baseTopPad
        }
        val effectiveBottomPad = if (fitsOnOneScreen && rowCount > 1) {
            evenVerticalGap.coerceIn(baseBottomPad, 32.dp)
        } else {
            baseBottomPad
        }

        if (folders.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
                    .testTag("drawer_folders_empty_state")
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.9f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tonalElevation = 4.dp,
                    modifier = Modifier.widthIn(max = 360.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 22.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FolderOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "No category folders",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Create folders and pick apps one at a time, or auto-sort your apps into categories.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (onCreateNewFolder != null) {
                                Button(
                                    onClick = onCreateNewFolder,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("drawer_empty_new_folder_button")
                                ) {
                                    Text("New Folder")
                                }
                            }
                            if (onResetAutoFolders != null) {
                                OutlinedButton(
                                    onClick = onResetAutoFolders,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("drawer_empty_autosort_button")
                                ) {
                                    Text("Auto-Sort")
                                }
                            }
                        }
                    }
                }
            }
        } else {
        Column(
            verticalArrangement = Arrangement.spacedBy(evenVerticalGap),
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(folderScrollState, enabled = !isDraggingCategory)
                .padding(top = effectiveTopPad, bottom = effectiveBottomPad)
        ) {
            val dragThresholdPx = with(density) { 28.dp.toPx() }
            val rows = remember(folders, targetCols) { folders.chunked(targetCols) }
            val folderLabelStyle = drawerLabelTextStyle(preferences)
            val cardMetrics = remember(
                cardVisualSide,
                folderScale,
                roundnessPercent,
                preferences.drawerIconSizeDp,
                cardFitRatio,
                preferences.drawerFolderPaddingDp
            ) {
                resolveDrawerFolderMetrics(
                    availableSide = cardVisualSide,
                    folderScale = folderScale,
                    roundnessPercent = roundnessPercent,
                    drawerIconSizeDp = preferences.drawerIconSizeDp,
                    cardFitRatio = cardFitRatio,
                    bezelPaddingDp = preferences.drawerFolderPaddingDp
                )
            }
            rows.forEach { rowFolders ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(expandedRowSpacing, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rowFolders.forEach { folder ->
                        val effectiveColorHex = folder.colorHex ?: preferences.drawerFolderColorHex
                        val bgOpacity = preferences.drawerFolderBackgroundOpacity.coerceIn(0f, 1f)
                        val bgBlurDp = preferences.drawerFolderBackgroundBlurDp.coerceIn(0f, 24f)
                        val folderBorder = when {
                            preferences.drawerFolderBorderColorHex != null -> Color(preferences.drawerFolderBorderColorHex)
                            !preferences.drawerFolderBackgroundEnabled && effectiveColorHex != null -> Color(effectiveColorHex)
                            !preferences.drawerFolderBackgroundEnabled -> contentTint.copy(alpha = 0.80f)
                            effectiveColorHex != null -> Color(effectiveColorHex).copy(alpha = 0.55f)
                            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        }

                        var folderBounds by remember(folder.id) { mutableStateOf<Rect?>(null) }
                        var folderCoords by remember(folder.id) { mutableStateOf<LayoutCoordinates?>(null) }
                        var isPressed by remember(folder.id) { mutableStateOf(false) }
                        var isThisCategoryDragging by remember(folder.id) { mutableStateOf(false) }
                        val latestFolder by rememberUpdatedState(folder)
                        val latestOnOpen by rememberUpdatedState(onOpenFolder)
                        val latestOnCustomize by rememberUpdatedState(onCustomizeFolder)
                        val latestStartDrag by rememberUpdatedState(onStartCategoryDrag)
                        val latestUpdateDrag by rememberUpdatedState(onUpdateCategoryDrag)
                        val latestEndDrag by rememberUpdatedState(onEndCategoryDrag)

                        DisposableEffect(folder.id) {
                            onDispose {
                                if (isThisCategoryDragging) {
                                    isThisCategoryDragging = false
                                    latestEndDrag?.invoke(true)
                                }
                            }
                        }

                        val pressScaleState = animateFloatAsState(
                            targetValue = if (isPressed) 0.94f else 1f,
                            animationSpec = spring(dampingRatio = 0.65f, stiffness = 560f),
                            label = "drawer_folder_press_scale"
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Top,
                            modifier = Modifier
                                .width(computedCardSide)
                                .height(rowBlockHeight)
                                .onGloballyPositioned { coords ->
                                    if (coords.isAttached) {
                                        folderCoords = coords
                                        folderBounds = coords.boundsInRoot()
                                    }
                                }
                                .graphicsLayer {
                                    val s = pressScaleState.value
                                    scaleX = s
                                    scaleY = s
                                }
                                .clip(RoundedCornerShape(18.dp))
                                .semantics(mergeDescendants = true) {
                                    onClick {
                                        latestOnOpen(latestFolder)
                                        true
                                    }
                                    if (!latestHomeLayoutLocked) {
                                        onLongClick {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            latestOnCustomize(latestFolder, folderBounds)
                                            true
                                        }
                                    }
                                }
                                .pointerInput(folder.id, onStartCategoryDrag != null) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = true)
                                        val downInBounds = down.position.x in 0f..size.width.toFloat() &&
                                            down.position.y in 0f..size.height.toFloat()
                                        if (!downInBounds) return@awaitEachGesture
                                        isPressed = true
                                        val touchSlop = viewConfiguration.touchSlop
                                        val holdSlop = touchSlop * 0.75f
                                        val longPressTimeout = viewConfiguration.longPressTimeoutMillis
                                        var tapped = false
                                        var lastPos = down.position

                                        val beforeTimeoutResult = withTimeoutOrNull(longPressTimeout) {
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                lastPos = change.position
                                                if (event.changes.count { it.pressed } > 1 || change.isConsumed) {
                                                    break
                                                }
                                                if (!change.pressed) {
                                                    val inBounds = change.position.x in 0f..size.width.toFloat() &&
                                                        change.position.y in 0f..size.height.toFloat()
                                                    if (!change.isConsumed && inBounds &&
                                                        (change.position - down.position).getDistance() <= touchSlop
                                                    ) {
                                                        change.consume()
                                                        tapped = true
                                                    }
                                                    break
                                                }
                                                if ((change.position - down.position).getDistance() > holdSlop) {
                                                    break
                                                }
                                            }
                                            true
                                        }

                                        if (tapped) {
                                            isPressed = false
                                            latestOnOpen(latestFolder)
                                            return@awaitEachGesture
                                        }

                                        if (beforeTimeoutResult != null || latestHomeLayoutLocked) {
                                            isPressed = false
                                            return@awaitEachGesture
                                        }

                                        // Long-press fired: drag onto Home screen or release for folder customize editor
                                        isPressed = false
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        val startDragHandler = latestStartDrag
                                        var dragStarted = false
                                        var completedNormally = false
                                        var cancelled = false
                                        var accum = Offset.Zero
                                        var globalPointer = folderCoords
                                            ?.takeIf { it.isAttached }
                                            ?.localToRoot(lastPos)
                                            ?: Offset(
                                                (folderBounds?.left ?: 0f) + lastPos.x,
                                                (folderBounds?.top ?: 0f) + lastPos.y
                                            )

                                        try {
                                            while (true) {
                                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                                val change = event.changes.firstOrNull { it.id == down.id }
                                                if (change == null) {
                                                    if (event.changes.none { it.pressed }) {
                                                        completedNormally = true
                                                    } else {
                                                        cancelled = true
                                                    }
                                                    break
                                                }
                                                if (!dragStarted && event.changes.count { it.pressed } > 1) {
                                                    cancelled = true
                                                    break
                                                }
                                                if (!change.pressed) {
                                                    change.consume()
                                                    completedNormally = true
                                                    break
                                                }
                                                val delta = change.positionChange()
                                                if (delta != Offset.Zero) {
                                                    change.consume()
                                                    accum += delta
                                                    globalPointer = folderCoords
                                                        ?.takeIf { it.isAttached }
                                                        ?.localToRoot(change.position)
                                                        ?: (globalPointer + delta)
                                                    if (!dragStarted && startDragHandler != null && accum.getDistance() >= dragThresholdPx) {
                                                        dragStarted = true
                                                        isThisCategoryDragging = true
                                                        startDragHandler(latestFolder, globalPointer)
                                                    } else if (dragStarted) {
                                                        latestUpdateDrag?.invoke(globalPointer)
                                                    }
                                                } else if (dragStarted) {
                                                    change.consume()
                                                }
                                            }
                                        } finally {
                                            if (dragStarted && isThisCategoryDragging) {
                                                isThisCategoryDragging = false
                                                latestEndDrag?.invoke(cancelled || !completedNormally)
                                            }
                                        }

                                        if (!dragStarted && !cancelled && completedNormally) {
                                            latestOnCustomize(latestFolder, folderBounds)
                                        }
                                    }
                                }
                                .testTag("drawer_folder_${folder.name.lowercase().replace(" ", "_")}")
                        ) {
                            val folderBadgeTotal = if (preferences.notificationDotsEnabled) {
                                folder.apps.asSequence()
                                    .filterNot { it.isInternalSettings }
                                    .distinctBy { it.key.packageName }
                                    .sumOf { app -> preferences.badgeCountForPackage(app.key.packageName) }
                            } else {
                                0
                            }
                            Box(
                                modifier = Modifier
                                    .size(cardVisualSide)
                                    .testTag("drawer_folder_card_${folder.name.lowercase().replace(" ", "_")}")
                            ) {
                                FrostedFolderContainer(
                                    preferences = preferences,
                                    colorHex = effectiveColorHex,
                                    backgroundEnabled = preferences.drawerFolderBackgroundEnabled,
                                    opacity = bgOpacity,
                                    blurDp = bgBlurDp,
                                    shape = folderShape,
                                    showBorder = preferences.drawerFolderShowBorder,
                                    borderColor = folderBorder,
                                    borderWidth = preferences.drawerFolderBorderWidthDp.coerceIn(0.5f, 5f).dp,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                val previewApps = folder.apps.take(4)
                                if (previewApps.isEmpty()) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Text(
                                            text = "Empty",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = contentTint.copy(alpha = 0.55f)
                                        )
                                    }
                                } else {
                                    val miniIconSize = cardMetrics.miniIconSize
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(
                                            cardMetrics.iconSpacing,
                                            Alignment.CenterVertically
                                        ),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(cardMetrics.innerPadding)
                                    ) {
                                        for (row in 0..1) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(
                                                    cardMetrics.iconSpacing,
                                                    Alignment.CenterHorizontally
                                                ),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                for (col in 0..1) {
                                                    val app = previewApps.getOrNull(row * 2 + col)
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier.size(miniIconSize)
                                                    ) {
                                                        if (app != null) {
                                                            val override = preferences.appOverrides[app.key.serialized()]
                                                            val ext = externalIconMap["ComponentInfo{${app.key.packageName}/${app.key.activityName}}"]
                                                                ?: externalIconMap[app.key.packageName]
                                                            ThemedAppIcon(
                                                                app = app,
                                                                iconPackStyle = preferences.iconPackStyle,
                                                                size = miniIconSize,
                                                                override = override,
                                                                externalDrawable = ext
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
                            if (folderBadgeTotal > 0) {
                                NotificationBadgeIndicator(
                                    count = folderBadgeTotal,
                                    style = preferences.notificationBadgeStyle,
                                    colorHex = preferences.notificationBadgeColorHex,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                )
                            }
                        }

                        if (preferences.showAppLabelsDrawer && !preferences.themeHideText) {
                            Box(
                                contentAlignment = Alignment.TopCenter,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(labelReserve)
                                    .padding(top = 5.dp)
                            ) {
                                AppLabelText(
                                    text = "${folder.name} (${folder.apps.size})",
                                    style = folderLabelStyle,
                                    highContrast = preferences.effectiveDrawerLabelHighContrast,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    }
                    repeat((targetCols - rowFolders.size).coerceAtLeast(0)) {
                        Spacer(
                            modifier = Modifier
                                .width(computedCardSide)
                                .height(rowBlockHeight)
                        )
                    }
                }
            }
        }
    }
    }
}

/**
 * Single unified Edit popup opened from the top of the App Drawer.
 * Allows customizing Folder Color and Background plus creating, editing, and auto-sorting folders.
 */
@Composable
fun DrawerFolderStylePopup(
    preferences: LauncherPreferences,
    folders: List<DrawerCategoryFolder>,
    onSetFolderColor: (Long?) -> Unit,
    onSetFolderBackgroundEnabled: (Boolean) -> Unit,
    onSetFolderBackgroundOpacity: (Float) -> Unit,
    onSetFolderBackgroundBlurDp: (Float) -> Unit = {},
    onSetFolderSizeScale: (Float) -> Unit = {},
    onSetFolderCornerRadiusDp: (Int) -> Unit = {},
    onResetFolderStyle: () -> Unit,
    onCreateNewFolder: () -> Unit,
    onEditFolderApps: (DrawerCategoryFolder) -> Unit,
    onResetAutoFolders: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.50f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 8.dp,
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 540.dp)
                .heightIn(max = 660.dp)
                .pointerInput(Unit) { detectTapGestures {} }
                .testTag("drawer_folder_style_popup")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Edit Categories",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = onResetFolderStyle,
                            modifier = Modifier.testTag("folder_style_reset_button")
                        ) {
                            Text("Reset")
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("folder_style_close_button")
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close editor")
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Color swatches
                    Text(
                        text = "Color",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.testTag("folder_style_color_row")
                    ) {
                        FOLDER_COLOR_SWATCHES.forEachIndexed { idx, hex ->
                            val isSelected = preferences.drawerFolderColorHex == hex
                            val swatchColor = hex?.let { Color(it) } ?: MaterialTheme.colorScheme.surfaceContainerHighest
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        shape = CircleShape
                                    )
                                    .clickable { onSetFolderColor(hex) }
                                    .testTag("folder_style_color_$idx")
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = "Selected color",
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

                    if (preferences.drawerFolderBackgroundEnabled) {
                        Column {
                            Text(
                                text = "Backdrop Opacity (${(preferences.drawerFolderBackgroundOpacity * 100).roundToInt()}%)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Slider(
                                value = preferences.drawerFolderBackgroundOpacity,
                                onValueChange = onSetFolderBackgroundOpacity,
                                valueRange = 0f..1f,
                                modifier = Modifier.testTag("folder_style_bg_opacity_slider")
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Frosted Blur (${preferences.drawerFolderBackgroundBlurDp.roundToInt()} dp)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Slider(
                                value = preferences.drawerFolderBackgroundBlurDp,
                                onValueChange = onSetFolderBackgroundBlurDp,
                                valueRange = 0f..24f,
                                modifier = Modifier.testTag("folder_style_bg_blur_slider")
                            )
                        }
                    }

                    // Size & Roundness
                    Column {
                        Text(
                            text = "Size (${(preferences.drawerFolderSizeScale * 100).roundToInt()}%)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Slider(
                            value = preferences.drawerFolderSizeScale.coerceIn(
                                com.example.model.MIN_DRAWER_FOLDER_SIZE_SCALE,
                                com.example.model.MAX_DRAWER_FOLDER_SIZE_SCALE
                            ),
                            onValueChange = onSetFolderSizeScale,
                            valueRange = com.example.model.MIN_DRAWER_FOLDER_SIZE_SCALE..com.example.model.MAX_DRAWER_FOLDER_SIZE_SCALE,
                            modifier = Modifier.testTag("folder_style_size_slider")
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val roundness = preferences.drawerFolderCornerRadiusDp.coerceIn(6, 50)
                        val roundnessLabel = if (roundness >= 48) "Circle" else "$roundness%"
                        Text(
                            text = "Roundness ($roundnessLabel)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Slider(
                            value = roundness.toFloat(),
                            onValueChange = { onSetFolderCornerRadiusDp(it.roundToInt()) },
                            valueRange = 6f..50f,
                            modifier = Modifier.testTag("folder_style_roundness_slider")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    // Manage Folders actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = {
                                onDismiss()
                                onCreateNewFolder()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("drawer_add_folder_button")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("New Folder")
                        }
                        if (preferences.drawerFoldersCustomized) {
                            TextButton(
                                onClick = onResetAutoFolders,
                                modifier = Modifier.testTag("drawer_folders_reset_button")
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Auto-sort")
                            }
                        }
                    }

                    if (folders.isNotEmpty()) {
                        Text(
                            text = "Folders (tap to edit apps)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            folders.forEach { folder ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            onDismiss()
                                            onEditFolderApps(folder)
                                        }
                                        .testTag("folder_style_manage_${folder.id}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Outlined.Folder,
                                                contentDescription = null,
                                                tint = (folder.colorHex ?: preferences.drawerFolderColorHex)
                                                    ?.let { Color(it) }
                                                    ?: MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = folder.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(
                                            text = "${folder.apps.size} apps",
                                            style = MaterialTheme.typography.labelSmall,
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

@Composable
fun DrawerCategoriesEditorDialog(
    preferences: LauncherPreferences,
    folders: List<DrawerCategoryFolder>,
    onCreateNewCategory: () -> Unit,
    onEditCategoryApps: (DrawerCategoryFolder) -> Unit,
    onResetAutoCategories: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.50f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 8.dp,
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 540.dp)
                .heightIn(max = 660.dp)
                .pointerInput(Unit) { detectTapGestures {} }
                .testTag("drawer_categories_editor_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Manage Categories",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("drawer_categories_close_button")
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close category manager")
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = {
                                onDismiss()
                                onCreateNewCategory()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("drawer_add_category_button")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("New Category")
                        }
                        if (preferences.drawerFoldersCustomized) {
                            TextButton(
                                onClick = onResetAutoCategories,
                                modifier = Modifier.testTag("drawer_categories_reset_button")
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Auto-sort")
                            }
                        }
                    }

                    Text(
                        text = "Tap a category to edit its apps or rename it",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        folders.forEach { folder ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        onDismiss()
                                        onEditCategoryApps(folder)
                                    }
                                    .testTag("drawer_category_edit_${folder.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Folder,
                                            contentDescription = null,
                                            tint = (folder.colorHex ?: preferences.drawerFolderColorHex)
                                                ?.let { Color(it) }
                                                ?: MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = folder.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "${folder.apps.size} ${if (folder.apps.size == 1) "app" else "apps"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = "Edit ${folder.name}",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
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

@Composable
fun CategoryFolderModalOverlay(
    folder: DrawerCategoryFolder,
    preferences: LauncherPreferences,
    externalIconMap: Map<String, Drawable>,
    onLaunchApp: (LauncherAppInfo) -> Unit,
    onLongPressApp: (LauncherAppInfo, Offset) -> Unit,
    onStartAppDrag: (LauncherAppInfo, Offset) -> Unit,
    onUpdateAppDrag: (Offset) -> Unit,
    onEndAppDrag: (cancelled: Boolean) -> Unit,
    onRenameFolder: (String) -> Unit = {},
    onEditFolderApps: (DrawerCategoryFolder) -> Unit = {},
    onCustomizeBackdrop: (DrawerCategoryFolder, Rect?) -> Unit = { _, _ -> },
    onDismissHelpTip: (String) -> Unit = {},
    onDismiss: () -> Unit,
    isDraggingApp: Boolean = false,
    isInteractive: Boolean = true,
    cardModifier: Modifier = Modifier
) {
    var editingName by remember(folder.id) { mutableStateOf(false) }
    var nameDraft by remember(folder.id, folder.name) { mutableStateOf(folder.name) }
    var modalBounds by remember(folder.id) { mutableStateOf<Rect?>(null) }

    fun dismissAndCommitRename() {
        if (editingName) {
            onRenameFolder(nameDraft)
            editingName = false
        }
        onDismiss()
    }

    val latestIsInteractive by rememberUpdatedState(isInteractive && !isDraggingApp)
    val latestDismissAndCommitRename by rememberUpdatedState(::dismissAndCommitRename)

    BackHandler(enabled = latestIsInteractive) {
        if (editingName) {
            onRenameFolder(nameDraft)
            editingName = false
        } else {
            onDismiss()
        }
    }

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
    val categoryWallpaperLum = com.example.ui.components.rememberAdaptiveWallpaperLuminance(
        style = effectiveCategoryWallpaperStyle,
        customWallpaperUri = effectiveCategoryWallpaperUri
    )
    val drawerBaseLum = com.example.ui.components.drawerEffectiveLuminance(preferences)
    val isCategoryClear = !useWallpaper && (!bgEnabled || categoryOpacity <= 0.01f)
    val isCategorySolid = !useWallpaper && bgEnabled && categoryOpacity > 0.01f && categoryBlurDp <= 0.5f
    val overlayContentColor = if (useWallpaper) {
        val tintAlpha = if (categoryColorHex != null) (categoryOpacity * 0.45f).coerceIn(0f, 0.72f) else 0f
        val blendedLum = baseOverlayColor.luminance() * tintAlpha + categoryWallpaperLum * (1f - tintAlpha)
        com.example.ui.components.contrastingInkColorForLuminance(blendedLum)
    } else {
        val backdropLum = if (isCategoryClear || isCategorySolid) categoryWallpaperLum else drawerBaseLum
        val blendedLum = com.example.ui.components.effectiveSurfaceLuminance(
            backdropLuminance = backdropLum,
            backgroundEnabled = bgEnabled,
            surfaceColor = baseOverlayColor,
            opacity = categoryOpacity,
            blurDp = categoryBlurDp
        )
        com.example.ui.components.contrastingInkColorForLuminance(blendedLum)
    }
    val overlaySecondaryColor = overlayContentColor.copy(alpha = 0.78f)
    val overlayDividerColor = overlayContentColor.copy(alpha = 0.22f)
    val isWindowPopup = preferences.homeFolderOpenStyle == HomeFolderOpenStyle.WINDOW_POPUP
    val fullscreenWidthFrac = preferences.fullscreenFolderWidthPercent.coerceIn(65, 100) / 100f
    val fullscreenHeightFrac = preferences.fullscreenFolderHeightPercent.coerceIn(50, 100) / 100f
    val isResizedFullscreen = isWindowPopup ||
        preferences.fullscreenFolderWidthPercent < 100 ||
        preferences.fullscreenFolderHeightPercent < 100
    val modalShape = when {
        isWindowPopup -> RoundedCornerShape(24.dp)
        isResizedFullscreen -> RoundedCornerShape(preferences.fullscreenFolderCornerRadiusDp.coerceIn(0, 36).dp)
        else -> RoundedCornerShape(0.dp)
    }

    // Unscaled full-screen pointer barrier prevents touches from leaking while interactive,
    // without swallowing events once closing animation starts.
    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Final)
                        if (latestIsInteractive) {
                            event.changes.forEach { it.consume() }
                        }
                        if (event.changes.none { it.pressed }) break
                    }
                }
            }
    ) {
        val parentAdaptive = remember(maxWidth, maxHeight) {
            calculateAdaptiveLayoutMetrics(maxWidth, maxHeight)
        }
        val popupWidthFrac = (preferences.windowFolderWidthPercent.coerceIn(48, 92) / 100f).coerceAtMost(0.76f)
        val popupMaxHeightFrac = (preferences.windowFolderHeightPercent.coerceIn(28, 76) / 100f).coerceAtMost(0.56f)
        val popupWidth = (maxWidth * popupWidthFrac).coerceIn(210.dp, if (parentAdaptive.isTablet) 360.dp else 308.dp)
        val popupMaxHeight = (maxHeight * popupMaxHeightFrac).coerceIn(188.dp, if (parentAdaptive.isTablet) 420.dp else 380.dp)

        if (isResizedFullscreen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (isCategoryClear) Color.Transparent else Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        enabled = latestIsInteractive,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { latestDismissAndCommitRename() }
                    )
            )
        }

        val modalContainerModifier = if (isWindowPopup) {
            cardModifier
                .width(popupWidth)
                .heightIn(min = 168.dp, max = popupMaxHeight)
                .onGloballyPositioned { coords ->
                    if (coords.isAttached) modalBounds = coords.boundsInRoot()
                }
                .clip(modalShape)
                .border(
                    width = 1.dp,
                    color = overlayContentColor.copy(alpha = 0.16f),
                    shape = modalShape
                )
                .graphicsLayer { alpha = if (isDraggingApp) 0f else 1f }
                .testTag("drawer_folder_modal")
        } else {
            cardModifier
                .fillMaxWidth(fullscreenWidthFrac)
                .fillMaxHeight(fullscreenHeightFrac)
                .onGloballyPositioned { coords ->
                    if (coords.isAttached) modalBounds = coords.boundsInRoot()
                }
                .clip(modalShape)
                .graphicsLayer { alpha = if (isDraggingApp) 0f else 1f }
                .testTag("drawer_folder_modal")
        }

        Box(modifier = modalContainerModifier) {
            if (useWallpaper) {
                com.example.ui.components.WallpaperBackground(
                    style = effectiveCategoryWallpaperStyle,
                    customWallpaperUri = effectiveCategoryWallpaperUri,
                    blurDp = categoryBlurDp,
                    opaqueSystemLiveBackdrop = true,
                    modifier = Modifier.matchParentSize()
                )
                if (categoryColorHex != null && categoryOpacity > 0.01f) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(baseOverlayColor.copy(alpha = (categoryOpacity * 0.45f).coerceIn(0f, 0.72f)))
                    )
                }
            } else {
                com.example.ui.components.FrostedFolderContainer(
                    preferences = preferences,
                    colorHex = categoryColorHex,
                    backgroundEnabled = bgEnabled,
                    opacity = categoryOpacity,
                    blurDp = categoryBlurDp,
                    shape = RoundedCornerShape(0.dp),
                    showBorder = false,
                    modifier = Modifier.matchParentSize()
                ) {}
            }

            Box(
                modifier = (if (isWindowPopup) Modifier.fillMaxWidth() else Modifier.fillMaxSize())
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = true)
                            if (!latestIsInteractive) return@awaitEachGesture
                            val touchSlop = viewConfiguration.touchSlop
                            var moved = false
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Main)
                                if (event.changes.count { it.pressed } > 1) {
                                    moved = true
                                }
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (change.isConsumed) {
                                    moved = true
                                }
                                if ((change.position - down.position).getDistance() > touchSlop) {
                                    moved = true
                                }
                                if (!change.pressed) {
                                    if (!moved && !change.isConsumed && latestIsInteractive) {
                                        change.consume()
                                        latestDismissAndCommitRename()
                                    }
                                    break
                                }
                            }
                        }
                    }
                    .semantics {
                        onClick {
                            if (latestIsInteractive) {
                                latestDismissAndCommitRename()
                                true
                            } else {
                                false
                            }
                        }
                    }
                    .then(
                        if (isWindowPopup) {
                            Modifier
                        } else {
                            Modifier
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .windowInsetsPadding(WindowInsets.navigationBars)
                        }
                    )
                    .testTag("drawer_folder_background_dismiss"),
                contentAlignment = Alignment.TopCenter
            ) {
                if (isWindowPopup) {
                    // Compact windowed popup layout
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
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
                                    label = { Text("Title", color = overlaySecondaryColor) },
                                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = overlayContentColor,
                                        unfocusedTextColor = overlayContentColor,
                                        focusedBorderColor = overlayContentColor.copy(alpha = 0.85f),
                                        unfocusedBorderColor = overlayContentColor.copy(alpha = 0.45f),
                                        cursorColor = overlayContentColor
                                    ),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            onRenameFolder(nameDraft)
                                            editingName = false
                                        }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("drawer_folder_name_input")
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                IconButton(
                                    onClick = {
                                        onRenameFolder(nameDraft)
                                        editingName = false
                                    },
                                    modifier = Modifier.testTag("drawer_folder_save_name")
                                ) {
                                    Icon(
                                        Icons.Outlined.Check,
                                        contentDescription = "Save name",
                                        tint = overlayContentColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { editingName = true }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                        .testTag("drawer_folder_title_button")
                                ) {
                                    val popupTitleStyle = com.example.ui.components.globalTextStyle(
                                        preferences = preferences,
                                        defaultColor = overlayContentColor,
                                        baseSizeSp = 17f,
                                        boldOverride = true,
                                        enforceDefaultColorContrast = true
                                    )
                                    val popupCountStyle = com.example.ui.components.globalTextStyle(
                                        preferences = preferences,
                                        defaultColor = overlaySecondaryColor,
                                        baseSizeSp = 11f,
                                        enforceDefaultColorContrast = true
                                    )
                                    Text(
                                        text = folder.name,
                                        style = popupTitleStyle,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("drawer_folder_page_title")
                                    )
                                    Text(
                                        text = "${folder.apps.size} ${if (folder.apps.size == 1) "app" else "apps"}",
                                        style = popupCountStyle
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (editingName) {
                                            onRenameFolder(nameDraft)
                                            editingName = false
                                        }
                                        onCustomizeBackdrop(folder, if (isWindowPopup) modalBounds else null)
                                    },
                                    modifier = Modifier.testTag("drawer_folder_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Settings,
                                        contentDescription = "Customize folder backdrop",
                                        tint = overlayContentColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (editingName) {
                                            onRenameFolder(nameDraft)
                                            editingName = false
                                        }
                                        onEditFolderApps(folder)
                                    },
                                    modifier = Modifier.testTag("drawer_folder_edit_apps_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = "Edit category apps",
                                        tint = overlayContentColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = ::dismissAndCommitRename,
                                    modifier = Modifier.testTag("drawer_folder_close_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Close folder",
                                        tint = overlayContentColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        HorizontalDivider(color = overlayDividerColor)
                        Spacer(modifier = Modifier.height(6.dp))

                        if (folder.apps.isEmpty()) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp)
                            ) {
                                Text(
                                    text = "No apps in this category yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = overlaySecondaryColor
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                FilledTonalButton(
                                    onClick = {
                                        onDismiss()
                                        onEditFolderApps(folder)
                                    },
                                    modifier = Modifier.testTag("drawer_folder_empty_add_apps_button")
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add Apps")
                                }
                            }
                        } else {
                            val popupCols = minOf(
                                parentAdaptive.effectiveDrawerOpenedFolderColumns(preferences.drawerGridColumns),
                                4
                            ).coerceAtLeast(3)
                            val hSpacing = 4.dp
                            val vSpacing = 8.dp
                            val gridAvailWidth = (popupWidth - 28.dp).coerceAtLeast(160.dp)
                            val cellWidth = ((gridAvailWidth - hSpacing * (popupCols - 1)) / popupCols).coerceAtLeast(44.dp)
                            val labelReserve = if (preferences.showAppLabelsDrawer && !preferences.themeHideText) {
                                (preferences.effectiveDrawerLabelSizeSp * 2 + 6).dp
                            } else {
                                8.dp
                            }
                            val compactIconDp = parentAdaptive.adaptiveDrawerIconSizeDp(
                                requestedDp = (preferences.drawerIconSizeDp * 0.80f).roundToInt().coerceIn(34, 46),
                                cellWidth = cellWidth,
                                cellHeight = cellWidth + labelReserve + 8.dp,
                                labelReserveDp = labelReserve
                            ).coerceIn(34, 46)
                            val maxGridHeight = (popupMaxHeight - 74.dp).coerceAtLeast(110.dp)

                            LazyVerticalGrid(
                                columns = GridCells.Fixed(popupCols),
                                verticalArrangement = Arrangement.spacedBy(vSpacing),
                                horizontalArrangement = Arrangement.spacedBy(hSpacing),
                                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = maxGridHeight)
                            ) {
                                items(folder.apps, key = { it.key.serialized() }) { app ->
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 2.dp, vertical = 2.dp)
                                    ) {
                                        DrawerGridAppTile(
                                            app = app,
                                            preferences = preferences,
                                            externalIconMap = externalIconMap,
                                            onLaunchApp = {
                                                if (latestIsInteractive) {
                                                    if (!preferences.drawerRememberPosition) {
                                                        onDismiss()
                                                    }
                                                    onLaunchApp(it)
                                                }
                                            },
                                            onLongPressApp = onLongPressApp,
                                            onStartAppDrag = { dragged, offset ->
                                                onStartAppDrag(dragged, offset)
                                            },
                                            onUpdateAppDrag = onUpdateAppDrag,
                                            onEndAppDrag = { cancelled ->
                                                onEndAppDrag(cancelled)
                                                onDismiss()
                                            },
                                            labelColorOverride = overlayContentColor,
                                            iconSizeDpOverride = compactIconDp,
                                            isInteractive = isInteractive && !isDraggingApp,
                                            modifier = Modifier.widthIn(min = 48.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Fullscreen edge-to-edge layout scaled to fill the entire screen
                    BoxWithConstraints(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        val adaptive = remember(maxWidth, maxHeight) {
                            calculateAdaptiveLayoutMetrics(maxWidth, maxHeight)
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    horizontal = if (adaptive.isTablet) 24.dp else 14.dp,
                                    vertical = if (adaptive.isTablet) 14.dp else 8.dp
                                )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)
                            ) {
                                IconButton(
                                    onClick = {
                                        if (editingName) {
                                            onRenameFolder(nameDraft)
                                            editingName = false
                                        }
                                        onCustomizeBackdrop(folder, null)
                                    },
                                    modifier = Modifier.testTag("drawer_folder_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Settings,
                                        contentDescription = "Customize folder backdrop",
                                        tint = overlayContentColor
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (editingName) {
                                            onRenameFolder(nameDraft)
                                            editingName = false
                                        }
                                        onEditFolderApps(folder)
                                    },
                                    modifier = Modifier.testTag("drawer_folder_edit_apps_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = "Edit category apps",
                                        tint = overlayContentColor
                                    )
                                }
                                IconButton(
                                    onClick = ::dismissAndCommitRename,
                                    modifier = Modifier.testTag("drawer_folder_close_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Close folder",
                                        tint = overlayContentColor
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            if (editingName) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp)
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
                                        label = { Text("Title", color = overlaySecondaryColor) },
                                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = overlayContentColor,
                                            unfocusedTextColor = overlayContentColor,
                                            focusedBorderColor = overlayContentColor.copy(alpha = 0.85f),
                                            unfocusedBorderColor = overlayContentColor.copy(alpha = 0.45f),
                                            cursorColor = overlayContentColor
                                        ),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                onRenameFolder(nameDraft)
                                                editingName = false
                                            }
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("drawer_folder_name_input")
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    IconButton(
                                        onClick = {
                                            onRenameFolder(nameDraft)
                                            editingName = false
                                        },
                                        modifier = Modifier.testTag("drawer_folder_save_name")
                                    ) {
                                        Icon(
                                            Icons.Outlined.Check,
                                            contentDescription = "Save name",
                                            tint = overlayContentColor
                                        )
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { editingName = true }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                        .testTag("drawer_folder_title_button")
                                ) {
                                    val folderTitleStyle = com.example.ui.components.globalTextStyle(
                                        preferences = preferences,
                                        defaultColor = overlayContentColor,
                                        baseSizeSp = 28f,
                                        boldOverride = true,
                                        enforceDefaultColorContrast = true
                                    )
                                    val folderCountStyle = com.example.ui.components.globalTextStyle(
                                        preferences = preferences,
                                        defaultColor = overlaySecondaryColor,
                                        baseSizeSp = 13.5f,
                                        enforceDefaultColorContrast = true
                                    )
                                    Text(
                                        text = folder.name,
                                        style = folderTitleStyle,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("drawer_folder_page_title")
                                    )
                                    Text(
                                        text = "${folder.apps.size} ${if (folder.apps.size == 1) "app" else "apps"}",
                                        style = folderCountStyle,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = overlayDividerColor)
                            Spacer(modifier = Modifier.height(10.dp))

                            if (com.example.model.HelpTipKeys.DRAWER_FOLDER_EDIT !in preferences.dismissedHelpTips) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = overlayContentColor.copy(alpha = 0.08f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("drawer_folder_edit_tip")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(start = 10.dp, end = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = null,
                                            tint = overlayContentColor.copy(alpha = 0.75f),
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Click Edit Icon to edit folders.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = overlayContentColor.copy(alpha = 0.75f),
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { onDismissHelpTip(com.example.model.HelpTipKeys.DRAWER_FOLDER_EDIT) },
                                            modifier = Modifier.testTag("drawer_folder_edit_tip_dismiss")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = "Dismiss tip",
                                                tint = overlayContentColor.copy(alpha = 0.7f),
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                            }

                            if (folder.apps.isEmpty()) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .padding(vertical = 24.dp)
                                ) {
                                    Text(
                                        text = "No apps in this category yet.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = overlaySecondaryColor
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    FilledTonalButton(
                                        onClick = {
                                            onDismiss()
                                            onEditFolderApps(folder)
                                        },
                                        modifier = Modifier.testTag("drawer_folder_empty_add_apps_button")
                                    ) {
                                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Add Apps")
                                    }
                                }
                            } else {
                                val cols = adaptive.effectiveDrawerOpenedFolderColumns(preferences.drawerGridColumns)
                                val hSpacing = if (adaptive.isTablet) 14.dp else 8.dp
                                val vSpacing = if (adaptive.isTablet) 20.dp else 14.dp
                                BoxWithConstraints(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                ) {
                                    val gridContentPadH = 6.dp
                                    val cellWidth = ((maxWidth - gridContentPadH * 2 - hSpacing * (cols - 1)) / cols).coerceAtLeast(48.dp)
                                    val labelReserve = if (preferences.showAppLabelsDrawer && !preferences.themeHideText) {
                                        (preferences.effectiveDrawerLabelSizeSp * 2 + 8).dp
                                    } else {
                                        10.dp
                                    }
                                    val iconDp = adaptive.adaptiveDrawerIconSizeDp(
                                        requestedDp = (preferences.drawerIconSizeDp * 1.08f).roundToInt().coerceAtMost(84),
                                        cellWidth = cellWidth,
                                        cellHeight = (cellWidth + labelReserve + 12.dp).coerceAtMost(maxHeight),
                                        labelReserveDp = labelReserve
                                    )
                                    LazyVerticalGrid(
                                        columns = GridCells.Fixed(cols),
                                        verticalArrangement = Arrangement.spacedBy(vSpacing),
                                        horizontalArrangement = Arrangement.spacedBy(hSpacing),
                                        contentPadding = PaddingValues(horizontal = gridContentPadH, vertical = 10.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        items(folder.apps, key = { it.key.serialized() }) { app ->
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 2.dp, vertical = 4.dp)
                                            ) {
                                                DrawerGridAppTile(
                                                    app = app,
                                                    preferences = preferences,
                                                    externalIconMap = externalIconMap,
                                                    onLaunchApp = {
                                                        if (latestIsInteractive) {
                                                            if (!preferences.drawerRememberPosition) {
                                                                onDismiss()
                                                            }
                                                            onLaunchApp(it)
                                                        }
                                                    },
                                                    onLongPressApp = onLongPressApp,
                                                    onStartAppDrag = { dragged, offset ->
                                                        // Keep the folder overlay mounted (visually faded to 0f) until drag ends
                                                        // so the tile's pointerInput coroutine is never cancelled mid-drag.
                                                        onStartAppDrag(dragged, offset)
                                                    },
                                                    onUpdateAppDrag = onUpdateAppDrag,
                                                    onEndAppDrag = { cancelled ->
                                                        onEndAppDrag(cancelled)
                                                        onDismiss()
                                                    },
                                                    labelColorOverride = overlayContentColor,
                                                    iconSizeDpOverride = iconDp,
                                                    isInteractive = isInteractive && !isDraggingApp,
                                                    modifier = Modifier.widthIn(min = 48.dp)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizeDrawerFolderDialog(
    existingFolder: DrawerCategoryFolder?,
    allApps: List<LauncherAppInfo>,
    preferences: LauncherPreferences,
    externalIconMap: Map<String, Drawable>,
    onDismiss: () -> Unit,
    onSave: (name: String, selectedAppKeys: List<String>, colorHex: Long?) -> Unit,
    onDelete: (() -> Unit)? = null,
    excludedAppKeys: Set<String> = emptySet(),
    editorSessionKey: Int = 0,
    folderQueue: List<DrawerCategoryFolder> = emptyList(),
    onSelectQueueFolder: ((DrawerCategoryFolder) -> Unit)? = null,
    onSaveAndNext: ((name: String, selectedAppKeys: List<String>, colorHex: Long?, nextFolder: DrawerCategoryFolder) -> Unit)? = null,
    onSaveAndCreateAnother: ((name: String, selectedAppKeys: List<String>, colorHex: Long?) -> Unit)? = null
) {
    val initialSelectedKeys = remember(existingFolder?.id, editorSessionKey) {
        existingFolder?.apps?.map { it.key.serialized() }?.toSet() ?: emptySet()
    }
    var name by remember(existingFolder?.id, editorSessionKey) { mutableStateOf(existingFolder?.name ?: "") }
    var selectedKeys by remember(existingFolder?.id, editorSessionKey) { mutableStateOf(initialSelectedKeys) }
    var selectedColor by remember(existingFolder?.id, editorSessionKey) { mutableStateOf(existingFolder?.colorHex) }
    var search by remember(existingFolder?.id, editorSessionKey) { mutableStateOf("") }
    var showOnlySelected by remember(existingFolder?.id, editorSessionKey) { mutableStateOf(false) }

    val queueIndex = remember(folderQueue, existingFolder?.id) {
        if (existingFolder == null) -1 else folderQueue.indexOfFirst { it.id == existingFolder.id }
    }
    val nextQueueFolder = if (queueIndex >= 0) folderQueue.getOrNull(queueIndex + 1) else null

    val filteredApps = remember(
        allApps,
        excludedAppKeys,
        search,
        showOnlySelected,
        selectedKeys,
        initialSelectedKeys,
        preferences.appOverrides
    ) {
        val q = search.trim().lowercase()
        allApps.filter { app ->
            val key = app.key.serialized()
            if (key in excludedAppKeys && key !in initialSelectedKeys && key !in selectedKeys) {
                return@filter false
            }
            if (showOnlySelected && key !in selectedKeys) return@filter false
            val label = (preferences.appOverrides[key]?.customLabel ?: app.label).lowercase()
            q.isEmpty() || label.contains(q)
        }.sortedWith(
            compareByDescending<LauncherAppInfo> { it.key.serialized() in initialSelectedKeys }
                .thenBy { (preferences.appOverrides[it.key.serialized()]?.customLabel ?: it.label).lowercase() }
        )
    }

    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.52f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 6.dp,
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f)
                .widthIn(max = 600.dp)
                .pointerInput(Unit) { detectTapGestures {} }
                .testTag("drawer_folder_edit_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                // Header row with title, selection count, and step indicator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (existingFolder == null) "New Folder" else "Select Folder Apps",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ) {
                            Text(
                                text = "${selectedKeys.size} apps",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (queueIndex >= 0 && folderQueue.size > 1) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier
                                    .semantics(mergeDescendants = true) {}
                                    .testTag("drawer_folder_step_indicator")
                            ) {
                                Text(
                                    text = "${queueIndex + 1}/${folderQueue.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    if (onDelete != null) {
                        IconButton(
                            onClick = {
                                onDelete()
                                onDismiss()
                            },
                            modifier = Modifier.testTag("drawer_folder_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete folder",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                // Quick folder stepper strip for selecting apps one folder at a time
                if (existingFolder != null && folderQueue.size > 1 && onSelectQueueFolder != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("drawer_folder_queue_row")
                    ) {
                        items(folderQueue, key = { it.id }) { qFolder ->
                            val isCurrent = qFolder.id == existingFolder.id
                            FilterChip(
                                selected = isCurrent,
                                onClick = {
                                    if (!isCurrent) {
                                        onSelectQueueFolder(qFolder)
                                    }
                                },
                                label = {
                                    Text(
                                        text = "${qFolder.name} (${qFolder.apps.size})",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("drawer_folder_queue_chip_${qFolder.id}")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Compact folder name input
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("Folder name (e.g. Work, Social)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("drawer_folder_name_input")
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Inline Tint row (compact single line)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Tint",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FOLDER_COLOR_SWATCHES.forEachIndexed { idx, hex ->
                        val isSelected = selectedColor == hex
                        val swatchColor = hex?.let { Color(it) } ?: MaterialTheme.colorScheme.surfaceContainerHighest
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = hex }
                                .testTag("drawer_folder_color_$idx")
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "Selected tint",
                                    tint = if (swatchColor.luminance() > 0.5f) {
                                        Color(0xFF1A1C19)
                                    } else {
                                        Color.White
                                    },
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                val isAutoRecentFolder = existingFolder?.id == RECENTLY_UPDATED_FOLDER_ID
                if (isAutoRecentFolder) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Apps installed or updated in the last 14 days are included here automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        val gridCols = if (maxWidth >= 460.dp) 5 else 4
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(gridCols),
                            contentPadding = PaddingValues(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("drawer_folder_apps_list")
                        ) {
                            val autoApps = existingFolder.apps
                            items(autoApps, key = { it.key.serialized() }) { app ->
                                val key = app.key.serialized()
                                val override = preferences.appOverrides[key]
                                val ext = externalIconMap["ComponentInfo{${app.key.packageName}/${app.key.activityName}}"]
                                    ?: externalIconMap[app.key.packageName]
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(4.dp)
                                        .testTag("drawer_folder_app_row_${app.key.packageName}")
                                ) {
                                    ThemedAppIcon(
                                        app = app,
                                        iconPackStyle = preferences.iconPackStyle,
                                        size = 42.dp,
                                        override = override,
                                        externalDrawable = ext
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = override?.customLabel ?: app.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Search bar + Selected filter chip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = { Text("Search apps…") },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            trailingIcon = if (search.isNotEmpty()) {
                                {
                                    IconButton(onClick = { search = "" }) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Clear search", modifier = Modifier.size(16.dp))
                                    }
                                }
                            } else null,
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("drawer_folder_app_search")
                        )
                        FilterChip(
                            selected = showOnlySelected,
                            onClick = { showOnlySelected = !showOnlySelected },
                            label = { Text("Selected") },
                            modifier = Modifier.testTag("drawer_folder_filter_selected")
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    // App selection grid with checkmark badges
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        val gridCols = if (maxWidth >= 460.dp) 5 else 4
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(gridCols),
                            contentPadding = PaddingValues(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("drawer_folder_apps_list")
                        ) {
                            if (filteredApps.isEmpty()) {
                                item(span = { GridItemSpan(gridCols) }) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 28.dp)
                                    ) {
                                        val emptyText = when {
                                            showOnlySelected -> "No apps selected yet"
                                            search.isNotBlank() -> "No matching apps"
                                            excludedAppKeys.isNotEmpty() -> "All apps are already in other folders"
                                            else -> "No matching apps"
                                        }
                                        Text(
                                            text = emptyText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            } else {
                                items(filteredApps, key = { it.key.serialized() }) { app ->
                                    val key = app.key.serialized()
                                    val checked = key in selectedKeys
                                    val override = preferences.appOverrides[key]
                                    val ext = externalIconMap["ComponentInfo{${app.key.packageName}/${app.key.activityName}}"]
                                        ?: externalIconMap[app.key.packageName]
                                    val labelText = override?.customLabel ?: app.label
                                    val tileBg = if (checked) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    } else {
                                        Color.Transparent
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(tileBg)
                                            .then(
                                                if (checked) {
                                                    Modifier.border(
                                                        width = 1.5.dp,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        shape = RoundedCornerShape(14.dp)
                                                    )
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .semantics { selected = checked }
                                            .clickable {
                                                selectedKeys = if (checked) selectedKeys - key else selectedKeys + key
                                            }
                                            .padding(horizontal = 4.dp, vertical = 8.dp)
                                            .testTag("drawer_folder_app_row_${app.key.packageName}")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.size(54.dp)
                                        ) {
                                            ThemedAppIcon(
                                                app = app,
                                                iconPackStyle = preferences.iconPackStyle,
                                                size = 42.dp,
                                                override = override,
                                                externalDrawable = ext
                                            )
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (checked) {
                                                            MaterialTheme.colorScheme.primary
                                                        } else {
                                                            MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f)
                                                        }
                                                    )
                                                    .border(
                                                        width = if (checked) 1.5.dp else 1.dp,
                                                        color = if (checked) {
                                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                                        } else {
                                                            MaterialTheme.colorScheme.outlineVariant
                                                        },
                                                        shape = CircleShape
                                                    )
                                                    .then(
                                                        if (checked) {
                                                            Modifier.testTag("drawer_folder_app_checked_${app.key.packageName}")
                                                        } else {
                                                            Modifier
                                                        }
                                                    )
                                            ) {
                                                if (checked) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Check,
                                                        contentDescription = "Selected $labelText",
                                                        tint = MaterialTheme.colorScheme.onPrimary,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = labelText,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Spacer(modifier = Modifier.height(10.dp))

                fun orderedSelectedKeys(): List<String> {
                    return if (isAutoRecentFolder) {
                        emptyList()
                    } else {
                        allApps.map { it.key.serialized() }.filter { it in selectedKeys }
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (selectedKeys.isNotEmpty() && !isAutoRecentFolder) {
                        TextButton(
                            onClick = { selectedKeys = emptySet() },
                            modifier = Modifier.testTag("drawer_folder_clear_selection")
                        ) {
                            Text("Clear all")
                        }
                    }
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    if (nextQueueFolder != null && onSaveAndNext != null) {
                        FilledTonalButton(
                            onClick = {
                                onSaveAndNext(
                                    name.trim().ifBlank { "Folder" },
                                    orderedSelectedKeys(),
                                    selectedColor,
                                    nextQueueFolder
                                )
                            },
                            modifier = Modifier.testTag("drawer_folder_save_next_button")
                        ) {
                            Text("Save & Next")
                        }
                    } else if (existingFolder == null && onSaveAndCreateAnother != null) {
                        FilledTonalButton(
                            onClick = {
                                onSaveAndCreateAnother(
                                    name.trim().ifBlank { "Folder" },
                                    orderedSelectedKeys(),
                                    selectedColor
                                )
                            },
                            modifier = Modifier.testTag("drawer_folder_save_add_another_button")
                        ) {
                            Text("Save & Add")
                        }
                    }
                    Button(
                        onClick = {
                            onSave(
                                name.trim().ifBlank { "Folder" },
                                orderedSelectedKeys(),
                                selectedColor
                            )
                            onDismiss()
                        },
                        modifier = Modifier.testTag("drawer_folder_save_button")
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}
