package dev.keel.foundation.activity

import dev.keel.foundation.data.firestore.FirestoreRest
import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.common.AppTime
import dev.keel.foundation.common.CivilDate
import dev.keel.foundation.domain.AccessTokenProvider
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.model.User
import com.russhwolf.settings.MapSettings
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/** The journal's copy in the account: what is pulled, what is uploaded, and that merging two phones does not overcount. */
@OptIn(ExperimentalCoroutinesApi::class)
class ActivitySyncTest {
    private val dispatcher = StandardTestDispatcher()
    private val scope = TestScope(dispatcher)
    private val settings = MapSettings()
    private val user = MutableStateFlow<User?>(null)
    private val session = object : SessionRepository {
        override val currentUser = user
    }
    private val clock = object : Clock {
        // December 6, 2026, 18:00 in the app's zone.
        override fun now() = Instant.fromEpochSeconds(AppTime.startOfDay(CivilDate.epochDay(2026, 12, 6)) + 18 * 3_600L)
    }
    private val tokens = object : AccessTokenProvider {
        override suspend fun accessToken(): String? = "t"
    }

    /** The account, on the server side: month → data. */
    private val account = mutableMapOf<String, String>()
    private val calls = mutableListOf<String>()
    private var online = true

    private val client = HttpClient(MockEngine.create {
        // Responses arrive on the test's own clock (advanceUntilIdle waits for them).
        dispatcher = this@ActivitySyncTest.dispatcher
        addHandler { request ->
        val path = request.url.encodedPath.substringAfter("/documents")
        calls += "${request.method.value} $path"
        if (!online) return@addHandler respond("", HttpStatusCode.ServiceUnavailable)
        when {
            request.method == HttpMethod.Post -> {
                val write = Json.parseToJsonElement(request.body.toByteArray().decodeToString()).jsonObject
                    .getValue("writes").jsonArray.single().jsonObject.getValue("update").jsonObject
                val month = write.getValue("name").jsonPrimitive.content.substringAfterLast('/')
                account[month] = write.getValue("fields").jsonObject.getValue("data").jsonObject.getValue("stringValue").jsonPrimitive.content
                respond("{}")
            }
            path == "/users/ana/activity" -> respond(buildJsonObject {
                putJsonArray("documents") { account.forEach { (month, data) -> add(doc(month, data)) } }
            }.toString())
            else -> account[path.substringAfterLast('/')]?.let { respond(doc(path.substringAfterLast('/'), it).toString()) }
                ?: respond("{}", HttpStatusCode.NotFound)
        }
        }
    }) {
        // Like the app's client (foundation:network): a non-2xx response throws.
        expectSuccess = true
    }

    private fun doc(month: String, data: String) = buildJsonObject {
        put("name", "projects/p/databases/(default)/documents/users/ana/activity/$month")
        putJsonObject("fields") { putJsonObject("data") { put("stringValue", data) } }
    }

    private val journal = LocalActivityJournal(settings, session, clock)
    private val article = ActivityItem("article", "123")
    private val config = AppConfig(firebaseApiKey = null, firebaseProjectId = "p", layoutsBaseUrl = null)

    private fun sync() = ActivitySync(journal, FirestoreRest(client, config, tokens), tokens, session, clock)

    private fun today() = journal.month("2026-12")["2026-12-06"].orEmpty()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun signingInOnANewPhonePullsAllItsMonths() = scope.runTest {
        account["2026-11"] = """{"v":1,"days":{"2026-11-20":{"article|7":[2,90]}}}"""
        account["2026-12"] = """{"v":1,"days":{"2026-12-06":{"article|123":[1,40]}}}"""
        sync()
        user.value = User("ana", "Ana", "ana@x.test")
        advanceUntilIdle()
        assertEquals(ActivityTally(1, 40), today()[article])
        assertEquals(ActivityTally(2, 90), journal.month("2026-11")["2026-11-20"]?.get(ActivityItem("article", "7")))
        // Nothing to upload: the account already had everything.
        assertTrue(calls.none { it.startsWith("POST") })
    }

    @Test
    fun goingToTheBackgroundUploadsWhatChangedAndDoesNotUploadItAgainWithoutChanges() = scope.runTest {
        user.value = User("ana", "Ana", "ana@x.test")
        val sync = sync()
        advanceUntilIdle()
        journal.record(article, 30, counts = true)
        sync.push()
        advanceUntilIdle()
        assertEquals("""{"v":1,"days":{"2026-12-06":{"article|123":[1,30]}}}""", account["2026-12"])
        calls.clear()
        sync.push()
        advanceUntilIdle()
        assertTrue(calls.isEmpty())
    }

    @Test
    fun twoPhonesMergeWithTheLargerValueAndPullingTwiceDoesNotDuplicate() = scope.runTest {
        user.value = User("ana", "Ana", "ana@x.test")
        val sync = sync()
        advanceUntilIdle()
        // The other phone uploaded 2 opens of this article and another one; here it was opened once, for longer.
        account["2026-12"] = """{"v":1,"days":{"2026-12-06":{"article|123":[2,50],"article|9":[1,25]}}}"""
        journal.record(article, 80, counts = true)
        repeat(2) {
            sync.push()
            advanceUntilIdle()
            journal.record(ActivityItem(ActivityRules.SCREEN, "home"), 5, counts = true)
        }
        assertEquals(ActivityTally(2, 80), today()[article])
        assertEquals(ActivityTally(1, 25), today()[ActivityItem("article", "9")])
        assertTrue(""""article|123":[2,80]""" in account.getValue("2026-12"))
    }

    @Test
    fun withoutANetworkItStaysPendingAndUploadsOnNextSignIn() = scope.runTest {
        user.value = User("ana", "Ana", "ana@x.test")
        val sync = sync()
        advanceUntilIdle()
        online = false
        journal.record(article, 30, counts = true)
        sync.push()
        advanceUntilIdle()
        assertTrue(account.isEmpty())
        assertEquals(setOf("2026-12"), journal.dirty("ana"))
        online = true
        // The app opens again.
        sync().also { advanceUntilIdle() }
        assertTrue(""""article|123":[1,30]""" in account.getValue("2026-12"))
        assertTrue(journal.dirty("ana").isEmpty())
    }

    @Test
    fun beforeTheSummaryItPullsAnotherPhonesDataFromPastMonths() = scope.runTest {
        user.value = User("ana", "Ana", "ana@x.test")
        val sync = sync()
        advanceUntilIdle()
        // After signing in here, the other phone uploaded something from November.
        account["2026-11"] = """{"v":1,"days":{"2026-11-20":{"article|7":[2,90]}}}"""
        sync.refresh()
        assertEquals(ActivityTally(2, 90), journal.month("2026-11")["2026-11-20"]?.get(ActivityItem("article", "7")))
        assertTrue(calls.none { it.startsWith("POST") })
    }

    @Test
    fun whatWasRecordedBeforeTheFirstSignInIsAlsoUploaded() = scope.runTest {
        // With the previous version (phone only) there was already a journal; the account is empty.
        user.value = User("ana", "Ana", "ana@x.test")
        journal.record(article, 30, counts = true)
        sync()
        advanceUntilIdle()
        assertTrue(""""article|123":[1,30]""" in account.getValue("2026-12"))
    }
}
