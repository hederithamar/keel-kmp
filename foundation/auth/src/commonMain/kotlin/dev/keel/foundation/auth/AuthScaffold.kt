package dev.keel.foundation.auth

import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import dev.keel.foundation.designsystem.component.KeelMarkIcon
import dev.keel.foundation.designsystem.layout.windowSize
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.component.KeelBrandSheet
import dev.keel.foundation.designsystem.component.KeelBackdrop
import dev.keel.foundation.designsystem.component.LightStatusBarIcons
import dev.keel.foundation.designsystem.motion.MotionDurations
import dev.keel.foundation.designsystem.motion.MotionEasing
import dev.keel.foundation.designsystem.motion.appearIn
import dev.keel.foundation.designsystem.motion.rememberEntrance
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import kotlinx.coroutines.delay

/** The dotted background: when it starts spreading and how long it takes (sign-up waits for it to finish before sliding to the form). */
private const val BACKDROP_DELAY_MS = 150L
private const val BACKDROP_MS = 1_100

/** Hero height below which a long message steps down a size. */
private val TIGHT_HERO = 320.dp

/** Below this scale the message fades out (below ~0.15 it is no longer visible). */
private const val FADE_FROM = 0.4f
private const val GONE_AT = 0.15f
private const val LONG_TITLE = 70

/**
 * The access screens (sign-in and sign-up): on top, over the brand color (or a campaign's
 * color), the dotted background ([KeelBackdrop], which spreads once) and what people receive ([AuthAppearance.message]: today's
 * message or a campaign); below, the form on a white sheet (the frame is [KeelBrandSheet], the same one as the
 * onboarding welcome). No logo on top: the message is what people receive.
 *
 * When the sheet rises (when dragged or when the keyboard opens) and takes room from the message, the message shrinks toward the
 * sheet instead of going off the top, and if the sheet reaches the top it fades out already small ([messageScale]).
 *
 * Motion with the `motion` pieces: the message and the sheet enter staggered ([appearIn]) and the background spreads with
 * [rememberEntrance]; with "Reduced" or "Off", no movement. Shrinking is not an animation: it follows the finger.
 */
@Composable
fun AuthScaffold(
    appearance: AuthAppearance,
    snackbar: SnackbarHostState,
    modifier: Modifier = Modifier,
    /**
     * true on long forms (sign-up): when the background finishes spreading, the screen slides down on its own so that
     * the whole form and its button are visible. Without full motion, it jumps straight there.
     */
    revealForm: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = KeelTheme.colors
    val message = appearance.message
    val start = message.start?.color ?: colors.brand.color
    val end = message.end?.color ?: colors.brandDeep.color
    val backdrop = rememberEntrance(delayMs = BACKDROP_DELAY_MS, durationMs = BACKDROP_MS)
    val scroll = rememberScrollState()
    val moves = KeelTheme.motion.moves
    if (revealForm) {
        LaunchedEffect(Unit) {
            if (moves) {
                delay(BACKDROP_DELAY_MS + BACKDROP_MS + 100L)
                scroll.animateScrollTo(scroll.maxValue, tween(MotionDurations.LONG + 200, easing = MotionEasing.Standard))
            } else {
                scroll.scrollTo(scroll.maxValue)
            }
        }
    }
    // Light icons over the color above.
    LightStatusBarIcons(enabled = true)

    if (windowSize().twoPane) {
        WideAuth(message, backdrop, scroll, snackbar, Brush.verticalGradient(listOf(start, end)), modifier, content)
        return
    }
    Box(modifier.fillMaxSize().background(Brush.verticalGradient(listOf(start, end)))) {
        KeelBrandSheet(scroll = scroll, hero = { height ->
            KeelBackdrop(backdrop, height, Modifier.windowInsetsPadding(WindowInsets.statusBars))
            // The message at the bottom, next to the sheet. With little height (small screen) a long message steps down a size, so as not to
            // push the form so far; it is never cut off.
            val tight = height < TIGHT_HERO
            val density = LocalDensity.current
            val topInset = WindowInsets.statusBars.getTop(density)
            var messagePx by remember { mutableIntStateOf(0) }
            Column(
                Modifier.fillMaxWidth().heightIn(min = height).windowInsetsPadding(WindowInsets.statusBars).padding(start = Spacing.l, end = Spacing.l, top = Spacing.l, bottom = Spacing.l + Spacing.s),
                verticalArrangement = Arrangement.Bottom,
            ) {
                Column(
                    Modifier
                        .onSizeChanged { messagePx = it.height }
                        .graphicsLayer {
                            // What is left of the hero in view: its height minus what has been slid, minus the status bar and the
                            // bottom margin (the message is measured without scale: graphicsLayer does not change its place).
                            val room = height.toPx() - scroll.value - topInset - (Spacing.l + Spacing.s).toPx()
                            val s = messageScale(room, messagePx.toFloat())
                            scaleX = s
                            scaleY = s
                            alpha = ((s - GONE_AT) / (FADE_FROM - GONE_AT)).coerceIn(0f, 1f)
                            // It shrinks toward the sheet (bottom left), which is what pushes it.
                            transformOrigin = TransformOrigin(0f, 1f)
                        },
                    verticalArrangement = Arrangement.spacedBy(Spacing.s),
                ) {
                    Text(message.eyebrow.uppercase(), style = KeelTheme.text.eyebrow, color = colors.brandAccent.color, modifier = Modifier.appearIn(1))
                    Text(message.title, style = if (tight && message.title.length > LONG_TITLE) KeelTheme.typography.titleLarge else KeelTheme.typography.headlineSmall, color = colors.onBrand.color, modifier = Modifier.appearIn(2))
                    message.subtitle?.let {
                        Text(it, style = KeelTheme.typography.bodySmall, color = colors.onBrand.color.copy(alpha = 0.75f), modifier = Modifier.appearIn(2))
                    }
                }
            }
        }, sheet = content)
        // When sliding (small screen), what is on top does not go under the clock and the battery.
        Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(start))
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing))
    }
}

/**
 * Sign-in and sign-up on a large screen: over the same color, on the left
 * the logo, the dotted background and the message (today's or the campaign's); on the right the form on a white
 * card. If the form does not fit in height (or the keyboard opens), the card slides on its own.
 */
@Composable
private fun WideAuth(
    message: AuthMessage,
    backdrop: Float,
    scroll: ScrollState,
    snackbar: SnackbarHostState,
    background: Brush,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = KeelTheme.colors
    Box(modifier.fillMaxSize().background(background)) {
        Row(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).imePadding().padding(horizontal = Spacing.xl), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Column(Modifier.widthIn(max = WIDE_MESSAGE).appearIn(1), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    Box(Modifier.fillMaxWidth().height(WIDE_BACKDROP)) {
                        KeelMarkIcon(colors.brandAccent.color, Modifier.align(Alignment.CenterStart).size(64.dp))
                        KeelBackdrop(backdrop, WIDE_BACKDROP_HERO)
                    }
                    Text(message.eyebrow.uppercase(), style = KeelTheme.text.eyebrow, color = colors.brandAccent.color, modifier = Modifier.padding(top = Spacing.m))
                    Text(message.title, style = KeelTheme.typography.headlineSmall, color = colors.onBrand.color)
                    message.subtitle?.let { Text(it, style = KeelTheme.typography.bodySmall, color = colors.onBrand.color.copy(alpha = 0.75f)) }
                }
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Column(
                    Modifier.widthIn(max = WIDE_FORM).fillMaxWidth().appearIn(2).clip(RoundedCornerShape(28.dp)).background(colors.surface.color)
                        .verticalScroll(scroll).padding(Spacing.l),
                    verticalArrangement = Arrangement.spacedBy(Spacing.m),
                    content = content,
                )
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing))
    }
}

/** Large screen: what the message, the dotted background (and the hero height it is drawn with) and the card measure. */
private val WIDE_MESSAGE = 380.dp
private val WIDE_BACKDROP = 170.dp
private val WIDE_BACKDROP_HERO = 420.dp
private val WIDE_FORM = 400.dp

/**
 * How large the hero message is: 1 while it fits in the room it has left ([roomPx]) and, when the sheet rises and
 * takes it away, whatever fits (down to 0 if nothing is left). [messagePx]: its natural height; not measured yet, 1.
 */
internal fun messageScale(roomPx: Float, messagePx: Float): Float =
    if (messagePx <= 0f) 1f else (roomPx / messagePx).coerceIn(0f, 1f)

