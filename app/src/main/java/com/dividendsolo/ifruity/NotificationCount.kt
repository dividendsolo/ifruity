package com.dividendsolo.ifruity

/** One active notification, reduced to what decides whether the notification shade lists it. */
data class SeenNotification(
    val pkg: String,
    val group: String? = null,
    val isSummary: Boolean = false,
    val isOngoing: Boolean = false,
    val isAlarm: Boolean = false,
    val isHidden: Boolean = false,
)

object NotificationCount {

    /**
     * The notifications a person would find in the shade, leaving out [ownPkg]. A folder header counts only when
     * it has no children at all: Android hides the header too when it hides the last child.
     */
    fun counted(ownPkg: String, active: List<SeenNotification>): List<SeenNotification> {
        val groupsWithChildren = active.filterNot { it.isSummary }.mapNotNull { it.group }.toSet()
        return active.filter {
            it.pkg != ownPkg && !it.isHidden && (!it.isOngoing || it.isAlarm) &&
                !(it.isSummary && it.group in groupsWithChildren)
        }
    }

    fun byPackage(counted: List<SeenNotification>): Map<String, Int> =
        counted.groupingBy { it.pkg }.eachCount()
}
