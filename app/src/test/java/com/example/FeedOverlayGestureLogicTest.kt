package com.example

import com.example.ui.screens.FeedOverlayGestureLogic
import com.example.ui.screens.FocusRecoveryAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedOverlayGestureLogicTest {

    @Test
    fun normalizeOverlayScrollProgress_clampsAndSnapsTinyResiduals() {
        assertEquals(0f, FeedOverlayGestureLogic.normalizeOverlayScrollProgress(Float.NaN), 0f)
        assertEquals(0f, FeedOverlayGestureLogic.normalizeOverlayScrollProgress(-0.2f), 0f)
        assertEquals(0f, FeedOverlayGestureLogic.normalizeOverlayScrollProgress(0.005f), 0f)
        assertEquals(0.42f, FeedOverlayGestureLogic.normalizeOverlayScrollProgress(0.42f), 0.0001f)
        assertEquals(1f, FeedOverlayGestureLogic.normalizeOverlayScrollProgress(0.995f), 0f)
        assertEquals(1f, FeedOverlayGestureLogic.normalizeOverlayScrollProgress(1.5f), 0f)
    }

    @Test
    fun evaluateFeedSwipeRelease_singleSwipeOpensOnNormalFlickOrMediumDrag() {
        // Quick thumb flick right (15% drag, 450 px/s) -> opens on first swipe via openOverlay(1)
        val flick = FeedOverlayGestureLogic.evaluateFeedSwipeRelease(
            finalGestureProgress = 0.15f,
            velocityXPxPerSec = 450f,
            receivedOverlayScrollDuringDrag = true,
            lastOverlayProgress = 0.15f
        )
        assertTrue(flick.shouldOpen)
        assertTrue(flick.shouldCallImmediateOpenOverlay)
        assertFalse(flick.shouldCallImmediateCloseOverlay)
        assertTrue(flick.shouldVerifyOpenAfterSettle)

        // Medium drag (35%, low velocity) -> still opens on first swipe via openOverlay(1)
        val mediumDrag = FeedOverlayGestureLogic.evaluateFeedSwipeRelease(
            finalGestureProgress = 0.35f,
            velocityXPxPerSec = 80f,
            receivedOverlayScrollDuringDrag = true,
            lastOverlayProgress = 0.35f
        )
        assertTrue(mediumDrag.shouldOpen)
        assertTrue(mediumDrag.shouldCallImmediateOpenOverlay)
        assertTrue(mediumDrag.shouldVerifyOpenAfterSettle)

        // Deep drag (> 55% echoed by Google App) -> lets endScroll() glide seamlessly with fallback check
        val deepDrag = FeedOverlayGestureLogic.evaluateFeedSwipeRelease(
            finalGestureProgress = 0.65f,
            velocityXPxPerSec = 100f,
            receivedOverlayScrollDuringDrag = true,
            lastOverlayProgress = 0.65f
        )
        assertTrue(deepDrag.shouldOpen)
        assertFalse(deepDrag.shouldCallImmediateOpenOverlay)
        assertTrue(deepDrag.shouldVerifyOpenAfterSettle)

        // Google App didn't echo overlayScrollChanged during drag -> openOverlay(1) fires on first swipe
        val noEchoDrag = FeedOverlayGestureLogic.evaluateFeedSwipeRelease(
            finalGestureProgress = 0.32f,
            velocityXPxPerSec = 200f,
            receivedOverlayScrollDuringDrag = false,
            lastOverlayProgress = 0f
        )
        assertTrue(noEchoDrag.shouldOpen)
        assertTrue(noEchoDrag.shouldCallImmediateOpenOverlay)

        // Snappy fast rightward flick right after passing touch slop (3% progress, 850 px/s) -> still opens
        val snappyFlick = FeedOverlayGestureLogic.evaluateFeedSwipeRelease(
            finalGestureProgress = 0.03f,
            velocityXPxPerSec = 850f,
            receivedOverlayScrollDuringDrag = false,
            lastOverlayProgress = 0f
        )
        assertTrue(snappyFlick.shouldOpen)
        assertTrue(snappyFlick.shouldCallImmediateOpenOverlay)
        assertTrue(snappyFlick.shouldVerifyOpenAfterSettle)
    }

    @Test
    fun evaluateFeedSwipeRelease_cancelFlickClosesEvenPastHalfway() {
        val cancelAfterHalfway = FeedOverlayGestureLogic.evaluateFeedSwipeRelease(
            finalGestureProgress = 0.58f,
            velocityXPxPerSec = -480f,
            receivedOverlayScrollDuringDrag = true,
            lastOverlayProgress = 0.58f
        )
        assertFalse(cancelAfterHalfway.shouldOpen)
        assertFalse(cancelAfterHalfway.shouldCallImmediateOpenOverlay)
        assertTrue(cancelAfterHalfway.shouldCallImmediateCloseOverlay)
        assertFalse(cancelAfterHalfway.shouldVerifyOpenAfterSettle)

        val tinyAbort = FeedOverlayGestureLogic.evaluateFeedSwipeRelease(
            finalGestureProgress = 0.10f,
            velocityXPxPerSec = 20f,
            receivedOverlayScrollDuringDrag = true,
            lastOverlayProgress = 0.10f
        )
        assertFalse(tinyAbort.shouldOpen)
        assertFalse(tinyAbort.shouldCallImmediateCloseOverlay)

        val microJitterEvenFast = FeedOverlayGestureLogic.evaluateFeedSwipeRelease(
            finalGestureProgress = 0.01f,
            velocityXPxPerSec = 900f,
            receivedOverlayScrollDuringDrag = false,
            lastOverlayProgress = 0f
        )
        assertFalse(microJitterEvenFast.shouldOpen)
    }

    @Test
    fun determineFocusRegainRecovery_snapsImmediatelyWhenStuckOffscreen() {
        // Discover closed without sending overlayScrollChanged(0) -> snap immediately (no blank screen)
        assertEquals(
            FocusRecoveryAction.SNAP_TO_ZERO_NOW,
            FeedOverlayGestureLogic.determineFocusRegainRecovery(
                isFeedDragging = false,
                currentOverlayProgress = 1.0f
            )
        )
        assertEquals(
            FocusRecoveryAction.SNAP_TO_ZERO_NOW,
            FeedOverlayGestureLogic.determineFocusRegainRecovery(
                isFeedDragging = false,
                currentOverlayProgress = 0.88f
            )
        )
        // Partial residual progress during close animation -> await tail or animate smoothly to 0
        assertEquals(
            FocusRecoveryAction.AWAIT_OR_ANIMATE_TO_ZERO,
            FeedOverlayGestureLogic.determineFocusRegainRecovery(
                isFeedDragging = false,
                currentOverlayProgress = 0.25f
            )
        )
        // Already at 0 or actively dragging -> do nothing
        assertEquals(
            FocusRecoveryAction.NONE,
            FeedOverlayGestureLogic.determineFocusRegainRecovery(
                isFeedDragging = false,
                currentOverlayProgress = 0f
            )
        )
        assertEquals(
            FocusRecoveryAction.NONE,
            FeedOverlayGestureLogic.determineFocusRegainRecovery(
                isFeedDragging = true,
                currentOverlayProgress = 0.95f
            )
        )
    }

    @Test
    fun canStartHomeFeedSwipe_allowsSwipeWhenPage0NearlySettled() {
        // Settling from Page 1 -> Page 0 with tiny residual offset (0.04f) must NOT drop swipe
        assertTrue(
            FeedOverlayGestureLogic.canStartHomeFeedSwipe(
                hasFeedPage = true,
                currentPage = 0,
                currentPageOffsetFraction = 0.04f,
                effectiveDrawerProgress = 0f,
                isDraggingAny = false,
                anyWidgetEditing = false,
                hasBlockingModalOrOverlay = false
            )
        )
        // Still clearly mid-page transition (> 0.08f) or on Page 1 -> yield to pager
        assertFalse(
            FeedOverlayGestureLogic.canStartHomeFeedSwipe(
                hasFeedPage = true,
                currentPage = 0,
                currentPageOffsetFraction = 0.20f,
                effectiveDrawerProgress = 0f,
                isDraggingAny = false,
                anyWidgetEditing = false,
                hasBlockingModalOrOverlay = false
            )
        )
        assertFalse(
            FeedOverlayGestureLogic.canStartHomeFeedSwipe(
                hasFeedPage = true,
                currentPage = 1,
                currentPageOffsetFraction = 0f,
                effectiveDrawerProgress = 0f,
                isDraggingAny = false,
                anyWidgetEditing = false,
                hasBlockingModalOrOverlay = false
            )
        )
    }
}
