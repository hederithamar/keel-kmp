package dev.keel.foundation.designsystem.layout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.color

/** Measurements of the list-and-detail mold. */
object KeelListDetailWidth {
    /** The list: the same width as a phone, so its pieces do not change. */
    val List: Dp = 390.dp

    /** The detail is centered up to this width. */
    val Detail: Dp = 640.dp
}

/**
 * List and detail side by side (a catalog and its sheet, an inbox and its message, People…): [list] on the left, 390 wide, and
 * [detail] on the right in what remains, with a line between the two. With nothing open, [empty] (for example "Pick a
 * product"). Each side measures its own width ([LocalWindowWidth]): the list is painted as on a phone and the detail
 * centers its content as on a wide screen. It is only used with [KeelWindowSize.twoPane]; otherwise each screen goes
 * alone, as always.
 */
@Composable
fun KeelListDetail(
    list: @Composable () -> Unit,
    detail: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    listWidth: Dp = KeelListDetailWidth.List,
    empty: @Composable () -> Unit = {},
) {
    val colors = KeelTheme.colors
    val total = LocalWindowWidth.current
    Row(modifier.fillMaxSize()) {
        Box(Modifier.width(listWidth).fillMaxHeight()) {
            CompositionLocalProvider(LocalWindowWidth provides listWidth) { list() }
        }
        Box(Modifier.width(1.dp).fillMaxHeight().background(colors.border.color))
        Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
            val rest = if (total == Dp.Unspecified) Dp.Unspecified else total - listWidth - 1.dp
            CompositionLocalProvider(LocalWindowWidth provides rest) { (detail ?: empty)() }
        }
    }
}

/**
 * Reading column (mold 3): the content centered up to [max] (720 by default), with the background at full width. For
 * an article or the search on a large screen; on a phone nothing changes.
 */
@Composable
fun KeelReadingColumn(
    modifier: Modifier = Modifier,
    max: Dp = KeelContentWidth.Reading,
    content: @Composable () -> Unit,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.contentWidth(max).fillMaxHeight()) {
            CompositionLocalProvider(LocalWindowWidth provides minOf(max, LocalWindowWidth.current.takeIf { it != Dp.Unspecified } ?: max)) { content() }
        }
    }
}
