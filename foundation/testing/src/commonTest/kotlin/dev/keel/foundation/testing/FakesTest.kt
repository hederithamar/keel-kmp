package dev.keel.foundation.testing

import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.JsonObject
import dev.keel.foundation.model.BranchRef
import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.domain.FeatureFlag
import dev.keel.foundation.domain.RoleHolding
import dev.keel.foundation.domain.RoleKinds
import dev.keel.foundation.domain.Roles
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.buildJsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours

/** The fakes are tested too: if they lie, the tests that use them are worthless. */
class FakesTest {
    @Test
    fun theFakeAuthLetsInOnlyWithItsPasswordAndRemembersWhatWasAsked() = runTest {
        val auth = FakeAuth()
        assertIs<Outcome.Success<*>>(auth.login("ana@keel.test", FakeAuth.PASSWORD))
        assertEquals(AppError.InvalidCredentials, (auth.login("ana@keel.test", "other") as Outcome.Failure).error)
        auth.logout()
        assertEquals(listOf("login", "login", "logout"), auth.calls)
    }

    @Test
    fun aForcedErrorHappensOnce() = runTest {
        val auth = FakeAuth().apply { failWith = AppError.Network }
        assertEquals(AppError.Network, (auth.login("ana@keel.test", FakeAuth.PASSWORD) as Outcome.Failure).error)
        assertIs<Outcome.Success<*>>(auth.login("ana@keel.test", FakeAuth.PASSWORD))
    }

    @Test
    fun theFakeRolesAnswerWhatTheTestSetAndCountEachRefresh() = runTest {
        val roles = FakeRoles()
        assertTrue(roles.roles().held.isEmpty())
        roles.roles = Roles(held = listOf(RoleHolding(RoleKinds.OWNER, organization = "acme")))
        assertEquals("acme", roles.refresh().held.single().organization)
        assertEquals(1, roles.refreshed)
    }

    @Test
    fun theFakeBranchKeepsWhatIsChosenUnlessItFails() = runTest {
        val branch = BranchRef("centro", "Centro", "acme")
        val mine = FakeMyBranch().apply { fails = true }
        assertIs<Outcome.Failure>(mine.select(branch))
        assertEquals(null, mine.current())
        mine.fails = false
        assertIs<Outcome.Success<*>>(mine.select(branch))
        assertEquals(branch, mine.current())
    }

    @Test
    fun aCollectionIsReadPageByPage() = runTest {
        val firestore = FakeFirestore()
        listOf("a", "b", "c").forEach { firestore.put("branches/$it", JsonObject(emptyMap())) }
        val first = firestore.rest.json("branches?pageSize=2", "token")
        assertEquals(2, first.getValue("documents").jsonArray.size)
        val token = first.getValue("nextPageToken").jsonPrimitive.content
        val last = firestore.rest.json("branches?pageSize=2&pageToken=$token", "token")
        assertEquals(1, last.getValue("documents").jsonArray.size)
        assertFalse("nextPageToken" in last)
    }

    @Test
    fun aFlagIsWorthItsDefaultUntilTheTestChangesIt() {
        val flag = FeatureFlag("new", "What's new", default = false)
        val flags = FakeFeatureFlags(listOf(flag))
        assertFalse(flags.isOn(flag))
        flags.override(flag, true)
        assertTrue(flags.isOn(flag))
        flags.override(flag, null)
        assertFalse(flags.isOn(flag))
    }

    @Test
    fun anAnswerCanBeHeldWhileSomethingChanges() = runTest {
        val firestore = FakeFirestore()
        firestore.put("notes/1", buildJsonObject { })
        val arrives = CompletableDeferred<Unit>()
        val asked = CompletableDeferred<String>()
        firestore.beforeAnswer = { path -> asked.complete(path); arrives.await() }
        val reading = async { firestore.rest.json("notes/1", "token") }
        assertEquals("notes/1", asked.await())
        assertFalse(reading.isCompleted)
        arrives.complete(Unit)
        reading.await()
    }

    @Test
    fun theClockOnlyMovesWhenTheTestSaysSo() {
        val clock = TestClock()
        val start = clock.now()
        assertEquals(start, clock.now())
        clock.advance(2.hours)
        assertEquals(2.hours, clock.now() - start)
    }
}
