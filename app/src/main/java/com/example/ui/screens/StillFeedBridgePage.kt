package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import com.example.data.StillFeedBridgeClient

/**
 * Native -1 Google Discover overlay page hosted to the left of Still Launcher's Home screen.
 *
 * Runs silently in the background while Google App's native WINDOW_OVERLAY is active.
 * Automatically requests overlay activation and attachment upon entering page 0,
 * allowing Google App's remote overlay window to render over this container.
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
                    onOpenNativeOverlay()
                    StillFeedBridgeClient.openGoogleApp(context)
                }
            )
            .testTag("still_feed_plugin_page")
    ) {
        // Transparent native overlay host container for Google App WINDOW_OVERLAY.
    }
}
