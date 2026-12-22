package com.dividendsolo.ifruity

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class IfruityNotificationListener : NotificationListenerService() {

    companion object {
        var instance: IfruityNotificationListener? = null
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        refresh()
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refresh()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refresh()
    }

    fun refreshNow() = refresh()

    private fun isGroupSummary(sbn: StatusBarNotification) =
        sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0

    private fun refresh() {
        try {
            val active = activeNotifications ?: return
            val byPkg = HashMap<String, Int>()
            // Android adds a hidden summary entry to each group; count it only if it stands alone.
            val groupsWithChildren = active.filterNot { isGroupSummary(it) }.map { it.groupKey }.toSet()
            for (n in active) {
                if (n.isOngoing) continue
                if (isGroupSummary(n) && n.groupKey in groupsWithChildren) continue
                val pkg = n.packageName
                if (pkg == packageName) continue
                byPkg[pkg] = (byPkg[pkg] ?: 0) + 1
            }
            NotificationStore.replaceAll(byPkg)
        } catch (_: Exception) {
        }
    }
}
