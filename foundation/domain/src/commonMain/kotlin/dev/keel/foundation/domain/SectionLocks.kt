package dev.keel.foundation.domain

import dev.keel.foundation.model.SectionKeys
import dev.keel.foundation.model.SectionLock
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The currently "Unavailable" sections, one per app. It merges the server's sections file
 * ([set]), what whoever operates the app set in Firestore (`sections/`, [setFromApp]), as it applies to this person, and what the
 * content gate does not hand to them ([setClosed]). A turned-off
 * section is still visible, dimmed and with a lock; tapping it does not open it and the sheet with its message appears ([blocked]). The
 * rules for the keys, stateless, are in [SectionKeys].
 *
 * The design system does not know it: the app passes it [locks] through `LocalSectionLocks` to draw the lock.
 */
@SingleIn(AppScope::class)
@Inject
class SectionLocks {
    private val _fromFile = MutableStateFlow<Map<String, SectionLock>>(emptyMap())
    private val _fromApp = MutableStateFlow<Map<String, SectionLock>>(emptyMap())
    private val _closed = MutableStateFlow<Map<String, SectionLock>>(emptyMap())
    private val _locks = MutableStateFlow<Map<String, SectionLock>>(emptyMap())
    private val _blocked = MutableSharedFlow<SectionLock>(extraBufferCapacity = 1)

    /** What is turned off now, by key: the file and the app together ([SectionKeys.merge]). */
    val locks: StateFlow<Map<String, SectionLock>> = _locks.asStateFlow()

    /** What comes from the file (changed from the computer). */
    val fromFile: StateFlow<Map<String, SectionLock>> = _fromFile.asStateFlow()

    /** What the admin set from the app. */
    val fromApp: StateFlow<Map<String, SectionLock>> = _fromApp.asStateFlow()

    /** Something turned off was tapped: the app shows the sheet with its message. */
    val blocked: SharedFlow<SectionLock> = _blocked.asSharedFlow()

    /**
     * The section this app is all about, if it is about one: hidden, it stays in view with its lock (an app with nothing on
     * its home explains nothing). What is inside it can still be hidden on its own. The app sets it at startup.
     */
    var home: String? = null
        set(value) {
            field = value
            publish()
        }

    /** What is in the server's sections file. */
    fun set(locks: Map<String, SectionLock>) {
        _fromFile.value = locks
        publish()
    }

    /** What whoever operates the app set (Firestore `sections/`), without what this person can see for being on a list. */
    fun setFromApp(locks: Map<String, SectionLock>) {
        _fromApp.value = locks
        publish()
    }

    /**
     * What the content gate does not hand to this person, hidden. What the file or the admin says about a section comes first:
     * one that is locked is still seen with its lock.
     */
    fun setClosed(locks: Map<String, SectionLock>) {
        _closed.value = locks
        publish()
    }

    /**
     * Merges the sources into [locks]. They arrive from different coroutines: if one changed while the
     * other was being merged, it is merged again, so a mix with a stale half is never left published.
     */
    private fun publish() {
        while (true) {
            val file = _fromFile.value
            val app = _fromApp.value
            val closed = _closed.value
            _locks.value = (closed + SectionKeys.merge(file, app)).mapValues { (key, lock) -> if (key == home) lock.copy(hidden = false) else lock }
            if (_fromFile.value === file && _fromApp.value === app && _closed.value === closed) return
        }
    }

    /** What is turned off that [action] would open, or null if it is available. */
    fun lockFor(action: String?): SectionLock? = SectionKeys.lockFor(action, _locks.value)

    /** Is what [action] opens hidden? Then its entry point is not shown. */
    fun isHidden(action: String?): Boolean = SectionKeys.isHidden(action, _locks.value)

    /**
     * If [action] is turned off, it notifies (the sheet appears) and returns true: whoever was going to open it does not. It is the
     * navigation checkpoint (`SectionGate`), whether the action comes from home, from Search, from a notification or from a link.
     */
    fun intercept(action: String?): Boolean {
        val lock = lockFor(action) ?: return false
        _blocked.tryEmit(lock)
        return true
    }
}
