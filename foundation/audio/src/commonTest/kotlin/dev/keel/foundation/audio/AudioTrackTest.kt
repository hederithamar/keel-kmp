package dev.keel.foundation.audio

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The pure logic of the player: which part the audio is on, where ⏮ ⏭ lead, how time and speed are displayed. No real
 * player.
 */
class AudioTrackTest {
    private val track = AudioTrack(
        id = "album~track",
        url = "https://example.test/track.m4a",
        title = "Track",
        artist = "Album",
        parts = listOf(AudioPart(0.0, "Intro"), AudioPart(10.0, "Part 1"), AudioPart(30.0, "Part 2")),
    )
    private val noParts = track.copy(parts = emptyList())

    @Test
    fun withoutPartsThereIsNoPartToShow() {
        assertNull(noParts.partAt(12.0))
    }

    @Test
    fun thePartIsTheLastOneThatHasStarted() {
        assertEquals("Intro", track.partAt(0.0)?.title)
        assertEquals("Intro", track.partAt(9.0)?.title)
        assertEquals("Part 1", track.partAt(10.0)?.title)
        assertEquals("Part 1", track.partAt(29.0)?.title)
        assertEquals("Part 2", track.partAt(500.0)?.title)
    }

    @Test
    fun aQuarterSecondEarlyAlreadyCountsAsTheNextPart() {
        // When skipping, the player lands a little before the start: the part is still the new one.
        assertEquals("Part 1", track.partAt(9.8)?.title)
        assertEquals("Intro", track.partAt(9.7)?.title)
    }

    @Test
    fun beforeTheFirstPartThereIsNoPart() {
        val late = track.copy(parts = listOf(AudioPart(5.0, "Part 1")))
        assertNull(late.partAt(1.0))
    }

    @Test
    fun nextGoesToTheStartOfTheFollowingPart() {
        assertEquals(10.0, track.skipTarget(2.0, forward = true))
        assertEquals(30.0, track.skipTarget(12.0, forward = true))
    }

    @Test
    fun nextOnTheLastPartGoesAlmostToTheEnd() {
        assertEquals(59.9, track.skipTarget(40.0, forward = true, duration = 60.0)!!, 1e-9)
    }

    @Test
    fun nextOnTheLastPartWithoutDurationDoesNothing() {
        assertNull(track.skipTarget(40.0, forward = true))
    }

    @Test
    fun nextAlreadyAtTheEdgeOfTheEndDoesNothing() {
        assertNull(track.skipTarget(59.95, forward = true, duration = 60.0))
        assertNull(track.skipTarget(59.9, forward = true, duration = 60.0))
    }

    @Test
    fun nextWithoutPartsGoesToTheEnd() {
        assertEquals(119.9, noParts.skipTarget(3.0, forward = true, duration = 120.0)!!, 1e-9)
    }

    @Test
    fun previousJustAfterAPartStartsGoesToTheOneBefore() {
        assertEquals(10.0, track.skipTarget(31.0, forward = false))
        assertEquals(10.0, track.skipTarget(33.0, forward = false))
    }

    @Test
    fun previousAfterThreeSecondsGoesBackToThePartStart() {
        assertEquals(30.0, track.skipTarget(33.5, forward = false))
        assertEquals(10.0, track.skipTarget(20.0, forward = false))
    }

    @Test
    fun previousOnTheFirstPartGoesBackToTheStart() {
        assertEquals(0.0, track.skipTarget(1.0, forward = false))
        assertEquals(0.0, track.skipTarget(8.0, forward = false))
    }

    @Test
    fun previousWithoutPartsGoesBackToTheStart() {
        assertEquals(0.0, noParts.skipTarget(45.0, forward = false))
    }

    @Test
    fun previousRightAfterSkippingDoesNotStayOnTheSamePart() {
        // After "next" the player may land a little before 30: "previous" leads to Part 1, not to Part 2.
        assertEquals(10.0, track.skipTarget(29.9, forward = false))
    }

    @Test
    fun theClockShowsMinutesAndSeconds() {
        assertEquals("0:00", clock(0.0))
        assertEquals("0:05", clock(5.9))
        assertEquals("3:12", clock(192.0))
        assertEquals("59:59", clock(3599.0))
    }

    @Test
    fun theClockWithHoursUsesTwoDigitMinutes() {
        assertEquals("1:00:00", clock(3600.0))
        assertEquals("1:02:05", clock(3725.0))
    }

    @Test
    fun theClockDoesNotShowNegativeTime() {
        assertEquals("0:00", clock(-4.0))
    }

    @Test
    fun theSpeedIsShownWithoutExtraZeros() {
        assertEquals("1×", speedLabel(1f))
        assertEquals("2×", speedLabel(2f))
        assertEquals("1.25×", speedLabel(1.25f))
        assertEquals("0.75×", speedLabel(0.75f))
    }

    @Test
    fun theSpeedsStartAtNormalAndDoNotRepeat() {
        assertEquals(1f, AudioSpeeds.first())
        assertEquals(AudioSpeeds.size, AudioSpeeds.toSet().size)
        assertEquals(listOf("1×", "1.25×", "1.5×", "0.75×"), AudioSpeeds.map(::speedLabel))
    }

    @Test
    fun theSavedFileHasASafeName() {
        assertEquals("album_track.m4a", audioFileName("album~track"))
        assertEquals("guide_part_1.m4a", audioFileName("guide/part 1"))
        assertEquals("a-b.c_d.m4a", audioFileName("a-b.c_d"))
    }

    @Test
    fun withoutAFileNameItIsSavedUnderItsId() {
        assertEquals("album~track", track.file)
    }
}
