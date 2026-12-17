package dev.keel.foundation.data

import dev.keel.foundation.data.repository.forgetAccount
import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals

/** Deleting the account removes its data from the phone, not other accounts' data nor the phone's own (push topics included). */
class ForgetAccountTest {
    @Test
    fun onlyThatAccountsDataGoesAndPushTopicsStay() {
        val settings = MapSettings()
        listOf(
            "saved.ana", "hidden.ana", "reactions.ana.pending", "activity.ana.2026-12", "cache.roles.x",
            "activity.beto.2026-12", "saved.beto", "hidden.beto", "notifications.topics", "motion.preference",
        ).forEach { settings.putString(it, "x") }
        forgetAccount(settings, "ana")
        assertEquals(
            setOf("activity.beto.2026-12", "saved.beto", "hidden.beto", "notifications.topics", "motion.preference"),
            settings.keys,
        )
    }

    @Test
    fun withoutAnAccountOnlyWhatWasReadFromTheServerGoes() {
        val settings = MapSettings()
        listOf("cache.roles.x", "saved.beto", "notifications.topics").forEach { settings.putString(it, "x") }
        forgetAccount(settings, null)
        assertEquals(setOf("saved.beto", "notifications.topics"), settings.keys)
    }
}
