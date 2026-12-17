package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import dev.keel.foundation.designsystem.motion.rememberReveal
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.color

/** How far the glow reaches, as a fraction of the screen width. */
private const val GLOW_RADIUS = 0.95f

/** Inside [KeelStreakBackdrop]: [streakOrigin] marks where it is painted from (the streak's flame). */
interface StreakBackdropScope : BoxScope {
    fun Modifier.streakOrigin(): Modifier
}

/**
 * The background of a screen with a streak. While today does not count, it is the usual background; when
 * [lit] becomes true (today was already met), a golden glow
 * ([dev.keel.foundation.designsystem.token.KeelColors.streak]) comes out of what is marked with `streakOrigin()` (the flame), grows and fades toward the background: the background does not change
 * color, the flame lights up what is around it. It follows the flame when scrolling and only shows while the streak is on screen.
 * If it was already met on opening, it appears lit. Reduced: a fade; off: direct ([rememberReveal]).
 *
 * What is inside (the top bar included) goes with a transparent background so the background shows.
 */
@Composable
fun KeelStreakBackdrop(lit: Boolean, modifier: Modifier = Modifier, content: @Composable StreakBackdropScope.() -> Unit) {
    val colors = KeelTheme.colors
    val moves = KeelTheme.motion.moves
    val reveal = rememberReveal(lit)
    var root by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var origin by remember { mutableStateOf<Offset?>(null) }
    val base = colors.background.color
    val wash = colors.streak.color
    Box(
        modifier
            .onGloballyPositioned { root = it }
            .drawBehind {
                drawRect(base)
                // Only while the streak is on screen: without it (not scrolled down to it yet, or already scrolled back up) there is
                // nowhere for the light to come from, and a loose glow in the middle of reading looks odd.
                if (reveal <= 0f) return@drawBehind
                val from = origin ?: return@drawBehind
                // With motion the glow grows from the flame; reduced or off, it appears at its size.
                val radius = size.width * GLOW_RADIUS * (if (moves) reveal else 1f)
                if (radius <= 0f) return@drawBehind
                drawCircle(
                    Brush.radialGradient(listOf(wash, wash.copy(alpha = 0f)), center = from, radius = radius),
                    radius = radius,
                    center = from,
                    alpha = if (moves) 1f else reveal,
                )
            }
            .then(if (lit) Modifier.testTag("streak.theme-on") else Modifier.testTag("streak.theme")),
    ) {
        val scope = remember(this) {
            object : StreakBackdropScope, BoxScope by this {
                // When leaving the composition (the list discards it when scrolling) the origin is forgotten: the light goes with it.
                private val element = StreakOriginElement(root = { root }, onOrigin = { origin = it })
                override fun Modifier.streakOrigin(): Modifier = this then element
            }
        }
        scope.content()
    }
}

private class StreakOriginElement(val root: () -> LayoutCoordinates?, val onOrigin: (Offset?) -> Unit) : ModifierNodeElement<StreakOriginNode>() {
    override fun create() = StreakOriginNode(root, onOrigin)
    override fun update(node: StreakOriginNode) {
        node.root = root
        node.onOrigin = onOrigin
    }
    override fun equals(other: Any?) = other is StreakOriginElement && other.root === root && other.onOrigin === onOrigin
    override fun hashCode() = 31 * root.hashCode() + onOrigin.hashCode()
}

/** Says where the center of what is marked ended up, relative to the background; on leaving the screen, that there is no origin anymore. */
private class StreakOriginNode(var root: () -> LayoutCoordinates?, var onOrigin: (Offset?) -> Unit) : Modifier.Node(), GlobalPositionAwareModifierNode {
    override fun onDetach() = onOrigin(null)

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        val r = root() ?: return
        if (!r.isAttached || !coordinates.isAttached) return
        val p = coordinates.positionInRoot() - r.positionInRoot()
        onOrigin(Offset(p.x + coordinates.size.width / 2f, p.y + coordinates.size.height / 2f))
    }
}
