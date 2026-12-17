package dev.keel.foundation.model

import kotlinx.serialization.Serializable

/**
 * A branch in the directory: a place of the [organization] where people are served. The [id] is stable; whatever
 * else the project needs (hours, contact, location) goes in [extra].
 *
 * @property name the branch's name ("Downtown").
 * @property place town or neighborhood ("Springfield").
 * @property search lowercase, accent-free text to search on the phone.
 */
@Serializable
data class Branch(
    val id: String,
    val name: String,
    val place: String = "",
    val organization: String? = null,
    val address: String = "",
    val postalCode: String? = null,
    val state: String? = null,
    val search: String = "",
    val extra: BranchExtra? = null,
) {
    /** "Downtown · Springfield", or just the name when there is no place or it is the same. */
    val displayName: String get() = if (place.isBlank() || name == place) name else "$name · $place"

    val ref: BranchRef get() = BranchRef(id, name, organization)
}

/** What the branch fills in over time. All optional. */
@Serializable
data class BranchExtra(
    val schedule: List<String> = emptyList(),
    val contact: String? = null,
    val phone: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
)

/** An organization: whoever owns the branches (a business, an association, a chain). */
@Serializable
data class Organization(
    val id: String,
    val name: String,
)

/** The branch directory file. */
@Serializable
data class BranchList(
    val schemaVersion: Int = 1,
    val branches: List<Branch> = emptyList(),
)

/** A branch with the minimum needed to show it without downloading the directory: the one the person chose, a role's branch. */
@Serializable
data class BranchRef(
    val id: String,
    val name: String,
    val organization: String? = null,
)
