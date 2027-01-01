package dev.keel.foundation.designsystem.motion

import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.ContentScale
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.runtime.remember
import androidx.compose.runtime.RememberObserver
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import dev.keel.foundation.designsystem.theme.KeelTheme

/**
 * Transition from the card: what you tap (a notice, an article, a card,
 * "See all") grows into the screen it opens, and
 * on going back it shrinks to its place. It is used in three parts:
 * 1. [KeelSharedTransitions] wraps the navigation (`AppShell` does it).
 * 2. Each participating screen sets its scene (`LocalNavAnimatedContentScope.current`) with [ProvideNavScene] (or, in a
 *    single line, [KeelSharedDestination] with its key).
 * 3. The origin and the destination carry [keelSharedBounds] with the same key (the action that opens: "screen/guide", "notices/abc",
 *    "notices/{id}", a reading's link).
 *
 * Only with full motion ([KeelMotion.moves]); with "Reduced" or "Off" the normal navigation
 * transition remains (fade or nothing).
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun KeelSharedTransitions(content: @Composable () -> Unit) {
    SharedTransitionLayout {
        CompositionLocalProvider(LocalSharedTransition provides this) { content() }
    }
}

/** A screen's navigation scene (`LocalNavAnimatedContentScope.current`, inside its `screen { }`). */
@Composable
fun ProvideNavScene(scene: AnimatedVisibilityScope, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalNavScene provides scene) { content() }
}

/**
 * The full destination, in one line: sets the screen's scene ([ProvideNavScene]) and marks it with [key], the same
 * action the card that opens it carries. Without [key] (e.g. it was opened another way), it only sets the scene.
 */
@Composable
fun KeelSharedDestination(scene: AnimatedVisibilityScope, key: String?, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    ProvideNavScene(scene) { androidx.compose.foundation.layout.Box(modifier.keelSharedBounds(key, destination = true)) { content() } }
}

/**
 * Marks an origin or a destination of the transition from the card. Without [key], or outside a scene, it does nothing.
 *
 * A key belongs to a single piece per screen: if the same action appears twice (a chip, the "For today" header
 * and the All tile), the one you tapped keeps the key and the others do not carry it; if none was tapped,
 * the first one painted. Two pieces with the same key in the same scene leave the transition not knowing which one to
 * grow from (it gets stuck). The destination screen ([destination], set by [KeelSharedDestination]) never gives up its key:
 * an inner piece with the same action does not take it when tapped.
 *
 * It stays with `composed` on purpose: `sharedBounds` and `rememberSharedContentState` belong to the composition (Compose does not
 * offer the shared transition for a `Modifier.Node`).
 */
@Suppress("ModifierComposed")
@OptIn(ExperimentalSharedTransitionApi::class)
fun Modifier.keelSharedBounds(key: String?, destination: Boolean = false): Modifier = composed {
    val shared = LocalSharedTransition.current
    val scene = LocalNavScene.current
    if (key == null || shared == null || scene == null || !KeelTheme.motion.moves) return@composed this
    val claim = remember(scene, key) { SharedKeyClaim(scene, key, pinned = destination) }
    // When tapped (before release, which is when it opens), this piece keeps the key.
    val touch = Modifier.pointerInput(claim) {
        coroutineScope {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.changes.any { it.changedToDownIgnoreConsumed() }) this@coroutineScope.launch { claim.touch() }
                    // On release without dragging (which is when it opens), whatever opens grows from here: the navigation does not
                    // move the screens sideways (KeelSharedOpen).
                    if (!destination && event.changes.any { it.changedToUpIgnoreConsumed() && !it.isConsumed }) KeelSharedOpen.arm()
                }
            }
        }
    }
    if (!claim.owns) return@composed this.then(touch)
    with(shared) {
        // Clipped to the growing rectangle (the miniature screen is taller than the card and must not peek out
        // below). That is why it is drawn in place and not in the transition's separate layer, where this clipping does not apply.
        // At rest it is not clipped: it would cut the piece's own shadow into a rectangle.
        val clip = Modifier.drawWithContent { if (isTransitionActive) clipRect { this@drawWithContent.drawContent() } else drawContent() }
        this@composed.then(touch).then(clip).sharedBounds(
            sharedContentState = rememberSharedContentState(key = "keel:$key"),
            animatedVisibilityScope = scene,
            boundsTransform = { _, _ -> tween(MotionDurations.LONG, easing = MotionEasing.Standard) },
            // It lays out at its final size and is scaled (it is not laid out again each frame): the whole screen grows,
            // in miniature, and does not start with the top bar and a piece of everything else.
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.FillWidth, Alignment.TopCenter),
            renderInOverlayDuringTransition = false,
        )
    }
}

/**
 * Whether the screen of whoever asks has already finished arriving (its navigation transition, the card's or the arc's,
 * finished). Outside a scene, always. [rememberArrival] uses it so it does not move at the same time as the screen.
 */
@Composable
internal fun rememberNavSettled(): () -> Boolean {
    val scene = LocalNavScene.current
    return remember(scene) {
        {
            val transition = scene?.transition
            transition == null || (transition.currentState == EnterExitState.Visible && transition.targetState == EnterExitState.Visible)
        }
    }
}

/**
 * Who carries the key [key] in the scene [scene] ([owns]): the piece you tapped last ([touch]); if you have not tapped
 * any, the first one painted. The first is assigned while composing (not afterwards), so the screen that arrives already
 * brings its key in its first frame. It is released on leaving the composition.
 */
internal class SharedKeyClaim(scene: AnimatedVisibilityScope, key: String, private val pinned: Boolean = false) : RememberObserver {
    private val id = scene to key
    private val first: Boolean = (id !in claimed).also { if (it) claimed[id] = this }
    val owns: Boolean get() = touched[id]?.let { it === this } ?: first

    /**
     * Takes the key. In two steps: first nobody carries it (the one that had it releases its transition) and one frame
     * later this one takes it; if it happens in the same frame, the transition loses the key of both.
     */
    suspend fun touch() {
        if (owns || (touched[id] ?: claimed[id]).let { it is SharedKeyClaim && it.pinned }) return
        touched[id] = Nobody
        withFrameNanos { }
        withFrameNanos { }
        if (touched[id] === Nobody) touched[id] = this
    }

    override fun onRemembered() = Unit
    override fun onForgotten() = release()
    override fun onAbandoned() = release()

    private fun release() {
        if (claimed[id] === this) claimed.remove(id)
        if (touched[id] === this) touched.remove(id)
    }

    internal companion object {
        // Only touched from the main thread (composition and touches).
        private val claimed = mutableMapOf<Pair<AnimatedVisibilityScope, String>, SharedKeyClaim>()
        private val touched = mutableStateMapOf<Pair<AnimatedVisibilityScope, String>, Any>()

        /** While it passes from one piece to another, nobody carries it. */
        private val Nobody = Any()
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
private val LocalSharedTransition = compositionLocalOf<SharedTransitionScope?> { null }
private val LocalNavScene = compositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * Whether what opens now grows from the card you just released. `AppShell` asks it when navigating: then the screen
 * behind stays in place (it only dims) and the new one does not come in from the side, because it already grows from the card;
 * if it moved too, a gap would be left next to the growing card ([KeelNavTransitions.growEnter]).
 */
object KeelSharedOpen {
    /** How long it can take to open after releasing the card. */
    private val Window = 700.milliseconds
    private var armed: kotlin.time.TimeSource.Monotonic.ValueTimeMark? = null

    internal fun arm() {
        armed = kotlin.time.TimeSource.Monotonic.markNow()
    }

    /** true if a card was released very recently; it takes it (the next navigation no longer grows). */
    fun take(): Boolean = (armed?.elapsedNow()?.let { it < Window } == true).also { armed = null }
}
