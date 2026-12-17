package dev.keel.foundation.dashboard

import dev.keel.foundation.model.SectionKeys

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** config/sections.json: what it lists is switched off with its message; with no file or a broken one, nothing is switched off. */
class SectionsConfigTest {
    @Test
    fun whatItListsIsSwitchedOffWithItsMessage() {
        val locks = parseSections(
            """{"schemaVersion":1,"sections":{"orders":{"title":"Pedidos","message":"Volvemos el lunes 6."},"screen/":{"title":"Pantallas"}}}""",
        )
        assertEquals("Volvemos el lunes 6.", locks["orders"]?.message)
        assertEquals("Pedidos", locks["orders"]?.title)
        assertEquals("", locks["screen"]?.message)
    }

    @Test
    fun withNoFileOrABrokenOneNothingIsSwitchedOff() {
        assertTrue(parseSections(null).isEmpty())
        assertTrue(parseSections("no es json").isEmpty())
    }

    @Test
    fun withHiddenItIsNotShownAndWithoutItItShowsWithALock() {
        val locks = parseSections(
            """{"schemaVersion":1,"sections":{"offers/semana":{"title":"Ofertas","hidden":true},"orders":{"title":"Pedidos"}}}""",
        )
        assertTrue(SectionKeys.isHidden("offers/semana/2026-12-01", locks))
        assertTrue(!SectionKeys.isHidden("orders", locks))
        assertEquals("Pedidos", SectionKeys.lockFor("orders", locks)?.title)
    }
}
