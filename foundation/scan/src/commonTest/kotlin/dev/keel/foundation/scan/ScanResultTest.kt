package dev.keel.foundation.scan

import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Closing the camera shows no notice; without permission or without a reader, the person is asked to type the code. */
class ScanResultTest {
    @Test
    fun noticeOnlyWhenScanningWasNotPossible() {
        assertNull(ScanResult.Cancelled.problem)
        assertNull(ScanResult.Read("K7MP4Q").problem)
        assertNotNull(ScanResult.Denied.problem)
        assertNotNull(ScanResult.Unavailable.problem)
    }
}
