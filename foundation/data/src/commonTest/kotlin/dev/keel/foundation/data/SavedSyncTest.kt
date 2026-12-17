package dev.keel.foundation.data

import dev.keel.foundation.data.firestore.FirestoreRest
import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.data.repository.DefaultSavedRepository
import dev.keel.foundation.domain.AccessTokenProvider
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.model.SavedItem
import dev.keel.foundation.model.User
import com.russhwolf.settings.MapSettings
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/**
 * Saved items by difference: the first time everything, afterwards only what changed (with tombstones for what was removed on another
 * phone) and a full read per week. Removing one leaves a tombstone instead of deleting the document.
 */
class SavedSyncTest {
    private class FakeClock(var now: Instant) : Clock {
        override fun now() = now
    }

    private val clock = FakeClock(Instant.parse("2026-11-30T15:00:00Z"))
    private val settings = MapSettings()
    private val session = object : SessionRepository { override val currentUser = MutableStateFlow<User?>(User("ana", "Ana", "ana@keel.dev")) }
    private val tokens = object : AccessTokenProvider { override suspend fun accessToken() = "t" }
    private val config = AppConfig(firebaseApiKey = null, firebaseProjectId = "p", layoutsBaseUrl = null)
    private val requests = MutableStateFlow<List<Triple<HttpMethod, String, String>>>(emptyList())
    private var rows = """[{"readTime":"2026-11-30T15:00:00Z"}]"""

    private val client = HttpClient(
        MockEngine { request ->
            val path = request.url.encodedPath
            requests.update { it + Triple(request.method, path, (request.body as? TextContent)?.text.orEmpty()) }
            val json = headersOf(HttpHeaders.ContentType, "application/json")
            if (path.endsWith(":runQuery")) respond(rows, HttpStatusCode.OK, json) else respond("{}", HttpStatusCode.OK, json)
        },
    ) { install(ContentNegotiation) { json() } }

    private fun repo() = DefaultSavedRepository(FirestoreRest(client, config, tokens), tokens, session, settings, clock)

    private fun queries() = requests.value.filter { it.second.endsWith(":runQuery") }.map { it.third }

    private fun waitUntil(check: () -> Boolean) = runBlocking { withTimeout(5_000) { while (!check()) delay(10) } }

    private fun doc(id: String, title: String) =
        """{"document":{"name":"projects/p/databases/(default)/documents/users/ana/saved/$id","fields":{
           "kind":{"stringValue":"article"},"title":{"stringValue":"$title"},"action":{"stringValue":"keel://$id"},
           "savedAt":{"integerValue":"1"},"updatedAt":{"timestampValue":"2026-11-30T14:00:00Z"}}},"readTime":"2026-11-30T15:00:00Z"}"""

    private fun tombstone(id: String) =
        """{"document":{"name":"projects/p/databases/(default)/documents/users/ana/saved/$id","fields":{
           "deleted":{"booleanValue":true},"updatedAt":{"timestampValue":"2026-11-30T14:00:00Z"}}},"readTime":"2026-11-30T15:00:00Z"}"""

    @Test
    fun theSecondStartAsksOnlyForWhatChangedAndAnotherPhonesRemovalDisappears() {
        rows = "[" + doc("a", "Uno") + "," + doc("b", "Dos") + "]"
        val first = repo()
        waitUntil { first.items.value.size == 2 }
        assertFalse("where" in queries()[0], "the first time it fetches everything")

        // On another phone they removed "a" and saved "c": the changes query brings the tombstone and the new one.
        clock.now += 1.days
        rows = "[" + tombstone("a") + "," + doc("c", "Tres") + "]"
        val next = repo()
        waitUntil { next.items.value.map { it.id }.toSet() == setOf("b", "c") }
        assertTrue("GREATER_THAN" in queries()[1] && "2026-11-30T14:59:00Z" in queries()[1], queries()[1])
    }

    @Test
    fun onceAWeekItReadsEverythingAndWhatTheAccountNoLongerHasGoesAway() {
        rows = "[" + doc("a", "Uno") + "," + doc("b", "Dos") + "]"
        val first = repo()
        waitUntil { first.items.value.size == 2 }

        // An earlier version of the app really deleted "a": only the weekly full read finds out.
        clock.now += 7.days
        rows = "[" + doc("b", "Dos") + "]"
        val next = repo()
        waitUntil { next.items.value.map { it.id } == listOf("b") }
        assertFalse("where" in queries()[1])
    }

    @Test
    fun removingLeavesATombstoneInsteadOfDeleting() {
        rows = "[" + doc("a", "Uno") + "]"
        val repo = repo()
        waitUntil { repo.items.value.size == 1 }
        runBlocking { repo.remove("a") }
        waitUntil { requests.value.any { it.second.endsWith(":commit") && "\"deleted\"" in it.third } }
        assertTrue(requests.value.none { it.first == HttpMethod.Delete }, "the document is not deleted")
        assertTrue(repo.items.value.isEmpty())
    }

    @Test
    fun savingWritesTheServerTime() {
        val repo = repo()
        waitUntil { queries().size == 1 }
        runBlocking { repo.toggle(SavedItem(id = "z", kind = "article", title = "Z", action = "keel://z", savedAt = 0)) }
        waitUntil { requests.value.any { it.second.endsWith(":commit") } }
        val body = requests.value.first { it.second.endsWith(":commit") }.third
        assertTrue("REQUEST_TIME" in body && "\"title\"" in body, body)
        assertEquals(listOf("z"), repo.items.value.map { it.id })
    }
}
