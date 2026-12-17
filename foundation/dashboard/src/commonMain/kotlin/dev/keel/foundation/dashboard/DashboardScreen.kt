@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package dev.keel.foundation.dashboard

import dev.keel.foundation.designsystem.layout.ScrollToTopEffect
import dev.keel.foundation.common.Texts
import dev.keel.foundation.common.attempt
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.keel.foundation.designsystem.layout.hideKeyboardOnDrag
import dev.keel.foundation.designsystem.component.KeelButton
import dev.keel.foundation.designsystem.component.KeelHero
import dev.keel.foundation.designsystem.component.KeelSearchField
import dev.keel.foundation.designsystem.component.KeelSkeleton
import dev.keel.foundation.designsystem.component.KeelTopBar
import dev.keel.foundation.designsystem.layout.KeelContentWidth
import dev.keel.foundation.designsystem.layout.contentInset
import dev.keel.foundation.model.ActionUri
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.model.ButtonStyle
import dev.keel.foundation.designsystem.model.TopBarAction
import dev.keel.foundation.designsystem.model.TopBarModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.sdui.home.HomeSection
import dev.keel.foundation.sdui.home.InfoRowSection
import dev.keel.foundation.sdui.home.TileGridSection
import dev.keel.foundation.sdui.render.homeSections
import dev.keel.foundation.sdui.render.sectionSkeletons
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.launch

/**
 * A feature's home built by the server. The feature only registers its route:
 * ```
 * screen<CatalogRoute> { DashboardScreen("catalogo", onBack, onOpenProfile) }
 * ```
 * Actions: [onAction] first receives each opaque action from the layout (e.g. "store/123") and returns true if it
 * handled it. If not: `profile` opens the profile; `vertical/{id}` goes to [onNavigate] with the vertical's route
 * (or says the app does not include it); a link (`https://`, `tel:`, `mailto:`, WhatsApp with `https://wa.me/…`)
 * is opened by the system; `screen/{id}` goes to [onOpenScreen] (a content screen, see [ContentRoute]); the rest
 * shows the "coming soon" message.
 *
 * @param onBack null when the screen is the root of its app (there is nowhere to go back to). The hub does not use it.
 * @param onNavigate null if this screen does not open verticals (its `vertical/...` actions will show "coming soon").
 */
@Composable
fun DashboardScreen(
    screenId: String,
    onBack: (() -> Unit)?,
    onOpenProfile: () -> Unit,
    onAction: (action: String) -> Boolean = { false },
    onNavigate: ((route: androidx.navigation3.runtime.NavKey) -> Unit)? = null,
    onOpenScreen: ((screenId: String) -> Unit)? = null,
    saveable: Boolean = false,
    viewModel: DashboardViewModel = metroViewModel(),
) {
    // During composition (not in an effect) so that the first frame already has the frame. load is idempotent.
    remember(viewModel, screenId) {
        viewModel.load(screenId)
        if (saveable) viewModel.enableSaving()
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current

    val handleActionFrom: (String, String) -> Unit = { action, from ->
        val verticalId = ActionUri.verticalId(action)
        val targetScreen = ActionUri.screenId(action)
        val kind = when {
            action == TopBarAction.SAVE_ID -> "save".also { viewModel.toggleSaved() }
            viewModel.slotAction(action) -> "slot"
            onAction(action) -> "custom"
            action == ActionUri.PROFILE -> "profile".also { onOpenProfile() }
            ActionUri.isExternal(action) -> {
                // With no app to open it (e.g. "tel:" on desktop) the system throws an exception.
                val opened = attempt { uriHandler.openUri(action) }.isSuccess
                if (!opened) scope.launch { snackbar.showSnackbar(Texts.Dashboard.linkFailed) }
                "external"
            }
            targetScreen != null && onOpenScreen != null -> "screen".also { onOpenScreen(targetScreen) }
            verticalId != null && onNavigate != null -> {
                val route = viewModel.routeFor(verticalId)
                if (route != null) {
                    onNavigate(route)
                } else {
                    scope.launch { snackbar.showSnackbar(Texts.Dashboard.sectionNotInApp) }
                }
                if (route != null) "vertical" else "unavailable"
            }
            else -> "unavailable".also { scope.launch { snackbar.showSnackbar(Texts.Dashboard.notInAppYet) } }
        }
        viewModel.trackAction(action, kind, from)
    }
    val handleAction: (String) -> Unit = { handleActionFrom(it, "section") }

    DashboardContent(
        state = state,
        snackbar = snackbar,
        onBack = onBack,
        onAction = handleAction,
        onSelectTab = viewModel::selectTab,
        onRetry = viewModel::refresh,
        onRefresh = viewModel::pullToRefresh,
        onActionFrom = handleActionFrom,
    )
}

@Composable
internal fun DashboardContent(
    state: DashboardUiState,
    snackbar: SnackbarHostState,
    onBack: (() -> Unit)?,
    onAction: (String) -> Unit,
    onSelectTab: (sectionId: String, tabId: String) -> Unit,
    onRetry: () -> Unit,
    onRefresh: () -> Unit = {},
    onActionFrom: (action: String, from: String) -> Unit = { action, _ -> onAction(action) },
) {
    // Pulling down checks for newly published content (and downloads it) without waiting for the check to expire.
    PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
        DashboardChrome(state, snackbar, onBack, onAction, onSelectTab, onRetry, onActionFrom)
    }
}

@Composable
private fun DashboardChrome(
    state: DashboardUiState,
    snackbar: SnackbarHostState,
    onBack: (() -> Unit)?,
    onAction: (String) -> Unit,
    onSelectTab: (sectionId: String, tabId: String) -> Unit,
    onRetry: () -> Unit,
    onActionFrom: (action: String, from: String) -> Unit,
) {
    when (val chrome = state.chrome) {
        // No chrome yet: the simple one with skeletons. A new chrome adds its branch here.
        null -> SimpleDashboard(null, state, snackbar, onBack, onAction, onSelectTab, onRetry)
        is SimpleChrome -> SimpleDashboard(chrome, state, snackbar, onBack, onAction, onSelectTab, onRetry)
        is HubChrome -> if (state.failed) {
            DashboardError(onRetry)
        } else {
            HubDashboard(chrome, state, snackbar, onAction, onSelectTab, onActionFrom = onActionFrom, onBack = onBack)
        }
    }
}

/** "Simple" chrome (secondary screens): solid top bar, optional hero and the sections below. */
@Composable
private fun SimpleDashboard(
    chrome: SimpleChrome?,
    state: DashboardUiState,
    snackbar: SnackbarHostState,
    onBack: (() -> Unit)?,
    onAction: (String) -> Unit,
    onSelectTab: (sectionId: String, tabId: String) -> Unit,
    onRetry: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    Scaffold(
        topBar = {
            KeelTopBar(
                model = TopBarModel(
                    title = chrome?.title.orEmpty(),
                    showBack = onBack != null,
                    actions = listOfNotNull(state.saved?.let { TopBarAction.save(it) }, TopBarAction.Profile),
                ),
                onBack = { onBack?.invoke() },
                onAction = { if (it == TopBarAction.Profile.id) onAction(ActionUri.PROFILE) else onAction(it) },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (state.failed) {
            DashboardError(onRetry, Modifier.padding(padding))
            return@Scaffold
        }
        val listState = androidx.compose.foundation.lazy.rememberLazyListState()
        ScrollToTopEffect(listState)
        LazyColumn(
            state = listState,
            // The bar goes as a margin and not inside the list: the filter stays pinned below it.
            modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()).hideKeyboardOnDrag(),
            contentPadding = PaddingValues(
                start = contentInset(KeelContentWidth.Wide),
                end = contentInset(KeelContentWidth.Wide),
                top = if (chrome?.filter != null && chrome.hero == null) Spacing.s else Spacing.m,
                bottom = padding.calculateBottomPadding() + Spacing.m,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            val hero = chrome?.hero
            if (hero != null) {
                item(key = "hero") { KeelHero(hero, Modifier.padding(horizontal = Spacing.m)) }
            }
            chrome?.filter?.let { placeholder ->
                stickyHeader(key = "filter") {
                    KeelSearchField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = placeholder,
                        modifier = Modifier.background(KeelTheme.colors.background.color).padding(horizontal = Spacing.m, vertical = Spacing.s),
                    )
                }
            }
            if (state.showSkeletons) {
                if (chrome == null) {
                    item(key = "skeleton:hero") {
                        KeelSkeleton(
                            Modifier.padding(horizontal = Spacing.m).fillMaxWidth().height(184.dp),
                            RoundedCornerShape(KeelTheme.shapes.large.dp),
                        )
                    }
                }
                sectionSkeletons(state.placeholder)
            } else {
                // The layout's "source" row (a link to the original page) merges with the note below: a single line
                // instead of two that say the same thing.
                val source = state.sections.firstOrNull { it.id == SOURCE_SECTION_ID } as? InfoRowSection
                val sections = if (chrome?.filter != null) filterTiles(state.sections, query) else state.sections
                if (sections.isEmpty() && query.isNotBlank()) {
                    item(key = "filter-empty") {
                        Text(
                            Texts.Dashboard.filterEmpty(query.trim()),
                            style = KeelTheme.typography.bodyMedium,
                            color = KeelTheme.colors.textSecondary.color,
                            modifier = Modifier.padding(horizontal = Spacing.m),
                        )
                    }
                }
                homeSections(
                    sections = if (source == null) sections else sections - source,
                    onAction = onAction,
                    selectedTabs = state.selectedTabs,
                    onSelectTab = onSelectTab,
                )
                // The source note goes at the end, only if the layout carries its row.
                source?.row?.action?.let { link -> item(key = "source") { SourceNote(link = link, onAction = onAction) } }
            }
        }
    }
}

/**
 * With [query], only the `tile_grid`s with tiles whose name matches (ignoring accents and case), leaving out "Lo que
 * más usas" (it would repeat); with no text, everything stays the same.
 */
internal fun filterTiles(sections: List<HomeSection>, query: String): List<HomeSection> {
    val q = fold(query.trim())
    if (q.isEmpty()) return sections
    return sections.mapNotNull { section ->
        (section as? TileGridSection)?.takeIf { !it.usage }
            ?.let { grid -> grid.copy(tiles = grid.tiles.filter { fold(it.title).contains(q) }) }
            ?.takeIf { it.tiles.isNotEmpty() }
    }
}

private fun fold(s: String): String = s.lowercase()
    .replace('á', 'a').replace('é', 'e').replace('í', 'i').replace('ó', 'o').replace('ú', 'u').replace('ü', 'u')

/** Id of the layout row that links to the original page the content comes from. */
private const val SOURCE_SECTION_ID = "fuente"

/**
 * Where the content comes from, in a line at the end that leads to the original page: "Ver original ›". Only on the
 * screens whose layout carries the [SOURCE_SECTION_ID] row (an `info_row` with the address in its `action`).
 */
@Composable
private fun SourceNote(link: String, onAction: (String) -> Unit) {
    val colors = KeelTheme.colors
    val text = buildAnnotatedString {
        withStyle(SpanStyle(color = colors.actionPrimary.color, fontWeight = FontWeight.SemiBold)) { append(Texts.Dashboard.viewOriginal) }
    }
    Text(
        text,
        style = KeelTheme.typography.bodySmall,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) { onAction(link) }
            .testTag("screen.source")
            .heightIn(min = 44.dp)
            .wrapContentHeight(Alignment.CenterVertically)
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
    )
}

@Composable
internal fun DashboardError(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(Spacing.l),
        verticalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = Texts.Dashboard.loadFailed,
            style = KeelTheme.typography.bodyLarge,
            color = KeelTheme.colors.textSecondary.color,
            textAlign = TextAlign.Center,
        )
        KeelButton(
            model = ButtonModel(text = Texts.Common.retry, style = ButtonStyle.Secondary, fullWidth = false),
            onClick = onRetry,
        )
    }
}
