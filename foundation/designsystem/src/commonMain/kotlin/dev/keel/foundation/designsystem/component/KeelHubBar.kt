package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.widthIn
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.layout.LocalSideNav
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.model.HubNavItemModel
import dev.keel.foundation.model.ActionUri
import dev.keel.foundation.designsystem.motion.keelSharedBounds
import dev.keel.foundation.designsystem.motion.popIn
import dev.keel.foundation.designsystem.motion.rememberGlide
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color

/*
 * The covers' bar: on top, always, the screen title (whatever the server sets: your branch, the
 * app name), the bell and your avatar with your initials (the profile lives only there). Below, the segments. When scrolling down
 * it becomes a single fixed row: segments, bell and avatar; the bar goes from one shape to the other following the finger
 * ([KeelHubMorphBar]).
 *
 * [overMedia] (0 to 1): how much it sits over the blue hero; 1 = white text and glass segments, 0 = the screen's
 * colors.
 */

/**
 * The title on the left; the bell and your avatar on the right. [title] null: nothing goes on the left. With
 * [onTitleClick] the title carries "⌄" and can be tapped (e.g. to switch branch).
 */
@Composable
fun KeelHubTopBar(
    title: String?,
    userName: String,
    onTitleClick: (() -> Unit)?,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
    overMedia: Float = 1f,
    onInboxClick: (() -> Unit)? = null,
    unread: Int = 0,
    profileSelected: Boolean = false,
    /** The bell's action: the inbox grows from it (`keelSharedBounds`). */
    inboxKey: String? = null,
    /** There is something new unseen: gold dot on your avatar. */
    profileNews: Boolean = false,
    /** With the side navigation ([LocalSideNav]): the search goes in the center of this bar. */
    onSearchClick: (() -> Unit)? = null,
) {
    val ink = lerp(KeelTheme.colors.textPrimary.color, Color.White, overMedia.coerceIn(0f, 1f))
    val sideNav = LocalSideNav.current
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = Spacing.m, end = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        if (title == null) Spacer(Modifier.weight(1f)) else Row(
            modifier = Modifier
                .weight(1f)
                .wrapContentWidth(Alignment.Start)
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
        // With the side navigation, your avatar lives in it and the search moves up here.
        if (sideNav && onSearchClick != null) HubSearchField(onSearchClick, overMedia, Modifier.weight(1.4f))
        HubBell(onInboxClick.unlessHidden(inboxKey), unread, inboxKey, overMedia)
        if (!sideNav) HubAvatar(userName, onProfileClick, selected = profileSelected, overMedia = overMedia, news = profileNews)
    }
}

/** The bell does not go without its inbox: with the notices hidden ([inboxKey]) it is not drawn. */
@Composable
internal fun (() -> Unit)?.unlessHidden(inboxKey: String?): (() -> Unit)? =
    if (rememberSectionLock(inboxKey)?.hidden == true) null else this

/** The lock next to a destination's name. */
internal val NavLock = 20.dp

/** The lock on a segment's corner: next to the name, with five destinations, there was no room left for the name. */
internal val SegmentLock = 16.dp

/** From the segment's top right corner: on the bar's edge, above the name, so it covers no letters. */
internal val SegmentLockOffset = DpOffset((-4).dp, (-7).dp)

/** The bar's search on large screens: a pill that opens Search. */
@Composable
private fun HubSearchField(onClick: () -> Unit, overMedia: Float, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    val over = overMedia.coerceIn(0f, 1f)
    Row(
        modifier
            .widthIn(max = 420.dp)
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(lerp(colors.surfaceSecondary.color, Color.White, over))
            .clickable(role = Role.Button, onClickLabel = Texts.Design.search, onClick = onClick)
            .testTag("bar.search")
            .padding(horizontal = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Icon(Icons.Filled.Search, contentDescription = null, tint = colors.textSecondary.color, modifier = Modifier.size(18.dp))
        Text(Texts.Design.searchInApp, style = KeelTheme.typography.bodyMedium, color = colors.textSecondary.color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * The hub's segments: the selected one's pill glides ([rememberGlide]). With none selected (Profile),
 * there is no pill. Over the hero, a glass track and the white pill; on the solid bar, the screen's colors.
 */
@Composable
fun KeelHubSegments(
    items: List<HubNavItemModel>,
    selectedId: String?,
    onSelect: (HubNavItemModel) -> Unit,
    modifier: Modifier = Modifier,
    overMedia: Float = 1f,
    /** false: without the glass track (drawn by [KeelHubMorphBar], which stretches it to the segment that is laid out separately). */
    track: Boolean = true,
) {
    if (items.isEmpty()) return
    val colors = KeelTheme.colors
    val over = overMedia.coerceIn(0f, 1f)
    val selected = items.indexOfFirst { it.id == selectedId }
    val position = rememberGlide(selected.coerceAtLeast(0).toFloat())
    val trackColor = hubTrack(over)
    val pill = lerp(colors.surface.color, Color.White, over)
    val onPill = lerp(colors.textPrimary.color, colors.brand.color, over)
    val idle = lerp(colors.textSecondary.color, Color.White, over)
    Row(
        modifier
            .fillMaxWidth()
            // Painted with its shape and not cut to it: the lock peeks out of the edge.
            .then(if (track) Modifier.background(trackColor, RoundedCornerShape(percent = 50)) else Modifier)
            .padding(4.dp)
            .drawBehind {
                if (selected < 0) return@drawBehind
                val width = size.width / items.size
                drawRoundRect(pill, topLeft = Offset(width * position, 0f), size = Size(width, size.height), cornerRadius = CornerRadius(size.height / 2))
            }
            .selectableGroup(),
    ) {
        items.forEachIndexed { i, item ->
            val on = i == selected
            val lock = rememberSectionLock(item.action)
            Box(Modifier.weight(1f)) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(percent = 50))
                        .selectable(selected = on, role = Role.Tab, onClick = { onSelect(item) })
                        .testTag("nav.${item.id}")
                        .padding(vertical = Spacing.s),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        item.title,
                        style = KeelTheme.typography.labelLarge,
                        color = if (on) onPill else idle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.unavailable(lock),
                    )
                }
                if (lock != null) KeelLockBadge(Modifier.align(Alignment.TopEnd).offset(SegmentLockOffset.x, SegmentLockOffset.y), size = SegmentLock)
            }
        }
    }
}

/** The segments' glass track: over the hero, translucent white; on the solid bar, the screen's gray. */
@Composable
internal fun hubTrack(overMedia: Float): Color =
    lerp(KeelTheme.colors.surfaceSecondary.color, Color.White.copy(alpha = 0.12f), overMedia.coerceIn(0f, 1f))

/** The selected one's pill and its text. */
@Composable
internal fun hubPill(overMedia: Float): Pair<Color, Color> {
    val colors = KeelTheme.colors
    val over = overMedia.coerceIn(0f, 1f)
    return lerp(colors.surface.color, Color.White, over) to lerp(colors.textPrimary.color, colors.brand.color, over)
}

/**
 * The bell's and the avatar's circle: the same glass as the segments' track over the hero and its gray on the
 * solid bar; [selected] turns it into the white pill, like the selected segment. No gold on top, since
 * gold belongs to the hero's actions.
 */
private data class HubChip(val fill: Color, val ink: Color)

@Composable
private fun hubChip(overMedia: Float, selected: Boolean = false): HubChip {
    val colors = KeelTheme.colors
    val over = overMedia.coerceIn(0f, 1f)
    return if (selected) {
        HubChip(lerp(colors.surface.color, Color.White, over), lerp(colors.textPrimary.color, colors.brand.color, over))
    } else {
        HubChip(lerp(colors.surfaceSecondary.color, Color.White.copy(alpha = 0.12f), over), lerp(colors.textPrimary.color, Color.White, over))
    }
}

@Composable
internal fun HubBell(onClick: (() -> Unit)?, unread: Int, key: String?, overMedia: Float) {
    if (onClick == null) return
    val colors = KeelTheme.colors
    val chip = hubChip(overMedia)
    // The notices inbox grows from the bell and returns to it.
    Box(Modifier.keelSharedBounds(key).size(44.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(HubChipSize)
                .clip(CircleShape)
                .background(chip.fill)
                .clickable(onClick = onClick)
                .semantics { contentDescription = if (unread > 0) Texts.Design.noticesUnread(unread) else Texts.Design.notices },
            contentAlignment = Alignment.Center,
        ) {
            Icon(KeelIcons.Bell, contentDescription = null, tint = chip.ink, modifier = Modifier.size(20.dp))
        }
        if (unread > 0) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 6.dp)
                    .popIn()
                    .size(9.dp)
                    .background(colors.error.color, CircleShape),
            )
        }
    }
}

/**
 * Your avatar: your initials in the glass circle; while you are on your profile, the white pill (like the selected
 * segment). Your profile grows from it and returns to it (`keelSharedBounds` with the Profile key). With [news], a gold
 * dot at the top right: there is something new you have not seen.
 */
@Composable
internal fun HubAvatar(name: String, onClick: () -> Unit, selected: Boolean, overMedia: Float, news: Boolean = false) {
    val chip = hubChip(overMedia, selected)
    Box(Modifier.padding(end = Spacing.xs)) {
        Box(
            Modifier
                .keelSharedBounds(ActionUri.PROFILE)
                .size(HubChipSize)
                .clip(CircleShape)
                .background(chip.fill)
                .clickable(onClick = onClick)
                // Only "Profile": without this, VoiceOver merges the initials ("Profile, FP") and it does not read the same as on Android.
                .clearAndSetSemantics {
                    // The name stays "Profile" (flows and screen reader users look for it that way); what is new goes as state.
                    contentDescription = Texts.Common.profile
                    if (news) stateDescription = Texts.Design.somethingNew
                    role = Role.Button
                },
            contentAlignment = Alignment.Center,
        ) {
            val letters = initials(name).ifEmpty { "·" }
            Text(letters, style = KeelTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = chip.ink, maxLines = 1)
        }
        if (news) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .popIn()
                    .size(10.dp)
                    .background(KeelTheme.colors.brandAccent.color, CircleShape),
            )
        }
    }
}

private val HubChipSize = 36.dp
