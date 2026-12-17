package dev.keel.foundation.dashboard

import dev.keel.foundation.model.ActionUri
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** What the app cannot open is not drawn (AppActions): the same layout in the full app and in a segmented one. */
class AppActionsTest {

    private val catalog = """
        {"schemaVersion": 1,
         "chrome": {"type": "hub", "navSelected": "catalogo", "location": {"label": "Centro", "action": "branches"}, "nav": [
            {"id": "inicio", "title": "Inicio", "action": "home"},
            {"id": "pedidos", "title": "Pedidos", "action": "orders"},
            {"id": "catalogo", "title": "Catálogo", "action": "top", "dock": true}]},
         "sections": [
            {"type": "next_link", "id": "nuevo", "link": {"label": "Ver", "title": "Lo nuevo", "action": "catalog/nuevo"}},
            {"type": "next_link", "id": "ver-todo", "link": {"label": "Ver todo", "title": "¿Buscas algo más?", "action": "all"}}]}
    """.trimIndent()

    private fun read(actions: AppActions): ScreenLayout =
        ScreenLayoutParser.parse(catalog, hidden = { !actions.opens(it) }).layout!!.withinReach(actions)

    @Test
    fun theFullAppPaintsEverything() {
        val layout = read(AppActions())
        val hub = layout.chrome as HubChrome
        assertEquals(listOf("inicio", "pedidos", "catalogo"), hub.nav.map { it.id })
        assertEquals(listOf("nuevo", "ver-todo"), layout.sections.map { it.id })
        assertTrue(hub.searchBar)
        assertEquals("branches", hub.location?.action)
    }

    @Test
    fun aSegmentedAppHidesWhatItCannotOpen() {
        val layout = read(AppActions { it.startsWith("catalog") || it == ActionUri.PROFILE })
        val hub = layout.chrome as HubChrome
        // Only «Catálogo» (back to the top) would remain: a navigation with one destination is not drawn.
        assertTrue(hub.nav.isEmpty())
        assertEquals(listOf("nuevo"), layout.sections.map { it.id })
        assertFalse(hub.searchBar)
        // The top title opened something this app does not have: it is not drawn either.
        assertEquals(null, hub.location)
    }

    @Test
    fun goingBackToTheTopIsAlwaysOpen() = assertTrue(AppActions { false }.opens("top"))
}
