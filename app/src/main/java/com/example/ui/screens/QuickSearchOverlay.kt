package com.example.ui.screens

import android.content.Intent
import android.graphics.drawable.Drawable
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TravelExplore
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.model.LauncherAppInfo
import com.example.model.LauncherPreferences
import com.example.ui.components.ThemedAppIcon
import com.example.ui.theme.calculateAdaptiveLayoutMetrics
import kotlinx.coroutines.delay

@Composable
fun QuickSearchOverlay(
    apps: List<LauncherAppInfo>,
    preferences: LauncherPreferences,
    externalIconMap: Map<String, Drawable>,
    onLaunchApp: (LauncherAppInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var query by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
        delay(60L)
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    val matches = remember(apps, query, preferences.hiddenKeys, preferences.appOverrides) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) {
            apps.filter { it.key.serialized() !in preferences.hiddenKeys }.take(6)
        } else {
            apps.filter { app ->
                val key = app.key.serialized()
                if (key in preferences.hiddenKeys) return@filter false
                val label = preferences.appOverrides[key]?.customLabel ?: app.label
                label.lowercase().contains(q)
            }.take(8)
        }
    }

    fun openWeb(q: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=${Uri.encode(q)}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
        onDismiss()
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
            .padding(horizontal = 18.dp, vertical = 20.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        val adaptive = remember(maxWidth, maxHeight) {
            calculateAdaptiveLayoutMetrics(maxWidth, maxHeight)
        }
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
                    placeholder = { Text("Quick search apps or web…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = {
                            if (query.isNotEmpty()) query = "" else onDismiss()
                        }) {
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
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            val first = matches.firstOrNull()
                            if (first != null && query.isNotBlank()) {
                                onLaunchApp(first)
                                onDismiss()
                            } else if (query.isNotBlank()) {
                                openWeb(query)
                            }
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.heightIn(max = 360.dp)
                ) {
                    items(matches, key = { it.key.serialized() }) { app ->
                        val override = preferences.appOverrides[app.key.serialized()]
                        val displayLabel = override?.customLabel ?: app.label
                        val externalDrawable = externalIconMap["ComponentInfo{${app.key.packageName}/${app.key.activityName}}"]
                            ?: externalIconMap[app.key.packageName]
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
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (query.isNotBlank()) {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { openWeb(query) }
                                    .padding(horizontal = 10.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.TravelExplore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Search Google for \"$query\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
