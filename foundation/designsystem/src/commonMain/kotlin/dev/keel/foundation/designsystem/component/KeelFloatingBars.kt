package dev.keel.foundation.designsystem.component

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.shadow
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.model.NoticeModel
import dev.keel.foundation.designsystem.model.SearchBarModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import kotlinx.coroutines.delay

/*
 * Floating home bars: fixed at the bottom, over the content. With [GlassState] they are glass.
 */

private const val HINT_INTERVAL_MS = 2_800L

/**
 * The floating entry to Search: a button with rotating suggestions (vertical animation) and glass. It has the shape of
 * [KeelSearchField] (height 48, 20 magnifier in gray, pill) so it reads as the same search; tapping it opens Search,
 * and with `keelSharedBounds("search")` it grows into its field.
 */
@Composable
fun KeelSearchBar(
    model: SearchBarModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    glass: GlassState? = null,
) {
    val colors = KeelTheme.colors
    val hints = model.hints.ifEmpty { listOf(Texts.Design.search) }
    var index by rememberSaveable(hints) { mutableIntStateOf(0) }
    LaunchedEffect(hints) {
        while (hints.size > 1) {
            delay(HINT_INTERVAL_MS)
            index = (index + 1) % hints.size
        }
    }

    FloatingPill(glass = glass, onClick = onClick, modifier = modifier.height(48.dp)) {
        Icon(Icons.Filled.Search, contentDescription = null, tint = colors.textSecondary.color, modifier = Modifier.size(20.dp))
        AnimatedContent(
            targetState = index,
            transitionSpec = {
                (slideInVertically { it } + fadeIn()) togetherWith (slideOutVertically { -it } + fadeOut())
            },
            label = "search-hint", // fixed-text: animation name for tooling, never shown
            modifier = Modifier.weight(1f),
        ) { i ->
            Text(
                hints[i % hints.size],
                style = KeelTheme.typography.bodyLarge,
                color = colors.textSecondary.color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Floating notice (promo, order in progress…) with an optional counter. */
@Composable
fun KeelNoticePill(
    model: NoticeModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    glass: GlassState? = null,
) {
    val colors = KeelTheme.colors
    FloatingPill(glass = glass, onClick = onClick, modifier = modifier) {
        model.leading?.let {
            Box(
                Modifier.size(36.dp).background(colors.accent.color.copy(alpha = 0.25f), CircleShape),
                contentAlignment = Alignment.Center,
            ) { Text(it, fontSize = 18.sp) }
        }
        Column(Modifier.weight(1f)) {
            Text(
                model.title,
                style = KeelTheme.typography.titleSmall,
                color = colors.textPrimary.color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            model.message?.let {
                Text(it, style = KeelTheme.typography.bodySmall, color = colors.textSecondary.color, maxLines = 1)
            }
        }
        model.count?.let {
            Row(
                Modifier
                    .background(colors.surface.color, RoundedCornerShape(percent = 50))
                    .padding(horizontal = Spacing.s, vertical = Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("$it", style = KeelTheme.typography.labelLarge, color = colors.textPrimary.color)
                Icon(Icons.Filled.ArrowUpward, contentDescription = null, modifier = Modifier.size(14.dp), tint = colors.textPrimary.color)
            }
        }
    }
}

/** "Back to top" pill. */
@Composable
fun KeelScrollToTopButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    Surface(onClick = onClick, shape = RoundedCornerShape(percent = 50), color = colors.actionPrimary.color, modifier = modifier) {
        Row(
            Modifier.padding(horizontal = Spacing.m, vertical = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Icon(Icons.Filled.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.onActionPrimary.color)
            Text(Texts.Design.backToTop, style = KeelTheme.typography.labelLarge, color = colors.onActionPrimary.color)
        }
    }
}

/** Base of the floating bars: pill with glass (or solid surface), thin border and content row. */
@Composable
private fun FloatingPill(
    glass: GlassState?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    val colors = KeelTheme.colors
    val shape = RoundedCornerShape(percent = 50)
    val surface = if (glass != null) {
        Modifier.glassEffect(glass, rememberHazeBlurStyle(KeelTheme.glass.bar))
    } else {
        Modifier.background(colors.surface.color)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            // Floats over the content: a soft shadow lifts it off what passes underneath.
            .shadow(elevation = 12.dp, shape = shape, ambientColor = Color.Black.copy(alpha = 0.18f), spotColor = Color.Black.copy(alpha = 0.22f))
            .clip(shape)
            .then(surface)
            .border(BorderStroke(1.dp, colors.border.color.copy(alpha = 0.6f)), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.m, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        content = content,
    )
}
