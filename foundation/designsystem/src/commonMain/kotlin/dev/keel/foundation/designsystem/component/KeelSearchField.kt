package dev.keel.foundation.designsystem.component

import dev.keel.foundation.common.Texts
import dev.keel.foundation.common.attempt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.motion.popIn
import dev.keel.foundation.designsystem.motion.rememberSmooth
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color

/** An action inside the search field, on the right ("Near you"): its text, its [KeelIcons] icon and what it does. */
data class SearchFieldAction(
    val label: String,
    val icon: String?,
    /** Only the icon (with [label] for the screen reader): the number pad. With typed text it gives its place to the ×. */
    val iconOnly: Boolean = false,
    val testTag: String = "",
    val onClick: () -> Unit,
)

/** The border at rest: it stands out from the background (3:1), not only when touched. */
private const val RestBorderAlpha = 0.72f

/**
 * The app's search field: everything that searches or filters uses this piece (Search, All, a directory,
 * choosing a branch). To type a piece of data (a title, a name) use
 * [KeelTextField].
 *
 * - 44-high pill with a magnifier and a hint ([placeholder]) that goes away when typing; there is no floating label. For a screen
 *   reader the hint is the field's name, also with text.
 * - With text an × appears (comes in with `popIn`) and clears without losing focus. The "Search" key closes the keyboard and calls
 *   [onSearch].
 * - At rest it has a gray border that stands out from the background; when touched it changes to the brand color with a short fade
 *   (`rememberSmooth`); without motion, it changes instantly.
 * - [onBrand]: goes over the brand blue ([KeelSearchScaffold]): taller, white and with the action in gold.
 * - [onSurface]: goes on top of something white (a sheet, a card) and fills with gray instead of white.
 * - [action]: an action of its own on the right, instead of a loose chip.
 * - [autoFocus]: the keyboard comes up on its own (Search).
 */
@Composable
fun KeelSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSurface: Boolean = false,
    onBrand: Boolean = false,
    autoFocus: Boolean = false,
    action: SearchFieldAction? = null,
    focusRequester: FocusRequester? = null,
    onFocus: (Boolean) -> Unit = {},
    onSearch: () -> Unit = {},
) {
    val colors = KeelTheme.colors
    val shape = RoundedCornerShape(percent = 50)
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val ring = rememberSmooth(if (focused) 1f else 0f)
    val focusManager = LocalFocusManager.current
    val focus = focusRequester ?: remember { FocusRequester() }
    val currentOnFocus by rememberUpdatedState(onFocus)
    LaunchedEffect(focused) { currentOnFocus(focused) }
    val text = rememberSyncedText(value, onValueChange)
    val shownAction = action?.takeUnless { it.iconOnly && value.isNotEmpty() }
    // In dark the brand and the surface are the same blue: there the field is filled and has a border, or it would not be seen.
    val blends = onBrand && colors.surface == colors.brand
    val filled = onSurface || blends
    val rest = if (onBrand && !blends) Color.Transparent else colors.textSecondary.color.copy(alpha = RestBorderAlpha)
    val active = if (onBrand) colors.brandAccent.color else colors.actionPrimary.color
    if (autoFocus) LaunchedEffect(Unit) { attempt { focus.requestFocus() } }
    Row(
        modifier
            .fillMaxWidth()
            .height(if (onBrand) SearchFieldOnBrandHeight else 44.dp)
            .clip(shape)
            .background(if (filled) colors.surfaceSecondary.color else colors.surface.color)
            .border((1f + ring).dp, lerp(rest, active, ring), shape)
            .padding(start = if (onBrand) 18.dp else 14.dp, end = if (shownAction != null && !onBrand) Spacing.s + 4.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Icon(Icons.Filled.Search, contentDescription = null, tint = if (onBrand) colors.actionPrimary.color else colors.textSecondary.color, modifier = Modifier.size(if (onBrand) 24.dp else 20.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(placeholder, style = KeelTheme.typography.bodyLarge, color = colors.textSecondary.color, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.semantics { hideFromAccessibility() })
            }
            BasicTextField(
                // With its cursor: on iOS, a text that came back late from the ViewModel made typing go backwards (SyncedText).
                value = text.field,
                onValueChange = text::update,
                singleLine = true,
                textStyle = KeelTheme.typography.bodyLarge.copy(color = colors.textPrimary.color),
                cursorBrush = SolidColor(colors.actionPrimary.color),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus(); onSearch() }),
                interactionSource = interaction,
                modifier = Modifier.fillMaxWidth().focusRequester(focus).semantics { contentDescription = placeholder },
            )
        }
        if (value.isNotEmpty()) {
            Box(
                Modifier.popIn().size(28.dp).clip(CircleShape)
                    .background(if (filled) colors.surface.color else colors.surfaceSecondary.color)
                    .clickable(role = Role.Button, onClickLabel = Texts.Design.clear) { onValueChange("") },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Close, contentDescription = Texts.Design.clear, tint = colors.textSecondary.color, modifier = Modifier.size(16.dp))
            }
        }
        if (shownAction != null) {
            val icon = shownAction.icon?.let { KeelIcons.named(it) }
            val content = if (onBrand) colors.onBrandAccent.color else colors.actionPrimary.color
            Row(
                Modifier
                    .then(if (shownAction.testTag.isNotEmpty()) Modifier.testTag(shownAction.testTag) else Modifier)
                    .then(if (onBrand) Modifier.height(40.dp).clip(shape).background(colors.brandAccent.color) else Modifier.clip(RoundedCornerShape(12.dp)))
                    .clickable(role = Role.Button, onClick = shownAction.onClick)
                    .then(
                        when {
                            shownAction.iconOnly -> Modifier.size(40.dp)
                            onBrand -> Modifier.padding(horizontal = Spacing.m)
                            else -> Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                        },
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            ) {
                if (icon != null && (shownAction.iconOnly || !onBrand)) {
                    Icon(icon, contentDescription = shownAction.label.takeIf { shownAction.iconOnly }, tint = content, modifier = Modifier.size(if (shownAction.iconOnly) 20.dp else 16.dp))
                }
                if (!shownAction.iconOnly) Text(shownAction.label, style = KeelTheme.typography.labelLarge, color = content, maxLines = 1)
            }
        }
    }
}

/** The search field's height over the brand blue. */
internal val SearchFieldOnBrandHeight = 52.dp
