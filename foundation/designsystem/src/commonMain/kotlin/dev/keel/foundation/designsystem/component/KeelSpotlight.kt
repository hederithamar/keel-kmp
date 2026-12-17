package dev.keel.foundation.designsystem.component

import dev.keel.foundation.common.attempt
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.relocation.bringIntoView
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.model.ButtonStyle
import dev.keel.foundation.designsystem.motion.popIn
import dev.keel.foundation.designsystem.motion.rememberSmooth
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color

/**
 * Where each element that the walkthrough or a what's-new can mark is, in the window ([tipAnchor]). The app provides it
 * once ([LocalTipAnchors], in AppShell) so that home registers and the layer on top reads.
 */
@Stable
class TipAnchors {
    private val bounds = mutableStateMapOf<String, Rect>()
    private val bringers = mutableMapOf<String, suspend (Rect) -> Unit>()
    private val sizes = mutableMapOf<String, androidx.compose.ui.geometry.Size>()
    private val reveals = mutableMapOf<String, suspend () -> Unit>()

    /** Where [id] is now; null if it is not on screen (another screen, section off, out of view). */
    fun boundsOf(id: String): Rect? = bounds[id]?.takeIf { it.width > 0f && it.height > 0f }

    /**
     * Scrolls the list so that [id] is fully visible before marking it, leaving [above] and [below] (px) free: the list
     * passes under the top bar and the floating search, so "on screen" is not enough.
     */
    suspend fun bringIntoView(id: String, above: Float = 0f, below: Float = 0f) {
        // First that it exists (e.g. a section not yet composed) and then, if it is already there, that it is fully visible.
        reveals[id]?.let { reveal -> attempt { reveal() } }
        val size = sizes[id] ?: return
        attempt { bringers[id]?.invoke(Rect(0f, -above, size.width, size.height + below)) }
    }

    internal fun put(id: String, rect: Rect, size: androidx.compose.ui.geometry.Size, bring: suspend (Rect) -> Unit) {
        bounds[id] = rect; sizes[id] = size; bringers[id] = bring
    }
    /** [id] knows how to show itself even if it is not on screen now (e.g. the navigation, which appears when scrolling down). */
    fun hasReveal(id: String): Boolean = id in reveals

    internal fun remove(id: String) { bounds.remove(id); sizes.remove(id); bringers.remove(id) }
    internal fun putReveal(id: String, reveal: suspend () -> Unit) { reveals[id] = reveal }
    internal fun removeReveal(id: String) { reveals.remove(id) }
}

val LocalTipAnchors = staticCompositionLocalOf<TipAnchors?> { null }

/**
 * Marks this element as [id] for the walkthrough and what's-new items (`section:{id}` on home's sections,
 * `home:search`, `home:branch`…). Without [LocalTipAnchors] it does nothing. [reveal]: how to show it before marking it
 * when scrolling to it is not enough (e.g. the top bar looks solid only with the list at the top).
 */
fun Modifier.tipAnchor(id: String, reveal: (suspend () -> Unit)? = null): Modifier = this then TipAnchorElement(id, reveal)

private class TipAnchorElement(val id: String, val reveal: (suspend () -> Unit)?) : ModifierNodeElement<TipAnchorNode>() {
    override fun create() = TipAnchorNode(id, reveal)
    override fun update(node: TipAnchorNode) = node.update(id, reveal)
    override fun equals(other: Any?) = other is TipAnchorElement && other.id == id && other.reveal === reveal
    override fun hashCode() = 31 * id.hashCode() + (reveal?.hashCode() ?: 0)
}

/** Registers where the element ended up while it is on screen and forgets it when it leaves. */
private class TipAnchorNode(private var id: String, private var reveal: (suspend () -> Unit)?) :
    Modifier.Node(), GlobalPositionAwareModifierNode, CompositionLocalConsumerModifierNode {
    private var anchors: TipAnchors? = null
    private var revealing = false
    private val bring: suspend (Rect) -> Unit = { rect -> if (isAttached) bringIntoView { rect } }

    override fun onAttach() {
        anchors = currentValueOf(LocalTipAnchors)
        register()
    }

    override fun onDetach() {
        unregister()
        anchors = null
    }

    fun update(nextId: String, nextReveal: (suspend () -> Unit)?) {
        val same = nextId == id && (nextReveal != null) == revealing
        if (!same) unregister()
        id = nextId
        reveal = nextReveal
        if (!same && isAttached) register()
    }

    private fun register() {
        revealing = reveal != null
        // Always calls the current one, even if the screen was recomposed with another.
        if (revealing) anchors?.putReveal(id) { reveal?.invoke() }
    }

    private fun unregister() {
        anchors?.remove(id)
        if (revealing) anchors?.removeReveal(id)
        revealing = false
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        anchors?.put(id, coordinates.boundsInWindow(), androidx.compose.ui.geometry.Size(coordinates.size.width.toFloat(), coordinates.size.height.toFloat()), bring)
    }
}

/**
 * How to show [id] when it is not on screen yet (home's navigation only exists when scrolling down): the walkthrough does not
 * skip that mark, it calls [reveal] and waits for it to appear. It goes on something that is always there (the screen), not on the
 * element.
 */
@Composable
fun TipReveal(id: String, reveal: suspend () -> Unit) {
    val anchors = LocalTipAnchors.current ?: return
    val current = androidx.compose.runtime.rememberUpdatedState(reveal)
    DisposableEffect(anchors, id) {
        anchors.putReveal(id) { current.value() }
        onDispose { anchors.removeReveal(id) }
    }
}

/**
 * The walkthrough's and what's-new items' mark: darkens the whole screen
 * except [hole] (in window coordinates, e.g. from [TipAnchors.boundsOf]), gives it an outline in the accent and places [card]
 * below the hole or, if it does not fit, above.
 *
 * - It takes the whole screen and keeps the touches: the app underneath does not respond while it is up.
 * - The scrim comes in with a fade and the hole slides when the mark changes ([rememberSmooth]); the card, with [popIn].
 *   Without motion, everything appears in place.
 */
@Composable
fun KeelSpotlight(
    hole: Rect,
    modifier: Modifier = Modifier,
    /** The card's color: the tip pointing at the hole goes the same (the [KeelTipCard] bubble is in the brand color). */
    pointer: Color = KeelTheme.colors.brand.color,
    card: @Composable () -> Unit,
) {
    val colors = KeelTheme.colors
    var origin by remember { mutableStateOf(Offset.Zero) }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val veil = rememberSmooth(if (shown) 1f else 0f)
    val pad = with(androidx.compose.ui.platform.LocalDensity.current) { 6.dp.toPx() }
    val left = rememberSmooth(hole.left - pad)
    val top = rememberSmooth(hole.top - pad)
    val right = rememberSmooth(hole.right + pad)
    val bottom = rememberSmooth(hole.bottom + pad)
    val ring = colors.brandAccent.color
    Box(
        modifier
            .fillMaxSize()
            .onGloballyPositioned { origin = it.positionInWindow() }
            .pointerInput(Unit) { detectTapGestures { } },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val r = 24.dp.toPx()
            val local = Rect(left - origin.x, top - origin.y, right - origin.x, bottom - origin.y)
            val path = Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(Offset.Zero, size))
                addRoundRect(RoundRect(local, CornerRadius(r)))
            }
            drawPath(path, Color(0xFF071423).copy(alpha = 0.62f * veil))
            drawRoundRect(
                ring.copy(alpha = veil),
                topLeft = local.topLeft,
                size = local.size,
                cornerRadius = CornerRadius(r),
                style = Stroke(2.dp.toPx()),
            )
        }
        // The card: below the hole if it fits, otherwise above; centered across the width, at most 360 wide. The tip comes out of
        // the edge facing the hole, at the height of its center (without leaving the rounded corners).
        val density = androidx.compose.ui.platform.LocalDensity.current
        val gap = with(density) { 16.dp.roundToPx() }
        val side = with(density) { Spacing.m.roundToPx() }
        val corner = with(density) { 28.dp.roundToPx() }
        val caretW = with(density) { 22.dp.roundToPx() }
        val caretH = with(density) { 10.dp.roundToPx() }
        Layout(
            content = {
                Box(Modifier.widthIn(max = 360.dp).padding(horizontal = Spacing.m).popIn()) { card() }
                Caret(pointer, up = true, Modifier.popIn())
                Caret(pointer, up = false, Modifier.popIn())
            },
        ) { measurables, constraints ->
            val placeable = measurables[0].measure(Constraints(maxWidth = constraints.maxWidth))
            val up = measurables[1].measure(Constraints.fixed(caretW, caretH))
            val down = measurables[2].measure(Constraints.fixed(caretW, caretH))
            val holeTop = (hole.top - pad - origin.y).toInt()
            val holeBottom = (hole.bottom + pad - origin.y).toInt()
            val below = holeBottom + gap
            val fitsBelow = below + placeable.height <= constraints.maxHeight - gap
            val y = if (fitsBelow) below else (holeTop - gap - placeable.height).coerceAtLeast(gap)
            val x = (constraints.maxWidth - placeable.width) / 2
            val cardLeft = x + side
            val cardRight = x + placeable.width - side
            val center = ((hole.left + hole.right) / 2 - origin.x).toInt() - caretW / 2
            val caretX = center.coerceIn(cardLeft + corner, (cardRight - corner - caretW).coerceAtLeast(cardLeft + corner))
            // Only if it really ended up next to the hole (above it does not always fit snugly).
            val showCaret = if (fitsBelow) true else y + placeable.height + gap >= holeTop - 1
            layout(constraints.maxWidth, constraints.maxHeight) {
                placeable.place(x, y)
                if (showCaret) {
                    if (fitsBelow) up.place(caretX, y - caretH + 1) else down.place(caretX, y + placeable.height - 1)
                }
            }
        }
    }
}

/** The bubble's little tip: a triangle pointing up or down. */
@Composable
private fun Caret(color: Color, up: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val path = Path().apply {
            if (up) {
                moveTo(0f, size.height); lineTo(size.width / 2, 0f); lineTo(size.width, size.height)
            } else {
                moveTo(0f, 0f); lineTo(size.width / 2, size.height); lineTo(size.width, 0f)
            }
            close()
        }
        drawPath(path, color)
    }
}

/**
 * A mark's bubble: card in the brand color, so it is not confused
 * with the app's white cards.
 * - On top, the walkthrough's progress ([step] of [steps]) in segments across the width with "2/4" on the right; a what's-new item, with no
 *   progress, carries [eyebrow] ("New").
 * - Title, text and, below, [secondary] ("Skip", "See it") as text on the left and [primary] ("Next →",
 *   "Done", "Got it") in an accent pill on the right.
 */
@Composable
fun KeelTipCard(
    title: String,
    text: String,
    primary: String,
    onPrimary: () -> Unit,
    modifier: Modifier = Modifier,
    step: Int? = null,
    steps: Int? = null,
    eyebrow: String? = null,
    secondary: String? = null,
    onSecondary: () -> Unit = {},
) {
    val colors = KeelTheme.colors
    val shape = RoundedCornerShape(22.dp)
    val onBrand = colors.onBrand.color
    val accent = colors.brandAccent.color
    Column(
        modifier
            .fillMaxWidth()
            .shadow(16.dp, shape)
            .clip(shape)
            .background(colors.brand.color)
            .padding(start = Spacing.m + 2.dp, end = Spacing.m + 2.dp, top = Spacing.m, bottom = Spacing.m)
            .semantics { paneTitle = title; liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        if (step != null && steps != null && steps > 1) {
            Row(
                Modifier.fillMaxWidth().padding(bottom = Spacing.xs).semantics(mergeDescendants = true) {},
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                repeat(steps) { i ->
                    Box(
                        Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp))
                            .background(if (i < step) accent else onBrand.copy(alpha = 0.18f)),
                    )
                }
                Text("$step/$steps", style = KeelTheme.typography.labelMedium, color = accent, modifier = Modifier.padding(start = Spacing.xs))
            }
        } else if (eyebrow != null) {
            Text(eyebrow.uppercase(), style = KeelTheme.text.eyebrow, color = accent)
        }
        Text(title, style = KeelTheme.typography.titleLarge, color = onBrand)
        Text(text, style = KeelTheme.typography.bodyMedium, color = onBrand.copy(alpha = 0.78f))
        Spacer(Modifier.height(Spacing.xs))
        Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            if (secondary != null) {
                Text(
                    secondary,
                    style = KeelTheme.typography.labelLarge,
                    color = onBrand.copy(alpha = 0.78f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(percent = 50))
                        .clickable(role = Role.Button, onClick = onSecondary)
                        .padding(horizontal = Spacing.xs, vertical = Spacing.s),
                )
            }
            Spacer(Modifier.weight(1f))
            Surface(
                onClick = onPrimary,
                shape = RoundedCornerShape(percent = 50),
                color = accent,
                contentColor = colors.onBrandAccent.color,
            ) {
                Text(primary, style = KeelTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s + 4.dp))
            }
        }
    }
}
