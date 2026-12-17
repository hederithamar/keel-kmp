package dev.keel.foundation.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class PermissionSignalsTest {
    @Test
    fun whoListensHearsEveryDenial() = runTest {
        var heard = 0
        val job = launch(UnconfinedTestDispatcher(testScheduler)) { PermissionSignals.events.collect { heard++ } }
        PermissionSignals.denied()
        PermissionSignals.denied()
        assertEquals(2, heard)
        job.cancel()
    }
}
