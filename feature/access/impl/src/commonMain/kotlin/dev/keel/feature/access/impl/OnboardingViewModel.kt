package dev.keel.feature.access.impl

import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.flowOf
import dev.keel.foundation.dashboard.ScreenVariables
import dev.keel.foundation.domain.MyBranchRepository
import dev.keel.foundation.onboarding.StartWelcome
import dev.keel.foundation.onboarding.StartSuggestions
import dev.keel.foundation.onboarding.StartLine
import dev.keel.foundation.common.Texts
import dev.keel.foundation.onboarding.tips.Tips
import dev.keel.foundation.domain.NoAnalytics
import dev.keel.foundation.domain.AnalyticsTracker
import dev.keel.foundation.domain.AnalyticsEvents
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.domain.AccessRepository
import dev.keel.foundation.domain.AccessStatus
import dev.keel.foundation.domain.AuthRepository
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.domain.UserProfileRepository
import dev.keel.foundation.onboarding.OnboardingStep
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Closed app: ask for an access code before the steps from whoever does not have one yet. [AccessRepository.status]
 * decides it, not a text. Off: having an account is enough. To close the app, `true` (and the server
 * rules).
 */
const val REQUIRE_CODE = false

enum class OnboardingPhase { Loading, Steps, Summary, Code, Offline, Done }

/** A line of the final summary: the step's icon (name in `KeelIcons`), what it is and what the person chose. */
/** A line of "All set"; [hero]: it also goes in the hero's figures. */
data class SummaryLine(val icon: String?, val label: String, val value: String, val hero: Boolean = true)

data class OnboardingUiState(
    val phase: OnboardingPhase = OnboardingPhase.Loading,
    val steps: List<OnboardingStep> = emptyList(),
    val index: Int = 0,
    val summary: List<SummaryLine> = emptyList(),
    /** "To get started" in "All set" (the project's [StartSuggestions]) and its title. */
    val start: List<StartLine> = emptyList(),
    val startTitle: String = "",
    /** Someone just looking around (no branch): their "to get started", and at the end [welcome] and [exploringNote]. */
    val exploring: Boolean = false,
    val welcome: StartWelcome? = null,
    val exploringNote: String? = null,
    /** What opens on entering: the "to get started" row that was tapped. */
    val openAfter: String? = null,
    val firstName: String = "",
    val code: String = "",
    val working: Boolean = false,
    val error: String? = null,
) {
    val step: OnboardingStep? get() = steps.getOrNull(index)

    /** The figures of the "All set" hero: without the yes/no permissions. */
    val heroSummary: List<SummaryLine> get() = summary.filter { it.hero }
}

/**
 * Drives onboarding: gathers the steps the modules contribute ([OnboardingStep]), shows only the missing ones and in
 * order, marks each one as seen when finished or skipped and at the end shows the summary. With [editing] (Profile ›
 * a row of Your experience) it shows the optional steps even if already done.
 */
@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class OnboardingViewModel(
    private val allSteps: Set<OnboardingStep>,
    private val profiles: UserProfileRepository,
    private val access: AccessRepository,
    private val auth: AuthRepository,
    /** After redeeming the code, the profile is reloaded: without access, the rules did not let it be read at startup. */
    private val session: SessionRepository,
    /** A new account (it went through the welcome) gets the tour on reaching home. */
    private val tips: Tips,
    private val analytics: AnalyticsTracker = NoAnalytics,
    /** No branch: the "All set" of someone just looking around. */
    private val myBranch: MyBranchRepository? = null,
    /** The app's screen variables: "to get started" is built with them ([StartSuggestions]). */
    private val variables: Set<ScreenVariables> = emptySet(),
    /** What the project suggests in "All set"; with none, "How it turned out". */
    private val suggestions: Set<StartSuggestions> = emptySet(),
    /** Whether the code is asked for before the steps ([REQUIRE_CODE]; tests turn it on to check that path). */
    private val requireCode: Boolean = REQUIRE_CODE,
) : ViewModel() {
    private val _state = MutableStateFlow(OnboardingUiState())
    val state: StateFlow<OnboardingUiState> = _state.asStateFlow()
    private var editing = false
    private var only: String? = null
    private var started = false

    /** With [only], just that step and no summary at the end (a shortcut from the profile). */
    fun start(editing: Boolean, only: String? = null) {
        if (started) return
        started = true
        this.editing = editing
        this.only = only
        load()
    }

    /** First beta access (if a code is required) and then the missing steps. It is also "Retry" without network. */
    fun load() {
        _state.update { it.copy(phase = OnboardingPhase.Loading, error = null) }
        viewModelScope.launch {
            val gate = accessGate()
            if (gate != null) _state.update { it.copy(phase = gate) } else loadSteps()
        }
    }

    /**
     * With [requireCode], on entry (not from Profile): null if it has access (it is in `betaTesters` or is admin); otherwise,
     * the phase that asks for it ([OnboardingPhase.Code]) or the offline one ([OnboardingPhase.Offline]).
     */
    private suspend fun accessGate(): OnboardingPhase? {
        if (!requireCode || editing || only != null) return null
        return when (access.status()) {
            AccessStatus.Granted -> null
            AccessStatus.NeedsCode -> OnboardingPhase.Code
            AccessStatus.Unknown -> OnboardingPhase.Offline
        }
    }

    private suspend fun loadSteps() {
        val profile = profiles.current() ?: withTimeoutOrNull(5_000) { profiles.profile.filterNotNull().first() }
        val seen = profile?.onboarding.orEmpty()
        val ordered = allSteps.filter { it.available }.sortedBy { it.order }
        val pending = if (only != null) {
            ordered.filter { it.id == only }
        } else if (editing) {
            ordered.filter { !it.required && it.id != WelcomeStep.ID }
        } else {
            ordered.filter { !it.isDone(seen) }
        }
        _state.update { it.copy(steps = pending, index = 0, firstName = profile?.firstName.orEmpty()) }
        if (pending.isEmpty()) finish(showSummary = false) else _state.update { it.copy(phase = OnboardingPhase.Steps) }
    }

    /** The current step ended: it is marked as seen and the next one follows. */
    fun next() = advance(skipped = false)

    /** "Not now" or "Skip": same as [next], but it counts as skipped in analytics. */
    fun skip() = advance(skipped = true)

    private fun advance(skipped: Boolean) {
        val step = _state.value.step ?: return
        // Only the entry tour; changing something from Profile is not onboarding.
        if (!editing) analytics.track(AnalyticsEvents.ONBOARDING_STEP, mapOf("step" to step.id, "result" to if (skipped) "skipped" else "done"))
        viewModelScope.launch {
            profiles.markOnboardingSeen(step.id)
            // The following ones are decided again with what this step resolved (e.g. it already chose a branch).
            if (!editing && only == null) {
                val seen = profiles.current()?.onboarding.orEmpty() + step.id
                val rest = allSteps.filter { it.available && it.order > step.order }.sortedBy { it.order }.filterNot { it.isDone(seen) }
                _state.update { it.copy(steps = it.steps.take(it.index + 1) + rest) }
            }
            val nextIndex = _state.value.index + 1
            if (nextIndex < _state.value.steps.size) {
                _state.update { it.copy(index = nextIndex) }
            } else {
                finish(showSummary = only == null)
            }
        }
    }

    fun back() = _state.update { if (it.index > 0) it.copy(index = it.index - 1) else it }

    private suspend fun finish(showSummary: Boolean) {
        val shown = _state.value.steps.size
        if (!editing && only == null && _state.value.steps.any { it.id == WelcomeStep.ID }) tips.startTour()
        if (!editing && only == null && shown > 0) analytics.track(AnalyticsEvents.ONBOARDING_COMPLETE, mapOf("steps" to shown.toString()))
        val summary = if (showSummary) allSteps.sortedBy { it.order }.mapNotNull { step -> step.summary()?.let { (label, value) -> SummaryLine(step.summaryIcon, label, value, step.summaryInHero) } } else emptyList()
        val hasOptional = _state.value.steps.any { !it.required && it.id != WelcomeStep.ID }
        when {
            showSummary && hasOptional -> {
                val exploring = myBranch?.exploring() ?: false
                val start = suggestions.firstOrNull()
                _state.update {
                    it.copy(
                        phase = OnboardingPhase.Summary,
                        summary = summary,
                        exploring = exploring,
                        startTitle = start?.title(exploring).orEmpty(),
                        welcome = start?.welcome.takeIf { exploring },
                        exploringNote = start?.exploringNote.takeIf { exploring },
                    )
                }
                if (start != null) followStart(start)
            }
            else -> afterSummary()
        }
    }

    /** While "All set" shows, "to get started" updates as things load (the screen variables arrive later). */
    private fun followStart(start: StartSuggestions) {
        val sources = variables.toList()
        val changes = if (sources.isEmpty()) flowOf(Unit) else merge(flowOf(Unit), *sources.map { it.changes }.toTypedArray())
        viewModelScope.launch {
            changes.takeWhile { _state.value.phase == OnboardingPhase.Summary }.collect {
                val vars = buildMap { sources.forEach { putAll(it.current()) } }
                _state.update { it.copy(start = start.lines(vars, it.exploring)) }
            }
        }
    }

    /** "Enter" on the summary. */
    fun enter() = afterSummary()

    /** A "to get started" row: enter, then open what it leads to. */
    fun enterTo(action: String) {
        _state.update { it.copy(openAfter = action) }
        enter()
    }

    private fun afterSummary() {
        _state.update { it.copy(phase = OnboardingPhase.Done) }
    }

    fun onCode(value: String) = _state.update { it.copy(code = value.uppercase().filter { c -> c in 'A'..'Z' || c in '0'..'9' }.take(16), error = null) }

    fun redeem() {
        val s = _state.value
        if (s.working) return
        _state.update { it.copy(working = true, error = null) }
        viewModelScope.launch {
            when (val result = access.redeem(s.code)) {
                // With access, the missing steps follow (or it enters directly if none is missing).
                is Outcome.Success -> {
                    _state.update { it.copy(working = false, code = "", phase = OnboardingPhase.Loading) }
                    session.currentUser.value?.let { profiles.load(it) }
                    loadSteps()
                }
                is Outcome.Failure -> _state.update { it.copy(working = false, error = message(result.error)) }
            }
        }
    }

    fun signOut() {
        viewModelScope.launch { auth.logout() }
    }

    private fun message(error: AppError): String = when (error) {
        AppError.Network -> Texts.Access.Code.network
        is AppError.Unknown -> error.cause?.message?.takeIf { it.length < 120 } ?: Texts.Access.Code.failed
        else -> Texts.Access.Code.failed
    }
}
