package dev.keel.foundation.designsystem.component

import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The optional loading comet of `config/brand.toml`: its speed changes per segment, smoothly at each crossing. */
class CometTrackTest {
    private val ring = listOf(CometSegment("M24 60A36 36 0 0 1 96 60", 1f), CometSegment("A36 36 0 0 1 24 60", 1.5f))

    @Test
    fun eachSegmentGoesAtItsSpeed() {
        val track = CometTrack(ring)
        assertEquals(1f, track.relativeSpeed(track.length * 0.1f), 0.001f)
        assertEquals(1.5f, track.relativeSpeed(track.length * 0.9f), 0.001f)
        val crossing = track.relativeSpeed((PI * 36).toFloat())
        assertTrue(crossing > 1f && crossing < 1.5f, "at the crossing the speed changes smoothly ($crossing)")
    }

    @Test
    fun aSingleSegmentGoesEvenly() {
        val track = CometTrack(ring.take(1))
        assertEquals(1f, track.relativeSpeed(track.length / 2), 0.001f)
        assertTrue(track.speedAt(0f) > 0f)
    }
}
