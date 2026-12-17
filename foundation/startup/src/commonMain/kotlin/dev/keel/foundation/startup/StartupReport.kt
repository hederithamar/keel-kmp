package dev.keel.foundation.startup

import kotlin.time.Duration

sealed interface InitOutcome {
    data class Success(val took: Duration) : InitOutcome
    data class Failed(val error: Throwable) : InitOutcome
    data class TimedOut(val after: Duration) : InitOutcome

    /** It did not run because a dependency did not finish successfully. */
    data class Skipped(val failedDependency: String) : InitOutcome

    /** It had already finished successfully in an earlier run (e.g. when retrying). */
    data object AlreadyDone : InitOutcome
}

class DependencyCycleException(ids: Collection<String>) :
    IllegalStateException("Ciclo de dependencias entre inicializadores: ${ids.joinToString()}")

/** Result of running a phase. */
data class PhaseReport(
    val phase: InitPhase,
    val outcomes: Map<Initializer, InitOutcome>,
) {
    val criticalFailures: List<Initializer> = outcomes
        .filter { (init, outcome) -> init.critical && !outcome.isOk }
        .keys
        .toList()

    val isSuccess: Boolean get() = criticalFailures.isEmpty()

    fun summary(): String = buildString {
        append("[startup] ").append(phase).append(if (isSuccess) " OK" else " FAILED") // fixed-text: summary for the log (println), not for the person
        outcomes.forEach { (init, outcome) ->
            append("\n  ").append(init.id).append(if (init.critical) " (critical)" else "").append(": ").append(outcome) // fixed-text: summary for the log (println), not for the person
        }
    }
}

val InitOutcome.isOk: Boolean get() = this is InitOutcome.Success || this == InitOutcome.AlreadyDone

/** Progress for the splash. */
data class StartupProgress(
    val phase: InitPhase,
    val completed: Int,
    val total: Int,
    val lastLabel: String? = null,
) {
    val fraction: Float get() = if (total == 0) 1f else completed.toFloat() / total
}
