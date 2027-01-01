package dev.keel.feature.access.impl

import dev.keel.foundation.onboarding.StartLine
import dev.keel.foundation.common.Texts
import dev.keel.foundation.common.AppIdentity

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.component.KeelHeroPage
import dev.keel.foundation.designsystem.component.KeelHeroStat
import dev.keel.foundation.designsystem.component.KeelHeroGoldButton
import dev.keel.foundation.designsystem.component.KeelTypeRowCard
import dev.keel.foundation.designsystem.component.KeelTileRow
import androidx.compose.ui.platform.testTag
import dev.keel.foundation.designsystem.component.KeelTileRowDivider
import dev.keel.foundation.designsystem.component.MOTIF_DOTS
import androidx.compose.foundation.horizontalScroll
import dev.keel.foundation.designsystem.component.KeelButton
import dev.keel.foundation.designsystem.component.KeelButtonStack
import dev.keel.foundation.designsystem.component.KeelStepProgress
import dev.keel.foundation.designsystem.component.KeelTextField
import dev.keel.foundation.designsystem.component.LightStatusBarIcons
import dev.keel.foundation.designsystem.layout.contentWidth
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.model.ButtonStyle
import dev.keel.foundation.designsystem.model.TextFieldModel
import dev.keel.foundation.designsystem.model.TextFieldType
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.onboarding.LocalStepTop
import androidx.compose.foundation.layout.RowScope
import dev.keel.feature.access.api.AccessCodeActions
import dev.keel.feature.access.api.AccessCodeState
import dev.keel.feature.access.api.OnboardingState
import dev.keel.feature.access.api.OnboardingSummaryActions
import dev.keel.feature.access.api.OnboardingSummaryState
import dev.keel.foundation.onboarding.StepControls

/**
 * What goes around each step in the base: its progress on top, going back and "Not now" on the optional ones. A project can
 * bring its own (`OnboardingDesign`).
 */
@Composable
internal fun OnboardingFrame(state: OnboardingState, controls: StepControls, step: @Composable (Modifier) -> Unit) {
    val colors = KeelTheme.colors
    val fullScreen = state.fullScreen
    // The welcome goes over the brand blue, like login (its white sheet reaches the bottom).
    val onBrand = state.stepId == WelcomeStep.ID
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
        if (!fullScreen) {
            Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
                StepTop(state.stepId, controls, onBrand)
            }
        }
        step(Modifier.weight(1f))
    }
}

/** What the frame has on top, inside a row: it also goes over the steps' hero ([LocalStepTop]). */
@Composable
internal fun RowScope.StepTop(stepId: String, controls: StepControls, onBrand: Boolean) {
    val colors = KeelTheme.colors
    val muted = if (onBrand) colors.onBrand.color.copy(alpha = 0.75f) else colors.textSecondary.color
    Box(Modifier.width(96.dp)) {
        controls.onBack?.let { TextButton(onClick = it) { Text(Texts.Access.stepBack, color = muted) } }
    }
    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
        KeelStepProgress(total = controls.total, current = controls.index, onBrand = onBrand)
    }
    Box(Modifier.width(96.dp), contentAlignment = Alignment.CenterEnd) {
        controls.onClose?.let { TextButton(onClick = it) { Text(Texts.Common.close, color = muted) } }
        controls.onSkip?.let {
            TextButton(onClick = it) { Text(if (stepId == WelcomeStep.ID) Texts.Access.skip else Texts.Access.notNow, color = muted) }
        }
    }
}

/**
 * "All set": the hero with what the person chose in figures (what each step summarizes) and, on the sheet, "How it turned out" with each
 * choice. The gold button enters the app; it sits at the bottom, as in the other steps. A project can bring its own
 * (`OnboardingSummaryDesign`).
 */
@Composable
internal fun OnboardingSummary(state: OnboardingSummaryState, actions: OnboardingSummaryActions) {
    val colors = KeelTheme.colors
    KeelHeroPage(
        eyebrow = Texts.Access.Summary.eyebrow,
        title = if (state.firstName.isNotBlank()) Texts.Access.Summary.welcome(name = state.firstName) else Texts.Access.Summary.welcomeNoName,
        motif = MOTIF_DOTS,
        heroExtra = {
            val highlights = state.chosen.filter { it.highlight }
            if (highlights.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().padding(top = Spacing.xs).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    highlights.forEach { line -> KeelHeroStat(line.value, line.label.lowercase()) }
                }
            }
        },
        // At the bottom, as in the previous steps: the button does not change place on arriving here.
        bottom = { KeelHeroGoldButton(if (state.editing) Texts.Common.done else Texts.Access.Summary.enter(app = AppIdentity.NAME), actions.onEnter, Modifier.fillMaxWidth()) },
    ) {
        if (state.start.isNotEmpty()) {
            Text(state.startTitle, style = KeelTheme.typography.titleMedium, color = colors.textPrimary.color, modifier = Modifier.padding(top = Spacing.xs))
            StartRows(state.start, actions.onOpen)
        } else if (state.chosen.isNotEmpty()) {
            Text(Texts.Access.Summary.title, style = KeelTheme.typography.titleMedium, color = colors.textPrimary.color, modifier = Modifier.padding(top = Spacing.xs))
            KeelTypeRowCard {
                state.chosen.forEachIndexed { i, line ->
                    if (i > 0) KeelTileRowDivider()
                    KeelTileRow(title = line.value, icon = line.icon, detail = line.label)
                }
            }
        }
        state.welcome?.let { welcome ->
            Text(welcome.title, style = KeelTheme.typography.titleMedium, color = colors.textPrimary.color, modifier = Modifier.padding(top = Spacing.s))
            Text(welcome.text, style = KeelTheme.typography.bodyMedium, color = colors.textSecondary.color)
            StartRows(welcome.lines, actions.onOpen)
        }
        Text(state.note, style = KeelTheme.typography.bodySmall, color = colors.textSecondary.color)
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

/** The code of a closed app or, without network, trying again. A project can bring its own (`AccessCodeDesign`). */
@Composable
internal fun AccessCodePage(state: AccessCodeState, actions: AccessCodeActions) {
    val colors = KeelTheme.colors
    if (state.offline) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(Modifier.padding(Spacing.l), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Text(Texts.Access.offline, style = KeelTheme.typography.bodyLarge, color = colors.textPrimary.color)
                KeelButtonStack {
                    KeelButton(ButtonModel(Texts.Common.retry), onClick = actions.onRetry)
                    KeelButton(ButtonModel(Texts.Common.signOut, style = ButtonStyle.Text), onClick = actions.onSignOut)
                }
            }
        }
        return
    }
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
            onValueChange = actions.onCode,
            modifier = Modifier.testTag("access.code"),
            onDone = actions.onSubmit,
        )
        KeelButtonStack {
            KeelButton(ButtonModel(Texts.Access.Code.enter, enabled = state.complete, loading = state.working), onClick = actions.onSubmit, modifier = Modifier.testTag("access.enter"))
            KeelButton(ButtonModel(Texts.Common.signOut, style = ButtonStyle.Text), onClick = actions.onSignOut)
        }
    }
}
