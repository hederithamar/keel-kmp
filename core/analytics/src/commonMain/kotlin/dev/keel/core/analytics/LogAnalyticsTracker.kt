package dev.keel.core.analytics

import dev.keel.core.domain.AnalyticsTracker

/** Writes events to the log (`[analytics] event {…}`) where there is no Firebase (desktop, or without the Firebase configuration). */
class LogAnalyticsTracker : AnalyticsTracker {
    override fun track(event: String, params: Map<String, String>) {
        println("[analytics] $event $params")
    }
}
