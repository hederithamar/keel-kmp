package dev.keel.foundation.content

import dev.keel.foundation.domain.SectionLocks
import dev.keel.foundation.model.SectionLock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The sections that hide on their own because the gate does not hand their content to this person. */
class ClosedContentTest {
    private val sections = setOf(GatedSection("screen/gifts") { "Gifts" }, GatedSection("guides") { "Guides" })
    private val locks = SectionLocks()

    private fun grant(vararg keys: String) = locks.setClosed(closedSections(sections, keys.toSet()))

    @Test
    fun whatIsNotGrantedIsHiddenAndComesBackOnItsOwn() {
        grant("guides")
        assertTrue(locks.isHidden("screen/gifts"))
        assertFalse(locks.isHidden("guides"))
        grant("guides", "screen~gifts")
        assertFalse(locks.isHidden("screen/gifts"))
    }

    @Test
    fun withoutAnAnswerNothingIsHidden() {
        locks.setClosed(closedSections(sections, null))
        assertNull(locks.lockFor("guides"))
    }

    @Test
    fun aLockSetByWhoeverOperatesTheAppIsStillSeen() {
        locks.setFromApp(mapOf("guides" to SectionLock("guides", "Guides", "Back soon.")))
        grant()
        assertFalse(locks.isHidden("guides"))
        assertEquals("Back soon.", locks.lockFor("guides")?.message)
    }
}
