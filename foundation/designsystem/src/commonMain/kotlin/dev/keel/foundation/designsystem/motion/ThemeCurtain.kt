package dev.keel.foundation.designsystem.motion

import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.common.attempt

/**
 * The theme change as a curtain: how the app looked is captured, the theme is changed underneath and the old one is
 * drawn up and away. [dark] is the theme being painted (it lags the request by an instant, while the image is taken).
 */
class ThemeCurtainState internal constructor(initial: Boolean) {
    var dark by mutableStateOf(initial)
        internal set
    internal var old: ImageBitmap? by mutableStateOf(null)

    /** true while the old one is still being drawn away. */
    val covering: Boolean get() = old != null
    internal val progress = Animatable(0f)
    internal var layer: GraphicsLayer? = null
    internal var animate = true
}

/**
 * Follows [wanted] (dark or light); the change is animated if [animated], the content carries [themeCurtain] and the person
 * wants motion.
 */
@Composable
fun rememberThemeCurtain(wanted: Boolean, animated: Boolean = true): ThemeCurtainState {
    val state = remember { ThemeCurtainState(wanted) }
    val animate by rememberUpdatedState(animated)
    LaunchedEffect(wanted) {
        if (wanted == state.dark) return@LaunchedEffect
        val layer = state.layer
        try {
            if (animate && state.animate && layer != null && layer.size.width > 0) {
                state.old = attempt { layer.toImageBitmap() }.getOrNull()
                state.progress.snapTo(0f)
            }
            state.dark = wanted
            if (state.old != null) state.progress.animateTo(1f, tween(CurtainMs))
        } finally {
            state.dark = wanted
            state.old = null
        }
    }
    return state
}

/** The content the [state] curtain runs over: the whole app. It goes inside `KeelTheme`. */
@Composable
fun Modifier.themeCurtain(state: ThemeCurtainState): Modifier {
    val layer = rememberGraphicsLayer()
    val full = KeelTheme.motion.level == MotionLevel.Full
    SideEffect {
        state.layer = layer
        state.animate = full
    }
    return drawWithContent {
        layer.record { this@drawWithContent.drawContent() }
        drawLayer(layer)
        val old = state.old ?: return@drawWithContent
        clipRect(bottom = size.height * (1f - state.progress.value)) { drawImage(old) }
    }
}

private const val CurtainMs = 420
