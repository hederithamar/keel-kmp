package dev.keel.feature.access.impl

import dev.keel.foundation.common.Texts
import dev.keel.foundation.model.Consent
import dev.keel.foundation.model.UserProfile
import dev.keel.foundation.testing.FakeProfiles
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PrivacyNoticeTest {
    @Test
    fun onlyTheRequiredVersionAsksAgain() {
        assertTrue(PrivacyNotice.accepted(PrivacyNotice.VERSION))
        assertTrue(PrivacyNotice.accepted(PrivacyNotice.REQUIRED))
        assertFalse(PrivacyNotice.accepted(null))
        assertFalse(PrivacyNotice.accepted("2020-01-01"))
    }

    @Test
    fun theRequiredIsNeverAheadOfTheText() {
        assertTrue(PrivacyNotice.REQUIRED <= PrivacyNotice.VERSION)
        // ".2" on the same day goes after the date alone.
        assertTrue("2026-11-26.2" > "2026-11-26")
    }

    // Whoever accepted a notice before the required one sees it again, and once accepted it is not asked again.
    @Test
    fun whoAcceptedTheOldNoticeSeesItAgainUntilAcceptingTheNewOne() = runTest {
        fun profile(version: String?) = UserProfile(uid = "ana", name = "Ana", email = "ana@keel.test",
            consent = version?.let { Consent(it, acceptedAtMillis = 1, sensitive = false) })
        val profiles = FakeProfiles(profile("2020-01-01"))
        val step = PrivacyStep(profiles)
        assertFalse(step.isDone(emptySet()), "con una anterior se pide otra vez")
        profiles.profile.value = profile(PrivacyNotice.VERSION)
        assertTrue(step.isDone(emptySet()), "con la de hoy ya no")
        profiles.profile.value = profile(null)
        assertFalse(step.isDone(setOf("privacy")), "haberlo visto no basta: hay que aceptarlo")
    }

    @Test
    fun theNoticeTellsAboutTheActivityDiary() {
        assertTrue(Texts.Access.Privacy.summaryActivity in PrivacyNotice.summary)
        assertTrue(Texts.Access.Notice.data in PrivacyNotice.full)
    }
}
