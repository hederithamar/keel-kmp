package dev.keel.foundation.data.repository

import com.russhwolf.settings.Settings
import dev.keel.foundation.common.attempt
import dev.keel.foundation.data.firestore.FirestoreRest
import dev.keel.foundation.data.firestore.FirestoreValue.str
import dev.keel.foundation.data.firestore.instant
import dev.keel.foundation.data.firestore.string
import dev.keel.foundation.domain.PermissionSignals
import dev.keel.foundation.domain.RoleCatalog
import dev.keel.foundation.domain.RoleHolding
import dev.keel.foundation.domain.Roles
import dev.keel.foundation.domain.RolesRepository
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.model.BranchRef
import kotlin.concurrent.Volatile
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * The person's roles, from Firestore: their `…/roles/{uid}_{kind}` documents (one query across all `roles`
 * by their `uid`) and whether they operate the app (`admins/{uid}`). Only those that are active, unexpired and of a kind the catalog
 * knows count. The server rules are what decide; this only tells the app what to show.
 *
 * They are stored on the phone for [KEEP] (12 h) per account: the app opens without waiting for the network. They are read again when
 * they expire, and earlier if the server answers "no permission" to something the app thought was allowed ([PermissionSignals]), at
 * most once every [REREAD] to avoid looping. Offline and with nothing stored it says [Roles.unreachable], which is not the same
 * as "has no roles".
 */
internal class FirestoreRolesRepository(
    private val firestore: FirestoreRest,
    private val session: SessionRepository,
    private val settings: Settings,
    private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) : RolesRepository {
    private val lock = Mutex()

    @Volatile private var forgotAt = 0L

    init {
        scope.launch { PermissionSignals.events.collect { forget() } }
    }

    override suspend fun roles(): Roles {
        val uid = session.currentUser.value?.id ?: return Roles()
        return lock.withLock {
            val saved = load(uid)
            if (saved != null && now() - saved.at < KEEP.inWholeMilliseconds) return@withLock saved.roles()
            try {
                read(uid).also { save(uid, it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Offline: the last known value holds, even if expired; with nothing stored, it says it could not be read.
                saved?.roles() ?: Roles(unreachable = true)
            }
        }
    }

    override suspend fun refresh(): Roles {
        session.currentUser.value?.id?.let { settings.remove(KEY + it) }
        return roles()
    }

    /** Forgets what is stored so the next question reads from the server (at most once every [REREAD]). */
    internal fun forget() {
        val uid = session.currentUser.value?.id ?: return
        if (now() - forgotAt < REREAD.inWholeMilliseconds) return
        forgotAt = now()
        settings.remove(KEY + uid)
    }

    private suspend fun read(uid: String): Roles {
        val token = firestore.token() ?: error("No session")
        val admin = try {
            firestore.get("admins/$uid", token)
            true
        } catch (e: Exception) {
            // 404 or 403: they do not operate the app. Any other failure is a network one and is reported.
            if (FirestoreRest.statusOf(e) in listOf(403, 404)) false else throw e
        }
        val at = Instant.fromEpochMilliseconds(now())
        val held = firestore.documents(query(uid), token).mapNotNull { doc ->
            val f = doc["fields"] as? JsonObject ?: return@mapNotNull null
            val kind = f.string("kind")?.takeIf { RoleCatalog.of(it) != null } ?: return@mapNotNull null
            if (f.string("state") != "active" || f.instant("expiresAt")?.let { it <= at } == true) return@mapNotNull null
            val organization = f.string("organization")?.takeIf { it.isNotEmpty() }
            val branch = f.string("branch")?.takeIf { it.isNotEmpty() }
            RoleHolding(
                kind = kind,
                organization = organization,
                branch = branch?.let { BranchRef(it, f.string("branchName")?.takeIf { n -> n.isNotBlank() } ?: it, organization) },
                group = f.string("group")?.takeIf { it.isNotEmpty() },
            )
        }
        return Roles(admin = admin, held = held)
    }

    /** All the `roles` (of any scope) of [uid]. Needs the collection group index on `roles.uid`. */
    private fun query(uid: String): JsonObject = buildJsonObject {
        putJsonObject("structuredQuery") {
            putJsonArray("from") { add(buildJsonObject { put("collectionId", "roles"); put("allDescendants", true) }) }
            putJsonObject("where") {
                putJsonObject("fieldFilter") {
                    putJsonObject("field") { put("fieldPath", "uid") }
                    put("op", "EQUAL")
                    put("value", str(uid))
                }
            }
        }
    }

    private fun load(uid: String): Saved? = settings.getStringOrNull(KEY + uid)?.let { attempt { JSON.decodeFromString<Saved>(it) }.getOrNull() }

    private fun save(uid: String, roles: Roles) {
        val saved = Saved(now(), roles.admin, roles.held.map { SavedRole(it.kind, it.organization, it.branch?.id, it.branch?.name, it.group) })
        settings.putString(KEY + uid, JSON.encodeToString(Saved.serializer(), saved))
    }

    @Serializable
    private data class Saved(val at: Long, val admin: Boolean = false, val held: List<SavedRole> = emptyList()) {
        fun roles() = Roles(
            admin = admin,
            held = held.map { RoleHolding(it.kind, it.organization, it.branch?.let { id -> BranchRef(id, it.branchName ?: id, it.organization) }, it.group) },
        )
    }

    @Serializable
    private data class SavedRole(
        val kind: String,
        val organization: String? = null,
        val branch: String? = null,
        val branchName: String? = null,
        val group: String? = null,
    )

    internal companion object {
        /** It carries the uid at the end: it is deleted with the account (`forgetAccount`). */
        const val KEY = "roles."
        val KEEP = 12.hours
        val REREAD = 1.minutes
        private val JSON = Json { ignoreUnknownKeys = true }
    }
}
