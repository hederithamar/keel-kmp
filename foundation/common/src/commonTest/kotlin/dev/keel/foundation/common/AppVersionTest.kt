package dev.keel.foundation.common

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppVersionTest {
    @Test
    fun comparesEachPartAsANumber() {
        assertTrue(AppVersion.isAtLeast("1.1.0", "1.1.0"))
        assertTrue(AppVersion.isAtLeast("1.10.0", "1.9.3"))
        assertTrue(AppVersion.isAtLeast("2.0", "1.9.9"))
        assertTrue(AppVersion.isAtLeast("1.1", "1.1.0"))
        assertFalse(AppVersion.isAtLeast("1.0.9", "1.1"))
        assertFalse(AppVersion.isAtLeast("0.1.0", "1.0.0"))
    }

    @Test
    fun aVersionThatCannotBeReadDoesNotPass() {
        assertFalse(AppVersion.isAtLeast("1.0.0", "one"))
        assertFalse(AppVersion.isAtLeast("1.0.0", ""))
    }
}
