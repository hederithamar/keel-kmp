package dev.keel.apps.shell

import androidx.navigation3.runtime.NavKey
import kotlin.reflect.KClass

/**
 * What each screen is called in analytics (`screen_view`) and in the person's diary. Each name is tied to the
 * route's **class** (`screen<SavedRoute>("saved")`), not to the text of its name: renaming a route does not change the
 * metric, and deleting a route that has a name does not compile.
 *
 * A feature's `internal` routes cannot be named from the app: they come out with their class name
 * ([fallbackScreen]).
 */
class ScreenNames(build: Builder.() -> Unit) {
    private val byClass: Map<KClass<*>, (NavKey) -> TrackedScreen?> = Builder().apply(build).byClass.toMap()

    class Builder {
        val byClass = mutableMapOf<KClass<*>, (NavKey) -> TrackedScreen?>()

        /** A screen that is always called the same. */
        inline fun <reified T : NavKey> screen(name: String) {
            byClass[T::class] = { TrackedScreen(name) }
        }

        /** A screen whose name or content comes from its route (which content screen). */
        inline fun <reified T : NavKey> screen(crossinline name: (T) -> TrackedScreen) {
            byClass[T::class] = { name(it as T) }
        }

        /** A route that does not count as a screen (startup). */
        inline fun <reified T : NavKey> skip() {
            byClass[T::class] = { null }
        }
    }

    /** Does this table name the route [route]? */
    operator fun contains(route: NavKey): Boolean = route::class in byClass

    /** The name of [route]'s screen; null if it does not count as a screen or this table does not name it. */
    fun of(route: NavKey): TrackedScreen? = byClass[route::class]?.invoke(route)
}

/** The name of a route nobody named: its class's ("WhatsNewRoute" → "whats-new"). */
fun fallbackScreen(route: NavKey): TrackedScreen? =
    route::class.simpleName?.let { TrackedScreen(it.removeSuffix("Route").replace(Regex("([a-z])([A-Z])"), "$1-$2").lowercase()) }
