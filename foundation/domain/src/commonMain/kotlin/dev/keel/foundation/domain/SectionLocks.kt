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
 * The currently "Unavailable" sections, one per app. It merges two sources: the server's sections file
 * ([set]) and what the admin set from the app (`sections/` and `retired/` in Firestore, [setFromApp]). A turned-off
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

    /** What is in the server's sections file. */
    fun set(locks: Map<String, SectionLock>) {
        _fromFile.value = locks
        publish()
    }

    /** What the admin set from the app (Firestore `sections/` and `retired/`). */
    fun setFromApp(locks: Map<String, SectionLock>) {
        _fromApp.value = locks
        publish()
    }

    /**
     * Merges the two sources into [locks]. The file and the app arrive from different coroutines: if one changed while the
     * other was being merged, it is merged again, so a mix with a stale half is never left published.
     */
    private fun publish() {
        while (true) {
            val file = _fromFile.value
            val app = _fromApp.value
            _locks.value = SectionKeys.merge(file, app)
            if (_fromFile.value === file && _fromApp.value === app) return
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
