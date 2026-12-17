package dev.keel.feature.startup.impl.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.startup.InitContext
import dev.keel.foundation.startup.InitPhase
import dev.keel.foundation.startup.PhaseReport
import dev.keel.foundation.startup.StartupProgress
import dev.keel.foundation.startup.StartupRunner
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StartupUiState(
    val phase: InitPhase = InitPhase.AppLaunch,
    val progress: Float = 0f,
    val currentLabel: String? = null,
    /** Labels of the critical initializers that failed; null if there is no error. */
    val failed: List<String>? = null,
)

sealed interface StartupEffect {
    data class Finished(val loggedIn: Boolean) : StartupEffect
}

sealed interface StartupIntent {
    data object Retry : StartupIntent
}

/**
 * Runs AppLaunch and, if there is a session, PostAuth. The runner remembers what already finished,
 * so returning to the splash after login only runs what is missing.
 */
@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class StartupViewModel(
    private val runner: StartupRunner,
    private val sessionRepository: SessionRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(StartupUiState())
    val state: StateFlow<StartupUiState> = _state.asStateFlow()

    private val _effects = Channel<StartupEffect>(Channel.BUFFERED)
    val effects: Flow<StartupEffect> = _effects.receiveAsFlow()

    private var job: Job? = null

    init {
        start()
    }

    fun onIntent(intent: StartupIntent) {
        when (intent) {
            StartupIntent.Retry -> start()
        }
    }

    private fun start() {
        if (job?.isActive == true) return
        _state.update { it.copy(failed = null) }
        job = viewModelScope.launch {
            if (!runPhase(InitPhase.AppLaunch, InitContext())) return@launch
            val user = sessionRepository.currentUser.value
            if (user != null && !runPhase(InitPhase.PostAuth, InitContext(user))) return@launch
            _effects.send(StartupEffect.Finished(loggedIn = user != null))
        }
    }

    private suspend fun runPhase(phase: InitPhase, context: InitContext): Boolean {
        _state.update { it.copy(phase = phase, progress = 0f, currentLabel = null) }
        val report: PhaseReport = runner.run(phase, context, ::onProgress)
        println(report.summary())
        if (!report.isSuccess) {
            _state.update { it.copy(failed = report.criticalFailures.map { init -> init.label }) }
        }
        return report.isSuccess
    }

    private fun onProgress(progress: StartupProgress) {
        _state.update { it.copy(progress = progress.fraction, currentLabel = progress.lastLabel ?: it.currentLabel) }
    }
}
