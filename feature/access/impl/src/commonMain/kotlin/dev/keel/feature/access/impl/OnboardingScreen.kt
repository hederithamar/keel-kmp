package dev.keel.feature.access.impl

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.keel.feature.access.api.AccessCodeActions
import dev.keel.feature.access.api.AccessCodeDesign
import dev.keel.feature.access.api.AccessCodeState
import dev.keel.feature.access.api.ChosenLine
import dev.keel.feature.access.api.OnboardingDesign
import dev.keel.feature.access.api.OnboardingState
import dev.keel.feature.access.api.OnboardingSummaryActions
import dev.keel.feature.access.api.OnboardingSummaryDesign
import dev.keel.feature.access.api.OnboardingSummaryState
import dev.keel.feature.startup.api.StartupActions
import dev.keel.feature.startup.api.StartupDesign
import dev.keel.feature.startup.api.StartupState
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.component.KeelBrandSplash
import dev.keel.foundation.designsystem.component.KeelSpinner
import dev.keel.foundation.designsystem.motion.KeelStepTransition
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.navigation.screenDesign
import dev.keel.foundation.onboarding.LocalStepBack
import dev.keel.foundation.onboarding.LocalStepControls
import dev.keel.foundation.onboarding.LocalStepFullScreen
import dev.keel.foundation.onboarding.LocalStepTop
import dev.keel.foundation.onboarding.StepControls
import dev.zacsweers.metrox.viewmodel.metroViewModel

/**
 * What onboarding does, without drawing it: each pending step (among those the modules contribute), the summary at the end
 * and, in a closed app, the code. Each part goes to the project's design ([OnboardingDesign], [OnboardingSummaryDesign],
 * [AccessCodeDesign]) or, without one, to the base's. [onFinish] when it ends (to the hub, or back to the profile with [editing]).
 */
@Composable
internal fun OnboardingScreen(
    editing: Boolean,
    onFinish: () -> Unit,
    only: String? = null,
    /** A "to get started" row of "All set": after [onFinish], the app opens its action. */
    onOpen: (String) -> Unit = {},
    viewModel: OnboardingViewModel = metroViewModel(),
) {
    remember(viewModel, editing, only) { viewModel.start(editing, only) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnFinished by rememberUpdatedState(onFinish)
    val currentOnOpen by rememberUpdatedState(onOpen)
    LaunchedEffect(state.phase) {
        if (state.phase == OnboardingPhase.Done) {
            currentOnFinished()
            state.openAfter?.let { currentOnOpen(it) }
        }
    }
    val colors = KeelTheme.colors
    Box(Modifier.fillMaxSize().background(colors.background.color)) {
        when (state.phase) {
            // On entry (after the splash) the same brand splash continues, with no light flash. When editing, only an indicator.
            OnboardingPhase.Loading, OnboardingPhase.Done -> if (editing) {
                KeelSpinner(loading = true, Modifier.align(Alignment.Center), color = colors.actionPrimary.color, size = 40.dp, strokeWidth = 4.dp)
            } else {
                screenDesign<StartupDesign>()?.Content(StartupState(Texts.Access.preparing), StartupActions()) ?: KeelBrandSplash(label = Texts.Access.preparing)
            }
            OnboardingPhase.Steps -> Steps(state, editing, onBack = viewModel::back, onSkip = viewModel::skip, onDone = viewModel::next, onClose = onFinish)
            OnboardingPhase.Summary -> {
                val shown = state.toSummaryState(editing)
                val actions = OnboardingSummaryActions(onEnter = viewModel::enter, onOpen = viewModel::enterTo)
                screenDesign<OnboardingSummaryDesign>()?.Content(shown, actions) ?: OnboardingSummary(shown, actions)
            }
            OnboardingPhase.Code, OnboardingPhase.Offline -> {
                val shown = AccessCodeState(
                    offline = state.phase == OnboardingPhase.Offline,
                    code = state.code,
                    complete = state.code.length >= CODE_MIN,
                    working = state.working,
                    error = state.error,
                )
                val actions = AccessCodeActions(onCode = viewModel::onCode, onSubmit = viewModel::redeem, onRetry = viewModel::load, onSignOut = viewModel::signOut)
                screenDesign<AccessCodeDesign>()?.Content(shown, actions) ?: AccessCodePage(shown, actions)
            }
        }
    }
}

/** The step in view inside its frame. */
@Composable
private fun Steps(state: OnboardingUiState, editing: Boolean, onBack: () -> Unit, onSkip: () -> Unit, onDone: () -> Unit, onClose: () -> Unit) {
    // A step can ask for the whole screen (with its own header). We keep which step asked for it: during the transition
    // the outgoing step still runs its effects, and its "no longer" must not take it from the incoming one (nor its "yes" give it).
    var fullScreenStep by remember { mutableStateOf<String?>(null) }
    val current by rememberUpdatedState(state)
    val controls = state.controls(editing, onBack = onBack, onSkip = onSkip, onClose = onClose)
    val currentControls by rememberUpdatedState(controls)
    val currentBack by rememberUpdatedState(if (editing) onClose else onBack)
    val currentDone by rememberUpdatedState(onDone)
    // Movable: a design may place the step elsewhere when it asks for the whole window, and the step keeps what it had.
    val step = remember {
        movableContentOf<Modifier> { modifier ->
            // The next step slides in (respects the motion level).
            KeelStepTransition(current.step, isForward = { _, _ -> true }, modifier = modifier) { step ->
                val id = step?.id
                val requestFullScreen = remember(id) {
                    { on: Boolean -> if (on) fullScreenStep = id else if (fullScreenStep == id) fullScreenStep = null }
                }
                CompositionLocalProvider(
                    LocalStepFullScreen provides requestFullScreen,
                    LocalStepBack provides { currentBack() },
                    LocalStepControls provides currentControls,
                    LocalStepTop provides { StepTop(current.step?.id.orEmpty(), currentControls, onBrand = true) },
                ) { step?.Content(onDone = { currentDone() }) }
            }
        }
    }
    val id = state.step?.id
    val shown = OnboardingState(stepId = id.orEmpty(), fullScreen = id != null && id == fullScreenStep)
    screenDesign<OnboardingDesign>()?.Content(shown, controls, step) ?: OnboardingFrame(shown, controls, step)
}

/** How to get out of the step in view: a required one is not skipped, and one opened from Profile is closed. */
internal fun OnboardingUiState.controls(editing: Boolean, onBack: () -> Unit, onSkip: () -> Unit, onClose: () -> Unit) = StepControls(
    index = index,
    total = steps.size,
    onBack = onBack.takeIf { index > 0 },
    onSkip = onSkip.takeIf { !editing && step?.required == false },
    onClose = onClose.takeIf { editing },
)

internal fun OnboardingUiState.toSummaryState(editing: Boolean) = OnboardingSummaryState(
    firstName = firstName,
    chosen = summary.map { ChosenLine(it.icon, it.label, it.value, it.hero) },
    start = start,
    startTitle = startTitle,
    welcome = welcome,
    note = exploringNote ?: Texts.Access.Summary.changeLater,
    editing = editing,
)

/** Shorter than this it cannot be a code: there is no point in trying it. */
private const val CODE_MIN = 8
