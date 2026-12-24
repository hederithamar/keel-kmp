package dev.keel.foundation.domain

import dev.keel.foundation.model.SectionLock
import dev.keel.foundation.model.SectionKeys
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** A section turned off from the server is recognized by any action that opens it. */
class SectionLocksTest {
    private val sections = SectionLocks()

    private fun lock(key: String) = SectionLock(key, "Sección", "Volvemos pronto.")

    @Test
    fun theKeyIsTheActionWithoutItsQuery() {
        assertEquals("notices", SectionKeys.keyOf("notices"))
        assertEquals("notices/abc", SectionKeys.keyOf("notices/abc"))
        assertEquals("screen/bienvenida", SectionKeys.keyOf("screen/bienvenida"))
        assertEquals("screen/bienvenida", SectionKeys.keyOf(" screen/bienvenida?tema=horarios "))
        assertEquals("vertical/citas", SectionKeys.keyOf("vertical/citas/"))
    }

    @Test
    fun turningOffASectionTurnsOffEverythingThatOpensIt() {
        sections.set(mapOf("notices" to lock("notices"), "screen/bienvenida" to lock("screen/bienvenida")))
        assertEquals("notices", sections.lockFor("notices/abc")?.key)
        assertEquals("screen/bienvenida", sections.lockFor("screen/bienvenida")?.key)
        assertEquals("screen/bienvenida", sections.lockFor("screen/bienvenida?tema=horarios")?.key)
        assertNull(sections.lockFor("screen/horarios"))
        assertNull(sections.lockFor("profile"))
        assertNull(sections.lockFor(null))
    }

    @Test
    fun turningOffThePrefixTurnsOffAllOfItsOwn() {
        sections.set(mapOf("screen" to lock("screen")))
        assertEquals("screen", sections.lockFor("screen/bienvenida")?.key)
        assertEquals("screen", sections.lockFor("screen/horarios")?.key)
        assertNull(sections.lockFor("screens"))
    }

    @Test
    fun tappingSomethingTurnedOffDoesNotOpenAndNotifies() {
        sections.set(mapOf("notices" to lock("notices")))
        assertTrue(sections.intercept("notices"))
        assertFalse(sections.intercept("saved"))
    }

    /** An app about a single section, if it is hidden, says so with its lock instead of ending up blank. */
    @Test
    fun whatTheWholeAppIsAboutIsNotHiddenButLocked() {
        val hidden = mapOf("shop" to lock("shop").copy(hidden = true), "shop/gifts" to lock("shop/gifts").copy(hidden = true))
        sections.setFromApp(hidden)
        assertTrue(sections.isHidden("shop"))
        // Also if it is set after the locks arrived.
        sections.home = "shop"
        assertFalse(sections.isHidden("shop"))
        assertEquals("shop", sections.lockFor("shop/offers")?.key)
        assertTrue(sections.isHidden("shop/gifts"))
    }

    @Test
    fun theAppsSettingsMergeWithTheFileAndHidingWins() {
        sections.set(mapOf("notices" to lock("notices"), "saved" to SectionLock("saved", "Guardados", "", hidden = true)))
        sections.setFromApp(mapOf("saved" to SectionLock("saved", "Guardados", "Desde la app"), "search" to lock("search")))
        assertEquals("Desde la app", sections.lockFor("saved")?.message)
        assertTrue(sections.isHidden("saved"))
        assertTrue(sections.lockFor("notices") != null && sections.lockFor("search") != null)
        // Removing it from the app leaves what is in the file.
        sections.setFromApp(emptyMap())
        assertNull(sections.lockFor("search"))
        assertTrue(sections.lockFor("notices") != null)
        sections.set(emptyMap())
    }
}
