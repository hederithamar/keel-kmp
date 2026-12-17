package dev.keel.foundation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.get
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.modules.PolymorphicModuleBuilder
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.serializer

/**
 * The app's screens: each feature registers its own with [screen] (`fun NavScreens.loginScreen(...)`) and the app
 * collects them. A single registry does the two things Navigation 3 asks for:
 *
 * - what is drawn for each route ([provider]);
 * - how the route is saved to restore the stack ([configuration]): on iOS and desktop there is no reflection, so
 *   each route is annotated here with its serializer. Registering the screen already does it; there is no second list to forget.
 *
 * A route is a `@Serializable data object` or `data class` that implements `NavKey`.
 */
class NavScreens {
    @PublishedApi internal val entries = mutableListOf<EntryProviderScope<NavKey>.() -> Unit>()

    @PublishedApi internal val routes = mutableListOf<PolymorphicModuleBuilder<NavKey>.() -> Unit>()

    /** The screen for route [T]. [content] receives the route, with its data (`{ route -> route.screenId }`). */
    inline fun <reified T : NavKey> screen(noinline content: @Composable (T) -> Unit) {
        entries += { entry<T>(metadata = { route -> mapOf(RouteKey.toString() to route) }, content = content) }
        routes += { subclass(T::class, serializer<T>()) }
    }

    /** What is drawn for each route. A route nobody registered fails when opened, saying which one it is. */
    val provider: (NavKey) -> NavEntry<NavKey>
        get() = entryProvider(
            // fixed-text: this is for developers (they forgot to register the screen).
            fallback = { route -> error("Nobody registered the screen for $route: add it where the app builds its screens (NavScreens.screen).") },
        ) { entries.forEach { it() } }

    /** How the registered routes are saved, for `rememberNavBackStack`. */
    val configuration: SavedStateConfiguration
        get() = SavedStateConfiguration {
            serializersModule = SerializersModule { polymorphic(NavKey::class) { routes.forEach { it() } } }
        }
}

/**
 * In the data of each screen registered with [NavScreens.screen], its route: whoever animates between two screens reads it
 * from there ([routeOf]), because Navigation 3 does not expose it.
 */
data object RouteKey : NavMetadataKey<NavKey>

/** The route of a screen registered with [NavScreens.screen]. */
val NavEntry<NavKey>.route: NavKey? get() = metadata[RouteKey]
