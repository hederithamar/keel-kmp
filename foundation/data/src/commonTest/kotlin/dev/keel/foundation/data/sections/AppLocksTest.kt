package dev.keel.foundation.data.sections

import com.russhwolf.settings.MapSettings
import com.russhwolf.settings.Settings
import dev.keel.foundation.data.cache.CachedResources
import dev.keel.foundation.data.firestore.FirestoreValue.bool
import dev.keel.foundation.data.firestore.FirestoreValue.list
import dev.keel.foundation.data.firestore.FirestoreValue.str
import dev.keel.foundation.domain.SectionLocks
import dev.keel.foundation.testing.FakeFirestore
import dev.keel.foundation.testing.FakeSession
import dev.keel.foundation.testing.answerQueries
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** What is turned off in Firestore: for whom, until when and offline. */
class AppLocksTest {
    private val store = FakeFirestore().apply { answerQueries() }
    private val remote = AppLocksRemote(store.rest, FakeSession())
    private val now = Instant.parse("2026-12-24T18:00:00Z")

    private fun gifts(vararg openTo: String) = store.put("sections/screen~gifts", buildJsonObject {
        put("key", str("screen/gifts")); put("title", str("Gifts")); put("message", str("Soon")); put("hidden", bool(true)); put("openTo", list(openTo.map(::str)))
    })

    private fun viewer(uid: String, vararg lists: String) = store.put("viewers/$uid", buildJsonObject {
        put("uid", str(uid)); put("lists", list(lists.map(::str)))
    })

    private fun sync(locks: SectionLocks = SectionLocks(), settings: Settings = MapSettings()) =
        AppLocksSync(FakeSession(), remote, locks, CachedResources(settings))

    @Test
    fun onlyWhoeverIsOnTheListSeesIt() = runTest {
        gifts("team")
        viewer("luis", "team")
        assertEquals(setOf("screen/gifts"), assertNotNull(remote.load()).forMe(now).keys)
        viewer("ana", "team", "another")
        val inside = assertNotNull(remote.load())
        assertEquals(emptySet(), inside.forMe(now).keys)
        assertEquals(listOf("screen/gifts"), inside.sections.map { it.key })
    }

    /** What the gate keeps closed by default, opened to all: nobody sees it turned off, on a list or not. */
    @Test
    fun openToEveryoneTurnsNothingOff() = runTest {
        gifts("everyone")
        assertEquals(emptySet(), assertNotNull(remote.load()).forMe(now).keys)
    }

    /** Failing to read which lists the person is on opens nothing: the known ones apply, or none. */
    @Test
    fun withoutKnowingTheirListsWhatIsHiddenStaysHidden() = runTest {
        gifts("team")
        store.beforeAnswer = { if (it == "viewers/ana") error("offline") }
        assertTrue(assertNotNull(remote.load()).forMe(now).getValue("screen/gifts").hidden)
        assertEquals(emptySet(), assertNotNull(remote.load(known = listOf("team"))).forMe(now).keys)
    }

    @Test
    fun withNothingForAListItDoesNotAskForTheirLists() = runTest {
        gifts()
        assertEquals(setOf("screen/gifts"), assertNotNull(remote.load()).forMe(now).keys)
        assertFalse(store.calls.any { it.path.startsWith("viewers/") })
    }

    @Test
    fun whatHasEndedNoLongerTurnsAnythingOff() {
        val timed = AppLocks(listOf(SetLock("notices", "Notices", until = now.epochSeconds - 1), SetLock("saved", "Saved", until = now.epochSeconds + 1)))
        assertEquals(setOf("saved"), timed.forMe(now).keys)
    }

    /** What is read after saving starts after: a slow read that left earlier does not leave the old state on screen. */
    @Test
    fun afterSavingItDoesNotSettleForAnEarlierRead() = runTest {
        val sync = sync()
        val slow = CompletableDeferred<Unit>()
        val left = CompletableDeferred<Unit>()
        store.beforeAnswer = { left.complete(Unit); slow.await() }
        sync.start()
        withContext(Dispatchers.Default) { withTimeout(5_000) { left.await() } }
        gifts()
        val after = launch(start = CoroutineStart.UNDISPATCHED) { sync.refresh() }
        slow.complete(Unit)
        after.join()
        assertEquals(listOf("screen/gifts"), sync.state.value.sections.map { it.key })
    }

    /** Opening the app offline, the last thing known applies: what is hidden does not peek out. */
    @Test
    fun offlineItStaysAsItWas() = runTest {
        val settings = MapSettings()
        suspend fun open(): SectionLocks {
            val locks = SectionLocks()
            sync(locks, settings).start()
            // `locks` and not `fromApp`, which changes a moment before: what is hidden is read from it.
            withContext(Dispatchers.Default) { withTimeout(5_000) { locks.locks.first { it.isNotEmpty() } } }
            return locks
        }
        gifts("team")
        assertTrue(open().isHidden("screen/gifts"))
        store.offline = true
        assertTrue(open().isHidden("screen/gifts"))
    }
}
