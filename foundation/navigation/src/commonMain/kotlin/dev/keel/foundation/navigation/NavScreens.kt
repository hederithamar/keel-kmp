package dev.keel.foundation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.get
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlin.reflect.KClass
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

    @PublishedApi internal val serialNames = mutableMapOf<KClass<*>, String>()

    /**
     * The screen for route [T]. [content] receives the route, with its data (`{ route -> route.screenId }`). [metadata]
     * says how it is shown when it is not a full screen: a dialog is `DialogSceneStrategy.dialog(...)`. For a sheet, [sheet].
     */
    inline fun <reified T : NavKey> screen(
        metadata: Map<String, Any> = emptyMap(),
        noinline content: @Composable (T) -> Unit,
    ) {
        entries += { entry<T>(metadata = { route -> metadata + (RouteKey.toString() to route) }, content = content) }
        routes += { subclass(T::class, serializer<T>()) }
        serialNames[T::class] = serializer<T>().descriptor.serialName
    }

    /**
     * The sheet for route [T]: it opens on top of the screen that asked for it, which stays in view. [content] draws a
     * `KeelSheet`, which is already a window of its own: that is why it is not registered as a dialog (one window inside
     * another, and on iOS closing it left the app without touch).
     */
    inline fun <reified T : NavKey> sheet(noinline content: @Composable (T) -> Unit) =
        screen<T>(metadata = mapOf(SheetKey.toString() to true), content = content)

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

    /**
     * The name [route] is saved with ("com.example.feature.orders.api.OrderRoute"): it survives R8, which does change
     * the class name. null if nobody registered its screen.
     */
    fun serialNameOf(route: NavKey): String? = serialNames[route::class]
}

/**
 * In the data of each screen registered with [NavScreens.screen], its route: whoever animates between two screens reads it
 * from there ([routeOf]), because Navigation 3 does not expose it.
 */
data object RouteKey : NavMetadataKey<NavKey>

/** In the data of a screen registered with [NavScreens.sheet]: the shell draws it on top of the one below. */
data object SheetKey : NavMetadataKey<Boolean>

/** Whether it was registered with [NavScreens.sheet]. */
val NavEntry<NavKey>.isSheet: Boolean get() = metadata[SheetKey] == true

/** The route of a screen registered with [NavScreens.screen]. */
val NavEntry<NavKey>.route: NavKey? get() = metadata[RouteKey]
