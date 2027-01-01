package dev.keel.feature.profile.impl.ui

import dev.keel.foundation.common.Texts
import dev.keel.feature.profile.impl.presentation.WhatsNewViewModel
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.keel.foundation.designsystem.component.KeelTopBar
import dev.keel.foundation.designsystem.layout.contentWidth
import dev.keel.foundation.designsystem.model.TopBarModel
import dev.keel.foundation.designsystem.motion.appearIn
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.onboarding.tips.WhatsNewItem
import dev.keel.foundation.designsystem.component.KeelIcons
import dev.keel.foundation.designsystem.component.KeelPanel
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.border
import androidx.compose.ui.text.style.TextOverflow
import dev.keel.foundation.navigation.screenDesign
import dev.keel.feature.profile.api.WhatsNewActions
import dev.keel.feature.profile.api.WhatsNewDesign
import dev.keel.feature.profile.api.WhatsNewState
import dev.zacsweers.metrox.viewmodel.metroViewModel

private enum class Filter {
    All, Features, Content;

    val label: String
        get() = when (this) {
            All -> Texts.Profile.News.filterAll
            Features -> Texts.Profile.News.filterFeatures
            Content -> Texts.Profile.News.filterContent
        }
}

/**
 * Profile › What's new: the new features and the new content
 * current, grouped by "This week" and each month. An unseen feature goes on a card with its icon, the label and a
 * button with a verb; once seen, compact. The content of each group goes together in a panel, one row per item. Filters
 * All · Features · Content only if there are both. Each item opens its own with [onAction].
 */
@Composable
internal fun WhatsNewScreen(onBack: () -> Unit, onAction: (String) -> Unit, viewModel: WhatsNewViewModel = metroViewModel()) {
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }
    DisposableEffect(Unit) { onDispose { viewModel.seen() } }
    val state = WhatsNewState(groups)
    val actions = WhatsNewActions(onBack = onBack, onOpen = onAction)
    screenDesign<WhatsNewDesign>()?.Content(state, actions) ?: WhatsNewContent(state, actions)
}

/** The base's What's new. A project can bring its own (`WhatsNewDesign`). */
@Composable
private fun WhatsNewContent(state: WhatsNewState, actions: WhatsNewActions) {
    val groups = state.groups
    val colors = KeelTheme.colors
    var filter by remember { mutableStateOf(Filter.All) }
    val all = groups.orEmpty()
    val both = all.any { it.features.isNotEmpty() } && all.any { it.content.isNotEmpty() }
    val shown = all.map { g ->
        g.copy(
            features = if (filter == Filter.Content) emptyList() else g.features,
            content = if (filter == Filter.Features) emptyList() else g.content,
        )
    }.filter { it.features.isNotEmpty() || it.content.isNotEmpty() }
    Scaffold(
        topBar = { KeelTopBar(TopBarModel(title = Texts.Common.whatsNew, showBack = true), onBack = actions.onBack) },
        containerColor = colors.background.color,
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().contentWidth(),
            contentPadding = PaddingValues(
                start = Spacing.m,
                end = Spacing.m,
                top = padding.calculateTopPadding() + Spacing.s,
                bottom = padding.calculateBottomPadding() + Spacing.l,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            if (groups?.isEmpty() == true) item(key = "empty") { Empty(onOpenHome = { actions.onOpen(dev.keel.foundation.model.ActionUri.HOME) }) }
            if (both) item(key = "filters") {
                Row(Modifier.padding(bottom = Spacing.xs), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    Filter.entries.forEach { f -> FilterChip(f.label, selected = f == filter) { filter = f } }
                }
            }
            var index = 0
            shown.forEach { group ->
                item(key = "g:${group.label}") {
                    Text(
                        group.label.uppercase(),
                        style = KeelTheme.text.eyebrow,
                        color = colors.textAccent.color,
                        modifier = Modifier.padding(start = Spacing.xs, top = Spacing.s),
                    )
                }
                group.features.forEach { item ->
                    val i = index++
                    item(key = item.news.id) {
                        val open = item.news.action?.let { a -> { actions.onOpen(a) } }
                        if (item.unseen) FeatureCard(item, open, Modifier.appearIn(i)) else SeenRow(item, open, Modifier.appearIn(i))
                    }
                }
                if (group.content.isNotEmpty()) {
                    val i = index++
                    item(key = "c:${group.label}") { ContentPanel(group.content, actions.onOpen, Modifier.appearIn(i)) }
                }
            }
            if (shown.isNotEmpty()) item(key = "note") {
                Text(
                    Texts.Profile.News.note,
                    style = KeelTheme.typography.bodySmall,
                    color = colors.textSecondary.color,
                    modifier = Modifier.padding(top = Spacing.xs, start = Spacing.xs),
                )
            }
        }
    }
}

@Composable
private fun FilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = KeelTheme.colors
    Text(
        label,
        style = KeelTheme.typography.labelLarge,
        color = if (selected) colors.onBrand.color else colors.textPrimary.color,
        modifier = Modifier.clip(RoundedCornerShape(50))
            .background(if (selected) colors.brand.color else colors.surface.color)
            .then(if (selected) Modifier else Modifier.border(1.dp, colors.border.color, RoundedCornerShape(50)))
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    )
}

/** The icon of a news item in its colored box. */
@Composable
private fun IconTile(icon: String?, size: Int = 44) {
    val colors = KeelTheme.colors
    Box(Modifier.size(size.dp).clip(RoundedCornerShape(12.dp)).background(colors.surfaceSecondary.color), contentAlignment = Alignment.Center) {
        Icon(icon?.let(KeelIcons::named) ?: KeelIcons.Gift, contentDescription = null, tint = colors.brand.color, modifier = Modifier.size((size / 2).dp))
    }
}

/** An unseen new feature: icon, "New feature" and date, title, text and its button with a verb. */
@Composable
private fun FeatureCard(item: WhatsNewItem, onOpen: (() -> Unit)?, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    val news = item.news
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(KeelTheme.shapes.large.dp)).background(colors.surface.color)
            .then(if (onOpen != null) Modifier.clickable(role = Role.Button, onClick = onOpen) else Modifier)
            .padding(Spacing.m),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTile(news.icon)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    Text(
                        Texts.Profile.News.newFeature,
                        style = KeelTheme.text.eyebrow,
                        color = colors.textPrimary.color,
                        modifier = Modifier.background(colors.surfaceSecondary.color, RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                    Text(news.dateLabel.orEmpty().lowercase(), style = KeelTheme.typography.labelSmall, color = colors.textAccent.color, modifier = Modifier.weight(1f))
                    if (item.unseen) Box(Modifier.size(10.dp).background(colors.error.color, CircleShape))
                }
                Text(news.title, style = KeelTheme.typography.titleMedium, color = colors.textPrimary.color)
                Text(news.text, style = KeelTheme.typography.bodyMedium, color = colors.textSecondary.color)
            }
        }
        if (onOpen != null) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border.color))
            Text("${news.button ?: Texts.Profile.News.see} ›", style = KeelTheme.typography.labelLarge, color = colors.actionPrimary.color)
        }
    }
}

/** An already seen feature: compact, in its month. */
@Composable
private fun SeenRow(item: WhatsNewItem, onOpen: (() -> Unit)?, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    val news = item.news
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(KeelTheme.shapes.large.dp)).background(colors.surface.color)
            .then(if (onOpen != null) Modifier.clickable(role = Role.Button, onClick = onOpen) else Modifier)
            .padding(Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconTile(news.icon, size = 40)
        Column(Modifier.weight(1f)) {
            Text(news.dateLabel.orEmpty().lowercase(), style = KeelTheme.typography.labelSmall, color = colors.textAccent.color)
            Text(news.title, style = KeelTheme.typography.titleSmall, color = colors.textPrimary.color)
            Text(news.text, style = KeelTheme.typography.bodySmall, color = colors.textSecondary.color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (onOpen != null) Text("›", style = KeelTheme.typography.titleMedium, color = colors.textSecondary.color)
    }
}

/** The new content of a group: "New content" and a row per item. */
@Composable
private fun ContentPanel(items: List<WhatsNewItem>, onAction: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    KeelPanel(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                Texts.Profile.News.newContent,
                style = KeelTheme.text.eyebrow,
                color = colors.textAccent.color,
                modifier = Modifier.background(colors.surfaceSecondary.color, RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 2.dp),
            )
            Box(Modifier.weight(1f))
            if (items.any { it.unseen }) Box(Modifier.size(10.dp).background(colors.error.color, CircleShape))
        }
        items.forEach { item ->
            val news = item.news
            Row(
                Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(12.dp))
                    .then(news.action?.let { a -> Modifier.clickable(role = Role.Button) { onAction(a) } } ?: Modifier)
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                IconTile(news.icon, size = 40)
                Column(Modifier.weight(1f)) {
                    Text(news.title, style = KeelTheme.typography.titleSmall, color = colors.textPrimary.color, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(news.text, style = KeelTheme.typography.bodySmall, color = colors.textSecondary.color, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text("›", style = KeelTheme.typography.titleMedium, color = colors.textSecondary.color)
            }
        }
    }
}

/** No news: "You are all caught up". */
@Composable
private fun Empty(onOpenHome: () -> Unit) {
    val colors = KeelTheme.colors
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(KeelTheme.shapes.large.dp)).background(colors.surface.color).padding(Spacing.l),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Box(Modifier.size(64.dp).clip(CircleShape).background(colors.surfaceSecondary.color), contentAlignment = Alignment.Center) {
            Icon(KeelIcons.Gift, contentDescription = null, tint = colors.brand.color, modifier = Modifier.size(28.dp))
        }
        Text(Texts.Profile.News.upToDate, style = KeelTheme.typography.titleMedium, color = colors.textPrimary.color)
        Text(
            Texts.Profile.News.emptyText,
            style = KeelTheme.typography.bodyMedium,
            color = colors.textSecondary.color,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Text(
            Texts.Profile.News.goHome,
            style = KeelTheme.typography.labelLarge,
            color = colors.actionPrimary.color,
            modifier = Modifier.clip(RoundedCornerShape(50)).background(colors.surfaceSecondary.color).clickable(onClick = onOpenHome)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}
