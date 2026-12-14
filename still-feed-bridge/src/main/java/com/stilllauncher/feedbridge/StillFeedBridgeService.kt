package com.stilllauncher.feedbridge

import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Binder
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Process
import android.util.Log
import android.view.WindowManager
import com.android.launcher3.ILauncherOverlay as Launcher3Overlay
import com.android.launcher3.ILauncherOverlayCallback as Launcher3OverlayCallback
import com.google.android.libraries.launcherclient.ILauncherOverlay as GoogleClientOverlay
import com.google.android.libraries.launcherclient.ILauncherOverlayCallback as GoogleClientOverlayCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicInteger

data class BridgeTelemetrySnapshot(
    val launcherConnected: Boolean = false,
    val upstreamBound: Boolean = false,
    val upstreamConnected: Boolean = false,
    val overlayAvailable: Boolean = false,
    val upstreamHasContent: Boolean = false,
    val windowTokenAttached: Boolean = false,
    val attachCallsForwarded: Int = 0,
    val realStatusCallbacks: Int = 0,
    val scrollCallbacks: Int = 0,
    val lastOverlayStatus: Int = 0,
    val negotiatedDescriptor: String? = null,
    val serverApiVersion: Int = StillFeedBridgeService.DEFAULT_SERVER_API_VERSION,
    val forwardedCalls: Int = 0,
    val lastError: String? = null
)

object StillFeedBridgeTelemetry {
    private val _state = MutableStateFlow(BridgeTelemetrySnapshot())
    val state: StateFlow<BridgeTelemetrySnapshot> = _state.asStateFlow()

    internal fun update(transform: (BridgeTelemetrySnapshot) -> BridgeTelemetrySnapshot) {
        _state.update(transform)
    }

    internal fun resetForTest() {
        _state.value = BridgeTelemetrySnapshot()
    }
}

/**
 * Debuggable Companion Bridge APK service (`com.stilllauncher.feedbridge`) that works around
 * Google App's non-system restriction on `com.android.launcher3.WINDOW_OVERLAY`.
 *
 * Launcher -> Bridge:
 *   Still Launcher (`com.aistudio.stilllauncher.qvrkpm`, verified at runtime via Binder calling UID)
 *   binds here and sends its Activity window token (`windowAttached2`), lifecycle
 *   (`setActivityState`, `onResume`, `onPause`), and swipe progress (`startScroll`, `onScroll`,
 *   `endScroll`, `openOverlay`).
 *
 * Bridge -> Google App:
 *   Because this companion APK is `android:debuggable="true"`, `com.google.android.googlequicksearchbox`
 *   accepts its `WINDOW_OVERLAY` bind using `app://com.stilllauncher.feedbridge:<bridgeUid>?v=<api>&cv=14`.
 *   All AIDL calls, window tokens, lifecycle transitions, and callbacks are relayed straight through,
 *   replaying any attach/resume/open calls that arrived while Google App was cold-starting.
 *   Overlay availability is ONLY reported true when Google App genuinely invokes
 *   `overlayStatusChanged(status)` with `(status and 1) != 0` (never forged from `hasOverlayContent()`).
 */
class StillFeedBridgeService : Service() {

    companion object {
        private const val TAG = "StillFeedBridgeService"

        const val GOOGLE_APP_PACKAGE = "com.google.android.googlequicksearchbox"
        const val STILL_LAUNCHER_PACKAGE = "com.aistudio.stilllauncher.qvrkpm"
        const val ACTION_WINDOW_OVERLAY = "com.android.launcher3.WINDOW_OVERLAY"
        const val ACTION_BIND_BRIDGE = "com.stilllauncher.feedbridge.ACTION_BIND_BRIDGE"
        const val ACTION_STATUS = "com.stilllauncher.feedbridge.ACTION_STATUS"
        const val PERMISSION_BIND_FEED_BRIDGE =
            "com.stilllauncher.feedbridge.permission.BIND_FEED_BRIDGE"

        const val CLIENT_PROTOCOL_VERSION = 14
        const val DEFAULT_SERVER_API_VERSION = 14
        private const val FALLBACK_SERVER_API_VERSION = 7
        private const val FALLBACK_CLIENT_PROTOCOL_VERSION = 9
        private const val META_SERVICE_API_VERSION = "service.api.version"
        private const val LEGACY_ATTACH_RETRY_DELAY_MS = 800L
        private const val LEGACY_PROTOCOL_REBIND_DELAY_MS = 1_000L

        const val DESCRIPTOR_LAUNCHER3 = "com.android.launcher3.ILauncherOverlay"
        const val DESCRIPTOR_GOOGLE_CLIENT =
            "com.google.android.libraries.launcherclient.ILauncherOverlay"

        fun resolveGoogleOverlayApiVersion(context: Context): Int {
            return runCatching {
                val intent = Intent(ACTION_WINDOW_OVERLAY).apply {
                    setPackage(GOOGLE_APP_PACKAGE)
                    data = Uri.parse("app://${context.packageName}:${Process.myUid()}")
                }
                val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.packageManager.resolveService(
                        intent,
                        PackageManager.ResolveInfoFlags.of(PackageManager.GET_META_DATA.toLong())
                    )
                } else {
                    @Suppress("DEPRECATION")
                    context.packageManager.resolveService(intent, PackageManager.GET_META_DATA)
                }
                resolved?.serviceInfo?.metaData?.getInt(
                    META_SERVICE_API_VERSION,
                    DEFAULT_SERVER_API_VERSION
                ) ?: DEFAULT_SERVER_API_VERSION
            }.getOrDefault(DEFAULT_SERVER_API_VERSION)
        }

        fun buildUpstreamOverlayIntent(
            context: Context,
            serverApiVersion: Int,
            clientVersion: Int = CLIENT_PROTOCOL_VERSION
        ): Intent {
            val uri = Uri.parse("app://${context.packageName}:${Process.myUid()}")
                .buildUpon()
                .appendQueryParameter("v", serverApiVersion.toString())
                .appendQueryParameter("cv", clientVersion.toString())
                .build()
            val intent = Intent(ACTION_WINDOW_OVERLAY).apply {
                setPackage(GOOGLE_APP_PACKAGE)
                data = uri
            }
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.resolveService(
                    intent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.GET_META_DATA.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.resolveService(intent, PackageManager.GET_META_DATA)
            }
            resolved?.serviceInfo?.let { sInfo ->
                intent.component = ComponentName(sInfo.packageName, sInfo.name)
            }
            return intent
        }
    }

    private sealed interface PendingAttach {
        data class Legacy(
            val layoutParams: WindowManager.LayoutParams?,
            val flags: Int
        ) : PendingAttach

        data class Bundled(
            val bundle: Bundle
        ) : PendingAttach
    }

    private interface UpstreamOverlayAdapter {
        val descriptor: String
        fun startScroll()
        fun onScroll(progress: Float)
        fun endScroll()
        fun windowAttached(lp: WindowManager.LayoutParams?, flags: Int)
        fun windowAttached2(bundle: Bundle)
        fun windowDetached(isChangingConfigurations: Boolean)
        fun closeOverlay(flags: Int)
        fun onPause()
        fun onResume()
        fun openOverlay(flags: Int)
        fun requestVoiceDetection(start: Boolean)
        fun getVoiceSearchLanguage(): String?
        fun isVoiceDetectionRunning(): Boolean
        fun hasOverlayContent(): Boolean
        fun setActivityState(flags: Int)
        fun startSearch(data: ByteArray?, bundle: Bundle?): Boolean
    }

    private val lock = Any()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val forwardedCounter = AtomicInteger(0)
    private val attachForwardedCounter = AtomicInteger(0)
    private val realStatusCallbackCounter = AtomicInteger(0)
    private val scrollCallbackCounter = AtomicInteger(0)

    @Volatile
    private var upstreamAdapter: UpstreamOverlayAdapter? = null

    @Volatile
    private var isUpstreamBound: Boolean = false

    @Volatile
    private var activeServerApiVersion: Int = DEFAULT_SERVER_API_VERSION

    @Volatile
    private var usingLegacyProtocolBind: Boolean = false

    @Volatile
    private var attemptedLegacyProtocolRebind: Boolean = false

    @Volatile
    private var launcherCallback: Launcher3OverlayCallback? = null

    @Volatile
    private var pendingAttach: PendingAttach? = null

    @Volatile
    private var lastActivityState: Int? = null

    @Volatile
    private var isLauncherResumed: Boolean = false

    @Volatile
    private var pendingOpenFlags: Int? = null

    @Volatile
    private var lastKnownOverlayStatus: Int = 0

    @Volatile
    private var hasReceivedRealStatusCallback: Boolean = false

    private var attachRetryRunnable: Runnable? = null
    private var protocolRebindRunnable: Runnable? = null

    // Callbacks registered with Google App; forward straight back to Still Launcher.
    private val googleClientCallbackStub = object : GoogleClientOverlayCallback.Stub() {
        override fun overlayScrollChanged(progress: Float) {
            dispatchScrollToLauncher(progress)
        }

        override fun overlayStatusChanged(status: Int) {
            dispatchRealStatusToLauncher(status)
        }
    }

    private val launcher3CallbackStub = object : Launcher3OverlayCallback.Stub() {
        override fun overlayScrollChanged(progress: Float) {
            dispatchScrollToLauncher(progress)
        }

        override fun overlayStatusChanged(status: Int) {
            dispatchRealStatusToLauncher(status)
        }
    }

    private val upstreamConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            if (service == null) return
            var adapter = createUpstreamAdapter(service, forcePreferred = false)

            var upstreamHasContent = false
            try {
                upstreamHasContent = adapter.hasOverlayContent()
            } catch (err: SecurityException) {
                Log.w(
                    TAG,
                    "Upstream descriptor ${adapter.descriptor} rejected by Google App; flipping",
                    err
                )
                adapter = createUpstreamAdapter(
                    service = service,
                    preferGoogleClient = adapter.descriptor != DESCRIPTOR_GOOGLE_CLIENT,
                    forcePreferred = true
                )
                upstreamHasContent = runCatching { adapter.hasOverlayContent() }.getOrDefault(false)
            } catch (_: Throwable) {
                // Keep negotiated adapter and proceed with window attach.
            }

            val attachToReplay: PendingAttach?
            val stateToReplay: Int?
            val shouldResume: Boolean
            val openFlagsToReplay: Int?
            synchronized(lock) {
                upstreamAdapter = adapter
                attachToReplay = pendingAttach
                stateToReplay = lastActivityState
                shouldResume = isLauncherResumed || ((lastActivityState ?: 0) and 2) != 0
                openFlagsToReplay = pendingOpenFlags
                pendingOpenFlags = null
            }
            StillFeedBridgeTelemetry.update {
                it.copy(
                    upstreamConnected = true,
                    upstreamHasContent = upstreamHasContent,
                    negotiatedDescriptor = adapter.descriptor,
                    lastError = null
                )
            }
            Log.i(
                TAG,
                "Upstream Google App connected (${adapter.descriptor}, hasContent=$upstreamHasContent)"
            )

            if (attachToReplay != null) {
                runCatching {
                    dispatchAttachToUpstream(adapter, attachToReplay)
                    stateToReplay?.let { adapter.setActivityState(it) }
                    if (shouldResume) {
                        adapter.onResume()
                    }
                    if (openFlagsToReplay != null) {
                        adapter.openOverlay(openFlagsToReplay)
                    }
                    recordForwardedCall()
                }.onFailure { err ->
                    Log.w(TAG, "Failed to replay pending attach to Google App", err)
                    StillFeedBridgeTelemetry.update { it.copy(lastError = err.message) }
                }
                scheduleAttachFallbacksIfNeeded(attachToReplay)
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            cancelPendingFallbacks()
            synchronized(lock) {
                upstreamAdapter = null
            }
            lastKnownOverlayStatus = 0
            hasReceivedRealStatusCallback = false
            StillFeedBridgeTelemetry.update {
                it.copy(
                    upstreamConnected = false,
                    overlayAvailable = false,
                    upstreamHasContent = false,
                    lastOverlayStatus = 0
                )
            }
            forwardDisconnectStatusToLauncher()
            Log.w(TAG, "Upstream Google App disconnected")
        }

        override fun onBindingDied(name: ComponentName?) {
            cancelPendingFallbacks()
            synchronized(lock) {
                upstreamAdapter = null
            }
            lastKnownOverlayStatus = 0
            hasReceivedRealStatusCallback = false
            StillFeedBridgeTelemetry.update {
                it.copy(
                    upstreamConnected = false,
                    overlayAvailable = false,
                    upstreamHasContent = false,
                    lastOverlayStatus = 0,
                    lastError = "Google App overlay binding died — reconnecting"
                )
            }
            forwardDisconnectStatusToLauncher()
            if (StillFeedBridgeTelemetry.state.value.launcherConnected) {
                unbindUpstream()
                ensureUpstreamBound()
            }
        }
    }

    private fun cancelPendingFallbacks() {
        attachRetryRunnable?.let { mainHandler.removeCallbacks(it) }
        attachRetryRunnable = null
        protocolRebindRunnable?.let { mainHandler.removeCallbacks(it) }
        protocolRebindRunnable = null
    }

    private fun scheduleAttachFallbacksIfNeeded(attach: PendingAttach) {
        cancelPendingFallbacks()
        if ((lastKnownOverlayStatus and 1) != 0 && hasReceivedRealStatusCallback) return
        if (attach !is PendingAttach.Bundled) return

        attach.bundle.classLoader = WindowManager.LayoutParams::class.java.classLoader
        @Suppress("DEPRECATION")
        val lp = attach.bundle.getParcelable<WindowManager.LayoutParams>("layout_params")
        val opts = attach.bundle.getInt("client_options", 7)
        if (opts == 0 || lp?.token == null) return

        val legacyAttachRetry = Runnable {
            if (hasReceivedRealStatusCallback && (lastKnownOverlayStatus and 1) != 0) return@Runnable
            val adapter = upstreamAdapter ?: return@Runnable
            runCatching {
                Log.i(TAG, "No real Google status callback after windowAttached2; retrying legacy windowAttached")
                adapter.windowAttached(lp, opts)
                adapter.setActivityState(lastActivityState ?: 3)
                adapter.onResume()
                recordForwardedCall()
            }.onFailure { err ->
                Log.w(TAG, "Legacy windowAttached retry failed", err)
                StillFeedBridgeTelemetry.update { it.copy(lastError = "legacyAttach: ${err.message}") }
            }

            if (!usingLegacyProtocolBind && !attemptedLegacyProtocolRebind) {
                val rebindTask = Runnable {
                    if (hasReceivedRealStatusCallback && (lastKnownOverlayStatus and 1) != 0) {
                        return@Runnable
                    }
                    if (!StillFeedBridgeTelemetry.state.value.launcherConnected) return@Runnable
                    attemptedLegacyProtocolRebind = true
                    Log.i(TAG, "Retrying upstream Google App bind with legacy protocol v=7&cv=9")
                    unbindUpstream()
                    ensureUpstreamBound(forceLegacyProtocol = true)
                }
                protocolRebindRunnable = rebindTask
                mainHandler.postDelayed(rebindTask, LEGACY_PROTOCOL_REBIND_DELAY_MS)
            }
        }
        attachRetryRunnable = legacyAttachRetry
        mainHandler.postDelayed(legacyAttachRetry, LEGACY_ATTACH_RETRY_DELAY_MS)
    }

    private fun dispatchAttachToUpstream(adapter: UpstreamOverlayAdapter, attach: PendingAttach) {
        when (attach) {
            is PendingAttach.Bundled -> {
                attach.bundle.classLoader = WindowManager.LayoutParams::class.java.classLoader
                @Suppress("DEPRECATION")
                val lp = attach.bundle.getParcelable<WindowManager.LayoutParams>("layout_params")
                val opts = attach.bundle.getInt("client_options", 7)
                if (activeServerApiVersion < 7) {
                    adapter.windowAttached(lp, opts)
                } else {
                    try {
                        adapter.windowAttached2(attach.bundle)
                    } catch (err: Throwable) {
                        Log.w(TAG, "windowAttached2 threw; retrying legacy windowAttached", err)
                        adapter.windowAttached(lp, opts)
                    }
                }
            }
            is PendingAttach.Legacy -> {
                adapter.windowAttached(attach.layoutParams, attach.flags)
            }
        }
        val attachCount = attachForwardedCounter.incrementAndGet()
        StillFeedBridgeTelemetry.update {
            it.copy(
                attachCallsForwarded = attachCount,
                lastError = null
            )
        }
    }

    private fun createUpstreamAdapter(
        service: IBinder,
        preferGoogleClient: Boolean = true,
        forcePreferred: Boolean = false
    ): UpstreamOverlayAdapter {
        val descriptor = if (forcePreferred) {
            null
        } else {
            runCatching { service.interfaceDescriptor }.getOrNull()
        }
        val useLauncher3 = when (descriptor) {
            DESCRIPTOR_LAUNCHER3 -> true
            DESCRIPTOR_GOOGLE_CLIENT -> false
            else -> !preferGoogleClient
        }
        return if (useLauncher3) {
            val proxy = Launcher3Overlay.Stub.asInterface(service)
            object : UpstreamOverlayAdapter {
                override val descriptor: String = DESCRIPTOR_LAUNCHER3
                override fun startScroll() = proxy.startScroll()
                override fun onScroll(progress: Float) = proxy.onScroll(progress)
                override fun endScroll() = proxy.endScroll()
                override fun windowAttached(lp: WindowManager.LayoutParams?, flags: Int) =
                    proxy.windowAttached(lp, launcher3CallbackStub, flags)

                override fun windowAttached2(bundle: Bundle) =
                    proxy.windowAttached2(bundle, launcher3CallbackStub)

                override fun windowDetached(isChangingConfigurations: Boolean) =
                    proxy.windowDetached(isChangingConfigurations)

                override fun closeOverlay(flags: Int) = proxy.closeOverlay(flags)
                override fun onPause() = proxy.onPause()
                override fun onResume() = proxy.onResume()
                override fun openOverlay(flags: Int) = proxy.openOverlay(flags)
                override fun requestVoiceDetection(start: Boolean) =
                    proxy.requestVoiceDetection(start)

                override fun getVoiceSearchLanguage(): String? = proxy.voiceSearchLanguage
                override fun isVoiceDetectionRunning(): Boolean = proxy.isVoiceDetectionRunning
                override fun hasOverlayContent(): Boolean = proxy.hasOverlayContent()
                override fun setActivityState(flags: Int) = proxy.setActivityState(flags)
                override fun startSearch(data: ByteArray?, bundle: Bundle?): Boolean =
                    proxy.startSearch(data, bundle)
            }
        } else {
            val proxy = GoogleClientOverlay.Stub.asInterface(service)
            object : UpstreamOverlayAdapter {
                override val descriptor: String = DESCRIPTOR_GOOGLE_CLIENT
                override fun startScroll() = proxy.startScroll()
                override fun onScroll(progress: Float) = proxy.onScroll(progress)
                override fun endScroll() = proxy.endScroll()
                override fun windowAttached(lp: WindowManager.LayoutParams?, flags: Int) =
                    proxy.windowAttached(lp, googleClientCallbackStub, flags)

                override fun windowAttached2(bundle: Bundle) =
                    proxy.windowAttached2(bundle, googleClientCallbackStub)

                override fun windowDetached(isChangingConfigurations: Boolean) =
                    proxy.windowDetached(isChangingConfigurations)

                override fun closeOverlay(flags: Int) = proxy.closeOverlay(flags)
                override fun onPause() = proxy.onPause()
                override fun onResume() = proxy.onResume()
                override fun openOverlay(flags: Int) = proxy.openOverlay(flags)
                override fun requestVoiceDetection(start: Boolean) =
                    proxy.requestVoiceDetection(start)

                override fun getVoiceSearchLanguage(): String? = proxy.voiceSearchLanguage
                override fun isVoiceDetectionRunning(): Boolean = proxy.isVoiceDetectionRunning
                override fun hasOverlayContent(): Boolean = proxy.hasOverlayContent()
                override fun setActivityState(flags: Int) = proxy.setActivityState(flags)
                override fun startSearch(data: ByteArray?, bundle: Bundle?): Boolean =
                    proxy.startSearch(data, bundle)
            }
        }
    }

    internal fun verifyAllowedCaller() {
        val callingUid = Binder.getCallingUid()
        if (callingUid == Process.myUid() || callingUid == Process.SYSTEM_UID) return
        val callerPackages = runCatching { packageManager.getPackagesForUid(callingUid) }.getOrNull()
        val allowed = callerPackages?.any { it == STILL_LAUNCHER_PACKAGE || it == packageName } == true
        if (!allowed) {
            throw SecurityException(
                "Unauthorized caller uid=$callingUid for StillFeedBridgeService"
            )
        }
    }

    private val relayBinder = object : Launcher3Overlay.Stub() {
        override fun startScroll() {
            verifyAllowedCaller()
            ensureUpstreamBound()
            forwardUnit("startScroll") { it.startScroll() }
        }

        override fun onScroll(progress: Float) {
            verifyAllowedCaller()
            forwardUnit("onScroll") { it.onScroll(progress) }
        }

        override fun endScroll() {
            verifyAllowedCaller()
            forwardUnit("endScroll") { it.endScroll() }
        }

        override fun windowAttached(
            lp: WindowManager.LayoutParams?,
            callbacks: Launcher3OverlayCallback?,
            flags: Int
        ) {
            verifyAllowedCaller()
            val hasToken = lp?.token != null
            val attach = PendingAttach.Legacy(lp, flags)
            synchronized(lock) {
                launcherCallback = callbacks
                pendingAttach = attach
            }
            StillFeedBridgeTelemetry.update {
                it.copy(
                    windowTokenAttached = hasToken,
                    lastError = if (hasToken) it.lastError else "Received null window token"
                )
            }
            ensureUpstreamBound()
            val adapter = upstreamAdapter
            if (adapter != null) {
                forwardUnit("windowAttached") { dispatchAttachToUpstream(it, attach) }
            }
        }

        override fun windowAttached2(
            bundle: Bundle?,
            callbacks: Launcher3OverlayCallback?
        ) {
            verifyAllowedCaller()
            val safeBundle = Bundle().apply {
                classLoader = WindowManager.LayoutParams::class.java.classLoader
                if (bundle != null) {
                    bundle.classLoader = WindowManager.LayoutParams::class.java.classLoader
                    putAll(bundle)
                }
            }
            @Suppress("DEPRECATION")
            val lp = safeBundle.getParcelable<WindowManager.LayoutParams>("layout_params")
            val hasToken = lp?.token != null
            val attach = PendingAttach.Bundled(safeBundle)
            synchronized(lock) {
                launcherCallback = callbacks
                pendingAttach = attach
            }
            StillFeedBridgeTelemetry.update {
                it.copy(
                    windowTokenAttached = hasToken,
                    lastError = if (hasToken) it.lastError else "windowAttached2 missing window token"
                )
            }
            ensureUpstreamBound()
            val adapter = upstreamAdapter
            if (adapter != null) {
                forwardUnit("windowAttached2") { dispatchAttachToUpstream(it, attach) }
                if (hasReceivedRealStatusCallback && (lastKnownOverlayStatus and 1) != 0) {
                    val cb = launcherCallback
                    if (cb != null) {
                        runCatching { cb.overlayStatusChanged(lastKnownOverlayStatus) }
                    }
                } else {
                    scheduleAttachFallbacksIfNeeded(attach)
                }
            }
        }

        override fun windowDetached(isChangingConfigurations: Boolean) {
            verifyAllowedCaller()
            cancelPendingFallbacks()
            synchronized(lock) {
                pendingAttach = null
                pendingOpenFlags = null
                if (!isChangingConfigurations) {
                    launcherCallback = null
                    lastKnownOverlayStatus = 0
                    hasReceivedRealStatusCallback = false
                }
            }
            StillFeedBridgeTelemetry.update {
                it.copy(
                    windowTokenAttached = false,
                    overlayAvailable = if (isChangingConfigurations) it.overlayAvailable else false,
                    lastOverlayStatus = if (isChangingConfigurations) it.lastOverlayStatus else 0
                )
            }
            forwardUnit("windowDetached") { it.windowDetached(isChangingConfigurations) }
        }

        override fun closeOverlay(flags: Int) {
            verifyAllowedCaller()
            synchronized(lock) {
                pendingOpenFlags = null
            }
            forwardUnit("closeOverlay") { it.closeOverlay(flags) }
        }

        override fun onPause() {
            verifyAllowedCaller()
            synchronized(lock) {
                isLauncherResumed = false
            }
            forwardUnit("onPause") { it.onPause() }
        }

        override fun onResume() {
            verifyAllowedCaller()
            synchronized(lock) {
                isLauncherResumed = true
            }
            ensureUpstreamBound()
            forwardUnit("onResume") { it.onResume() }
        }

        override fun openOverlay(flags: Int) {
            verifyAllowedCaller()
            ensureUpstreamBound()
            val adapter = upstreamAdapter
            if (adapter == null) {
                synchronized(lock) {
                    pendingOpenFlags = flags
                }
                return
            }
            forwardUnit("openOverlay") { it.openOverlay(flags) }
        }

        override fun requestVoiceDetection(start: Boolean) {
            verifyAllowedCaller()
            forwardUnit("requestVoiceDetection") { it.requestVoiceDetection(start) }
        }

        override fun getVoiceSearchLanguage(): String? {
            verifyAllowedCaller()
            return forwardValue("getVoiceSearchLanguage", null) { it.getVoiceSearchLanguage() }
        }

        override fun isVoiceDetectionRunning(): Boolean {
            verifyAllowedCaller()
            return forwardValue("isVoiceDetectionRunning", false) { it.isVoiceDetectionRunning() }
        }

        override fun hasOverlayContent(): Boolean {
            verifyAllowedCaller()
            return forwardValue("hasOverlayContent", false) { it.hasOverlayContent() }
        }

        override fun unusedMethod() {
            verifyAllowedCaller()
        }

        override fun setActivityState(flags: Int) {
            verifyAllowedCaller()
            synchronized(lock) {
                lastActivityState = flags
                isLauncherResumed = (flags and 2) != 0
            }
            forwardUnit("setActivityState") { it.setActivityState(flags) }
        }

        override fun startSearch(data: ByteArray?, bundle: Bundle?): Boolean {
            verifyAllowedCaller()
            return forwardValue("startSearch", false) { it.startSearch(data, bundle) }
        }
    }

    override fun onBind(intent: Intent?): IBinder {
        attemptedLegacyProtocolRebind = false
        StillFeedBridgeTelemetry.update {
            it.copy(launcherConnected = true, lastError = null)
        }
        ensureUpstreamBound()
        return relayBinder
    }

    override fun onRebind(intent: Intent?) {
        super.onRebind(intent)
        attemptedLegacyProtocolRebind = false
        StillFeedBridgeTelemetry.update {
            it.copy(launcherConnected = true, lastError = null)
        }
        ensureUpstreamBound()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        cancelPendingFallbacks()
        synchronized(lock) {
            launcherCallback = null
            pendingAttach = null
            lastActivityState = null
            isLauncherResumed = false
            pendingOpenFlags = null
            lastKnownOverlayStatus = 0
            hasReceivedRealStatusCallback = false
        }
        unbindUpstream()
        StillFeedBridgeTelemetry.update {
            it.copy(
                launcherConnected = false,
                upstreamBound = false,
                upstreamConnected = false,
                overlayAvailable = false,
                upstreamHasContent = false,
                windowTokenAttached = false,
                lastOverlayStatus = 0
            )
        }
        return true
    }

    override fun onDestroy() {
        cancelPendingFallbacks()
        unbindUpstream()
        super.onDestroy()
    }

    private fun ensureUpstreamBound(forceLegacyProtocol: Boolean = false) {
        val callingIdentity = Binder.clearCallingIdentity()
        try {
            synchronized(lock) {
                if (isUpstreamBound && upstreamAdapter != null) return
                if (isUpstreamBound && !forceLegacyProtocol) return
                if (isUpstreamBound) {
                    unbindUpstream()
                }
                val apiVersion = resolveGoogleOverlayApiVersion(applicationContext)
                activeServerApiVersion = apiVersion
                val flags = Context.BIND_AUTO_CREATE or Context.BIND_IMPORTANT

                var bound = false
                if (!forceLegacyProtocol) {
                    val protocolVersion = apiVersion.coerceAtMost(DEFAULT_SERVER_API_VERSION)
                    usingLegacyProtocolBind = false
                    bound = tryBindUpstream(
                        buildUpstreamOverlayIntent(
                            applicationContext,
                            protocolVersion,
                            CLIENT_PROTOCOL_VERSION
                        ),
                        flags
                    )
                }
                if (!bound) {
                    usingLegacyProtocolBind = true
                    bound = tryBindUpstream(
                        buildUpstreamOverlayIntent(
                            applicationContext,
                            FALLBACK_SERVER_API_VERSION,
                            FALLBACK_CLIENT_PROTOCOL_VERSION
                        ),
                        flags
                    )
                }
                isUpstreamBound = bound
                StillFeedBridgeTelemetry.update {
                    it.copy(
                        upstreamBound = bound,
                        serverApiVersion = apiVersion,
                        lastError = if (bound) null else (it.lastError ?: "Google App WINDOW_OVERLAY unavailable")
                    )
                }
            }
        } finally {
            Binder.restoreCallingIdentity(callingIdentity)
        }
    }

    private fun tryBindUpstream(intent: Intent, flags: Int): Boolean {
        return runCatching {
            applicationContext.bindService(intent, upstreamConnection, flags)
        }.getOrElse { err ->
            Log.w(TAG, "Unable to bind upstream Google App WINDOW_OVERLAY", err)
            StillFeedBridgeTelemetry.update { it.copy(lastError = err.message) }
            false
        }
    }

    private fun unbindUpstream() {
        val callingIdentity = Binder.clearCallingIdentity()
        try {
            synchronized(lock) {
                if (isUpstreamBound) {
                    runCatching { applicationContext.unbindService(upstreamConnection) }
                    isUpstreamBound = false
                }
                upstreamAdapter = null
            }
        } finally {
            Binder.restoreCallingIdentity(callingIdentity)
        }
    }

    private fun dispatchScrollToLauncher(progress: Float) {
        val count = scrollCallbackCounter.incrementAndGet()
        StillFeedBridgeTelemetry.update { it.copy(scrollCallbacks = count) }
        val cb = launcherCallback ?: return
        runCatching { cb.overlayScrollChanged(progress) }
    }

    private fun dispatchRealStatusToLauncher(status: Int) {
        hasReceivedRealStatusCallback = true
        lastKnownOverlayStatus = status
        if ((status and 1) != 0) {
            cancelPendingFallbacks()
        }
        val cbCount = realStatusCallbackCounter.incrementAndGet()
        StillFeedBridgeTelemetry.update {
            it.copy(
                realStatusCallbacks = cbCount,
                lastOverlayStatus = status,
                overlayAvailable = (status and 1) != 0
            )
        }
        val cb = launcherCallback ?: return
        runCatching { cb.overlayStatusChanged(status) }
    }

    private fun forwardDisconnectStatusToLauncher() {
        val cb = launcherCallback ?: return
        runCatching { cb.overlayStatusChanged(0) }
    }

    private fun recordForwardedCall() {
        val count = forwardedCounter.incrementAndGet()
        StillFeedBridgeTelemetry.update { it.copy(forwardedCalls = count) }
    }

    private inline fun forwardUnit(name: String, block: (UpstreamOverlayAdapter) -> Unit) {
        val adapter = upstreamAdapter ?: return
        val token = Binder.clearCallingIdentity()
        try {
            runCatching {
                block(adapter)
                recordForwardedCall()
            }.onFailure { err ->
                Log.w(TAG, "Relay call $name failed: ${err.message}")
                StillFeedBridgeTelemetry.update { it.copy(lastError = "$name: ${err.message}") }
            }
        } finally {
            Binder.restoreCallingIdentity(token)
        }
    }

    private inline fun <T> forwardValue(
        name: String,
        fallback: T,
        block: (UpstreamOverlayAdapter) -> T
    ): T {
        val adapter = upstreamAdapter ?: return fallback
        val token = Binder.clearCallingIdentity()
        return try {
            runCatching {
                val result = block(adapter)
                recordForwardedCall()
                result
            }.getOrElse { err ->
                Log.w(TAG, "Relay call $name failed: ${err.message}")
                StillFeedBridgeTelemetry.update { it.copy(lastError = "$name: ${err.message}") }
                fallback
            }
        } finally {
            Binder.restoreCallingIdentity(token)
        }
    }
}
