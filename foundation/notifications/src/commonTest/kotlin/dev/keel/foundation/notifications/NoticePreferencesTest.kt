package dev.keel.foundation.notifications

import dev.keel.foundation.common.Texts
import dev.keel.foundation.model.BranchRef
import dev.keel.foundation.model.NoticePreference
import dev.keel.foundation.model.Preferences
import dev.keel.foundation.model.UserProfile
import kotlin.test.Test
import kotlin.test.assertEquals

class NoticePreferencesTest {
    private val profile = UserProfile(
        uid = "u",
        name = "Ana",
        email = "a@b.c",
        branch = BranchRef("suc-7", "Downtown", "org-12"),
        groups = listOf("morning"),
    )

    private fun with(notices: NoticePreference) = profile.copy(preferences = Preferences(notices = notices))

    @Test
    fun `by default it receives everything`() {
        assertEquals(setOf("general", "organization-org-12", "branch-suc-7", "group-morning"), topicsFor(profile))
        assertEquals(Texts.Notifications.Summary.all, noticesLabel(profile))
    }

    @Test
    fun `each group turned off stops being subscribed`() {
        assertEquals(setOf("branch-suc-7", "group-morning"), topicsFor(with(NoticePreference(general = false))))
        assertEquals(setOf("general", "organization-org-12", "group-morning"), topicsFor(with(NoticePreference(branch = false))))
        assertEquals(emptySet(), topicsFor(with(NoticePreference(false, false, false))))
    }

    @Test
    fun `the row says which ones it receives`() {
        assertEquals(Texts.Notifications.Summary.none, noticesLabel(with(NoticePreference(false, false, false))))
        assertEquals(Texts.Notifications.Summary.generalAndBranch, noticesLabel(with(NoticePreference(groups = false))))
    }

    @Test
    fun `without a profile only the general topic`() {
        assertEquals(setOf("general"), topicsFor(null))
    }

    @Test
    fun everyBranchTheyVisitIsATopic() {
        val profile = dev.keel.foundation.model.UserProfile(
            "u", "Ana", "a@x",
            branch = dev.keel.foundation.model.BranchRef("suc-7", "Downtown", "org-12"),
            otherBranches = listOf(dev.keel.foundation.model.BranchRef("suc-1", "North", "org-4")),
        )
        assertEquals(setOf("general", "organization-org-12", "organization-org-4", "branch-suc-7", "branch-suc-1"), topicsFor(profile))
    }
}
