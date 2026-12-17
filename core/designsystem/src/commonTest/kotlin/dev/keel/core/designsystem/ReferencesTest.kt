package dev.keel.core.designsystem

import dev.keel.core.designsystem.component.splitReferences
import kotlin.test.Test
import kotlin.test.assertEquals

class ReferencesTest {

    @Test
    fun eachSemicolonIsAReference() {
        assertEquals(
            listOf("¹ Guide, p. 12", "² Manual, ch. 3", "Appendix 4"),
            splitReferences("¹ Guide, p. 12; ² Manual, ch. 3; Appendix 4"),
        )
    }

    @Test
    fun spacesAndEmptyEntriesDoNotCount() {
        assertEquals(listOf("Guide (2nd ed.)", "Manual"), splitReferences("  Guide (2nd ed.) ;; Manual; "))
    }
}
