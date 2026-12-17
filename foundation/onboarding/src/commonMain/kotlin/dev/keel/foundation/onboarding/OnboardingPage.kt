package dev.keel.foundation.onboarding

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import dev.keel.foundation.designsystem.component.KeelHeroPage

/**
 * The row at the top of a step (back, the progress and "Ahora no", or "Cerrar" from the profile), to draw it over the
 * hero's blue. Onboarding sets it; outside of it there is nothing.
 */
val LocalStepTop = staticCompositionLocalOf<@Composable RowScope.() -> Unit> { {} }

/**
 * A step with the 1.3 frame: the blue hero with the onboarding row ([LocalStepTop]),
 * [eyebrow], [title], [detail] and the motif; below, the light sheet with [content] and the pinned buttons in [bottom]. It takes up
 * the whole screen: it asks onboarding to remove its bar ([LocalStepFullScreen]).
 */
@Composable
fun OnboardingPage(
    eyebrow: String,
    title: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
    motif: String? = null,
    scroll: ScrollState = rememberScrollState(),
    heroExtra: @Composable ColumnScope.() -> Unit = {},
    bottom: @Composable ColumnScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val fullScreen by rememberUpdatedState(LocalStepFullScreen.current)
    DisposableEffect(Unit) {
        fullScreen(true)
        onDispose { fullScreen(false) }
    }
    KeelHeroPage(
        eyebrow = eyebrow,
        title = title,
        modifier = modifier,
        detail = detail,
        motif = motif,
        scroll = scroll,
        top = LocalStepTop.current,
        heroExtra = heroExtra,
        bottom = bottom,
        content = content,
    )
}
