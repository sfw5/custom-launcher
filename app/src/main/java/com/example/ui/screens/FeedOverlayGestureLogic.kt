package com.example.ui.screens

import kotlin.math.abs

/**
 * Pure decision & state-reconciliation logic for the native -1 Google Discover WINDOW_OVERLAY.
 *
 * Keeps Home screen translation strictly synchronized with Google App's real overlay position so:
 *  - Home never translates offscreen into a blank wallpaper gap when Discover isn't moving.
 *  - Normal-velocity and medium-distance right-swipes open Discover on the very first swipe.
 *  - Returning from Discover (via swipe left, Back, Home, or app switch) always restores Home
 *    immediately with zero blank page and zero swallowed follow-up swipe.
 */
internal data class FeedSwipeReleaseDecision(
    val shouldOpen: Boolean,
    val shouldCallImmediateOpenOverlay: Boolean,
    val shouldCallImmediateCloseOverlay: Boolean,
    val shouldVerifyOpenAfterSettle: Boolean
)

internal enum class FocusRecoveryAction {
    NONE,
    SNAP_TO_ZERO_NOW,
    AWAIT_OR_ANIMATE_TO_ZERO
}

internal object FeedOverlayGestureLogic {

    const val OVERLAY_ZERO_EPSILON = 0.008f
    const val OVERLAY_ONE_EPSILON = 0.992f
    const val OPEN_PROGRESS_THRESHOLD = 0.28f
    const val OPEN_FLICK_VELOCITY_PX = 320f
    const val OPEN_FLICK_MIN_PROGRESS = 0.06f
    const val OPEN_FAST_FLICK_VELOCITY_PX = 700f
    const val OPEN_FAST_FLICK_MIN_PROGRESS = 0.025f
    const val CANCEL_FLICK_VELOCITY_PX = -260f
    const val GOOGLE_NATIVE_END_SCROLL_OPEN_THRESHOLD = 0.52f
    const val GOOGLE_NATIVE_END_SCROLL_CLOSE_THRESHOLD = 0.45f
    const val PAGER_SETTLE_ALLOW_OFFSET = 0.08f

    fun normalizeOverlayScrollProgress(rawProgress: Float): Float {
        if (rawProgress.isNaN() || rawProgress.isInfinite()) return 0f
        val clamped = rawProgress.coerceIn(0f, 1f)
        return when {
            clamped < OVERLAY_ZERO_EPSILON -> 0f
            clamped > OVERLAY_ONE_EPSILON -> 1f
            else -> clamped
        }
    }

    fun canStartHomeFeedSwipe(
        hasFeedPage: Boolean,
        currentPage: Int,
        currentPageOffsetFraction: Float,
        effectiveDrawerProgress: Float,
        isDraggingAny: Boolean,
        anyWidgetEditing: Boolean,
        hasBlockingModalOrOverlay: Boolean
    ): Boolean {
        if (!hasFeedPage) return false
        if (currentPage != 0) return false
        if (abs(currentPageOffsetFraction) > PAGER_SETTLE_ALLOW_OFFSET) return false
        if (effectiveDrawerProgress >= 0.05f) return false
        if (isDraggingAny || anyWidgetEditing || hasBlockingModalOrOverlay) return false
        return true
    }

    fun evaluateFeedSwipeRelease(
        finalGestureProgress: Float,
        velocityXPxPerSec: Float,
        receivedOverlayScrollDuringDrag: Boolean,
        lastOverlayProgress: Float
    ): FeedSwipeReleaseDecision {
        val clampedGesture = finalGestureProgress.coerceIn(0f, 1f)
        val clampedOverlay = lastOverlayProgress.coerceIn(0f, 1f)
        val effectiveProgress = maxOf(
            clampedGesture,
            if (receivedOverlayScrollDuringDrag) clampedOverlay else 0f
        )

        val explicitCancelFlick = velocityXPxPerSec < CANCEL_FLICK_VELOCITY_PX
        val shouldOpen = !explicitCancelFlick && (
            effectiveProgress >= OPEN_PROGRESS_THRESHOLD ||
                (velocityXPxPerSec > OPEN_FLICK_VELOCITY_PX && effectiveProgress >= OPEN_FLICK_MIN_PROGRESS) ||
                (velocityXPxPerSec > OPEN_FAST_FLICK_VELOCITY_PX && effectiveProgress >= OPEN_FAST_FLICK_MIN_PROGRESS)
            )

        if (shouldOpen) {
            // ILauncherOverlay.endScroll() carries no fling velocity and only snaps open when
            // Google App's internal progress >= ~0.50f. Invoke openOverlay(1) immediately whenever
            // Google App has not echoed scroll progress past 0.52f so the first swipe always opens.
            val callOpenNow = !receivedOverlayScrollDuringDrag ||
                clampedOverlay < GOOGLE_NATIVE_END_SCROLL_OPEN_THRESHOLD
            return FeedSwipeReleaseDecision(
                shouldOpen = true,
                shouldCallImmediateOpenOverlay = callOpenNow,
                shouldCallImmediateCloseOverlay = false,
                shouldVerifyOpenAfterSettle = true
            )
        }

        // If the user dragged past ~45% then flicked left to cancel, explicitly close so Google App's
        // endScroll() does not snap Discover open against the user's cancel gesture.
        val callCloseNow = receivedOverlayScrollDuringDrag &&
            clampedOverlay >= GOOGLE_NATIVE_END_SCROLL_CLOSE_THRESHOLD
        return FeedSwipeReleaseDecision(
            shouldOpen = false,
            shouldCallImmediateOpenOverlay = false,
            shouldCallImmediateCloseOverlay = callCloseNow,
            shouldVerifyOpenAfterSettle = false
        )
    }

    fun determineFocusRegainRecovery(
        isFeedDragging: Boolean,
        currentOverlayProgress: Float
    ): FocusRecoveryAction {
        if (isFeedDragging || currentOverlayProgress <= 0.001f) {
            return FocusRecoveryAction.NONE
        }
        // When Still Launcher already holds window focus while Home is still translated almost
        // fully offscreen, Google Discover closed without streaming overlayScrollChanged back to 0.
        // Snap immediately so a blank wallpaper screen never appears.
        if (currentOverlayProgress >= 0.85f) {
            return FocusRecoveryAction.SNAP_TO_ZERO_NOW
        }
        return FocusRecoveryAction.AWAIT_OR_ANIMATE_TO_ZERO
    }
}
