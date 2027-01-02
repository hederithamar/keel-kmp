package dev.keel.foundation.testing

import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.data.firestore.FirestoreRest
import dev.keel.foundation.data.firestore.FirestoreValue
import dev.keel.foundation.data.firestore.int
import dev.keel.foundation.data.firestore.sub
import dev.keel.foundation.domain.AccessTokenProvider
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlin.time.Instant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * A fake Firestore to test what a `Remote` stores, without a network. It is a real [FirestoreRest] on top of a
 * fake server: what the code writes ends up in [writes] and in [documents], and what it reads comes from [documents].
 *
 * ```
 * val store = FakeFirestore()
 * store.put("invites/ABC", buildJsonObject { put("kind", FirestoreValue.str("staff")) })
 * remote.redeem(invite)
 * assertEquals("ana", store.fields("invites/ABC")?.string("usedBy"))
 * ```
 *
 * It behaves like Firestore in what the app's code can tell apart: "only if it does not exist" on one that exists gives 409,
 * "only if it exists" on one that does not, 404 (and then nothing from the group is stored); a mask changes only those fields
 * (also inside a map: ``shifts.`suc-1` ``) and removes those that are not sent; what the server sets ends up as [now], and what it adds (`increment`), added.
 * It does not apply Firestore's rules (that is tested on the emulator): to test a rejection, set [denyWrites].
 */
class FakeFirestore(projectId: String = "keel-test", token: String? = "token") {
    /** A write that arrived: `update` (create or change) or `delete`, with its document and what it carries. */
    data class Write(
        val path: String,
        val delete: Boolean,
        /** The fields it writes (empty on a deletion). */
        val fields: JsonObject,
        /** The fields it touches; null = replaces the whole document. */
        val mask: List<String>?,
        /** Requires that the document not exist (`true`), that it exist (`false`) or nothing (null). */
        val mustBeNew: Boolean?,
        /** The fields the server sets (the time, a counter). */
        val transforms: List<String>,
        /** Of those, the ones that add instead of setting the time: field → how much. */
        val increments: Map<String, Int> = emptyMap(),
    )

    /** A call as it went out: method and path from `documents/` (with its query). */
    data class Call(val method: HttpMethod, val path: String, val body: JsonObject?)

    /** The stored documents: path ("invites/ABC") to their fields in Firestore format. */
    val documents = mutableMapOf<String, JsonObject>()

    /** Everything that was written, in order. */
    val writes = mutableListOf<Write>()

    /** Each group of writes that arrived together (all or none). */
    val commits = mutableListOf<List<Write>>()
    val calls = mutableListOf<Call>()

    /** With this, every write is rejected with that status (403 = no permission) and nothing is stored. */
    var denyWrites: HttpStatusCode? = null

    /** The server time: the one that ends up in the fields it sets (`createdAt`, `startedAt`…). */
    var now: Instant = Instant.parse("2026-12-07T18:00:00Z")

    /** With this, every call fails as if offline. */
    var offline = false

    /**
     * What a query answers ([parent] is the owning document; empty for a group one): paths from [documents]. Nothing unless
     * the test says; [answerQueries] answers them from what is stored.
     */
    var query: (parent: String, body: JsonObject) -> List<String> = { _, _ -> emptyList() }

    /**
     * Runs after an answer is ready and before it arrives (the path, without its query): waiting here holds the answer, to
     * test what happens if something changes meanwhile.
     */
    var beforeAnswer: suspend (path: String) -> Unit = {}

    // The code may ask for several things at once; what is stored here is not made for that.
    private val oneAtATime = Mutex()

    val rest = FirestoreRest(
        HttpClient(
            MockEngine { request -> answer(this, request) },
        ) {
            expectSuccess = true
            install(ContentNegotiation) { json() }
        },
        AppConfig(firebaseApiKey = null, firebaseProjectId = projectId),
        object : AccessTokenProvider { override suspend fun accessToken() = token },
    )

    // The address and the name prefix are provided by the real client: they are not repeated here.
    private val root: String get() = rest.base.orEmpty()
    private val names: String get() = rest.names.orEmpty()

    /** What this fake server answers to [request]: for a test whose engine also serves other hosts (the whole app). */
    suspend fun answer(scope: MockRequestHandleScope, request: HttpRequestData): HttpResponseData {
        val answer = oneAtATime.withLock { scope.handle(request) }
        beforeAnswer(request.url.toString().removePrefix(root).removePrefix("/").substringBefore('?'))
        return answer
    }

    /** Stores a document, as if it were already on the server. */
    fun put(path: String, fields: JsonObject) {
        documents[path] = fields
    }

    /** A document's fields; null if it does not exist. */
    fun fields(path: String): JsonObject? = documents[path]

    /** The last write on [path]; null if nobody touched it. */
    fun written(path: String): Write? = writes.lastOrNull { it.path == path }

    private fun MockRequestHandleScope.handle(request: HttpRequestData): HttpResponseData {
        if (offline) throw kotlinx.io.IOException("No connection (FakeFirestore.offline)")
        val url = request.url.toString().substringBefore("?mask.").removePrefix(root)
        val body = (request.body as? TextContent)?.text?.let { Json.parseToJsonElement(it) as? JsonObject }
        calls += Call(request.method, url.removePrefix("/"), body)
        val path = url.removePrefix("/").substringBefore('?')
        return when {
            url.endsWith(":commit") -> writing { commit(body?.get("writes")?.jsonArray ?: JsonArray(emptyList())) }
            url.endsWith(":runQuery") -> json(runQuery(url.removeSuffix(":runQuery").removePrefix("/"), body ?: JsonObject(emptyMap())))
            request.method == HttpMethod.Patch -> writing {
                val mask = request.url.parameters.getAll("updateMask.fieldPaths")
                apply(listOf(Write(path, false, body?.get("fields") as? JsonObject ?: JsonObject(emptyMap()), mask, null, emptyList())))
            }
            request.method == HttpMethod.Delete -> writing { apply(listOf(Write(path, true, JsonObject(emptyMap()), null, null, emptyList()))) }
            else -> read(path, request.url.parameters["pageSize"]?.toIntOrNull(), request.url.parameters["pageToken"])
        }
    }

    private fun MockRequestHandleScope.writing(block: () -> HttpStatusCode?): HttpResponseData {
        denyWrites?.let { return respond("{}", it) }
        block()?.let { return respond("{}", it) }
        return json(buildJsonObject { put("commitTime", now.toString()) })
    }

    private fun commit(raw: JsonArray): HttpStatusCode? {
        val parsed = raw.map { it.jsonObject }.map { w ->
            val update = w["update"] as? JsonObject
            val name = (update?.get("name") ?: w["delete"])?.jsonPrimitive?.content.orEmpty()
            Write(
                path = name.removePrefix(names),
                delete = update == null,
                fields = update?.get("fields") as? JsonObject ?: JsonObject(emptyMap()),
                mask = (w["updateMask"] as? JsonObject)?.get("fieldPaths")?.jsonArray?.map { it.jsonPrimitive.content },
                mustBeNew = (w["currentDocument"] as? JsonObject)?.get("exists")?.jsonPrimitive?.content?.let { it == "false" },
                transforms = transforms(w).map { it.first },
                increments = transforms(w).mapNotNull { (field, by) -> by?.let { field to it } }.toMap(),
            )
        }
        return apply(parsed)
    }

    /** What the server sets in a write: field and, if it adds, how much (null = the time). */
    private fun transforms(write: JsonObject): List<Pair<String, Int?>> = (write["updateTransforms"] as? JsonArray).orEmpty().mapNotNull { t ->
        val o = t as? JsonObject ?: return@mapNotNull null
        val field = o["fieldPath"]?.jsonPrimitive?.content ?: return@mapNotNull null
        field to (o["increment"] as? JsonObject)?.let { by -> buildJsonObject { put("by", by) }.int("by") }
    }

    /** Stores the whole group or nothing: null if it was stored; otherwise, the status with which Firestore rejects it. */
    private fun apply(group: List<Write>): HttpStatusCode? {
        group.forEach { w ->
            if (w.mustBeNew == true && w.path in documents) return HttpStatusCode.Conflict
            if (w.mustBeNew == false && w.path !in documents) return HttpStatusCode.NotFound
        }
        commits += group
        writes += group
        group.forEach { w ->
            if (w.delete) {
                documents.remove(w.path)
                return@forEach
            }
            var doc = if (w.mask == null) w.fields else w.mask.fold(documents[w.path] ?: JsonObject(emptyMap())) { d, path ->
                val keys = segments(path)
                put(d, keys, valueAt(w.fields, keys))
            }
            val stamp = FirestoreValue.time(now)
            w.transforms.forEach { field ->
                val by = w.increments[field]
                // Adding to a field that does not exist starts at zero, as in Firestore.
                val value = if (by == null) stamp else FirestoreValue.int((valueAt(doc, segments(field))?.let { now -> buildJsonObject { put("now", now) }.int("now") } ?: 0) + by)
                doc = put(doc, segments(field), value)
            }
            documents[w.path] = doc
        }
        return null
    }

    /** "shifts.`suc-1`.startedAt" → [shifts, suc-1, startedAt]. */
    private fun segments(path: String): List<String> = Regex("`([^`]*)`|([^.`]+)").findAll(path).map { it.groupValues[1].ifEmpty { it.groupValues[2] } }.toList()

    private fun child(fields: JsonObject, key: String): JsonObject? = fields.sub(key)

    private fun valueAt(fields: JsonObject, keys: List<String>): JsonObject? =
        if (keys.size == 1) fields[keys[0]] as? JsonObject else child(fields, keys[0])?.let { valueAt(it, keys.drop(1)) }

    /** [fields] with [value] at [keys] (inside their maps); null removes it. */
    private fun put(fields: JsonObject, keys: List<String>, value: JsonObject?): JsonObject {
        val key = keys[0]
        if (keys.size == 1) return JsonObject(if (value == null) fields - key else fields + (key to value))
        val inner = put(child(fields, key) ?: JsonObject(emptyMap()), keys.drop(1), value)
        return JsonObject(fields + (key to FirestoreValue.map(inner)))
    }

    private fun MockRequestHandleScope.read(path: String, pageSize: Int?, pageToken: String?): HttpResponseData {
        documents[path]?.let { return json(document(path)) }
        // A collection: its direct documents.
        val children = documents.keys.filter { it.startsWith("$path/") && '/' !in it.removePrefix("$path/") }
        if (children.isEmpty() && path.count { it == '/' } % 2 == 1) return respond("{}", HttpStatusCode.NotFound)
        // Page by page if asked that way: the token is the last document given.
        val left = children.sorted().filter { pageToken == null || it > pageToken }
        val page = if (pageSize == null) left else left.take(pageSize)
        return json(buildJsonObject {
            put("documents", buildJsonArray { page.forEach { add(document(it)) } })
            if (page.size < left.size) put("nextPageToken", page.last())
        })
    }

    private fun runQuery(parent: String, body: JsonObject): JsonArray =
        buildJsonArray { query(parent, body).filter { it in documents }.forEach { add(buildJsonObject { put("document", document(it)) }) } }

    private fun document(path: String) = buildJsonObject {
        put("name", names + path)
        put("fields", documents.getValue(path))
    }

    private fun MockRequestHandleScope.json(body: kotlinx.serialization.json.JsonElement) =
        respond(body.toString(), HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
}
