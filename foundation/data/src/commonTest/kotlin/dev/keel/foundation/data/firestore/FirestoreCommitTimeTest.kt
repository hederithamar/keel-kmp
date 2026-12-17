package dev.keel.foundation.data.firestore

import dev.keel.foundation.testing.FakeFirestore
import io.ktor.client.plugins.ClientRequestException
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Instant

/** [FirestoreRest.commitTime]: writes like `commit` and reports the server time at which it landed. */
class FirestoreCommitTimeTest {
    private val store = FakeFirestore()

    private fun write(path: String) = buildJsonObject {
        putJsonObject("update") {
            put("name", store.rest.names + path)
            putJsonObject("fields") { put("n", FirestoreValue.int(1)) }
        }
    }

    @Test
    fun reportsTheServerTimeItWasStoredAt() = runTest {
        store.now = Instant.parse("2026-12-15T17:30:00.250Z")

        val at = store.rest.commitTime(listOf(write("turnos/K7MP4Q"), write("relevos/K7MP4Q")), "token")

        assertEquals(store.now, at)
        // Both writes arrive together.
        assertEquals(listOf("turnos/K7MP4Q", "relevos/K7MP4Q"), store.commits.single().map { it.path })
    }

    @Test
    fun aRejectionFailsLikeCommitAndStoresNothing() = runTest {
        store.denyWrites = HttpStatusCode.Conflict

        val e = assertFailsWith<ClientRequestException> { store.rest.commitTime(listOf(write("turnos/K7MP4Q")), "token") }

        assertEquals(409, FirestoreRest.statusOf(e))
        assertTrue(store.documents.isEmpty())
    }
}
