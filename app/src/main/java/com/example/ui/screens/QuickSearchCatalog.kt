package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AirplanemodeActive
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Brightness6
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.model.LauncherAppInfo
import com.example.model.LauncherPreferences
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

internal data class DeviceSettingShortcut(
    val id: String,
    val title: String,
    val subtitle: String,
    val keywords: List<String>,
    val intentAction: String,
    val fallbackAction: String = Settings.ACTION_SETTINGS,
    val icon: ImageVector,
    val showAsQuickChip: Boolean = false
)

internal data class StillSettingShortcut(
    val id: String,
    val title: String,
    val subtitle: String,
    val keywords: List<String>,
    val tab: SettingsTab,
    val icon: ImageVector
)

internal val DEVICE_SETTING_CATALOG: List<DeviceSettingShortcut> = listOf(
    DeviceSettingShortcut(
        id = "wifi",
        title = "Wi-Fi & Internet",
        subtitle = "Networks, saved Wi-Fi & connection",
        keywords = listOf("wifi", "wi-fi", "wireless", "internet", "network", "wlan", "router"),
        intentAction = Settings.ACTION_WIFI_SETTINGS,
        icon = Icons.Outlined.Wifi,
        showAsQuickChip = true
    ),
    DeviceSettingShortcut(
        id = "bluetooth",
        title = "Bluetooth",
        subtitle = "Pair headphones, speakers & devices",
        keywords = listOf("bluetooth", "bt", "headphones", "earbuds", "audio", "pair", "connected"),
        intentAction = Settings.ACTION_BLUETOOTH_SETTINGS,
        icon = Icons.Outlined.Bluetooth,
        showAsQuickChip = true
    ),
    DeviceSettingShortcut(
        id = "display",
        title = "Display & Brightness",
        subtitle = "Brightness, dark theme, refresh rate & timeout",
        keywords = listOf("display", "brightness", "screen", "dark mode", "refresh", "hz", "timeout", "sleep", "font"),
        intentAction = Settings.ACTION_DISPLAY_SETTINGS,
        icon = Icons.Outlined.Brightness6,
        showAsQuickChip = true
    ),
    DeviceSettingShortcut(
        id = "sound",
        title = "Sound & Vibration",
        subtitle = "Volume, ringtones, haptics & media",
        keywords = listOf("sound", "volume", "ringtone", "vibration", "haptics", "audio", "silent", "alarm"),
        intentAction = Settings.ACTION_SOUND_SETTINGS,
        icon = Icons.Outlined.VolumeUp,
        showAsQuickChip = true
    ),
    DeviceSettingShortcut(
        id = "battery",
        title = "Battery",
        subtitle = "Usage, Battery Saver & charging",
        keywords = listOf("battery", "power", "charging", "saver", "drain", "health", "percent"),
        intentAction = Intent.ACTION_POWER_USAGE_SUMMARY,
        fallbackAction = Settings.ACTION_BATTERY_SAVER_SETTINGS,
        icon = Icons.Outlined.BatteryChargingFull,
        showAsQuickChip = true
    ),
    DeviceSettingShortcut(
        id = "storage",
        title = "Storage",
        subtitle = "Free space, apps & cached files",
        keywords = listOf("storage", "space", "memory", "disk", "cache", "cleanup", "files"),
        intentAction = Settings.ACTION_INTERNAL_STORAGE_SETTINGS,
        icon = Icons.Outlined.Storage
    ),
    DeviceSettingShortcut(
        id = "notifications",
        title = "Notifications",
        subtitle = "App alerts, history & bubbles",
        keywords = listOf("notifications", "alerts", "badges", "bubbles", "snooze", "banners"),
        intentAction = Settings.ACTION_ALL_APPS_NOTIFICATION_SETTINGS,
        fallbackAction = Settings.ACTION_SETTINGS,
        icon = Icons.Outlined.Notifications
    ),
    DeviceSettingShortcut(
        id = "dnd",
        title = "Do Not Disturb",
        subtitle = "Silence notifications & focus access",
        keywords = listOf("do not disturb", "dnd", "focus", "mute", "quiet", "bedtime"),
        intentAction = Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS,
        fallbackAction = Settings.ACTION_SOUND_SETTINGS,
        icon = Icons.Outlined.DoNotDisturbOn
    ),
    DeviceSettingShortcut(
        id = "apps",
        title = "Apps & Permissions",
        subtitle = "Manage installed apps, storage & defaults",
        keywords = listOf("apps", "applications", "uninstall", "permissions", "force stop", "clear cache"),
        intentAction = Settings.ACTION_APPLICATION_SETTINGS,
        icon = Icons.Outlined.Apps
    ),
    DeviceSettingShortcut(
        id = "default_apps",
        title = "Default Apps & Home",
        subtitle = "Home launcher, browser, phone & SMS",
        keywords = listOf("default apps", "home app", "launcher", "browser", "assistant", "sms"),
        intentAction = Settings.ACTION_HOME_SETTINGS,
        fallbackAction = Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS,
        icon = Icons.Outlined.Home
    ),
    DeviceSettingShortcut(
        id = "mobile_network",
        title = "Mobile Network & SIM",
        subtitle = "5G, cellular data, roaming & SIMs",
        keywords = listOf("mobile", "cellular", "sim", "esim", "5g", "lte", "data", "carrier", "roaming", "hotspot"),
        intentAction = Settings.ACTION_WIRELESS_SETTINGS,
        icon = Icons.Outlined.SignalCellularAlt
    ),
    DeviceSettingShortcut(
        id = "airplane",
        title = "Airplane Mode",
        subtitle = "Wireless radios & flight mode",
        keywords = listOf("airplane", "flight", "offline", "radio"),
        intentAction = Settings.ACTION_AIRPLANE_MODE_SETTINGS,
        icon = Icons.Outlined.AirplanemodeActive
    ),
    DeviceSettingShortcut(
        id = "vpn",
        title = "VPN",
        subtitle = "Virtual private network profiles",
        keywords = listOf("vpn", "tunnel", "wireguard", "proxy"),
        intentAction = Settings.ACTION_VPN_SETTINGS,
        icon = Icons.Outlined.VpnKey
    ),
    DeviceSettingShortcut(
        id = "nfc",
        title = "NFC & Contactless",
        subtitle = "Tap to pay & NFC toggle",
        keywords = listOf("nfc", "tap to pay", "wallet", "contactless", "google pay"),
        intentAction = Settings.ACTION_NFC_SETTINGS,
        fallbackAction = Settings.ACTION_WIRELESS_SETTINGS,
        icon = Icons.Outlined.Nfc
    ),
    DeviceSettingShortcut(
        id = "cast",
        title = "Cast & Wireless Display",
        subtitle = "Mirror screen to TV or Chromecast",
        keywords = listOf("cast", "chromecast", "mirror", "tv", "wireless display"),
        intentAction = Settings.ACTION_CAST_SETTINGS,
        icon = Icons.Outlined.Cast
    ),
    DeviceSettingShortcut(
        id = "location",
        title = "Location & GPS",
        subtitle = "Location services & app access",
        keywords = listOf("location", "gps", "maps", "tracking", "accuracy"),
        intentAction = Settings.ACTION_LOCATION_SOURCE_SETTINGS,
        icon = Icons.Outlined.LocationOn
    ),
    DeviceSettingShortcut(
        id = "security",
        title = "Security & Lock Screen",
        subtitle = "Fingerprint, face unlock, PIN & screen lock",
        keywords = listOf("security", "lock", "fingerprint", "face unlock", "pin", "password", "biometrics"),
        intentAction = Settings.ACTION_SECURITY_SETTINGS,
        icon = Icons.Outlined.Lock
    ),
    DeviceSettingShortcut(
        id = "privacy",
        title = "Privacy",
        subtitle = "Permission manager, controls & ads",
        keywords = listOf("privacy", "permissions", "ads", "camera access", "mic access", "dashboard"),
        intentAction = Settings.ACTION_PRIVACY_SETTINGS,
        icon = Icons.Outlined.PrivacyTip
    ),
    DeviceSettingShortcut(
        id = "accessibility",
        title = "Accessibility",
        subtitle = "Captions, display size, magnification & TalkBack",
        keywords = listOf("accessibility", "talkback", "captions", "magnification", "bold text", "color correction"),
        intentAction = Settings.ACTION_ACCESSIBILITY_SETTINGS,
        icon = Icons.Outlined.AccessibilityNew
    ),
    DeviceSettingShortcut(
        id = "date_time",
        title = "Date & Time",
        subtitle = "Time zone, 24-hour clock & automatic time",
        keywords = listOf("date", "time", "clock", "timezone", "24 hour"),
        intentAction = Settings.ACTION_DATE_SETTINGS,
        icon = Icons.Outlined.Schedule
    ),
    DeviceSettingShortcut(
        id = "language",
        title = "Languages & Keyboard",
        subtitle = "System language, Gboard & input methods",
        keywords = listOf("language", "keyboard", "input", "gboard", "typing", "locale", "spell"),
        intentAction = Settings.ACTION_LOCALE_SETTINGS,
        fallbackAction = Settings.ACTION_INPUT_METHOD_SETTINGS,
        icon = Icons.Outlined.Language
    ),
    DeviceSettingShortcut(
        id = "accounts",
        title = "Accounts & Passwords",
        subtitle = "Google accounts, sync & autofill",
        keywords = listOf("accounts", "google account", "sync", "passwords", "autofill", "passkeys"),
        intentAction = Settings.ACTION_SYNC_SETTINGS,
        icon = Icons.Outlined.AccountCircle
    ),
    DeviceSettingShortcut(
        id = "wallpaper",
        title = "System Wallpaper",
        subtitle = "Change Android wallpaper & lock screen",
        keywords = listOf("wallpaper", "background", "lock screen", "material you"),
        intentAction = Intent.ACTION_SET_WALLPAPER,
        icon = Icons.Outlined.Wallpaper
    ),
    DeviceSettingShortcut(
        id = "developer",
        title = "Developer Options",
        subtitle = "USB debugging, animations & refresh rate",
        keywords = listOf("developer", "adb", "usb debugging", "animation scale", "debug"),
        intentAction = Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS,
        icon = Icons.Outlined.Code
    ),
    DeviceSettingShortcut(
        id = "about",
        title = "About Phone",
        subtitle = "Android version, model, IMEI & build number",
        keywords = listOf("about", "phone", "device", "android version", "imei", "model", "build number", "update"),
        intentAction = Settings.ACTION_DEVICE_INFO_SETTINGS,
        icon = Icons.Outlined.Info
    ),
    DeviceSettingShortcut(
        id = "system_settings",
        title = "Android Settings",
        subtitle = "Open full device settings",
        keywords = listOf("settings", "android", "system", "preferences", "config"),
        intentAction = Settings.ACTION_SETTINGS,
        icon = Icons.Outlined.Settings,
        showAsQuickChip = true
    )
)

internal val STILL_SETTING_CATALOG: List<StillSettingShortcut> = listOf(
    StillSettingShortcut(
        id = "still_home",
        title = "Still: Home & Dock",
        subtitle = "Grid, dock, search bar, folders, widgets & Google Feed",
        keywords = listOf(
            "still", "home", "dock", "grid", "search bar", "widgets", "folders",
            "google feed", "discover", "wallpaper", "lock layout", "padding"
        ),
        tab = SettingsTab.HOME,
        icon = Icons.Outlined.Home
    ),
    StillSettingShortcut(
        id = "still_appearance",
        title = "Still: Appearance & Icons",
        subtitle = "Theme, Universal Backdrop, icon packs, badges & typography",
        keywords = listOf(
            "still", "appearance", "theme", "universal backdrop", "backdrop", "clear backdrop",
            "icon pack", "icons", "badges", "notification dots", "typography", "font", "blur", "opacity"
        ),
        tab = SettingsTab.APPEARANCE,
        icon = Icons.Outlined.Palette
    ),
    StillSettingShortcut(
        id = "still_drawer",
        title = "Still: App Drawer",
        subtitle = "Layout mode, categories, hidden apps & drawer backdrop",
        keywords = listOf(
            "still", "drawer", "app drawer", "categories", "hidden apps", "sort",
            "vertical", "horizontal", "columns", "list"
        ),
        tab = SettingsTab.APP_DRAWER,
        icon = Icons.Outlined.Apps
    ),
    StillSettingShortcut(
        id = "still_gestures",
        title = "Still: Gestures & Backup",
        subtitle = "Swipe gestures, double tap, backup, restore & reset",
        keywords = listOf(
            "still", "gestures", "swipe", "double tap", "pinch", "backup", "restore",
            "reset", "export", "import", "misc", "miscellaneous"
        ),
        tab = SettingsTab.GESTURES,
        icon = Icons.Outlined.TouchApp
    )
)

internal fun rankQuickSearchApps(
    apps: List<LauncherAppInfo>,
    preferences: LauncherPreferences,
    query: String,
    maxResults: Int = 6
): List<LauncherAppInfo> {
    val q = query.trim().lowercase()
    val visible = apps.filter { it.key.serialized() !in preferences.hiddenKeys }
    if (q.isEmpty()) {
        val byKey = visible.associateBy { it.key.serialized() }
        val result = ArrayList<LauncherAppInfo>(maxResults)
        val seen = HashSet<String>(maxResults * 2)
        for (recentKey in preferences.recentAppKeys) {
            if (result.size >= maxResults) break
            val app = byKey[recentKey]
            if (app != null && seen.add(recentKey)) {
                result.add(app)
            }
        }
        if (result.size < maxResults) {
            for (app in visible) {
                if (result.size >= maxResults) break
                if (seen.add(app.key.serialized())) {
                    result.add(app)
                }
            }
        }
        return result
    }

    return visible.mapNotNull { app ->
        val rawKey = app.key.serialized()
        val label = (preferences.appOverrides[rawKey]?.customLabel ?: app.label).lowercase()
        val pkg = app.key.packageName.lowercase()
        val score = when {
            label == q -> 0
            label.startsWith(q) -> 1
            label.split(' ', '-', '_').any { it.startsWith(q) } -> 2
            label.contains(q) -> 3
            pkg.contains(q) -> 4
            else -> null
        }
        score?.let { app to it }
    }
        .sortedWith(
            compareBy<Pair<LauncherAppInfo, Int>> { it.second }
                .thenBy { (app, _) ->
                    (preferences.appOverrides[app.key.serialized()]?.customLabel ?: app.label).lowercase()
                }
        )
        .take(maxResults)
        .map { it.first }
}

internal fun rankDeviceSettings(query: String, maxResults: Int = 6): List<DeviceSettingShortcut> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return emptyList()
    val tokens = q.split(' ').filter { it.isNotBlank() }

    return DEVICE_SETTING_CATALOG.mapNotNull { item ->
        val titleLower = item.title.lowercase()
        val subtitleLower = item.subtitle.lowercase()
        val score = when {
            titleLower == q -> 0
            titleLower.startsWith(q) -> 1
            item.keywords.any { it == q } -> 1
            item.keywords.any { it.startsWith(q) } -> 2
            titleLower.contains(q) -> 3
            item.keywords.any { it.contains(q) } -> 4
            subtitleLower.contains(q) -> 5
            tokens.size > 1 && tokens.all { t ->
                titleLower.contains(t) || subtitleLower.contains(t) || item.keywords.any { it.contains(t) }
            } -> 6
            else -> null
        }
        score?.let { item to it }
    }
        .sortedWith(compareBy<Pair<DeviceSettingShortcut, Int>> { it.second }.thenBy { it.first.title })
        .take(maxResults)
        .map { it.first }
}

internal fun rankStillSettings(query: String, maxResults: Int = 3): List<StillSettingShortcut> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return emptyList()
    val tokens = q.split(' ').filter { it.isNotBlank() }

    return STILL_SETTING_CATALOG.mapNotNull { item ->
        val titleLower = item.title.lowercase()
        val subtitleLower = item.subtitle.lowercase()
        val score = when {
            titleLower.contains(q) -> 1
            item.keywords.any { it == q } -> 1
            item.keywords.any { it.startsWith(q) } -> 2
            item.keywords.any { it.contains(q) } -> 3
            subtitleLower.contains(q) -> 4
            tokens.size > 1 && tokens.all { t ->
                titleLower.contains(t) || subtitleLower.contains(t) || item.keywords.any { it.contains(t) }
            } -> 5
            else -> null
        }
        score?.let { item to it }
    }
        .sortedWith(compareBy<Pair<StillSettingShortcut, Int>> { it.second }.thenBy { it.first.title })
        .take(maxResults)
        .map { it.first }
}

internal fun launchDeviceSetting(context: Context, shortcut: DeviceSettingShortcut) {
    val candidates = listOf(shortcut.intentAction, shortcut.fallbackAction, Settings.ACTION_SETTINGS).distinct()
    for (action in candidates) {
        val intent = Intent(action).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (launched) return
    }
}

private val DOMAIN_REGEX = Regex(
    "^(https?://)?([a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,}(/\\S*)?$"
)

internal fun detectQuickUrl(query: String): String? {
    val trimmed = query.trim()
    if (trimmed.isEmpty() || trimmed.contains(' ')) return null
    if (!DOMAIN_REGEX.matches(trimmed)) return null
    val normalized = if (trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true)
    ) {
        trimmed
    } else {
        "https://$trimmed"
    }
    return runCatching {
        val uri = Uri.parse(normalized)
        if (!uri.host.isNullOrBlank()) normalized else null
    }.getOrNull()
}

private val PERCENT_OF_REGEX = Regex(
    "^\\s*(\\d+(?:\\.\\d+)?)\\s*%\\s+of\\s+(\\d+(?:\\.\\d+)?)\\s*$",
    RegexOption.IGNORE_CASE
)

internal fun evaluateQuickMath(rawQuery: String): String? {
    val trimmed = rawQuery.trim()
    if (trimmed.length < 3 || trimmed.length > 80) return null

    // Support natural phrasing like "15% of 80"
    PERCENT_OF_REGEX.matchEntire(trimmed)?.let { match ->
        val pct = match.groupValues[1].toDoubleOrNull() ?: return null
        val base = match.groupValues[2].toDoubleOrNull() ?: return null
        return formatMathResult((pct / 100.0) * base)
    }

    val normalized = trimmed
        .replace('×', '*')
        .replace('÷', '/')
        .replace('−', '-')
        .replace(",", "")

    // Require at least one operator and at least one digit so plain words or single numbers don't trigger
    val hasOperator = normalized.any { it == '+' || it == '-' || it == '*' || it == '/' || it == '%' }
    val hasDigit = normalized.any { it.isDigit() }
    if (!hasOperator || !hasDigit) return null
    if (normalized.any { it !in "0123456789.+-*/()% " }) return null
    // Ignore bare negative number like "-5"
    if (normalized.all { it.isDigit() || it == '.' || it == '-' || it == ' ' } &&
        normalized.trim().indexOf('-', startIndex = 1) < 0
    ) {
        return null
    }

    val result = QuickMathParser(normalized).parseOrNull() ?: return null
    return formatMathResult(result)
}

private fun formatMathResult(value: Double): String? {
    if (!value.isFinite()) return null
    val bd = runCatching {
        BigDecimal.valueOf(value)
            .setScale(6, RoundingMode.HALF_UP)
            .stripTrailingZeros()
    }.getOrNull() ?: return null
    return if (abs(value) >= 1e12) {
        bd.toString()
    } else {
        bd.toPlainString()
    }
}

private class QuickMathParser(private val input: String) {
    private var pos = 0

    fun parseOrNull(): Double? {
        val value = parseExpression() ?: return null
        skipWhitespace()
        return if (pos == input.length) value else null
    }

    private fun skipWhitespace() {
        while (pos < input.length && input[pos].isWhitespace()) pos++
    }

    private fun parseExpression(): Double? {
        var left = parseTerm() ?: return null
        while (true) {
            skipWhitespace()
            if (pos >= input.length) break
            val op = input[pos]
            if (op == '+' || op == '-') {
                pos++
                val right = parseTerm() ?: return null
                left = if (op == '+') left + right else left - right
            } else {
                break
            }
        }
        return left
    }

    private fun parseTerm(): Double? {
        var left = parseUnary() ?: return null
        while (true) {
            skipWhitespace()
            if (pos >= input.length) break
            val op = input[pos]
            if (op == '*' || op == '/') {
                pos++
                val right = parseUnary() ?: return null
                if (op == '/') {
                    if (right == 0.0) return null
                    left /= right
                } else {
                    left *= right
                }
            } else {
                break
            }
        }
        return left
    }

    private fun parseUnary(): Double? {
        skipWhitespace()
        if (pos >= input.length) return null
        return when (input[pos]) {
            '+' -> {
                pos++
                parseUnary()
            }
            '-' -> {
                pos++
                parseUnary()?.let { -it }
            }
            else -> parsePostfix()
        }
    }

    private fun parsePostfix(): Double? {
        var value = parsePrimary() ?: return null
        while (true) {
            skipWhitespace()
            if (pos < input.length && input[pos] == '%') {
                pos++
                value /= 100.0
            } else {
                break
            }
        }
        return value
    }

    private fun parsePrimary(): Double? {
        skipWhitespace()
        if (pos >= input.length) return null
        if (input[pos] == '(') {
            pos++
            val inner = parseExpression() ?: return null
            skipWhitespace()
            if (pos >= input.length || input[pos] != ')') return null
            pos++
            return inner
        }
        val start = pos
        var seenDot = false
        while (pos < input.length) {
            val ch = input[pos]
            when {
                ch.isDigit() -> pos++
                ch == '.' && !seenDot -> {
                    seenDot = true
                    pos++
                }
                else -> break
            }
        }
        if (pos == start) return null
        return input.substring(start, pos).toDoubleOrNull()
    }
}
