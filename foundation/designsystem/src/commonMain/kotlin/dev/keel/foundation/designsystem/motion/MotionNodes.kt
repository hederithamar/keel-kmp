package dev.keel.foundation.designsystem.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.unit.Constraints
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*
 * The nodes for the motion pieces of MotionEffects.kt that do not need the composition (`Modifier.Node` instead of
 * `composed`: they are not recreated on every recomposition). Each one reads the motion level when animating and starts from
 * zero when returning to the screen, as its `remember` version did.
 */

/** A layer transform without re-measuring: the same as `graphicsLayer { }`, with the state in the node. */
internal abstract class LayerNode : Modifier.Node(), LayoutModifierNode, CompositionLocalConsumerModifierNode {
    // The layer reads its animated values and updates itself: there is no need to invalidate on every recomposition.
    override val shouldAutoInvalidate: Boolean get() = false
    protected val motion: KeelMotion get() = currentValueOf(LocalKeelMotion)
    private val block: GraphicsLayerScope.() -> Unit = { layer() }

    protected abstract fun GraphicsLayerScope.layer()

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) { placeable.placeWithLayer(0, 0, layerBlock = block) }
    }
}

// --- pressScale ------------------------------------------------------------------------------------------------------

internal data class PressScaleElement(val source: InteractionSource) : ModifierNodeElement<PressScaleNode>() {
    override fun create() = PressScaleNode(source)
    override fun update(node: PressScaleNode) = node.watch(source)
}

internal class PressScaleNode(private var source: InteractionSource) : LayerNode() {
    private val scale = Animatable(1f)
    private var watching: Job? = null

    override fun onAttach() = start()

    fun watch(next: InteractionSource) {
        if (next === source) return
        source = next
        if (isAttached) start()
    }

    private fun start() {
        watching?.cancel()
        watching = coroutineScope.launch {
            scale.snapTo(1f)
            val presses = mutableListOf<PressInteraction.Press>()
            // Where it is headed, noted here and not read from the animation: with a quick tap the release arrives before the
            // press has started to move, and it would stay shrunk.
            var goal = 1f
            source.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> presses += interaction
                    is PressInteraction.Release -> presses -= interaction.press
                    is PressInteraction.Cancel -> presses -= interaction.press
                }
                val motion = motion
                val target = if (presses.isNotEmpty() && motion.moves) PRESSED_SCALE else 1f
                if (target != goal) {
                    goal = target
                    launch { scale.animateTo(target, motion.tween(MotionDurations.SHORT)) }
                }
            }
        }
    }

    override fun GraphicsLayerScope.layer() {
        scaleX = scale.value
        scaleY = scale.value
    }
}

private const val PRESSED_SCALE = 0.97f

// --- bounceOn --------------------------------------------------------------------------------------------------------

internal data class BounceElement(val trigger: Any?) : ModifierNodeElement<BounceNode>() {
    override fun create() = BounceNode()
    // It only gets here when [trigger] changed: it does not bounce on appearing.
    override fun update(node: BounceNode) = node.bounce()
}

internal class BounceNode : LayerNode() {
    private val scale = Animatable(1f)
    private var job: Job? = null

    override fun onAttach() {
        job = coroutineScope.launch { scale.snapTo(1f) }
    }

    fun bounce() {
        if (!isAttached || !motion.moves) return
        val spec = motion.energetic<Float>()
        job?.cancel()
        job = coroutineScope.launch {
            scale.snapTo(BOUNCE_FROM)
            scale.animateTo(1f, spec)
        }
    }

    override fun GraphicsLayerScope.layer() {
        scaleX = scale.value
        scaleY = scale.value
    }
}

private const val BOUNCE_FROM = 0.7f

// --- shakeOn ---------------------------------------------------------------------------------------------------------

internal data class ShakeElement(val trigger: Any?) : ModifierNodeElement<ShakeNode>() {
    override fun create() = ShakeNode(trigger)
    override fun update(node: ShakeNode) {
        node.trigger = trigger
        node.shake()
    }
}

internal class ShakeNode(var trigger: Any?) : LayerNode() {
    private val offset = Animatable(0f)
    private var job: Job? = null

    override fun onAttach() = shake()

    fun shake() {
        if (!isAttached) return
        val shakes = trigger != null && motion.moves
        job?.cancel()
        job = coroutineScope.launch {
            // Always from its place: if the previous shake was left halfway, it does not stay shifted.
            offset.snapTo(0f)
            if (!shakes) return@launch
            offset.animateTo(0f, keyframes {
                durationMillis = 320
                -8f at 50
                7f at 110
                -5f at 170
                3f at 230
                0f at 320
            })
        }
    }

    override fun GraphicsLayerScope.layer() {
        translationX = offset.value * density
    }
}

// --- coinFlip --------------------------------------------------------------------------------------------------------

internal class CoinFlipElement(val play: Boolean, val onDone: () -> Unit) : ModifierNodeElement<CoinFlipNode>() {
    override fun create() = CoinFlipNode(play, onDone)
    override fun update(node: CoinFlipNode) {
        node.onDone = onDone
        node.play(play)
    }
    override fun equals(other: Any?) = other is CoinFlipElement && other.play == play && other.onDone === onDone
    override fun hashCode() = 31 * play.hashCode() + onDone.hashCode()
}

internal class CoinFlipNode(private var play: Boolean, var onDone: () -> Unit) : LayerNode() {
    private val turn = Animatable(0f)
    private var job: Job? = null

    override fun onAttach() = run(fresh = true)

    fun play(next: Boolean) {
        if (next == play) return
        play = next
        run(fresh = false)
    }

    private fun run(fresh: Boolean) {
        if (!isAttached) return
        job?.cancel()
        job = coroutineScope.launch {
            if (fresh) turn.snapTo(0f)
            if (!play) return@launch
            val motion = motion
            if (motion.animates) {
                delay(MotionDurations.MEDIUM.toLong())
                turn.animateTo(1f, motion.tween(MotionDurations.CELEBRATE, MotionEasing.Standard))
            }
            onDone()
        }
    }

    override fun GraphicsLayerScope.layer() {
        if (motion.moves) {
            rotationY = turn.value * 360f
            cameraDistance = 12f * density
        } else if (turn.value in 0.01f..0.99f) {
            alpha = 0.6f + 0.4f * kotlin.math.abs(1f - 2f * turn.value)
        }
    }
}

// --- shineOnce -------------------------------------------------------------------------------------------------------

internal data class ShineElement(val play: Boolean) : ModifierNodeElement<ShineNode>() {
    override fun create() = ShineNode(play)
    override fun update(node: ShineNode) = node.play(play)
}

internal class ShineNode(private var play: Boolean) : Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {
    private val sweep = Animatable(0f)
    private var job: Job? = null

    override fun onAttach() = run(fresh = true)

    fun play(next: Boolean) {
        if (next == play) return
        play = next
        run(fresh = false)
    }

    private fun run(fresh: Boolean) {
        if (!isAttached) return
        val motion = currentValueOf(LocalKeelMotion)
        job?.cancel()
        job = coroutineScope.launch {
            if (fresh) sweep.snapTo(0f)
            if (!play || !motion.moves) return@launch
            delay((MotionDurations.MEDIUM + MotionDurations.CELEBRATE / 2).toLong())
            sweep.animateTo(1f, motion.tween(MotionDurations.CELEBRATE, MotionEasing.Standard))
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val t = sweep.value
        if (t <= 0f || t >= 1f) return
        val band = size.width * 0.45f
        val x = -band + (size.width + 2 * band) * t
        drawRect(
            Brush.linearGradient(
                0f to Color.Transparent,
                0.5f to Color.White.copy(alpha = 0.55f),
                1f to Color.Transparent,
                start = Offset(x - band, 0f),
                end = Offset(x + band, size.height),
            ),
        )
    }
}
