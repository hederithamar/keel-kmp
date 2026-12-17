package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.motion.popIn
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.color
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private val Thumb = 64.dp
private val TouchWidth = 28.dp

/** Which item (from 0 to [count] - 1) the handle leads to at [fraction] of its travel. */
internal fun fastScrollTarget(fraction: Float, count: Int): Int =
    if (count <= 0) 0 else (fraction.coerceIn(0f, 1f) * (count - 1)).roundToInt()

/**
 * The edge handle for moving through a long, ordered list (a catalog of hundreds of rows): you drag it and a bubble says
 * where you are ([label]). It appears once the list has reached its [count] items, which start at [firstItem]. The screen
 * reader does not need it: it walks the list.
 */
@Composable
fun KeelFastScroll(listState: LazyListState, firstItem: Int, count: Int, label: (Int) -> String, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    val scope = rememberCoroutineScope()
    var dragging by remember { mutableStateOf(false) }
    var dragged by remember { mutableFloatStateOf(0f) }
    val first by rememberUpdatedState(firstItem)
    val total by rememberUpdatedState(count)
    val visible by remember(listState) { derivedStateOf { total > 0 && listState.firstVisibleItemIndex >= first } }
    if (!visible && !dragging) return
    BoxWithConstraints(modifier.fillMaxSize().clearAndSetSemantics { }) {
        val travel = with(LocalDensity.current) { (maxHeight - Thumb).toPx() }.coerceAtLeast(1f)
        val fraction = { if (dragging) dragged else ((listState.firstVisibleItemIndex - first).toFloat() / (total - 1).coerceAtLeast(1)).coerceIn(0f, 1f) }
        Box(
            Modifier.align(Alignment.TopEnd).offset { IntOffset(0, (fraction() * travel).roundToInt()) }
                .width(TouchWidth).height(Thumb)
                .pointerInput(travel) {
                    detectVerticalDragGestures(
                        onDragStart = { dragged = fraction(); dragging = true },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false },
                    ) { change, dy ->
                        change.consume()
                        dragged = (dragged + dy / travel).coerceIn(0f, 1f)
                        scope.launch { listState.scrollToItem(first + fastScrollTarget(dragged, total)) }
                    }
                },
            contentAlignment = Alignment.CenterEnd,
        ) {
            Box(Modifier.padding(end = 3.dp).width(5.dp).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(colors.actionPrimary.color))
        }
        if (dragging) {
            Box(
                Modifier.align(Alignment.TopEnd).offset { IntOffset(-36.dp.roundToPx(), (fraction() * travel).roundToInt() + 6.dp.roundToPx()) }
                    .popIn().size(width = 76.dp, height = 52.dp).clip(RoundedCornerShape(26.dp)).background(colors.brand.color),
                contentAlignment = Alignment.Center,
            ) {
                Text(label(fastScrollTarget(dragged, total)), style = KeelTheme.typography.headlineSmall, color = colors.brandAccent.color)
            }
        }
    }
}
