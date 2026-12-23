package com.example.data

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Process
import android.util.Log
import android.view.View
import android.view.WindowManager
import com.android.launcher3.ILauncherOverlay as Launcher3Overlay
import com.android.launcher3.ILauncherOverlayCallback as Launcher3OverlayCallback
import com.example.model.FeedConnectionMode
import com.google.android.libraries.launcherclient.ILauncherOverlay as GoogleClientOverlay
import com.google.android.libraries.launcherclient.ILauncherOverlayCallback as GoogleClientOverlayCallback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class FeedConnectionPreference {
    AUTO,
    DIRECT_GOOGLE,
    COMPANION_BRIDGE
}

fun FeedConnectionMode.toConnectionPreference(): FeedConnectionPreference = when (this) {
    FeedConnectionMode.AUTO -> FeedConnectionPreference.AUTO
    FeedConnectionMode.DIRECT_GOOGLE -> FeedConnectionPreference.DIRECT_GOOGLE
    FeedConnectionMode.COMPANION_BRIDGE -> FeedConnectionPreference.COMPANION_BRIDGE
}

data class StillFeedBridgeStatus(
    val launcherDebuggable: Boolean = false,
    val bridgeAppInstalled: Boolean,
    val bridgeAppDebuggable: Boolean,
    val bridgeSignatureMatches: Boolean,
    val googleAppInstalled: Boolean,
    val googleOverlayApiVersion: Int = StillFeedBridgeClient.DEFAULT_SERVER_API_VERSION,
    val isBridgeBound: Boolean,
    val isDirectGoogleOverlayBound: Boolean,
    val isWindowAttached: Boolean = false,
    val isOverlayActive: Boolean,
    val lastOverlayStatus: Int = 0,
    val negotiatedDescriptor: String? = null,
    val diagnosticNote: String? = null
)

/**
 * Official-protocol AIDL client for Google Discover (-1) `WINDOW_OVERLAY`.
 *
 * - Mirrors Google's `LauncherClient` dual-binding architecture (`BIND_AUTO_CREATE | BIND_IMPORTANT`
 *   on the Application context + `BIND_AUTO_CREATE | BIND_ADJUST_WITH_ACTIVITY` on the Activity
 *   context) and passes `Activity.getWindow().getAttributes()` verbatim (with `IApplicationToken`).
 * - Allocates fresh `ServiceConnection` and AIDL callback instances per session generation so
 *   toggling the feed off/on or switching fallback modes never suffers stale disconnect races.
 */
object StillFeedBridgeClient {

    private const val TAG = "StillFeedBridgeClient"

    const val BRIDGE_PACKAGE = "com.stilllauncher.feedbridge"
    const val GOOGLE_APP_PACKAGE = "com.google.android.googlequicksearchbox"

    const val ACTION_BIND_BRIDGE = "com.stilllauncher.feedbridge.ACTION_BIND_BRIDGE"
    const val ACTION_BRIDGE_STATUS = "com.stilllauncher.feedbridge.ACTION_STATUS"
    const val ACTION_WINDOW_OVERLAY = "com.android.launcher3.WINDOW_OVERLAY"
    const val PERMISSION_BIND_FEED_BRIDGE =
        "com.stilllauncher.feedbridge.permission.BIND_FEED_BRIDGE"

    const val DESCRIPTOR_LAUNCHER3 = "com.android.launcher3.ILauncherOverlay"
    const val DESCRIPTOR_GOOGLE_CLIENT =
        "com.google.android.libraries.launcherclient.ILauncherOverlay"

    const val CLIENT_PROTOCOL_VERSION = 14
    const val FALLBACK_CLIENT_PROTOCOL_VERSION = 9
    const val DEFAULT_SERVER_API_VERSION = 14
    private const val MIN_MODERN_SERVER_API_VERSION = 9
    const val FALLBACK_SERVER_API_VERSION = 7
    private const val META_SERVICE_API_VERSION = "service.api.version"
    private const val AUTO_FAILOVER_TIMEOUT_MS = 8_000L

    // Official LauncherClient client_options bitmask:
    // bit 0 (1) = enable minus-one overlay, bit 1 (2) = hotword, bit 2 (4) = prewarming.
    const val CLIENT_OPTIONS_FULL_DISCOVER = 1 or 2 or 4

    // Activity state bitmask per LauncherClient specification
    const val ACTIVITY_STATE_STARTED = 1
    const val ACTIVITY_STATE_RESUMED = 2

    fun findActivity(context: Context): Activity? {
        var current: Context? = context
        while (current is ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return null
    }

    fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, 0)
            }
            true
        }.getOrDefault(false)
    }

    fun isPackageDebuggable(context: Context, packageName: String): Boolean {
        return runCatching {
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getApplicationInfo(
                    packageName,
                    PackageManager.ApplicationInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getApplicationInfo(packageName, 0)
            }
            (appInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        }.getOrDefault(false)
    }

    fun doesBridgeSignatureMatch(context: Context): Boolean {
        if (!isPackageInstalled(context, BRIDGE_PACKAGE)) return false
        return runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.checkSignatures(
                context.packageName,
                BRIDGE_PACKAGE
            ) == PackageManager.SIGNATURE_MATCH
        }.getOrDefault(false)
    }

    fun resolveOverlayApiVersion(context: Context, targetPackage: String): Int {
        return runCatching {
            val intent = Intent(ACTION_WINDOW_OVERLAY).apply {
                setPackage(targetPackage)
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

    fun buildOverlayIntent(
        context: Context,
        targetPackage: String,
        protocolVersion: Int,
        clientVersion: Int = maxOf(CLIENT_PROTOCOL_VERSION, protocolVersion),
        includeExplicitComponent: Boolean = false
    ): Intent {
        val intent = Intent(ACTION_WINDOW_OVERLAY).apply {
            setPackage(targetPackage)
            data = Uri.parse("app://${context.packageName}:${Process.myUid()}")
                .buildUpon()
                .appendQueryParameter("v", protocolVersion.toString())
                .appendQueryParameter("cv", clientVersion.toString())
                .build()
        }
        if (includeExplicitComponent) {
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
        }
        return intent
    }

    fun buildWindowAttachBundle(
        layoutParams: WindowManager.LayoutParams,
        configuration: Configuration,
        isDarkTheme: Boolean,
        clientOptions: Int = CLIENT_OPTIONS_FULL_DISCOVER,
        backgroundColorHint: Int? = null,
        secondaryBackgroundColorHint: Int? = null
    ): Bundle {
        val defaultBg = if (isDarkTheme) Color.rgb(18, 20, 23) else Color.rgb(247, 245, 240)
        val defaultSecondary = if (isDarkTheme) Color.rgb(28, 31, 36) else Color.rgb(238, 235, 227)
        val opaqueMask = 0xFF000000.toInt()
        val bgHint = (backgroundColorHint ?: defaultBg) or opaqueMask
        val secondaryBgHint = (secondaryBackgroundColorHint ?: defaultSecondary) or opaqueMask
        return Bundle().apply {
            putParcelable("layout_params", layoutParams)
            putParcelable("configuration", configuration)
            putInt("client_options", clientOptions)
            putBoolean("is_background_dark", isDarkTheme)
            putInt("background_color_hint", bgHint)
            putInt("background_secondary_color_hint", secondaryBgHint)
        }
    }

    suspend fun queryBridgeStatus(
        context: Context,
        isBridgeBound: Boolean,
        isDirectGoogleOverlayBound: Boolean,
        isWindowAttached: Boolean = false,
        isOverlayActive: Boolean,
        lastOverlayStatus: Int = 0,
        negotiatedDescriptor: String? = null,
        diagnosticNote: String? = null
    ): StillFeedBridgeStatus = withContext(Dispatchers.IO) {
        val googleInstalled = isPackageInstalled(context, GOOGLE_APP_PACKAGE)
        StillFeedBridgeStatus(
            launcherDebuggable = isPackageDebuggable(context, context.packageName),
            bridgeAppInstalled = isPackageInstalled(context, BRIDGE_PACKAGE),
            bridgeAppDebuggable = isPackageDebuggable(context, BRIDGE_PACKAGE),
            bridgeSignatureMatches = doesBridgeSignatureMatch(context),
            googleAppInstalled = googleInstalled,
            googleOverlayApiVersion = if (googleInstalled) {
                resolveOverlayApiVersion(context, GOOGLE_APP_PACKAGE)
            } else {
                DEFAULT_SERVER_API_VERSION
            },
            isBridgeBound = isBridgeBound,
            isDirectGoogleOverlayBound = isDirectGoogleOverlayBound,
            isWindowAttached = isWindowAttached,
            isOverlayActive = isOverlayActive,
            lastOverlayStatus = lastOverlayStatus,
            negotiatedDescriptor = negotiatedDescriptor,
            diagnosticNote = diagnosticNote
        )
    }

    fun openBridgeDiagnostics(context: Context): Boolean {
        val statusIntent = Intent(ACTION_BRIDGE_STATUS).apply {
            setPackage(BRIDGE_PACKAGE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (statusIntent.resolveActivity(context.packageManager) != null) {
            return runCatching { context.startActivity(statusIntent) }.isSuccess
        }
        return false
    }

    fun openGoogleApp(context: Context): Boolean {
        val pm = context.packageManager
        val launchIntent = pm.getLaunchIntentForPackage(GOOGLE_APP_PACKAGE)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (launchIntent != null && runCatching { context.startActivity(launchIntent) }.isSuccess) {
            return true
        }
        // Factory/downgraded Google App builds sometimes expose launcher activity via ACTION_MAIN query
        // even when getLaunchIntentForPackage returns null or fails after force-stop/uninstall updates.
        val mainQuery = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            setPackage(GOOGLE_APP_PACKAGE)
        }
        val mainResolved = runCatching { pm.queryIntentActivities(mainQuery, 0) }
            .getOrDefault(emptyList())
            .firstOrNull { it.activityInfo != null }
        if (mainResolved != null) {
            val explicitMain = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = ComponentName(
                    mainResolved.activityInfo.packageName,
                    mainResolved.activityInfo.name
                )
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(explicitMain) }.isSuccess) {
                return true
            }
        }
        val googleSearchIntent = Intent("com.google.android.googlequicksearchbox.GOOGLE_SEARCH").apply {
            setPackage(GOOGLE_APP_PACKAGE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (googleSearchIntent.resolveActivity(pm) != null &&
            runCatching { context.startActivity(googleSearchIntent) }.isSuccess
        ) {
            return true
        }
        val webSearchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            setPackage(GOOGLE_APP_PACKAGE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (webSearchIntent.resolveActivity(pm) != null &&
            runCatching { context.startActivity(webSearchIntent) }.isSuccess
        ) {
            return true
        }
        return runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.isSuccess
    }

    /**
     * Active AIDL session between Still Launcher and Google Discover `WINDOW_OVERLAY`
     * (either directly to `com.google.android.googlequicksearchbox` on debuggable launcher builds
     * or via the debuggable Companion Bridge APK `com.stilllauncher.feedbridge`).
     */
    class BridgeConnection {

        private interface OverlayProxy {
            val descriptor: String
            fun startScroll()
            fun onScroll(progress: Float)
            fun endScroll()
            fun windowAttached(lp: WindowManager.LayoutParams, flags: Int)
            fun windowAttached2(bundle: Bundle)
            fun windowDetached(isChangingConfigurations: Boolean)
            fun openOverlay(flags: Int)
            fun closeOverlay(flags: Int)
            fun onResume()
            fun onPause()
            fun setActivityState(flags: Int)
            fun hasOverlayContent(): Boolean
        }

        private val mainHandler = Handler(Looper.getMainLooper())

        @Volatile
        var sessionGeneration: Int = 0
            private set

        @Volatile
        var isConnecting: Boolean = false
            private set

        @Volatile
        var isServiceConnected: Boolean = false
            private set

        @Volatile
        var isBridgeApkBound: Boolean = false
            private set

        @Volatile
        var isDirectGoogleOverlayBound: Boolean = false
            private set

        @Volatile
        var isOverlayAvailable: Boolean = false
            private set

        @Volatile
        var isWindowAttached: Boolean = false
            private set

        @Volatile
        var negotiatedDescriptor: String? = null
            private set

        @Volatile
        var lastKnownStatus: Int = 0
            private set

        @Volatile
        var realStatusCallbackCount: Int = 0
            private set

        @Volatile
        var scrollCallbackCount: Int = 0
            private set

        @Volatile
        var lastHasOverlayContent: Boolean = false
            private set

        @Volatile
        var diagnosticNote: String? = null
            private set

        @Volatile
        var desiredClientOptions: Int = CLIENT_OPTIONS_FULL_DISCOVER
            private set

        @Volatile
        private var pendingOpenOverlay: Boolean = false
        @Volatile
        private var pendingOpenFlags: Int = 1

        @Volatile
        private var preferredIsDarkTheme: Boolean? = null
        @Volatile
        private var preferredBackgroundColorHint: Int? = null
        @Volatile
        private var preferredSecondaryBackgroundColorHint: Int? = null

        private var overlayProxy: OverlayProxy? = null
        private var boundAppContext: Context? = null
        private var boundActivityContext: Context? = null
        private var activeAppConnection: ServiceConnection? = null
        private var activeActivityConnection: ServiceConnection? = null
        private var activeTargetPackage: String? = null
        private var activePreference: FeedConnectionPreference = FeedConnectionPreference.AUTO
        private var activeServerApiVersion: Int = DEFAULT_SERVER_API_VERSION
        private var attachedActivity: Activity? = null
        private var observedDecorView: View? = null
        private var statusListener: ((connected: Boolean, overlayAvailable: Boolean) -> Unit)? = null
        private var scrollListener: ((progress: Float) -> Unit)? = null
        private var failoverRunnable: Runnable? = null
        private var legacyAttachRetryRunnable: Runnable? = null
        private var autoReconnectRunnable: Runnable? = null
        private var autoReconnectAttempts: Int = 0

        // Single consistent AIDL callback Stubs per BridgeConnection, matching Google's official
        // LauncherClient.OverlayCallbacks so DrawerOverlayService always sees one stable Binder identity.
        private val launcher3Callback = object : Launcher3OverlayCallback.Stub() {
            override fun overlayScrollChanged(progress: Float) {
                scrollCallbackCount++
                runOnMainThread { scrollListener?.invoke(progress) }
            }

            override fun overlayStatusChanged(status: Int) {
                runOnMainThread { handleOverlayStatus(status, sessionGeneration) }
            }
        }

        private val googleClientCallback = object : GoogleClientOverlayCallback.Stub() {
            override fun overlayScrollChanged(progress: Float) {
                scrollCallbackCount++
                runOnMainThread { scrollListener?.invoke(progress) }
            }

            override fun overlayStatusChanged(status: Int) {
                runOnMainThread { handleOverlayStatus(status, sessionGeneration) }
            }
        }

        private val decorAttachListener = object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                val activity = attachedActivity ?: return
                if (isServiceConnected) {
                    attachWindow(activity, forceReattach = true)
                }
            }

            override fun onViewDetachedFromWindow(v: View) {
                val changing = attachedActivity?.isChangingConfigurations == true
                if (isWindowAttached) {
                    runCatching { overlayProxy?.windowDetached(changing) }
                    isWindowAttached = false
                }
            }
        }

        private fun runOnMainThread(action: () -> Unit) {
            if (Looper.myLooper() == Looper.getMainLooper()) {
                action()
            } else {
                mainHandler.post(action)
            }
        }

        private fun cancelScheduledFailover() {
            failoverRunnable?.let { mainHandler.removeCallbacks(it) }
            failoverRunnable = null
        }

        private fun cancelLegacyAttachRetry() {
            legacyAttachRetryRunnable?.let { mainHandler.removeCallbacks(it) }
            legacyAttachRetryRunnable = null
        }

        private fun cancelAutoReconnect() {
            autoReconnectRunnable?.let { mainHandler.removeCallbacks(it) }
            autoReconnectRunnable = null
        }

        private fun scheduleAutoReconnect(generation: Int) {
            cancelAutoReconnect()
            val activity = attachedActivity ?: return
            if (desiredClientOptions == 0 || activity.isFinishing || activity.isDestroyed) return
            if (autoReconnectAttempts >= 3) return
            val delayMs = 600L * (autoReconnectAttempts + 1)
            autoReconnectAttempts++
            val appCtx = boundAppContext ?: activity.applicationContext
            val pref = activePreference
            val savedScroll = scrollListener
            val savedStatus = statusListener
            val runnable = Runnable {
                if (generation != sessionGeneration) return@Runnable
                if (desiredClientOptions == 0 || attachedActivity !== activity) return@Runnable
                if (activity.isFinishing || activity.isDestroyed) return@Runnable
                if (isServiceConnected || isConnecting) return@Runnable
                Log.i(TAG, "Scheduling automatic Discover reconnect (attempt $autoReconnectAttempts)")
                bindInternal(
                    context = appCtx,
                    activity = activity,
                    preference = pref,
                    onOverlayScroll = savedScroll,
                    onStatusChanged = { c, a -> savedStatus?.invoke(c, a) },
                    resetReconnectBudget = false
                )
            }
            autoReconnectRunnable = runnable
            mainHandler.postDelayed(runnable, delayMs)
        }

        private fun buildTelemetryTag(context: Context?, usedAttrToken: Boolean? = null): String {
            val appCtx = context?.applicationContext
            val dbg = if (appCtx != null) {
                if (isPackageDebuggable(appCtx, appCtx.packageName)) "Y" else "N"
            } else "?"
            val brg = if (appCtx != null) {
                when {
                    !isPackageInstalled(appCtx, BRIDGE_PACKAGE) -> "none"
                    doesBridgeSignatureMatch(appCtx) -> "ok"
                    else -> "diffsig"
                }
            } else "?"
            val desc = when (negotiatedDescriptor) {
                DESCRIPTOR_GOOGLE_CLIENT -> "gc"
                DESCRIPTOR_LAUNCHER3 -> "l3"
                else -> "?"
            }
            val mode = when (activePreference) {
                FeedConnectionPreference.AUTO -> "AUTO"
                FeedConnectionPreference.DIRECT_GOOGLE -> "DIR"
                FeedConnectionPreference.COMPANION_BRIDGE -> "BRG"
            }
            val tokPart = when (usedAttrToken) {
                true -> ",tok=attr"
                false -> ",tok=decor"
                null -> ""
            }
            val hc = if (lastHasOverlayContent) "Y" else "N"
            return "dbg=$dbg,brg=$brg,v$activeServerApiVersion,$desc,$mode$tokPart,hc=$hc,cb=$realStatusCallbackCount"
        }

        internal fun handleOverlayStatus(status: Int, generation: Int = sessionGeneration) {
            if (generation != sessionGeneration) return
            realStatusCallbackCount++
            cancelLegacyAttachRetry()
            lastKnownStatus = status
            val serverReportsActive = (status and 1) != 0
            isOverlayAvailable = serverReportsActive && desiredClientOptions != 0
            if (isOverlayAvailable) {
                isConnecting = false
                autoReconnectAttempts = 0
                cancelScheduledFailover()
                cancelAutoReconnect()
                diagnosticNote = "Google App overlay active (status=$status)"
            } else if (desiredClientOptions == 0) {
                isConnecting = false
                diagnosticNote = "Google Discover feed disabled"
            } else {
                diagnosticNote = "Google App status=$status (Discover may be disabled in Google App)"
            }
            statusListener?.invoke(isServiceConnected, isOverlayAvailable)
        }

        private fun createAppKeepAliveConnection(
            generation: Int,
            appContext: Context,
            hasActivityConnection: Boolean
        ): ServiceConnection {
            return object : ServiceConnection {
                override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                    if (generation != sessionGeneration || service == null) {
                        if (generation != sessionGeneration) {
                            runCatching { appContext.unbindService(this) }
                        }
                        return
                    }
                    // Official LauncherClient pattern: when an Activity-scoped BIND_ADJUST_WITH_ACTIVITY
                    // connection is active, the Application-scoped BIND_IMPORTANT connection serves only
                    // as process keep-alive so we never send duplicate windowAttached2 handshakes 1ms apart.
                    if (!hasActivityConnection && overlayProxy == null) {
                        onOverlayBinderConnected(service, generation)
                    }
                }

                override fun onServiceDisconnected(name: ComponentName?) {
                    // Primary activity connection drives disconnect state for this generation.
                }
            }
        }

        private fun createPrimaryActivityConnection(
            generation: Int,
            activityHost: Context,
            targetPkg: String
        ): ServiceConnection {
            return object : ServiceConnection {
                override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                    if (generation != sessionGeneration || service == null) {
                        if (generation != sessionGeneration) {
                            runCatching { activityHost.unbindService(this) }
                        }
                        return
                    }
                    onOverlayBinderConnected(service, generation)
                }

                override fun onServiceDisconnected(name: ComponentName?) {
                    if (generation != sessionGeneration) return
                    val shouldReconnect = desiredClientOptions != 0 &&
                        attachedActivity?.let { !it.isFinishing && !it.isDestroyed } == true
                    resetConnectionState("Service disconnected ($targetPkg)")
                    runOnMainThread { statusListener?.invoke(false, false) }
                    if (shouldReconnect) {
                        scheduleAutoReconnect(generation)
                    }
                }

                override fun onBindingDied(name: ComponentName?) {
                    if (generation != sessionGeneration) return
                    val shouldReconnect = desiredClientOptions != 0 &&
                        attachedActivity?.let { !it.isFinishing && !it.isDestroyed } == true
                    resetConnectionState("Overlay binding died ($targetPkg)")
                    runOnMainThread { statusListener?.invoke(false, false) }
                    if (shouldReconnect) {
                        scheduleAutoReconnect(generation)
                    }
                }
            }
        }

        private fun onOverlayBinderConnected(service: IBinder, generation: Int) {
            if (generation != sessionGeneration) return
            var proxy = createProxy(service, preferGoogleClient = activeTargetPackage == GOOGLE_APP_PACKAGE)

            // Probe synchronous hasOverlayContent() to catch AIDL interface descriptor mismatch
            // immediately (oneway windowAttached2 silently drops interface mismatches on the server).
            var initialHasContent = false
            try {
                initialHasContent = proxy.hasOverlayContent()
            } catch (err: SecurityException) {
                Log.w(
                    TAG,
                    "Descriptor ${proxy.descriptor} rejected by $activeTargetPackage; flipping descriptor",
                    err
                )
                proxy = createProxy(
                    service,
                    preferGoogleClient = proxy.descriptor != DESCRIPTOR_GOOGLE_CLIENT,
                    forcePreferred = true
                )
                initialHasContent = runCatching { proxy.hasOverlayContent() }.getOrDefault(false)
            } catch (_: Throwable) {
                // Keep chosen proxy and proceed with window attach.
            }

            overlayProxy = proxy
            negotiatedDescriptor = proxy.descriptor
            lastHasOverlayContent = initialHasContent
            isServiceConnected = true
            isBridgeApkBound = activeTargetPackage == BRIDGE_PACKAGE
            isDirectGoogleOverlayBound = activeTargetPackage == GOOGLE_APP_PACKAGE
            diagnosticNote = "Bound to $activeTargetPackage (${proxy.descriptor})"

            val attached = attachedActivity?.let { activity ->
                attachWindow(activity, forceReattach = true)
            } ?: false

            if (attached && pendingOpenOverlay && desiredClientOptions != 0) {
                val flags = pendingOpenFlags
                pendingOpenOverlay = false
                runCatching { proxy.openOverlay(flags) }
            }

            // Never forge isOverlayAvailable=true from hasOverlayContent(); wait for a genuine
            // overlayStatusChanged(status) callback from Google App with (status and 1) != 0.
            runOnMainThread {
                if (generation == sessionGeneration) {
                    statusListener?.invoke(true, isOverlayAvailable)
                }
            }
            Log.i(
                TAG,
                "Connected to $activeTargetPackage (${proxy.descriptor}, hasContent=$initialHasContent) [gen=$generation]"
            )
        }

        private fun createProxy(
            service: IBinder,
            preferGoogleClient: Boolean = false,
            forcePreferred: Boolean = false
        ): OverlayProxy {
            val descriptor = if (forcePreferred) {
                null
            } else {
                runCatching { service.interfaceDescriptor }.getOrNull()
            }
            val useGoogleClient = when (descriptor) {
                DESCRIPTOR_GOOGLE_CLIENT -> true
                DESCRIPTOR_LAUNCHER3 -> false
                else -> preferGoogleClient
            }
            return if (useGoogleClient) {
                val stub = GoogleClientOverlay.Stub.asInterface(service)
                object : OverlayProxy {
                    override val descriptor: String = DESCRIPTOR_GOOGLE_CLIENT
                    override fun startScroll() = stub.startScroll()
                    override fun onScroll(progress: Float) = stub.onScroll(progress)
                    override fun endScroll() = stub.endScroll()
                    override fun windowAttached(lp: WindowManager.LayoutParams, flags: Int) =
                        stub.windowAttached(lp, googleClientCallback, flags)

                    override fun windowAttached2(bundle: Bundle) =
                        stub.windowAttached2(bundle, googleClientCallback)

                    override fun windowDetached(isChangingConfigurations: Boolean) =
                        stub.windowDetached(isChangingConfigurations)

                    override fun openOverlay(flags: Int) = stub.openOverlay(flags)
                    override fun closeOverlay(flags: Int) = stub.closeOverlay(flags)
                    override fun onResume() = stub.onResume()
                    override fun onPause() = stub.onPause()
                    override fun setActivityState(flags: Int) = stub.setActivityState(flags)
                    override fun hasOverlayContent(): Boolean = stub.hasOverlayContent()
                }
            } else {
                val stub = Launcher3Overlay.Stub.asInterface(service)
                object : OverlayProxy {
                    override val descriptor: String = DESCRIPTOR_LAUNCHER3
                    override fun startScroll() = stub.startScroll()
                    override fun onScroll(progress: Float) = stub.onScroll(progress)
                    override fun endScroll() = stub.endScroll()
                    override fun windowAttached(lp: WindowManager.LayoutParams, flags: Int) =
                        stub.windowAttached(lp, launcher3Callback, flags)

                    override fun windowAttached2(bundle: Bundle) =
                        stub.windowAttached2(bundle, launcher3Callback)

                    override fun windowDetached(isChangingConfigurations: Boolean) =
                        stub.windowDetached(isChangingConfigurations)

                    override fun openOverlay(flags: Int) = stub.openOverlay(flags)
                    override fun closeOverlay(flags: Int) = stub.closeOverlay(flags)
                    override fun onResume() = stub.onResume()
                    override fun onPause() = stub.onPause()
                    override fun setActivityState(flags: Int) = stub.setActivityState(flags)
                    override fun hasOverlayContent(): Boolean = stub.hasOverlayContent()
                }
            }
        }

        private fun resetConnectionState(note: String? = null) {
            cancelScheduledFailover()
            cancelLegacyAttachRetry()
            overlayProxy = null
            isConnecting = false
            isServiceConnected = false
            isBridgeApkBound = false
            isDirectGoogleOverlayBound = false
            isOverlayAvailable = false
            isWindowAttached = false
            negotiatedDescriptor = null
            lastKnownStatus = 0
            realStatusCallbackCount = 0
            scrollCallbackCount = 0
            lastHasOverlayContent = false
            pendingOpenOverlay = false
            if (note != null) {
                diagnosticNote = note
            }
        }

        private fun observeDecorView(activity: Activity?) {
            observedDecorView?.removeOnAttachStateChangeListener(decorAttachListener)
            observedDecorView = null
            val decor = activity?.window?.decorView ?: return
            decor.addOnAttachStateChangeListener(decorAttachListener)
            observedDecorView = decor
        }

        fun updateScrollListener(onOverlayScroll: ((Float) -> Unit)?) {
            scrollListener = onOverlayScroll
        }

        /**
         * Updates the opaque theme-matched background color hints sent to Google Discover's
         * WINDOW_OVERLAY and re-attaches in-place when the launcher theme changes.
         */
        fun updateThemeHints(
            isDarkTheme: Boolean,
            backgroundColorHint: Int,
            secondaryBackgroundColorHint: Int,
            activity: Activity?
        ) {
            val opaqueMask = 0xFF000000.toInt()
            val opaqueBg = backgroundColorHint or opaqueMask
            val opaqueSecondary = secondaryBackgroundColorHint or opaqueMask
            val changed = preferredIsDarkTheme != isDarkTheme ||
                preferredBackgroundColorHint != opaqueBg ||
                preferredSecondaryBackgroundColorHint != opaqueSecondary
            preferredIsDarkTheme = isDarkTheme
            preferredBackgroundColorHint = opaqueBg
            preferredSecondaryBackgroundColorHint = opaqueSecondary
            if (changed && isServiceConnected && isWindowAttached && desiredClientOptions != 0) {
                val targetActivity = activity ?: attachedActivity
                if (targetActivity != null) {
                    attachWindow(targetActivity, forceReattach = true)
                }
            }
        }

        /**
         * Official LauncherClient toggle mechanism: updates `client_options` in-place
         * (`CLIENT_OPTIONS_FULL_DISCOVER` when enabled, `0` when disabled) without tearing down
         * Google App's `DrawerOverlayService` Binder session on the active Activity.
         */
        fun setFeedEnabled(enabled: Boolean, activity: Activity?): Boolean {
            desiredClientOptions = if (enabled) CLIENT_OPTIONS_FULL_DISCOVER else 0
            if (!enabled) {
                cancelLegacyAttachRetry()
                cancelAutoReconnect()
                closeOverlay(flags = 0)
                isOverlayAvailable = false
                diagnosticNote = "Google Discover feed disabled"
            } else {
                autoReconnectAttempts = 0
                if ((lastKnownStatus and 1) != 0 || lastHasOverlayContent) {
                    isOverlayAvailable = true
                    diagnosticNote = "Google App overlay active (status=$lastKnownStatus)"
                }
            }
            val targetActivity = activity ?: attachedActivity
            if (!isServiceConnected || targetActivity == null) {
                runOnMainThread { statusListener?.invoke(isServiceConnected, isOverlayAvailable) }
                return false
            }
            return attachWindow(targetActivity, forceReattach = true)
        }

        fun bind(
            context: Context,
            activity: Activity?,
            preference: FeedConnectionPreference = FeedConnectionPreference.AUTO,
            onOverlayScroll: ((Float) -> Unit)? = null,
            onStatusChanged: (connected: Boolean, overlayAvailable: Boolean) -> Unit
        ): Boolean = bindInternal(
            context = context,
            activity = activity,
            preference = preference,
            onOverlayScroll = onOverlayScroll,
            onStatusChanged = onStatusChanged,
            resetReconnectBudget = true
        )

        private fun bindInternal(
            context: Context,
            activity: Activity?,
            preference: FeedConnectionPreference = FeedConnectionPreference.AUTO,
            onOverlayScroll: ((Float) -> Unit)? = null,
            onStatusChanged: (connected: Boolean, overlayAvailable: Boolean) -> Unit,
            resetReconnectBudget: Boolean
        ): Boolean {
            unbind(context, isChangingConfigurations = false)
            if (resetReconnectBudget) {
                autoReconnectAttempts = 0
            }

            if (activity != null && (activity.isFinishing || activity.isDestroyed)) {
                isConnecting = false
                return false
            }

            val generation = ++sessionGeneration
            activePreference = preference
            desiredClientOptions = CLIENT_OPTIONS_FULL_DISCOVER
            attachedActivity = activity
            observeDecorView(activity)
            scrollListener = onOverlayScroll
            statusListener = onStatusChanged

            val appContext = context.applicationContext
            val launcherDebuggable = isPackageDebuggable(appContext, appContext.packageName)
            val bridgeInstalled = isPackageInstalled(appContext, BRIDGE_PACKAGE)
            val googleInstalled = isPackageInstalled(appContext, GOOGLE_APP_PACKAGE)

            val candidateOrder: List<String> = when (preference) {
                FeedConnectionPreference.DIRECT_GOOGLE ->
                    listOfNotNull(GOOGLE_APP_PACKAGE.takeIf { googleInstalled })
                FeedConnectionPreference.COMPANION_BRIDGE ->
                    listOfNotNull(BRIDGE_PACKAGE.takeIf { bridgeInstalled })
                FeedConnectionPreference.AUTO -> buildList {
                    // Always prioritize companion bridge APK when installed to relay through
                    // the debuggable bridge to Google App's WINDOW_OVERLAY.
                    if (bridgeInstalled) {
                        add(BRIDGE_PACKAGE)
                    }
                    if (googleInstalled) {
                        add(GOOGLE_APP_PACKAGE)
                    }
                }
            }

            if (candidateOrder.isEmpty()) {
                isConnecting = false
                diagnosticNote = if (!googleInstalled) {
                    "Google App not installed"
                } else {
                    "Companion Bridge APK not installed"
                }
                runOnMainThread { onStatusChanged(false, false) }
                return false
            }

            isConnecting = true
            for ((index, targetPkg) in candidateOrder.withIndex()) {
                if (bindToTarget(generation, appContext, activity, targetPkg)) {
                    val fallbackPkg = candidateOrder.getOrNull(index + 1)
                    val canFailoverToFallback = fallbackPkg != null && (
                        fallbackPkg != GOOGLE_APP_PACKAGE || launcherDebuggable
                        )
                    if (preference == FeedConnectionPreference.AUTO && canFailoverToFallback) {
                        scheduleAutoFailover(generation, appContext, activity, fallbackPkg!!)
                    } else {
                        scheduleConnectTimeoutClear(generation)
                    }
                    return true
                }
            }

            isConnecting = false
            runOnMainThread { onStatusChanged(false, false) }
            return false
        }

        private fun scheduleConnectTimeoutClear(generation: Int) {
            cancelScheduledFailover()
            val runnable = Runnable {
                if (generation != sessionGeneration) return@Runnable
                if (!isOverlayAvailable) {
                    isConnecting = false
                    statusListener?.invoke(isServiceConnected, false)
                }
            }
            failoverRunnable = runnable
            mainHandler.postDelayed(runnable, AUTO_FAILOVER_TIMEOUT_MS)
        }

        private fun scheduleAutoFailover(
            generation: Int,
            appContext: Context,
            activity: Activity?,
            fallbackPkg: String
        ) {
            cancelScheduledFailover()
            val runnable = Runnable {
                if (generation != sessionGeneration) return@Runnable
                if (!isOverlayAvailable &&
                    !lastHasOverlayContent &&
                    attachedActivity === activity &&
                    desiredClientOptions != 0 &&
                    activity?.isFinishing != true &&
                    activity?.isDestroyed != true
                ) {
                    Log.i(
                        TAG,
                        "Primary target $activeTargetPackage did not activate overlay; failing over to $fallbackPkg"
                    )
                    val savedScroll = scrollListener
                    val savedStatus = statusListener
                    val targetPref = if (fallbackPkg == BRIDGE_PACKAGE) {
                        FeedConnectionPreference.COMPANION_BRIDGE
                    } else {
                        FeedConnectionPreference.DIRECT_GOOGLE
                    }
                    bind(
                        context = appContext,
                        activity = activity,
                        preference = targetPref,
                        onOverlayScroll = savedScroll,
                        onStatusChanged = { c, a -> savedStatus?.invoke(c, a) }
                    )
                }
            }
            failoverRunnable = runnable
            mainHandler.postDelayed(runnable, AUTO_FAILOVER_TIMEOUT_MS)
        }

        private fun bindToTarget(
            generation: Int,
            appContext: Context,
            activity: Activity?,
            targetPkg: String
        ): Boolean {
            val apiVer = resolveOverlayApiVersion(appContext, targetPkg)
            activeServerApiVersion = apiVer
            // Respect the installed Google App's declared service.api.version (for example,
            // factory versions after uninstalling updates may declare v=7 or v=8 rather than v=9).
            val protocolVer = apiVer.coerceAtLeast(FALLBACK_SERVER_API_VERSION)
            val clientVer = maxOf(CLIENT_PROTOCOL_VERSION, protocolVer)

            // Try implicit package+action+data bind first (official LauncherClient pattern),
            // falling back to explicit ComponentName only if needed.
            val primaryImplicit = buildOverlayIntent(
                context = appContext,
                targetPackage = targetPkg,
                protocolVersion = protocolVer,
                clientVersion = clientVer,
                includeExplicitComponent = false
            )
            if (tryDualBind(generation, appContext, activity, targetPkg, primaryImplicit)) return true

            val primaryExplicit = buildOverlayIntent(
                context = appContext,
                targetPackage = targetPkg,
                protocolVersion = protocolVer,
                clientVersion = clientVer,
                includeExplicitComponent = true
            )
            if (tryDualBind(generation, appContext, activity, targetPkg, primaryExplicit)) return true

            val legacyIntent = buildOverlayIntent(
                context = appContext,
                targetPackage = targetPkg,
                protocolVersion = FALLBACK_SERVER_API_VERSION,
                clientVersion = FALLBACK_CLIENT_PROTOCOL_VERSION,
                includeExplicitComponent = false
            )
            if (tryDualBind(generation, appContext, activity, targetPkg, legacyIntent)) return true

            if (targetPkg == BRIDGE_PACKAGE) {
                val explicitIntent = Intent(ACTION_BIND_BRIDGE).apply {
                    setPackage(BRIDGE_PACKAGE)
                }
                if (tryDualBind(generation, appContext, activity, BRIDGE_PACKAGE, explicitIntent)) {
                    return true
                }
            }
            return false
        }

        private fun tryDualBind(
            generation: Int,
            appContext: Context,
            activity: Activity?,
            targetPkg: String,
            intent: Intent
        ): Boolean {
            if (generation != sessionGeneration) return false
            if (activity != null && (activity.isFinishing || activity.isDestroyed)) {
                activeTargetPackage = null
                return false
            }
            unbindActiveConnections(appContext)
            activeTargetPackage = targetPkg
            val activityHost: Context = activity ?: appContext
            val activityConn = createPrimaryActivityConnection(generation, activityHost, targetPkg)
            val allowActivityStartsFlag =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    Context.BIND_ALLOW_ACTIVITY_STARTS
                } else {
                    0
                }

            // 1. Activity-scoped bind (BIND_AUTO_CREATE | BIND_ADJUST_WITH_ACTIVITY | BIND_ALLOW_ACTIVITY_STARTS)
            val activityFlags = (if (activity != null) {
                Context.BIND_AUTO_CREATE or Context.BIND_ADJUST_WITH_ACTIVITY
            } else {
                Context.BIND_AUTO_CREATE or Context.BIND_IMPORTANT
            }) or allowActivityStartsFlag
            val activityBound = runCatching {
                activityHost.bindService(intent, activityConn, activityFlags)
            }.getOrElse { err ->
                diagnosticNote = "Bind to $targetPkg failed: ${err.message}"
                Log.w(TAG, diagnosticNote!!)
                false
            }
            if (activityBound) {
                boundActivityContext = activityHost
                activeActivityConnection = activityConn
            } else {
                // Context.bindService() registers the ServiceConnection in LoadedApk even when
                // it returns false; immediately unbind so the Activity never leaks it.
                runCatching { activityHost.unbindService(activityConn) }
            }

            // 2. Keep-alive Application-scoped bind (BIND_AUTO_CREATE | BIND_IMPORTANT | BIND_ALLOW_ACTIVITY_STARTS)
            val appFlags = Context.BIND_AUTO_CREATE or Context.BIND_IMPORTANT or allowActivityStartsFlag
            val appConn = createAppKeepAliveConnection(
                generation = generation,
                appContext = appContext,
                hasActivityConnection = activityBound
            )
            val appBound = runCatching {
                appContext.bindService(intent, appConn, appFlags)
            }.getOrElse { err ->
                if (!activityBound) {
                    diagnosticNote = "App bind to $targetPkg failed: ${err.message}"
                    Log.w(TAG, diagnosticNote!!)
                }
                false
            }
            if (appBound) {
                boundAppContext = appContext
                activeAppConnection = appConn
            } else {
                runCatching { appContext.unbindService(appConn) }
            }

            if (activityBound) {
                diagnosticNote = "Connecting to $targetPkg (v=${activeServerApiVersion})..."
                return true
            }

            if (appBound) {
                diagnosticNote = "Connecting to $targetPkg (app keep-alive)..."
                return true
            }

            activeTargetPackage = null
            return false
        }

        /**
         * Resolves the Activity's IApplicationToken required by Google App's DrawerOverlayService
         * (`window.attributes.token`, falling back to `decorView.applicationWindowToken`).
         * Never substitutes `decorView.windowToken` (ViewRootImpl.W / IWindow), which triggers
         * WindowManager.BadTokenException inside Google App when creating the -1 overlay window.
         */
        internal fun resolveApplicationWindowToken(activity: Activity): IBinder? {
            val window = activity.window ?: return null
            return window.attributes?.token ?: window.decorView.applicationWindowToken
        }

        fun attachWindow(activity: Activity, forceReattach: Boolean = false): Boolean {
            attachedActivity = activity
            if (observedDecorView !== activity.window?.decorView) {
                observeDecorView(activity)
            }
            if (isWindowAttached && !forceReattach) return true
            val proxy = overlayProxy ?: return false
            val window = activity.window ?: return false
            val decorView = window.decorView
            val appToken = resolveApplicationWindowToken(activity)
            if (appToken == null || !decorView.isAttachedToWindow) {
                diagnosticNote = "Waiting for Activity window attach..."
                val genAtPost = sessionGeneration
                decorView.post {
                    if (genAtPost == sessionGeneration && isServiceConnected && !isWindowAttached) {
                        attachWindow(activity, forceReattach = true)
                    }
                }
                return false
            }

            // Mirror official LauncherClient.java: pass Activity.getWindow().getAttributes()
            // verbatim so WindowManager.LayoutParams.type and IApplicationToken are preserved
            // (LayoutParams.copyFrom() intentionally omits token and type).
            val rawAttrs = window.attributes
            val usedAttrToken = rawAttrs.token != null
            val lp = if (usedAttrToken) {
                rawAttrs
            } else {
                WindowManager.LayoutParams().apply {
                    copyFrom(rawAttrs)
                    type = rawAttrs.type
                    token = appToken
                }
            }
            val config = activity.resources.configuration
            val systemIsDark = (config.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
            val isDark = preferredIsDarkTheme ?: systemIsDark
            val options = desiredClientOptions
            val bundle = buildWindowAttachBundle(
                layoutParams = lp,
                configuration = config,
                isDarkTheme = isDark,
                clientOptions = options,
                backgroundColorHint = preferredBackgroundColorHint,
                secondaryBackgroundColorHint = preferredSecondaryBackgroundColorHint
            )
            return runCatching {
                cancelLegacyAttachRetry()
                if (activeServerApiVersion < 7) {
                    proxy.windowAttached(lp, options)
                } else {
                    try {
                        proxy.windowAttached2(bundle)
                    } catch (err: Throwable) {
                        Log.w(TAG, "windowAttached2 threw; retrying legacy windowAttached", err)
                        proxy.windowAttached(lp, options)
                    }
                }
                if (options != 0) {
                    proxy.setActivityState(ACTIVITY_STATE_STARTED or ACTIVITY_STATE_RESUMED)
                    proxy.onResume()
                }
                isWindowAttached = true
                if (options != 0 && pendingOpenOverlay) {
                    val openFlags = pendingOpenFlags
                    pendingOpenOverlay = false
                    runCatching { proxy.openOverlay(openFlags) }
                }
                if (options == 0) {
                    isOverlayAvailable = false
                    isConnecting = false
                    diagnosticNote = "Google Discover feed disabled"
                    runOnMainThread { statusListener?.invoke(isServiceConnected, false) }
                } else if (!isOverlayAvailable) {
                    val hasContent = runCatching { proxy.hasOverlayContent() }.getOrDefault(false)
                    lastHasOverlayContent = hasContent
                    val serverReportsActive = (lastKnownStatus and 1) != 0
                    val isReady = hasContent || serverReportsActive
                    val telemetry = buildTelemetryTag(activity, usedAttrToken)
                    val isReleaseDirect = activeTargetPackage == GOOGLE_APP_PACKAGE &&
                        !isPackageDebuggable(activity.applicationContext, activity.packageName)

                    if (isReady && !isReleaseDirect) {
                        isOverlayAvailable = true
                        isConnecting = false
                        cancelScheduledFailover()
                        diagnosticNote = "Google App overlay active ($telemetry)"
                        runOnMainThread {
                            statusListener?.invoke(isServiceConnected, true)
                        }
                    } else if (!isReleaseDirect) {
                        diagnosticNote = "Window attached to $activeTargetPackage ($telemetry); awaiting overlay status"
                    } else {
                        diagnosticNote = "Release build cannot bind Google App directly — install/update still-feed-bridge.apk ($telemetry)"
                    }

                    // If windowAttached2 receives no genuine status callback during cold start,
                    // re-check hasOverlayContent() and replay modern windowAttached2 (never
                    // downgrading modern Google App to deprecated legacy windowAttached).
                    if (activeServerApiVersion >= 7 && !isReleaseDirect && !isOverlayAvailable) {
                        val genAtAttach = sessionGeneration
                        val quickCheck = Runnable {
                            if (genAtAttach == sessionGeneration &&
                                isServiceConnected &&
                                isWindowAttached &&
                                !isOverlayAvailable &&
                                desiredClientOptions != 0
                            ) {
                                val contentNow = runCatching { overlayProxy?.hasOverlayContent() == true }.getOrDefault(false)
                                if (contentNow) {
                                    lastHasOverlayContent = true
                                    handleOverlayStatus(1, genAtAttach)
                                }
                            }
                        }
                        mainHandler.postDelayed(quickCheck, 600L)

                        val retry = Runnable {
                            if (genAtAttach == sessionGeneration &&
                                isServiceConnected &&
                                isWindowAttached &&
                                !isOverlayAvailable &&
                                desiredClientOptions != 0
                            ) {
                                val contentNow = runCatching { overlayProxy?.hasOverlayContent() == true }.getOrDefault(false)
                                if (contentNow) {
                                    lastHasOverlayContent = true
                                    handleOverlayStatus(1, genAtAttach)
                                } else {
                                    runCatching {
                                        overlayProxy?.windowAttached2(bundle)
                                        overlayProxy?.setActivityState(
                                            ACTIVITY_STATE_STARTED or ACTIVITY_STATE_RESUMED
                                        )
                                        overlayProxy?.onResume()
                                    }
                                }
                            }
                        }
                        legacyAttachRetryRunnable = retry
                        mainHandler.postDelayed(retry, 1_800L)
                    }

                    runOnMainThread { statusListener?.invoke(isServiceConnected, isOverlayAvailable) }
                }
                true
            }.getOrElse { err ->
                diagnosticNote = "windowAttached2 failed: ${err.message}"
                Log.w(TAG, diagnosticNote!!)
                false
            }
        }

        fun onWindowDetached(isChangingConfigurations: Boolean = false) {
            if (isWindowAttached) {
                runCatching { overlayProxy?.windowDetached(isChangingConfigurations) }
                isWindowAttached = false
            }
        }

        fun startScroll() {
            if (desiredClientOptions == 0) return
            attachedActivity?.let { activity ->
                if (!isWindowAttached) {
                    attachWindow(activity, forceReattach = false)
                }
            }
            runCatching { overlayProxy?.startScroll() }
        }

        fun onScroll(progress: Float) {
            if (desiredClientOptions == 0) return
            runCatching { overlayProxy?.onScroll(progress.coerceIn(0f, 1f)) }
        }

        fun endScroll() {
            if (desiredClientOptions == 0) return
            runCatching { overlayProxy?.endScroll() }
        }

        fun openOverlay(flags: Int = 1): Boolean {
            if (desiredClientOptions == 0) return false
            val proxy = overlayProxy
            if (proxy == null) {
                pendingOpenOverlay = true
                pendingOpenFlags = flags
                return false
            }
            attachedActivity?.let { activity ->
                if (!isWindowAttached) {
                    attachWindow(activity, forceReattach = false)
                }
            }
            return runCatching {
                proxy.openOverlay(flags)
                true
            }.getOrDefault(false)
        }

        fun closeOverlay(flags: Int = 1) {
            pendingOpenOverlay = false
            runCatching { overlayProxy?.closeOverlay(flags) }
        }

        fun onStart() {
            val proxy = overlayProxy ?: return
            attachedActivity?.let { activity ->
                if (!isWindowAttached) {
                    attachWindow(activity, forceReattach = true)
                }
            }
            runCatching {
                proxy.setActivityState(ACTIVITY_STATE_STARTED)
            }
        }

        fun onResume() {
            val proxy = overlayProxy ?: return
            attachedActivity?.let { activity ->
                if (!isWindowAttached) {
                    attachWindow(activity, forceReattach = true)
                }
            }
            runCatching {
                proxy.setActivityState(ACTIVITY_STATE_STARTED or ACTIVITY_STATE_RESUMED)
                if (desiredClientOptions != 0) {
                    proxy.onResume()
                }
            }
        }

        fun onPause() {
            val proxy = overlayProxy ?: return
            runCatching {
                proxy.setActivityState(ACTIVITY_STATE_STARTED)
                proxy.onPause()
            }
        }

        fun onStop() {
            val proxy = overlayProxy ?: return
            runCatching {
                proxy.setActivityState(0)
            }
        }

        private fun unbindActiveConnections(fallbackContext: Context) {
            activeActivityConnection?.let { conn ->
                runCatching {
                    (boundActivityContext ?: fallbackContext.applicationContext).unbindService(conn)
                }
                activeActivityConnection = null
                boundActivityContext = null
            }
            activeAppConnection?.let { conn ->
                runCatching {
                    (boundAppContext ?: fallbackContext.applicationContext).unbindService(conn)
                }
                activeAppConnection = null
                boundAppContext = null
            }
        }

        fun unbind(context: Context, isChangingConfigurations: Boolean = false) {
            sessionGeneration++
            cancelScheduledFailover()
            cancelAutoReconnect()
            observedDecorView?.removeOnAttachStateChangeListener(decorAttachListener)
            observedDecorView = null
            if (isWindowAttached) {
                runCatching { overlayProxy?.windowDetached(isChangingConfigurations) }
            }
            unbindActiveConnections(context)
            activeTargetPackage = null
            attachedActivity = null
            resetConnectionState()
        }
    }
}
