package dev.keel.apps.shell

import dev.keel.foundation.common.AppIdentity
import dev.keel.foundation.common.Texts

import dev.keel.foundation.common.attempt
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.keel.foundation.content.AppUpdateState
import dev.keel.foundation.content.AppUpdates
import dev.keel.foundation.designsystem.component.KeelButton
import dev.keel.foundation.designsystem.component.KeelMarkIcon
import dev.keel.foundation.designsystem.component.KeelPanel
import dev.keel.foundation.designsystem.component.LightStatusBarIcons
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.model.ButtonStyle
import dev.keel.foundation.designsystem.motion.appearIn
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color

/**
 * What `config/app.json` says about this version ([AppUpdates]), on top of the whole app:
 * - **Mandatory update**: covers everything with "Update Keel" and the button to the store; it cannot be closed.
 * - **With a deadline**: the same screen with the date, the days left and "Later" (it comes back the next day).
 * - **New version**: a notice on top with "Update" and "Not now" (it does not come back until the next version).
 * It enters with [appearIn] (respects the motion level).
 */
@Composable
internal fun BoxScope.AppUpdateGate(updates: AppUpdates) {
    val state by updates.state.collectAsState()
    val uri = LocalUriHandler.current
    when (val s = state) {
        AppUpdateState.UpToDate -> Unit
        is AppUpdateState.Required -> UpdateScreen(
            message = s.message ?: Texts.Shell.Update.required(AppIdentity.NAME),
            onUpdate = s.storeUrl?.let { url -> { attempt { uri.openUri(url) } } },
        )
        is AppUpdateState.Upcoming -> UpdateScreen(
            message = s.message ?: Texts.Shell.Update.upcoming(s.deadline, AppIdentity.NAME),
            note = Texts.Shell.Update.daysLeft(s.daysLeft),
            onUpdate = s.storeUrl?.let { url -> { attempt { uri.openUri(url) } } },
            onLater = updates::dismiss,
        )
        is AppUpdateState.Available -> KeelPanel(
            Modifier.align(Alignment.TopCenter).windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = Spacing.m, vertical = Spacing.s).widthIn(max = 520.dp).fillMaxWidth().appearIn(0),
        ) {
            Text(Texts.Shell.Update.available(AppIdentity.NAME), style = KeelTheme.typography.titleMedium, color = KeelTheme.colors.textPrimary.color)
            Text(
                Texts.Shell.Update.availableDetail,
                style = KeelTheme.typography.bodySmall,
                color = KeelTheme.colors.textSecondary.color,
            )
            // Both the same width: KeelButton fills whatever it is given.
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s), modifier = Modifier.fillMaxWidth().padding(top = Spacing.xs)) {
                KeelButton(ButtonModel(Texts.Shell.Update.notNow, style = ButtonStyle.Secondary), onClick = updates::dismiss, modifier = Modifier.weight(1f))
                s.storeUrl?.let { url ->
                    KeelButton(ButtonModel(Texts.Shell.Update.action), onClick = { attempt { uri.openUri(url) } }, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/** "Update Keel" over the brand blue. Without [onLater] it cannot be closed (mandatory). */
@Composable
private fun UpdateScreen(message: String, onUpdate: (() -> Unit)?, note: String? = null, onLater: (() -> Unit)? = null) {
    val colors = KeelTheme.colors
    LightStatusBarIcons(enabled = true)
    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(colors.brand.color, colors.brandDeep.color)))
            // It eats the taps: what is behind cannot be used.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(Spacing.l).widthIn(max = 440.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            KeelMarkIcon(colors.brandAccent.color, Modifier.size(72.dp).appearIn(0))
            Text(
                Texts.Shell.Update.title(AppIdentity.NAME),
                style = KeelTheme.typography.headlineSmall,
                color = colors.onBrand.color,
                textAlign = TextAlign.Center,
                modifier = Modifier.appearIn(1),
            )
            Text(
                message,
                style = KeelTheme.typography.bodyMedium,
                color = colors.onBrand.color.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                modifier = Modifier.appearIn(2),
            )
            note?.let {
                Text(it.uppercase(), style = KeelTheme.text.eyebrow, color = colors.brandAccent.color, modifier = Modifier.appearIn(2))
            }
            if (onUpdate != null) {
                // Light over the blue (the primary one is blue and would not stand out).
                KeelButton(ButtonModel(Texts.Shell.Update.action, style = ButtonStyle.Secondary), onClick = onUpdate, modifier = Modifier.fillMaxWidth().appearIn(3))
            } else {
                Text(
                    Texts.Shell.Update.findInStore,
                    style = KeelTheme.typography.bodySmall,
                    color = colors.onBrand.color.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                )
            }
            onLater?.let {
                Text(
                    Texts.Shell.Update.later,
                    style = KeelTheme.typography.labelLarge,
                    color = colors.onBrand.color,
                    modifier = Modifier.clickable(onClick = it).padding(Spacing.s).appearIn(4),
                )
            }
        }
    }
}
