package dev.keel.foundation.dashboard

import kotlin.test.Test
import kotlin.test.assertEquals

class HeroCoverTest {
    @Test
    fun itIsCoveredWhenTheSheetReachesTheBarNotTheEdge() {
        // A 600 px cover, a 160 px bar: scrolling 440 is enough for nothing to show below the bar.
        assertEquals(0f, heroCover(scrolledPx = 0, heroPx = 600, barPx = 160))
        assertEquals(0.5f, heroCover(scrolledPx = 220, heroPx = 600, barPx = 160))
        assertEquals(1f, heroCover(scrolledPx = 440, heroPx = 600, barPx = 160))
    }

    @Test
    fun withoutAMeasuredBarItCountsUpToTheEdge() {
        assertEquals(0.5f, heroCover(scrolledPx = 300, heroPx = 600, barPx = 0))
    }

    @Test
    fun anEnormousBarDoesNotCountItAsCoveredWithoutScrolling() {
        assertEquals(0f, heroCover(scrolledPx = 0, heroPx = 300, barPx = 900))
        assertEquals(0f, heroCover(scrolledPx = 10, heroPx = 0, barPx = 100))
    }
}
