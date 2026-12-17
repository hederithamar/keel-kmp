package dev.keel.foundation.notifications

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Each group goes to its Android channel and analytics names it the same on Android and iPhone. */
class NotificationGroupsTest {
    @Test
    fun noticesGoToTheNoticesChannel() {
        assertTrue(NotificationGroups.isNotice(NotificationGroups.UNREAD_NOTICES))
        assertFalse(NotificationGroups.isNotice(NotificationGroups.REMINDER))
        assertFalse(NotificationGroups.isNotice(NotificationGroups.TEST))
    }

    @Test
    fun analyticsNamesEachType() {
        assertEquals("reminder", NotificationGroups.analyticsType(NotificationGroups.REMINDER))
        assertEquals("test", NotificationGroups.analyticsType(NotificationGroups.TEST))
        assertEquals("unread", NotificationGroups.analyticsType(NotificationGroups.UNREAD_NOTICES))
        assertEquals("notice", NotificationGroups.analyticsType("/topics/branch-suc-7"))
    }
}
