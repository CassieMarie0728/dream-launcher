package com.example.notifications

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class BlackoutNotificationListenerService : NotificationListenerService() {

    companion object {
        private val _liveNotificationCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
        val liveNotificationCounts: StateFlow<Map<String, Int>> = _liveNotificationCounts.asStateFlow()

        fun isNotificationAccessEnabled(context: Context): Boolean {
            return try {
                val flat = Settings.Secure.getString(
                    context.contentResolver,
                    "enabled_notification_listeners"
                ) ?: return false
                val target = ComponentName(context, BlackoutNotificationListenerService::class.java)
                val expected = target.flattenToString()
                val shortExpected = target.flattenToShortString()
                flat.split(":").any { entry ->
                    entry.equals(expected, ignoreCase = true) ||
                        entry.equals(shortExpected, ignoreCase = true)
                }
            } catch (_: Exception) {
                false
            }
        }

        fun openNotificationAccessSettings(context: Context) {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(intent)
            } catch (_: Exception) {
                try {
                    context.startActivity(
                        Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } catch (_: Exception) {
                }
            }
        }

        internal fun aggregateNotificationFlags(
            entries: List<Pair<String, Int>>,
            ownPackage: String
        ): Map<String, Int> {
            val counts = mutableMapOf<String, Int>()
            for ((pkg, flags) in entries) {
                if (pkg.isBlank() || pkg == ownPackage) continue
                val isOngoing = (flags and Notification.FLAG_ONGOING_EVENT) != 0
                val isGroupSummary = (flags and Notification.FLAG_GROUP_SUMMARY) != 0
                if (isOngoing || isGroupSummary) continue
                counts[pkg] = (counts[pkg] ?: 0) + 1
            }
            return counts
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        refreshActiveCounts()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        _liveNotificationCounts.value = emptyMap()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refreshActiveCounts()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshActiveCounts()
    }

    private fun refreshActiveCounts() {
        try {
            val active = activeNotifications ?: emptyArray()
            val pairs = active.map { sbn ->
                sbn.packageName to (sbn.notification?.flags ?: 0)
            }
            _liveNotificationCounts.value = aggregateNotificationFlags(pairs, packageName)
        } catch (_: Exception) {
        }
    }
}
