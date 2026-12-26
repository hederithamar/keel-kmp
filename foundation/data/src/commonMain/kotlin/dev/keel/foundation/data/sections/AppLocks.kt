package dev.keel.foundation.data.sections

import dev.keel.foundation.model.SectionLock
import kotlin.time.Instant
import kotlinx.serialization.Serializable

/**
 * A section turned off in Firestore (`sections/{key with ~}`), as read: with [until] it opens on its own (seconds since
 * 1970) and with [openTo] the people on those lists do see it; [hidden] and [message] say how everyone else sees it.
 * [openTo] with [EVERYONE] is not turned off: it opens to all what the content gate keeps closed by default.
 */
@Serializable
data class SetLock(
    val key: String,
    val title: String,
    val message: String = "",
    val hidden: Boolean = false,
    val until: Long? = null,
    val openTo: List<String> = emptyList(),
) {
    val lock: SectionLock get() = SectionLock(key, title, message, hidden)

    companion object {
        /** In [openTo], instead of a list. The gate reads it too (`backend/cloudflare/src/access.js`). */
        const val EVERYONE = "everyone"
    }
}

/**
 * Everything turned off in Firestore and which lists this person is on ([mine]). It is stored on the phone, so when the
 * app opens, or offline, the last thing known applies.
 */
@Serializable
data class AppLocks(val sections: List<SetLock> = emptyList(), val mine: List<String> = emptyList()) {
    /** What applies to this person [now]: without what is open to one of their lists or has already ended. */
    fun forMe(now: Instant): Map<String, SectionLock> = sections
        .filter { s -> s.openTo.none { it in mine || it == SetLock.EVERYONE } && (s.until == null || s.until > now.epochSeconds) }
        .associate { it.key to it.lock }
}
