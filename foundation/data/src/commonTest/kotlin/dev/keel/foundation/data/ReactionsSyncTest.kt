package dev.keel.foundation.data

import dev.keel.foundation.data.firestore.FirestoreRest
import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.data.repository.DefaultReactionsRepository
import dev.keel.foundation.domain.AccessTokenProvider
import dev.keel.foundation.domain.ReactionKeys
import dev.keel.foundation.domain.SessionRepository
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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * "Like": it shows instantly, a single commit goes up with the person's document and the count ±1, offline it stays
 * pending, removing leaves `on: false`, the count is read once every 10 minutes and each account sees only its own.
 */
class ReactionsSyncTest {
    private val settings = MapSettings()
    private val ana = User("ana", "Ana", "ana@keel.dev")
    private val beto = User("beto", "Beto", "beto@keel.dev")
    private val session = object : SessionRepository { override val currentUser = MutableStateFlow<User?>(ana) }
    private val tokens = object : AccessTokenProvider { override suspend fun accessToken() = "t" }
    private val config = AppConfig(firebaseApiKey = null, firebaseProjectId = "p", layoutsBaseUrl = null)
    private val requests = MutableStateFlow<List<Triple<HttpMethod, String, String>>>(emptyList())
    private var online = true
    private var commitsFail = false
    private var committed = 0
    private var serverCount: Int? = 7
    /** What was committed, by name: the server gives it back when asked for the account's data. */
    private val documents = MutableStateFlow<Map<String, JsonObject>>(emptyMap())
    private val key = ReactionKeys.of("article", "bienvenida")

    private val client = HttpClient(
        MockEngine { request ->
            if (!online) throw IllegalStateException("sin red")
            val path = request.url.encodedPath
            requests.update { it + Triple(request.method, path, (request.body as? TextContent)?.text.orEmpty()) }
            val json = headersOf(HttpHeaders.ContentType, "application/json")
            when {
                path.endsWith(":commit") && commitsFail -> respond("{}", HttpStatusCode.ServiceUnavailable, json)
                path.endsWith(":runQuery") -> respond(reactionsOf(path), HttpStatusCode.OK, json)
                request.method == HttpMethod.Get && "/reactions/" in path -> serverCount
                    ?.let { respond("""{"fields":{"count":{"integerValue":"$it"}}}""", HttpStatusCode.OK, json) }
                    ?: respond("""{"error":{"code":404}}""", HttpStatusCode.NotFound, json)
                else -> {
                    if (path.endsWith(":commit")) {
                        remember((request.body as TextContent).text)
                        committed++
                    }
                    respond("{}", HttpStatusCode.OK, json)
                }
            }
        },
    ) { install(ContentNegotiation) { json() } }

    private fun repo() = DefaultReactionsRepository(FirestoreRest(client, config, tokens), tokens, session, settings)

    private fun remember(commit: String) {
        val person = Json.parseToJsonElement(commit).jsonObject.getValue("writes").jsonArray.first().jsonObject.getValue("update").jsonObject
        documents.update { it + (person.getValue("name").jsonPrimitive.content to person) }
    }

    private fun reactionsOf(path: String): String {
        val account = path.substringAfter("/documents/").removeSuffix(":runQuery")
        val rows = documents.value.filterKeys { "/documents/$account/" in it }.values.map { """{"document":$it,"readTime":"$READ"}""" }
        return rows.ifEmpty { listOf("""{"readTime":"$READ"}""") }.joinToString(",", "[", "]")
    }

    private fun commits() = requests.value.filter { it.second.endsWith(":commit") }.map { it.third }

    private fun countReads() = requests.value.count { it.first == HttpMethod.Get && "/reactions/" in it.second }

    private fun waitUntil(check: () -> Boolean) = runBlocking { withTimeout(5_000) { while (!check()) delay(10) } }

    @Test
    fun markingShowsAtOnceAndSendsOneCommitWithBothWrites() {
        val repo = repo()
        waitUntil { requests.value.any { it.second.endsWith(":runQuery") } }
        assertTrue(repo.toggle(key))
        assertEquals(setOf(key), repo.mine.value, "it shows immediately")
        waitUntil { commits().size == 1 }
        val writes = Json.parseToJsonElement(commits().single()).jsonObject.getValue("writes").jsonArray
        assertEquals(2, writes.size, "a single operation with two writes")
        val mine = writes[0].toString()
        assertTrue("documents/users/ana/reactions/$key" in mine && "\"booleanValue\":true" in mine && "REQUEST_TIME" in mine, mine)
        val count = writes[1].toString()
        assertTrue("documents/reactions/$key" in count && "\"increment\":{\"integerValue\":\"1\"}" in count, count)
        assertTrue("\"updateMask\":{\"fieldPaths\":[]}" in count, "solo toca count: $count")
    }

    @Test
    fun withoutNetworkItStaysPendingAndGoesUpLater() {
        online = false
        val first = repo()
        assertTrue(first.toggle(key))
        assertEquals(setOf(key), first.mine.value)
        runBlocking { delay(200) }
        assertTrue(commits().isEmpty())

        // When the network returns (another startup), what is pending goes up and the count read already includes the person's own even if it had not gone up.
        serverCount = 3
        online = true
        val next = repo()
        assertEquals(setOf(key), next.mine.value, "it was stored on the phone")
        waitUntil { commits().size == 1 }
        assertTrue("\"integerValue\":\"1\"" in commits().single())
        // The phone notes that it went up a moment after the server receives it; until then the count adds the person's own.
        waitUntil { settings.getStringOrNull("reactions.pending.ana") == null }
        runBlocking { next.refreshCount(key) }
        assertEquals(3, next.count(key).value, "it already went up: the server count includes it")
    }

    @Test
    fun countReadWhileStillPendingIncludesYourOwn() {
        val repo = repo()
        waitUntil { requests.value.any { it.second.endsWith(":runQuery") } }
        commitsFail = true
        serverCount = 3
        repo.toggle(key)
        waitUntil { commits().size == 1 }
        // The commit did not go out: the server count (3) does not have it yet, and the read adds the person's own.
        runBlocking { repo.refreshCount(key) }
        assertEquals(4, repo.count(key).value)
        // Opening content also retries what is pending.
        commitsFail = false
        runBlocking { repo.refreshCount(key) }
        waitUntil { committed > 0 }
        assertTrue(commits().all { "\"integerValue\":\"1\"" in it })
    }

    @Test
    fun unmarkingLeavesOnFalseAndSubtracts() {
        val repo = repo()
        waitUntil { requests.value.any { it.second.endsWith(":runQuery") } }
        repo.toggle(key)
        waitUntil { commits().size == 1 }
        assertFalse(repo.toggle(key))
        assertTrue(repo.mine.value.isEmpty())
        waitUntil { commits().size == 2 }
        val body = commits()[1]
        assertTrue("\"booleanValue\":false" in body && "\"integerValue\":\"-1\"" in body, body)
        assertTrue(requests.value.none { it.first == HttpMethod.Delete }, "the document is not deleted")
    }

    @Test
    fun theCountIsReadOnceInTenMinutesAndReflectsYourOwnAtOnce() {
        val repo = repo()
        waitUntil { requests.value.any { it.second.endsWith(":runQuery") } }
        runBlocking { repo.refreshCount(key) }
        runBlocking { repo.refreshCount(key) }
        assertEquals(7, repo.count(key).value)
        assertEquals(1, countReads(), "a single read within the 10 minutes")

        repo.toggle(key)
        assertEquals(8, repo.count(key).value, "the person's own shows without another read")
        runBlocking { repo.refreshCount(key) }
        assertEquals(1, countReads())

        // Another startup within the 10 minutes: what is stored on the phone holds.
        val again = repo()
        runBlocking { again.refreshCount(key) }
        assertEquals(8, again.count(key).value)
        assertEquals(1, countReads())
    }

    @Test
    fun aCountNobodyHasYetIsZero() {
        serverCount = null
        val repo = repo()
        runBlocking { repo.refreshCount(ReactionKeys.of("screen", "horarios")) }
        assertEquals(0, repo.count(ReactionKeys.of("screen", "horarios")).value)
    }

    @Test
    fun anotherAccountDoesNotSeeWhatTheFirstMarked() {
        val repo = repo()
        waitUntil { requests.value.any { it.second.endsWith(":runQuery") } }
        repo.toggle(key)
        session.currentUser.value = beto
        waitUntil { repo.mine.value.isEmpty() }
        val other = ReactionKeys.of("article", "guia/3")
        repo.toggle(other)
        assertEquals(setOf(other), repo.mine.value)
        waitUntil { commits().any { "users/beto/reactions/$other" in it } }
        assertTrue(commits().none { "users/beto/reactions/$key" in it })

        session.currentUser.value = ana
        waitUntil { repo.mine.value == setOf(key) }
    }

    @Test
    fun withoutSessionThereAreNoReactions() {
        session.currentUser.value = null
        val repo = repo()
        assertFalse(repo.toggle(key))
        assertTrue(repo.mine.value.isEmpty())
        runBlocking { delay(100) }
        assertTrue(commits().isEmpty())
    }

    private companion object {
        const val READ = "2026-11-30T15:00:00Z"
    }
}
