package com.example.data

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.SizeF

data class SystemWidgetProviderItem(
    val providerInfo: AppWidgetProviderInfo,
    val appLabel: String,
    val widgetLabel: String,
    val minHeightDp: Int,
    val appIcon: Drawable? = null
)

class AppWidgetController(private val context: Context) {

    companion object {
        const val HOST_ID = 1042
        const val REQUEST_CODE_RECONFIGURE_WIDGET = 4108
    }

    private val appWidgetManager: AppWidgetManager? = runCatching {
        AppWidgetManager.getInstance(context)
    }.getOrNull()

    private val appWidgetHost: AppWidgetHost? = runCatching {
        AppWidgetHost(context, HOST_ID)
    }.getOrNull()

    private var isListening = false

    @Volatile
    private var pendingBindWidgetId: Int? = null

    private val invalidWidgetIds = mutableSetOf<Int>()

    fun setPendingBindWidgetId(appWidgetId: Int?) {
        pendingBindWidgetId = appWidgetId
        if (appWidgetId != null) {
            invalidWidgetIds.remove(appWidgetId)
        }
    }

    fun pruneOrphanedWidgets(activeWidgetIds: Set<Int>) {
        val host = appWidgetHost ?: return
        val protectedIds = buildSet {
            addAll(activeWidgetIds)
            pendingBindWidgetId?.let { add(it) }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val hostedIds = host.appWidgetIds
                hostedIds.forEach { id ->
                    if (id == AppWidgetManager.INVALID_APPWIDGET_ID || id <= 0 || id !in protectedIds) {
                        runCatching { host.deleteAppWidgetId(id) }
                    }
                }
            }
        }
    }

    fun startListening(activeWidgetIds: Set<Int> = emptySet(), allowPrune: Boolean = true) {
        if (allowPrune) {
            pruneOrphanedWidgets(activeWidgetIds)
        }
        val validIds = activeWidgetIds.filter { id ->
            id != AppWidgetManager.INVALID_APPWIDGET_ID && id > 0 && getProviderInfo(id) != null
        }
        // Delete any saved IDs whose provider is missing so AppWidgetHost never queries null providers
        activeWidgetIds.filterNot { it in validIds }.forEach { staleId ->
            if (staleId != pendingBindWidgetId) {
                deleteWidgetId(staleId)
            }
        }
        if (validIds.isEmpty()) {
            if (isListening) {
                stopListening()
            }
            return
        }
        if (!isListening) {
            runCatching {
                appWidgetHost?.startListening()
                isListening = true
            }
        }
    }

    fun stopListening() {
        if (isListening) {
            runCatching { appWidgetHost?.stopListening() }
            isListening = false
        }
    }

    fun getAvailableSystemWidgets(): List<SystemWidgetProviderItem> {
        val manager = appWidgetManager ?: return emptyList()
        val pm = context.packageManager
        return runCatching {
            manager.installedProviders.mapNotNull { info ->
                val pkg = info.provider.packageName
                if (pkg == context.packageName) return@mapNotNull null
                val appLabel = runCatching {
                    val appInfo = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(appInfo).toString()
                }.getOrDefault(pkg)
                val widgetLabel = info.loadLabel(pm) ?: appLabel
                val minHeight = info.minHeight.coerceIn(72, 260)
                val appIcon = runCatching { pm.getApplicationIcon(pkg) }.getOrNull()
                SystemWidgetProviderItem(
                    providerInfo = info,
                    appLabel = appLabel,
                    widgetLabel = widgetLabel,
                    minHeightDp = minHeight,
                    appIcon = appIcon
                )
            }.sortedWith(compareBy({ it.appLabel.lowercase() }, { it.widgetLabel.lowercase() }))
        }.getOrDefault(emptyList())
    }

    fun allocateWidgetId(): Int? {
        val id = runCatching { appWidgetHost?.allocateAppWidgetId() }.getOrNull() ?: return null
        val valid = id.takeIf { it != AppWidgetManager.INVALID_APPWIDGET_ID && it > 0 }
        if (valid != null) {
            invalidWidgetIds.remove(valid)
        }
        return valid
    }

    fun bindIfAllowed(appWidgetId: Int, providerInfo: AppWidgetProviderInfo): Boolean {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID || appWidgetId <= 0) return false
        val manager = appWidgetManager ?: return false
        return runCatching {
            manager.bindAppWidgetIdIfAllowed(appWidgetId, providerInfo.provider)
        }.getOrDefault(false)
    }

    fun createBindIntent(appWidgetId: Int, providerInfo: AppWidgetProviderInfo): Intent {
        return Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, providerInfo.provider)
        }
    }

    fun getProviderInfo(appWidgetId: Int): AppWidgetProviderInfo? {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID || appWidgetId <= 0) return null
        if (appWidgetId in invalidWidgetIds) return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val host = appWidgetHost
            if (host != null) {
                val hostedIds = runCatching { host.appWidgetIds }.getOrNull()
                if (hostedIds != null && appWidgetId !in hostedIds) {
                    invalidWidgetIds.add(appWidgetId)
                    return null
                }
            }
        }
        val info = runCatching { appWidgetManager?.getAppWidgetInfo(appWidgetId) }.getOrNull()
        if (info == null) {
            invalidWidgetIds.add(appWidgetId)
            if (appWidgetId != pendingBindWidgetId) {
                runCatching { appWidgetHost?.deleteAppWidgetId(appWidgetId) }
            }
        }
        return info
    }

    fun hasConfigureActivity(appWidgetId: Int?): Boolean {
        val id = appWidgetId ?: return false
        return getProviderInfo(id)?.configure != null
    }

    /**
     * Launches the widget's native configuration/settings activity supplied by the app it came from
     * (via `AppWidgetProviderInfo.configure`), falling back gracefully to the source app if the
     * widget does not expose a dedicated configuration activity.
     */
    fun launchWidgetSettings(
        activity: Activity?,
        appWidgetId: Int?,
        providerPackage: String?
    ): Boolean {
        if (appWidgetId != null && appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID && appWidgetId > 0) {
            val info = getProviderInfo(appWidgetId)
            val configureComponent = info?.configure
            if (configureComponent != null) {
                val host = appWidgetHost
                if (activity != null && host != null) {
                    val startedByHost = runCatching {
                        host.startAppWidgetConfigureActivityForResult(
                            activity,
                            appWidgetId,
                            0,
                            REQUEST_CODE_RECONFIGURE_WIDGET,
                            null
                        )
                        true
                    }.getOrDefault(false)
                    if (startedByHost) return true
                }
                val directConfig = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                    component = configureComponent
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (runCatching { context.startActivity(directConfig); true }.getOrDefault(false)) {
                    return true
                }
            }
        }

        val targetPkg = providerPackage?.takeIf { it.isNotBlank() }
            ?: appWidgetId?.let { getProviderInfo(it)?.provider?.packageName }
        if (!targetPkg.isNullOrBlank()) {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(targetPkg)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (launchIntent != null && runCatching { context.startActivity(launchIntent); true }.getOrDefault(false)) {
                return true
            }
            val appSettingsIntent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", targetPkg, null)
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(appSettingsIntent); true }.getOrDefault(false)) {
                return true
            }
        }
        return false
    }

    fun updateWidgetSize(hostView: AppWidgetHostView, widthDp: Int, heightDp: Int) {
        val safeW = widthDp.coerceAtLeast(48)
        val safeH = heightDp.coerceAtLeast(48)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                hostView.updateAppWidgetSize(
                    Bundle.EMPTY,
                    listOf(SizeF(safeW.toFloat(), safeH.toFloat()))
                )
            } else {
                @Suppress("DEPRECATION")
                hostView.updateAppWidgetSize(Bundle.EMPTY, safeW, safeH, safeW, safeH)
            }
        }
    }

    fun createHostView(appWidgetId: Int): AppWidgetHostView? {
        val info = getProviderInfo(appWidgetId) ?: return null
        return runCatching {
            appWidgetHost?.createView(context, appWidgetId, info)?.apply {
                setAppWidget(appWidgetId, info)
            }
        }.getOrNull()
    }

    fun deleteWidgetId(appWidgetId: Int) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID || appWidgetId <= 0) return
        invalidWidgetIds.add(appWidgetId)
        if (pendingBindWidgetId == appWidgetId) {
            pendingBindWidgetId = null
        }
        runCatching { appWidgetHost?.deleteAppWidgetId(appWidgetId) }
    }
}
