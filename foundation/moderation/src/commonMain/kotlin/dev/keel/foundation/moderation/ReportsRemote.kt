package dev.keel.foundation.moderation

import dev.keel.foundation.common.Texts
import dev.keel.foundation.domain.signingName
import dev.keel.foundation.domain.UNNAMED
import dev.keel.foundation.data.firestore.sub
import dev.keel.foundation.data.firestore.string
import dev.keel.foundation.data.firestore.instant
import dev.keel.foundation.data.firestore.FirestoreValue.str
import dev.keel.foundation.data.firestore.FirestoreValue.serverTime
import dev.keel.foundation.data.firestore.FirestoreRest
import dev.keel.foundation.domain.AccessTokenProvider
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.domain.UserProfileRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * The reports in Firestore (`reports/{uid}_{path}`). Anyone signed in can report; only an admin reads and resolves
 * them. Removing the content and marking its reports happens in a single commit.
 */
@Inject
@SingleIn(AppScope::class)
class ReportsRemote(
    private val firestore: FirestoreRest,
    private val tokens: AccessTokenProvider,
    private val session: SessionRepository,
    private val profiles: UserProfileRepository,
    private val trash: TrashRemote,
) {
    private val base = firestore.base
    private val names = firestore.names

    private data class Auth(val url: String, val uid: String, val token: String)

    private suspend fun auth() = Auth(
        base ?: throw ReportException(Texts.Moderation.Errors.noServer),
        session.currentUser.value?.id ?: throw ReportException(Texts.Moderation.Errors.signInToReport),
        tokens.accessToken() ?: throw ReportException(Texts.Moderation.Errors.signInToReport),
    )

    /** Sends the report. If that person had already reported it, it counts as sent. */
    suspend fun report(target: ReportTarget, reason: ReportReason, note: String) {
        val a = auth()
        val fields = buildJsonObject {
            put("kind", str(target.kind))
            put("targetPath", str(target.path))
            put("title", str(target.title.take(200)))
            put("author", str(target.author.take(160)))
            put("authorUid", str(target.authorUid))
            put("reason", str(reason.id))
            note.trim().take(NOTE_MAX).ifBlank { null }?.let { put("note", str(it)) }
            put("reporterUid", str(a.uid))
            put("status", str(PENDING))
        }
        val write = buildJsonObject {
            putJsonObject("update") { put("name", names + "reports/" + reportId(a.uid, target.path)); put("fields", fields) }
            putJsonObject("currentDocument") { put("exists", false) }
            putJsonArray("updateTransforms") { add(serverTime("createdAt")) }
        }
        try {
            commit(a, listOf(write))
        } catch (e: ClientRequestException) {
            when (e.response.status) {
                HttpStatusCode.Conflict -> Unit
                HttpStatusCode.Forbidden -> throw ReportException(Texts.Moderation.Errors.alreadyRemoved)
                else -> throw ReportException(Texts.Moderation.Errors.reportFailed)
            }
        }
    }

    // ---------- Whoever handles them (admin) ----------

    /** The pending reports, per content. */
    suspend fun pending(): List<ReportedItem> {
        val a = auth()
        val query = buildJsonObject {
            putJsonObject("structuredQuery") {
                putJsonArray("from") { add(buildJsonObject { put("collectionId", "reports") }) }
                putJsonObject("where") {
                    putJsonObject("fieldFilter") {
                        putJsonObject("field") { put("fieldPath", "status") }
                        put("op", "EQUAL")
                        put("value", str(PENDING))
                    }
                }
                put("limit", 300)
            }
        }
        val rows = firestore.runQuery(query, a.token).body<JsonArray>()
        return groupReports(rows.mapNotNull { it.jsonObject["document"]?.jsonObject?.let(::reportOf) })
    }

    /** The content as it is now; null if it is no longer visible (it was removed, expired or its author withdrew it). */
    suspend fun content(item: ReportedItem): ReportedContent? {
        val a = auth()
        return contentOf(read(a, item.path) ?: return null)
    }

    /**
     * Removes it for everyone and closes its reports. It is not deleted: it goes to the trash (an admin can restore
     * it). If it was already gone, it only closes the reports.
     */
    suspend fun remove(item: ReportedItem) {
        val a = auth()
        val writes = trash.writesFor(item.path, item.first.title, Texts.Moderation.Content.removedOnReport).orEmpty()
        resolve(a, item, REMOVED, writes)
    }

    /** There is nothing to remove: its reports are closed. */
    suspend fun dismiss(item: ReportedItem) = resolve(auth(), item, DISMISSED, emptyList())

    private suspend fun resolve(a: Auth, item: ReportedItem, status: String, writes: List<JsonObject>) {
        val closing = item.reports.map { r ->
            patch("reports/${r.id}", mapOf("status" to str(status), "resolvedBy" to str(a.uid), "resolvedByName" to str(myName())), listOf("resolvedAt"))
        }
        try {
            commit(a, writes + closing)
        } catch (e: ClientRequestException) {
            throw ReportException(if (e.response.status == HttpStatusCode.Forbidden) Texts.Moderation.Errors.alreadyHandled else Texts.Moderation.Errors.saveFailed)
        }
    }

    private suspend fun read(a: Auth, path: String): JsonObject? = try {
        firestore.get("$path", a.token).body<JsonObject>()["fields"]?.jsonObject
    } catch (e: ClientRequestException) {
        if (e.response.status == HttpStatusCode.NotFound) null else throw e
    }

    private suspend fun commit(a: Auth, writes: List<JsonObject>) {
        firestore.commit(writes, a.token)
    }

    private fun patch(path: String, fields: Map<String, JsonObject>, stamps: List<String>) = buildJsonObject {
        putJsonObject("update") { put("name", names + path); put("fields", JsonObject(fields)) }
        putJsonObject("updateMask") { putJsonArray("fieldPaths") { fields.keys.forEach { add(it) } } }
        putJsonObject("currentDocument") { put("exists", true) }
        putJsonArray("updateTransforms") { stamps.forEach { add(serverTime(it)) } }
    }

    private fun myName(): String = signingName(profiles.current()?.name, session.currentUser.value?.name) ?: UNNAMED

    companion object {
        const val NOTE_MAX = 500
        private const val PENDING = "pending"
        private const val REMOVED = "removed"
        private const val DISMISSED = "dismissed"

        /** One per person and content: the id the rules require. */
        fun reportId(uid: String, path: String) = uid + "_" + path.replace('/', '_')


        internal fun reportOf(doc: JsonObject): ContentReport? {
            val f = doc["fields"]?.jsonObject ?: return null
            return ContentReport(
                id = doc["name"]?.jsonPrimitive?.contentOrNull?.substringAfterLast('/') ?: return null,
                kind = f.string("kind") ?: return null,
                path = f.string("targetPath") ?: return null,
                title = f.string("title").orEmpty(),
                author = f.string("author").orEmpty(),
                authorUid = f.string("authorUid").orEmpty(),
                reason = ReportReason.of(f.string("reason")),
                note = f.string("note")?.ifBlank { null },
                createdAt = f.instant("createdAt") ?: return null,
            )
        }

        /**
         * The [fields] of a document as readable text: the same thing people see, without opening their screen. It
         * reads the common fields of what is published (`title`, `text`, `place`, who signs it in `publisher.name` or
         * `authorName`, and the button in `action`); whatever a project type stores differently does not show up here.
         */
        internal fun contentOf(fields: JsonObject): ReportedContent = ReportedContent(
            title = fields.string("title").orEmpty(),
            author = fields.sub("publisher")?.string("name") ?: fields.string("authorName").orEmpty(),
            lines = listOfNotNull(
                fields.string("subtitle")?.ifBlank { null },
                fields.string("text")?.ifBlank { null },
                fields.string("place")?.ifBlank { null }?.let { Texts.Moderation.Content.place(it) },
                fields.sub("action")?.string("label")?.let { Texts.Moderation.Content.button(it) },
            ),
            links = listOfNotNull(fields.sub("action")?.string("target")?.takeIf { it.startsWith("http") }),
        )
    }
}
