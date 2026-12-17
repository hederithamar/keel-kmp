package dev.keel.foundation.share

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.component.Design
import dev.keel.foundation.designsystem.motion.KeelCrossfade
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.color
import kotlin.math.absoluteValue

/** What you see is what is sent: the content is recorded in [layer] (the PNG comes from there) and drawn the same way. */
fun Modifier.capturedIn(layer: GraphicsLayer): Modifier = clip(RoundedCornerShape(12.dp)).drawWithContent {
    layer.record { this@drawWithContent.drawContent() }
    drawLayer(layer)
}

/**
 * A carousel of images to share: the one in view at the center and the previous and next peeking in, fainter. Swiping
 * moves through them; all are always composed so each one is recorded in its layer ([layers], one per image) and they
 * can be sent together. When the design or format changes, all of them change with a fade and it stays on the same
 * image. [page] draws the image `index` with the design and format that apply to it.
 */
@Composable
fun ShareCarousel(
    count: Int,
    design: Design,
    format: ShareFormat,
    page: Int,
    layers: List<GraphicsLayer>,
    onPage: (Int) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (index: Int, design: Design, format: ShareFormat) -> Unit,
) {
    val pager = rememberPagerState(initialPage = page) { count }
    val current by rememberUpdatedState(onPage)
    LaunchedEffect(pager) { snapshotFlow { pager.currentPage }.collect { current(it) } }
    BoxWithConstraints(modifier.fillMaxWidth().testTag("share.carousel"), contentAlignment = Alignment.Center) {
        val previewWidth = minOf(maxWidth * previewWidth(format), maxHeight * format.ratio)
        HorizontalPager(
            state = pager,
            contentPadding = PaddingValues(horizontal = (maxWidth - previewWidth) / 2),
            pageSpacing = 12.dp,
            beyondViewportPageCount = (count - 1).coerceAtLeast(0),
            verticalAlignment = Alignment.CenterVertically,
        ) { index ->
            Box(
                Modifier.graphicsLayer {
                    val distance = (pager.currentPage - index + pager.currentPageOffsetFraction).absoluteValue
                    alpha = 1f - 0.5f * distance.coerceIn(0f, 1f)
                },
            ) {
                KeelCrossfade(targetState = design to format, modifier = Modifier.width(previewWidth).capturedIn(layers[index])) { (shown, size) ->
                    content(index, shown, size)
                }
            }
        }
    }
}

/** The carousel dots and which image you are on: "2 of 4 · What it says · swipe to see all 4". */
@Composable
fun ShareCarouselLabel(page: Int, names: List<String>, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    val count = names.size
    val name = names.getOrElse(page) { "" }
    Column(
        modifier.semantics(mergeDescendants = true) { contentDescription = Texts.Share.imageOf(page + 1, count, name) },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(count) { i ->
                Box(
                    Modifier.size(width = if (i == page) 18.dp else 6.dp, height = 6.dp).clip(CircleShape)
                        .background(if (i == page) colors.brand.color else colors.border.color),
                )
            }
        }
        Text(
            Texts.Share.carouselHint(page + 1, count, name),
            style = KeelTheme.typography.bodySmall,
            color = colors.textSecondary.color,
            modifier = Modifier.testTag("share.page"),
        )
    }
}
