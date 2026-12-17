package dev.keel.foundation.designsystem.component

import androidx.compose.ui.semantics.Role
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.motion.keelSharedBounds
import dev.keel.foundation.designsystem.motion.popIn
import androidx.compose.foundation.border
import dev.keel.foundation.designsystem.motion.pressScale
import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.keel.foundation.designsystem.model.CampaignBannerModel
import dev.keel.foundation.designsystem.model.IconToken
import dev.keel.foundation.designsystem.model.InfoRowModel
import dev.keel.foundation.designsystem.model.LocationHeaderModel
import dev.keel.foundation.designsystem.model.PromoBannerModel
import dev.keel.foundation.designsystem.model.SectionTitleModel
import dev.keel.foundation.designsystem.model.StoreCardModel
import dev.keel.foundation.designsystem.model.Tone
import dev.keel.foundation.designsystem.token.ColorValue
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color

/*
 * Feed-style home shells. Each one receives its model and reports the tap with onClick;
 * the action (model.action) is interpreted by whoever mounts them.
 */

/**
 * "Home Av. Reforma 123 ⌄" with the profile avatar on the right and, if the app has an inbox ([onInboxClick]), a
 * bell with a dot when there is [unread] content.
 * [overMedia] (0..1): how much it sits over an image; adds translucent pills so it stays readable.
 */
@Composable
fun KeelLocationHeader(
    model: LocationHeaderModel,
    onLocationClick: () -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
    overMedia: Float = 0f,
    onInboxClick: (() -> Unit)? = null,
    unread: Int = 0,
) {
    val colors = KeelTheme.colors
    val pill = colors.surface.color.copy(alpha = 0.8f * overMedia.coerceIn(0f, 1f))
    Row(
        modifier = modifier.fillMaxWidth().padding(start = Spacing.m, end = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        // The location takes what it needs (and is cut with "..." if it does not fit); the profile always stays at the right edge.
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .wrapContentWidth(Alignment.Start)
                .clip(RoundedCornerShape(percent = 50))
                .background(pill)
                .clickable(onClick = onLocationClick)
                .padding(horizontal = Spacing.s, vertical = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(model.label) }
                    append("  ")
                    append(model.address)
                },
                style = KeelTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal),
                color = colors.textPrimary.color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = Texts.Design.changeAddress, tint = colors.textPrimary.color)
        }
        if (onInboxClick != null) {
            Box {
                IconButton(onClick = onInboxClick, modifier = Modifier.background(pill, CircleShape)) {
                    Icon(KeelIcons.Bell, contentDescription = if (unread > 0) Texts.Design.noticesUnread(unread) else Texts.Design.notices, tint = colors.textPrimary.color)
                }
                if (unread > 0) {
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 8.dp, end = 8.dp)
                            .popIn()
                            .size(10.dp)
                            .background(colors.error.color, CircleShape)
                            .border(1.5.dp, colors.background.color, CircleShape),
                    )
                }
            }
        }
        IconButton(onClick = onProfileClick, modifier = Modifier.background(pill, CircleShape)) {
            Icon(IconToken.Profile.imageVector, contentDescription = Texts.Common.profile, tint = colors.textPrimary.color)
        }
    }
}

/** One-line row: icon, title, message in the action color and arrow. */
@Composable
fun KeelInfoRow(model: InfoRowModel, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = model.action != null, onClick = onClick)
            .padding(horizontal = Spacing.m, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        model.leading?.let { Text(it, fontSize = 20.sp) }
        Text(model.title, style = KeelTheme.typography.titleSmall, color = colors.textPrimary.color)
        model.message?.let {
            Text(
                it,
                style = KeelTheme.typography.bodyMedium,
                color = colors.actionPrimary.color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        if (model.action != null) {
            Icon(IconToken.ChevronRight.imageVector, contentDescription = null, tint = colors.textSecondary.color)
        }
    }
}

/**
 * Feed section title with a subtitle and the "see more" circle. With an action, the whole row is tappable (title,
 * subtitle and arrow), not just the circle: it is a bigger target and it is what the person tries.
 */
@Composable
fun KeelSectionTitle(model: SectionTitleModel, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    val press = remember { MutableInteractionSource() }
    val tappable = if (model.action == null) Modifier else Modifier
        // What it opens grows from the row (e.g. "What's new" → the what's-new screen).
        .keelSharedBounds(model.action).lockedBy(model.action)
        .clip(RoundedCornerShape(KeelTheme.shapes.medium.dp))
        .clickable(interactionSource = press, indication = LocalIndication.current, role = Role.Button, onClickLabel = Texts.Common.seeMore, onClick = onClick)
    Row(
        // The title sits slightly further in than the edge of the cards (and the arrow, aligned with their edge): it reads
        // as the group's header, not as part of the first card.
        modifier = modifier
            .fillMaxWidth()
            .padding(start = Spacing.m, end = Spacing.m - Spacing.xs)
            .then(tappable)
            .padding(start = Spacing.xs, end = Spacing.xs, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(model.title, style = KeelTheme.typography.titleMedium.copy(fontSize = 17.sp), color = colors.textPrimary.color)
            // Empty = no subtitle (e.g. a layout variable that has no value for this person).
            model.subtitle?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = KeelTheme.typography.bodyMedium, color = colors.textSecondary.color)
            }
        }
        // on the right, in gold, the figure or "See all" (without the circle with an arrow).
        val trailing = model.trailing?.takeIf { it.isNotBlank() } ?: if (model.action != null) Texts.Common.seeAll else null
        trailing?.let { Text(it, style = KeelTheme.typography.labelLarge, color = colors.textAccent.color, maxLines = 1) }
    }
}

/** Store card: image (or art), name, time and rating. */
@Composable
fun KeelStoreCard(model: StoreCardModel, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    val press = remember { MutableInteractionSource() }
    Column(
        modifier = modifier.pressScale(press).width(156.dp).clip(RoundedCornerShape(KeelTheme.shapes.medium.dp)).clickable(interactionSource = press, indication = LocalIndication.current, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .background((model.background ?: colors.surfaceSecondary).color, RoundedCornerShape(KeelTheme.shapes.large.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(model.artwork.orEmpty(), fontSize = 48.sp)
            model.badge?.let {
                Text(
                    it,
                    style = KeelTheme.typography.labelSmall,
                    color = colors.onActionPrimary.color,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(Spacing.s)
                        .background(colors.actionPrimary.color, RoundedCornerShape(percent = 50))
                        .padding(horizontal = Spacing.s, vertical = 2.dp),
                )
            }
        }
        Text(
            model.name,
            style = KeelTheme.typography.titleSmall,
            color = colors.textPrimary.color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            val metaColor = colors.textSecondary.color
            val metaStyle = KeelTheme.typography.bodySmall
            model.etaMinutes?.let {
                Icon(
                    if (model.express) Icons.Filled.Bolt else Icons.Filled.Schedule,
                    contentDescription = null,
                    tint = if (model.express) colors.accent.color else metaColor,
                    modifier = Modifier.size(14.dp),
                )
                Text(Texts.Design.minutes(it), style = metaStyle, color = metaColor)
            }
            if (model.etaMinutes != null && model.rating != null) Text(" • ", style = metaStyle, color = metaColor)
            model.rating?.let { rating ->
                Icon(Icons.Filled.Star, contentDescription = null, tint = colors.accent.color, modifier = Modifier.size(14.dp))
                val reviews = model.reviews?.let { " (${it.compact()})" }.orEmpty()
                Text("${rating.oneDecimal()}$reviews", style = metaStyle, color = metaColor)
            }
        }
    }
}

/** Carousel banner: block in the theme color ([PromoBannerModel.tone]) with eyebrow, title in Literata and thin arcs. */
@Composable
fun KeelPromoBanner(model: PromoBannerModel, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val (background, content) = toneColors(model.tone, model.background)
    BannerSurface(background = background, onClick = onClick, modifier = modifier.width(280.dp).height(148.dp)) {
        BannerDots(content)
        model.artwork?.let {
            Text(it, fontSize = 56.sp, modifier = Modifier.align(Alignment.TopEnd).padding(Spacing.m))
        }
        Column(Modifier.align(Alignment.BottomStart).padding(Spacing.m), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            model.eyebrow?.let { Text(it.uppercase(), style = KeelTheme.text.eyebrow, color = content.copy(alpha = 0.85f)) }
            Text(model.title, style = KeelTheme.typography.headlineSmall, color = content, maxLines = 2, overflow = TextOverflow.Ellipsis)
            model.subtitle?.let { Text(it, style = KeelTheme.typography.bodySmall, color = content.copy(alpha = 0.85f)) }
        }
    }
}

/** Full-width campaign banner: the mission palette (turquoise and gold) with a button. */
@Composable
fun KeelCampaignBanner(model: CampaignBannerModel, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    val (background, content) = toneColors(model.tone, model.background)
    val (ctaBackground, ctaContent) = when (model.tone) {
        Tone.Campaign -> colors.campaignHighlight.color to colors.onCampaignHighlight.color
        Tone.Brand -> colors.brandAccent.color to colors.onBrandAccent.color
        Tone.Accent, Tone.Soft -> colors.brand.color to colors.onBrand.color
    }
    BannerSurface(background = background, onClick = onClick, modifier = modifier.fillMaxWidth().heightIn(min = 176.dp)) {
        BannerDots(content, large = true)
        model.artwork?.let {
            Text(it, fontSize = 88.sp, modifier = Modifier.align(Alignment.CenterEnd).offset(x = 12.dp))
        }
        Column(
            modifier = Modifier.align(Alignment.BottomStart).padding(Spacing.l).fillMaxWidth(0.8f),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            model.eyebrow?.let { Text(it.uppercase(), style = KeelTheme.text.eyebrow, color = content) }
            Text(model.title, style = KeelTheme.typography.headlineSmall, color = content)
            model.subtitle?.let { Text(it, style = KeelTheme.typography.bodyMedium, color = content.copy(alpha = 0.9f)) }
            model.ctaLabel?.let {
                Text(
                    it,
                    style = KeelTheme.typography.labelLarge,
                    color = ctaContent,
                    modifier = Modifier
                        .padding(top = Spacing.s)
                        .background(ctaBackground, RoundedCornerShape(KeelTheme.shapes.medium.dp))
                        .padding(horizontal = Spacing.m, vertical = Spacing.s),
                )
            }
        }
    }
}

/** Background and text of a tone. An explicit color from the server wins, with white text. */
@Composable
private fun toneColors(tone: Tone, explicit: ColorValue?): Pair<Color, Color> {
    val colors = KeelTheme.colors
    if (explicit != null) return explicit.color to Color.White
    return when (tone) {
        Tone.Brand -> colors.brand.color to colors.onBrand.color
        Tone.Campaign -> colors.campaign.color to colors.onCampaign.color
        Tone.Accent -> colors.accent.color to colors.onAccent.color
        Tone.Soft -> colors.surfaceSecondary.color to colors.textPrimary.color
    }
}

/** The brand's dot grid at the top right (the one from [KeelBackdrop]), in the text color. */
@Composable
private fun BoxScope.BannerDots(content: Color, large: Boolean = false) {
    Box(Modifier.matchParentSize().drawBehind { drawDotField(content, reach = (if (large) 120.dp else 96.dp).toPx(), strength = 0.4f) })
}

@Composable
private fun BannerSurface(
    background: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val press = remember { MutableInteractionSource() }
    Box(
        modifier = modifier.pressScale(press)
            .clip(RoundedCornerShape(KeelTheme.shapes.large.dp))
            .background(background)
            .clickable(interactionSource = press, indication = LocalIndication.current, onClick = onClick),
        content = content,
    )
}

private fun Double.oneDecimal(): String {
    val tenths = kotlin.math.round(this * 10).toInt()
    return "${tenths / 10}.${tenths % 10}"
}

private fun Int.compact(): String = if (this >= 1000) "${this / 1000}.${(this % 1000) / 100}k" else toString()
