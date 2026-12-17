package dev.keel.foundation.moderation

import dev.keel.foundation.data.firestore.FirestoreRest
import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.common.Texts
import dev.keel.foundation.domain.AccessTokenProvider
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.domain.UserProfileRepository
import dev.keel.foundation.model.BranchRef
import dev.keel.foundation.model.ContentKind
import dev.keel.foundation.model.User
import dev.keel.foundation.model.UserProfile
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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest

/** Sending a report, grouping the pending ones and removing what was reported, as the rules require. */
class ReportsTest {
    private val sent = mutableListOf<String>()
    private var commitStatus = HttpStatusCode.OK
    private val docs = mutableMapOf<String, String>()
    private var rows = "[]"

    private val client = HttpClient(MockEngine { request ->
        val path = request.url.encodedPath.substringAfter("/documents", "")
        val type = headersOf(HttpHeaders.ContentType, "application/json")
        when {
            request.method == HttpMethod.Post && path.endsWith(":runQuery") -> respond(rows, HttpStatusCode.OK, type)
            request.method == HttpMethod.Post -> {
                sent += (request.body as TextContent).text
                respond("{}", commitStatus, type)
            }
            else -> docs[path.removePrefix("/")]?.let { respond("""{"fields":$it}""", HttpStatusCode.OK, type) } ?: respond("{}", HttpStatusCode.NotFound, type)
        }
    }) {
        expectSuccess = true
        install(ContentNegotiation) { json() }
    }

    private val config = AppConfig(firebaseApiKey = "k", firebaseProjectId = "p")
    private val tokens = object : AccessTokenProvider { override suspend fun accessToken() = "t" }
    private val session = object : SessionRepository { override val currentUser = MutableStateFlow<User?>(User("ana", "Ana", "ana@keel.dev")) }
    private val profiles = object : UserProfileRepository {
        override val profile: Flow<UserProfile?> = MutableStateFlow(null)
        override fun current(): UserProfile? = null
        override suspend fun load(user: User) = Outcome.Success(UserProfile(user.id, user.name, user.email))
        override suspend fun setBranch(branch: BranchRef?) = Outcome.Success(Unit)
    }
    private val remote = ReportsRemote(FirestoreRest(client, config, tokens), tokens, session, profiles, TrashRemote(FirestoreRest(client, config, tokens), tokens, session, profiles))

    private fun report(path: String, at: String, kind: String = ContentKind.NOTICE, id: String = "x", author: String = "beto") =
        ContentReport(id, kind, path, "Title", "Downtown", author, ReportReason.Spam, null, Instant.parse(at))

    @Test
    fun theReportCarriesOneIdPerPersonAndContent() = runTest {
        remote.report(ReportTarget.notice("a1", "Notice", "Downtown", "beto"), ReportReason.False, "  that is not true  ")
        val body = sent.single()
        assertTrue("reports/ana_notices_a1" in body)
        assertTrue("\"reason\":{\"stringValue\":\"false\"}" in body)
        assertTrue("\"note\":{\"stringValue\":\"that is not true\"}" in body)
        assertTrue("createdAt" in body)
    }

    @Test
    fun alreadyReportedCountsAsSentAndWithoutPermissionItWarns() = runTest {
        val target = ReportTarget("post", "posts/p1", "Promotion", "Ana", "beto")
        commitStatus = HttpStatusCode.Conflict
        remote.report(target, ReportReason.Other, "")
        commitStatus = HttpStatusCode.Forbidden
        assertFailsWith<ReportException> { remote.report(target, ReportReason.Other, "") }
    }

    @Test
    fun pendingReportsAreGroupedByContentOldestFirst() {
        val items = groupReports(
            listOf(
                report("notices/b", "2026-12-02T10:00:00Z"),
                report("notices/a", "2026-12-02T12:00:00Z", author = ""),
                report("notices/a", "2026-12-01T09:00:00Z"),
            ),
        )
        assertEquals(listOf("notices/a", "notices/b"), items.map { it.path })
        assertEquals(2, items[0].reports.size)
        assertEquals("beto", items[0].authorUid)
        assertTrue(items[0].late(Instant.parse("2026-12-02T09:00:01Z")))
        assertFalse(items[1].late(Instant.parse("2026-12-02T20:00:00Z")))
    }

    @Test
    fun removingSendsTheNoticeToTheTrashAndClosesAllItsReports() = runTest {
        docs["notices/a"] = """{"title":{"stringValue":"Hello"}}"""
        remote.remove(ReportedItem("notices/a", listOf(report("notices/a", "2026-12-01T09:00:00Z", id = "r1"), report("notices/a", "2026-12-01T10:00:00Z", id = "r2"))))
        val body = sent.single()
        assertTrue("\"delete\":\"projects/p/databases/(default)/documents/notices/a\"" in body)
        // Its exact copy goes to the trash in the same commit (the rules require this).
        assertTrue("trash/notices~a" in body && "\"data\":{\"mapValue\":{\"fields\":{\"title\":{\"stringValue\":\"Hello\"}}}}" in body)
        assertTrue("reports/r1" in body && "reports/r2" in body)
        assertTrue("\"status\":{\"stringValue\":\"removed\"}" in body)
        assertTrue("\"resolvedByName\":{\"stringValue\":\"Ana\"}" in body)
    }

    @Test
    fun ifItWasAlreadyGoneItOnlyClosesTheReport() = runTest {
        val item = ReportedItem("notices/a", listOf(report("notices/a", "2026-12-01T09:00:00Z", id = "r1")))
        assertNull(remote.content(item))
        remote.remove(item)
        assertFalse("\"delete\"" in sent.single())
    }

    @Test
    fun theContentIsReadFromItsCommonFields() = runTest {
        val item = ReportedItem("notices/a", listOf(report("notices/a", "2026-12-01T09:00:00Z", id = "r1")))
        docs["notices/a"] = """{"title":{"stringValue":"Hello"},"text":{"stringValue":"We open on Monday"},"place":{"stringValue":"North"},
            "publisher":{"mapValue":{"fields":{"name":{"stringValue":"Ana · Downtown"}}}},
            "action":{"mapValue":{"fields":{"label":{"stringValue":"See more"},"target":{"stringValue":"https://y"}}}}}"""
        val content = remote.content(item)!!
        assertEquals("Hello", content.title)
        assertEquals("Ana · Downtown", content.author)
        assertEquals(listOf("We open on Monday", Texts.Moderation.Content.place("North"), Texts.Moderation.Content.button("See more")), content.lines)
        assertEquals(listOf("https://y"), content.links)
    }

    @Test
    fun thePendingReportsAreReadFromFirestore() = runTest {
        rows = """[{"document":{"name":"projects/p/databases/(default)/documents/reports/r1","fields":{"kind":{"stringValue":"notice"},
            "targetPath":{"stringValue":"notices/a"},"title":{"stringValue":"Hello"},"author":{"stringValue":"Downtown"},
            "authorUid":{"stringValue":"beto"},"reason":{"stringValue":"offensive"},"createdAt":{"timestampValue":"2026-12-01T09:00:00Z"}}}},{"readTime":"x"}]"""
        val item = remote.pending().single()
        assertEquals(ReportReason.Offensive, item.first.reason)
        assertEquals("notices/a", item.path)
    }
}
