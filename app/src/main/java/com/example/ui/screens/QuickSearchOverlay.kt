package com.example.ui.screens

import android.content.Intent
import android.graphics.drawable.Drawable
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shop
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.LauncherAppInfo
import com.example.model.LauncherPreferences
import com.example.ui.components.ThemedAppIcon
import com.example.ui.components.resolveExternalIcon
import com.example.ui.theme.calculateAdaptiveLayoutMetrics
import kotlinx.coroutines.delay

@Composable
fun QuickSearchOverlay(
    apps: List<LauncherAppInfo>,
    preferences: LauncherPreferences,
    externalIconMap: Map<String, Drawable>,
    onLaunchApp: (LauncherAppInfo) -> Unit,
    onDismiss: () -> Unit,
    onOpenSettingsTab: (SettingsTab) -> Unit = {}
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val clipboardManager = LocalClipboardManager.current
    var query by remember { mutableStateOf("") }
    var copiedMathResult by remember { mutableStateOf<String?>(null) }
    val focusRequester = remember { FocusRequester() }

    BackHandler(onBack = onDismiss)

    LaunchedEffect(Unit) {
        delay(32L)
        runCatching { focusRequester.requestFocus() }
        keyboardController?.show()
        delay(60L)
        runCatching { focusRequester.requestFocus() }
        keyboardController?.show()
    }

    LaunchedEffect(query) {
        if (copiedMathResult != null) copiedMathResult = null
    }

    val trimmedQuery = query.trim()
    val appMatches = remember(apps, trimmedQuery, preferences.hiddenKeys, preferences.appOverrides, preferences.recentAppKeys) {
        rankQuickSearchApps(
            apps = apps,
            preferences = preferences,
            query = trimmedQuery,
            maxResults = if (trimmedQuery.isEmpty()) 5 else 6
        )
    }
    val deviceSettingMatches = remember(trimmedQuery) {
        rankDeviceSettings(trimmedQuery, maxResults = 6)
    }
    val stillSettingMatches = remember(trimmedQuery) {
        rankStillSettings(trimmedQuery, maxResults = 3)
    }
    val quickSettingChips = remember {
        DEVICE_SETTING_CATALOG.filter { it.showAsQuickChip }
    }
    val mathResult = remember(trimmedQuery) {
        evaluateQuickMath(trimmedQuery)
    }
    val directUrl = remember(trimmedQuery) {
        detectQuickUrl(trimmedQuery)
    }

    fun openUri(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
        onDismiss()
    }

    fun openGoogleSearch(q: String) {
        openUri("https://www.google.com/search?q=${Uri.encode(q)}")
    }

    fun openPlayStoreSearch(q: String) {
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=${Uri.encode(q)}&c=apps")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            context.startActivity(marketIntent)
            true
        }.getOrDefault(false)
        if (!launched) {
            openUri("https://play.google.com/store/search?q=${Uri.encode(q)}&c=apps")
        } else {
            onDismiss()
        }
    }

    fun openMapsSearch(q: String) {
        openUri("https://www.google.com/maps/search/?api=1&query=${Uri.encode(q)}")
    }

    fun triggerPrimaryAction() {
        if (trimmedQuery.isEmpty()) return
        val qLower = trimmedQuery.lowercase()
        val topApp = appMatches.firstOrNull()
        val topAppLabel = topApp?.let {
            (preferences.appOverrides[it.key.serialized()]?.customLabel ?: it.label).lowercase()
        }
        val topSetting = deviceSettingMatches.firstOrNull()
        val settingIsStrongerMatch = topSetting != null &&
            (topSetting.title.lowercase().startsWith(qLower) || topSetting.keywords.any { it == qLower }) &&
            (topAppLabel == null || !topAppLabel.startsWith(qLower))

        when {
            settingIsStrongerMatch && topSetting != null -> {
                launchDeviceSetting(context, topSetting)
                onDismiss()
            }
            topApp != null -> {
                onLaunchApp(topApp)
                onDismiss()
            }
            topSetting != null -> {
                launchDeviceSetting(context, topSetting)
                onDismiss()
            }
            stillSettingMatches.isNotEmpty() -> {
                onOpenSettingsTab(stillSettingMatches.first().tab)
                onDismiss()
            }
            mathResult != null -> {
                clipboardManager.setText(AnnotatedString(mathResult))
                copiedMathResult = mathResult
            }
            directUrl != null -> {
                openUri(directUrl)
            }
            else -> {
                openGoogleSearch(trimmedQuery)
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.72f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .imePadding()
            .padding(horizontal = 18.dp, vertical = 16.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        val adaptive = remember(maxWidth, maxHeight) {
            calculateAdaptiveLayoutMetrics(maxWidth, maxHeight)
        }
        val listMaxHeight = (maxHeight - 110.dp).coerceIn(220.dp, 480.dp)

        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .padding(top = if (adaptive.isTablet) 24.dp else 0.dp)
                .widthIn(max = adaptive.searchOverlayMaxWidth)
                .fillMaxWidth()
                .testTag("quick_search_overlay")
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(
                            text = "Search apps, settings, math or web…",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                if (query.isNotEmpty()) query = "" else onDismiss()
                            },
                            modifier = Modifier.testTag("quick_search_clear_button")
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close quick search")
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { triggerPrimaryAction() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("quick_search_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.heightIn(max = listMaxHeight)
                ) {
                    if (mathResult != null) {
                        item(key = "calc_result", contentType = "calc") {
                            val isCopied = copiedMathResult == mathResult
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        clipboardManager.setText(AnnotatedString(mathResult))
                                        copiedMathResult = mathResult
                                    }
                                    .testTag("quick_search_calc_result")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Calculate,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "= $mathResult",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isCopied) "Copied to clipboard" else "Tap to copy result",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                        )
                                    }
                                    Icon(
                                        imageVector = if (isCopied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                                        contentDescription = "Copy result",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }

                    if (appMatches.isNotEmpty()) {
                        item(key = "section_apps", contentType = "section_header") {
                            QuickSearchSectionHeader(
                                title = if (trimmedQuery.isEmpty()) "Quick Apps" else "Apps"
                            )
                        }
                        items(
                            items = appMatches,
                            key = { "app_${it.key.serialized()}" },
                            contentType = { "app_row" }
                        ) { app ->
                            val override = preferences.appOverrides[app.key.serialized()]
                            val displayLabel = override?.customLabel ?: app.label
                            val externalDrawable = externalIconMap.resolveExternalIcon(app)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        onLaunchApp(app)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                    .testTag("quick_search_app_${app.key.packageName}")
                            ) {
                                val badgeCount = if (app.isInternalSettings) 0 else preferences.badgeCountForPackage(app.key.packageName)
                                ThemedAppIcon(
                                    app = app,
                                    iconPackStyle = preferences.iconPackStyle,
                                    size = 36.dp,
                                    override = override,
                                    externalDrawable = externalDrawable,
                                    showNotificationDot = badgeCount > 0,
                                    notificationCount = badgeCount,
                                    badgeStyle = preferences.notificationBadgeStyle,
                                    badgeColorHex = preferences.notificationBadgeColorHex
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = displayLabel,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (trimmedQuery.isEmpty()) {
                        item(key = "section_quick_settings", contentType = "section_header") {
                            QuickSearchSectionHeader(title = "Device Settings")
                        }
                        item(key = "quick_setting_chips", contentType = "quick_chips") {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                quickSettingChips.forEach { shortcut ->
                                    AssistChip(
                                        onClick = {
                                            launchDeviceSetting(context, shortcut)
                                            onDismiss()
                                        },
                                        label = { Text(shortcut.title.substringBefore(" &")) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = shortcut.icon,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                        ),
                                        modifier = Modifier.testTag("quick_search_chip_${shortcut.id}")
                                    )
                                }
                            }
                        }
                    }

                    if (deviceSettingMatches.isNotEmpty()) {
                        item(key = "section_device_settings", contentType = "section_header") {
                            QuickSearchSectionHeader(title = "Device Settings")
                        }
                        items(
                            items = deviceSettingMatches,
                            key = { "setting_${it.id}" },
                            contentType = { "setting_row" }
                        ) { setting ->
                            QuickSearchActionRow(
                                icon = setting.icon,
                                title = setting.title,
                                subtitle = setting.subtitle,
                                trailingIcon = Icons.AutoMirrored.Outlined.OpenInNew,
                                onClick = {
                                    launchDeviceSetting(context, setting)
                                    onDismiss()
                                },
                                modifier = Modifier.testTag("quick_search_setting_${setting.id}")
                            )
                        }
                    }

                    if (stillSettingMatches.isNotEmpty()) {
                        item(key = "section_still_settings", contentType = "section_header") {
                            QuickSearchSectionHeader(title = "Still Settings")
                        }
                        items(
                            items = stillSettingMatches,
                            key = { "still_${it.id}" },
                            contentType = { "still_row" }
                        ) { shortcut ->
                            QuickSearchActionRow(
                                icon = shortcut.icon,
                                title = shortcut.title,
                                subtitle = shortcut.subtitle,
                                onClick = {
                                    onOpenSettingsTab(shortcut.tab)
                                    onDismiss()
                                },
                                modifier = Modifier.testTag("quick_search_still_${shortcut.id}")
                            )
                        }
                    }

                    if (trimmedQuery.isNotEmpty()) {
                        item(key = "section_web", contentType = "section_header") {
                            QuickSearchSectionHeader(title = "Web & Shortcuts")
                        }
                        if (directUrl != null) {
                            item(key = "open_direct_url", contentType = "web_row") {
                                QuickSearchWebRow(
                                    icon = Icons.Outlined.Public,
                                    label = "Open $directUrl",
                                    onClick = { openUri(directUrl) },
                                    modifier = Modifier.testTag("quick_search_open_url")
                                )
                            }
                        }
                        item(key = "web_google", contentType = "web_row") {
                            QuickSearchWebRow(
                                icon = Icons.Outlined.TravelExplore,
                                label = "Search Google for \"$trimmedQuery\"",
                                onClick = { openGoogleSearch(trimmedQuery) },
                                modifier = Modifier.testTag("quick_search_web_google")
                            )
                        }
                        item(key = "web_play_store", contentType = "web_row") {
                            QuickSearchWebRow(
                                icon = Icons.Outlined.Shop,
                                label = "Search Play Store for \"$trimmedQuery\"",
                                onClick = { openPlayStoreSearch(trimmedQuery) },
                                modifier = Modifier.testTag("quick_search_web_play")
                            )
                        }
                        item(key = "web_maps", contentType = "web_row") {
                            QuickSearchWebRow(
                                icon = Icons.Outlined.Map,
                                label = "Search Maps for \"$trimmedQuery\"",
                                onClick = { openMapsSearch(trimmedQuery) },
                                modifier = Modifier.testTag("quick_search_web_maps")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickSearchSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 2.dp)
    )
}

@Composable
private fun QuickSearchActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingIcon: ImageVector? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailingIcon != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun QuickSearchWebRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
