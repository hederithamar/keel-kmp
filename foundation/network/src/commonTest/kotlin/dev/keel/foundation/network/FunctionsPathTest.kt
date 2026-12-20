package dev.keel.foundation.network

import kotlin.test.Test
import kotlin.test.assertEquals

/** The functions in the local emulator: project and region go in the path, not in the host. */
class FunctionsPathTest {
    @Test
    fun theProjectAndItsRegionGoInThePath() {
        assertEquals("/my-project/us-central1", functionsPath("us-central1-my-project.cloudfunctions.net"))
        assertEquals("/shop-3-dev/southamerica-east1", functionsPath("southamerica-east1-shop-3-dev.cloudfunctions.net"))
    }
}
