package dev.keel.foundation.analytics

import dev.keel.foundation.domain.CrashReporter
import kotlin.test.Test
import kotlin.test.assertEquals

class CrashReportersTest {
    private class Recording : CrashReporter {
        val seen = mutableListOf<String>()
        override fun log(message: String) { seen += "log:$message" }
        override fun record(error: Throwable, where: String?) { seen += "error:${error.message}@$where" }
        override fun setKey(key: String, value: String) { seen += "key:$key=$value" }
    }

    private object Broken : CrashReporter {
        override fun log(message: String) = error("no network")
        override fun record(error: Throwable, where: String?) = error("no network")
        override fun setKey(key: String, value: String) = error("no network")
    }

    @Test
    fun everyDestinationGetsEachReport() {
        val first = Recording()
        val second = Recording()
        val reporter = CrashReporters(listOf(first, second))
        reporter.log("opened profile")
        reporter.setKey("screen", "profile")
        reporter.record(IllegalStateException("failed"), where = "profile.save")
        val expected = listOf("log:opened profile", "key:screen=profile", "error:failed@profile.save")
        assertEquals(expected, first.seen)
        assertEquals(expected, second.seen)
    }

    @Test
    fun aDestinationThatFailsDoesNotStopTheOthersNorTheApp() {
        val after = Recording()
        val reporter = CrashReporters(listOf(Broken, after))
        reporter.record(IllegalStateException("failed"), where = null)
        reporter.log("keeps going")
        assertEquals(listOf("error:failed@null", "log:keeps going"), after.seen)
    }
}
