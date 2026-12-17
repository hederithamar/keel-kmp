// Generated from config/roles.toml (python3 -I tools/roles.py): do not edit by hand.

package dev.keel.foundation.domain

import dev.keel.foundation.common.AppLanguage

object RoleCatalog {
    /** The languages the catalog names its roles in; the first one is the fallback. */
    val languages: List<String> = listOf("en", "es")

    private val byLanguage: List<List<RoleSpec>> = listOf(
        listOf( // en
            RoleSpec(
                kind = "owner",
                name = "Owner",
                summary = "Runs the organization and its branches",
                short = "Owner",
                phrase = "Owner of {organization}",
                scope = RoleScope.ORGANIZATION,
                grantedBy = listOf("owner", "admin"),
                revokedBy = listOf("self", "admin"),
                handover = true,
                months = 0,
                requestable = false,
                permissions = listOf("org.edit", "branch.open", "branch.edit", "roles.see", "roles.grant", "group.lead", "notice.publish", "notice.remove", "content.hide"),
                abilities = listOf("Edit the organization's details", "Open branches", "Give roles to their staff", "Post notices"),
            ),
            RoleSpec(
                kind = "staff",
                name = "Staff",
                summary = "Works at a branch",
                short = "Staff",
                phrase = "Staff at {branch}",
                scope = RoleScope.BRANCH,
                grantedBy = listOf("owner", "admin"),
                revokedBy = listOf("self", "owner", "admin"),
                handover = false,
                months = 0,
                requestable = true,
                permissions = listOf("branch.edit", "roles.see", "group.lead", "notice.publish"),
                abilities = listOf("Edit their branch's details", "Set up groups", "Post notices for their branch"),
            ),
            RoleSpec(
                kind = "group-lead",
                name = "Group lead",
                summary = "Leads a group",
                short = "Lead",
                phrase = "Lead of {group}",
                scope = RoleScope.GROUP,
                grantedBy = listOf("staff", "owner", "admin"),
                revokedBy = listOf("self", "staff", "owner", "admin"),
                handover = false,
                months = 0,
                requestable = false,
                permissions = listOf("group.lead"),
                abilities = listOf("Lead their group"),
            ),
            RoleSpec(
                kind = "client",
                name = "Customer",
                summary = "Uses what the organization offers",
                short = "Customer",
                phrase = "Customer of {organization}",
                scope = RoleScope.ORGANIZATION,
                grantedBy = listOf("self"),
                revokedBy = listOf("self", "owner", "admin"),
                handover = false,
                months = 0,
                requestable = false,
                permissions = emptyList(),
                abilities = emptyList(),
            ),
        ),
        listOf( // es
            RoleSpec(
                kind = "owner",
                name = "Dueño",
                summary = "Lleva la organización y sus sucursales",
                short = "Dueño",
                phrase = "Dueño de {organization}",
                scope = RoleScope.ORGANIZATION,
                grantedBy = listOf("owner", "admin"),
                revokedBy = listOf("self", "admin"),
                handover = true,
                months = 0,
                requestable = false,
                permissions = listOf("org.edit", "branch.open", "branch.edit", "roles.see", "roles.grant", "group.lead", "notice.publish", "notice.remove", "content.hide"),
                abilities = listOf("Cambiar los datos de la organización", "Abrir sucursales", "Dar funciones a su personal", "Publicar avisos"),
            ),
            RoleSpec(
                kind = "staff",
                name = "Personal",
                summary = "Atiende una sucursal",
                short = "Personal",
                phrase = "Personal de {branch}",
                scope = RoleScope.BRANCH,
                grantedBy = listOf("owner", "admin"),
                revokedBy = listOf("self", "owner", "admin"),
                handover = false,
                months = 0,
                requestable = true,
                permissions = listOf("branch.edit", "roles.see", "group.lead", "notice.publish"),
                abilities = listOf("Cambiar los datos de su sucursal", "Armar grupos", "Publicar avisos de su sucursal"),
            ),
            RoleSpec(
                kind = "group-lead",
                name = "Responsable de grupo",
                summary = "Lleva un grupo",
                short = "Responsable",
                phrase = "Responsable de {group}",
                scope = RoleScope.GROUP,
                grantedBy = listOf("staff", "owner", "admin"),
                revokedBy = listOf("self", "staff", "owner", "admin"),
                handover = false,
                months = 0,
                requestable = false,
                permissions = listOf("group.lead"),
                abilities = listOf("Llevar su grupo"),
            ),
            RoleSpec(
                kind = "client",
                name = "Cliente",
                summary = "Usa lo que la organización ofrece",
                short = "Cliente",
                phrase = "Cliente de {organization}",
                scope = RoleScope.ORGANIZATION,
                grantedBy = listOf("self"),
                revokedBy = listOf("self", "owner", "admin"),
                handover = false,
                months = 0,
                requestable = false,
                permissions = emptyList(),
                abilities = emptyList(),
            ),
        ),
    )

    /** The roles, named in the person's language. */
    val all: List<RoleSpec> get() = byLanguage[AppLanguage.index(languages)]

    /** The permissions no role carries: admin only (`admin_only` in the catalog). */
    val adminOnly: List<String> = listOf("content.purge", "sections.manage", "access.invite", "account.delete")

    fun of(kind: String): RoleSpec? = all.firstOrNull { it.kind == kind }
}
