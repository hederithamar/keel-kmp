package dev.keel.foundation.domain

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * "No permission" from the server. The person's roles are stored on the phone (12 h): if someone removed or
 * changed one, the app keeps showing buttons that Firestore already rejects. Any Remote that receives a 403
 * (`PERMISSION_DENIED`) calls [denied]; whoever stores the roles (the app's `RolesRepository`) listens to
 * [events], forgets them and reads them again (with its own minimum between re-reads, to avoid looping).
 *
 * Signaling does not change the error: whoever received the 403 keeps showing it as before.
 */
object PermissionSignals {
    private val _events = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    /** One signal per "no permission" (those that arrive together are merged into one). */
    val events: SharedFlow<Unit> = _events.asSharedFlow()

    /** The server answered "no permission" (HTTP 403) to something the app believed was allowed. */
    fun denied() {
        _events.tryEmit(Unit)
    }
}
