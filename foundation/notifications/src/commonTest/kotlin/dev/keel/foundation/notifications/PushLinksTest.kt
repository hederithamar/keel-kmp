package dev.keel.foundation.notifications

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PushLinksTest {
    @Test
    fun opensTheDestinationsTheServerSends() {
        listOf("notices/abc", "branch/suc-1", "screen/welcome", "roles").forEach { assertTrue(PushLinks.allowed(it), it) }
    }

    @Test
    fun everythingElseOpensNothing() {
        listOf(
            "share/quote?t=hello", "notices/abc/../x", "roles/extra", "", "profile", "https://x.test", "notices/",
        ).forEach { assertFalse(PushLinks.allowed(it), it) }
    }

    @Test
    fun theProjectAddsItsOwnDestinations() {
        assertFalse(PushLinks.allowed("appointments/c1_2026-12-12"))
        PushLinks.allow(Regex("^appointments/[A-Za-z0-9_-]{1,128}$"))
        assertTrue(PushLinks.allowed("appointments/c1_2026-12-12"))
        assertFalse(PushLinks.allowed("appointments/c1/delete"))
    }
}
