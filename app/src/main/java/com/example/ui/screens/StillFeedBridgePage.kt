package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.StillFeedBridgeClient

/**
 * Native -1 Google Discover overlay page hosted to the left of Still Launcher's Home screen.
 *
 * Runs silently in the background while Google App's native WINDOW_OVERLAY is active.
 * Whenever no feed is working on this page, displays the Reset Google Feed prompt so the
 * user can jump straight to Google App Info to force-stop and reconnect the feed.
 */
@Composable
fun StillFeedBridgePage(
    bottomClearanceDp: Dp,
    isActivePage: Boolean,
    isBridgeBound: Boolean,
    isDirectGoogleOverlayBound: Boolean,
    isConnecting: Boolean = false,
    isWindowAttached: Boolean = false,
    isOverlayActive: Boolean,
    diagnosticNote: String? = null,
    onReconnectBridge: () -> Unit,
    onOpenFeedSettings: () -> Unit = {},
    onOpenNativeOverlay: () -> Boolean,
    onOpenGoogleAppInfo: () -> Unit = {},
    onDismissToHome: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }

    LaunchedEffect(isActivePage) {
        if (isActivePage) {
            onOpenNativeOverlay()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    if (!onOpenNativeOverlay()) {
                        StillFeedBridgeClient.openGoogleApp(context)
                    }
                }
            )
            .testTag("still_feed_plugin_page")
    ) {
        if (!isOverlayActive) {
            FeedUnavailablePromptPage(
                statusSummary = diagnosticNote,
                onOpenGoogleAppInfo = {
                    onOpenGoogleAppInfo()
                    openGoogleAppInfoSettings(context)
                },
                onReconnectFeed = {
                    onReconnectBridge()
                    onOpenNativeOverlay()
                },
                onDismissToHome = onDismissToHome,
                modifier = Modifier.padding(bottom = bottomClearanceDp)
            )
        }
    }
}

/**
 * Full-screen -1 feed page prompt shown whenever the user navigates to the feed page
 * and no native Google Discover feed is currently working there.
 */
@Composable
fun FeedUnavailablePromptPage(
    statusSummary: String?,
    onOpenGoogleAppInfo: () -> Unit,
    onReconnectFeed: () -> Unit,
    onDismissToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismissToHome)

    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 84.dp.toPx() }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                translationX = dragOffsetX.coerceAtMost(0f)
            }
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.92f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .pointerInput(dismissThresholdPx) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragOffsetX <= -dismissThresholdPx) {
                            dragOffsetX = 0f
                            onDismissToHome()
                        } else {
                            dragOffsetX = 0f
                        }
                    },
                    onDragCancel = { dragOffsetX = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        dragOffsetX = (dragOffsetX + dragAmount).coerceAtMost(0f)
                    }
                )
            }
            .padding(horizontal = 24.dp, vertical = 20.dp)
            .testTag("feed_reset_prompt_page")
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 4.dp,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.RestartAlt,
                        contentDescription = stringResource(R.string.cd_google_feed_reset_icon),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Text(
                    text = stringResource(R.string.google_feed_reset_prompt_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = stringResource(R.string.feed_page_unavailable_prompt_body),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (!statusSummary.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ) {
                        Text(
                            text = statusSummary,
                            style = MaterialTheme.typography.labelMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onOpenGoogleAppInfo,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("feed_page_open_google_info_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.google_feed_reset_open_app_info))
                }

                OutlinedButton(
                    onClick = onReconnectFeed,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("feed_page_reconnect_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.feed_page_reconnect_action))
                }

                TextButton(
                    onClick = onDismissToHome,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("feed_page_back_home_button")
                ) {
                    Text(text = stringResource(R.string.feed_page_back_home))
                }

                Text(
                    text = stringResource(R.string.feed_page_swipe_home_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
