package dev.keel.foundation.onboarding.tips

import dev.keel.foundation.common.AppIdentity

import dev.keel.foundation.common.DebugOverrides
import androidx.compose.foundation.background
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.component.KeelButton
import dev.keel.foundation.designsystem.component.KeelIcons
import dev.keel.foundation.designsystem.component.KeelSheet
import dev.keel.foundation.designsystem.component.KeelSpotlight
import dev.keel.foundation.designsystem.component.KeelTipCard
import dev.keel.foundation.designsystem.component.LocalTipAnchors
import dev.keel.foundation.designsystem.component.TipAnchors
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.model.ButtonStyle
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.launch

/**
 * On top of home: the walkthrough or the what's-new item that is due. It goes in the layer above the navigation (KeelApp,
 * `onNavigationReady`) and reads where each element of [LocalTipAnchors] is.
 *
 * - It waits for home to finish settling before asking ([SETTLE_MS]).
 * - When the app opens only the walkthrough (new accounts); an important what's-new item, when returning to home ([Tips.forHome]).
 * - The one you tapped in the «Lo nuevo» notice ([Tips.requested]) appears as soon as you ask for it.
 * - A mark whose element is not on screen is skipped; if none is, the walkthrough ends without being shown.
 * - A what's-new item with a visible anchor appears as a mark (N2); without an anchor, or if it is not in view, as a sheet (N1).
 */
@Composable
fun TipsHost(tips: Tips, atHome: Boolean, onAction: (String) -> Unit, onOpenWhatsNew: () -> Unit = {}) {
    val anchors = LocalTipAnchors.current ?: return
    val scope = rememberCoroutineScope()
    var current by remember { mutableStateOf<HomeTip?>(null) }
    // How many times it has reached home in this opening: the first is on opening the app.
    var arrivals by remember { mutableIntStateOf(0) }
    val requested by tips.requested.collectAsState()
    LaunchedEffect(atHome) {
        if (!atHome) return@LaunchedEffect
        arrivals++
        // Automated tests (debug only) that do not test this: home with nothing on top.
        if (current != null || DebugOverrides.noTips) return@LaunchedEffect
        delay(SETTLE_MS)
        current = tips.forHome(returning = arrivals > 1)
    }
    LaunchedEffect(requested) {
        requested?.let {
            current = it
            tips.clearRequest()
        }
    }
    if (!atHome) return
    when (val tip = current) {
        is HomeTip.Tour -> Tour(tip.steps, anchors) { skipped, shown ->
            current = null
            scope.launch { tips.tourFinished(skipped, shown) }
        }
        is HomeTip.Novelty -> Novelty(
            tip.news,
            tip.more,
            anchors,
            onClose = { opened ->
                current = null
                tips.newsClosed(tip.news.id, opened)
                if (opened) tip.news.action?.let(onAction)
            },
            onOpenAll = {
                current = null
                tips.newsClosed(tip.news.id, false)
                onOpenWhatsNew()
            },
        )
        null -> Unit
    }
}

/**
 * The walkthrough's marks, one after another. They count the ones on screen at the start and the ones that know how to show
 * themselves ([TipAnchors.hasReveal], the navigation). Before each one its element is shown; if it does not appear in [REVEAL_TIMEOUT_MS],
 * that mark is skipped. While it appears, the gap stays where it was, with no bubble.
 */
@Composable
private fun Tour(steps: List<TourStep>, anchors: TipAnchors, onDone: (skipped: Boolean, shown: Int) -> Unit) {
    val visible = remember(steps) { steps.filter { anchors.boundsOf(it.anchor) != null || anchors.hasReveal(it.anchor) } }
    var index by remember { mutableIntStateOf(0) }
    var lastHole by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    val currentOnDone by rememberUpdatedState(onDone)
    LaunchedEffect(visible) { if (visible.isEmpty()) currentOnDone(false, 0) }
    val step = visible.getOrNull(index) ?: return
    val last = index == visible.lastIndex
    var ready by remember(step.anchor) { mutableStateOf(false) }
    val (above, below) = clearance()
    LaunchedEffect(step.anchor) {
        anchors.bringIntoView(step.anchor, above, below)
        val shown = withTimeoutOrNull(REVEAL_TIMEOUT_MS) {
            snapshotFlow { anchors.boundsOf(step.anchor) }.first { it != null }
        }
        if (shown == null) {
            if (last) currentOnDone(false, index) else index++
        } else {
            delay(REVEAL_SETTLE_MS)
            ready = true
        }
    }
    val current = anchors.boundsOf(step.anchor)
    val hole = (if (ready) current else null) ?: lastHole ?: current ?: return
    if (ready && current != null) lastHole = current
    KeelSpotlight(hole) {
        if (ready) {
            KeelTipCard(
                step = index + 1,
                steps = visible.size,
                title = step.title,
                text = step.text,
                primary = if (last) Texts.Common.done else Texts.Onboarding.tourNext,
                onPrimary = { if (last) onDone(false, visible.size) else index++ },
                secondary = if (last) null else Texts.Onboarding.skip,
                onSecondary = { onDone(true, index + 1) },
            )
        }
    }
}

/** A what's-new item: a mark in place if its element is in view; if not, the sheet with "Verlo". */
@Composable
private fun Novelty(news: News, more: Int, anchors: TipAnchors, onClose: (opened: Boolean) -> Unit, onOpenAll: () -> Unit) {
    val hole = news.anchor?.let(anchors::boundsOf)
    if (hole != null) {
        val (above, below) = clearance()
        LaunchedEffect(news.anchor) { anchors.bringIntoView(news.anchor, above, below) }
        KeelSpotlight(hole) {
            KeelTipCard(
                eyebrow = Texts.Onboarding.new,
                title = news.title,
                text = news.text,
                primary = Texts.Design.gotIt,
                onPrimary = { onClose(false) },
                secondary = if (news.action != null) news.button ?: Texts.Onboarding.seeIt else null,
                onSecondary = { onClose(true) },
            )
        }
        return
    }
    NoveltySheet(news, more, onClose, onOpenAll)
}

/**
 * A new feature's sheet: the «Nuevo en Keel · fecha» label, the title,
 * what it is for, up to 3 steps and a button with a verb, with side margins. «Después» closes it (it stays in Lo nuevo en Keel). If there are more unseen, it leads to the list.
 */
@Composable
private fun NoveltySheet(news: News, more: Int, onClose: (opened: Boolean) -> Unit, onOpenAll: () -> Unit) {
    val colors = KeelTheme.colors
    // With no preview: the text with more room at the sides than the sheet.
    KeelSheet(onDismiss = { onClose(false) }, title = null) {
        Column(Modifier.padding(horizontal = Spacing.s)) {
            Text(
                listOfNotNull(Texts.Onboarding.newIn(AppIdentity.NAME), news.dateLabel).joinToString(" · ").uppercase(),
                style = KeelTheme.text.eyebrow,
                color = colors.textAccent.color,
                modifier = Modifier.background(colors.surfaceSecondary.color, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp),
            )
            Spacer(Modifier.height(Spacing.s))
            Text(news.title, style = KeelTheme.typography.headlineSmall, color = colors.textPrimary.color, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(Spacing.xs))
            Text(news.text, style = KeelTheme.typography.bodyLarge, color = colors.textSecondary.color)
            if (news.steps.isNotEmpty()) {
                Spacer(Modifier.height(Spacing.m))
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    news.steps.forEachIndexed { i, step ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                            Box(Modifier.size(26.dp).clip(CircleShape).background(colors.surfaceSecondary.color), contentAlignment = Alignment.Center) {
                                Text("${i + 1}", style = KeelTheme.typography.labelMedium, color = colors.textPrimary.color)
                            }
                            Text(step, style = KeelTheme.typography.bodyMedium, color = colors.textPrimary.color)
                        }
                    }
                }
            }
            Spacer(Modifier.height(Spacing.l))
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                if (news.action != null) KeelButton(ButtonModel(news.button ?: Texts.Onboarding.seeIt), onClick = { onClose(true) })
                KeelButton(ButtonModel(Texts.Onboarding.later, style = ButtonStyle.Text), onClick = { onClose(false) })
                if (more > 0) {
                    Text(
                        Texts.Onboarding.moreNews(more),
                        style = KeelTheme.typography.labelLarge,
                        color = colors.actionPrimary.color,
                        modifier = Modifier.align(Alignment.CenterHorizontally).clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenAll).padding(Spacing.xs),
                    )
                }
            }
        }
    }
}

/** How long it waits for a mark's element to appear, and how long it lets it finish settling. */
private const val REVEAL_TIMEOUT_MS = 3_000L
private const val REVEAL_SETTLE_MS = 150L

/** What home waits to settle (and for the sections to register where they ended up) before marking something. */
private const val SETTLE_MS = 1_200L

/** What the top bar and the floating search cover on home, in px: the mark leaves that space free. */
@Composable
private fun clearance(): Pair<Float, Float> = with(androidx.compose.ui.platform.LocalDensity.current) {
    CLEAR_ABOVE.toPx() to CLEAR_BELOW.toPx()
}

private val CLEAR_ABOVE = 120.dp
private val CLEAR_BELOW = 150.dp
