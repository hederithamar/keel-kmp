package dev.keel.foundation.dashboard

import dev.keel.foundation.designsystem.model.HubNavItemModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Swiping sideways goes to the neighboring segment, in the bar's order, and at the edges it does nothing. */
class HubSwipeTest {
    private val nav = listOf(
        HubNavItemModel("inicio", "Inicio", action = "home"),
        HubNavItemModel("pedidos", "Pedidos", action = "orders"),
        HubNavItemModel("catalogo", "Catálogo", action = "screen/catalogo"),
    )

    @Test
    fun toTheLeftGoesToTheOneOnTheRight() {
        assertEquals("pedidos", neighborSegment(nav, "inicio", forward = true)?.id)
        assertEquals("catalogo", neighborSegment(nav, "pedidos", forward = true)?.id)
    }

    @Test
    fun toTheRightGoesToTheOneOnTheLeft() {
        assertEquals("pedidos", neighborSegment(nav, "catalogo", forward = false)?.id)
        assertEquals("inicio", neighborSegment(nav, "pedidos", forward = false)?.id)
    }

    @Test
    fun fromTheLastOneYourProfileFollowsAndFromProfileItGoesBackToTheLast() {
        val all = swipeSegments(nav, "tu")
        assertEquals("profile", neighborSegment(all, "catalogo", forward = true)?.action)
        assertEquals("catalogo", neighborSegment(all, "tu", forward = false)?.id)
        assertNull(neighborSegment(all, "tu", forward = true))
    }

    @Test
    fun atTheEdgesAndWithNoneSelectedItDoesNothing() {
        assertNull(neighborSegment(nav, "inicio", forward = false))
        assertNull(neighborSegment(nav, "catalogo", forward = true))
        assertNull(neighborSegment(nav, "tu", forward = true))
    }
}
