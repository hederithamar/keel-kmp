package dev.keel.feature.profile.impl.ui

import dev.keel.foundation.common.Texts
import dev.keel.feature.profile.impl.presentation.SavedViewModel
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.itemsIndexed
import dev.keel.foundation.designsystem.motion.appearIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.keel.foundation.designsystem.component.KeelCard
import dev.keel.foundation.designsystem.component.KeelTopBar
import dev.keel.foundation.designsystem.layout.contentWidth
import dev.keel.foundation.designsystem.model.CardModel
import dev.keel.foundation.designsystem.model.TopBarModel
import dev.keel.foundation.designsystem.component.lockedBy
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.model.SavedItem
import dev.keel.foundation.navigation.screenDesign
import dev.keel.feature.profile.api.SavedActions
import dev.keel.feature.profile.api.SavedDesign
import dev.keel.feature.profile.api.SavedState
import dev.zacsweers.metrox.viewmodel.metroViewModel

/** Profile › Saved: saved articles, screens and courses, most recent first. Tapping one opens it. */
@Composable
internal fun SavedScreen(onBack: () -> Unit, onOpen: (SavedItem) -> Unit, viewModel: SavedViewModel = metroViewModel()) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val state = SavedState(items)
    val actions = SavedActions(onBack = onBack, onOpen = onOpen, onRemove = viewModel::remove)
    screenDesign<SavedDesign>()?.Content(state, actions) ?: SavedContent(state, actions)
}

/** The base's Saved. A project can bring its own (`SavedDesign`). */
@Composable
private fun SavedContent(state: SavedState, actions: SavedActions) {
    val items = state.items
    val colors = KeelTheme.colors
    Scaffold(
        topBar = { KeelTopBar(TopBarModel(title = Texts.Common.saved, showBack = true), onBack = actions.onBack) },
        containerColor = colors.background.color,
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().contentWidth(),
            contentPadding = PaddingValues(
                start = Spacing.m,
                end = Spacing.m,
                top = padding.calculateTopPadding() + Spacing.m,
                bottom = padding.calculateBottomPadding() + Spacing.l,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            if (items.isEmpty()) {
                item(key = "empty") {
                    Text(
                        Texts.Profile.Saved.empty,
                        style = KeelTheme.typography.bodyMedium,
                        color = colors.textSecondary.color,
                    )
                }
            }
            itemsIndexed(items, key = { _, it -> it.id }) { i, item ->
                Column(Modifier.appearIn(i)) {
                KeelCard(
                    CardModel(
                        title = item.title,
                        subtitle = listOfNotNull(kindLabel(item.kind), item.subtitle).joinToString(" · "),
                        showChevron = true,
                    ),
                    modifier = Modifier.lockedBy(item.action),
                    onClick = { actions.onOpen(item) },
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { actions.onRemove(item) }) { Text(Texts.Profile.Saved.remove) }
                }
                }
            }
        }
    }
}

internal fun kindLabel(kind: String) = when (kind) {
    SavedItem.ARTICLE -> Texts.Profile.Saved.article
    SavedItem.SCREEN -> Texts.Profile.Saved.page
    else -> null
}
