package dev.keel.foundation.analytics

import com.google.firebase.FirebaseApp
import com.google.firebase.crashlytics.FirebaseCrashlytics
import dev.keel.foundation.domain.CrashReporter

internal actual fun platformCrashReporter(): CrashReporter = FirebaseCrashReporter()

/**
 * Sends caught errors to Crashlytics. Crashlytics reports unexpected crashes on its own as soon as the app
 * starts Firebase (foundation:notifications, with the values in local.properties). Without Firebase, they go to the log.
 */
private class FirebaseCrashReporter : CrashReporter {
    private val fallback = LogCrashReporter()

    // FirebaseApp.getInstance() fails if the app did not start Firebase: then, to the log.
    private val crashlytics: FirebaseCrashlytics?
        get() = runCatching { FirebaseApp.getInstance(); FirebaseCrashlytics.getInstance() }.getOrNull()

    override fun log(message: String) {
        crashlytics?.log(message) ?: fallback.log(message)
    }

    override fun record(error: Throwable, where: String?) {
        val c = crashlytics ?: return fallback.record(error, where)
        where?.let { c.setCustomKey("where", it) }
        c.recordException(error)
    }

    override fun setKey(key: String, value: String) {
        crashlytics?.setCustomKey(key, value)
    }
}
