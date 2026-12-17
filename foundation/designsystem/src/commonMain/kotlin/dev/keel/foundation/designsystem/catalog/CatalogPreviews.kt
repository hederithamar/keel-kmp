package dev.keel.foundation.designsystem.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import org.jetbrains.compose.ui.tooling.preview.Preview

/**
 * A preview frame: the Keel theme, light or dark, over the app background and at phone width.
 * Use it in the previews of your screens: `@Preview @Composable private fun XPreview() = KeelPreview { X() }`.
 */
@Composable
fun KeelPreview(modifier: Modifier = Modifier, dark: Boolean = false, content: @Composable () -> Unit) {
    KeelTheme(darkTheme = dark) {
        Column(
            modifier.width(390.dp).background(KeelTheme.colors.background.color).padding(Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) { content() }
    }
}

/** A whole catalog group. */
@Composable
private fun GroupPreview(group: String, dark: Boolean) = KeelPreview(dark = dark) {
    KeelCatalog.filter { it.group == group }.forEach { CatalogSample(it) }
}

@Preview @Composable private fun ActionsLightPreview() = GroupPreview("Actions", dark = false)

@Preview @Composable private fun ActionsDarkPreview() = GroupPreview("Actions", dark = true)

@Preview @Composable private fun InputsLightPreview() = GroupPreview("Inputs", dark = false)

@Preview @Composable private fun InputsDarkPreview() = GroupPreview("Inputs", dark = true)

@Preview @Composable private fun ContentLightPreview() = GroupPreview("Content", dark = false)

@Preview @Composable private fun ContentDarkPreview() = GroupPreview("Content", dark = true)

@Preview @Composable private fun StateLightPreview() = GroupPreview("State", dark = false)

@Preview @Composable private fun StateDarkPreview() = GroupPreview("State", dark = true)

@Preview @Composable private fun StructureLightPreview() = GroupPreview("Structure", dark = false)

@Preview @Composable private fun StructureDarkPreview() = GroupPreview("Structure", dark = true)
