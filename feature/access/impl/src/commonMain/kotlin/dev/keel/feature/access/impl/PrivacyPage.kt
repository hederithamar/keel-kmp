package dev.keel.feature.access.impl

import dev.keel.foundation.common.Texts

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.component.KeelButton
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.model.ButtonStyle
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.onboarding.OnboardingPage
import dev.keel.foundation.designsystem.component.KeelTypeRowCard
import dev.keel.foundation.designsystem.component.KeelTileRowDivider
import dev.keel.foundation.designsystem.component.KeelSheetLabel
import dev.keel.foundation.designsystem.component.MOTIF_DOTS
import dev.keel.feature.access.api.PrivacyActions
import dev.keel.foundation.designsystem.motion.appearIn
import dev.keel.feature.access.api.PrivacyState

/** The base's privacy notice. A project can bring its own (`PrivacyDesign`). */
@Composable
internal fun PrivacyPage(state: PrivacyState, actions: PrivacyActions) {
    val colors = KeelTheme.colors
    var full by rememberSaveable { mutableStateOf(false) }
    // What we do with your data in a card (the summary), the project's own part, and the checkbox.
    OnboardingPage(
        eyebrow = Texts.Access.Privacy.eyebrow,
        title = Texts.Access.Privacy.title,
        detail = Texts.Access.Privacy.detail,
        motif = MOTIF_DOTS,
        bottom = {
            KeelButton(ButtonModel(Texts.Access.Privacy.accept, enabled = state.accepted, loading = state.working), onClick = actions.onAccept)
            KeelButton(ButtonModel(Texts.Access.Privacy.decline, style = ButtonStyle.Text), onClick = actions.onDecline)
        },
    ) {
        KeelTypeRowCard {
            state.summary.forEachIndexed { i, line ->
                if (i > 0) KeelTileRowDivider(withTile = false)
                Text(line, style = KeelTheme.typography.bodyMedium, color = colors.textPrimary.color, modifier = Modifier.padding(horizontal = Spacing.m, vertical = Spacing.s + Spacing.xs))
            }
        }
        if (state.notes.isNotEmpty()) KeelSheetLabel(Texts.Access.Privacy.also)
        state.notes.forEach { line -> Text(line, style = KeelTheme.typography.bodySmall, color = colors.textSecondary.color) }
        Text(
            if (full) Texts.Access.Privacy.hideFull else Texts.Access.Privacy.readFull,
            style = KeelTheme.typography.labelLarge,
            color = colors.actionPrimary.color,
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { full = !full }.padding(vertical = Spacing.s),
        )
        if (full) Text(state.full, style = KeelTheme.typography.bodySmall, color = colors.textSecondary.color, modifier = Modifier.appearIn())
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = actions.onToggle),
            verticalAlignment = Alignment.Top,
        ) {
            Checkbox(state.accepted, onCheckedChange = { actions.onToggle() }, colors = CheckboxDefaults.colors(checkedColor = colors.actionPrimary.color))
            Text(
                Texts.Access.Privacy.agree,
                style = KeelTheme.typography.bodyMedium,
                color = colors.textPrimary.color,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
        state.error?.let { Text(it, style = KeelTheme.typography.bodySmall, color = colors.error.color) }
    }
}
