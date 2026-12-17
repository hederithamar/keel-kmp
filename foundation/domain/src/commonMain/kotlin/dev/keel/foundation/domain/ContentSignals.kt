package dev.keel.foundation.domain

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * "Check the published content now": signaled by a silent data push (`type: content`) sent by hand after
 * an urgent fix. foundation/notifications emits it on receiving it and
 * `ContentInitializer` (foundation/content) listens to it, checking the manifest without waiting for its next check.
 *
 * With nobody listening (the app has not started its content yet) the notice is lost on purpose: the next launch checks
 * anyway.
 */
object ContentSignals {
    // One pending is enough: several notices in a row ask for the same thing.
    private val _events = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    val events: SharedFlow<Unit> = _events.asSharedFlow()

    /** What was published changed: the manifest should be checked. It does not block; it can be called from any thread. */
    fun stale() {
        _events.tryEmit(Unit)
    }
}
