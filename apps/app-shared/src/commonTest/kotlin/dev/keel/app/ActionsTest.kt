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

    @Test
    fun whatIsNotTheAppsHasNoRoute() {
        assertNull(routeOf("https://example.com"))
        assertNull(routeOf("algo-que-no-existe"))
    }
}
