package dev.keel.app

import dev.keel.foundation.notifications.NotificationLinks

/**
 * External links that open the app: `{app id}://screen/{id}` opens a content screen. Only the ones that
 * are known; any other opens nothing. They open like a notification's link: when the person is already
 * inside (session and access), not on top of the login. A project's new link is added in [actionOf].
 */
object ExternalLinks {
    private val ID = Regex("^[a-z0-9-]{1,64}$")

    /** The app action for [url]; null if it is not a link the app knows. */
    fun actionOf(url: String): String? {
        val parts = url.substringAfter("://", "").split('/', '?').filter { it.isNotEmpty() }
        return when (parts.firstOrNull()) {
            "screen" -> parts.getOrNull(1)?.takeIf { ID.matches(it) }?.let { "screen/$it" }
            else -> null
        }
    }

    /** Opens [url] (Android: MainActivity; iOS: iOSApp.swift › onOpenURL). */
    fun open(url: String?) {
        url?.let(::actionOf)?.let(NotificationLinks::open)
    }
}
