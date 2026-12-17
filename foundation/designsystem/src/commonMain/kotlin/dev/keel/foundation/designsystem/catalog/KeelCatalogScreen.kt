package dev.keel.foundation.designsystem.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import dev.keel.foundation.designsystem.component.KeelTopBar
import dev.keel.foundation.designsystem.model.TopBarModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color

/** The catalog on screen ([KeelCatalog]), by group: to see what the design system offers with the project's theme. */
@Composable
fun KeelCatalogScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    Column(modifier.fillMaxSize().background(colors.background.color).statusBarsPadding().navigationBarsPadding().testTag("catalog")) {
        KeelTopBar(TopBarModel("Components", showBack = true), onBack = onBack)
        KeelCatalogList(Modifier.fillMaxSize())
    }
}

/** Just the list of samples, by group: to put inside another screen (the debug menu). */
@Composable
fun KeelCatalogList(modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    LazyColumn(
        contentPadding = PaddingValues(Spacing.m),
        verticalArrangement = Arrangement.spacedBy(Spacing.m),
        modifier = modifier.testTag("catalog-list"),
    ) {
        KeelCatalog.groupBy { it.group }.forEach { (group, entries) ->
            item(key = "group-$group") {
                Text(group, style = KeelTheme.typography.headlineMedium, color = colors.textPrimary.color)
            }
            entries.forEach { entry ->
                item(key = entry.id) { CatalogSample(entry) }
            }
        }
    }
}

/** A sample with its name above it. */
@Composable
fun CatalogSample(entry: CatalogEntry, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text(entry.title, style = KeelTheme.typography.labelLarge, color = KeelTheme.colors.textSecondary.color)
        entry.content()
    }
}
