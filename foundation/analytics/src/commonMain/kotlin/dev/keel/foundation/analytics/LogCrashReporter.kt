package dev.keel.foundation.analytics

import dev.keel.foundation.domain.CrashReporter

/** Writes to the log (`[crash] …`) where there is no Crashlytics (desktop, or without the Firebase configuration). */
class LogCrashReporter : CrashReporter {
    override fun log(message: String) = println("[crash] $message")

    override fun record(error: Throwable, where: String?) {
        println("[crash] ${where?.let { "$it: " }.orEmpty()}${error::class.simpleName}: ${error.message}")
    }

    override fun setKey(key: String, value: String) = Unit
}
