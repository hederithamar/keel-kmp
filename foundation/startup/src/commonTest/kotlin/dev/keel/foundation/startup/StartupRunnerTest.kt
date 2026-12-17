package dev.keel.foundation.startup

import dev.keel.foundation.model.User
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class StartupRunnerTest {

    private val log = mutableListOf<String>()
    private val calls = mutableMapOf<String, Int>()

    private inner class FakeInit(
        override val id: String,
        override val phase: InitPhase = InitPhase.AppLaunch,
        override val dependsOn: Set<String> = emptySet(),
        override val critical: Boolean = false,
        private val work: Long = 100,
        override val timeout: Duration = 5.seconds,
        var failuresLeft: Int = 0,
    ) : Initializer {
        override suspend fun initialize(context: InitContext) {
            calls[id] = (calls[id] ?: 0) + 1
            delay(work)
            if (failuresLeft > 0) {
                failuresLeft--
                error("$id failed")
            }
            log += id
        }
    }

    private fun TestScope.runner(vararg inits: Initializer) =
        StartupRunner(inits.toSet(), dispatcher = StandardTestDispatcher(testScheduler))

    @Test
    fun independentInitializersRunInParallel() = runTest {
        val report = runner(FakeInit("a"), FakeInit("b"), FakeInit("c")).run(InitPhase.AppLaunch)
        assertTrue(report.isSuccess)
        assertEquals(100, currentTime)
        assertEquals(setOf("a", "b", "c"), log.toSet())
    }

    @Test
    fun dependentsWaitOnlyForTheirDependencies() = runTest {
        val r = runner(
            FakeInit("config", work = 300),
            FakeInit("crash", work = 100),
            FakeInit("feature", dependsOn = setOf("config"), work = 100),
        )
        r.run(InitPhase.AppLaunch)
        assertEquals(listOf("crash", "config", "feature"), log)
        assertEquals(400, currentTime)
    }

    @Test
    fun dependencyMissingFromTheAppIsIgnored() = runTest {
        val report = runner(FakeInit("market", dependsOn = setOf("wallet"))).run(InitPhase.AppLaunch)
        assertTrue(report.isSuccess)
        assertEquals(listOf("market"), log)
    }

    @Test
    fun optionalFailureDoesNotBlockAndSkipsItsDependents() = runTest {
        val analytics = FakeInit("analytics", failuresLeft = 1)
        val report = runner(analytics, FakeInit("ads", dependsOn = setOf("analytics")), FakeInit("other"))
            .run(InitPhase.AppLaunch)
        assertTrue(report.isSuccess)
        assertIs<InitOutcome.Failed>(report.outcomes.getValue(analytics))
        assertEquals(InitOutcome.Skipped("analytics"), report.outcomes.entries.first { it.key.id == "ads" }.value)
        assertEquals(listOf("other"), log)
    }

    @Test
    fun criticalFailureIsReportedAndRetryRerunsOnlyWhatFailed() = runTest {
        val config = FakeInit("config", critical = true, failuresLeft = 1)
        val r = runner(config, FakeInit("crash"))
        val first = r.run(InitPhase.AppLaunch)
        assertFalse(first.isSuccess)
        assertEquals(listOf<Initializer>(config), first.criticalFailures)

        val retry = r.run(InitPhase.AppLaunch)
        assertTrue(retry.isSuccess)
        assertEquals(1, calls["crash"])
        assertEquals(2, calls["config"])
        assertEquals(InitOutcome.AlreadyDone, retry.outcomes.entries.first { it.key.id == "crash" }.value)
    }

    @Test
    fun slowInitializerTimesOut() = runTest {
        val slow = FakeInit("slow", critical = true, work = 10_000, timeout = 500.milliseconds)
        val report = runner(slow).run(InitPhase.AppLaunch)
        assertEquals(InitOutcome.TimedOut(500.milliseconds), report.outcomes.getValue(slow))
        assertFalse(report.isSuccess)
        assertEquals(500, currentTime)
    }

    @Test
    fun cycleFailsInsteadOfHanging() = runTest {
        val report = runner(
            FakeInit("a", dependsOn = setOf("b")),
            FakeInit("b", dependsOn = setOf("a")),
            FakeInit("c"),
        ).run(InitPhase.AppLaunch)
        assertEquals(listOf("c"), log)
        assertEquals(2, report.outcomes.values.count { it is InitOutcome.Failed })
    }

    @Test
    fun phasesRunSeparatelyAndPostAuthRepeatsPerUser() = runTest {
        val r = runner(FakeInit("crash"), FakeInit("analytics", phase = InitPhase.PostAuth))
        r.run(InitPhase.AppLaunch)
        assertEquals(listOf("crash"), log)

        val ana = InitContext(User("1", "Ana", "ana@keel.dev"))
        r.run(InitPhase.PostAuth, ana)
        r.run(InitPhase.PostAuth, ana)
        assertEquals(1, calls["analytics"])

        r.run(InitPhase.PostAuth, InitContext(User("2", "Beto", "beto@keel.dev")))
        assertEquals(2, calls["analytics"])
        r.run(InitPhase.AppLaunch)
        assertEquals(1, calls["crash"])
    }

    @Test
    fun progressReachesTotal() = runTest {
        val progress = mutableListOf<StartupProgress>()
        runner(FakeInit("a"), FakeInit("b")).run(InitPhase.AppLaunch) { progress += it }
        assertEquals(listOf(0, 1, 2), progress.map { it.completed })
        assertEquals(1f, progress.last().fraction)
    }
}
