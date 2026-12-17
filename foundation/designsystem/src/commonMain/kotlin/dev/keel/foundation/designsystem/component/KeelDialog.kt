package dev.keel.foundation.designsystem.component

import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color

/**
 * Design system dialog on top of Material's AlertDialog: `surface`, radius 28, title in `headlineSmall`, text in
 * `bodyMedium` and text actions on the right.
 *
 * - Notice: only [confirmLabel].
 * - Confirm: [confirmLabel] and [dismissLabel].
 * - Destructive: [destructive] paints the action in `error`.
 * - With a field: whatever goes in [content], below the text.
 */
@Composable
fun KeelDialog(
    onDismiss: () -> Unit,
    confirmLabel: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    text: String? = null,
    dismissLabel: String? = null,
    destructive: Boolean = false,
    confirmEnabled: Boolean = true,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val colors = KeelTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        containerColor = colors.surface.color,
        titleContentColor = colors.textPrimary.color,
        textContentColor = colors.textSecondary.color,
        title = title?.let { { Text(it, style = KeelTheme.typography.headlineSmall) } },
        text = if (text == null && content == null) null else {
            {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    text?.let { Text(it, style = KeelTheme.typography.bodyMedium) }
                    content?.invoke(this)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = confirmEnabled, modifier = Modifier.testTag("dialog.confirm")) {
                val tint = if (destructive) colors.error.color else colors.actionPrimary.color
                Text(confirmLabel, style = KeelTheme.typography.labelLarge, color = if (confirmEnabled) tint else tint.copy(alpha = 0.38f))
            }
        },
        dismissButton = dismissLabel?.let {
            {
                TextButton(onClick = onDismiss, modifier = Modifier.testTag("dialog.cancel")) {
                    Text(it, style = KeelTheme.typography.labelLarge, color = colors.actionPrimary.color)
                }
            }
        },
    )
}
