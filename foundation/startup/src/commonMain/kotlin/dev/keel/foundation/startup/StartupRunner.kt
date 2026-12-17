package dev.keel.foundation.startup

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import kotlin.time.TimeSource

/**
 * Runs the initializers of a phase:
 * - In parallel; each one starts as soon as its dependencies finish (not in "waves").
 * - With a timeout per initializer.
 * - It remembers what already finished successfully: AppLaunch runs once per process, PostAuth once per user,
 *   and a retry only repeats what failed.
 * - A dependency cycle fails those initializers instead of hanging the splash.
 */
class StartupRunner(
    initializers: Set<Initializer>,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val timeSource: TimeSource = TimeSource.Monotonic,
) {
    private val byPhase: Map<InitPhase, List<Initializer>>

    init {
        val duplicated = initializers.groupBy { it.id }.filterValues { it.size > 1 }.keys
        require(duplicated.isEmpty()) { "Duplicate initializer ids: $duplicated" }
        byPhase = initializers.sortedBy { it.id }.groupBy { it.phase }
    }

    private val runMutex = Mutex()
    private val succeeded = mutableMapOf<InitPhase, MutableSet<String>>()
    private var postAuthUserId: String? = null

    fun initializersFor(phase: InitPhase): List<Initializer> = byPhase[phase].orEmpty()

    suspend fun run(
        phase: InitPhase,
        context: InitContext = InitContext(),
        onProgress: (StartupProgress) -> Unit = {},
    ): PhaseReport = runMutex.withLock {
        if (phase == InitPhase.PostAuth && context.user?.id != postAuthUserId) {
            // Another user: their PostAuth runs again.
            succeeded[InitPhase.PostAuth]?.clear()
            postAuthUserId = context.user?.id
        }
        val done = succeeded.getOrPut(phase) { mutableSetOf() }
        val all = initializersFor(phase)
        val pending = all.filter { it.id !in done }
        val inCycle = findCycle(pending)

        var completed = all.size - pending.size
        val progressMutex = Mutex()
        onProgress(StartupProgress(phase, completed, all.size))

        val outcomes: Map<String, InitOutcome> = coroutineScope {
            val tasks = HashMap<String, Deferred<InitOutcome>>()
            pending.forEach { init ->
                tasks[init.id] = async(dispatcher, start = CoroutineStart.LAZY) {
                    val outcome = execute(init, context, tasks, inCycle)
                    progressMutex.withLock {
                        completed++
                        onProgress(StartupProgress(phase, completed, all.size, init.label))
                    }
                    outcome
                }
            }
            tasks.values.forEach { it.start() }
            tasks.mapValues { it.value.await() }
        }

        outcomes.forEach { (id, outcome) -> if (outcome is InitOutcome.Success) done += id }
        PhaseReport(
            phase = phase,
            outcomes = all.associateWith { outcomes[it.id] ?: InitOutcome.AlreadyDone },
        )
    }

    private suspend fun execute(
        init: Initializer,
        context: InitContext,
        tasks: Map<String, Deferred<InitOutcome>>,
        inCycle: Set<String>,
    ): InitOutcome {
        if (init.id in inCycle) return InitOutcome.Failed(DependencyCycleException(inCycle))
        for (dependency in init.dependsOn) {
            // It already finished earlier, or does not exist in this app: there is nothing to wait for.
            val task = tasks[dependency] ?: continue
            if (!task.await().isOk) return InitOutcome.Skipped(dependency)
        }
        val mark = timeSource.markNow()
        return try {
            withTimeout(init.timeout) { init.initialize(context) }
            InitOutcome.Success(mark.elapsedNow())
        } catch (e: TimeoutCancellationException) {
            InitOutcome.TimedOut(init.timeout)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            InitOutcome.Failed(e)
        }
    }

    /** Ids that cannot be ordered (Kahn's algorithm): they are in a cycle or depend on one. */
    private fun findCycle(pending: List<Initializer>): Set<String> {
        val ids = pending.map { it.id }.toSet()
        val remainingDeps = pending.associate { it.id to it.dependsOn.filter { d -> d in ids }.toMutableSet() }
        val ready = ArrayDeque(remainingDeps.filterValues { it.isEmpty() }.keys)
        val sorted = mutableSetOf<String>()
        while (ready.isNotEmpty()) {
            val id = ready.removeFirst()
            sorted += id
            remainingDeps.forEach { (other, deps) ->
                if (deps.remove(id) && deps.isEmpty() && other !in sorted) ready += other
            }
        }
        return ids - sorted
    }
}
