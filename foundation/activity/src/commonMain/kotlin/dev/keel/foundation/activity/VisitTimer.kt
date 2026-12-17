package dev.keel.foundation.activity

import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * Measures a visit and records it in the journal when it meets its rule. The app shell uses it, since it already
 * knows which screen the person is on: that way no feature measures on its own.
 *
 * - Time only runs while the app is in the foreground: [pause] when it goes to the background, [enter] with the same
 *   [key] when it returns (it is still the same visit and does not count again).
 * - Before its rule's minimum nothing is recorded: neither the visit nor its seconds. Once it is met, everything
 *   accumulated is recorded, and whatever follows, up to the rule's cap.
 * - On every pause what already counts is saved, in case the system kills the app in the background.
 */
class VisitTimer(
    private val journal: ActivityJournal,
    private val time: TimeSource = TimeSource.Monotonic,
) {
    private class Running(val item: ActivityItem, var recorded: Long = 0, var counted: Boolean = false)

    private var key: String? = null
    private var running: List<Running> = emptyList()
    private var total = 0L
    private var since: TimeMark? = null

    /** The person is on screen [key] viewing [items]. A different [key] closes the previous visit. */
    fun enter(key: String, items: List<ActivityItem>) {
        if (key != this.key) {
            flush()
            this.key = key
            running = items.map(::Running)
            total = 0
        }
        if (since == null) since = time.markNow()
    }

    /** The app is no longer in the foreground: time stops and what already counts is saved. */
    fun pause() {
        flush()
        since = null
    }

    /** They moved to a screen that is not measured. */
    fun leave() {
        pause()
        key = null
        running = emptyList()
    }

    private fun flush() {
        val mark = since ?: return
        total += mark.elapsedNow().inWholeSeconds
        since = time.markNow()
        for (visit in running) {
            val rule = ActivityRules.of(visit.item.kind)
            val seconds = total.coerceAtMost(rule.maxSeconds.toLong())
            if (seconds < rule.minSeconds) continue
            if (seconds > visit.recorded || !visit.counted) {
                journal.record(visit.item, seconds - visit.recorded, counts = !visit.counted)
            }
            visit.recorded = seconds
            visit.counted = true
        }
    }
}
