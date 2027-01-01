package dev.keel.feature.profile.impl.ui

import dev.keel.foundation.common.Texts
import dev.keel.feature.profile.impl.presentation.HiddenContentViewModel
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.keel.foundation.designsystem.component.KeelDivider
import dev.keel.foundation.designsystem.component.KeelListRow
import dev.keel.foundation.designsystem.component.KeelPanel
import dev.keel.foundation.designsystem.component.KeelTopBar
import dev.keel.foundation.designsystem.layout.contentWidth
import dev.keel.foundation.designsystem.model.TopBarModel
import dev.keel.foundation.designsystem.motion.appearIn
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.model.ContentKind
import dev.keel.foundation.navigation.screenDesign
import dev.keel.feature.profile.api.HiddenContentActions
import dev.keel.feature.profile.api.HiddenContentDesign
import dev.keel.feature.profile.api.HiddenContentState
import dev.zacsweers.metrox.viewmodel.metroViewModel

/**
 * Profile › Hidden content: the people whose posts they hid (by how they sign, with no more data) and what they reported,
 * each with "See again".
 */
@Composable
internal fun HiddenContentScreen(onBack: () -> Unit, viewModel: HiddenContentViewModel = metroViewModel()) {
    val hidden by viewModel.hidden.collectAsStateWithLifecycle()
    val state = HiddenContentState(hidden)
    val actions = HiddenContentActions(onBack = onBack, onShowAuthor = viewModel::showAuthor, onShowItem = viewModel::showItem)
    screenDesign<HiddenContentDesign>()?.Content(state, actions) ?: HiddenContentList(state, actions)
}

/** The base's Hidden content. A project can bring its own (`HiddenContentDesign`). */
@Composable
internal fun HiddenContentList(state: HiddenContentState, actions: HiddenContentActions) {
    val hidden = state.hidden
    val colors = KeelTheme.colors
    Scaffold(
        topBar = { KeelTopBar(TopBarModel(title = Texts.Profile.Hidden.title, showBack = true), onBack = actions.onBack) },
        containerColor = colors.background.color,
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().contentWidth().testTag("hidden.list"),
            contentPadding = PaddingValues(
                start = Spacing.m,
                end = Spacing.m,
                top = padding.calculateTopPadding() + Spacing.m,
                bottom = padding.calculateBottomPadding() + Spacing.l,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            item(key = "nota") {
                Text(
                    if (hidden.isEmpty) {
                        Texts.Profile.Hidden.empty
                    } else {
                        Texts.Profile.Hidden.note
                    },
                    style = KeelTheme.typography.bodyMedium,
                    color = colors.textSecondary.color,
                )
            }
            if (hidden.authors.isNotEmpty()) {
                item(key = "personas-titulo") { SectionTitle(Texts.Profile.Hidden.people) }
                item(key = "personas") {
                    KeelPanel(Modifier.appearIn(0)) {
                        hidden.authors.forEachIndexed { i, a ->
                            if (i > 0) KeelDivider()
                            ShowAgainRow(a.label.ifBlank { Texts.Common.noName }, a.from.ifBlank { null }?.let { Texts.Profile.Hidden.postedBy(it) }, tag = "hidden.restore-person") { actions.onShowAuthor(a.uid) }
                        }
                    }
                }
            }
            if (hidden.items.isNotEmpty()) {
                item(key = "reportado-titulo") { SectionTitle(Texts.Profile.Hidden.reported) }
                item(key = "reportado") {
                    KeelPanel(Modifier.appearIn(1)) {
                        hidden.items.forEachIndexed { i, it ->
                            if (i > 0) KeelDivider()
                            ShowAgainRow(it.title, contentKindLabel(it.kind), tag = "hidden.restore-content") { actions.onShowItem(it.path) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) = Text(text, style = KeelTheme.text.sectionTitle, color = KeelTheme.colors.textPrimary.color)

@Composable
private fun ShowAgainRow(title: String, subtitle: String?, tag: String, onShow: () -> Unit) = KeelListRow(
    title = title,
    subtitle = subtitle,
    contentPadding = PaddingValues(vertical = 12.dp),
    trailing = { TextButton(onClick = onShow, modifier = Modifier.testTag(tag)) { Text(Texts.Profile.Hidden.showAgain) } },
)

internal fun contentKindLabel(kind: String): String? = when (kind) {
    ContentKind.NOTICE -> Texts.Profile.Hidden.notice
    else -> null
}
