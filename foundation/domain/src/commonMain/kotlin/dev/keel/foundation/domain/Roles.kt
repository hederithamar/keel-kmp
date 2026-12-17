package dev.keel.foundation.domain

import dev.keel.foundation.model.BranchRef

/**
 * Where a role lives, from largest to smallest: the whole app, the organization, one of its branches or a group. A role
 * applies in its scope and in everything inside it; an [APP] role has no place and applies everywhere.
 */
enum class RoleScope {
    APP, ORGANIZATION, BRANCH, GROUP;

    companion object {
        /** The id of the one place an [APP] role lives in (`app/all` on the server). */
        const val APP_ID = "all"
    }
}

/**
 * A catalog role (`config/roles.toml`): its [kind], what it is called, its scope, who grants and revokes it
 * ([RoleActors] or another role's `kind`; [short] and [phrase] are its texts, see `RoleText.kt`), how many [months]
 * it lasts (0: it does not expire), whether it can be requested from the app, the permissions it brings and what the app says it allows. With
 * [handover] it is not left without a replacement: another person must hold it validly in that place (`handover` in the catalog).
 */
data class RoleSpec(
    val kind: String,
    val name: String,
    val summary: String,
    val short: String,
    val phrase: String,
    val scope: RoleScope,
    val grantedBy: List<String>,
    val revokedBy: List<String>,
    val handover: Boolean = false,
    val months: Int,
    val requestable: Boolean,
    val permissions: List<String>,
    val abilities: List<String>,
)

/** The starter roles the code names. A project adds its own in `config/roles.toml`. */
object RoleKinds {
    const val MODERATOR = "moderator"
    const val OWNER = "owner"
    const val STAFF = "staff"
    const val GROUP_LEAD = "group-lead"
    const val CLIENT = "client"
}

/**
 * Who grants or revokes a role besides another role (`granted_by` and `revoked_by` in the catalog): whoever operates the app and the
 * person themselves. They are not roles: they are not in the catalog.
 */
object RoleActors {
    const val ADMIN = "admin"
    const val SELF = "self"

    val all: List<String> = listOf(ADMIN, SELF)
}

/**
 * A valid role and where: its catalog [kind] and whatever its scope ([RoleScope]) asks for: the [organization], the
 * [branch] (which says which organization it belongs to) or the [group] (and, if it belongs to a branch, which one).
 */
data class RoleHolding(
    val kind: String,
    val organization: String? = null,
    val branch: BranchRef? = null,
    val group: String? = null,
) {
    /** The role's organization: its own or its branch's. */
    val organizationId: String? get() = organization ?: branch?.organization
}

/**
 * The person's roles. Empty for most. Features read it to show what each role can
 * do; the server rules are what decide.
 *
 * They are a single list, [held]: a new catalog role comes in without touching this class, and "can this happen here?"
 * ([can]) and "where can this happen?" ([reach]) take it into account on their own.
 */
data class Roles(
    /** Operates the app: can do everything, everywhere. */
    val admin: Boolean = false,
    val held: List<RoleHolding> = emptyList(),
    /** They could not be checked (offline): not the same as "has no roles". */
    val unreachable: Boolean = false,
) {
    val isEmpty: Boolean get() = !admin && held.isEmpty()

    /** The organizations where they hold the role [kind], without repeats. */
    fun organizations(kind: String): List<String> = held.filter { it.kind == kind }.mapNotNull { it.organizationId }.distinct().sorted()

    /** The branches where they hold the role [kind], by name and without repeats. */
    fun branches(kind: String): List<BranchRef> =
        held.filter { it.kind == kind }.mapNotNull { it.branch }.distinctBy { it.id }.sortedBy { it.name }
}

interface RolesRepository {
    /** The signed-in person's roles; empty without a session or without network. */
    suspend fun roles(): Roles

    /** Reads them again from the server, ignoring what is saved: after redeeming a code or leaving a role. */
    suspend fun refresh(): Roles = roles()
}

/** No roles: what an app that does not connect its roles server yet uses. */
object NoRoles : RolesRepository {
    override suspend fun roles(): Roles = Roles()
}
