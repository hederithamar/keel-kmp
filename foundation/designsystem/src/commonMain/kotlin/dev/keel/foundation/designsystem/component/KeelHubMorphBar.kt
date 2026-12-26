package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.model.HubNavItemModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import kotlin.math.roundToInt

/**
 * The hub bar that rearranges itself with scroll: with [progress] at 0, the title on top (with the bell and
 * your avatar) and the segments below, full width; at 1, a single row with the segments, the bell and your avatar.
 * In between, each piece moves from one place to the other following the finger: the title fades and rises,
 * the segments rise and narrow to make room for the bell and the avatar, which only drop to the segments'
 * row, and the bar's height shrinks. It is the same bar, not two swapped.
 *
 * [overMedia] (0 to 1): how much the bar sits over the blue hero, for the title, the bell and the avatar;
 * [segmentsOverMedia], the same for the segments. In the compact row both go to 0 (the screen's colors).
 * [progress] is read at layout, not at composition: scrolling only moves pieces.
 *
 * A destination with [HubNavItemModel.dock] is one more segment on top, with only its name; when scrolling down it leaves the
 * pill (which shrinks the others), shrinks to a circle next to the bell and its name fades while
 * its icon slides in. When scrolling back up, the reverse.
 */
@Composable
fun KeelHubMorphBar(
    /** null: its place stays empty. */
    title: String?,
    items: List<HubNavItemModel>,
    selectedId: String?,
    userName: String,
    /** With it, the title carries "⌄" and can be tapped (e.g. to switch branch). */
    onTitleClick: (() -> Unit)?,
    onSelect: (HubNavItemModel) -> Unit,
    onProfileClick: () -> Unit,
    progress: () -> Float,
    modifier: Modifier = Modifier,
    overMedia: Float = 1f,
    segmentsOverMedia: Float = overMedia,
    onInboxClick: (() -> Unit)? = null,
    unread: Int = 0,
    profileSelected: Boolean = false,
    inboxKey: String? = null,
    /** There is something new unseen: gold dot on your avatar. */
    profileNews: Boolean = false,
    /** With the side navigation: opens Search from the bar. */
    onSearchClick: (() -> Unit)? = null,
) {
    // With the side navigation, the destinations and your avatar are in it: here remain the title, the search and the bell.
    if (dev.keel.foundation.designsystem.layout.LocalSideNav.current) {
        KeelHubTopBar(title, userName, onTitleClick, onProfileClick, modifier, overMedia, onInboxClick, unread, profileSelected, inboxKey, profileNews, onSearchClick)
        return
    }
    val ink = lerp(KeelTheme.colors.textPrimary.color, Color.White, overMedia.coerceIn(0f, 1f))
    val openInbox = onInboxClick.unlessHidden(inboxKey)
    val dock = items.firstOrNull { it.dock }
    val segmentItems = if (dock == null) items else items - dock
    val trackColor = hubTrack(segmentsOverMedia)
    Layout(
        modifier = modifier,
        content = {
            if (title == null) Spacer(Modifier.layoutId(TITLE)) else Row(
                modifier = Modifier
                    .layoutId(TITLE)
                    .clip(RoundedCornerShape(percent = 50))
                    .then(if (onTitleClick != null) Modifier.clickable(onClickLabel = Texts.Design.change, onClick = onTitleClick) else Modifier)
                    .padding(vertical = Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    title,
                    style = KeelTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (onTitleClick != null) Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
            }
            if (dock != null) {
                Box(Modifier.layoutId(TRACK).clip(RoundedCornerShape(percent = 50)).background(trackColor))
            }
            KeelHubSegments(
                segmentItems,
                selectedId.takeIf { it != dock?.id },
                onSelect,
                overMedia = segmentsOverMedia,
                track = dock == null,
                modifier = Modifier.layoutId(SEGMENTS),
            )
            if (dock != null) {
                HubDock(dock, selected = selectedId == dock.id, overMedia = segmentsOverMedia, progress = progress, onSelect = { onSelect(dock) }, modifier = Modifier.layoutId(DOCK))
            }
            if (openInbox != null) {
                Box(Modifier.layoutId(BELL)) { HubBell(openInbox, unread, inboxKey, overMedia) }
            }
            Box(Modifier.layoutId(AVATAR)) {
                HubAvatar(userName, onProfileClick, selected = profileSelected, overMedia = overMedia, news = profileNews)
            }
        },
    ) { measurables, constraints ->
        val p = progress().coerceIn(0f, 1f)
        fun lerpInt(a: Int, b: Int, t: Float = p) = (a + (b - a) * t).roundToInt()
        // The segments narrow first and the bell and avatar drop afterwards: that way they do not overlap midway.
        val narrow = (p * 2f).coerceAtMost(1f)
        val drop = p * p
        val width = constraints.maxWidth
        val m = Spacing.m.roundToPx()
        val s = Spacing.s.roundToPx()
        val xs = Spacing.xs.roundToPx()
        val loose = Constraints(maxWidth = width)
        val avatar = measurables.first { it.layoutId == AVATAR }.measure(loose)
        val bell = measurables.firstOrNull { it.layoutId == BELL }?.measure(loose)
        val bellWidth = bell?.let { it.width + xs } ?: 0
        val dockMeasurable = measurables.firstOrNull { it.layoutId == DOCK }
        val chip = DockChip.roundToPx()
        // The separate destination's circle goes next to the bell: in the top row it takes no space (it is still a segment).
        val dockSide = if (dockMeasurable != null) chip + xs else 0
        val sideWidth = s + avatar.width + bellWidth + xs + (dockSide * p).roundToInt()
        val titleRow = measurables.first { it.layoutId == TITLE }.measure(Constraints(maxWidth = (width - m - sideWidth).coerceAtLeast(0)))
        // The segments: full width at the bottom; at the top, what the bell and avatar leave.
        val fullWidth = width - 2 * m
        val compactWidth = (width - m - (s + avatar.width + bellWidth + xs + dockSide) - xs).coerceAtLeast(0)
        // With a separate destination: at the top the track hugs them all and each segment measures the same; the rest keep their share.
        val slots = segmentItems.size + if (dockMeasurable != null) 1 else 0
        val pad = 4.dp.roundToPx()
        val slot = (fullWidth - 2 * pad) / slots.coerceAtLeast(1)
        val fullSegments = if (dockMeasurable != null) 2 * pad + slot * segmentItems.size else fullWidth
        val segmentsWidth = lerpInt(fullSegments, compactWidth, narrow).coerceAtLeast(0)
        val segments = measurables.first { it.layoutId == SEGMENTS }.measure(Constraints.fixedWidth(segmentsWidth))
        val trackWidth = lerpInt(fullWidth, compactWidth, narrow).coerceAtLeast(segmentsWidth)
        val track = measurables.firstOrNull { it.layoutId == TRACK }?.measure(Constraints.fixed(trackWidth, segments.height))
        // The separate segment: from its place in the pill to a circle; it shrinks in the first part of the travel.
        val shrink = (p * 1.5f).coerceAtMost(1f)
        val pill = (segments.height - 2 * pad).coerceAtLeast(0)
        val dockWidth = lerpInt(slot, chip, shrink)
        val dockHeight = lerpInt(pill, chip)
        val dockPlaceable = dockMeasurable?.measure(Constraints.fixed(dockWidth.coerceAtLeast(0), dockHeight.coerceAtLeast(0)))
        val sideHeight = maxOf(avatar.height, bell?.height ?: 0)
        // Full: the title row (minimum 48) and, below, the segments. Compact: a single row.
        val rowHeight = maxOf(48.dp.roundToPx(), titleRow.height, sideHeight)
        val compactHeight = maxOf(segments.height, sideHeight)
        val fullSegmentsY = xs + rowHeight + 2 * xs
        val fullHeight = fullSegmentsY + segments.height + s + 2.dp.roundToPx()
        val compactCenter = xs + compactHeight / 2
        val sideCenter = lerpInt(xs + rowHeight / 2, compactCenter, drop)
        val height = lerpInt(fullHeight, xs + compactHeight + xs)
        layout(width, height) {
            if (p < 1f) {
                titleRow.placeWithLayer(m, sideCenter - titleRow.height / 2 - (rowHeight * p / 2).roundToInt()) { alpha = (1f - p * 1.6f).coerceIn(0f, 1f) }
            }
            val segmentsY = lerpInt(fullSegmentsY, compactCenter - segments.height / 2)
            track?.place(m, segmentsY)
            segments.place(m, segmentsY)
            val avatarX = width - s - avatar.width
            avatar.place(avatarX, sideCenter - avatar.height / 2)
            val bellX = avatarX - (bell?.let { xs + it.width } ?: 0)
            bell?.place(bellX, sideCenter - bell.height / 2)
            dockPlaceable?.let { d ->
                val fromX = m + pad + slot * segmentItems.size
                val toX = bellX - xs - chip
                val fromCenter = segmentsY + segments.height / 2
                d.place(lerpInt(fromX, toX), lerpInt(fromCenter, sideCenter) - d.height / 2)
            }
        }
    }
}

/**
 * The segment that becomes an icon when scrolling down ([HubNavItemModel.dock]). On top, only its name (with the white pill if
 * it is the selected one); when rearranging, the name fades out in the first half and the icon slides in from the
 * right in the second, inside the bell's glass circle. With a lock, it stays on the corner all the way. All read at draw
 * time: scrolling does not recompose.
 */
@Composable
private fun HubDock(
    item: HubNavItemModel,
    selected: Boolean,
    overMedia: Float,
    progress: () -> Float,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = KeelTheme.colors
    val (pill, onPill) = hubPill(overMedia)
    val idle = lerp(colors.textSecondary.color, Color.White, overMedia.coerceIn(0f, 1f))
    val chip = hubTrack(overMedia)
    val ink = if (selected) onPill else idle
    val lock = rememberSectionLock(item.action)
    val slide = with(LocalDensity.current) { 14.dp.toPx() }
    // The lock goes outside the shape: on the circle it peeks out of the corner, and the shape would cut it.
    Box(modifier) {
        Box(
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(percent = 50))
                .drawBehind {
                    val p = progress().coerceIn(0f, 1f)
                    val fill = if (selected) pill else chip.copy(alpha = chip.alpha * (p * 1.5f).coerceAtMost(1f))
                    drawRect(fill)
                }
                .selectable(selected = selected, role = Role.Tab, onClick = onSelect)
                .testTag("nav.${item.id}")
                .semantics { contentDescription = item.title },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                item.title,
                style = KeelTheme.typography.labelLarge,
                color = ink,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.wrapContentWidth(unbounded = true).graphicsLayer { alpha = (1f - progress() * 2f).coerceIn(0f, 1f) }.unavailable(lock),
            )
            Icon(
                KeelIcons.named(item.icon) ?: KeelIcons.Gamepad,
                contentDescription = null,
                tint = ink,
                modifier = Modifier.size(20.dp).unavailable(lock).graphicsLayer {
                    val a = ((progress() - 0.4f) / 0.6f).coerceIn(0f, 1f)
                    alpha = a
                    translationX = (1f - a) * slide
                },
            )
        }
        if (lock != null) {
            KeelLockBadge(
                Modifier.align(Alignment.TopEnd).offset {
                    val p = progress().coerceIn(0f, 1f)
                    IntOffset(lerp(SegmentLockOffset.x, 4.dp, p).roundToPx(), lerp(SegmentLockOffset.y, (-4).dp, p).roundToPx())
                },
                size = SegmentLock,
            )
        }
    }
}

/** The separate destination's circle when scrolling down: the same as the bell's and the avatar's. */
private val DockChip = 36.dp

private const val TRACK = "pista"
private const val DOCK = "aparte"
private const val TITLE = "titulo"
private const val SEGMENTS = "segmentos"
private const val BELL = "campana"
private const val AVATAR = "avatar"
