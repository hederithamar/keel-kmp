package dev.keel.foundation.analytics

import android.os.Bundle
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import dev.keel.foundation.domain.AnalyticsTracker

internal actual fun platformTracker(): AnalyticsTracker = FirebaseAnalyticsTracker()

/**
 * Sends events to Firebase Analytics. No user id and no advertising id (turned off in the app manifest):
 * only what gets opened and how much is read. If the app did not start Firebase, they go to the log instead.
 */
private class FirebaseAnalyticsTracker : AnalyticsTracker {
    private val fallback = LogAnalyticsTracker()
    private val analytics: FirebaseAnalytics? by lazy {
        runCatching { FirebaseAnalytics.getInstance(FirebaseApp.getInstance().applicationContext) }.getOrNull()
    }

    override fun track(event: String, params: Map<String, String>) {
        val firebase = analytics ?: return fallback.track(event, params)
        val bundle = Bundle()
        // Firebase limits: names up to 40 characters and values up to 100.
        // Quantities go as numbers so Analytics can sum and average them.
        params.forEach { (key, value) ->
            val number = value.toLongOrNull()?.takeIf { key in NUMERIC }
            if (number != null) bundle.putLong(key.take(40), number) else bundle.putString(key.take(40), value.take(100))
        }
        firebase.logEvent(event.take(40), bundle)
    }

    override fun setUserProperty(name: String, value: String?) {
        analytics?.setUserProperty(name.take(24), value?.take(36))
    }

    private companion object {
        val NUMERIC = setOf("seconds", "scroll_percent", "pages", "steps", "days", "hour")
    }
}
