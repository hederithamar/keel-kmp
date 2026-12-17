package dev.keel.foundation.navigation

import dev.keel.foundation.domain.SectionLocks
import dev.keel.foundation.model.SectionLock
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A route of a switched-off section does not open, wherever it comes from; everything else does. */
class SectionGateTest {
    private data class Screen(val id: String)

    private val locks = SectionLocks().also { l -> SectionGate.intercept = l::intercept }

    @AfterTest
    fun reset() {
        SectionGate.intercept = { false }
        SectionGate.routeAction = { null }
    }

    @Test
    fun aLockedSectionBlocksItsRoutesAndNothingElse() {
        SectionGate.routeAction = { (it as? Screen)?.let { s -> "screen/${s.id}" } }
        locks.set(mapOf("screen/horarios" to SectionLock("screen/horarios", "Horarios", "En revisión")))
        assertTrue(SectionGate.blocks(Screen("horarios")))
        assertFalse(SectionGate.blocks(Screen("bienvenida")))
        // A route that does not belong to a section (profile, settings…) is never stopped.
        assertFalse(SectionGate.blocks("perfil"))
    }

    @Test
    fun withoutAnAppTellingWhichActionOpensARouteNothingIsBlocked() {
        locks.set(mapOf("screen" to SectionLock("screen", "Pantallas", "En revisión")))
        assertFalse(SectionGate.blocks(Screen("horarios")))
    }
}
