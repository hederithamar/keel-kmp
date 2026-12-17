package dev.keel.foundation.designsystem

import dev.keel.foundation.designsystem.component.BrandMarkShapes
import dev.keel.foundation.designsystem.component.KeelMark
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KeelMarkTest {
    @Test
    fun theLogoHasShapesWithValidAlpha() {
        assertTrue(BrandMarkShapes.all.isNotEmpty())
        BrandMarkShapes.all.forEach { assertTrue(it.alpha > 0f && it.alpha <= 1f && it.path.startsWith("M", ignoreCase = true)) }
    }

    @Test
    fun theLightLitsTheShapeItPassesOverAndLeavesFarOnesAtTheirTone() {
        // At phase 0 the light is over the first shape: solid. The opposite one (2 of 4) stays at its tone.
        assertEquals(1f, KeelMark.litAlpha(base = 0.45f, index = 0, count = 4, phase = 0f))
        assertEquals(0.45f, KeelMark.litAlpha(base = 0.45f, index = 2, count = 4, phase = 0f))
        // It wraps around: just before ending, the first one is already lighting up again.
        assertTrue(KeelMark.litAlpha(base = 0.45f, index = 0, count = 4, phase = 0.95f) > 0.45f)
    }

    @Test
    fun aSolidShapeDoesNotChangeAndNeverExceedsOne() {
        for (step in 0..20) {
            val phase = step / 20f
            assertEquals(1f, KeelMark.litAlpha(base = 1f, index = 1, count = 4, phase = phase))
            assertTrue(KeelMark.litAlpha(base = 0.45f, index = 3, count = 4, phase = phase) in 0.45f..1f)
        }
    }
}
