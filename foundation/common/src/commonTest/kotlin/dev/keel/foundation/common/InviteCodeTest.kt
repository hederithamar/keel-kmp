package dev.keel.foundation.common

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The code from what is typed and from what the camera reads. */
class InviteCodeTest {
    @Test
    fun whatIsTypedGetsCleaned() {
        assertEquals("K7MP4Q", InviteCode.normalize("k7m-p4q"))
        assertNull(InviteCode.normalize("K7MP40"))
    }

    @Test
    fun theQrYieldsTheLinkCodeOrTheBareCode() {
        assertEquals("K7MP4Q", InviteCode.fromScan("K7MP4Q"))
        assertEquals("K7MP4Q", InviteCode.fromScan("https://keel-app.web.app/meeting/?c=K7MP4Q"))
        assertEquals("ABC234", InviteCode.fromScan("https://keel-app.web.app/group/?c=abc234&x=1"))
        assertEquals("K7MP4Q", InviteCode.fromScan("${AppIdentity.ID}://meeting/K7MP4Q"))
        assertNull(InviteCode.fromScan("https://www.google.com/search?q=hello"))
        assertNull(InviteCode.fromScan("Just some text"))
    }

    @Test
    fun withARouteOnlyThatRoutesLinkCounts() {
        assertEquals("ABC234", InviteCode.fromScan("https://keel-app.web.app/group/?c=ABC234", route = "group"))
        assertEquals("ABC234", InviteCode.fromScan("${AppIdentity.ID}://group/ABC234", route = "group"))
        // A bare code does not say what it is for: it works for any.
        assertEquals("ABC234", InviteCode.fromScan("abc-234", route = "group"))
        // A meeting's QR is not looked up as a group, nor the other way around.
        assertNull(InviteCode.fromScan("https://keel-app.web.app/meeting/?c=K7MP4Q", route = "group"))
        assertNull(InviteCode.fromScan("${AppIdentity.ID}://meeting/K7MP4Q", route = "group"))
        assertNull(InviteCode.fromScan("https://keel-app.web.app/group/?c=ABC234", route = "meeting"))
    }

    @Test
    fun theNewCodeComesFromSecureRandomAndHasTheRightForm() {
        val codes = (1..200).map { InviteCode.new() }
        assertTrue(codes.all { InviteCode.normalize(it) == it })
        // With real randomness they almost never repeat (32^6 possible), and nextInt covers its whole range.
        assertTrue(codes.toSet().size > 195)
        assertTrue((1..2000).map { SecureRandom.nextInt(4) }.toSet() == setOf(0, 1, 2, 3))
    }
}
