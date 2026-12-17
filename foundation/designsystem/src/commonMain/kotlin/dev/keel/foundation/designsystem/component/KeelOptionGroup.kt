package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.sp
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.model.IconToken
import dev.keel.foundation.designsystem.motion.appearIn
import dev.keel.foundation.designsystem.motion.pressScale
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.model.ButtonStyle
import dev.keel.foundation.designsystem.model.OptionModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color

/** [KeelOptionGroup] as tiles: equal cards in a row ("Yours" in Profile). */
const val OPTION_LAYOUT_TILES = "tiles"

/**
 * A group of options (Profile): the title as a section title and its plain rows
 * in a card with a border: the name on the left and, on the right, the value in gray ("Center", "All") or a counter
 * in red, with its arrow. A long value goes below the name.
 *
 * [layout] [OPTION_LAYOUT_TILES]: the options as gradient cards that scroll ("Yours"). Rows with
 * [OptionModel.style] go outside the card: `featured` as a row with a cover ("Your role"), `button` as a button
 * with a border and `danger` in red, centered. [footer]: a small centered note at the end (the app's version).
 */
@Composable
fun KeelOptionGroup(
    title: String?,
    items: List<OptionModel>,
    onClick: (OptionModel) -> Unit,
    modifier: Modifier = Modifier,
    layout: String? = null,
    footer: String? = null,
) {
    val colors = KeelTheme.colors
    Column(modifier.fillMaxWidth().padding(horizontal = Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        title?.takeIf { it.isNotBlank() }?.let {
            Text(it, style = KeelTheme.typography.titleMedium.copy(fontSize = 17.sp), color = colors.textPrimary.color, modifier = Modifier.padding(top = Spacing.xs))
        }
        if (layout == OPTION_LAYOUT_TILES) {
            OptionTiles(items, onClick)
        } else {
            val rows = items.filter { it.style == null }
            if (rows.isNotEmpty()) {
                KeelTypeRowCard {
                    rows.forEachIndexed { i, item ->
                        if (i > 0) Box(Modifier.padding(start = Spacing.m).fillMaxWidth().height(1.dp).background(colors.border.color))
                        // The frame arrives with its section; the rows come in one after another.
                        Box(Modifier.appearIn(i)) { OptionRow(item, onClick) }
                    }
                }
            }
            items.filter { it.style != null }.forEach { item ->
                when (item.style) {
                    OptionModel.STYLE_FEATURED -> KeelTypeRowCard {
                        KeelTypeRow(
                            title = item.subtitle?.takeIf { it.isNotBlank() } ?: item.title,
                            onClick = item.action?.let { { onClick(item) } },
                            family = ColorFamilies.Slate,
                            eyebrow = item.title,
                            actionLabel = Texts.Design.open,
                            tag = item.tag,
                        )
                    }
                    OptionModel.STYLE_BUTTON -> KeelButton(
                        ButtonModel(item.title, style = ButtonStyle.Secondary),
                        onClick = { onClick(item) },
                        modifier = Modifier.padding(top = Spacing.s).optionTag(item),
                    )
                    OptionModel.STYLE_DANGER -> Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(KeelTheme.shapes.medium.dp))
                            .clickable { onClick(item) }
                            .optionTag(item)
                            .padding(vertical = Spacing.s),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(item.title, style = KeelTheme.typography.titleSmall, color = colors.error.color)
                        item.subtitle?.let {
                            Text(it, style = KeelTheme.typography.bodySmall, color = colors.textSecondary.color, textAlign = TextAlign.Center)
                        }
                    }
                    else -> OptionRow(item, onClick)
                }
            }
        }
        footer?.takeIf { it.isNotBlank() }?.let {
            Text(
                it,
                style = KeelTheme.typography.bodySmall,
                color = colors.textSecondary.color,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = Spacing.s),
            )
        }
    }
}

/** A plain row: the name, the value or counter on the right and the arrow. A long value goes below. */
@Composable
private fun OptionRow(item: OptionModel, onClick: (OptionModel) -> Unit) {
    val colors = KeelTheme.colors
    val count = item.count?.takeIf { it > 0 }
    val subtitle = item.subtitle?.takeIf { it.isNotBlank() }
    val right = item.value?.takeIf { it.isNotBlank() } ?: subtitle?.takeIf { it.length <= SHORT_VALUE }
    val below = subtitle?.takeIf { it != right }
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (item.action != null) Modifier.clickable { onClick(item) } else Modifier)
            .optionTag(item)
            .padding(horizontal = Spacing.m, vertical = Spacing.m - 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(item.title, style = KeelTheme.typography.bodyLarge, color = colors.textPrimary.color, maxLines = 1, overflow = TextOverflow.Ellipsis)
            below?.let { Text(it, style = KeelTheme.typography.bodySmall, color = colors.textSecondary.color, maxLines = 2, overflow = TextOverflow.Ellipsis) }
        }
        when {
            count != null -> CountBadge(count)
            right != null -> Text(right, style = KeelTheme.typography.bodyMedium, color = colors.textSecondary.color, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 160.dp))
        }
        if (item.action != null) Icon(IconToken.ChevronRight.imageVector, contentDescription = null, tint = colors.textSecondary.color, modifier = Modifier.size(20.dp))
    }
}

/** Up to this length a value goes on the right of the row; longer, below the name. */
private const val SHORT_VALUE = 28

/**
 * "Yours": each option as a gradient card of its family, which scrolls: the name in gold, the value in
 * white and its counter. The card stays still on arrival and its text comes in staggered ([appearIn]); they shrink when
 * tapped.
 */
@Composable
private fun OptionTiles(items: List<OptionModel>, onClick: (OptionModel) -> Unit) {
    val colors = KeelTheme.colors
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.s + 2.dp)) {
        items.forEachIndexed { i, item ->
            val family = tileFamily(item.tone)
            val press = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .width(150.dp)
                    .pressScale(press)
                    .clip(RoundedCornerShape(KeelTheme.shapes.large.dp))
                    .background(Brush.linearGradient(listOf(family.deep, family.bright)))
                    .then(if (item.action != null) Modifier.clickable(interactionSource = press, indication = LocalIndication.current) { onClick(item) } else Modifier)
                    .optionTag(item)
                    .padding(Spacing.m - 2.dp),
            ) {
                Column(Modifier.appearIn(i), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(item.title.uppercase(), style = KeelTheme.text.eyebrow, color = colors.brandAccent.color, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(item.subtitle?.takeIf { it.isNotBlank() } ?: item.title, style = KeelTheme.typography.titleSmall, color = colors.onBrand.color, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis)
                }
                item.count?.takeIf { it > 0 }?.let { Box(Modifier.align(Alignment.TopEnd)) { CountBadge(it) } }
            }
        }
    }
}

/** The family of a "Yours" card by its tone: `campaign` in teal, `success` in green, `accent` in amber; the rest, in navy. */
private fun tileFamily(tone: String?): ColorFamily = when (tone) {
    "campaign" -> ColorFamilies.Teal
    "success" -> ColorFamilies.Green
    "accent" -> ColorFamilies.Amber
    else -> ColorFamilies.Slate
}

@Composable
private fun CountBadge(count: Int) {
    val colors = KeelTheme.colors
    Text(
        "$count",
        style = KeelTheme.typography.labelMedium,
        color = colors.onError.color,
        modifier = Modifier.background(colors.error.color, RoundedCornerShape(percent = 50)).padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

private fun Modifier.optionTag(item: OptionModel): Modifier = item.tag?.takeIf { it.isNotBlank() }?.let { testTag(it) } ?: this
