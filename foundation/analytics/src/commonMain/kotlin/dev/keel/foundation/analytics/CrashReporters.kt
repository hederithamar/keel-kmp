package dev.keel.foundation.analytics

import dev.keel.foundation.domain.CrashReporter

/**
 * Fans each report out to several destinations: the platform's (Crashlytics or the log) and any the project adds to the
 * graph. If one destination fails, the others still get the report and the app keeps going: reporting an error must never cause another.
 */
internal class CrashReporters(private val all: List<CrashReporter>) : CrashReporter {
    override fun log(message: String) = each { it.log(message) }

    override fun record(error: Throwable, where: String?) = each { it.record(error, where) }

    override fun setKey(key: String, value: String) = each { it.setKey(key, value) }

    @Suppress("TooGenericExceptionCaught")
    private inline fun each(send: (CrashReporter) -> Unit) {
        for (reporter in all) {
            try {
                send(reporter)
            } catch (e: Exception) {
                println("[crash] a destination failed: ${e::class.simpleName}")
            }
        }
    }
}
