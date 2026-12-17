package dev.keel.foundation.testing

import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * A clock that only advances when the test says so: to test what depends on the time (expirations, "how long ago
 * it was refreshed", the day change) without waiting or depending on when the test runs.
 *
 * ```
 * val clock = TestClock()
 * val cache = Cache(now = clock::now)
 * clock.advance(2.hours)
 * ```
 */
class TestClock(var instant: Instant = Instant.parse("2026-12-07T18:00:00Z")) : Clock {
    override fun now(): Instant = instant

    /** Moves the clock forward [by] (or back, if negative) and returns the new time. */
    fun advance(by: Duration): Instant {
        instant += by
        return instant
    }
}
