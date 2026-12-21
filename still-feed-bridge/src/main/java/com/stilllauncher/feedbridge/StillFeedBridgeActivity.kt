package com.stilllauncher.feedbridge

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.android.launcher3.ILauncherOverlay as Launcher3Overlay
import com.android.launcher3.ILauncherOverlayCallback as Launcher3OverlayCallback
import com.google.android.libraries.launcherclient.ILauncherOverlay as GoogleClientOverlay
import com.google.android.libraries.launcherclient.ILauncherOverlayCallback as GoogleClientOverlayCallback
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private data class BridgeEnvironmentCheck(
    val isDebuggable: Boolean,
    val signaturePermissionDeclared: Boolean,
    val stillLauncherInstalled: Boolean,
    val signaturesMatchStillLauncher: Boolean,
    val googleAppInstalled: Boolean,
    val googleOverlayApiVersion: Int
)

/**
 * Lightweight diagnostics screen for Still Feed Bridge.
 * Intentionally omits CATEGORY_LAUNCHER so the bridge does not add an icon to the app drawer.
 */
class StillFeedBridgeActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StillFeedBridgeTheme {
                StillFeedBridgeStatusScreen()
            }
        }
    }
}

@Composable
private fun StillFeedBridgeTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val darkTheme = isSystemInDarkTheme()
    val colorScheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> darkColorScheme(
            primary = Color(0xFF9AC2FF),
            onPrimary = Color(0xFF002D5E),
            surface = Color(0xFF101318),
            surfaceContainer = Color(0xFF1A1F27),
            onSurface = Color(0xFFE6EBF3)
        )
        else -> lightColorScheme(
            primary = Color(0xFF1F5DA8),
            onPrimary = Color.White,
            surface = Color(0xFFF6F8FC),
            surfaceContainer = Color(0xFFFFFFFF),
            onSurface = Color(0xFF161B22)
        )
    }
    MaterialTheme(colorScheme = colorScheme, content = content)
}

@Composable
private fun StillFeedBridgeStatusScreen() {
    val context = LocalContext.current
    val telemetry by StillFeedBridgeTelemetry.state.collectAsStateWithLifecycle()
    var envCheck by remember { mutableStateOf(inspectBridgeEnvironment(context)) }
    var probeResult by remember { mutableStateOf<String?>(null) }

    var activeProbeConn by remember { mutableStateOf<ServiceConnection?>(null) }
    var activeProbeDetach by remember { mutableStateOf<(() -> Unit)?>(null) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    fun tearDownProbe() {
        activeProbeDetach?.invoke()
        activeProbeDetach = null
        activeProbeConn?.let { conn ->
            runCatching { context.unbindService(conn) }
        }
        activeProbeConn = null
    }

    DisposableEffect(context) {
        onDispose { tearDownProbe() }
    }

    fun runRelayProbe() {
        envCheck = inspectBridgeEnvironment(context)
        tearDownProbe()
        probeResult = null

        val hostActivity = findHostActivity(context)
        val protocolVer = envCheck.googleOverlayApiVersion.coerceAtLeast(9)
        val clientVer = maxOf(StillFeedBridgeService.CLIENT_PROTOCOL_VERSION, protocolVer)
        val implicitIntent = StillFeedBridgeService.buildUpstreamOverlayIntent(
            context = context,
            serverApiVersion = protocolVer,
            clientVersion = clientVer,
            includeExplicitComponent = false
        )
        val explicitIntent = StillFeedBridgeService.buildUpstreamOverlayIntent(
            context = context,
            serverApiVersion = protocolVer,
            clientVersion = clientVer,
            includeExplicitComponent = true
        )
        val conn = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                if (service == null) return
                val descriptor = runCatching { service.interfaceDescriptor }.getOrNull()
                val lp = hostActivity?.window?.let { win ->
                    val raw = win.attributes
                    val token = raw?.token ?: win.decorView.applicationWindowToken
                    if (token != null) {
                        if (raw.token != null) raw else WindowManager.LayoutParams().apply {
                            copyFrom(raw)
                            type = raw.type
                            this.token = token
                        }
                    } else null
                }

                if (lp == null) {
                    mainHandler.post {
                        probeResult = "Bound (${descriptor ?: "AIDL"}) · Activity window token not ready"
                    }
                    return
                }

                val config = context.resources.configuration
                val isDark = (config.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                    Configuration.UI_MODE_NIGHT_YES
                val attachBundle = Bundle().apply {
                    putParcelable("layout_params", lp)
                    putParcelable("configuration", config)
                    putInt("client_options", 7)
                    putBoolean("is_background_dark", isDark)
                }

                val onStatus: (Int) -> Unit = { status ->
                    mainHandler.post {
                        val ready = (status and 1) != 0
                        StillFeedBridgeTelemetry.update {
                            it.copy(
                                upstreamConnected = true,
                                overlayAvailable = ready,
                                lastOverlayStatus = status,
                                realStatusCallbacks = it.realStatusCallbacks + 1
                            )
                        }
                        probeResult = if (ready) {
                            "Live Attach OK! Google App status=$status (${descriptor ?: "AIDL"})"
                        } else {
                            "Attached · Google App status=$status (Discover may be disabled in Google App settings)"
                        }
                    }
                }

                runCatching {
                    StillFeedBridgeTelemetry.update {
                        it.copy(
                            upstreamConnected = true,
                            negotiatedDescriptor = descriptor ?: "AIDL"
                        )
                    }
                    if (descriptor == StillFeedBridgeService.DESCRIPTOR_LAUNCHER3) {
                        val proxy = Launcher3Overlay.Stub.asInterface(service)
                        val cb = object : Launcher3OverlayCallback.Stub() {
                            override fun overlayScrollChanged(progress: Float) = Unit
                            override fun overlayStatusChanged(status: Int) = onStatus(status)
                        }
                        activeProbeDetach = { runCatching { proxy.windowDetached(false) } }
                        proxy.windowAttached2(attachBundle, cb)
                        proxy.setActivityState(3)
                        proxy.onResume()
                        val hasContent = runCatching { proxy.hasOverlayContent() }.getOrDefault(false)
                        val isReady = hasContent || (telemetry.lastOverlayStatus and 1) != 0
                        StillFeedBridgeTelemetry.update {
                            it.copy(
                                upstreamConnected = true,
                                upstreamHasContent = hasContent,
                                overlayAvailable = isReady,
                                attachCallsForwarded = it.attachCallsForwarded + 1
                            )
                        }
                        mainHandler.post {
                            if (probeResult == null) {
                                probeResult = if (hasContent) {
                                    "Live Relay OK! ($descriptor, hasContent=true)"
                                } else {
                                    "Attached ($descriptor, hasContent=false) · Awaiting Google status callback..."
                                }
                            }
                        }
                    } else {
                        val proxy = GoogleClientOverlay.Stub.asInterface(service)
                        val cb = object : GoogleClientOverlayCallback.Stub() {
                            override fun overlayScrollChanged(progress: Float) = Unit
                            override fun overlayStatusChanged(status: Int) = onStatus(status)
                        }
                        activeProbeDetach = { runCatching { proxy.windowDetached(false) } }
                        proxy.windowAttached2(attachBundle, cb)
                        proxy.setActivityState(3)
                        proxy.onResume()
                        val hasContent = runCatching { proxy.hasOverlayContent() }.getOrDefault(false)
                        val isReady = hasContent || (telemetry.lastOverlayStatus and 1) != 0
                        StillFeedBridgeTelemetry.update {
                            it.copy(
                                upstreamConnected = true,
                                upstreamHasContent = hasContent,
                                overlayAvailable = isReady,
                                attachCallsForwarded = it.attachCallsForwarded + 1
                            )
                        }
                        mainHandler.post {
                            if (probeResult == null) {
                                probeResult = if (hasContent) {
                                    "Live Relay OK! (${descriptor ?: "GoogleClient"}, hasContent=true)"
                                } else {
                                    "Attached (${descriptor ?: "GoogleClient"}, hasContent=false) · Awaiting Google status callback..."
                                }
                            }
                        }
                    }
                }.onFailure { err ->
                    mainHandler.post {
                        probeResult = "Attach failed: ${err.message}"
                    }
                }
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                mainHandler.post {
                    probeResult = "Google App disconnected"
                }
            }
        }
        val bindCtx: Context = hostActivity ?: context
        val allowActivityStartsFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            Context.BIND_ALLOW_ACTIVITY_STARTS
        } else {
            0
        }
        val bindFlags = (if (hostActivity != null) {
            Context.BIND_AUTO_CREATE or Context.BIND_ADJUST_WITH_ACTIVITY
        } else {
            Context.BIND_AUTO_CREATE or Context.BIND_IMPORTANT
        }) or allowActivityStartsFlag
        val bound = runCatching {
            val ok = bindCtx.bindService(implicitIntent, conn, bindFlags)
            if (ok) {
                true
            } else {
                runCatching { bindCtx.unbindService(conn) }
                bindCtx.bindService(explicitIntent, conn, bindFlags)
            }
        }.getOrElse { err ->
            probeResult = "Bind failed: ${err.message}"
            false
        }
        if (bound) {
            activeProbeConn = conn
            if (probeResult == null) {
                probeResult = "Waiting for Google App handshake (v=$protocolVer)..."
            }
        } else if (probeResult == null) {
            probeResult = if (envCheck.googleAppInstalled) {
                "Google App declined WINDOW_OVERLAY bind"
            } else {
                "Google App is not installed"
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.surface
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 24.dp)
                    .testTag("bridge_status_root"),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Hub,
                                contentDescription = stringResource(R.string.cd_bridge_mark),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.bridge_header_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Live status banner
                val headlineStatus = when {
                    telemetry.overlayAvailable -> stringResource(R.string.bridge_status_live)
                    envCheck.googleAppInstalled -> stringResource(R.string.bridge_status_ready)
                    else -> stringResource(R.string.bridge_status_no_google)
                }
                val isHealthy = envCheck.isDebuggable &&
                    envCheck.signaturePermissionDeclared &&
                    envCheck.googleAppInstalled

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = if (telemetry.overlayAvailable) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bridge_status_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (isHealthy) {
                                    Icons.Rounded.VerifiedUser
                                } else {
                                    Icons.Rounded.ErrorOutline
                                },
                                contentDescription = null,
                                tint = if (telemetry.overlayAvailable) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else if (isHealthy) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.error
                                }
                            )
                            Text(
                                text = headlineStatus,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (telemetry.overlayAvailable) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                        val detailLine = probeResult
                            ?: telemetry.lastError
                            ?: telemetry.negotiatedDescriptor?.let { desc ->
                                "AIDL: $desc · Forwarded calls: ${telemetry.forwardedCalls}"
                            }
                            ?: "Package: ${context.packageName} · API v${envCheck.googleOverlayApiVersion}"
                        Text(
                            text = detailLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (telemetry.overlayAvailable) {
                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }

                // Diagnostic checklist card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bridge_checklist_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        DiagnosticRow(
                            label = stringResource(R.string.bridge_check_debuggable),
                            value = if (envCheck.isDebuggable) "Enabled (Required by Google App)" else "Disabled",
                            ok = envCheck.isDebuggable,
                            tag = "check_debuggable"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        DiagnosticRow(
                            label = stringResource(R.string.bridge_check_signature),
                            value = if (envCheck.signaturePermissionDeclared) "BIND_FEED_BRIDGE (signature)" else "Missing",
                            ok = envCheck.signaturePermissionDeclared,
                            tag = "check_signature"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        DiagnosticRow(
                            label = stringResource(R.string.bridge_check_launcher),
                            value = when {
                                envCheck.stillLauncherInstalled && envCheck.signaturesMatchStillLauncher ->
                                    "Installed · Matching Keystore"
                                envCheck.stillLauncherInstalled ->
                                    "Installed · Signature Mismatch"
                                else -> "Not Installed"
                            },
                            ok = envCheck.stillLauncherInstalled && envCheck.signaturesMatchStillLauncher,
                            tag = "check_launcher"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        DiagnosticRow(
                            label = stringResource(R.string.bridge_check_google),
                            value = if (envCheck.googleAppInstalled) {
                                "Installed · Overlay API v${envCheck.googleOverlayApiVersion}"
                            } else {
                                "Not Installed"
                            },
                            ok = envCheck.googleAppInstalled,
                            tag = "check_google"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        DiagnosticRow(
                            label = stringResource(R.string.bridge_check_upstream),
                            value = when {
                                telemetry.overlayAvailable ->
                                    "Live Overlay (status=${telemetry.lastOverlayStatus}, cb=${telemetry.realStatusCallbacks}, scroll=${telemetry.scrollCallbacks}) · ${telemetry.forwardedCalls} calls"
                                telemetry.upstreamConnected && telemetry.attachCallsForwarded > 0 ->
                                    "Attached (${telemetry.attachCallsForwarded}x) · status=${telemetry.lastOverlayStatus}, cb=${telemetry.realStatusCallbacks}, hc=${if (telemetry.upstreamHasContent) "Y" else "N"}"
                                telemetry.upstreamConnected && telemetry.windowTokenAttached ->
                                    "Connected · Window Token Queued"
                                telemetry.upstreamConnected ->
                                    "Connected · Waiting for Launcher Window"
                                telemetry.launcherConnected ->
                                    "Launcher Bound · Connecting to Google App"
                                else -> "Standby (Open Still Launcher)"
                            },
                            ok = telemetry.overlayAvailable || telemetry.upstreamConnected,
                            tag = "check_upstream"
                        )
                    }
                }

                // Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { runRelayProbe() },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("bridge_test_relay_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(stringResource(R.string.bridge_action_test_relay))
                    }
                    OutlinedButton(
                        onClick = { openStillLauncher(context) },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("bridge_open_still_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(stringResource(R.string.bridge_action_open_launcher))
                    }
                }

                Text(
                    text = stringResource(R.string.bridge_footer_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun DiagnosticRow(
    label: String,
    value: String,
    ok: Boolean,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
            contentDescription = if (ok) "$label ready" else "$label attention needed",
            tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(20.dp)
        )
    }
}

private fun inspectBridgeEnvironment(context: Context): BridgeEnvironmentCheck {
    val pm = context.packageManager
    val isDebuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    val permDeclared = runCatching {
        pm.getPermissionInfo(StillFeedBridgeService.PERMISSION_BIND_FEED_BRIDGE, 0) != null
    }.getOrDefault(false)
    val launcherInstalled = isPackageInstalled(pm, StillFeedBridgeService.STILL_LAUNCHER_PACKAGE)
    val signaturesMatch = if (launcherInstalled) {
        runCatching {
            @Suppress("DEPRECATION")
            pm.checkSignatures(
                context.packageName,
                StillFeedBridgeService.STILL_LAUNCHER_PACKAGE
            ) == PackageManager.SIGNATURE_MATCH
        }.getOrDefault(false)
    } else {
        false
    }
    val googleInstalled = isPackageInstalled(pm, StillFeedBridgeService.GOOGLE_APP_PACKAGE)
    val apiVersion = StillFeedBridgeService.resolveGoogleOverlayApiVersion(context)
    return BridgeEnvironmentCheck(
        isDebuggable = isDebuggable,
        signaturePermissionDeclared = permDeclared,
        stillLauncherInstalled = launcherInstalled,
        signaturesMatchStillLauncher = signaturesMatch,
        googleAppInstalled = googleInstalled,
        googleOverlayApiVersion = apiVersion
    )
}

private fun isPackageInstalled(pm: PackageManager, pkg: String): Boolean {
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(pkg, 0)
        }
        true
    }.getOrDefault(false)
}

private fun findHostActivity(context: Context): Activity? {
    var current: Context? = context
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

private fun openStillLauncher(context: Context) {
    val launchIntent = context.packageManager
        .getLaunchIntentForPackage(StillFeedBridgeService.STILL_LAUNCHER_PACKAGE)
        ?.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    if (launchIntent != null) {
        runCatching { context.startActivity(launchIntent) }
    } else {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(homeIntent) }
    }
}
