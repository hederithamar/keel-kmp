package dev.keel.foundation.designsystem.motion

import dev.keel.foundation.common.MotionPreference
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MotionLevelTest {
    @Test
    fun automaticFollowsTheSystem() {
        assertEquals(MotionLevel.Full, resolveMotionLevel(MotionPreference.Auto, SystemMotion()))
        assertEquals(MotionLevel.Off, resolveMotionLevel(MotionPreference.Auto, SystemMotion(off = true)))
        assertEquals(MotionLevel.Reduced, resolveMotionLevel(MotionPreference.Auto, SystemMotion(reduce = true)))
        // Battery saver or low memory: less motion, without asking for it.
        assertEquals(MotionLevel.Reduced, resolveMotionLevel(MotionPreference.Auto, SystemMotion(constrained = true)))
    }

    @Test
    fun theChoiceOnlyEverAsksForLess() {
        assertEquals(MotionLevel.Reduced, resolveMotionLevel(MotionPreference.Reduced, SystemMotion()))
        assertEquals(MotionLevel.Off, resolveMotionLevel(MotionPreference.Off, SystemMotion(reduce = true)))
        // If the system turned them off, choosing "reduced" does not turn them back on.
        assertEquals(MotionLevel.Off, resolveMotionLevel(MotionPreference.Reduced, SystemMotion(off = true)))
    }

    @Test
    fun eachLevelSaysWhatIsAllowed() {
        assertTrue(KeelMotion(MotionLevel.Full).moves)
        assertTrue(KeelMotion(MotionLevel.Reduced).animates)
        assertFalse(KeelMotion(MotionLevel.Reduced).moves)
        assertFalse(KeelMotion(MotionLevel.Off).animates)
    }

    @Test
    fun briskEntrancesAreQuickerButKeepTheLevel() {
        val normal = KeelMotion(MotionLevel.Full)
        val brisk = normal.copy(brisk = true)
        assertTrue(brisk.entranceWaitMillis < normal.entranceWaitMillis)
        assertTrue(brisk.staggerMillis < normal.staggerMillis)
        assertTrue(brisk.entranceMillis < normal.entranceMillis)
        assertTrue(brisk.arrivalMillis < normal.arrivalMillis)
        // Agile does not turn anything on: with reduced motion it still does not shift.
        assertFalse(KeelMotion(MotionLevel.Reduced, brisk = true).moves)
    }
}
