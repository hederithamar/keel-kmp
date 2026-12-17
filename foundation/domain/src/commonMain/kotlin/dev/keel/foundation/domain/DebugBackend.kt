package dev.keel.foundation.domain

/**
 * What a test build runs against: the server whose keys it carries, or the demo backend (everything in the
 * device's memory, no network). It is chosen in Profile › Debug and takes effect the next time the app opens,
 * because the whole graph is built at launch with one or the other.
 *
 * A store build never reads it: it always uses its server.
 */
interface DebugBackend {
    /** This build carries a server's keys: there is something to choose between. Without them it is always the demo one. */
    val hasServer: Boolean

    /** What the app is using right now. */
    val demoNow: Boolean

    /** What it will use the next time it opens. */
    val demoNext: Boolean

    /** Picks the demo one ([on]) or the server for the next time it opens. When changed, the session is closed. */
    fun useDemo(on: Boolean)
}
