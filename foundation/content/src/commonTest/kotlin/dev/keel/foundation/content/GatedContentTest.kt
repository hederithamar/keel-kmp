package dev.keel.foundation.content

import com.russhwolf.settings.MapSettings
import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.data.remote.SessionContentGate
import dev.keel.foundation.domain.AccessTokenProvider
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.model.User
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield

/** Content only some people may download: the gate hands it, under the same paths as Hosting. */
class GatedContentTest {
    private val settings = MapSettings()
    private val requests = mutableListOf<String>()
    private val session = object : SessionRepository, AccessTokenProvider {
        override val currentUser = MutableStateFlow<User?>(user("ana"))
        override suspend fun accessToken() = currentUser.value?.let { "token-${it.id}" }
    }
    private var gateUrl = "https://gate.test"

    /** Who may see the guide, and its hash. */
    private var allowed = setOf("ana")
    private var hash = "h1"
    private var hosting = mapOf("screens/home.json" to "home")
    private var gateStatus: HttpStatusCode? = null
    private var offline = false

    private fun user(id: String) = User(id, id, "$id@example.com")

    private val client = HttpClient(MockEngine { request ->
        requests += request.url.host.substringBefore('.') + request.url.encodedPath
        val who = request.headers[HttpHeaders.Authorization]?.removePrefix("Bearer token-")
        val path = request.url.encodedPath
        val body = when {
            offline -> error("no network")
            request.url.host == "h.test" -> {
                assertNull(who, "the session never goes to Hosting")
                if (path == "/manifest.json") """{"gate":"$gateUrl/","files":{${hosting.keys.joinToString { "\"$it\":\"a1\"" }}}}""" else hosting[path.drop(1)]
            }
            gateStatus != null -> return@MockEngine respondError(gateStatus!!)
            path == "/catalog" -> {
                val body = if (who in allowed) """{"content":{"guide~team":{"data/guide.json":"$hash"}}}""" else """{"content":{}}"""
                val tag = "\"${body.hashCode()}\""
                if (request.headers[HttpHeaders.IfNoneMatch] == tag) return@MockEngine respond("", HttpStatusCode.NotModified)
                return@MockEngine respond(body, headers = headersOf(HttpHeaders.ETag, tag))
            }
            path == "/contents" -> {
                if (who != "admin") return@MockEngine respondError(HttpStatusCode.Forbidden)
                """{"content":{"guide~team":{"default":"hidden"},"course~cooking":{"default":null,"title":"Cooking"}}}"""
            }
            who !in allowed -> return@MockEngine respondError(HttpStatusCode.Forbidden)
            path == "/content/guide~team/$GUIDE" -> "guide $hash"
            else -> null
        }
        if (body == null) respondError(HttpStatusCode.NotFound) else respond(body)
    }) { expectSuccess = true }

    private fun content() = ManifestHostedContent(AppConfig(layoutsBaseUrl = "https://h.test/"), settings, gate = SessionContentGate(session, session) { client }) { client }

    @Test
    fun whoeverIsOnTheListGetsItOnceAndTheRestStillComesFromHosting() = runTest {
        val c = content()
        assertEquals("guide h1", c.get(GUIDE))
        assertEquals("guide h1", c.get(GUIDE))
        assertEquals("home", c.get("screens/home.json"))
        assertEquals(listOf("h/manifest.json", "gate/catalog", "gate/content/guide~team/$GUIDE", "h/screens/home.json"), requests)
        assertEquals("guide h1", c.bytes(GUIDE)?.decodeToString())
    }

    @Test
    fun whoeverIsNotOnTheListGetsNothing() = runTest {
        allowed = emptySet()
        assertNull(content().get(GUIDE))
        assertNull(content().bytes(GUIDE))
    }

    @Test
    fun leavingTheListRemovesWhatWasDownloadedAndAnnouncesIt() = runTest {
        val c = content()
        c.get(GUIDE)
        allowed = emptySet()
        val changed = async { c.changes.first() }
        yield()
        c.sync(force = true)
        assertEquals(setOf(GUIDE), changed.await())
        assertNull(c.cached(GUIDE))
        assertNull(c.get(GUIDE))
        assertTrue(settings.keys.none { GUIDE in it }, "nothing of it stays on the phone")
    }

    @Test
    fun aRefusalOfTheFileItselfAlsoRemovesTheCopy() = runTest {
        val c = content()
        c.get(GUIDE)
        // The catalog still names it, with a new version; meanwhile the person left the list.
        hash = "h2"
        c.sync(force = true)
        allowed = emptySet()
        assertNull(c.get(GUIDE))
        assertNull(c.cached(GUIDE))
    }

    @Test
    fun withNoAnswerWhatIsSavedStays() = runTest {
        val c = content()
        c.get(GUIDE)
        for (status in listOf(HttpStatusCode.ServiceUnavailable, HttpStatusCode.Unauthorized, HttpStatusCode.InternalServerError)) {
            gateStatus = status
            c.sync(force = true)
            assertEquals("guide h1", c.get(GUIDE), "$status")
        }
        gateStatus = null
        offline = true
        assertEquals("guide h1", content().get(GUIDE), "the next run, with no network")
    }

    @Test
    fun aNewVersionArrivesByItself() = runTest {
        val c = content()
        c.get(GUIDE)
        hash = "h2"
        val changed = async { c.changes.first() }
        yield()
        c.sync(force = true)
        assertEquals(setOf(GUIDE), changed.await())
        assertEquals("guide h2", c.get(GUIDE))
    }

    @Test
    fun signingOutRemovesItEvenWithNoNetwork() = runTest {
        val c = content()
        c.get(GUIDE)
        offline = true
        session.currentUser.value = null
        c.accountChanged()
        assertNull(c.cached(GUIDE))
        assertNull(content().get(GUIDE))
    }

    @Test
    fun anotherAccountOnTheSamePhoneDoesNotInheritIt() = runTest {
        val c = content()
        c.get(GUIDE)
        session.currentUser.value = user("beto")
        c.accountChanged()
        assertNull(c.cached(GUIDE))
        assertNull(c.get(GUIDE))
        session.currentUser.value = user("ana")
        c.accountChanged()
        assertEquals("guide h1", c.get(GUIDE))
    }

    @Test
    fun ifTheAppClosedBeforeRemovingItTheNextRunDoes() = runTest {
        content().get(GUIDE)
        session.currentUser.value = user("beto")
        val c = content()
        c.sync(force = true)
        assertNull(c.cached(GUIDE))
    }

    @Test
    fun whatHostingStopsPublishingDoesNotStayOnThePhone() = runTest {
        // It was public, and moves behind the gate for a list this person is not on.
        allowed = emptySet()
        hosting = hosting + (GUIDE to "guide in the open")
        val c = content()
        assertEquals("guide in the open", c.get(GUIDE))
        hosting = hosting - GUIDE
        c.sync(force = true)
        assertNull(c.cached(GUIDE))
        assertNull(c.get(GUIDE))
        assertEquals("home", c.get("screens/home.json"))
    }

    @Test
    fun theSessionIsNeverSentInTheClear() = runTest {
        val c = content()
        c.get(GUIDE)
        gateUrl = "http://gate.test"
        c.sync(force = true)
        requests.clear()
        c.sync(force = true)
        assertEquals(listOf("h/manifest.json"), requests, "with no https the session is not sent")
        assertEquals("guide h1", c.get(GUIDE))
    }

    @Test
    fun whatIsNotAnywhereDoesNotAskTheGateEveryTime() = runTest {
        allowed = emptySet()
        val c = content()
        repeat(3) { c.get(GUIDE) }
        assertEquals(1, requests.count { it == "gate/catalog" })
    }

    @Test
    fun signingInWithTheAppOpenBringsItAtOnce() = runTest {
        session.currentUser.value = null
        val c = content()
        assertNull(c.get(GUIDE))
        assertNull(c.granted.value)
        session.currentUser.value = user("ana")
        assertEquals("guide h1", c.get(GUIDE), "the first thing asked waits for the gate, instead of saying there is nothing")
        assertEquals(setOf("guide~team"), c.granted.value)
    }

    @Test
    fun whoAskedBeforeItWasTheirsHearsWhenItArrives() = runTest {
        allowed = emptySet()
        val c = content()
        assertNull(c.get(GUIDE))
        assertEquals(emptySet(), c.granted.value)
        val changed = async { c.changes.first() }
        yield()
        allowed = setOf("ana")
        c.sync(force = true)
        assertEquals(setOf(GUIDE), changed.await())
    }

    @Test
    fun aSplitListBringsOnlyWhatThisPersonMaySee() = runTest {
        hosting = mapOf("data/open.json" to "open", "en/data/open.json" to "open in English")
        val c = content()
        assertEquals(setOf("data/open.json", GUIDE), c.paths("data/").toSet(), "once each, whatever languages it has")
        assertEquals(2, c.pieces("data/", "whole.json")?.size)
        allowed = emptySet()
        c.sync(force = true)
        assertEquals(listOf("data/open.json"), c.paths("data/"))
        assertEquals(emptyList(), c.cachedPaths("other/"))
    }

    @Test
    fun halfAListIsNotAListAndNothingForYouIsNotAFailure() = runTest {
        hosting = mapOf("data/open.json" to "open")
        val c = content()
        c.paths("data/")
        assertEquals("open", c.get("data/open.json"))
        offline = true
        assertNull(c.pieces("data/", "whole.json"), "the guide could not be downloaded: what was known stays")
        assertEquals(listOf("open"), c.cachedPieces("data/", "whole.json"))
        assertEquals(emptyList(), c.pieces("other/", "whole.json"), "the server has neither the pieces nor the list for this person")
    }

    @Test
    fun aPlayerDoesNotWaitForTheManifest() = runTest {
        content().get(GUIDE)
        requests.clear()
        val c = content()
        offline = true
        assertEquals("token-ana", c.source(GUIDE)?.session)
    }

    @Test
    fun aPlayerDownloadsItWithItsSessionAndHostingNeverGetsOne() = runTest {
        val c = content()
        assertEquals(FileSource("https://gate.test/content/guide~team/$GUIDE", "token-ana"), c.source(GUIDE))
        allowed = emptySet()
        c.sync(force = true)
        assertNull(c.source(GUIDE), "it is not looked for in the open")
    }

    @Test
    fun aSessionRestoredLateStillFindsWhatWasSaved() = runTest {
        content().get(GUIDE)
        session.currentUser.value = null
        val c = content()
        offline = true
        session.currentUser.value = user("ana")
        c.accountChanged()
        assertEquals(setOf("guide~team"), c.granted.value)
        assertEquals("guide h1", c.get(GUIDE))
    }

    private companion object {
        const val GUIDE = "data/guide.json"
    }

    @Test
    fun whoeverAdministersSeesWhatTheGateHandsAndNobodyElseDoes() = runTest {
        val c = content()
        assertNull(c.gated())
        session.currentUser.value = user("admin")
        assertEquals(mapOf("guide~team" to GatedContent("hidden"), "course~cooking" to GatedContent(null, "Cooking")), c.gated())
        offline = true
        assertNull(c.gated())
    }
}
