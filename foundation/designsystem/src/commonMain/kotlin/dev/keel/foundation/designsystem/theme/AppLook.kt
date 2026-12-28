package dev.keel.foundation.designsystem.theme

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import dev.keel.foundation.designsystem.token.KeelThemeSpec

/**
 * How an app looks, when it does not want to look like the base. A project contributes a single one from its feature with
 * `@Provides @IntoSet` and every screen follows it, the base's too (startup, sign-in, sign-up, onboarding, profile).
 * What it does not say stays as the base has it.
 */
interface AppLook {
    /** Colors by role, shapes and glass. */
    val theme: KeelThemeSpec get() = KeelThemeSpec.Default

    /** The typefaces and their sizes ([keelType] gives the base's scale with other families); null = the base's. */
    @Composable
    fun type(): KeelType? = null

    /** What is drawn behind the message of sign-in and onboarding; null = the base's grid of dots. */
    val backdrop: AppBackdrop? get() = null
}

/** The drawing behind the message of the entry screens. */
fun interface AppBackdrop {
    /**
     * [progress] goes from 0 to 1 while the screen enters (1 from the start with animations off). [heroHeight] is the room
     * the message has: the drawing shrinks with it. [modifier] brings the margin of the status bar, if it is needed.
     */
    @Composable
    fun BoxScope.Draw(progress: Float, heroHeight: Dp, modifier: Modifier)
}

/** The project's [AppBackdrop]; null = the base's dots. `AppShell` provides it. */
val LocalAppBackdrop = staticCompositionLocalOf<AppBackdrop?> { null }
