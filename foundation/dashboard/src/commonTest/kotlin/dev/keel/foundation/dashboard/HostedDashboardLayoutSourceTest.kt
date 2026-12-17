package dev.keel.foundation.dashboard

import dev.keel.foundation.content.HostedContent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class HostedDashboardLayoutSourceTest {

    private class FakeContent(private val files: Map<String, String>) : HostedContent {
        val asked = mutableListOf<String>()
        override val changes: SharedFlow<Set<String>> = MutableSharedFlow()
        override fun cached(path: String): String? = files[path]
        override suspend fun get(path: String): String? = files[path].also { asked += path }
        override suspend fun sync(force: Boolean) = Unit
    }

    @Test
    fun asksForScreensJsonByItsPath() = runTest {
        val content = FakeContent(mapOf("screens/market.json" to """{"sections":[]}"""))
        assertEquals("""{"sections":[]}""", HostedDashboardLayoutSource(content).fetch("market"))
        assertFailsWith<NoSuchElementException> { HostedDashboardLayoutSource(content).fetch("home") }
        assertEquals(listOf("screens/market.json", "screens/home.json"), content.asked)
    }
}
