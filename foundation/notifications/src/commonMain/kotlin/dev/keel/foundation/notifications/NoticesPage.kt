package dev.keel.foundation.notifications

import dev.keel.foundation.common.AppIdentity
import dev.keel.foundation.common.Texts

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import dev.keel.foundation.designsystem.component.KeelButton
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.model.ButtonStyle
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.component.KeelSheetLabel
import dev.keel.foundation.designsystem.component.KeelTileRow
import dev.keel.foundation.designsystem.component.MOTIF_DOTS
import dev.keel.foundation.designsystem.component.KeelTileRowDivider
import dev.keel.foundation.designsystem.component.KeelTypeRowCard
import dev.keel.foundation.designsystem.component.TileSize
import dev.keel.foundation.onboarding.OnboardingPage

/** The base's "Notices". A project can bring its own ([NoticesDesign]). */
@Composable
internal fun NoticesPage(state: NoticesState, actions: NoticesActions) {
    val colors = KeelTheme.colors
    // On the sheet: the warning if the phone has notices turned off, the three notice types with their switch and an example.
    OnboardingPage(
        eyebrow = Texts.Notifications.Step.eyebrow,
        title = Texts.Notifications.Step.title,
        detail = Texts.Notifications.Step.detail,
        motif = MOTIF_DOTS,
        bottom = {
            if (state.denied) {
                KeelButton(ButtonModel(Texts.Notifications.Step.openSettings), onClick = actions.onOpenSettings)
                KeelButton(ButtonModel(Texts.Common.done, style = ButtonStyle.Text), onClick = actions.onDone)
            } else {
                KeelButton(
                    ButtonModel(Texts.Common.save, loading = state.saving),
                    onClick = actions.onSave,
                )
            }
        },
    ) {
        if (state.denied) {
            Text(
                Texts.Notifications.Step.denied(AppIdentity.NAME),
                style = KeelTheme.typography.bodyMedium,
                color = colors.error.color,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.error.color.copy(alpha = 0.08f))
                    .border(1.dp, colors.error.color.copy(alpha = 0.25f), RoundedCornerShape(16.dp)).padding(Spacing.m),
            )
        }
        KeelTypeRowCard {
            Toggle("megaphone", Texts.Notifications.Step.general, Texts.Notifications.Step.generalDetail, state.general, actions.onGeneral)
            KeelTileRowDivider()
            Toggle("home", Texts.Notifications.Step.branch, state.branchName?.let { Texts.Notifications.Step.branchDetail(it) } ?: Texts.Notifications.Step.branchNone, state.branch, actions.onBranch)
            KeelTileRowDivider()
            Toggle("people", Texts.Notifications.Step.groups, if (!state.hasGroups) Texts.Notifications.Step.groupsNone else Texts.Notifications.Step.groupsDetail, state.groups, actions.onGroups)
        }
        if (state.failed) Text(Texts.Notifications.Step.saveFailed, style = KeelTheme.typography.bodySmall, color = colors.error.color)
        KeelSheetLabel(Texts.Notifications.Step.preview)
        SampleNotice(state.branchName)
    }
}

@Composable
private fun Toggle(icon: String, title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    KeelTileRow(title = title, icon = icon, detail = subtitle, onClick = { onChange(!checked) }) {
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** A sample notice, as it looks on the phone: from their branch if they already picked one. */
@Composable
private fun SampleNotice(branch: String?) {
    val colors = KeelTheme.colors
    KeelTypeRowCard {
        KeelTileRow(
            title = Texts.Notifications.Sample.title,
            eyebrow = Texts.Notifications.Sample.source(branch ?: AppIdentity.NAME),
            detail = Texts.Notifications.Sample.detail,
            leading = {
                Box(Modifier.size(TileSize).clip(RoundedCornerShape(9.dp)).background(colors.brand.color), contentAlignment = Alignment.Center) {
                    Text(AppIdentity.NAME.take(4), style = KeelTheme.typography.labelSmall, color = colors.brandAccent.color)
                }
            },
        )
    }
}
