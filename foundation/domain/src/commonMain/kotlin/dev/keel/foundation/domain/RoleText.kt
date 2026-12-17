package dev.keel.foundation.domain

import dev.keel.foundation.common.Texts

/*
 * A role's texts come from its catalog entry (`short` and `tagline` in config/roles.toml), not from a `when`
 * by kind: a new role is named and described on its own.
 */

/** Asks for a branch: whoever gives it picks which. */
val RoleSpec.needsBranch: Boolean get() = scope == RoleScope.BRANCH

/** Asks for a group. */
val RoleSpec.needsGroup: Boolean get() = scope == RoleScope.GROUP

/** How it appears in "Your roles": "Owner", "Group lead". */
fun RoleSpec.title(): String = short

/** What it grants, with its place: "Owner of Acme", "Staff at Downtown Branch", "Group lead of Morning Shift". */
fun RoleSpec.describe(organization: String? = null, branch: String? = null, group: String? = null): String = phrase
    .replace("{organization}", organization ?: Texts.Roles.anOrganization)
    .replace("{branch}", branch ?: Texts.Roles.aBranch)
    .replace("{group}", group ?: Texts.Roles.aGroup)
