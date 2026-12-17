package dev.keel.foundation.model

import kotlinx.serialization.Serializable

/**
 * Something the person saved to come back to (Profile › Saved): an article or a screen from the base, or whatever
 * the project adds. [action] is how it opens (the article's URL, "screen/…"); [id] is derived from it.
 *
 * @property kind [ARTICLE], [SCREEN] or a project-defined kind (for the icon and the text). The server rules
 *   must accept the same kinds.
 * @property savedAt when it was saved (ms).
 */
@Serializable
data class SavedItem(
    val id: String,
    val kind: String,
    val title: String,
    val subtitle: String? = null,
    val action: String,
    val savedAt: Long,
) {
    companion object {
        const val ARTICLE = "article"
        const val SCREEN = "screen"

        /** The id of the saved item: stable for the same [action] and valid as a Firestore document. */
        fun idFor(action: String): String {
            var hash = 1125899906842597L
            action.forEach { hash = 31 * hash + it.code }
            val safe = action.substringAfter("://").filter { it.isLetterOrDigit() }.takeLast(24)
            return safe + "-" + hash.toULong().toString(36)
        }
    }
}
