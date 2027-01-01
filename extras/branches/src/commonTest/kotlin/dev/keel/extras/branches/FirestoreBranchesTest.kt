package dev.keel.extras.branches

import com.russhwolf.settings.MapSettings
import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.data.cache.CachedResources
import dev.keel.foundation.data.firestore.FirestoreRest
import dev.keel.foundation.data.firestore.FirestoreValue
import dev.keel.foundation.model.BranchRef
import dev.keel.foundation.testing.FakeFirestore
import dev.keel.foundation.testing.FakeSession
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

class FirestoreBranchesTest {
    private val server = FakeFirestore()
    private val settings = MapSettings()

    private fun app() = FirestoreBranches(server.rest, FakeSession(), CachedResources(settings))

    private fun put(path: String, vararg fields: Pair<String, String>, active: Boolean? = null) = server.put(
        path,
        JsonObject(fields.associate { (k, v) -> k to FirestoreValue.str(v) } + listOfNotNull(active?.let { "active" to FirestoreValue.bool(it) })),
    )

    private fun fill() {
        put("organizations/acme", "name" to "Acme")
        put("organizations/zeta", "name" to "Zeta")
        put("branches/b1", "name" to "Peñón", "organization" to "acme", "place" to "Springfield")
        put("branches/b2", "name" to "Centro", "organization" to "acme")
        put("branches/b3", "name" to "Alone", "organization" to "")
        put("branches/b4", "name" to "Closed", "organization" to "zeta", active = false)
    }

    @Test
    fun readsTheActiveBranchesInOrderWithTheirOrganizations() = runTest {
        fill()
        val directory = app().load()!!
        assertEquals(listOf("Alone", "Centro", "Peñón"), directory.branches.map { it.name })
        assertEquals(listOf("acme"), directory.organizations.map { it.id }, "one with no active branches does not filter anything")
        assertEquals("Acme", directory.organizations.first { it.id == "acme" }.name)
        assertEquals(BranchRef("b3", "Alone", null), directory.branches.first().ref, "an empty organization is none: the profile rules do not take it")
    }

    @Test
    fun searchesByNamePlaceOrOrganizationWithoutMindingAccents() = runTest {
        fill()
        val search = SearchedBranches(app())
        assertEquals(listOf("b1"), search.search("PENON", null).map { it.id })
        assertEquals(listOf("b1"), search.search("springfield acme", null).map { it.id })
        assertEquals(listOf("b2", "b1"), search.search("", "acme").map { it.id })
        assertEquals(listOf("b3"), search.search("", null, limit = 1).map { it.id }, "one without an organization is found too")
        assertEquals(listOf("acme"), search.organizations())
    }

    @Test
    fun whatWasReadStaysOnThePhone() = runTest {
        fill()
        app().load()
        val reads = server.calls.size
        server.offline = true
        assertEquals(3, app().load()?.branches?.size, "opening the app again, offline")
        assertEquals(reads, server.calls.size, "within its time it is not asked for again")
    }

    @Test
    fun anEmptyDirectoryIsAskedForAgain() = runTest {
        val app = app()
        assertEquals(0, app.load()?.branches?.size)
        fill()
        assertEquals(3, app.load()?.branches?.size, "the first branch shows right away")
    }

    @Test
    fun aDirectoryOfSeveralPagesIsReadWhole() = runTest {
        val session = FakeSession()
        val engine = MockEngine { request ->
            val collection = request.url.encodedPath.substringAfterLast('/')
            val token = request.url.parameters["pageToken"]
            val body = when {
                collection != "branches" -> "{}"
                token == null -> """{"documents":[${document("b1")}],"nextPageToken":"a+b/c=="}"""
                token == "a+b/c==" -> """{"documents":[${document("b2")}]}"""
                else -> error("the page token arrived changed: $token")
            }
            respond(body)
        }
        val rest = FirestoreRest(HttpClient(engine) { expectSuccess = true }, AppConfig(firebaseApiKey = null, firebaseProjectId = "keel-test"), session)
        val directory = FirestoreBranches(rest, session, CachedResources(settings)).load()
        assertEquals(listOf("b1", "b2"), directory?.branches?.map { it.id })
    }

    private fun document(id: String) = JsonObject(
        mapOf("name" to JsonPrimitive("x/branches/$id"), "fields" to JsonObject(mapOf("name" to FirestoreValue.str(id)))),
    )

    @Test
    fun offlineWithNothingKeptItIsNotEmptyButUnknown() = runTest {
        server.offline = true
        val app = app()
        assertNull(app.load())
        assertNull(app.known())
    }
}
