package dev.keel.foundation.designsystem.component

import dev.keel.foundation.designsystem.layout.ScrollToTopEffect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import dev.keel.foundation.designsystem.layout.hideKeyboardOnDrag
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.layout.LocalSideNav
import dev.keel.foundation.designsystem.layout.contentInset
import dev.keel.foundation.designsystem.model.IconToken
import dev.keel.foundation.designsystem.motion.rememberSmooth
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import kotlin.math.roundToInt

private val BackRow = 60.dp
private val FieldGap = 26.dp
private val FieldBottom = 16.dp
private val SheetCorner = 28.dp

/** In the hero the field starts 92 dp above the sheet: the motifs ([motif]) are measured from there. */
private val HeroFieldToSheet = 92.dp
private val CompactGap = 8.dp
private val FieldMargin = 16.dp
private val BackWidth = 56.dp

/** The hub's bar in the header ([KeelHubMorphBar]): its row, what surrounds the segments, and the bell or the avatar. */
private val HubRow = 48.dp
private val SegmentsPadding = 24.dp
private val HubGaps = 28.dp
private val HubSide = 44.dp

/** The row of the action under the search field, with the hub's bar. */
private val ActionGap = 12.dp
private val ActionRow = 48.dp

/** What the top of the header takes (the arrow or the hub's bar): whole and shrunk. */
private class HeaderTop(val full: Dp, val compact: Dp)

/**
 * The cover of a section where the first thing is searching (a catalog, a directory): a brand-blue header
 * with the title and the large search field ([field], a [KeelSearchField] with `onBrand`), and the list on a sheet. When scrolling down, the
 * header shrinks following the finger and the search field **stays fixed** on top; with [searching] it shrinks on its own to make
 * room for the results.
 *
 * [motif]: the section's motif ([HeroMotifs]) instead of the brand's sun; [action]: something at the top right (a
 * filter, a sort). Both fade out with the titles as it shrinks.
 *
 * [bar]: the hub's bar instead of the arrow, when the screen is one of the navigation's destinations (`HubNavHeader` of
 * `foundation:dashboard`): it receives how much the header has shrunk and rearranges with it; the search field goes below,
 * full width, and [action] drops to a row of its own under it.
 *
 * The list's first element is the header gap: [content] starts at index [SearchScaffoldFirstItem].
 * Each element sets its own side margin, so swipeable rows reach the edge; [spacing] separates them.
 * [overlay]: something on top of the list, below the header (the scroll index).
 */
@Composable
fun KeelSearchScaffold(
    title: String,
    eyebrow: String,
    onBack: () -> Unit,
    searching: Boolean,
    field: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    spacing: Dp = 0.dp,
    motif: String? = null,
    action: (@Composable () -> Unit)? = null,
    bar: (@Composable (collapse: () -> Float) -> Unit)? = null,
    overlay: @Composable (topInset: Dp) -> Unit = {},
    snackbar: @Composable () -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    val colors = KeelTheme.colors
    val background = colors.background.color
    val density = LocalDensity.current
    val status = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    // The heights come from the person's font size, without measuring: the list is already in place from the first frame.
    // With a stamp, the title is the hero's smaller one, so the drawing fits on its right.
    val titleStyle = if (motif == null) KeelTheme.typography.displaySmall else KeelTheme.typography.headlineMedium
    val titles = with(density) { KeelTheme.text.eyebrow.lineHeight.toDp() + titleStyle.lineHeight.toDp() }
    val segments = with(density) { KeelTheme.typography.labelLarge.lineHeight.toDp() } + SegmentsPadding
    val top = when {
        bar == null -> HeaderTop(BackRow, 0.dp)
        // With the side navigation the bar is a single row, and it does not shrink.
        LocalSideNav.current -> HeaderTop(HubRow + CompactGap, HubRow + CompactGap)
        else -> HeaderTop(HubRow + segments + HubGaps, maxOf(segments, HubSide) + CompactGap)
    }
    val below = if (bar == null || action == null) 0.dp else ActionRow
    val collapsed = status + top.compact + CompactGap + SearchFieldOnBrandHeight + CompactGap
    val expanded = status + top.full + titles + FieldGap + SearchFieldOnBrandHeight + below + FieldBottom + SheetCorner
    val range = with(density) { (expanded - collapsed).toPx() }
    // When searching, the header shrinks even if the list is at the top.
    val forced = rememberSmooth(if (searching) 1f else 0f)
    val currentForced by rememberUpdatedState(forced)
    val collapse = {
        val scrolled = if (listState.firstVisibleItemIndex > 0) 1f else listState.firstVisibleItemScrollOffset / range
        (currentForced + scrolled).coerceIn(0f, 1f)
    }
    LaunchedEffect(searching) { if (searching) listState.scrollToItem(0) }
    ScrollToTopEffect(listState)
    LightStatusBarIcons(enabled = true)

    Box(modifier.fillMaxSize().background(background)) {
        val inset = contentInset()
        LazyColumn(
            Modifier.fillMaxSize().imePadding().hideKeyboardOnDrag(),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(spacing),
            contentPadding = PaddingValues(
                start = inset,
                end = inset,
                top = collapsed,
                bottom = Spacing.l + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
            ),
        ) {
            item(key = "cabecera", contentType = "cabecera") { Spacer(Modifier.fillMaxWidth().height(lerp((expanded - collapsed).value, Spacing.m.value, forced).dp)) }
            content()
        }
        overlay(collapsed)
        SearchHeader(title, titleStyle, eyebrow, onBack, field, collapse, expanded, collapsed, status, inset, listState, motif, action, bar, top, below)
        Box(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().imePadding()) { snackbar() }
    }
}

/** The index of the first own element in the [KeelSearchScaffold] list (the header gap comes before it). */
const val SearchScaffoldFirstItem = 1

@Composable
private fun SearchHeader(
    title: String,
    titleStyle: androidx.compose.ui.text.TextStyle,
    eyebrow: String,
    onBack: () -> Unit,
    field: @Composable () -> Unit,
    collapse: () -> Float,
    expanded: Dp,
    collapsed: Dp,
    status: Dp,
    inset: Dp,
    listState: LazyListState,
    motif: String?,
    action: (@Composable () -> Unit)?,
    bar: (@Composable (collapse: () -> Float) -> Unit)?,
    top: HeaderTop,
    below: Dp,
) {
    val colors = KeelTheme.colors
    val reveal = rememberHeroMotifReveal(motif)
    Layout(
        modifier = Modifier
            .fillMaxWidth()
            .clipToBounds()
            // Dragging over the header moves the list (otherwise it would cover it).
            .scrollable(listState, Orientation.Vertical, reverseDirection = true)
            .brandHeader(colors.brand.color, colors.background.color, collapse),
        content = {
            if (motif == null) HeaderDots(status)
            else Spacer(Modifier.fillMaxSize().heroMotif(motif, colors.brandAccent.color, sheetInset = SheetCorner + FieldBottom + below + SearchFieldOnBrandHeight - HeroFieldToSheet, reveal = { reveal }))
            Column {
                Text(eyebrow.uppercase(), style = KeelTheme.text.eyebrow, color = colors.brandAccent.color, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    title,
                    style = titleStyle,
                    color = colors.onBrand.color,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
            }
            if (bar != null) Box { bar(collapse) } else IconButton(onClick = onBack) { Icon(IconToken.Back.imageVector, contentDescription = Texts.Common.back, tint = colors.onBrand.color) }
            Box { field() }
            Box { action?.invoke() }
        },
    ) { measurables, constraints ->
        val c = collapse()
        val w = constraints.maxWidth
        val full = expanded.roundToPx()
        val h = lerp(full, collapsed.roundToPx(), c)
        val left = inset.roundToPx()
        val margin = FieldMargin.roundToPx()
        val backdrop = measurables[0].measure(Constraints.fixed(w, full))
        val titles = measurables[1].measure(Constraints(maxWidth = (w - 2 * (left + margin)).coerceAtLeast(0)))
        val back = measurables[2].measure(if (bar == null) Constraints() else Constraints.fixedWidth(w))
        val fieldX = left + if (bar == null) lerp(margin, BackWidth.roundToPx(), c) else margin
        val fieldH = SearchFieldOnBrandHeight.roundToPx()
        val search = measurables[3].measure(Constraints.fixed((w - fieldX - left - margin).coerceAtLeast(0), fieldH))
        val fieldTop = full - (SheetCorner + FieldBottom + below).roundToPx() - fieldH
        val fieldY = lerp(fieldTop, (status + top.compact + CompactGap).roundToPx(), c)
        val extra = measurables[4].measure(Constraints())
        layout(w, h) {
            val fade = (1f - c * 2f).coerceIn(0f, 1f)
            // The action leaves with the titles: no longer visible, it is not touchable either.
            if (fade > 0f && bar == null) extra.placeWithLayer(w - left - margin - extra.width, (status + CompactGap).roundToPx() + (BackRow.roundToPx() - extra.height) / 2 - CompactGap.roundToPx()) { alpha = fade }
            if (fade > 0f && bar != null) extra.placeWithLayer(fieldX, fieldY + fieldH + ActionGap.roundToPx()) { alpha = fade }
            backdrop.placeWithLayer(0, 0) { alpha = fade }
            titles.placeWithLayer(left + margin + Spacing.xs.roundToPx(), (status + top.full).roundToPx() - ((1f - fade) * 12.dp.toPx()).roundToInt()) { alpha = fade }
            if (bar != null) back.place(0, 0) else back.place(left + Spacing.xs.roundToPx(), (status + CompactGap).roundToPx() + lerp(0, (fieldH - back.height) / 2, c))
            search.place(fieldX, fieldY)
        }
    }
}

/**
 * The background of a brand header that shrinks when scrolling down ([KeelSearchScaffold] and any reader that uses it): the blue, and
 * below it the sheet's round edge ([sheet], the color of what follows), which flattens as [collapse] (0 to 1) reaches
 * 1.
 */
fun Modifier.brandHeader(brand: Color, sheet: Color, collapse: () -> Float): Modifier =
    drawBehind {
        val background = sheet
        drawRect(brand)
        val corner = SheetCorner.toPx() * (1f - collapse())
        if (corner > 0.5f) {
            val edge = Path().apply {
                addRoundRect(
                    RoundRect(
                        left = 0f, top = size.height - corner, right = size.width, bottom = size.height + corner,
                        topLeftCornerRadius = CornerRadius(corner), topRightCornerRadius = CornerRadius(corner),
                    ),
                )
            }
            drawPath(edge, background)
            // No line of blue from rounding to pixels.
            drawRect(background, topLeft = Offset(0f, size.height - 1f), size = Size(size.width, 1f))
        }
    }

/** What covers the sheet's round edge below in [brandHeader]. */
val BrandHeaderCorner: Dp = SheetCorner

/** The brand's dot grid, at the top right (the same one as [KeelBackdrop]). */
@Composable
private fun HeaderDots(status: Dp) {
    val dots = KeelTheme.colors.brandAccent.color
    Canvas(Modifier.fillMaxSize().padding(bottom = SheetCorner).clipToBounds()) {
        drawDotField(dots, reach = 240.dp.toPx(), corner = Offset(size.width, status.toPx()))
    }
}
