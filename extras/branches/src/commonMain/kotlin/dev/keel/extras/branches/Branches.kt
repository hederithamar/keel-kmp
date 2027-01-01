package dev.keel.extras.branches

import dev.keel.foundation.common.Texts
import dev.keel.foundation.data.cache.CachedResources
import dev.keel.foundation.data.firestore.Firestore
import dev.keel.foundation.data.firestore.FirestoreRest
import dev.keel.foundation.data.firestore.bool
import dev.keel.foundation.data.firestore.string
import dev.keel.foundation.domain.BranchDirectory
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.model.Branch
import dev.keel.foundation.model.BranchRef
import dev.keel.foundation.model.Organization
import io.ktor.http.encodeURLParameter
import kotlin.time.Duration.Companion.hours
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

/** Where the directory comes from. */
internal interface Branches {
    /** The directory; null if it could not be read and nothing was kept (no network, no access yet). */
    suspend fun load(): Directory?

    /** What is already known, without asking the server; null = nothing yet. */
    fun known(): Directory?
}

/**
 * The directory from `branches` and `organizations` in Firestore. It is kept on the phone for [FRESH] and searched there:
 * opening the step costs one read per branch the first time and nothing afterwards.
 */
internal class FirestoreBranches(
    private val firestore: FirestoreRest,
    private val session: SessionRepository,
    caches: CachedResources,
) : Branches {
    private val directory = caches.create("branches", Directory.serializer(), FRESH) { read() }

    override suspend fun load(): Directory? {
        known()
        // An empty one is asked for again every time: the first branch of a new project must not take hours to show.
        return directory.refresh(force = directory.value.value?.branches.isNullOrEmpty())
    }

    override fun known(): Directory? {
        directory.use(session.currentUser.value?.id)
        return directory.value.value
    }

    private suspend fun read(): Directory? {
        val token = firestore.token() ?: return null
        val branches = every("branches", token).mapNotNull(::branch)
        if (branches.isEmpty()) return Directory()
        return Directory.of(branches, every("organizations", token).mapNotNull(::organization))
    }

    /** All the documents of [collection], page by page. */
    private suspend fun every(collection: String, token: String): List<JsonObject> {
        val found = mutableListOf<JsonObject>()
        var next: String? = null
        do {
            val page = firestore.json("$collection?pageSize=$PAGE" + next?.let { "&pageToken=${it.encodeURLParameter()}" }.orEmpty(), token)
            found += (page["documents"] as? JsonArray).orEmpty().filterIsInstance<JsonObject>()
            next = page["nextPageToken"]?.jsonPrimitive?.contentOrNull?.ifEmpty { null }
        } while (next != null)
        return found
    }

    /** A branch is active unless it says `active: false`. */
    private fun branch(document: JsonObject): Branch? {
        val id = Firestore.idOf(document) ?: return null
        val fields = document["fields"] as? JsonObject ?: return null
        if (fields.bool("active") == false) return null
        return Branch(
            id = id,
            name = fields.string("name")?.takeIf { it.isNotBlank() } ?: return null,
            place = fields.string("place").orEmpty(),
            organization = fields.string("organization")?.ifBlank { null },
        )
    }

    private fun organization(document: JsonObject): Organization? {
        val id = Firestore.idOf(document) ?: return null
        return Organization(id, (document["fields"] as? JsonObject)?.string("name")?.ifBlank { null } ?: id)
    }

    private companion object {
        val FRESH = 12.hours
        const val PAGE = 300
    }
}

/**
 * Without a server: the same sample organization and branches as the demo roles (`DemoRoles` in foundation:data), so what
 * is picked here and what "My roles" shows are the same places.
 */
internal object DemoBranches : Branches {
    override suspend fun load(): Directory = known()

    // Built each time: the names follow the app's language.
    override fun known(): Directory = Directory.of(
        branches = listOf(
            Branch("centro", Texts.Demo.branchCenter, organization = ORGANIZATION),
            Branch("norte", Texts.Demo.branchNorth, organization = ORGANIZATION),
        ),
        organizations = listOf(Organization(ORGANIZATION, Texts.Demo.organization)),
    )

    private const val ORGANIZATION = "ejemplo"
}

/** With a server of another kind: no branches, and the step does not show. */
internal object NoBranches : Branches {
    override suspend fun load(): Directory = Directory()
    override fun known(): Directory = Directory()
}

/** The same directory for the features that search it ([BranchDirectory]). */
internal class SearchedBranches(private val branches: Branches) : BranchDirectory {
    override suspend fun organizations(): List<String> = branches.load()?.organizations.orEmpty().map { it.id }

    override suspend fun search(query: String, organization: String?, limit: Int): List<BranchRef> =
        branches.load()?.search(query, organization).orEmpty().take(limit).map { it.ref }
}
