package dev.keel.foundation.dashboard

import dev.keel.foundation.designsystem.motion.keelSharedBounds
import dev.keel.foundation.designsystem.component.KeelHubMorphBar
import dev.keel.foundation.designsystem.component.KeelHubTopBar
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.keel.foundation.designsystem.layout.KeelContentWidth
import dev.keel.foundation.designsystem.layout.contentInset
import dev.keel.foundation.model.ActionUri
import dev.keel.foundation.designsystem.model.HubNavItemModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.zacsweers.metrox.viewmodel.metroViewModel

/**
 * The hub's top bar for destinations that are not server screens (a feature's own home, a catalog), the same as home's: the
 * title, the bell and your avatar, and below them the segments with [selected]; scrolling down ([compact], which follows the
 * finger: [KeelHubMorphBar]), a single row with the segments, the bell and the avatar. Home sends `home`; the current
 * destination calls [onSelect] (e.g. back to the top); the others, their action. On a search cover it goes in
 * `KeelSearchScaffold(bar = …)`, with [overMedia] at 1.
 */
@Composable
fun HubNavHeader(
    selected: String,
    onAction: (String) -> Unit,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    /** 1 = over a dark cover (transparent); 0 = solid bar. */
    overMedia: () -> Float = { 0f },
    /** How much the bar has rearranged: 0 = the title on top and the segments below; 1 = a single row. */
    compact: () -> Float = { 1f },
    viewModel: AppNavViewModel = metroViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = KeelTheme.colors
    val inset = contentInset(KeelContentWidth.Wide)
    val home = state.nav.firstOrNull()?.id
    val over = overMedia()
    val onNav: (HubNavItemModel) -> Unit = { item ->
        when (item.id) {
            selected -> onSelect()
            home -> onAction(ActionUri.HOME)
            else -> item.action?.let(onAction)
        }
    }
    val openTitle = state.titleAction?.let { action -> { onAction(action) } }
    val inbox = state.inbox?.let { (action, _) -> { onAction(action) } }
    // Between segments the bar stays still: only the content changes.
    Column(modifier.keelSharedBounds(HUB_BAR_KEY.takeIf { state.nav.size >= MIN_NAV }).fillMaxWidth().background(colors.background.color.copy(alpha = 1f - over))) {
        if (state.nav.size >= MIN_NAV) {
            // Scrolling down, the bar rearranges following the finger until it is a single row (KeelHubMorphBar).
            KeelHubMorphBar(
                title = state.title,
                items = state.nav,
                selectedId = selected,
                userName = state.userName,
                onTitleClick = openTitle,
                onSelect = onNav,
                onProfileClick = { onAction(ActionUri.PROFILE) },
                progress = compact,
                overMedia = over,
                onInboxClick = inbox,
                unread = state.inbox?.second ?: 0,
                inboxKey = state.inbox?.first,
                profileNews = state.profileNews,
                onSearchClick = { onAction(ActionUri.SEARCH) },
                modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = inset),
            )
        } else {
            KeelHubTopBar(
                title = state.title,
                userName = state.userName,
                onTitleClick = openTitle,
                onProfileClick = { onAction(ActionUri.PROFILE) },
                overMedia = over,
                onInboxClick = inbox,
                unread = state.inbox?.second ?: 0,
                inboxKey = state.inbox?.first,
                profileNews = state.profileNews,
                onSearchClick = { onAction(ActionUri.SEARCH) },
                modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = inset, vertical = Spacing.xs),
            )
        }
        if (over < 1f) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border.color.copy(alpha = 1f - over)))
    }
}

/** The id of the hub destination [action] opens right now, or null if it is not one (it changes when a section is hidden). */
@Composable
fun rememberHubDestination(action: String, viewModel: AppNavViewModel = metroViewModel()): String? {
    val state by viewModel.state.collectAsStateWithLifecycle()
    return state.destinationOf(action)
}
