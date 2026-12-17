package dev.keel.foundation.activity

import dev.keel.foundation.data.firestore.string
import dev.keel.foundation.data.firestore.FirestoreValue.str
import dev.keel.foundation.data.firestore.FirestoreRest
import dev.keel.foundation.domain.AccessTokenProvider
import dev.keel.foundation.domain.SessionRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * The journal's copy in the account: `users/{uid}/activity/{YYYY-MM}` = `{ data: the month as it is stored, updatedAt }`,
 * only for its owner (firestore.rules). It keeps the journal from being lost when the person changes phones or
 * reinstalls.
 *
 * - **On sign-in:** the first time that account signs in on this phone it pulls all its months; after that, only the
 *   current month and whatever was left pending.
 * - **When the app goes to the background** ([push]): it uploads the months that changed. Few writes: one per changed
 *   month each time the app is left, not one per screen.
 * - Before uploading a month, the account's copy is pulled and merged ([LocalActivityJournal.merge]): another phone on
 *   the same account is not overwritten.
 *
 * Everything runs on the main thread, like the journal. Without a network or permission nothing happens: it stays
 * pending on the phone.
 */
@Inject
@SingleIn(AppScope::class)
class ActivitySync(
    private val journal: LocalActivityJournal,
    private val firestore: FirestoreRest,
    private val tokens: AccessTokenProvider,
    private val session: SessionRepository,
    private val clock: Clock = Clock.System,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val base = firestore.base
    private val names = firestore.names
    private val running = Mutex()

    init {
        scope.launch {
            session.currentUser.map { it?.id }.distinctUntilChanged().collect { uid ->
                if (uid != null) quietly { start(uid) }
            }
        }
    }

    /** Uploads what is pending. The shell calls it when the app is no longer in the foreground. */
    fun push() {
        val uid = session.currentUser.value?.id ?: return
        if (base == null || journal.dirty(uid).isEmpty()) return
        scope.launch { quietly { running.withLock { journal.dirty(uid).forEach { syncMonth(uid, it) } } } }
    }

    /**
     * Before showing the summary: pulls all the account's months (in case another phone was used) and uploads what is
     * pending. A single query; without a network it keeps the phone's data.
     */
    suspend fun refresh() {
        val uid = session.currentUser.value?.id ?: return
        quietly {
            running.withLock {
                if (pullAll(uid)) journal.dirty(uid).forEach { syncMonth(uid, it) }
            }
        }
    }

    /** On sign-in: pulls the account's data (everything the first time; the current month after that) and uploads what is pending. */
    internal suspend fun start(uid: String) = running.withLock {
        if (base == null) return@withLock
        if (!journal.pulled(uid)) {
            if (!pullAll(uid)) return@withLock
            journal.setPulled(uid)
            journal.dirty(uid).forEach { syncMonth(uid, it) }
        } else {
            (journal.dirty(uid) + ActivityDay.of(clock.now()).take(7)).forEach { syncMonth(uid, it) }
        }
    }

    /** Pulls all the account's months and merges them with the phone's. false if it could not. */
    private suspend fun pullAll(uid: String): Boolean {
        base ?: return false
        val token = tokens.accessToken() ?: return false
        var page: String? = null
        do {
            val response = firestore.get("users/$uid/activity?pageSize=100" + (page?.let { "&pageToken=$it" } ?: ""), token)
            if (!response.status.isSuccess()) return false
            val body = Json.parseToJsonElement(response.bodyAsText()).jsonObject
            if (session.currentUser.value?.id != uid) return false
            body["documents"]?.jsonArray?.forEach { doc ->
                val o = doc.jsonObject
                val month = o["name"]?.jsonPrimitive?.contentOrNull?.substringAfterLast('/')?.takeIf(MONTH::matches) ?: return@forEach
                // What the phone has that the account does not stays pending and is uploaded later.
                if (journal.merge(uid, month, o.data())) journal.setDirty(uid, journal.dirty(uid) + month)
            }
            page = body["nextPageToken"]?.jsonPrimitive?.contentOrNull
        } while (page != null)
        return true
    }

    /** Pulls the account's month, merges it with the phone's and, if the phone has something extra, uploads it. */
    private suspend fun syncMonth(uid: String, month: String) {
        base ?: return
        if (!MONTH.matches(month)) return journal.setDirty(uid, journal.dirty(uid) - month)
        val token = tokens.accessToken() ?: return
        // The app's client throws on a 404 (expectSuccess): a month the account does not have yet is not an error.
        val remote = try {
            val response = firestore.get("users/$uid/activity/$month", token)
            when {
                response.status == HttpStatusCode.NotFound -> null
                response.status.isSuccess() -> Json.parseToJsonElement(response.bodyAsText()).jsonObject.data()
                else -> return
            }
        } catch (e: ResponseException) {
            if (e.response.status != HttpStatusCode.NotFound) return
            null
        }
        // If the account changed while this was arriving, it no longer belongs to whoever is signed in.
        if (session.currentUser.value?.id != uid) return
        if (journal.merge(uid, month, remote)) {
            val data = journal.raw(uid, month) ?: return
            val saved = firestore.commitBody(buildJsonObject {
                        putJsonArray("writes") {
                            add(
                                buildJsonObject {
                                    putJsonObject("update") {
                                        put("name", names + "users/$uid/activity/$month")
                                        putJsonObject("fields") { put("data", str(data)) }
                                    }
                                    putJsonArray("updateTransforms") {
                                        add(buildJsonObject { put("fieldPath", "updatedAt"); put("setToServerValue", "REQUEST_TIME") })
                                    }
                                },
                            )
                        }
                    }, token, signalDenied = false)
            if (!saved.status.isSuccess()) return
            // Whatever was recorded while uploading stays pending.
            if (journal.raw(uid, month) != data) return
        }
        journal.setDirty(uid, journal.dirty(uid) - month)
    }

    private fun JsonObject.data(): String? =
        this["fields"]?.jsonObject?.string("data")

    private suspend fun quietly(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // No network or no permission: it stays on the phone and is retried next time.
        }
    }

    private companion object {
        val MONTH = Regex("^[0-9]{4}-[0-9]{2}$")
    }
}
