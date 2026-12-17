package dev.keel.foundation.data

import com.russhwolf.settings.MapSettings
import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.data.firestore.FirestoreRest
import dev.keel.foundation.data.repository.FirestoreRolesRepository
import dev.keel.foundation.domain.AccessTokenProvider
import dev.keel.foundation.domain.Permissions
import dev.keel.foundation.domain.RoleHolding
import dev.keel.foundation.domain.RoleKinds
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.domain.can
import dev.keel.foundation.model.BranchRef
import dev.keel.foundation.model.User
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

/** The person's roles come from their `roles` documents and are stored for 12 h on the phone. */
class FirestoreRolesTest {
    private val settings = MapSettings()
    private var clock = 1_800_000_000_000L
    private var queries = 0

    /** What Firestore answers to the `roles` query; null, offline. */
    private var found: String? = "[]"
    private var admin = false
    private val user = MutableStateFlow<User?>(User("ana", "Ana", "ana@keel.dev"))

    private fun repo(scope: TestScope) = FirestoreRolesRepository(
        firestore = FirestoreRest(HttpClient(MockEngine { request ->
            val rows = found ?: throw IllegalStateException("sin red")
            if (request.url.encodedPath.endsWith(":runQuery")) {
                queries++
                respond(rows, HttpStatusCode.OK)
            } else {
                respond("{}", if (admin) HttpStatusCode.OK else HttpStatusCode.NotFound)
            }
        }) { expectSuccess = true }, AppConfig(firebaseApiKey = null, firebaseProjectId = "keel-app"), object : AccessTokenProvider { override suspend fun accessToken() = "token" }),
        session = object : SessionRepository { override val currentUser = user },
        settings = settings,
        now = { clock },
        scope = scope.backgroundScope,
    )

    private fun role(kind: String, state: String = "active", expiresAt: String? = null, vararg place: Pair<String, String>): String {
        val fields = (listOf("uid" to "ana", "kind" to kind, "state" to state) + place).joinToString(",") { (k, v) -> """"$k":{"stringValue":"$v"}""" }
        val expires = expiresAt?.let { ""","expiresAt":{"timestampValue":"$it"}""" }.orEmpty()
        return """{"document":{"name":"x","fields":{$fields$expires}}}"""
    }

    @Test
    fun readsEachActiveRoleWithItsPlace() = runTest {
        found = "[" + listOf(
            role(RoleKinds.OWNER, place = arrayOf("organization" to "acme")),
            role(RoleKinds.STAFF, place = arrayOf("organization" to "acme", "branch" to "centro", "branchName" to "Centro")),
            role(RoleKinds.GROUP_LEAD, place = arrayOf("organization" to "otra", "branch" to "norte", "group" to "g1")),
        ).joinToString(",") + ",{\"readTime\":\"x\"}]"
        val roles = repo(this).roles()
        assertEquals(
            listOf(
                RoleHolding(RoleKinds.OWNER, organization = "acme"),
                RoleHolding(RoleKinds.STAFF, organization = "acme", branch = BranchRef("centro", "Centro", "acme")),
                RoleHolding(RoleKinds.GROUP_LEAD, organization = "otra", branch = BranchRef("norte", "norte", "otra"), group = "g1"),
            ),
            roles.held,
        )
        assertFalse(roles.admin)
        assertTrue(roles.can(Permissions.BRANCH_OPEN, organization = "acme"))
        assertFalse(roles.can(Permissions.BRANCH_OPEN, organization = "otra"))
    }

    @Test
    fun revokedExpiredAndUnknownRolesDoNotCount() = runTest {
        found = "[" + listOf(
            role(RoleKinds.OWNER, state = "revoked", place = arrayOf("organization" to "acme")),
            role(RoleKinds.STAFF, expiresAt = "2020-01-01T00:00:00Z", place = arrayOf("branch" to "centro")),
            role("ya-no-existe", place = arrayOf("organization" to "acme")),
            role(RoleKinds.CLIENT, expiresAt = "2099-01-01T00:00:00Z", place = arrayOf("organization" to "acme")),
        ).joinToString(",") + "]"
        assertEquals(listOf(RoleHolding(RoleKinds.CLIENT, organization = "acme")), repo(this).roles().held)
    }

    @Test
    fun whoRunsTheAppIsAdmin() = runTest {
        admin = true
        val roles = repo(this).roles()
        assertTrue(roles.admin)
        assertTrue(roles.can(Permissions.SECTIONS_MANAGE))
    }

    @Test
    fun keepsThemTwelveHours() = runTest {
        found = "[" + role(RoleKinds.OWNER, place = arrayOf("organization" to "acme")) + "]"
        val repo = repo(this)
        repo.roles()
        clock += 11.hours.inWholeMilliseconds
        found = "[]"
        assertEquals(1, repo.roles().held.size)
        assertEquals(1, queries)
        clock += 2.hours.inWholeMilliseconds
        assertTrue(repo.roles().isEmpty)
        assertEquals(2, queries)
    }

    @Test
    fun withoutNetworkItSaysSoOrKeepsWhatItKnew() = runTest {
        found = null
        val repo = repo(this)
        assertTrue(repo.roles().unreachable)
        found = "[" + role(RoleKinds.OWNER, place = arrayOf("organization" to "acme")) + "]"
        assertEquals(1, repo.roles().held.size)
        // Expired and offline: the last known value holds.
        clock += 13.hours.inWholeMilliseconds
        found = null
        val roles = repo.roles()
        assertFalse(roles.unreachable)
        assertEquals(1, roles.held.size)
    }

    @Test
    fun aDeniedWriteMakesItReadAgainButNotInALoop() = runTest {
        found = "[" + role(RoleKinds.OWNER, place = arrayOf("organization" to "acme")) + "]"
        val repo = repo(this)
        repo.roles()
        found = "[]"
        repo.forget()
        assertTrue(repo.roles().isEmpty)
        assertEquals(2, queries)
        // Another "no permission" right after does not read again.
        repo.forget()
        repo.roles()
        assertEquals(2, queries)
        clock += 2.minutes.inWholeMilliseconds
        repo.forget()
        repo.roles()
        assertEquals(3, queries)
    }

    @Test
    fun withoutSessionThereAreNoRoles() = runTest {
        user.value = null
        assertTrue(repo(this).roles().isEmpty)
        assertEquals(0, queries)
    }
}
