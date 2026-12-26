package dev.keel.foundation.designsystem.component


import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.model.SectionKeys
import dev.keel.foundation.model.SectionLock
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color

/**
 * What is switched off right now, by key (`SectionLocks.locks` from `foundation:domain`): the app sets it when building its frame (`AppShell`)
 * so that any entry point is drawn as "Unavailable" without each screen passing it along. Without it (previews, tests),
 * nothing is switched off. Justified in `detekt.yml`: it is app state that reaches dozens of pieces.
 */
val LocalSectionLocks = staticCompositionLocalOf<StateFlow<Map<String, SectionLock>>> { MutableStateFlow(emptyMap()) }

/** What is switched off that [action] would open (updates by itself), or null. To draw an entry point as "Unavailable". */
@Composable
fun rememberSectionLock(action: String?): SectionLock? {
    val locks by LocalSectionLocks.current.collectAsState()
    return SectionKeys.lockFor(action, locks)
}

/** How much what is unavailable is dimmed. */
const val UNAVAILABLE_ALPHA = 0.42f

/** Dims what opens a switched-off section ([lock] not null). It still receives the tap: the app shows the reason. */
fun Modifier.unavailable(lock: SectionLock?): Modifier = if (lock == null) this else alpha(UNAVAILABLE_ALPHA)

/**
 * What [action] opens, with its section switched off (`config/sections.json`): dimmed and with the lock in the top
 * right corner. It goes on any card, tile or row that opens content, next to its `clickable`: it still
 * receives the tap and the app shows the sheet with the reason. When available, it changes nothing.
 */
@Suppress("ModifierComposed")
fun Modifier.lockedBy(action: String?): Modifier = composed {
    val lock = rememberSectionLock(action) ?: return@composed this
    val colors = KeelTheme.colors
    val icon = rememberVectorPainter(KeelIcons.Lock)
    val surface = colors.surface.color
    val border = colors.border.color
    val tint = colors.textSecondary.color
    unavailable(lock).drawWithContent {
        drawContent()
        val badge = 22.dp.toPx()
        val inset = 6.dp.toPx()
        val center = Offset(size.width - inset - badge / 2, inset + badge / 2)
        drawCircle(surface, radius = badge / 2, center = center, alpha = 1f / UNAVAILABLE_ALPHA)
        drawCircle(border, radius = badge / 2, center = center, style = Stroke(1.dp.toPx()))
        val iconSize = badge * 0.6f
        translate(center.x - iconSize / 2, center.y - iconSize / 2) {
            with(icon) { draw(Size(iconSize, iconSize), colorFilter = ColorFilter.tint(tint)) }
        }
    }
}

/** The small lock in the corner of a tile or next to a pill. */
@Composable
fun KeelLockBadge(modifier: Modifier = Modifier, size: Dp = 22.dp) {
    val colors = KeelTheme.colors
    Box(
        modifier.testTag("lock.badge").size(size).clip(CircleShape).background(colors.surface.color).border(1.dp, colors.border.color, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(KeelIcons.Lock, contentDescription = null, tint = colors.textSecondary.color, modifier = Modifier.size(size * 0.6f))
    }
}

/** On a card, in place of its button: "🔒 Unavailable" and the server's message. */
@Composable
fun KeelUnavailableNote(lock: SectionLock, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    Column(modifier.testTag("section.unavailable"), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Row(
            Modifier.clip(RoundedCornerShape(50)).background(colors.surfaceSecondary.color).padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(KeelIcons.Lock, contentDescription = null, tint = colors.textSecondary.color, modifier = Modifier.size(14.dp))
            Text(Texts.Design.unavailable, style = KeelTheme.typography.labelMedium, color = colors.textSecondary.color)
        }
        if (lock.message.isNotBlank()) Text(lock.message, style = KeelTheme.typography.bodyMedium, color = colors.textSecondary.color)
    }
}

/** The sheet when tapping something switched off: "{section} is not available right now", the message and "Got it". */
@Composable
fun KeelUnavailableSheet(lock: SectionLock, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    KeelSheet(onDismiss = onDismiss, title = null, modifier = modifier) {
        Column(
            Modifier.fillMaxWidth().padding(top = Spacing.s).testTag("section.sheet"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Box(Modifier.size(56.dp).clip(CircleShape).background(colors.surfaceSecondary.color), contentAlignment = Alignment.Center) {
                Icon(KeelIcons.Lock, contentDescription = null, tint = colors.textSecondary.color, modifier = Modifier.size(28.dp))
            }
            Text(
                Texts.Design.unavailableTitle(lock.title),
                style = KeelTheme.text.sectionTitle,
                color = colors.textPrimary.color,
                textAlign = TextAlign.Center,
            )
            if (lock.message.isNotBlank()) {
                Text(lock.message, style = KeelTheme.typography.bodyMedium, color = colors.textSecondary.color, textAlign = TextAlign.Center)
            }
            KeelButton(ButtonModel(Texts.Design.gotIt), onClick = onDismiss, modifier = Modifier.fillMaxWidth())
        }
    }
}
