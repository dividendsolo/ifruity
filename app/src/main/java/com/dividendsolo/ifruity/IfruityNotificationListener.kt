package com.dividendsolo.ifruity

import android.app.Notification
import android.app.NotificationManager
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log

class IfruityNotificationListener : NotificationListenerService() {

    companion object {
        var instance: IfruityNotificationListener? = null
        private var lastLogged = ""
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        refresh()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        forget()
    }

    override fun onDestroy() {
        forget()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refresh()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refresh()
    }

    override fun onNotificationRankingUpdate(rankingMap: RankingMap?) {
        refresh()
    }

    fun refreshNow() = refresh()

    /** Drops the count with the connection, so the card never shows an old number. */
    private fun forget() {
        if (instance === this) {
            instance = null
            NotificationStore.clear()
        }
    }

    private fun groupOf(sbn: StatusBarNotification): String? =
        sbn.groupKey ?: sbn.notification.group?.let { "${sbn.packageName}|g:$it" }

    /** Android keeps these active but leaves them out of the shade's list. */
    private fun isHidden(sbn: StatusBarNotification, ranking: Ranking?): Boolean {
        val n = sbn.notification
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            n.extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) return true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            n.flags and Notification.FLAG_BUBBLE != 0 &&
            n.bubbleMetadata?.isNotificationSuppressed == true) return true
        if (ranking == null) return false
        if (ranking.importance == NotificationManager.IMPORTANCE_NONE) return true
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            (ranking.isSuspended || ranking.suppressedVisualEffects and
                NotificationManager.Policy.SUPPRESSED_EFFECT_NOTIFICATION_LIST != 0)
    }

    private fun seen(sbn: StatusBarNotification, rankings: RankingMap?): SeenNotification {
        val ranking = Ranking().takeIf { rankings?.getRanking(sbn.key, it) == true }
        return SeenNotification(
            pkg = sbn.packageName,
            group = groupOf(sbn),
            isSummary = sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0,
            isOngoing = sbn.isOngoing,
            isAlarm = sbn.notification.category == Notification.CATEGORY_ALARM,
            isHidden = isHidden(sbn, ranking),
        )
    }

    private fun refresh() {
        try {
            val rankings = currentRanking
            val active = (activeNotifications ?: emptyArray()).map { seen(it, rankings) }
            val byPkg = NotificationCount.byPackage(NotificationCount.counted(packageName, active))
            NotificationStore.replaceAll(byPkg)
            log(byPkg.entries.sortedBy { it.key }.joinToString { "${it.key}=${it.value}" })
        } catch (e: Exception) {
            NotificationStore.clear()
            log("read failed: ${e.javaClass.simpleName}")
        }
    }

    /** Package names and counts only, once per change: `adb logcat -s iFruity` names a stray notification. */
    private fun log(line: String) {
        if (line == lastLogged) return
        lastLogged = line
        Log.i("iFruity", "Counted notifications: ${line.ifEmpty { "none" }}")
    }
}
