package dev.keel.foundation.analytics

import dev.keel.foundation.domain.AnalyticsTracker
import dev.keel.foundation.domain.CrashReporter
import kotlin.concurrent.Volatile
import kotlin.experimental.ExperimentalNativeApi

/**
 * The Firebase SDK on iOS is the Swift one: Kotlin does not call it directly. The app connects it at launch
 * (iosApp › iOSApp.swift → installFirebase) by passing these functions; until it does, everything goes to the log.
 */
class IosFirebase(
    val logEvent: (name: String, params: Map<String, String>) -> Unit,
    val log: (message: String) -> Unit,
    /** An error: name (the class), reason (message and causes) and the Kotlin stack, one line per frame. */
    val recordError: (name: String, reason: String, frames: List<String>) -> Unit,
    val setKey: (key: String, value: String) -> Unit,
) {
    companion object {
        @Volatile
        internal var current: IosFirebase? = null
            private set

        /**
         * Connects Firebase (already configured in Swift) and reports crashes from a Kotlin exception nobody caught,
         * with its Kotlin stack (Crashlytics would only see the crash signal).
         */
        @OptIn(ExperimentalNativeApi::class)
        fun install(bridge: IosFirebase) {
            val first = current == null
            current = bridge
            if (!first) return
            var previous: ReportUnhandledExceptionHook? = null
            previous = setUnhandledExceptionHook { error ->
                current?.let { record(it, error, where = "fatal") }
                previous?.invoke(error)
            }
        }

        @OptIn(ExperimentalNativeApi::class)
        internal fun record(bridge: IosFirebase, error: Throwable, where: String?) {
            val reason = buildString {
                where?.let { append("[").append(it).append("] ") }
                append(error.message.orEmpty())
                var cause = error.cause
                while (cause != null) {
                    append(" ← ").append(cause::class.simpleName).append(": ").append(cause.message.orEmpty())
                    cause = cause.cause
                }
            }
            bridge.recordError(error::class.qualifiedName ?: error::class.simpleName ?: "Throwable", reason, error.getStackTrace().toList())
        }
    }
}

internal actual fun platformTracker(): AnalyticsTracker = IosTracker

internal actual fun platformCrashReporter(): CrashReporter = IosCrashReporter

private object IosTracker : AnalyticsTracker {
    private val fallback = LogAnalyticsTracker()

    override fun track(event: String, params: Map<String, String>) {
        val firebase = IosFirebase.current ?: return fallback.track(event, params)
        // Same limits as on Android: names up to 40 characters and values up to 100.
        firebase.logEvent(event.take(40), params.entries.associate { (k, v) -> k.take(40) to v.take(100) })
    }
}

private object IosCrashReporter : CrashReporter {
    private val fallback = LogCrashReporter()

    override fun log(message: String) {
        IosFirebase.current?.log?.invoke(message) ?: fallback.log(message)
    }

    override fun record(error: Throwable, where: String?) {
        val firebase = IosFirebase.current ?: return fallback.record(error, where)
        IosFirebase.record(firebase, error, where)
    }

    override fun setKey(key: String, value: String) {
        IosFirebase.current?.setKey?.invoke(key, value)
    }
}
