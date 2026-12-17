package dev.keel.foundation.model

/**
 * A section switched off from the server: its [key], what it is called ([title]) and why ([message]). With [hidden]
 * it is also not shown: its entry points are removed from screens instead of appearing with a lock; if something opens it
 * anyway (a link, a notification), the sheet with the message appears.
 */
data class SectionLock(val key: String, val title: String, val message: String, val hidden: Boolean = false)

/**
 * The rules for section keys, stateless: which section an action opens ([keyOf]) and which lock applies
 * ([lockFor]). The key is the action itself, without its query: "notices", "screen/welcome", "vertical/appointments"…
 * Switching off "screen" switches off all content screens; "screen/welcome", only that one.
 * What is currently switched off is held by `SectionLocks` (`foundation:domain`).
 */
object SectionKeys {
    /** The lock in [locks] that [action] would open into, or null if it is available ([lockFor] checks the key and its prefixes). */
    fun lockFor(action: String?, locks: Map<String, SectionLock>): SectionLock? {
        if (action.isNullOrBlank() || locks.isEmpty()) return null
        return prefixes(keyOf(action)).firstNotNullOfOrNull { locks[it] }
    }

    /** Should what [action] opens not be shown according to [locks]? Then its entry point is not displayed. */
    fun isHidden(action: String?, locks: Map<String, SectionLock>): Boolean = lockFor(action, locks)?.hidden == true

    /**
     * Merges what is in the file with what the admin set from the app: if both have the same key, the app's wins, and
     * it is not shown if either of them hides it.
     */
    fun merge(file: Map<String, SectionLock>, app: Map<String, SectionLock>): Map<String, SectionLock> =
        file + app.mapValues { (key, lock) -> lock.copy(hidden = lock.hidden || file[key]?.hidden == true) }

    /** The key of the section that [action] opens: the action without its query ("screen/x?theme=y" belongs to "screen/x"). */
    fun keyOf(action: String): String = action.trim().substringBefore('?').trimEnd('/')

    /** "screen/x" → ["screen/x", "screen"]. */
    private fun prefixes(key: String): List<String> {
        val parts = key.split('/')
        return (parts.size downTo 1).map { parts.take(it).joinToString("/") }
    }
}
