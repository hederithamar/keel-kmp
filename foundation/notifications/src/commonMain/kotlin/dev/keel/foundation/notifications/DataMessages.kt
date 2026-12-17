package dev.keel.foundation.notifications

import dev.keel.foundation.domain.ContentSignals

/**
 * Data push messages (no visible notification) that the app handles on its own. Today there is one: `type: content`,
 * which the server sends after an urgent correction to published content, so phones check the manifest without
 * waiting for their next check.
 */
const val DATA_TYPE_CONTENT = "content"

/** Whether [data] (the push data) is the "check the published content" signal. */
fun isContentSignal(data: Map<String, String>): Boolean = data["type"] == DATA_TYPE_CONTENT

/**
 * Handles a data message: if it is one the app knows, it does its job and returns true (nothing is shown). If not,
 * false, and whoever received it carries on as usual.
 */
fun handleDataMessage(data: Map<String, String>): Boolean {
    if (!isContentSignal(data)) return false
    ContentSignals.stale()
    return true
}
