package dev.keel.foundation.startup

import dev.keel.foundation.model.User
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** When an initializer runs. */
enum class InitPhase {
    /** When the app opens, with no user: crash reporting, remote config, etc. */
    AppLaunch,

    /** With the user already authenticated: analytics with their id, their account data, each vertical's SDKs. */
    PostAuth,
}

/** What each initializer receives. [user] is null in [InitPhase.AppLaunch]. */
data class InitContext(val user: User? = null)

/**
 * An SDK or process that has to be prepared before showing the home.
 *
 * It is registered by itself in the app's graph with
 * `@ContributesIntoSet(AppScope::class, binding = binding<Initializer>())`.
 * That is why each app only runs the initializers of the modules it includes.
 */
interface Initializer {
    /** Unique id. Other initializers use it in [dependsOn]. */
    val id: String

    /** Short text for the splash (e.g. "Catálogo de Mercado"). */
    val label: String get() = id

    val phase: InitPhase

    /**
     * Ids that must finish successfully before this one, within the same phase.
     * If an id does not exist in the app (e.g. a segmented app without that vertical), it is ignored.
     */
    val dependsOn: Set<String> get() = emptySet()

    /** Critical: if it fails, the splash shows the error with a retry. Optional: it is logged and the app continues. */
    val critical: Boolean get() = false

    val timeout: Duration get() = 10.seconds

    suspend fun initialize(context: InitContext)
}
