package dev.keel.feature.access.impl

import dev.keel.foundation.onboarding.StartLine
import dev.keel.foundation.common.Texts
import dev.keel.foundation.common.AppIdentity

import androidx.compose.foundation.background
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import dev.keel.foundation.designsystem.component.KeelSpinner
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.keel.foundation.designsystem.component.KeelHeroPage
import dev.keel.foundation.designsystem.component.KeelHeroStat
import dev.keel.foundation.designsystem.component.KeelHeroGoldButton
import dev.keel.foundation.designsystem.component.KeelTypeRowCard
import dev.keel.foundation.designsystem.component.KeelTileRow
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.ColumnScope
import dev.keel.foundation.designsystem.component.KeelTileRowDivider
import dev.keel.foundation.designsystem.component.MOTIF_DOTS
import androidx.compose.foundation.horizontalScroll
import dev.keel.foundation.designsystem.component.KeelBrandSplash
import dev.keel.foundation.designsystem.component.KeelButton
import dev.keel.foundation.designsystem.component.KeelButtonStack
import dev.keel.foundation.designsystem.component.KeelDivider
import dev.keel.foundation.designsystem.component.KeelIcons
import dev.keel.foundation.designsystem.component.KeelStepProgress
import dev.keel.foundation.designsystem.component.KeelBackdrop
import dev.keel.foundation.designsystem.component.KeelTextField
import dev.keel.foundation.designsystem.component.LightStatusBarIcons
import dev.keel.foundation.designsystem.layout.contentWidth
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.model.ButtonStyle
import dev.keel.foundation.designsystem.model.TextFieldModel
import dev.keel.foundation.designsystem.model.TextFieldType
import dev.keel.foundation.designsystem.motion.KeelStepTransition
import dev.keel.foundation.designsystem.motion.appearIn
import dev.keel.foundation.designsystem.motion.popIn
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.onboarding.LocalStepBack
import dev.keel.foundation.onboarding.LocalStepFullScreen
import dev.keel.foundation.onboarding.LocalStepTop
import androidx.compose.foundation.layout.RowScope
import dev.zacsweers.metrox.viewmodel.metroViewModel

/**
 * Onboarding: each pending step (among those the modules contribute) with its progress on top and "Not now" on the
 * optional ones; the summary at the end. [onFinish] when it ends (to the hub, or back to the profile with [editing]).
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
    // A step can ask for the whole screen (with its own header). We keep which step asked for it: during the transition
    // the outgoing step still runs its effects, and its "no longer" must not take it from the incoming one (nor its "yes" give it).
    var fullScreenStep by remember { mutableStateOf<String?>(null) }
    val fullScreen = fullScreenStep != null && fullScreenStep == state.step?.id
    Box(Modifier.fillMaxSize().background(colors.background.color)) {
        when (state.phase) {
            // On entry (after the splash) the same brand splash continues, with no light flash. When editing, only an indicator.
            OnboardingPhase.Loading, OnboardingPhase.Done -> if (editing) {
                KeelSpinner(loading = true, Modifier.align(Alignment.Center), color = colors.actionPrimary.color, size = 40.dp, strokeWidth = 4.dp)
            } else {
                KeelBrandSplash(label = Texts.Access.preparing)
            }
            OnboardingPhase.Steps -> {
                // The welcome goes over the brand blue, like login (its white sheet reaches the bottom).
                val onBrand = state.step?.id == WelcomeStep.ID
                LightStatusBarIcons(enabled = onBrand)
                // System insets go as numbers, not as modifiers that get removed and added: on iPhone,
                // when returning from a full-screen step, the `statusBarsPadding()` that was added again measured 0 and the
                // top row ended up under the clock (with no way to tap "Not now").
                val bars = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                val nav = if (onBrand) 0.dp else WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                val ime = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
                Column(
                    Modifier.fillMaxSize()
                        .then(if (onBrand) Modifier.background(Brush.verticalGradient(listOf(colors.brand.color, colors.brandDeep.color))) else Modifier)
                        .padding(top = if (fullScreen) 0.dp else bars, bottom = if (fullScreen) 0.dp else maxOf(nav, ime))
                        .then(if (fullScreen) Modifier else Modifier.contentWidth()),
                ) {
                if (!fullScreen) TopRow(state, editing, onBrand, onBack = viewModel::back, onSkip = viewModel::skip, onClose = onFinish)
                // The next step slides in (respects the motion level).
                KeelStepTransition(state.step, isForward = { _, _ -> true }, modifier = Modifier.weight(1f)) { step ->
                    val id = step?.id
                    val requestFullScreen = remember(id) {
                        { on: Boolean -> if (on) fullScreenStep = id else if (fullScreenStep == id) fullScreenStep = null }
                    }
                    CompositionLocalProvider(
                        LocalStepFullScreen provides requestFullScreen,
                        LocalStepBack provides { if (editing) onFinish() else viewModel.back() },
                        LocalStepTop provides { StepTop(state, editing, onBrand = true, onBack = viewModel::back, onSkip = viewModel::skip, onClose = onFinish) },
                    ) { step?.Content(onDone = viewModel::next) }
                }
                }
            }
            OnboardingPhase.Summary -> Summary(state, editing, onEnter = viewModel::enter, onOpen = viewModel::enterTo)
            OnboardingPhase.Code -> CodeStep(state, onCode = viewModel::onCode, onRedeem = viewModel::redeem, onSignOut = viewModel::signOut)
            OnboardingPhase.Offline -> Column(
                Modifier.align(Alignment.Center).padding(Spacing.l),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                Text(Texts.Access.offline, style = KeelTheme.typography.bodyLarge, color = colors.textPrimary.color)
                KeelButtonStack {
                    KeelButton(ButtonModel(Texts.Common.retry), onClick = viewModel::load)
                    KeelButton(ButtonModel(Texts.Common.signOut, style = ButtonStyle.Text), onClick = viewModel::signOut)
                }
            }
        }
    }
}

/** Progress (one dot per step), back and "Not now" / "Skip"; in edit mode, "Close". */
@Composable
private fun TopRow(state: OnboardingUiState, editing: Boolean, onBrand: Boolean, onBack: () -> Unit, onSkip: () -> Unit, onClose: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
        StepTop(state, editing, onBrand, onBack, onSkip, onClose)
    }
}

/** What [TopRow] has, inside a row: it also goes over the steps' hero ([LocalStepTop]). */
@Composable
private fun RowScope.StepTop(state: OnboardingUiState, editing: Boolean, onBrand: Boolean, onBack: () -> Unit, onSkip: () -> Unit, onClose: () -> Unit) {
    val colors = KeelTheme.colors
    val step = state.step
    val muted = if (onBrand) colors.onBrand.color.copy(alpha = 0.75f) else colors.textSecondary.color
    Box(Modifier.width(96.dp)) {
        if (state.index > 0) TextButton(onClick = onBack) { Text(Texts.Access.stepBack, color = muted) }
    }
    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
        KeelStepProgress(total = state.steps.size, current = state.index, onBrand = onBrand)
    }
    Box(Modifier.width(96.dp), contentAlignment = Alignment.CenterEnd) {
        when {
            editing -> TextButton(onClick = onClose) { Text(Texts.Common.close, color = muted) }
            step == null || step.required -> Unit
            else -> TextButton(onClick = onSkip) {
                Text(if (step.id == WelcomeStep.ID) Texts.Access.skip else Texts.Access.notNow, color = muted)
            }
        }
    }
}

/**
 * "All set": the hero with what the person chose in figures (what each step summarizes) and, on the sheet, "How it turned out" with each
 * choice. The gold button enters the app; it sits at the bottom, as in the other steps.
 */
@Composable
internal fun Summary(state: OnboardingUiState, editing: Boolean, onEnter: () -> Unit, onOpen: (String) -> Unit = {}) {
    val colors = KeelTheme.colors
    KeelHeroPage(
        eyebrow = Texts.Access.Summary.eyebrow,
        title = if (state.firstName.isNotBlank()) Texts.Access.Summary.welcome(name = state.firstName) else Texts.Access.Summary.welcomeNoName,
        motif = MOTIF_DOTS,
        heroExtra = {
            if (state.heroSummary.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().padding(top = Spacing.xs).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    state.heroSummary.forEach { line -> KeelHeroStat(line.value, line.label.lowercase()) }
                }
            }
        },
        // At the bottom, as in the previous steps: the button does not change place on arriving here.
        bottom = { KeelHeroGoldButton(if (editing) Texts.Common.done else Texts.Access.Summary.enter(app = AppIdentity.NAME), onEnter, Modifier.fillMaxWidth()) },
    ) {
        if (state.start.isNotEmpty()) {
            Text(state.startTitle, style = KeelTheme.typography.titleMedium, color = colors.textPrimary.color, modifier = Modifier.padding(top = Spacing.xs))
            StartRows(state.start, onOpen)
        } else if (state.summary.isNotEmpty()) {
            Text(Texts.Access.Summary.title, style = KeelTheme.typography.titleMedium, color = colors.textPrimary.color, modifier = Modifier.padding(top = Spacing.xs))
            KeelTypeRowCard {
                state.summary.forEachIndexed { i, line ->
                    if (i > 0) KeelTileRowDivider()
                    KeelTileRow(title = line.value, icon = line.icon, detail = line.label)
                }
            }
        }
        state.welcome?.let { welcome ->
            Text(welcome.title, style = KeelTheme.typography.titleMedium, color = colors.textPrimary.color, modifier = Modifier.padding(top = Spacing.s))
            Text(welcome.text, style = KeelTheme.typography.bodyMedium, color = colors.textSecondary.color)
            StartRows(welcome.lines, onOpen)
        }
        Text(state.exploringNote ?: Texts.Access.Summary.changeLater, style = KeelTheme.typography.bodySmall, color = colors.textSecondary.color)
    }
}

/** Rows of "All set": each with its color tile, what it is and its button; tapping one enters and opens its action. */
@Composable
private fun StartRows(lines: List<StartLine>, onOpen: (String) -> Unit) {
    val colors = KeelTheme.colors
    KeelTypeRowCard {
        lines.forEachIndexed { i, line ->
            if (i > 0) KeelTileRowDivider()
            KeelTileRow(
                title = line.title,
                family = line.family,
                eyebrow = line.eyebrow,
                detail = line.detail,
                onClick = { onOpen(line.action) },
                modifier = Modifier.testTag("allset.start.${line.family.key}"),
            ) {
                Text(line.cta, style = KeelTheme.typography.labelLarge, color = colors.textPrimary.color)
            }
        }
    }
}

@Composable
private fun CodeStep(state: OnboardingUiState, onCode: (String) -> Unit, onRedeem: () -> Unit, onSignOut: () -> Unit) {
    val colors = KeelTheme.colors
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).contentWidth().padding(Spacing.l),
        verticalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Spacer(Modifier.height(Spacing.l))
        Text(Texts.Access.Code.title, style = KeelTheme.typography.headlineSmall, color = colors.textPrimary.color)
        Text(
            Texts.Access.Code.detail(app = AppIdentity.NAME),
            style = KeelTheme.typography.bodyLarge,
            color = colors.textSecondary.color,
        )
        KeelTextField(
            model = TextFieldModel(label = Texts.Access.Code.label, value = state.code, type = TextFieldType.Code, error = state.error, imeDone = true),
            onValueChange = onCode,
            modifier = Modifier.testTag("access.code"),
            onDone = onRedeem,
        )
        KeelButtonStack {
            KeelButton(ButtonModel(Texts.Access.Code.enter, enabled = state.code.length >= 8, loading = state.working), onClick = onRedeem, modifier = Modifier.testTag("access.enter"))
            KeelButton(ButtonModel(Texts.Common.signOut, style = ButtonStyle.Text), onClick = onSignOut)
        }
    }
}
