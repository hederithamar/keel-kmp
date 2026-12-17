package dev.keel.foundation.dashboard

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.keel.foundation.common.Texts
import dev.keel.foundation.model.ActionUri
import dev.keel.foundation.designsystem.model.HubNavItemModel
import dev.zacsweers.metrox.viewmodel.metroViewModel

/** How far you have to swipe sideways to change segment. */
private val SwipeDistance = 96.dp

/**
 * Swiping sideways changes the hub's segment: to the left, the one on the right
 * ([onSwipe] with `true`); to the right, the one on the left. Carousels and the list keep their own gesture: this one
 * only counts if nobody else took the drag. It takes [onSwipe] once: pass it a function that reads the current state.
 */
fun Modifier.hubSwipe(onSwipe: (forward: Boolean) -> Unit): Modifier = pointerInput(Unit) {
    val distance = SwipeDistance.toPx()
    var dragged = 0f
    detectHorizontalDragGestures(
        onDragStart = { dragged = 0f },
        onDragEnd = { if (kotlin.math.abs(dragged) > distance) onSwipe(dragged < 0f) },
        onDragCancel = { dragged = 0f },
    ) { change, amount ->
        dragged += amount
        change.consume()
    }
}

/**
 * Where you swipe to in the hub: the segments and, after the last, your profile. Profile is not a segment of
 * the bar (it lives in the avatar), but from the last one you reach it by swiping and from Profile you go back to it.
 */
internal fun swipeSegments(items: List<HubNavItemModel>, profileId: String): List<HubNavItemModel> =
    if (items.isEmpty()) items else items + HubNavItemModel(profileId, Texts.Common.you, action = ActionUri.PROFILE)

/** The neighboring segment of [selected] in [items] towards [forward]; null at the edges. */
internal fun neighborSegment(items: List<HubNavItemModel>, selected: String?, forward: Boolean): HubNavItemModel? {
    val at = items.indexOfFirst { it.id == selected }.takeIf { it >= 0 } ?: return null
    return items.getOrNull(if (forward) at + 1 else at - 1)
}

/**
 * For destinations that are not server screens: what swiping sideways from [selected] does.
 * «Inicio» sends `home`; the others, their action.
 */
@Composable
fun rememberHubSwipe(selected: String, onAction: (String) -> Unit, viewModel: AppNavViewModel = metroViewModel()): (Boolean) -> Unit {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val open by rememberUpdatedState(onAction)
    val nav by rememberUpdatedState(state.nav)
    val from by rememberUpdatedState(selected)
    // A single function (it reads the current state): `hubSwipe` takes it once.
    return remember {
        { forward ->
            val home = nav.firstOrNull()?.id
            neighborSegment(nav, from, forward)?.let { item ->
                if (item.id == home) open(ActionUri.HOME) else item.action?.let(open)
            }
        }
    }
}
