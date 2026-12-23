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

    private fun groupOf(sbn: StatusBarNotification): String? =
        sbn.groupKey ?: sbn.notification.group?.let { "${sbn.packageName}|g:$it" }

    private fun isCounted(sbn: StatusBarNotification) =
        sbn.packageName != packageName &&
            (!sbn.isOngoing || sbn.notification.category == Notification.CATEGORY_ALARM)

    private fun refresh() {
        try {
            val active = activeNotifications ?: return
            val counted = active.filter { isCounted(it) }
            val groupsWithChildren = counted.filterNot { isGroupSummary(it) }
                .mapNotNull { groupOf(it) }
                .toSet()
            val byPkg = HashMap<String, Int>()
            for (n in counted) {
                if (isGroupSummary(n) && groupOf(n) in groupsWithChildren) continue
                byPkg[n.packageName] = (byPkg[n.packageName] ?: 0) + 1
            }
            NotificationStore.replaceAll(byPkg)
        } catch (_: Exception) {
        }
    }
}
