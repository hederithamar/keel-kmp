package dev.keel.foundation.designsystem.layout

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Screens that adapt to the window width (desktop, tablet or a rotated phone).
 *
 * Rule: the background, bars and scroll take up the whole window; the content is centered with a maximum width so it
 * reads well. On a phone the maximum is never reached and everything stays as it always was.
 * - [Reading]: text and forms (articles, profile, login, onboarding, lists).
 * - [Wide]: boards with cards and carousels (the hub, the verticals…); with more width, more columns fit.
 */
object KeelContentWidth {
    val Reading: Dp = 720.dp
    val Wide: Dp = 1080.dp
}

/**
 * Keel's four window sizes on large screens. They are measured
 * on the content area (without the side bar), so each screen decides with the space it really has.
 * - [Phone]: under 600. As always.
 * - [TabletPortrait]: 600 to 840. One centered column.
 * - [TabletLandscape]: 840 to 1200. Two columns, list and detail.
 * - [Desktop]: 1200 or more.
 */
enum class KeelWindowSize {
    Phone, TabletPortrait, TabletLandscape, Desktop;

    /** List and detail (or two columns) fit side by side. */
    val twoPane: Boolean get() = this >= TabletLandscape

    /** It is no longer a phone: sheets open as a window in the center. */
    val wide: Boolean get() = this >= TabletPortrait

    companion object {
        val TabletPortraitMin: Dp = 600.dp
        val TabletLandscapeMin: Dp = 840.dp
        val DesktopMin: Dp = 1200.dp

        fun of(width: Dp): KeelWindowSize = when {
            width == Dp.Unspecified || width < TabletPortraitMin -> Phone
            width < TabletLandscapeMin -> TabletPortrait
            width < DesktopMin -> TabletLandscape
            else -> Desktop
        }
    }
}

/** The size of the content area ([KeelWindowSize]). On a phone, always [KeelWindowSize.Phone]. */
@Composable
fun windowSize(): KeelWindowSize = KeelWindowSize.of(LocalWindowWidth.current)

/**
 * The app's side bar is in view (tablet in landscape and desktop): navigation no longer goes on top, so the hub bars
 * drop their segments and your avatar. The app shell (AppShell) sets it.
 */
val LocalSideNav = compositionLocalOf { false }

/** Width of the window (or of the screen on a phone). [Dp.Unspecified] outside [ProvideWindowWidth]. */
val LocalWindowWidth = compositionLocalOf { Dp.Unspecified }

/** Measures the window once at the app root; screens read it with [LocalWindowWidth] or [contentInset]. */
@Composable
fun ProvideWindowWidth(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalWindowWidth provides maxWidth, content = content)
    }
}

/**
 * Margin on each side so the content is at most [max] wide: 0 on a phone. Useful for lists (LazyColumn)
 * and sections with their own background, where the background must reach the edge and only the content is centered.
 */
@Composable
fun contentInset(max: Dp = KeelContentWidth.Reading): Dp {
    val width = LocalWindowWidth.current
    if (width == Dp.Unspecified) return 0.dp
    return ((width - max) / 2).coerceAtLeast(0.dp)
}

/** There is plenty of room at the sides: the window is wider than [max] (e.g. to go from 2 to 3 columns). */
@Composable
fun isWiderThan(max: Dp): Boolean {
    val width = LocalWindowWidth.current
    return width != Dp.Unspecified && width > max
}

/** This element takes the available width up to [max] and is centered. For scrolling columns and footers with buttons. */
fun Modifier.contentWidth(max: Dp = KeelContentWidth.Reading): Modifier =
    fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = max).fillMaxWidth()
