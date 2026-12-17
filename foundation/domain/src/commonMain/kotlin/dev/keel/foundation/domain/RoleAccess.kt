package dev.keel.foundation.domain

/** The role [kind] brings [permission]. */
fun RoleCatalog.grants(kind: String, permission: String): Boolean = of(kind)?.permissions?.contains(permission) == true

/**
 * Whether someone holding the roles [kinds] in a place can [permission] there, according to the catalog: an admin, everything (and only
 * they, those in [RoleCatalog.adminOnly]). It is the same inheritance as the server rules, which are what decide: this
 * only shows or hides.
 */
fun RoleCatalog.allows(permission: String, admin: Boolean, kinds: Collection<String>): Boolean =
    admin || kinds.any { grants(it, permission) }

/**
 * Whether the person can [permission] there. The place is described with what is known: the [organization], the [branch] (its id) and
 * the [group]. An app role applies everywhere; an organization role, in its branches and groups; a branch role, in its groups; a
 * group role, only in that group.
 *
 * For yes-or-no questions. Destination lists (where to publish, whom to review) come from [reach].
 */
fun Roles.can(permission: String, organization: String? = null, branch: String? = null, group: String? = null): Boolean =
    RoleCatalog.allows(permission, admin, kindsAt(organization, branch, group))

/** The roles that count in that place (the catalog's `kind`s), each according to the scope the catalog gives it. */
private fun Roles.kindsAt(organization: String?, branch: String?, group: String?): List<String> = held.filter { h ->
    when (RoleCatalog.of(h.kind)?.scope) {
        RoleScope.APP -> true
        RoleScope.ORGANIZATION -> organization != null && h.organizationId == organization
        RoleScope.BRANCH -> branch != null && h.branch?.id == branch
        // A branch's group only counts there; an organization's, wherever it is asked about.
        RoleScope.GROUP -> group != null && h.group == group && (h.branch == null || branch == null || h.branch.id == branch)
        null -> false
    }
}.map { it.kind }
