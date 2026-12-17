package dev.keel.foundation.common

import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class AttemptTest {
    @Test
    fun aFailureIsCaughtAndAValueIsKept() {
        assertEquals(7, attempt { 7 }.getOrNull())
        assertTrue(attempt { error("no network") }.isFailure)
    }

    @Test
    fun cancellationIsNotSwallowed() {
        assertFailsWith<CancellationException> { attempt { throw CancellationException("the screen closed") } }
    }
}
