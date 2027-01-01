package dev.keel.extras.branches

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.component.BranchOption
import dev.keel.foundation.designsystem.component.KeelBranchPicker
import dev.keel.foundation.designsystem.component.KeelButton
import dev.keel.foundation.designsystem.component.KeelSpinner
import dev.keel.foundation.designsystem.component.MOTIF_DOTS
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.onboarding.OnboardingPage

/** The base's "Your branch". A project can bring its own ([BranchDesign]). */
@Composable
internal fun BranchPage(state: BranchState, actions: BranchActions) {
    OnboardingPage(
        eyebrow = Texts.Branches.yours,
        title = Texts.Branches.title,
        detail = Texts.Branches.detail,
        motif = MOTIF_DOTS,
        bottom = {
            if (state.offline) {
                KeelButton(ButtonModel(Texts.Common.retry), onClick = actions.onRetry, modifier = Modifier.testTag("branch.retry"))
            }
        },
    ) {
        when {
            state.loading || state.saving -> Waiting()
            state.offline -> Note(Texts.Common.Errors.network)
            state.empty -> Note(Texts.Branches.none)
            else -> Choices(state, actions)
        }
    }
}

@Composable
private fun Choices(state: BranchState, actions: BranchActions) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        if (state.saveFailed) {
            Text(Texts.Branches.saveFailed, style = KeelTheme.typography.bodyMedium, color = KeelTheme.colors.error.color)
        }
        state.current?.let { Note(Texts.Branches.current(it.displayName)) }
        KeelBranchPicker(
            organizations = state.organizations.map { it.id },
            organization = state.organization,
            query = state.query,
            results = state.results.map { BranchOption(it.id, it.displayName, it.organization) },
            onOrganization = actions.onOrganization,
            onQuery = actions.onQuery,
            onPick = { option -> state.results.firstOrNull { it.id == option.id }?.let(actions.onPick) },
            organizationName = state::organizationName,
            // The step sits on the gray sheet, not on a white card.
            onSurface = false,
        )
        if (state.more) Note(Texts.Branches.more)
    }
}

@Composable
private fun Waiting() {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        KeelSpinner(loading = true, color = KeelTheme.colors.actionPrimary.color, size = 32.dp, strokeWidth = 3.dp)
    }
}

@Composable
private fun Note(text: String) = Text(text, style = KeelTheme.typography.bodyMedium, color = KeelTheme.colors.textSecondary.color)
