package dev.keel.foundation.data.firestore

import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.common.attempt
import dev.keel.foundation.domain.AccessTokenProvider
import dev.keel.foundation.domain.PermissionSignals
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.putJsonArray
import kotlin.time.Instant

/**
 * Firestore over REST: the only place with its address, the session header and the shape of each call. Each `Remote` builds its queries and documents and
 * decides what to do about a failure; here it only travels. The body goes as JSON text, so it does not depend on the client
 * having content negotiation installed.
 *
 * Calls fail like Ktor does (`ClientRequestException` with `expectSuccess`), so each `Remote` keeps
 * translating the error into its own message. A **write** rejected with 403 notifies [PermissionSignals] (the app refreshes
 * the stored roles); reads do not, because a 403 on a read is often an answer
 * ("you are not an admin", "you have no invitation"): whoever reads and does want to notify calls `PermissionSignals.denied()`.
 */
@Inject
@SingleIn(AppScope::class)
class FirestoreRest(
    private val client: HttpClient,
    config: AppConfig,
    private val tokens: AccessTokenProvider,
) {
    private val projectId = config.firebaseProjectId

    /** The root of the documents; null without `keel.firebase.projectId` (the app runs without a server). */
    val base: String? = projectId?.let { "https://firestore.googleapis.com/v1/projects/$it/databases/(default)/documents" }

    /** The prefix of a document's `name` inside a `commit` ("projects/…/documents/"). */
    val names: String? = projectId?.let { "projects/$it/databases/(default)/documents/" }

    val available: Boolean get() = base != null

    /** The session token (null without a session). */
    suspend fun token(): String? = tokens.accessToken()

    /** Reads `documents/{path}` ([path] may carry `?pageSize=…`). */
    suspend fun get(path: String, token: String?): HttpResponse =
        client.get("${root()}/$path") { token?.let { bearerAuth(it) } }

    /**
     * `documents/{path}` already read as JSON (with `?pageSize=…`, the collection's page), without touching Ktor from the
     * `Remote`. Fails like [get]; to know with which status, [statusOf].
     */
    suspend fun json(path: String, token: String?): JsonObject = Json.parseToJsonElement(get(path, token).bodyAsText()).jsonObject

    /** Runs a query ([body] carries `structuredQuery`); [parent] is the document that owns the collection ("users/x"). */
    suspend fun runQuery(body: JsonObject, token: String?, parent: String = ""): HttpResponse =
        client.post(root() + (if (parent.isEmpty()) "" else "/$parent") + ":runQuery") {
            token?.let { bearerAuth(it) }
            contentType(ContentType.Application.Json)
            setBody(body.toString())
        }

    /** The documents a query returns, without touching Ktor from the `Remote` (rows without a document are skipped). */
    suspend fun documents(body: JsonObject, token: String?, parent: String = ""): List<JsonObject> =
        Json.parseToJsonElement(runQuery(body, token, parent).bodyAsText()).jsonArray.mapNotNull { it.jsonObject["document"]?.jsonObject }

    /** Writes [writes] together and returns the HTTP status it was rejected with (null if saved): the `Remote` translates it into its message. */
    suspend fun tryCommit(writes: List<JsonObject>, token: String?, signalDenied: Boolean = true): Int? = try {
        commit(writes, token, signalDenied)
        null
    } catch (e: ClientRequestException) {
        e.response.status.value
    }

    /** Writes [writes] together (all or none). */
    suspend fun commit(writes: List<JsonObject>, token: String?, signalDenied: Boolean = true): HttpResponse =
        commitBody(buildJsonObject { putJsonArray("writes") { writes.forEach { add(it) } } }, token, signalDenied)

    /**
     * Writes [writes] together, like [commit], and returns the server time at which they landed (`commitTime`). Useful for
     * measuring how far the phone's clock differs from Firebase's (e.g. so everyone starts something at once).
     * Fails like [commit]; null if the response carries no time.
     */
    suspend fun commitTime(writes: List<JsonObject>, token: String?, signalDenied: Boolean = true): Instant? {
        val body = commit(writes, token, signalDenied).bodyAsText()
        val raw = attempt { Json.parseToJsonElement(body).jsonObject["commitTime"]?.jsonPrimitive?.contentOrNull }.getOrNull()
        return raw?.let { attempt { Instant.parse(it) }.getOrNull() }
    }

    /** The same, with the body already built (`{ "writes": [...] }`). */
    suspend fun commitBody(body: JsonObject, token: String?, signalDenied: Boolean = true): HttpResponse = writing(signalDenied) {
        client.post("${root()}:commit") {
            token?.let { bearerAuth(it) }
            contentType(ContentType.Application.Json)
            setBody(body.toString())
        }
    }

    /** Changes fields of `documents/{path}` ([path] carries its `?updateMask.fieldPaths=…`). */
    suspend fun patch(path: String, body: JsonObject, token: String?, signalDenied: Boolean = true): HttpResponse = writing(signalDenied) {
        client.patch("${root()}/$path") {
            token?.let { bearerAuth(it) }
            contentType(ContentType.Application.Json)
            setBody(body.toString())
        }
    }

    suspend fun delete(path: String, token: String?, signalDenied: Boolean = true): HttpResponse = writing(signalDenied) {
        client.delete("${root()}/$path") { token?.let { bearerAuth(it) } }
    }

    /** Deletes `documents/{path}` and returns the HTTP status it was rejected with (null if deleted), like [tryCommit]. */
    suspend fun tryDelete(path: String, token: String?): Int? = try {
        delete(path, token)
        null
    } catch (e: ClientRequestException) {
        e.response.status.value
    }

    private fun root(): String = base ?: error("No server: keel.firebase.projectId is missing")

    companion object {
        /**
         * The HTTP status Firestore rejected a call with ([e] is the failure it threw), or null if it was not a rejection
         * (no network, cancelled…): so the `Remote` translates the error into its message without knowing Ktor's types.
         */
        fun statusOf(e: Throwable): Int? = (e as? ClientRequestException)?.response?.status?.value
    }

    /** Reports the 403 of a write, whether or not the client throws (it depends on `expectSuccess`). */
    private inline fun writing(signalDenied: Boolean, block: () -> HttpResponse): HttpResponse = try {
        block().also { if (signalDenied && it.status == HttpStatusCode.Forbidden) PermissionSignals.denied() }
    } catch (e: ClientRequestException) {
        if (signalDenied && e.response.status == HttpStatusCode.Forbidden) PermissionSignals.denied()
        throw e
    }
}
