package dev.keel.foundation.content

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest

/** The urgent-fix push checks the manifest, and several in a row only once (phase 4 of the cache plan). */
class ContentSignalsTest {
    private class CountingContent : HostedContent {
        val forced = mutableListOf<Boolean>()
        override val changes: SharedFlow<Set<String>> = MutableSharedFlow()
        override fun cached(path: String): String? = null
        override suspend fun get(path: String): String? = null
        override suspend fun sync(force: Boolean) {
            forced += force
        }
    }

    @Test
    fun aNoticeChecksTheManifestForced() = runTest {
        val content = CountingContent()
        syncOnSignals(flowOf(Unit), content, now = { Instant.fromEpochSeconds(1_000) })
        assertEquals(listOf(true), content.forced)
    }

    @Test
    fun twoNoticesInARowCheckOnce() = runTest {
        val content = CountingContent()
        val times = ArrayDeque(listOf(1_000L, 1_005L))
        syncOnSignals(flowOf(Unit, Unit), content, now = { Instant.fromEpochSeconds(times.removeFirst()) })
        assertEquals(listOf(true), content.forced)
    }

    @Test
    fun afterTheMinimumAnotherNoticeChecksAgain() = runTest {
        val content = CountingContent()
        val times = ArrayDeque(listOf(1_000L, 1_010L, 1_000L + SIGNAL_MIN_GAP.inWholeSeconds))
        syncOnSignals(flowOf(Unit, Unit, Unit), content, now = { Instant.fromEpochSeconds(times.removeFirst()) })
        assertEquals(listOf(true, true), content.forced)
    }

    @Test
    fun noNetworkDoesNotStopIt() = runTest {
        var calls = 0
        val failing = object : HostedContent {
            override val changes: SharedFlow<Set<String>> = MutableSharedFlow()
            override fun cached(path: String): String? = null
            override suspend fun get(path: String): String? = null
            override suspend fun sync(force: Boolean) {
                calls++
                error("no network")
            }
        }
        val times = ArrayDeque(listOf(1_000L, 1_000L + 31))
        syncOnSignals(flowOf(Unit, Unit), failing, minGap = 30.seconds, now = { Instant.fromEpochSeconds(times.removeFirst()) })
        assertEquals(2, calls)
    }
}
