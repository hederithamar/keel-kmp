package dev.keel.foundation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import kotlin.reflect.KClass

/**
 * How a project draws one of the base's screens its own way. Each screen that can be replaced has its own
 * (`LoginDesign`, `RolesDesign`…), which receives what there is to show and what the person can do; what the screen does
 * stays in the base. The project contributes one per screen, always as a [ScreenDesign]:
 *
 * ```kotlin
 * @Provides @IntoSet
 * fun login(): ScreenDesign = LoginDesign { state, actions -> ShopLogin(state, actions) }
 * ```
 */
interface ScreenDesign {
    /** Which screen it draws: each kind of design already says its own. */
    val screen: KClass<out ScreenDesign>
}

/** The project's designs, by screen. Two for the same one would take turns depending on the order of the set: it says so instead. */
class ScreenDesigns(designs: Set<ScreenDesign> = emptySet()) {
    private val byScreen: Map<KClass<out ScreenDesign>, ScreenDesign> = designs.groupBy { it.screen }.mapValues { (screen, same) ->
        check(same.size == 1) { "An app has a single ${screen.simpleName}, and ${same.size} were contributed" }
        same.single()
    }

    /** The project's design for [screen], or null if the base draws it. */
    @Suppress("UNCHECKED_CAST")
    operator fun <T : ScreenDesign> get(screen: KClass<T>): T? = byScreen[screen] as T?
}

/** `AppShell` provides the project's; without it (a test, a preview) the base draws everything. */
val LocalScreenDesigns = staticCompositionLocalOf { ScreenDesigns() }

/** The project's design for the screen [T], or null if the base draws it. */
@Composable
inline fun <reified T : ScreenDesign> screenDesign(): T? = LocalScreenDesigns.current[T::class]
