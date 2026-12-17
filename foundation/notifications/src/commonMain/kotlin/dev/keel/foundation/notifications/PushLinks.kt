package dev.keel.foundation.notifications

/**
 * The links a server push can open when the system displays it (app in the background). On Android that tap reaches
 * the main activity, which is exported: another app could send the same extra with any link (publish live, share
 * made-up text…). That is why only the destinations built by the server functions pass. What a project feature's
 * server sends is added with [allow] at startup; otherwise, the push opens the app on home.
 */
object PushLinks {
    private const val ID = "[A-Za-z0-9_-]{1,128}"
    private val allowed = mutableListOf(
        // A notice, a branch's screen or a content screen.
        Regex("^(notices|branch|screen)/$ID$"),
        // Role requests and their response.
        Regex("^roles$"),
    )

    /** One more destination the project's server sends by push (`Regex("^appointments/[A-Za-z0-9_-]{1,128}$")`). */
    fun allow(pattern: Regex) {
        if (allowed.none { it.pattern == pattern.pattern }) allowed += pattern
    }

    fun allowed(link: String): Boolean = allowed.any { it.matches(link) }
}
