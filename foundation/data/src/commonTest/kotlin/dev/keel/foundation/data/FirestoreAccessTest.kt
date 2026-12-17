package dev.keel.foundation.data

import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.data.firestore.FirestoreRest
import dev.keel.foundation.data.repository.FirestoreAccessRepository
import dev.keel.foundation.domain.AccessStatus
import dev.keel.foundation.domain.AccessTokenProvider
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.model.User
import com.russhwolf.settings.MapSettings
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest

/** Remembered beta access is valid for 24 h; after that it is checked in the background without making sign-in wait. */
class FirestoreAccessTest {
    private val settings = MapSettings()
    private var clock = 1_000_000_000_000L
    private var requests = 0

    /** What Firestore answers: true, exists; false, 404; null, offline. */
    private var tester: Boolean? = true

    /** Firestore answers 403 to everything (App Check or badly published rules). */
    private var forbidden = false

    private fun repo(scope: kotlinx.coroutines.CoroutineScope) = FirestoreAccessRepository(
        firestore = FirestoreRest(HttpClient(MockEngine {
            requests++
            if (forbidden) return@MockEngine respond("{}", HttpStatusCode.Forbidden)
            when (tester) {
                null -> throw IllegalStateException("sin red")
                true -> respond("{}", HttpStatusCode.OK)
                false -> respond("{}", HttpStatusCode.NotFound)
            }
        }) { expectSuccess = true }, AppConfig(firebaseApiKey = null, firebaseProjectId = "keel-app"), object : AccessTokenProvider { override suspend fun accessToken() = "token" }),
        tokens = object : AccessTokenProvider { override suspend fun accessToken() = "token" },
        session = object : SessionRepository { override val currentUser = MutableStateFlow<User?>(User("ana", "Ana", "ana@keel.dev")) },
        settings = settings,
        now = { clock },
        scope = scope,
    )

    private fun granted(hoursAgo: Int?) {
        settings.putBoolean(FirestoreAccessRepository.KEY + "ana", true)
        hoursAgo?.let { settings.putLong(FirestoreAccessRepository.KEY_AT + "ana", clock - it.hours.inWholeMilliseconds) }
    }

    @Test
    fun withinADayItEntersWithoutAsking() = runTest {
        granted(hoursAgo = 23)
        val repo = repo(this)
        assertEquals(AccessStatus.Granted, repo.status())
        repo.awaitRecheck()
        assertEquals(0, requests)
    }

    @Test
    fun afterADayItEntersAndChecksBehind() = runTest {
        granted(hoursAgo = 25)
        tester = false
        val repo = repo(this)
        // Gets in without waiting for the check.
        assertEquals(AccessStatus.Granted, repo.status())
        repo.awaitRecheck()
        assertTrue(requests > 0)
        // No longer has access: the next startup asks for a code.
        assertFalse(settings.getBoolean(FirestoreAccessRepository.KEY + "ana", false))
        assertEquals(AccessStatus.NeedsCode, repo.status())
    }

    @Test
    fun aConfirmedAccessCountsAnotherDay() = runTest {
        granted(hoursAgo = 30)
        val repo = repo(this)
        assertEquals(AccessStatus.Granted, repo.status())
        repo.awaitRecheck()
        assertEquals(clock, settings.getLongOrNull(FirestoreAccessRepository.KEY_AT + "ana"))
        val before = requests
        assertEquals(AccessStatus.Granted, repo.status())
        repo.awaitRecheck()
        assertEquals(before, requests)
    }

    @Test
    fun withoutNetworkItKeepsEntering() = runTest {
        granted(hoursAgo = 48)
        tester = null
        val repo = repo(this)
        assertEquals(AccessStatus.Granted, repo.status())
        repo.awaitRecheck()
        assertEquals(AccessStatus.Granted, repo.status())
        repo.awaitRecheck()
    }

    @Test
    fun anAccessSavedBeforeTheWindowIsCheckedOnce() = runTest {
        granted(hoursAgo = null)
        val repo = repo(this)
        assertEquals(AccessStatus.Granted, repo.status())
        repo.awaitRecheck()
        assertEquals(clock, settings.getLongOrNull(FirestoreAccessRepository.KEY_AT + "ana"))
    }

    @Test
    fun aForbiddenAnswerDoesNotTakeTheAccessAway() = runTest {
        granted(hoursAgo = 25)
        forbidden = true
        val repo = repo(this)
        assertEquals(AccessStatus.Granted, repo.status())
        repo.awaitRecheck()
        // A 403 is not "does not exist": access stays and it is retried.
        assertTrue(settings.getBoolean(FirestoreAccessRepository.KEY + "ana", false))
        assertEquals(AccessStatus.Granted, repo.status())
        repo.awaitRecheck()
    }
}
