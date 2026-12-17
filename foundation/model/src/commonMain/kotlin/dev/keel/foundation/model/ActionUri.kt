package dev.keel.foundation.model

/**
 * Conventions for the base's actions: what a button on a server screen, a notice or a link says,
 * and which each app translates into a screen (its `Actions.kt`). One place so strings are not repeated in the app and
 * the server. A project feature's actions are defined by that feature in its `api`.
 */
object ActionUri {
    /** Go back home (the "Home" chip in navigation from another destination). */
    const val HOME = "home"

    /** "All": everything the app has, with a filter and "What you use most". */
    const val ALL = "all"

    const val SEARCH = "search"
    const val PROFILE = "profile"

    /** Profile › Saved. */
    const val SAVED = "saved"

    /** Profile › What's new. */
    const val WHATS_NEW = "profile/news"

    /** Your roles. */
    const val ROLES = "roles"

    /** Your branch in the home bar: pick it or change it. */
    const val LOCATION = "location"

    /** The notices inbox. */
    const val NOTICES = "notices"

    /** A notice: "notices/{id}". */
    fun notice(id: String) = "notices/$id"

    /** "notices/abc" → "abc"; null if it is not a notice. */
    fun noticeId(action: String): String? = action.removePrefix("notices/").takeIf { action.startsWith("notices/") && it.isNotBlank() && '/' !in it }

    /** A step of Profile › Your experience: "experience/{step}". */
    fun experience(step: String) = "experience/$step"

    fun experienceStep(action: String): String? =
        action.removePrefix("experience/").takeIf { action.startsWith("experience/") && it.isNotBlank() }

    /** A section contributed by another module: "vertical/{id}". */
    fun vertical(id: String) = "vertical/$id"

    /** "vertical/appointments" → "appointments"; null if the action is not a vertical's. */
    fun verticalId(action: String): String? = action.removePrefix("vertical/").takeIf { action.startsWith("vertical/") }

    /** The action that opens the content screen [id] ("screen/welcome"). */
    fun screen(id: String) = "screen/$id"

    /** "screen/welcome" → "welcome": a content screen built by the server. */
    fun screenId(action: String): String? = action.removePrefix("screen/").takeIf { action.startsWith("screen/") && it.isNotBlank() }

    private val ExternalSchemes = listOf("https://", "http://", "tel:", "mailto:")

    /** A link the system opens: website, call, email or WhatsApp (`https://wa.me/...`). */
    fun isExternal(action: String): Boolean = ExternalSchemes.any { action.startsWith(it, ignoreCase = true) }
}
