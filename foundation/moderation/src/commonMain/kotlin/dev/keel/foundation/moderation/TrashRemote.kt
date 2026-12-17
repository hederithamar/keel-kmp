package dev.keel.foundation.moderation

import dev.keel.foundation.common.Texts
import dev.keel.foundation.domain.signingName
import dev.keel.foundation.domain.UNNAMED
import dev.keel.foundation.data.firestore.timestamp
import dev.keel.foundation.data.firestore.sub
import dev.keel.foundation.data.firestore.FirestoreValue.map
import dev.keel.foundation.data.firestore.string
import dev.keel.foundation.data.firestore.FirestoreValue.str
import dev.keel.foundation.data.firestore.FirestoreRest
import dev.keel.foundation.common.attempt
import dev.keel.foundation.domain.AccessTokenProvider
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.domain.UserProfileRepository
import dev.keel.foundation.model.ContentKind
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
import kotlin.time.Instant
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/** Something someone removed that is waiting in the trash. [path]: where it was (`notices/{id}`). */
data class TrashItem(
    val path: String,
    val kind: String,
    val title: String,
    val where: String,
    val removedAt: Instant,
    val removedByName: String,
)

class TrashException(message: String) : Exception(message)

/**
 * The trash (`trash/{path with ~}`). Removing something published does not delete it: its exact copy goes to the trash
 * in the same commit that removes it (the rules require this), with who and when. Only an admin sees it, restores from
 * it or deletes from it permanently.
 */
@Inject
@SingleIn(AppScope::class)
class TrashRemote(
    private val firestore: FirestoreRest,
    private val tokens: AccessTokenProvider,
    private val session: SessionRepository,
    private val profiles: UserProfileRepository,
) {
    private val base = firestore.base
    private val names = firestore.names

    private data class Auth(val url: String, val names: String, val uid: String, val token: String)

    private suspend fun auth() = Auth(
        base ?: throw TrashException(Texts.Moderation.Errors.noServer),
        names ?: throw TrashException(Texts.Moderation.Errors.noServer),
        session.currentUser.value?.id ?: throw TrashException(Texts.Common.signIn),
        tokens.accessToken() ?: throw TrashException(Texts.Common.signIn),
    )

    /**
     * Removes [path] by sending it to the trash. [title] and [where] are used to recognize it there. If it no longer
     * exists, it does nothing. If it changed between reading and removing it (someone else edited it), it tries once
     * more with the new version.
     */
    suspend fun remove(path: String, title: String, where: String) {
        val a = auth()
        repeat(2) { attempt ->
            val doc = read(a, path) ?: return
            try {
                commit(a, writes(a.names, path, doc, title, where, a.uid, myName()))
                return
            } catch (e: ClientRequestException) {
                if (e.response.status != HttpStatusCode.Forbidden || attempt == 1) {
                    throw TrashException(if (e.response.status == HttpStatusCode.Forbidden) Texts.Moderation.Trash.noPermission else Texts.Moderation.Trash.removeFailed(e.response.status.value))
                }
            }
        }
    }

    /** The writes that send it to the trash, to combine with others in one commit (when handling a report). */
    internal suspend fun writesFor(path: String, title: String, where: String): List<JsonObject>? {
        val a = auth()
        val doc = read(a, path) ?: return null
        return writes(a.names, path, doc, title, where, a.uid, myName())
    }

    // ---------- The admin ----------

    /** What is in the trash, most recent first. */
    suspend fun items(): List<TrashItem> {
        val a = auth()
        val query = buildJsonObject {
            putJsonObject("structuredQuery") {
                putJsonArray("from") { add(buildJsonObject { put("collectionId", "trash") }) }
                putJsonArray("orderBy") {
                    add(buildJsonObject { putJsonObject("field") { put("fieldPath", "removedAt") }; put("direction", "DESCENDING") })
                }
                // Only what is displayed: the copy can be heavy.
                putJsonObject("select") {
                    putJsonArray("fields") {
                        listOf("path", "kind", "title", "where", "removedAt", "removedByName").forEach { f -> add(buildJsonObject { put("fieldPath", f) }) }
                    }
                }
                put("limit", 300)
            }
        }
        val rows = try {
            firestore.runQuery(query, a.token).body<JsonArray>()
        } catch (e: ClientRequestException) {
            throw TrashException(if (e.response.status == HttpStatusCode.Forbidden) Texts.Moderation.Trash.adminOnly else Texts.Moderation.Trash.openFailed)
        }
        return rows.mapNotNull { it.jsonObject["document"]?.jsonObject?.get("fields")?.jsonObject?.let(::itemOf) }
    }

    /** Puts it back where it was. If there is already another one there (a new one with the same id), it cannot be done. */
    suspend fun restore(item: TrashItem) {
        val a = auth()
        val tid = trashId(item.path)
        val copy = read(a, "trash/$tid")?.get("fields")?.jsonObject ?: throw TrashException(Texts.Moderation.Trash.gone)
        val data = copy.sub("data") ?: JsonObject(emptyMap())
        val writes = listOf(
            buildJsonObject {
                putJsonObject("update") { put("name", a.names + item.path); put("fields", data) }
                putJsonObject("currentDocument") { put("exists", false) }
            },
            buildJsonObject { put("delete", a.names + "trash/" + tid) },
        )
        try {
            commit(a, writes)
        } catch (e: ClientRequestException) {
            throw TrashException(
                when (e.response.status) {
                    HttpStatusCode.Conflict -> Texts.Moderation.Trash.taken
                    HttpStatusCode.Forbidden -> Texts.Moderation.Trash.restoreAdminOnly
                    else -> Texts.Moderation.Trash.restoreFailed(e.response.status.value)
                },
            )
        }
    }

    /** Deletes it permanently. */
    suspend fun purge(item: TrashItem) {
        val a = auth()
        try {
            commit(a, listOf(buildJsonObject { put("delete", a.names + "trash/" + trashId(item.path)) }))
        } catch (e: ClientRequestException) {
            throw TrashException(Texts.Moderation.Trash.purgeFailed(e.response.status.value))
        }
    }

    private suspend fun read(a: Auth, path: String): JsonObject? = try {
        firestore.get("$path", a.token).body<JsonObject>()
    } catch (e: ClientRequestException) {
        if (e.response.status == HttpStatusCode.NotFound) null else throw TrashException(Texts.Moderation.Trash.readFailed(e.response.status.value))
    }

    private suspend fun commit(a: Auth, writes: List<JsonObject>) {
        firestore.commit(writes, a.token)
    }

    private fun myName(): String =
        signingName(profiles.current()?.name, session.currentUser.value?.name, max = 80) ?: UNNAMED

    companion object {
        /** The id in the trash: the path with `~` instead of `/` (the rules require this). */
        fun trashId(path: String) = path.replace('/', '~')

        /** The kind of what was at [path]: a notice, or the name of its collection ("posts/x" → "posts"). */
        fun kindOf(path: String) = if (path.startsWith("notices/")) ContentKind.NOTICE else path.substringBefore('/')

        /**
         * The copy in the trash and the deletion of [doc] (the document as read, with `fields`). The rules require the
         * copy to equal the original: if someone changed it in between, the commit fails and it is read again.
         */
        internal fun writes(names: String, path: String, doc: JsonObject, title: String, where: String, uid: String, name: String): List<JsonObject> {
            val fields = doc["fields"]?.jsonObject ?: JsonObject(emptyMap())
            return listOf(
                buildJsonObject {
                    putJsonObject("update") {
                        put("name", names + "trash/" + trashId(path))
                        putJsonObject("fields") {
                            put("path", str(path))
                            put("kind", str(kindOf(path)))
                            put("title", str(title.take(120)))
                            put("where", str(where.take(120)))
                            put("data", map(fields))
                            put("removedBy", str(uid))
                            put("removedByName", str(name.take(80)))
                        }
                    }
                    putJsonArray("updateTransforms") {
                        add(buildJsonObject { put("fieldPath", "removedAt"); put("setToServerValue", "REQUEST_TIME") })
                    }
                },
                buildJsonObject { put("delete", names + path) },
            )
        }

        internal fun itemOf(f: JsonObject): TrashItem? = TrashItem(
            path = f.string("path") ?: return null,
            kind = f.string("kind") ?: return null,
            title = f.string("title").orEmpty(),
            where = f.string("where").orEmpty(),
            removedAt = f.timestamp("removedAt")
                ?.let { attempt { Instant.parse(it) }.getOrNull() } ?: return null,
            removedByName = f.string("removedByName").orEmpty(),
        )

    }
}
