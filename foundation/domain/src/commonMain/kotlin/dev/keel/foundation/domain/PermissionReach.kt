package dev.keel.foundation.domain

import dev.keel.foundation.model.BranchRef

/**
 * Where the person can do a permission, according to the catalog: the answer to "in which places?" (the one to "here, yes or no?" is
 * [can]). Features build their destination lists with this (where to publish, whom to review) without knowing which role
 * grants what: a new role or a permission that moves to another role comes in on its own.
 *
 * - [everywhere]: everywhere (the admin, or an app role that brings the permission).
 * - [organizations]: in those organizations, with all their branches and groups.
 * - [branches]: in those branches, with the roles that grant it there.
 * - [groups]: only in those groups.
 */
data class Reach(
    val everywhere: Boolean = false,
    val organizations: List<String> = emptyList(),
    val branches: List<BranchReach> = emptyList(),
    val groups: List<GroupReach> = emptyList(),
) {
    val isEmpty: Boolean get() = !everywhere && organizations.isEmpty() && branches.isEmpty() && groups.isEmpty()

    /** Can pick another branch with the search: any, or those in their organizations. */
    val picksBranch: Boolean get() = everywhere || organizations.isNotEmpty()

    /** Can pick any organization. */
    val picksOrganization: Boolean get() = everywhere

    /** The branches in [branches], without their roles. */
    val managed: List<BranchRef> get() = branches.map { it.branch }
}

/** A branch where the permission applies and the roles ([kinds], in catalog order) that grant it there. */
data class BranchReach(val branch: BranchRef, val kinds: List<String>) {
    /** What the first of its roles is called, in lowercase: "staff" (for "You are staff"). */
    val role: String get() = kinds.firstOrNull()?.let { RoleCatalog.of(it)?.short?.lowercase() }.orEmpty()
}

/** A group where the permission applies; [branch] if the group belongs to a branch. */
data class GroupReach(val group: String, val branch: BranchRef? = null)

/**
 * Where [permission] applies. Each role counts in the scope the catalog gives it; branches come out in the order
 * of their roles in the catalog and, within each one, by name.
 */
fun Roles.reach(permission: String): Reach {
    val order = RoleCatalog.all.map { it.kind }
    val giving = held.filter { RoleCatalog.grants(it.kind, permission) }.sortedBy { order.indexOf(it.kind) }
    fun of(scope: RoleScope) = giving.filter { RoleCatalog.of(it.kind)?.scope == scope }
    val branches = of(RoleScope.BRANCH).mapNotNull { h -> h.branch?.let { it to h.kind } }
    return Reach(
        everywhere = admin || of(RoleScope.APP).isNotEmpty(),
        organizations = of(RoleScope.ORGANIZATION).mapNotNull { it.organizationId }.distinct().sorted(),
        branches = order.flatMap { kind -> branches.filter { it.second == kind }.map { it.first }.sortedBy { it.name } }
            .distinctBy { it.id }
            .map { b -> BranchReach(b, branches.filter { it.first.id == b.id }.map { it.second }.distinct()) },
        groups = of(RoleScope.GROUP).mapNotNull { h -> h.group?.let { GroupReach(it, h.branch) } }.distinct(),
    )
}
