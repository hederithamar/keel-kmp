package dev.keel.extras.purchases

import dev.keel.foundation.data.firestore.FirestoreValue
import dev.keel.foundation.testing.FakeFirestore
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.buildJsonObject

class PurchaseServerTest {
    private val firestore = FakeFirestore()
    private val calls = mutableListOf<Pair<String, String?>>()
    private var status = HttpStatusCode.OK
    private val client = HttpClient(MockEngine { request ->
        calls += request.url.toString() to request.headers[HttpHeaders.Authorization]
        respond("""{"result":{}}""", status)
    })
    private val server = FirestorePurchaseServer(firestore.rest, client, FirestorePurchaseServer.functionsUrl("my-project"))
    private val end = Instant.parse("2027-01-10T00:00:00Z")

    // As the server leaves it: backend/firebase/functions/purchases.py › document().
    private fun saved() = buildJsonObject {
        put("credits", FirestoreValue.int(20))
        put(
            "subscriptions",
            FirestoreValue.map(
                buildJsonObject {
                    put(
                        "pro",
                        FirestoreValue.map(
                            buildJsonObject {
                                put("status", FirestoreValue.str("active"))
                                put("periodEnd", FirestoreValue.time(end))
                                put("accessUntil", FirestoreValue.time(end))
                                put("cancelsAtPeriodEnd", FirestoreValue.bool(true))
                                put("billingIssue", FirestoreValue.bool(false))
                                put("product", FirestoreValue.str("pro_monthly"))
                            },
                        ),
                    )
                    put("odd", FirestoreValue.map(buildJsonObject { put("status", FirestoreValue.str("something-new")) }))
                },
            ),
        )
    }

    @Test
    fun readsWhatTheServerSavedAndSkipsAStatusItDoesNotKnow() = runTest {
        firestore.put("purchases/ana", saved())
        assertEquals(
            PurchaseState(listOf(Subscription("pro", SubscriptionStatus.Active, end, cancelsAtPeriodEnd = true)), credits = 20),
            server.state("ana"),
        )
    }

    @Test
    fun noDocumentMeansNothingBoughtAndNoConnectionMeansUnknown() = runTest {
        assertEquals(PurchaseState(), server.state("ana"))
        firestore.offline = true
        assertNull(server.state("ana"))
    }

    @Test
    fun syncCallsTheFunctionWithTheSessionAndThenReads() = runTest {
        firestore.put("purchases/ana", saved())
        assertEquals(20, server.sync("ana")?.credits)
        assertEquals(listOf<Pair<String, String?>>("https://us-central1-my-project.cloudfunctions.net/purchases_sync" to "Bearer token"), calls)
    }

    @Test
    fun syncThatTheServerRejectsIsUnknownNotEmpty() = runTest {
        firestore.put("purchases/ana", saved())
        status = HttpStatusCode.InternalServerError
        assertNull(server.sync("ana"))
    }
}
