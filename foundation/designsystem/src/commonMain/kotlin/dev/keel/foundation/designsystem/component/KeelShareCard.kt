package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.keel.foundation.designsystem.model.ArticleCardModel
import dev.keel.foundation.designsystem.model.CardArtModel
import dev.keel.foundation.designsystem.motion.pressScale
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color

/** Vertical like the images that get shared (4:5). */
private const val SHARE_RATIO = 0.8f

/**
 * Something to share in a carousel (`article_carousel` with `layout` `"share"`, "To share" on home): its first
 * image in vertical, just as it is shared ([art]; by default, [CardArt]), and below the small label ("Idea of the day · 3") and the title
 * (the topic).
 */
@Composable
fun KeelShareCard(
    model: ArticleCardModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    art: @Composable (Modifier) -> Unit = { CardArt(model.quote.orEmpty(), model.art ?: CardArtModel(), shareDesign(model), it) },
) {
    val colors = KeelTheme.colors
    val press = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier.pressScale(press).width(120.dp)
            .clickable(interactionSource = press, indication = LocalIndication.current, enabled = model.action != null, role = Role.Button, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        art(Modifier.fillMaxWidth().aspectRatio(SHARE_RATIO).clip(shape).border(1.dp, colors.border.color, shape))
        model.category?.let {
            // Small: "Idea of the day · 3" fits in the image's width.
            Text(
                it.uppercase(),
                style = KeelTheme.text.eyebrow.copy(fontSize = 9.sp, letterSpacing = 0.5.sp),
                color = colors.textSecondary.color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(model.title, style = KeelTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = colors.textPrimary.color, maxLines = 2)
    }
}

/** The design something to share is drawn with: its own ([ArticleCardModel.design]) or the first one. */
fun shareDesign(model: ArticleCardModel): Design = Designs.firstOrNull { it.id == model.design } ?: Designs.first()

/**
 * The first image of something to share, drawn with [design]: the phrase alone, with its footer and signature below.
 * A project with other kinds of image passes its own to [KeelShareCard] as `art`.
 */
@Composable
fun CardArt(text: String, art: CardArtModel, design: Design, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier) {
        val w = maxWidth.value
        QuoteArt(
            text = text,
            design = design,
            maxSize = (w * 0.1f).sp,
            minSize = (w * 0.04f).sp,
            modifier = Modifier.fillMaxSize(),
            caption = QuoteArtCaption(art.footer, art.signature, (w * 0.042f).coerceAtLeast(5f).sp),
            quoted = false,
        )
    }
}
