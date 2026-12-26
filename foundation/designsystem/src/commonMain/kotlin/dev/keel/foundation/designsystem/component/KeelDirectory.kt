package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.layout.offset
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.motion.keelSharedBounds
import dev.keel.foundation.designsystem.motion.pressScale
import dev.keel.foundation.designsystem.motion.popIn
import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import coil3.compose.AsyncImage
import dev.keel.foundation.designsystem.model.ContactCardModel
import dev.keel.foundation.designsystem.model.IconToken
import dev.keel.foundation.designsystem.model.PersonModel
import dev.keel.foundation.designsystem.model.ResourceItemModel
import dev.keel.foundation.designsystem.model.ResourceKind
import dev.keel.foundation.designsystem.model.TileModel
import dev.keel.foundation.designsystem.model.Tone
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color

/*
 * Directory pieces: who to talk to, how to reach them, resources and grids.
 */

/** List of people on a card: initials (or photo), name, role and email or call buttons. */
@Composable
fun KeelPeopleList(people: List<PersonModel>, onAction: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(KeelTheme.shapes.large.dp))
            .background(colors.surface.color),
    ) {
        people.forEachIndexed { index, person ->
            if (index > 0) Box(Modifier.fillMaxWidth().padding(horizontal = Spacing.m).height(1.dp).background(colors.surfaceSecondary.color))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.m, vertical = Spacing.s + 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                Avatar(person)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(person.name, style = KeelTheme.typography.titleSmall, color = colors.textPrimary.color)
                    person.role?.let { Text(it, style = KeelTheme.typography.bodySmall, color = colors.textSecondary.color) }
                }
                person.phone?.let { phone ->
                    RoundAction(Icons.Filled.Call, Texts.Design.call(person.name)) {
                        onAction("tel:${phone.filter { it.isDigit() || it == '+' }}")
                    }
                }
                person.email?.let { email ->
                    RoundAction(Icons.Filled.Email, Texts.Design.writeTo(person.name)) { onAction("mailto:$email") }
                }
            }
        }
    }
}

@Composable
private fun Avatar(person: PersonModel) {
    val colors = KeelTheme.colors
    Box(
        modifier = Modifier.size(40.dp).clip(CircleShape).background(colors.brand.color),
        contentAlignment = Alignment.Center,
    ) {
        if (person.imageUrl != null) {
            AsyncImage(person.imageUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(40.dp))
        } else {
            Text(initials(person.name), style = KeelTheme.typography.labelLarge, color = colors.onBrand.color)
        }
    }
}

/** "Dr. Jane Doe Smith" → "JD": without the title (anything ending in a period: Dr., Mr., Ms.). */
internal fun initials(name: String): String =
    name.split(" ").filter { it.isNotBlank() && !it.endsWith(".") }.take(2).joinToString("") { it.first().uppercase() }

@Composable
private fun RoundAction(icon: ImageVector, description: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(40.dp).clip(CircleShape).background(KeelTheme.colors.surfaceSecondary.color),
    ) {
        Icon(icon, contentDescription = description, tint = KeelTheme.colors.actionPrimary.color, modifier = Modifier.size(18.dp))
    }
}

/** Featured action with its context: eyebrow, title, text, primary button and secondary links. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KeelContactCard(model: ContactCardModel, onAction: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    val shape = RoundedCornerShape(KeelTheme.shapes.large.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface.color)
            .border(1.5.dp, colors.actionPrimary.color, shape)
            .padding(Spacing.m),
        verticalArrangement = Arrangement.spacedBy(Spacing.s + 2.dp),
    ) {
        model.eyebrow?.let { Text(it.uppercase(), style = KeelTheme.text.eyebrow, color = colors.textAccent.color) }
        model.title?.let { Text(it, style = KeelTheme.text.sectionTitle, color = colors.textPrimary.color) }
        model.text?.let { Text(it, style = KeelTheme.typography.bodyMedium, color = colors.textPrimary.color) }
        model.primary?.let { primary ->
            Text(
                primary.label,
                style = KeelTheme.typography.labelLarge,
                color = colors.onActionPrimary.color,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(KeelTheme.shapes.medium.dp))
                    .background(colors.actionPrimary.color)
                    .clickable(enabled = primary.action != null) { primary.action?.let(onAction) }
                    .padding(vertical = 12.dp),
            )
        }
        if (model.links.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                model.links.forEach { link ->
                    Text(
                        link.label,
                        style = KeelTheme.typography.labelMedium,
                        color = colors.textPrimary.color,
                        modifier = Modifier
                            .clip(RoundedCornerShape(percent = 50))
                            .background(colors.surfaceSecondary.color)
                            .clickable(enabled = link.action != null) { link.action?.let(onAction) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

/** A resource: cover (or "PDF"), title, who it is for, and an arrow or download. */
@Composable
fun KeelResourceRow(model: ResourceItemModel, onAction: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    val press = remember { MutableInteractionSource() }
    Row(
        modifier = modifier.pressScale(press)
            .fillMaxWidth()
            .clip(RoundedCornerShape(KeelTheme.shapes.large.dp))
            .background(colors.surface.color)
            .lockedBy(model.action).clickable(interactionSource = press, indication = LocalIndication.current, enabled = model.action != null) { model.action?.let(onAction) }
            .padding(horizontal = Spacing.m, vertical = Spacing.s + 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        if (model.imageUrl != null) {
            AsyncImage(
                model = model.imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(44.dp)
                    .height(56.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.surfaceSecondary.color),
            )
        } else {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(colors.surfaceSecondary.color),
                contentAlignment = Alignment.Center,
            ) {
                Text(if (model.kind == ResourceKind.Pdf) "PDF" else "WEB", style = KeelTheme.typography.labelSmall, color = colors.actionPrimary.color)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(model.title, style = KeelTheme.typography.titleSmall, color = colors.textPrimary.color, maxLines = 2, overflow = TextOverflow.Ellipsis)
            model.subtitle?.let { Text(it, style = KeelTheme.typography.bodySmall, color = colors.textSecondary.color) }
        }
        Icon(
            if (model.kind == ResourceKind.Pdf) Icons.Filled.Download else IconToken.ChevronRight.imageVector,
            contentDescription = null,
            tint = colors.actionPrimary.color,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** 2-column grid: number or one-line title; one can be marked ("Tu grupo"). */
@Composable
fun KeelTileGrid(tiles: List<TileModel>, onAction: (String) -> Unit, modifier: Modifier = Modifier) {
    // Two columns on a phone; with more width (tablet, desktop) up to four, about 240dp each.
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val columns = (maxWidth / TileMinWidth).toInt().coerceIn(2, 4)
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s + 2.dp)) {
            tiles.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s + 2.dp)) {
                    row.forEach { tile -> Tile(tile, onAction, Modifier.weight(1f)) }
                    repeat(columns - row.size) { Box(Modifier.weight(1f)) }
                }
            }
        }
    }
}

private val TileMinWidth = 240.dp

@Composable
private fun Tile(tile: TileModel, onAction: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    val background = if (tile.selected) colors.brand.color else colors.surface.color
    val content = if (tile.selected) colors.onBrand.color else colors.textPrimary.color
    val secondary = if (tile.selected) colors.brandAccent.color else colors.textSecondary.color
    val press = remember { MutableInteractionSource() }
    val lock = rememberSectionLock(tile.action)
    Column(
        modifier = modifier.pressScale(press).unavailable(lock)
            // Title only: shorter, so seven tiles do not take up half the screen.
            .heightIn(min = if (tile.value == null && tile.subtitle == null) 52.dp else 72.dp)
            .clip(RoundedCornerShape(KeelTheme.shapes.large.dp))
            .background(background)
            .clickable(interactionSource = press, indication = LocalIndication.current, enabled = tile.action != null) { tile.action?.let(onAction) }
            .padding(Spacing.m),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        tile.value?.let { Text(it, style = KeelTheme.typography.headlineSmall, color = if (tile.selected) content else colors.actionPrimary.color) }
        Text(tile.title, style = KeelTheme.typography.titleSmall, color = content)
        tile.subtitle?.let { Text(it, style = KeelTheme.typography.bodySmall, color = secondary) }
    }
}

/** Size of a carousel card: three show and a bit of the fourth, as a hint that it scrolls. */
private val CarouselCard = 112.dp

/**
 * Square cards in a scrolling row. With an image, the logo fills the card; without one,
 * the tone color with its icon on top and the name below.
 */
@Composable
fun KeelTileCarousel(tiles: List<TileModel>, onAction: (String) -> Unit, modifier: Modifier = Modifier) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = Spacing.m),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s + 2.dp),
    ) {
        items(tiles) { tile -> CarouselTile(tile, onAction) }
    }
}

@Composable
private fun CarouselTile(tile: TileModel, onAction: (String) -> Unit) {
    val colors = KeelTheme.colors
    val (background, content) = when (tile.tone) {
        Tone.Brand -> colors.brand.color to colors.onBrand.color
        Tone.Campaign -> colors.campaign.color to colors.onCampaign.color
        Tone.Accent -> colors.accent.color to colors.onAccent.color
        Tone.Soft -> colors.surfaceSecondary.color to colors.actionPrimary.color
    }
    val accent = if (tile.tone == Tone.Accent) colors.onAccent.color else colors.brandAccent.color
    val press = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier.pressScale(press)
            .size(CarouselCard)
            .clip(RoundedCornerShape(KeelTheme.shapes.large.dp))
            .background(if (tile.imageUrl != null) colors.brandDeep.color else background)
            .lockedBy(tile.action).clickable(interactionSource = press, indication = LocalIndication.current, enabled = tile.action != null) { tile.action?.let(onAction) }
            .semantics(mergeDescendants = true) { contentDescription = tile.title },
    ) {
        if (tile.imageUrl != null) {
            AsyncImage(
                model = tile.imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        } else {
            KeelIcons.named(tile.icon)?.let {
                Icon(it, contentDescription = null, tint = accent, modifier = Modifier.padding(Spacing.m).size(26.dp))
            }
            Text(
                tile.title,
                style = KeelTheme.typography.titleSmall,
                color = content,
                maxLines = 2,
                modifier = Modifier.align(Alignment.BottomStart).padding(Spacing.m),
            )
        }
    }
}

private val CircleSize = 60.dp

/**
 * Circles in a scrolling row, with the name below: the logo ([TileModel.imageUrl])
 * fills the circle; without it, the line icon in the brand color on the secondary surface. More discreet than the verticals' cards.
 */
@Composable
fun KeelTileCircles(tiles: List<TileModel>, onAction: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = Spacing.m),
        horizontalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        items(tiles) { tile ->
            val press = remember { MutableInteractionSource() }
            Column(
                modifier = Modifier.keelSharedBounds(tile.action).lockedBy(tile.action).pressScale(press)
                    // Width for "Adolescentes" on one line.
                    .width(86.dp)
                    .clip(RoundedCornerShape(KeelTheme.shapes.medium.dp))
                    .clickable(interactionSource = press, indication = LocalIndication.current, enabled = tile.action != null) { tile.action?.let(onAction) }
                    .padding(vertical = Spacing.xs),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(CircleSize)
                        .clip(CircleShape)
                        .background(if (tile.selected) colors.brand.color else colors.surfaceSecondary.color)
                        // Its own (tile.selected): ring in the accent, more visible than the border of the others.
                        .border(if (tile.selected) 3.dp else 1.dp, if (tile.selected) colors.brandAccent.color else colors.border.color, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    val badge = GroupBadges.of(tile.badge)
                    if (badge != null) {
                        badge.Badge(tile.badge!!, Modifier.matchParentSize())
                    } else if (tile.imageUrl != null) {
                        AsyncImage(
                            model = tile.imageUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize(),
                        )
                    } else {
                        KeelIcons.named(tile.icon)?.let {
                            Icon(
                                it,
                                contentDescription = null,
                                tint = if (tile.selected) colors.brandAccent.color else colors.actionPrimary.color,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                }
                Text(
                    tile.title,
                    style = KeelTheme.typography.labelMedium,
                    color = colors.textPrimary.color,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                tile.subtitle?.let {
                    Text(it, style = KeelTheme.typography.labelSmall, color = colors.textAccent.color, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/**
 * Launcher-style 4-column grid ("All"): the destination's icon ([KeelAppIcon]: its identity color,
 * or [TileModel.background] if it is a vertical) and the name below (up to two lines). The first time, the tiles appear one after another with a short bounce
 * ([popIn], respects the motion level); on returning to the screen they do not.
 */
@Composable
fun KeelTileApps(tiles: List<TileModel>, onAction: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        tiles.chunked(APPS_COLUMNS).forEachIndexed { rowIndex, row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEachIndexed { columnIndex, tile ->
                    val index = rowIndex * APPS_COLUMNS + columnIndex
                    val press = remember { MutableInteractionSource() }
                    val lock = rememberSectionLock(tile.action)
                    Column(
                        modifier = Modifier.weight(1f).popIn(index).pressScale(press)
                            .clip(RoundedCornerShape(KeelTheme.shapes.medium.dp))
                            .clickable(interactionSource = press, indication = LocalIndication.current, enabled = tile.action != null) {
                                tile.action?.let(onAction)
                            }
                            .padding(vertical = Spacing.xs),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs + 2.dp),
                    ) {
                        Box {
                            Box(Modifier.unavailable(lock)) {
                                val badge = GroupBadges.of(tile.badge)
                                if (badge != null) {
                                    // A group: its badge, the size of the box.
                                    badge.Badge(tile.badge!!, Modifier.size(AppsIconBox))
                                } else {
                                    KeelAppIcon(tile.icon, background = tile.background?.color, size = AppsIconBox)
                                }
                            }
                            // It peeks out no more than the tile's padding: beyond it, the tile's shape cuts it.
                            if (lock != null) KeelLockBadge(Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = -Spacing.xs))
                        }
                        Text(
                            tile.title,
                            style = KeelTheme.typography.labelSmall,
                            color = colors.textPrimary.color,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 2.dp).unavailable(lock),
                        )
                    }
                }
                repeat(APPS_COLUMNS - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

private const val APPS_COLUMNS = 4
private val AppsIconBox = 54.dp
