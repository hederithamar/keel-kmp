package dev.keel.foundation.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ActionUriTest {

    @Test
    fun externalLinksAreRecognized() {
        assertTrue(ActionUri.isExternal("https://example.com/news/"))
        assertTrue(ActionUri.isExternal("HTTPS://wa.me/525512345678"))
        assertTrue(ActionUri.isExternal("tel:+525512345678"))
        assertTrue(ActionUri.isExternal("mailto:contact@example.com"))
        assertFalse(ActionUri.isExternal("vertical/appointments"))
        assertFalse(ActionUri.isExternal("profile"))
    }

    @Test
    fun idsComeFromTheAction() {
        assertEquals("appointments", ActionUri.verticalId("vertical/appointments"))
        assertNull(ActionUri.verticalId("https://example.com/"))
        assertEquals("welcome", ActionUri.screenId(ActionUri.screen("welcome")))
        assertNull(ActionUri.screenId("screen/"))
        assertEquals("abc", ActionUri.noticeId(ActionUri.notice("abc")))
        assertNull(ActionUri.noticeId("notices"))
        assertEquals("notices", ActionUri.experienceStep(ActionUri.experience("notices")))
    }
}
