package dev.keel.foundation.designsystem.component

import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.motion.bounceOn
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import dev.keel.foundation.designsystem.model.IconToken
import dev.keel.foundation.designsystem.model.TopBarModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.designsystem.token.ComponentTokens

/**
 * DS top bar. With [glass] it is glass: content marked with [glassSource]
 * looks blurred as it passes underneath (put the list behind it using the Scaffold padding
 * as contentPadding). Without [glass] it is solid.
 *
 * Actions are identified by id ([dev.keel.foundation.designsystem.model.TopBarAction.id]),
 * the same way they would arrive through SDUI.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeelTopBar(
    model: TopBarModel,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onAction: (actionId: String) -> Unit = {},
    glass: GlassState? = null,
    /** Another background for the bar (transparent over a changing background, like the streak theme). Null: the usual one. */
    containerColor: Color? = null,
    /** At the end, after the actions: what does not fit in a [TopBarAction] (the "⋯" menu for user-published content). */
    trailing: @Composable () -> Unit = {},
) {
    val tokens = ComponentTokens.topBar(KeelTheme.colors)
    val glassModifier = if (glass != null) {
        Modifier.glassEffect(glass, rememberHazeBlurStyle(KeelTheme.glass.bar))
    } else {
        Modifier
    }
    Column(modifier.then(glassModifier)) {
        TopAppBar(
            title = { Text(model.title, style = KeelTheme.typography.titleLarge) },
            navigationIcon = {
                if (model.showBack) {
                    IconButton(onClick = onBack) { Icon(IconToken.Back.imageVector, contentDescription = Texts.Common.back) }
                }
            },
            actions = {
                model.actions.forEach { action ->
                    IconButton(onClick = { onAction(action.id) }) {
                        // When the icon changes (save / remove) it bounces: you can tell it took.
                        Icon(action.icon.imageVector, contentDescription = action.contentDescription, modifier = Modifier.bounceOn(action.icon))
                    }
                }
                trailing()
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = if (glass != null) Color.Transparent else containerColor ?: tokens.container.color,
                scrolledContainerColor = if (glass != null) Color.Transparent else containerColor ?: tokens.container.color,
                titleContentColor = tokens.content.color,
                navigationIconContentColor = tokens.content.color,
                actionIconContentColor = tokens.content.color,
            ),
        )
        HorizontalDivider(color = if (glass != null) tokens.divider.color.copy(alpha = 0.5f) else tokens.divider.color)
    }
}
