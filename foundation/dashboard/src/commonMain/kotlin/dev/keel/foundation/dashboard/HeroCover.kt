package dev.keel.foundation.dashboard

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember

/**
 * How much the list has covered the cover (its first row): 0 = fully visible; 1 = none of it shows below the top
 * bar any more. [barPx] is the bar's height with its two rows (the title and the segments).
 *
 * It is counted up to the bar and not up to the screen edge: on a short page the list cannot scroll the whole cover
 * up, and the bar was left half-changed, in two half-transparent rows with the cover peeking through. The server's
 * hub uses it ([HubDashboard]).
 */
@Composable
fun rememberHeroCover(listState: LazyListState, barPx: () -> Int): State<Float> =
    remember(listState) { derivedStateOf { heroCover(listState, barPx()) } }

internal fun heroCover(listState: LazyListState, barPx: Int): Float {
    if (listState.firstVisibleItemIndex > 0) return 1f
    val first = listState.layoutInfo.visibleItemsInfo.firstOrNull() ?: return 0f
    return heroCover(scrolledPx = -first.offset, heroPx = first.size, barPx = barPx)
}

/** The calculation: how far the cover has moved up divided by how far it has to move to end up entirely below the bar. */
internal fun heroCover(scrolledPx: Int, heroPx: Int, barPx: Int): Float {
    if (heroPx <= 0) return 0f
    val travel = (heroPx - barPx.coerceIn(0, heroPx / 2)).coerceAtLeast(1)
    return (scrolledPx.toFloat() / travel).coerceIn(0f, 1f)
}
