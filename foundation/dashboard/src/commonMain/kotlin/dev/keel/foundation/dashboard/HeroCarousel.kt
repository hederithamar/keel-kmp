package dev.keel.foundation.dashboard

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.theme.KeelTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.math.abs

/** How often the home carousel moves to the next cover on its own. */
private const val HERO_SLIDE_MILLIS = 8_000L

/** How far you have to drag sideways to change the cover. */
private val HeroSwipeDistance = 48.dp

/**
 * The home carousel: which of [count] covers you are on. It advances on its own every 8 seconds while the hero is
 * visible, only with full motion (not with Animations off or reduced), and stops doing so as soon as the person
 * swipes ([hold]): what they are reading is not taken away from them.
 */
@Stable
internal class HeroCarousel(initial: Int) {
    var page by mutableIntStateOf(initial)
        private set
    var held by mutableStateOf(false)
        private set

    fun next(count: Int) { if (count > 1) page = (page + 1) % count }
    fun previous(count: Int) { if (count > 1) page = (page + count - 1) % count }
    fun hold() { held = true }
}

@Composable
internal fun rememberHeroCarousel(count: Int, key: Any?, covered: () -> Float): HeroCarousel {
    val page = rememberSaveable(key) { mutableIntStateOf(0) }
    val carousel = remember(key) { HeroCarousel(page.intValue) }
    page.intValue = carousel.page
    val moves = KeelTheme.motion.moves
    val isCovered by rememberUpdatedState(covered)
    if (count > 1 && moves && !carousel.held) {
        LaunchedEffect(carousel, carousel.page, count) {
            delay(HERO_SLIDE_MILLIS)
            // Covered by the sheet it does not change: it waits until it is visible again.
            snapshotFlow { isCovered() < 1f }.first { it }
            carousel.next(count)
        }
    }
    return carousel
}

/** Swiping sideways over the hero changes the cover (and it stays still from then on). */
internal fun Modifier.heroSwipe(carousel: HeroCarousel, count: Int): Modifier =
    if (count < 2) this else pointerInput(carousel, count) {
        val distance = HeroSwipeDistance.toPx()
        var dragged = 0f
        detectHorizontalDragGestures(
            onDragStart = { dragged = 0f },
            onDragEnd = {
                if (abs(dragged) > distance) {
                    carousel.hold()
                    if (dragged < 0f) carousel.next(count) else carousel.previous(count)
                }
            },
            onDragCancel = { dragged = 0f },
        ) { change, amount ->
            dragged += amount
            change.consume()
        }
    }
