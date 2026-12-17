package dev.keel.core.designsystem

import dev.keel.core.designsystem.component.initials
import kotlin.test.Test
import kotlin.test.assertEquals

class InitialsTest {
    @Test
    fun titlesAreSkipped() {
        assertEquals("ST", initials("Dr. Sam Taylor Jones"))
        assertEquals("JB", initials("Mr. John Brown Adams"))
        assertEquals("A", initials("Ana"))
    }
}
