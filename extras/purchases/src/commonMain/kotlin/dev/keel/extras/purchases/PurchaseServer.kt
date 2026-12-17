package dev.keel.extras.purchases

import dev.keel.foundation.common.attempt
import dev.keel.foundation.data.firestore.FirestoreRest
import dev.keel.foundation.data.firestore.asMap
import dev.keel.foundation.data.firestore.bool
import dev.keel.foundation.data.firestore.instant
import dev.keel.foundation.data.firestore.int
import dev.keel.foundation.data.firestore.string
import dev.keel.foundation.data.firestore.sub
import io.ktor.client.HttpClient
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/**
 * What the server knows about the signed-in person's purchases. It is what decides: the app never writes there
 * (backend/firebase/rules/40-purchases.rules).
 */
interface PurchaseServer {
    /** What the server has stored. Null if it could not be read; empty if the person has not bought anything. */
    suspend fun state(userId: String): PurchaseState?

    /**
     * Asks the server to query the provider again (right after paying, without waiting for its notification) and
     * returns what is left. Null if it could not.
     */
    suspend fun sync(userId: String): PurchaseState?
}

/**
 * The base's server: reads `purchases/{uid}` from Firestore and calls the `purchases_sync` function. The document
 * is the same with any provider, so changing provider does not touch this.
 *
 * @param functionsUrl where the functions are, without a trailing slash (e.g.
 * `https://us-central1-my-project.cloudfunctions.net`).
 */
class FirestorePurchaseServer(
    private val rest: FirestoreRest,
    private val client: HttpClient,
    private val functionsUrl: String,
) : PurchaseServer {
    // Whoever has not bought has no document: that is not a failure.
    override suspend fun state(userId: String): PurchaseState? = attempt {
        purchaseStateOf(rest.json("$COLLECTION/$userId", rest.token())["fields"]?.jsonObject ?: JsonObject(emptyMap()))
    }.getOrElse { if (FirestoreRest.statusOf(it) == NOT_FOUND) PurchaseState() else null }

    override suspend fun sync(userId: String): PurchaseState? {
        val token = rest.token() ?: return null
        val ok = attempt {
            client.post("$functionsUrl/$SYNC") {
                bearerAuth(token)
                contentType(ContentType.Application.Json)
                setBody("""{"data":{}}""")
            }.status.isSuccess()
        }.getOrDefault(false)
        return if (ok) state(userId) else null
    }

    companion object {
        const val COLLECTION = "purchases"
        const val SYNC = "purchases_sync"
        private const val NOT_FOUND = 404

        /** Where Firebase publishes the functions of project [projectId] in [region]. */
        fun functionsUrl(projectId: String, region: String = "us-central1"): String = "https://$region-$projectId.cloudfunctions.net"
    }
}

/** The `purchases/{uid}` document (its `fields`, as Firestore gives them over REST) in the app's terms. */
fun purchaseStateOf(fields: JsonObject): PurchaseState {
    val subscriptions = fields.sub("subscriptions").orEmpty().mapNotNull { (planId, value) ->
        val sub = (value as? JsonObject)?.asMap() ?: return@mapNotNull null
        val status = STATUSES[sub.string("status")] ?: return@mapNotNull null
        Subscription(
            planId = planId,
            status = status,
            periodEnd = sub.instant("periodEnd"),
            cancelsAtPeriodEnd = sub.bool("cancelsAtPeriodEnd") ?: false,
            billingIssue = sub.bool("billingIssue") ?: false,
        )
    }
    return PurchaseState(subscriptions, credits = (fields.int("credits") ?: 0).coerceAtLeast(0))
}

// As the server writes them (backend/firebase/functions/purchases.py › STATUSES).
private val STATUSES = mapOf(
    "active" to SubscriptionStatus.Active,
    "trialing" to SubscriptionStatus.Trialing,
    "past_due" to SubscriptionStatus.PastDue,
    "paused" to SubscriptionStatus.Paused,
    "canceled" to SubscriptionStatus.Canceled,
)
