package dev.keel.app

import dev.keel.foundation.dashboard.ContentRoute
import dev.keel.foundation.model.ActionUri
import dev.keel.feature.home.api.AllRoute
import dev.keel.feature.profile.api.SavedRoute
import dev.keel.feature.profile.api.WhatsNewRoute
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ActionsTest {
    @Test
    fun eachActionOpensItsScreen() {
        assertEquals(AllRoute, routeOf(ActionUri.ALL))
        assertEquals(SavedRoute, routeOf(ActionUri.SAVED))
        assertEquals(WhatsNewRoute, routeOf(ActionUri.WHATS_NEW))
        assertEquals(ContentRoute("bienvenida"), routeOf("screen/bienvenida"))
    }

    /** What is turned off is recognized by its route: without this, the shortcut shows the lock and opens anyway. */
    @Test
    fun whatEachActionOpensCanBeTurnedOff() {
        listOf(ActionUri.ALL, ActionUri.SAVED, ActionUri.WHATS_NEW, "screen/bienvenida").forEach { action ->
            assertEquals(action, sectionActionOf(checkNotNull(routeOf(action))))
        }
    }

    @Test
    fun whatIsNotTheAppsHasNoRoute() {
        assertNull(routeOf("https://example.com"))
        assertNull(routeOf("algo-que-no-existe"))
    }
}
