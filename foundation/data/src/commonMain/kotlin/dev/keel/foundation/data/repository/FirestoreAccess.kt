package dev.keel.foundation.data.repository

import dev.keel.foundation.model.User
import dev.keel.foundation.data.firestore.plainFields
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.Json
import dev.keel.foundation.common.Texts
import dev.keel.foundation.data.firestore.FirestoreValue.increment
import dev.keel.foundation.data.firestore.timestamp
import dev.keel.foundation.data.firestore.bool
import dev.keel.foundation.data.firestore.FirestoreValue.str
import dev.keel.foundation.data.firestore.string
import dev.keel.foundation.data.firestore.FirestoreRest
import dev.keel.foundation.common.attempt
import io.ktor.client.statement.bodyAsText
import dev.keel.foundation.data.remote.IdTokenClaims
import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.domain.AccessRepository
import dev.keel.foundation.domain.AccessStatus
import dev.keel.foundation.domain.AccessTokenProvider
import dev.keel.foundation.domain.AccountRepository
import dev.keel.foundation.domain.AuthRepository
import dev.keel.foundation.domain.SessionRepository
import com.russhwolf.settings.Settings
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.concurrent.Volatile
import kotlin.time.Duration.Companion.hours
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * Closed beta on Firestore: whoever has `betaTesters/{uid}` (created when redeeming a "beta" code) or is whoever
 * operates the app (`admins/{uid}`) gets in.
 *
 * Granted access is remembered on the phone ([KEY]) and is valid for [CHECK_EVERY] (24 h) without asking again. After that, the
 * person **gets in anyway** and it is checked in the background ([scope]): if they no longer have access, it is forgotten and the next startup asks for a
 * code; if the network fails, it stays valid until the next check.
 */
internal class FirestoreAccessRepository(
    private val firestore: FirestoreRest,
    private val tokens: AccessTokenProvider,
    private val session: SessionRepository,
    private val settings: Settings,
    private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) : AccessRepository {
    private val names = requireNotNull(firestore.names) { "Sin servidor" }

    /** One background check at a time. */
    @Volatile private var checking: Job? = null

    override suspend fun status(): AccessStatus {
        val uid = session.currentUser.value?.id ?: return AccessStatus.NeedsCode
        if (settings.getBoolean(KEY + uid, false)) {
            // Those stored before expiry was introduced carry no date: they are checked the first time.
            val at = settings.getLongOrNull(KEY_AT + uid)
            if (at == null || now() - at >= CHECK_EVERY.inWholeMilliseconds) recheck(uid)
            return AccessStatus.Granted
        }
        return try {
            when (check(uid)) {
                true -> AccessStatus.Granted
                false -> AccessStatus.NeedsCode
                null -> AccessStatus.Unknown
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AccessStatus.Unknown
        }
    }

    /** Checks access without making anyone wait: whatever it says is respected at the next [status]. */
    private fun recheck(uid: String) {
        if (checking?.isActive == true) return
        checking = scope.launch {
            try {
                check(uid, strict = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Offline: what was stored stays valid; it is retried at the next startup.
            }
        }
    }

    /** Waits for the background check, if there is one (for tests). */
    internal suspend fun awaitRecheck() {
        checking?.join()
    }

    /** Asks Firestore and stores the answer: true with access, false without it, null without a token. Offline, it throws. */
    private suspend fun check(uid: String, strict: Boolean = false): Boolean? {
        val token = tokens.accessToken() ?: return null
        // In the background ([strict]) access is only removed if Firestore says the document does not exist (404). A 403 on
        // betaTesters (the person can read their own) is something else: App Check or badly published rules; removing
        // access for that would lock out people who do have it. It is treated as "offline" and retried.
        val granted = exists("betaTesters/$uid", token, forbiddenMeansNo = !strict) || exists("admins/$uid", token)
        if (granted) remember(uid) else forget(uid)
        return granted
    }

    private fun remember(uid: String) {
        settings.putBoolean(KEY + uid, true)
        settings.putLong(KEY_AT + uid, now())
    }

    private fun forget(uid: String) {
        settings.remove(KEY + uid)
        settings.remove(KEY_AT + uid)
    }

    override suspend fun redeem(code: String): Outcome<Unit> {
        val uid = session.currentUser.value?.id ?: return failure(Texts.Common.Errors.signInFirst)
        val clean = code.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }
        if (clean.length < 8) return failure(Texts.Codes.length(8))
        return try {
            val token = tokens.accessToken() ?: return failure(Texts.Common.Errors.signInFirst)
            val invite: JsonObject = try {
                firestore.get("invites/$clean", token).body()
            } catch (e: ClientRequestException) {
                if (e.response.status == HttpStatusCode.NotFound) return failure(Texts.Codes.notFound)
                throw e
            }
            val f = invite["fields"]?.jsonObject ?: JsonObject(emptyMap())
            fun string(k: String) = f.string(k)
            val expires = f.timestamp("expiresAt")?.let { Instant.parse(it) }
            when {
                string("kind") != "beta" -> return failure(Texts.Codes.notForAccess)
                string("usedBy") != null -> return failure(Texts.Codes.used)
                expires != null && expires < Clock.System.now() -> return failure(Texts.Codes.expired)
            }
            val writes = listOf(
                buildJsonObject {
                    putJsonObject("update") {
                        put("name", names + "betaTesters/$uid")
                        putJsonObject("fields") {
                            put("uid", str(uid))
                            put("invite", str(clean))
                        }
                    }
                    putJsonObject("currentDocument") { put("exists", false) }
                    putJsonArray("updateTransforms") { add(serverTime("createdAt")) }
                },
                buildJsonObject {
                    putJsonObject("update") {
                        put("name", names + "invites/$clean")
                        putJsonObject("fields") { put("usedBy", str(uid)) }
                    }
                    putJsonObject("updateMask") { putJsonArray("fieldPaths") { add(JsonPrimitive("usedBy")) } }
                    putJsonArray("updateTransforms") { add(serverTime("usedAt")) }
                },
            )
            firestore.commit(writes, token, signalDenied = false)
            remember(uid)
            Outcome.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: ClientRequestException) {
            failure(Texts.Codes.failedStatus(e.response.status.value))
        } catch (e: Exception) {
            Outcome.Failure(AppError.Network)
        }
    }

    private suspend fun exists(path: String, token: String, forbiddenMeansNo: Boolean = true): Boolean = try {
        firestore.get("$path", token)
        true
    } catch (e: ClientRequestException) {
        val no = e.response.status == HttpStatusCode.NotFound || (forbiddenMeansNo && e.response.status == HttpStatusCode.Forbidden)
        if (no) false else throw e
    }

    private fun failure(message: String) = Outcome.Failure(AppError.Unknown(IllegalStateException(message)))

    companion object {
        const val KEY = "access.beta."
        const val KEY_AT = "access.beta.at."

        /** How long remembered access is valid before it is checked again (in the background). */
        val CHECK_EVERY = 24.hours
    }
}

/**
 * Deletes everything about the person: their Saved items and activity log (all pages), their reactions, their
 * roles (the catalog's, at any scope) and the ones they requested, their beta access, what they reported and their profile
 * in Firestore; then the Firebase Auth account (`accounts:delete`) and finally what is stored on the phone.
 * What was published for others (notices of their branch) stays: it belongs to the branch.
 *
 * Firebase only deletes the account if the person signed in recently (about 5 minutes): before deleting anything, the token's
 * `auth_time` is checked and, if it is old, it fails with [AppError.RecentLoginRequired] so they confirm who they are
 * (`AuthRepository.reauthenticate`) and repeat. If Firebase still rejects it (`CREDENTIAL_TOO_OLD_LOGIN_AGAIN`), it is
 * the same error; repeating is safe: deleting what no longer exists does not fail.
 */
internal class FirestoreAccountRepository(
    private val client: HttpClient,
    private val firestore: FirestoreRest,
    private val apiKey: String,
    private val tokens: AccessTokenProvider,
    private val session: SessionRepository,
    private val auth: AuthRepository,
    private val settings: Settings,
    private val nowMillis: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : AccountRepository {

    override suspend fun deleteAccount(): Outcome<Unit> {
        val uid = session.currentUser.value?.id ?: return Outcome.Failure(AppError.Unknown(IllegalStateException("No session")))
        return try {
            val token = tokens.accessToken() ?: return Outcome.Failure(AppError.Unknown(IllegalStateException("No session")))
            val claims = IdTokenClaims.parse(token)
            val authTime = claims?.authTimeSeconds
            if (authTime != null && nowMillis() / 1_000 - authTime > RECENT_LOGIN_SECONDS) {
                return Outcome.Failure(AppError.RecentLoginRequired(claims.signInProvider))
            }
            // Saved items, activity log and their notification phones (subcollections: deleting the profile does not delete them).
            // All pages.
            for (sub in SUBCOLLECTIONS) {
                documentsIn("users/$uid/$sub", token).forEach { name -> deleteDoc(name, token) }
            }
            // "Like": each reaction is deleted; the one that was marked, subtracting 1 from the count in the same commit (the
            // rules do not allow deleting it otherwise). One that fails does not stop the rest from being deleted.
            quietly { reactionsOf(uid, token) }.orEmpty().forEach { (path, on) -> quietly { dropReaction(path, on, token) } }
            // Their roles and what they requested (all live under "roles" and "roleRequests" of their scope) and what they reported
            // (`reports`, by who reported it). A query that fails does not stop the rest from being deleted.
            for ((group, field) in OWNED) {
                ownedBy(uid, group, field, token).mapNotNull { it["name"]?.jsonPrimitive?.contentOrNull }
                    .forEach { name -> deleteDoc(name.substringAfter("/documents/"), token) }
            }
            deleteDoc("betaTesters/$uid", token)
            // The viewer lists they are on (who may see a section that is only for some).
            quietly { deleteDoc("viewers/$uid", token) }
            deleteDoc("users/$uid", token)
            // The account itself (needs a recent ID token: the session's renews itself).
            try {
                client.post("https://identitytoolkit.googleapis.com/v1/accounts:delete?key=$apiKey") {
                    contentType(ContentType.Application.Json)
                    setBody(buildJsonObject { put("idToken", token) })
                }
            } catch (e: ClientRequestException) {
                if ("CREDENTIAL_TOO_OLD" in e.response.bodyAsText()) return Outcome.Failure(AppError.RecentLoginRequired(claims?.signInProvider))
                throw e
            }
            auth.logout()
            forgetAccount(settings, uid)
            Outcome.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Outcome.Failure(AppError.Unknown(e))
        }
    }

    /**
     * The same that [deleteAccount] deletes, read: the profile, its subcollections, their roles, what they requested and what they
     * reported. A part that could not be read comes out empty and is stated in `incomplete`, so a file that
     * looks complete without being is not handed over.
     */
    override suspend fun exportData(): Outcome<String> {
        val user = session.currentUser.value ?: return Outcome.Failure(AppError.Unknown(IllegalStateException("No session")))
        return try {
            val token = tokens.accessToken() ?: return Outcome.Failure(AppError.Unknown(IllegalStateException("No session")))
            val uid = user.id
            val missing = mutableListOf<String>()
            suspend fun part(name: String, read: suspend () -> List<JsonObject>): JsonArray =
                JsonArray(quietly { read() }?.map(::exported) ?: emptyList<JsonObject>().also { missing += name })
            val export = buildJsonObject {
                put("exportedAt", Instant.fromEpochMilliseconds(nowMillis()).toString())
                putJsonObject("account") {
                    put("id", uid)
                    put("name", user.name)
                    put("email", user.email)
                }
                put("profile", part("profile") { listOfNotNull(docOrNull("users/$uid", token)) }.firstOrNull() ?: JsonNull)
                put("access", part("access") { listOfNotNull(docOrNull("betaTesters/$uid", token)) }.firstOrNull() ?: JsonNull)
                put("viewerLists", part("viewerLists") { listOfNotNull(docOrNull("viewers/$uid", token)) }.firstOrNull() ?: JsonNull)
                // What they bought (written by the server; without payments in the project, it does not exist and comes out empty).
                put("purchases", part("purchases") { listOfNotNull(docOrNull("purchases/$uid", token)) }.firstOrNull() ?: JsonNull)
                for (sub in SUBCOLLECTIONS + "reactions") put(sub, part(sub) { fullDocumentsIn("users/$uid/$sub", token) })
                for ((group, field) in OWNED) put(group, part(group) { ownedBy(uid, group, field, token, strict = true) })
                if (missing.isNotEmpty()) put("incomplete", JsonArray(missing.map(::JsonPrimitive)))
            }
            Outcome.Success(PRETTY.encodeToString(JsonObject.serializer(), export))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Outcome.Failure(AppError.Unknown(e))
        }
    }

    /** A document to hand over: where it is and its fields as simple JSON. */
    private fun exported(doc: JsonObject): JsonObject = buildJsonObject {
        doc["name"]?.jsonPrimitive?.contentOrNull?.let { put("path", it.substringAfter("/documents/")) }
        (doc["fields"] as? JsonObject)?.plainFields()?.forEach { (k, v) -> put(k, v) }
    }

    private suspend fun docOrNull(path: String, token: String): JsonObject? = try {
        firestore.get(path, token).body<JsonObject>()
    } catch (e: ClientRequestException) {
        if (e.response.status == HttpStatusCode.NotFound) null else throw e
    }

    /** The person's documents in a collection group (their roles anywhere, their reports). */
    private suspend fun ownedBy(uid: String, group: String, field: String, token: String, strict: Boolean = false): List<JsonObject> {
        val rows: JsonArray = attempt<JsonArray> {
            firestore.runQuery(buildJsonObject {
                    putJsonObject("structuredQuery") {
                        putJsonArray("from") { add(buildJsonObject { put("collectionId", group); if (group != "reports") put("allDescendants", true) }) }
                        putJsonObject("where") {
                            putJsonObject("fieldFilter") {
                                putJsonObject("field") { put("fieldPath", field) }
                                put("op", "EQUAL")
                                put("value", str(uid))
                            }
                        }
                    }
                }, token).body()
        }.getOrElse { if (it is CancellationException || strict) throw it else JsonArray(emptyList()) }
        return rows.mapNotNull { it.jsonObject["document"]?.jsonObject }
    }

    private suspend fun fullDocumentsIn(collection: String, token: String): List<JsonObject> {
        val out = mutableListOf<JsonObject>()
        var pageToken: String? = null
        do {
            val page: JsonObject = firestore.get("$collection?pageSize=300" + (pageToken?.let { "&pageToken=$it" } ?: ""), token).body()
            page["documents"]?.jsonArray.orEmpty().mapTo(out) { it.jsonObject }
            pageToken = page["nextPageToken"]?.jsonPrimitive?.contentOrNull
        } while (pageToken != null)
        return out
    }

    private companion object {
        /** Firebase accepts 5 minutes; margin is left for the time it takes to delete the rest. */
        const val RECENT_LOGIN_SECONDS = 4 * 60L

        /** What hangs from the profile (deleting the profile does not delete it). Reactions are separate: deleting them adjusts a count. */
        val SUBCOLLECTIONS = listOf("saved", "activity", "devices")

        /** Theirs that lives elsewhere: collection group → the field that says whose it is. */
        val OWNED = listOf("roles" to "uid", "roleRequests" to "uid", "reports" to "reporterUid")
        val PRETTY = Json { prettyPrint = true }
    }

    /** The paths ("users/u/saved/x") of all documents in a collection, following `nextPageToken`. */
    private suspend fun documentsIn(collection: String, token: String): List<String> {
        val out = mutableListOf<String>()
        var pageToken: String? = null
        do {
            val page: JsonObject = firestore.get("$collection?pageSize=300" + (pageToken?.let { "&pageToken=$it" } ?: ""), token).body()
            page["documents"]?.jsonArray.orEmpty().mapNotNullTo(out) { it.jsonObject["name"]?.jsonPrimitive?.contentOrNull?.substringAfter("/documents/") }
            pageToken = page["nextPageToken"]?.jsonPrimitive?.contentOrNull
        } while (pageToken != null)
        return out
    }

    /** `users/{uid}/reactions`: each document's path and whether it is marked. All pages. */
    private suspend fun reactionsOf(uid: String, token: String): List<Pair<String, Boolean>> {
        val out = mutableListOf<Pair<String, Boolean>>()
        var pageToken: String? = null
        do {
            val page: JsonObject = firestore.get("users/$uid/reactions?pageSize=300" + (pageToken?.let { "&pageToken=$it" } ?: ""), token).body()
            page["documents"]?.jsonArray.orEmpty().forEach { doc ->
                val name = doc.jsonObject["name"]?.jsonPrimitive?.contentOrNull?.substringAfter("/documents/") ?: return@forEach
                val on = doc.jsonObject["fields"]?.jsonObject?.bool("on") == true
                out += name to on
            }
            pageToken = page["nextPageToken"]?.jsonPrimitive?.contentOrNull
        } while (pageToken != null)
        return out
    }

    /** Deletes a reaction; if it was marked, in the same commit subtracts 1 from `reactions/{key}`. */
    private suspend fun dropReaction(path: String, on: Boolean, token: String) {
        if (!on) return deleteDoc(path, token)
        val root = requireNotNull(firestore.names) { "Sin servidor" }.removeSuffix("/")
        firestore.commitBody(buildJsonObject {
                    putJsonArray("writes") {
                        add(buildJsonObject { put("delete", "$root/$path") })
                        add(
                            buildJsonObject {
                                putJsonObject("update") {
                                    put("name", "$root/reactions/${path.substringAfterLast('/')}")
                                    putJsonObject("fields") {}
                                }
                                putJsonObject("updateMask") { putJsonArray("fieldPaths") {} }
                                putJsonArray("updateTransforms") {
                                    add(increment("count", -1))
                                }
                            },
                        )
                    }
                }, token, signalDenied = false)
    }

    private suspend fun <T> quietly(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    private suspend fun deleteDoc(path: String, token: String) {
        try {
            firestore.delete("$path", token, signalDenied = false)
        } catch (e: ClientRequestException) {
            if (e.response.status != HttpStatusCode.NotFound) throw e
        }
    }
}

private fun serverTime(field: String) = buildJsonObject {
    put("fieldPath", field)
    put("setToServerValue", "REQUEST_TIME")
}

/** Without Firebase (fake backend): everyone gets in and "delete account" only signs out. */
internal object OpenAccess : AccessRepository {
    override suspend fun status() = AccessStatus.Granted
    override suspend fun redeem(code: String): Outcome<Unit> = Outcome.Success(Unit)
}

internal class LocalAccountRepository(
    private val auth: AuthRepository,
    private val settings: Settings,
    private val session: SessionRepository,
) : AccountRepository {
    override suspend fun deleteAccount(): Outcome<Unit> {
        auth.logout()
        forgetAccount(settings, null)
        return Outcome.Success(Unit)
    }

    /** Without a server, the person's data is their account and what this device stores. */
    override suspend fun exportData(): Outcome<String> {
        val user = session.currentUser.value ?: return Outcome.Failure(AppError.Unknown(IllegalStateException("No session")))
        return Outcome.Success(localExport(user, settings, Clock.System.now()))
    }
}

/** The account and the keys on this device that carry its id (the same ones [forgetAccount] deletes). */
internal fun localExport(user: User, settings: Settings, now: Instant): String {
    val export = buildJsonObject {
        put("exportedAt", now.toString())
        putJsonObject("account") {
            put("id", user.id)
            put("name", user.name)
            put("email", user.email)
        }
        putJsonObject("onThisDevice") {
            settings.keys.filter { k -> k.endsWith(".${user.id}") || ".${user.id}." in k }.sorted()
                .forEach { k -> put(k, settings.getStringOrNull(k)) }
        }
    }
    return Json { prettyPrint = true }.encodeToString(JsonObject.serializer(), export)
}

/**
 * When deleting the account [uid], what of theirs remained on the phone: the keys with their uid (`saved.{uid}`,
 * `activity.{uid}.{month}`…) and the person's ones that do not carry it ([PERSON_KEYS]). It used to be `settings.clear()`: it also deleted the data of other
 * accounts on the phone and the push topic list, and then it never unsubscribed from its branch's. What belongs to the
 * phone (movement, push topics) stays; the topics are adjusted by TopicSubscriptions when there is no session.
 */
internal fun forgetAccount(settings: Settings, uid: String?) {
    settings.keys
        .filter { k -> k in PERSON_KEYS || k.startsWith("cache.") || (uid != null && (k.endsWith(".$uid") || ".$uid." in k)) }
        .forEach(settings::remove)
}

/**
 * The person's, without their uid in the key: they are deleted on sign-out and when deleting the account. The base stores none
 * like that; this is the place for the project's.
 */
internal val PERSON_KEYS: Set<String> = emptySet()

