package dev.keel.foundation.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.component.GlassState
import dev.keel.foundation.designsystem.component.KeelBottomBlur
import dev.keel.foundation.designsystem.component.KeelNoticePill
import dev.keel.foundation.designsystem.component.KeelScrollToTopButton
import dev.keel.foundation.designsystem.component.KeelSearchBar
import dev.keel.foundation.designsystem.component.glassSource
import dev.keel.foundation.designsystem.component.rememberGlassState
import dev.keel.foundation.designsystem.layout.contentWidth
import dev.keel.foundation.designsystem.layout.holdsBottomSpace
import dev.keel.foundation.designsystem.model.NoticeModel
import dev.keel.foundation.designsystem.model.SearchBarModel
import dev.keel.foundation.designsystem.motion.keelSharedBounds
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import kotlinx.coroutines.launch

/**
 * What goes at the very bottom of a hub's list so that the last item does not end up under the floating bars. It
 * goes as the last element of the list of each screen that uses [HubScaffold].
 */
val HubBottomSpace = 160.dp

private val BottomBlurHeight = 26.dp + Spacing.s

/** A hub's floating search: what it suggests and what it does when tapped (it grows into the Search field). */
class HubSearch(val model: SearchBarModel, val onClick: () -> Unit, val modifier: Modifier = Modifier)

/** A hub's floating notice (promo, something pending): it hides when scrolling down and returns when scrolling up. */
class HubNotice(val model: NoticeModel, val onClick: () -> Unit)

/**
 * The frame of a hub (home, the other segments, Profile), the same in all of them so that nothing is left behind on
 * a single screen. Back to front:
 * 1. [content]: the screen's own content (cover and list), which is what shows behind the glass. Each one builds
 *    it: the server in `HubDashboard`, or a feature with its own cover.
 * 2. [topBar]: that screen's top bar (and whatever is attached to it), with the [GlassState] for its glass.
 * 3. At the bottom, the blur where the content sinks and the floating bars with their shadow: the notice
 *    ([Snackbar][snackbar] included), "Volver arriba" when reaching the bottom and the [search]. They mark their space
 *    with `holdsBottomSpace` so that the now-playing bar sits on top.
 *
 * [onSwipe] (swiping sideways between segments) is null on screens that do not have it. The [content] list ends
 * with [HubBottomSpace].
 */
@Composable
fun HubScaffold(
    listState: LazyListState,
    modifier: Modifier = Modifier,
    search: HubSearch? = null,
    notice: HubNotice? = null,
    snackbar: SnackbarHostState? = null,
    onSwipe: ((forward: Boolean) -> Unit)? = null,
    glass: GlassState = rememberGlassState(),
    topBar: @Composable BoxScope.(GlassState) -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    // "Volver arriba" appears only on reaching the very bottom, the same in all hubs: before, it counted list items and
    // depended on how each screen was built (some did and others almost never). A list that does not
    // move does not carry it.
    val showScrollToTop by remember(listState) { derivedStateOf { !listState.canScrollForward && listState.canScrollBackward } }
    val showNotice by remember(listState) {
        derivedStateOf { listState.firstVisibleItemIndex == 0 || !listState.lastScrolledForward }
    }
    Box(modifier.fillMaxSize().background(KeelTheme.colors.background.color).then(if (onSwipe != null) Modifier.hubSwipe(onSwipe) else Modifier)) {
        // Everything that shows behind the glass.
        Box(Modifier.fillMaxSize().glassSource(glass), content = content)
        topBar(glass)
        // Progressive blur from the middle of the search downwards: the content "sinks" under the bars.
        KeelBottomBlur(glass = glass, height = BottomBlurHeight, modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth())
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .holdsBottomSpace()
                .contentWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = Spacing.m, vertical = Spacing.s),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            snackbar?.let { SnackbarHost(it) }
            AnimatedVisibility(visible = showScrollToTop, enter = fadeIn(), exit = fadeOut()) {
                KeelScrollToTopButton(onClick = { scope.launch { listState.animateScrollToItem(0) } })
            }
            notice?.let { n ->
                AnimatedVisibility(
                    visible = showNotice,
                    enter = expandVertically(expandFrom = Alignment.Bottom) + fadeIn(),
                    exit = shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut(),
                ) {
                    KeelNoticePill(model = n.model, onClick = n.onClick, glass = glass)
                }
            }
            // It grows into the Search field (same key in SearchScreen). With the side bar, the search is already at the top.
            if (!dev.keel.foundation.designsystem.layout.LocalSideNav.current) search?.let { s -> KeelSearchBar(model = s.model, onClick = s.onClick, glass = glass, modifier = s.modifier.keelSharedBounds("search")) }
        }
    }
}
