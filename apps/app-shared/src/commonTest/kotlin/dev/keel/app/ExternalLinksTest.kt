package dev.keel.app

import dev.keel.foundation.common.AppIdentity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ExternalLinksTest {
    @Test
    fun aContentScreenOpensByItsId() {
        assertEquals("screen/bienvenida", ExternalLinks.actionOf("${AppIdentity.ID}://screen/bienvenida"))
    }

    @Test
    fun whatIsNotKnownOpensNothing() {
        assertNull(ExternalLinks.actionOf("${AppIdentity.ID}://otra/cosa"))
        assertNull(ExternalLinks.actionOf("${AppIdentity.ID}://screen/../secreto"))
        assertNull(ExternalLinks.actionOf("https://example.com"))
    }
}
