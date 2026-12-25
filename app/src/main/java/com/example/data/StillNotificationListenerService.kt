package com.example.data

import android.app.Notification
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.annotation.VisibleForTesting
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

/**
 * System NotificationListenerService that listens for incoming, updated, and removed
 * notifications and exposes an accurate, live per-package notification count map for
 * Home screen, Dock, Folder, and App Drawer badges.
 */
class StillNotificationListenerService : NotificationListenerService() {

    companion object {
        private const val MAX_BADGE_COUNT_PER_APP = 999

        private val _liveNotificationCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
        val liveNotificationCounts: StateFlow<Map<String, Int>> = _liveNotificationCounts.asStateFlow()

        private val _isListenerConnectedFlow = MutableStateFlow(false)
        val isListenerConnectedFlow: StateFlow<Boolean> = _isListenerConnectedFlow.asStateFlow()

        @Volatile
        private var activeInstance: WeakReference<StillNotificationListenerService>? = null

        @Volatile
        var isListenerConnected: Boolean = false
            private set

        @VisibleForTesting
        internal fun setLiveNotificationCountsForTest(counts: Map<String, Int>) {
            _liveNotificationCounts.value = counts.filterValues { it > 0 }
        }

        @VisibleForTesting
        internal fun setListenerConnectedForTest(connected: Boolean) {
            isListenerConnected = connected
            _isListenerConnectedFlow.value = connected
        }

        /**
         * Refreshes live notification counts if the listener is connected, or clears any
         * stale counts immediately if Notification Listener Access is not granted.
         */
        fun syncAccessState(context: Context) {
            if (!isNotificationAccessGranted(context)) {
                isListenerConnected = false
                _isListenerConnectedFlow.value = false
                _liveNotificationCounts.value = emptyMap()
                return
            }
            activeInstance?.get()?.refreshActiveNotifications()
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

        /**
         * Computes accurate per-package notification badge counts from the current active
         * notification shade snapshot:
         * - Skips this launcher's own notifications, blank packages, and ongoing / foreground
         *   service notifications.
         * - Respects RankingMap metadata (channel badge setting and suspended apps).
         * - Deduplicates Android group summaries whenever at least one child notification
         *   exists in the same (package, groupKey) group so groups are never double-counted.
         * - Honors notification.number when an app reports multiple unread items inside a
         *   single notification (defaulting to 1 otherwise).
         */
        internal fun computeBadgeCounts(
            active: Array<StatusBarNotification>?,
            rankingMap: RankingMap?,
            ownPackageName: String
        ): Map<String, Int> {
            if (active.isNullOrEmpty()) return emptyMap()
            val ranking = if (rankingMap != null) Ranking() else null
            val validEntries = ArrayList<Pair<StatusBarNotification, Boolean>>(active.size)
            val groupsWithChildren = HashSet<Pair<String, String>>()

            for (sbn in active) {
                val pkg = sbn.packageName?.takeIf { it.isNotBlank() } ?: continue
                if (pkg == ownPackageName) continue

                val notification = sbn.notification ?: continue
                val flags = notification.flags

                // Ignore persistent ongoing alerts & foreground service notifications
                if (sbn.isOngoing ||
                    (flags and Notification.FLAG_ONGOING_EVENT) != 0 ||
                    (flags and Notification.FLAG_FOREGROUND_SERVICE) != 0
                ) {
                    continue
                }

                // Respect channel badge preferences & suspended app state from RankingMap
                if (rankingMap != null && ranking != null && rankingMap.getRanking(sbn.key, ranking)) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !ranking.canShowBadge()) {
                        continue
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && ranking.isSuspended) {
                        continue
                    }
                }

                val isSummary = (flags and Notification.FLAG_GROUP_SUMMARY) != 0
                if (!isSummary) {
                    val groupKey = sbn.groupKey ?: notification.group
                    if (!groupKey.isNullOrBlank()) {
                        groupsWithChildren.add(pkg to groupKey)
                    }
                }
                validEntries.add(sbn to isSummary)
            }

            if (validEntries.isEmpty()) return emptyMap()

            val counts = mutableMapOf<String, Int>()
            for ((sbn, isSummary) in validEntries) {
                val pkg = sbn.packageName
                val notification = sbn.notification
                if (isSummary) {
                    val groupKey = sbn.groupKey ?: notification.group
                    if (!groupKey.isNullOrBlank() && (pkg to groupKey) in groupsWithChildren) {
                        continue
                    }
                }
                val itemWeight = notification.number.coerceAtLeast(1)
                val updated = ((counts[pkg] ?: 0) + itemWeight).coerceAtMost(MAX_BADGE_COUNT_PER_APP)
                counts[pkg] = updated
            }
            return counts
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        activeInstance = WeakReference(this)
        isListenerConnected = true
        _isListenerConnectedFlow.value = true
        refreshActiveNotifications(runCatching { currentRanking }.getOrNull())
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        activeInstance = null
        isListenerConnected = false
        _isListenerConnectedFlow.value = false
        _liveNotificationCounts.value = emptyMap()
    }

    override fun onDestroy() {
        if (activeInstance?.get() === this) {
            activeInstance = null
        }
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        refreshActiveNotifications(runCatching { currentRanking }.getOrNull())
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?, rankingMap: RankingMap?) {
        super.onNotificationPosted(sbn, rankingMap)
        refreshActiveNotifications(rankingMap ?: runCatching { currentRanking }.getOrNull())
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        refreshActiveNotifications(runCatching { currentRanking }.getOrNull())
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?, rankingMap: RankingMap?) {
        super.onNotificationRemoved(sbn, rankingMap)
        refreshActiveNotifications(rankingMap ?: runCatching { currentRanking }.getOrNull())
    }

    override fun onNotificationRankingUpdate(rankingMap: RankingMap?) {
        super.onNotificationRankingUpdate(rankingMap)
        refreshActiveNotifications(rankingMap ?: runCatching { currentRanking }.getOrNull())
    }

    private fun refreshActiveNotifications(rankingMap: RankingMap? = runCatching { currentRanking }.getOrNull()) {
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        _liveNotificationCounts.value = computeBadgeCounts(
            active = active,
            rankingMap = rankingMap,
            ownPackageName = packageName
        )
    }
}
