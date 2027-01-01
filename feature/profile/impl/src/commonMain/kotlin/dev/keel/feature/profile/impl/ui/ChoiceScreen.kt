package dev.keel.feature.profile.impl.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import dev.keel.feature.profile.api.ChoiceActions
import dev.keel.feature.profile.api.ChoiceDesign
import dev.keel.feature.profile.api.ChoiceState
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.component.KeelButton
import dev.keel.foundation.designsystem.component.KeelDivider
import dev.keel.foundation.designsystem.component.KeelListRow
import dev.keel.foundation.designsystem.component.KeelPanel
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.navigation.screenDesign

/** A setting with several options (appearance, animations, language): the project's [ChoiceDesign] or the base's. */
@Composable
internal fun ChoiceScreen(state: ChoiceState, actions: ChoiceActions) {
    screenDesign<ChoiceDesign>()?.Content(state, actions) ?: ChoiceContent(state, actions)
}

/** The base's. Each option carries a stable id for end-to-end tests: `<step id>.<option>` (`apariencia.light`). */
@Composable
private fun ChoiceContent(state: ChoiceState, actions: ChoiceActions) {
    val colors = KeelTheme.colors
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.m, vertical = Spacing.s),
            verticalArrangement = Arrangement.spacedBy(Spacing.l),
        ) {
            Column(Modifier.padding(horizontal = Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                Text(state.title, style = KeelTheme.typography.headlineMedium, color = colors.textPrimary.color)
                Text(state.text, style = KeelTheme.typography.bodyLarge, color = colors.textSecondary.color)
            }
            KeelPanel(modifier = Modifier.fillMaxWidth()) {
                state.options.forEachIndexed { i, option ->
                    if (i > 0) KeelDivider()
                    KeelListRow(
                        title = option.title,
                        subtitle = option.detail,
                        onClick = { actions.onChoose(option) },
                        modifier = Modifier.testTag("${state.id}.${option.id}"),
                        contentPadding = PaddingValues(vertical = Spacing.s),
                        trailing = {
                            RadioButton(
                                selected = option.selected,
                                onClick = { actions.onChoose(option) },
                                colors = RadioButtonDefaults.colors(selectedColor = colors.actionPrimary.color, unselectedColor = colors.border.color),
                            )
                        },
                    )
                }
            }
            state.note?.let {
                Text(it, style = KeelTheme.typography.bodySmall, color = colors.textSecondary.color, modifier = Modifier.padding(horizontal = Spacing.s))
            }
        }
        KeelButton(ButtonModel(Texts.Common.done), onClick = actions.onDone, modifier = Modifier.padding(Spacing.m))
    }
}
