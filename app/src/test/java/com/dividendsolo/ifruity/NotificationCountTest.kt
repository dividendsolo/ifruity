package com.dividendsolo.ifruity

import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationCountTest {
    private val own = "com.dividendsolo.ifruity"
    private fun count(vararg active: SeenNotification) =
        NotificationCount.byPackage(NotificationCount.counted(own, active.toList()))

    @Test fun `counts each normal notification for its app`() {
        assertEquals(mapOf("mail" to 2, "chat" to 1),
            count(SeenNotification("mail"), SeenNotification("mail"), SeenNotification("chat")))
    }

    @Test fun `leaves out one the shade hides`() {
        assertEquals(emptyMap<String, Int>(), count(SeenNotification("music", isHidden = true)))
    }

    @Test fun `counts a folder's children and not its header`() {
        assertEquals(mapOf("mail" to 2), count(
            SeenNotification("mail", group = "g", isSummary = true),
            SeenNotification("mail", group = "g"),
            SeenNotification("mail", group = "g")))
    }

    @Test fun `counts a folder header that stands alone`() {
        assertEquals(mapOf("mail" to 1), count(SeenNotification("mail", group = "g", isSummary = true)))
    }

    @Test fun `leaves out a folder header when its only child is hidden`() {
        assertEquals(emptyMap<String, Int>(), count(
            SeenNotification("mail", group = "g", isSummary = true),
            SeenNotification("mail", group = "g", isHidden = true)))
    }

    @Test fun `leaves out ongoing ones but counts a ringing alarm`() {
        assertEquals(mapOf("clock" to 1), count(
            SeenNotification("maps", isOngoing = true),
            SeenNotification("clock", isOngoing = true, isAlarm = true)))
    }

    @Test fun `never counts its own`() {
        assertEquals(emptyMap<String, Int>(), count(SeenNotification(own)))
    }
}
