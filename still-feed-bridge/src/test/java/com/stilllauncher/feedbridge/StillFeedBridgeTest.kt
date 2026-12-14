package com.stilllauncher.feedbridge

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PermissionInfo
import android.os.Binder
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.launcher3.ILauncherOverlay as Launcher3Overlay
import com.android.launcher3.ILauncherOverlayCallback as Launcher3OverlayCallback
import com.google.android.libraries.launcherclient.ILauncherOverlay as GoogleClientOverlay
import com.google.android.libraries.launcherclient.ILauncherOverlayCallback as GoogleClientOverlayCallback
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp-420dpi")
class StillFeedBridgeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<StillFeedBridgeActivity>()

    @Before
    fun setUp() {
        StillFeedBridgeTelemetry.resetForTest()
    }

    @Test
    fun manifest_hasDebuggableFlag_signaturePermission_andNoLauncherIcon() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val pm = app.packageManager

        // 1. android:debuggable="true" is required by Google App for WINDOW_OVERLAY
        assertTrue(
            "Bridge APK must be debuggable",
            (app.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        )

        // 2. Signature-level permission declared
        val permInfo = pm.getPermissionInfo(StillFeedBridgeService.PERMISSION_BIND_FEED_BRIDGE, 0)
        assertNotNull(permInfo)
        val protection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            permInfo.protection
        } else {
            @Suppress("DEPRECATION")
            permInfo.protectionLevel and PermissionInfo.PROTECTION_MASK_BASE
        }
        assertEquals(PermissionInfo.PROTECTION_NORMAL, protection)

        // 3. Service is exported and enforces Still Launcher package allowlist at runtime
        // so both debug and release builds of Still Launcher can bind.
        val serviceInfo = pm.getServiceInfo(
            ComponentName(app, StillFeedBridgeService::class.java),
            0
        )
        assertTrue(serviceInfo.exported)

        // 4. No CATEGORY_LAUNCHER icon in app drawer
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            setPackage(app.packageName)
        }
        val launcherActivities = pm.queryIntentActivities(launcherIntent, 0)
        assertTrue("Bridge APK must not expose a launcher icon", launcherActivities.isEmpty())
    }

    @Test
    fun bridgeService_relaysWindowAttached2ScrollAndCallbacksToGoogleClientStub() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val shadowApp = shadowOf(app)

        var attachedBundle: Bundle? = null
        var googleCallback: GoogleClientOverlayCallback? = null
        var scrollStarted = false
        var lastScroll = -1f
        var scrollEnded = false
        var openedFlags = -1
        var closedFlags = -1
        var resumed = false
        var paused = false
        var activityState = -1

        val fakeGoogleStub = object : GoogleClientOverlay.Stub() {
            override fun startScroll() { scrollStarted = true }
            override fun onScroll(progress: Float) { lastScroll = progress }
            override fun endScroll() { scrollEnded = true }
            override fun windowAttached(
                lp: WindowManager.LayoutParams?,
                callbacks: GoogleClientOverlayCallback?,
                flags: Int
            ) {
                googleCallback = callbacks
            }

            override fun windowDetached(isChangingConfigurations: Boolean) = Unit
            override fun closeOverlay(flags: Int) { closedFlags = flags }
            override fun onPause() { paused = true }
            override fun onResume() { resumed = true }
            override fun openOverlay(flags: Int) { openedFlags = flags }
            override fun requestVoiceDetection(start: Boolean) = Unit
            override fun getVoiceSearchLanguage(): String = "en-US"
            override fun isVoiceDetectionRunning(): Boolean = false
            override fun hasOverlayContent(): Boolean = true
            override fun windowAttached2(
                bundle: Bundle?,
                callbacks: GoogleClientOverlayCallback?
            ) {
                attachedBundle = bundle
                googleCallback = callbacks
                callbacks?.overlayStatusChanged(1)
            }

            override fun unusedMethod() = Unit
            override fun setActivityState(flags: Int) { activityState = flags }
            override fun startSearch(data: ByteArray?, bundle: Bundle?): Boolean = true
        }

        val expectedIntent = StillFeedBridgeService.buildUpstreamOverlayIntent(
            context = app,
            serverApiVersion = StillFeedBridgeService.DEFAULT_SERVER_API_VERSION
        )
        shadowApp.setComponentNameAndServiceForBindServiceForIntent(
            expectedIntent,
            ComponentName(
                StillFeedBridgeService.GOOGLE_APP_PACKAGE,
                "com.google.android.apps.gsa.nowoverlayservice.DrawerOverlayService"
            ),
            fakeGoogleStub
        )

        val controller = Robolectric.buildService(StillFeedBridgeService::class.java).create()
        val service = controller.get()
        val binder = service.onBind(Intent(StillFeedBridgeService.ACTION_BIND_BRIDGE))
        shadowOf(android.os.Looper.getMainLooper()).idle()
        val bridgeOverlay = Launcher3Overlay.Stub.asInterface(binder)

        var launcherStatus = 0
        var launcherScroll = -1f
        val launcherCb = object : Launcher3OverlayCallback.Stub() {
            override fun overlayScrollChanged(progress: Float) {
                launcherScroll = progress
            }

            override fun overlayStatusChanged(status: Int) {
                launcherStatus = status
            }
        }

        val liveToken = Binder()
        val lp = WindowManager.LayoutParams().apply { token = liveToken }
        val bundle = Bundle().apply {
            putParcelable("layout_params", lp)
            putInt("client_options", 1)
            putBoolean("is_background_dark", true)
        }

        bridgeOverlay.windowAttached2(bundle, launcherCb)
        bridgeOverlay.setActivityState(3)
        bridgeOverlay.onResume()
        bridgeOverlay.startScroll()
        bridgeOverlay.onScroll(0.75f)
        bridgeOverlay.endScroll()
        bridgeOverlay.openOverlay(1)
        bridgeOverlay.closeOverlay(1)
        bridgeOverlay.onPause()
        shadowOf(android.os.Looper.getMainLooper()).idle()

        // Verify LayoutParams & live window token survived intact
        assertNotNull(attachedBundle)
        @Suppress("DEPRECATION")
        val forwardedLp = attachedBundle!!.getParcelable<WindowManager.LayoutParams>("layout_params")
        assertNotNull(forwardedLp)
        assertSame(liveToken, forwardedLp!!.token)

        // Verify all forwarded calls
        assertTrue(scrollStarted)
        assertEquals(0.75f, lastScroll, 0.001f)
        assertTrue(scrollEnded)
        assertEquals(1, openedFlags)
        assertEquals(1, closedFlags)
        assertTrue(resumed)
        assertTrue(paused)
        assertEquals(3, activityState)
        assertTrue(bridgeOverlay.hasOverlayContent())
        assertEquals("en-US", bridgeOverlay.voiceSearchLanguage)

        // Verify upstream -> launcher callback relay
        assertEquals(1, launcherStatus)
        googleCallback?.overlayScrollChanged(0.42f)
        assertEquals(0.42f, launcherScroll, 0.001f)

        val snapshot = StillFeedBridgeTelemetry.state.value
        assertTrue(snapshot.upstreamConnected)
        assertTrue(snapshot.overlayAvailable)
        assertTrue(snapshot.attachCallsForwarded >= 1)
        assertEquals(StillFeedBridgeService.DESCRIPTOR_GOOGLE_CLIENT, snapshot.negotiatedDescriptor)

        controller.unbind().destroy()
    }

    @Test
    fun bridgeService_replaysPendingAttachResumeAndOpenOverlayAfterUpstreamConnects() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val shadowApp = shadowOf(app)

        val events = mutableListOf<String>()
        val fakeGoogleStub = object : GoogleClientOverlay.Stub() {
            override fun startScroll() { events.add("startScroll") }
            override fun onScroll(progress: Float) { events.add("onScroll") }
            override fun endScroll() { events.add("endScroll") }
            override fun windowAttached(
                lp: WindowManager.LayoutParams?,
                callbacks: GoogleClientOverlayCallback?,
                flags: Int
            ) { events.add("windowAttached") }

            override fun windowDetached(isChangingConfigurations: Boolean) = Unit
            override fun closeOverlay(flags: Int) { events.add("closeOverlay") }
            override fun onPause() { events.add("onPause") }
            override fun onResume() { events.add("onResume") }
            override fun openOverlay(flags: Int) { events.add("openOverlay:$flags") }
            override fun requestVoiceDetection(start: Boolean) = Unit
            override fun getVoiceSearchLanguage(): String = "en-US"
            override fun isVoiceDetectionRunning(): Boolean = false
            override fun hasOverlayContent(): Boolean = true
            override fun windowAttached2(
                bundle: Bundle?,
                callbacks: GoogleClientOverlayCallback?
            ) {
                events.add("windowAttached2")
                callbacks?.overlayStatusChanged(1)
            }

            override fun unusedMethod() = Unit
            override fun setActivityState(flags: Int) { events.add("setActivityState:$flags") }
            override fun startSearch(data: ByteArray?, bundle: Bundle?): Boolean = true
        }

        val expectedIntent = StillFeedBridgeService.buildUpstreamOverlayIntent(
            context = app,
            serverApiVersion = StillFeedBridgeService.DEFAULT_SERVER_API_VERSION
        )
        shadowApp.setComponentNameAndServiceForBindServiceForIntent(
            expectedIntent,
            ComponentName(
                StillFeedBridgeService.GOOGLE_APP_PACKAGE,
                "com.google.android.apps.gsa.nowoverlayservice.DrawerOverlayService"
            ),
            fakeGoogleStub
        )

        val controller = Robolectric.buildService(StillFeedBridgeService::class.java).create()
        val service = controller.get()
        // Do NOT idle main looper yet — simulate Still Launcher attaching BEFORE Google App connects.
        val binder = service.onBind(Intent(StillFeedBridgeService.ACTION_BIND_BRIDGE))
        val bridgeOverlay = Launcher3Overlay.Stub.asInterface(binder)

        var receivedStatus = 0
        val launcherCb = object : Launcher3OverlayCallback.Stub() {
            override fun overlayScrollChanged(progress: Float) = Unit
            override fun overlayStatusChanged(status: Int) { receivedStatus = status }
        }

        val bundle = Bundle().apply {
            putParcelable("layout_params", WindowManager.LayoutParams().apply { token = Binder() })
            putInt("client_options", 7)
        }
        bridgeOverlay.windowAttached2(bundle, launcherCb)
        bridgeOverlay.setActivityState(3)
        bridgeOverlay.onResume()
        bridgeOverlay.openOverlay(1)

        // Now deliver upstream Google App onServiceConnected
        shadowOf(android.os.Looper.getMainLooper()).idle()

        assertEquals(
            listOf("windowAttached2", "setActivityState:3", "onResume", "openOverlay:1"),
            events
        )
        assertEquals(1, receivedStatus)
        assertTrue(StillFeedBridgeTelemetry.state.value.windowTokenAttached)
        assertEquals(1, StillFeedBridgeTelemetry.state.value.attachCallsForwarded)

        controller.unbind().destroy()
    }

    @Test
    fun bridgeService_doesNotForgeOverlayActiveFromHasOverlayContentWithoutRealCallback() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val shadowApp = shadowOf(app)

        val silentGoogleStub = object : GoogleClientOverlay.Stub() {
            override fun startScroll() = Unit
            override fun onScroll(progress: Float) = Unit
            override fun endScroll() = Unit
            override fun windowAttached(
                lp: WindowManager.LayoutParams?,
                callbacks: GoogleClientOverlayCallback?,
                flags: Int
            ) = Unit

            override fun windowDetached(isChangingConfigurations: Boolean) = Unit
            override fun closeOverlay(flags: Int) = Unit
            override fun onPause() = Unit
            override fun onResume() = Unit
            override fun openOverlay(flags: Int) = Unit
            override fun requestVoiceDetection(start: Boolean) = Unit
            override fun getVoiceSearchLanguage(): String = "en-US"
            override fun isVoiceDetectionRunning(): Boolean = false
            // Returns true even though overlayStatusChanged(1) is never invoked!
            override fun hasOverlayContent(): Boolean = true
            override fun windowAttached2(
                bundle: Bundle?,
                callbacks: GoogleClientOverlayCallback?
            ) = Unit

            override fun unusedMethod() = Unit
            override fun setActivityState(flags: Int) = Unit
            override fun startSearch(data: ByteArray?, bundle: Bundle?): Boolean = false
        }

        val expectedIntent = StillFeedBridgeService.buildUpstreamOverlayIntent(
            context = app,
            serverApiVersion = StillFeedBridgeService.DEFAULT_SERVER_API_VERSION
        )
        shadowApp.setComponentNameAndServiceForBindServiceForIntent(
            expectedIntent,
            ComponentName(
                StillFeedBridgeService.GOOGLE_APP_PACKAGE,
                "com.google.android.apps.gsa.nowoverlayservice.DrawerOverlayService"
            ),
            silentGoogleStub
        )

        val controller = Robolectric.buildService(StillFeedBridgeService::class.java).create()
        val service = controller.get()
        val binder = service.onBind(Intent(StillFeedBridgeService.ACTION_BIND_BRIDGE))
        shadowOf(android.os.Looper.getMainLooper()).idle()
        val bridgeOverlay = Launcher3Overlay.Stub.asInterface(binder)

        var launcherStatusCalls = 0
        val launcherCb = object : Launcher3OverlayCallback.Stub() {
            override fun overlayScrollChanged(progress: Float) = Unit
            override fun overlayStatusChanged(status: Int) { launcherStatusCalls++ }
        }

        val bundle = Bundle().apply {
            putParcelable("layout_params", WindowManager.LayoutParams().apply { token = Binder() })
            putInt("client_options", 7)
        }
        bridgeOverlay.windowAttached2(bundle, launcherCb)
        shadowOf(android.os.Looper.getMainLooper()).idle()

        val snapshot = StillFeedBridgeTelemetry.state.value
        assertTrue(snapshot.upstreamConnected)
        assertTrue(snapshot.upstreamHasContent)
        assertEquals(0, launcherStatusCalls)
        assertEquals(0, snapshot.realStatusCallbacks)
        org.junit.Assert.assertFalse(snapshot.overlayAvailable)

        controller.unbind().destroy()
    }

    @Test
    fun statusActivity_rendersDiagnosticsAndActionButtons() {
        composeRule.onNodeWithTag("bridge_status_root").assertIsDisplayed()
        composeRule.onNodeWithTag("bridge_status_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("bridge_checklist_card").assertIsDisplayed()
        composeRule.onNodeWithTag("check_debuggable").assertIsDisplayed()
        composeRule.onNodeWithTag("check_signature").assertIsDisplayed()
        composeRule.onNodeWithTag("bridge_test_relay_button").assertIsDisplayed()
        composeRule.onNodeWithTag("bridge_open_still_button").assertIsDisplayed()
    }
}
