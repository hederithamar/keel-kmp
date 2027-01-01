package dev.keel.apps.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import dev.keel.foundation.common.MotionPreference
import dev.keel.foundation.designsystem.theme.AppLook
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.LocalAppBackdrop
import dev.keel.foundation.designsystem.token.KeelThemeSpec
import dev.keel.foundation.navigation.ScreenDesign
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Multibinds

/** Without a look contributed, the set stays empty and the app looks like the base. */
@ContributesTo(AppScope::class)
interface AppLookBindings {
    @Multibinds(allowEmpty = true)
    val appLooks: Set<AppLook>
}

/** Without designs contributed, the set stays empty and the base draws its screens. */
@ContributesTo(AppScope::class)
interface ScreenDesignBindings {
    @Multibinds(allowEmpty = true)
    val screenDesigns: Set<ScreenDesign>
}

/** The project's look, or null. Two would take turns depending on the order of the set: it says so instead of choosing. */
internal fun onlyLook(looks: Set<AppLook>): AppLook? {
    check(looks.size <= 1) { "An app has a single AppLook, and ${looks.size} were contributed: ${looks.joinToString { it::class.simpleName.orEmpty() }}" }
    return looks.firstOrNull()
}

/** The app's theme with the look the project contributed; [themeSpec] (e.g. one from the server) wins over its colors. */
@Composable
internal fun AppLookTheme(looks: Set<AppLook>, themeSpec: KeelThemeSpec?, dark: Boolean, motion: MotionPreference, content: @Composable () -> Unit) {
    val look = remember(looks) { onlyLook(looks) }
    KeelTheme(spec = themeSpec ?: look?.theme ?: KeelThemeSpec.Default, darkTheme = dark, motion = motion, type = look?.type()) {
        CompositionLocalProvider(LocalAppBackdrop provides look?.backdrop, content = content)
    }
}
