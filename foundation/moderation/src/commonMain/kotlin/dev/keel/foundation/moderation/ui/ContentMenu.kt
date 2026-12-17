package dev.keel.foundation.moderation.ui

import dev.keel.foundation.common.Texts
import dev.keel.foundation.moderation.presentation.ContentMenuState
import dev.keel.foundation.moderation.presentation.ContentMenuViewModel
import dev.keel.foundation.designsystem.motion.KeelStepTransition
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.keel.foundation.designsystem.component.KeelButton
import dev.keel.foundation.designsystem.component.KeelDialog
import dev.keel.foundation.designsystem.component.KeelIcons
import dev.keel.foundation.designsystem.component.KeelSheet
import dev.keel.foundation.designsystem.component.KeelTextField
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.model.TextFieldModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.moderation.ReportReason
import dev.keel.foundation.moderation.ReportTarget
import dev.zacsweers.metrox.viewmodel.metroViewModel

/** A screen-specific row in the "⋯" menu ("Edit", "Open in YouTube"). */
data class MenuAction(val label: String, val destructive: Boolean = false, val onClick: () -> Unit)

/**
 * The "⋯" menu for something a person published: it goes in `trailing` of `KeelTopBar`, at the end of the bar. The
 * screen's own items come first ([actions]); then "Report" and "Hide what this person publishes"; last, the
 * destructive items. Your own content is not reported; with nothing to offer, the icon does not appear.
 *
 * [onHide]: it is no longer shown to this person (they reported it or hid its publisher); the screen closes.
 */
@Composable
fun ContentMenu(
    target: ReportTarget?,
    onHide: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
    actions: List<MenuAction> = emptyList(),
    tint: androidx.compose.ui.graphics.Color? = null,
    viewModel: ContentMenuViewModel = metroViewModel(),
) {
    val colors = KeelTheme.colors
    val state by viewModel.state.collectAsStateWithLifecycle()
    var open by remember { mutableStateOf(false) }
    val reportable = target?.takeIf(viewModel::canReport)
    if (reportable != null || actions.isNotEmpty()) {
        Box(modifier) {
            IconButton(onClick = { open = true }, modifier = Modifier.testTag(tag)) {
                Icon(KeelIcons.More, contentDescription = Texts.Moderation.moreOptions, tint = tint ?: colors.textPrimary.color)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = colors.surface.color) {
                actions.filterNot { it.destructive }.forEach { MenuRow(it) { open = false } }
                if (reportable != null) {
                    MenuRow(MenuAction(Texts.Moderation.report) { viewModel.startReport(reportable) }, tag = "menu.report") { open = false }
                    if (reportable.authorUid.isNotEmpty()) {
                        MenuRow(MenuAction(Texts.Moderation.hideAuthor) { viewModel.startHide(reportable) }, tag = "menu.hide-person") { open = false }
                    }
                }
                actions.filter { it.destructive }.forEach { MenuRow(it) { open = false } }
            }
        }
    }
    if (state.reporting != null) {
        ReportSheet(
            state = state,
            onReason = viewModel::onReason,
            onNote = viewModel::onNote,
            onSend = viewModel::send,
            onDismiss = { if (viewModel.close()) onHide() },
        )
    }
    state.hiding?.let { t ->
        KeelDialog(
            onDismiss = { viewModel.close() },
            title = Texts.Moderation.Hide.title,
            text = Texts.Moderation.Hide.text(t.title, t.author),
            confirmLabel = Texts.Moderation.Hide.confirm,
            onConfirm = { viewModel.hideAuthor(); onHide() },
            dismissLabel = Texts.Common.cancel,
        )
    }
}

@Composable
private fun MenuRow(action: MenuAction, tag: String? = null, close: () -> Unit) {
    val colors = KeelTheme.colors
    DropdownMenuItem(
        text = { Text(action.label, color = if (action.destructive) colors.error.color else colors.textPrimary.color) },
        onClick = { close(); action.onClick() },
        modifier = tag?.let { Modifier.testTag(it) } ?: Modifier,
    )
}

/** The "Report" sheet: the reason, an optional note and, once sent, the thank-you with what happens next. */
@Composable
internal fun ReportSheet(
    state: ContentMenuState,
    onReason: (ReportReason) -> Unit,
    onNote: (String) -> Unit,
    onSend: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = KeelTheme.colors
    KeelSheet(onDismiss = onDismiss, title = if (state.sent) Texts.Moderation.Sheet.thanks else Texts.Moderation.report) {
        KeelStepTransition(state.sent) { sent ->
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                if (sent) {
                    Text(
                        Texts.Moderation.Sheet.reviewing,
                        style = KeelTheme.typography.bodyLarge,
                        color = colors.textPrimary.color,
                        modifier = Modifier.testTag("report.thanks").semantics { liveRegion = LiveRegionMode.Polite },
                    )
                    KeelButton(ButtonModel(Texts.Common.done), onClick = onDismiss, modifier = Modifier.padding(top = Spacing.s).testTag("report.done"))
                } else {
                    Text(
                        Texts.Moderation.Sheet.question(state.reporting?.title.orEmpty()),
                        style = KeelTheme.typography.bodyMedium,
                        color = colors.textSecondary.color,
                    )
                    Column(Modifier.selectableGroup()) {
                        ReportReason.entries.forEach { r ->
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("report.${r.id}")
                                    .selectable(selected = state.reason == r, role = Role.RadioButton, onClick = { onReason(r) }),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                            ) {
                                RadioButton(selected = state.reason == r, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = colors.actionPrimary.color, unselectedColor = colors.textSecondary.color))
                                Text(r.label, style = KeelTheme.typography.bodyLarge, color = colors.textPrimary.color)
                            }
                        }
                    }
                    KeelTextField(
                        TextFieldModel(label = Texts.Moderation.Sheet.note, value = state.note, enabled = !state.sending, multiline = true),
                        onValueChange = onNote,
                        modifier = Modifier.testTag("report.note"),
                    )
                    state.error?.let { Text(it, style = KeelTheme.typography.bodySmall, color = colors.error.color, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
                    KeelButton(
                        ButtonModel(Texts.Moderation.Sheet.send, enabled = state.reason != null, loading = state.sending),
                        onClick = onSend,
                        modifier = Modifier.padding(top = Spacing.s).testTag("report.send"),
                    )
                }
            }
        }
    }
}
