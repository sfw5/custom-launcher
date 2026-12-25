package com.example.data

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * System NotificationListenerService that listens for incoming and cleared notifications
 * and exposes live per-package notification counts so notification dots and count badges
 * display accurately on the Home screen and App Drawer.
 */
class StillNotificationListenerService : NotificationListenerService() {

    companion object {
        private val _liveNotificationCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
        val liveNotificationCounts: StateFlow<Map<String, Int>> = _liveNotificationCounts.asStateFlow()

        @Volatile
        var isListenerConnected: Boolean = false
            private set

        fun setTestBadgeCount(packageName: String, count: Int) {
            val updated = _liveNotificationCounts.value.toMutableMap()
            if (count <= 0) {
                updated.remove(packageName)
            } else {
                updated[packageName] = count
            }
            _liveNotificationCounts.value = updated
        }

        fun seedDemoNotificationBadges(packageNames: List<String>) {
            val updated = _liveNotificationCounts.value.toMutableMap()
            val sampleCounts = listOf(1, 3, 2, 5, 1, 4)
            packageNames.filter { it.isNotBlank() }.take(6).forEachIndexed { idx, pkg ->
                updated[pkg] = sampleCounts.getOrElse(idx) { 1 }
            }
            _liveNotificationCounts.value = updated
        }

        fun clearAllNotificationCounts() {
            _liveNotificationCounts.value = emptyMap()
        }

        fun isNotificationAccessGranted(context: Context): Boolean {
            val enabledListeners = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            val myPackage = context.packageName
            return enabledListeners.split(":").any { it.startsWith("$myPackage/") }
        }

        fun openNotificationAccessSettings(context: Context) {
            runCatching {
                val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            }
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        isListenerConnected = true
        refreshActiveNotifications()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        isListenerConnected = false
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        refreshActiveNotifications()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        refreshActiveNotifications()
    }

    private fun refreshActiveNotifications() {
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        val counts = mutableMapOf<String, Int>()
        for (sbn in active) {
            val pkg = sbn.packageName ?: continue
            if (pkg == packageName) continue
            // Count valid dismissible or alerting notifications
            if (sbn.isClearable || !sbn.isOngoing) {
                counts[pkg] = (counts[pkg] ?: 0) + 1
            }
        }
        _liveNotificationCounts.value = counts
    }
}
