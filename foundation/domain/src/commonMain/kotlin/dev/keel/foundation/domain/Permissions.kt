// Generated from config/roles.toml (python3 -I tools/roles.py): do not edit by hand.

package dev.keel.foundation.domain

/** The permissions of the role catalog (`[permissions]` in config/roles.toml). */
object Permissions {
    /** Edit the organization's details. */
    const val ORG_EDIT = "org.edit"
    /** Open a new branch in the organization. */
    const val BRANCH_OPEN = "branch.open"
    /** Edit a branch's details (hours, address, contact). */
    const val BRANCH_EDIT = "branch.edit"
    /** See who has which role. */
    const val ROLES_SEE = "roles.see"
    /** Grant and revoke roles. */
    const val ROLES_GRANT = "roles.grant"
    /** Set up a group and lead it. */
    const val GROUP_LEAD = "group.lead"
    /** Post a notice. */
    const val NOTICE_PUBLISH = "notice.publish"
    /** Remove a posted notice. */
    const val NOTICE_REMOVE = "notice.remove"
    /** Hide what someone posted and show it again. */
    const val CONTENT_HIDE = "content.hide"
    /** Delete for good what is hidden. */
    const val CONTENT_PURGE = "content.purge"
    /** Turn off or hide a section of the app. */
    const val SECTIONS_MANAGE = "sections.manage"
    /** Create access codes while the app is closed. */
    const val ACCESS_INVITE = "access.invite"
    /** Delete another person's account. */
    const val ACCOUNT_DELETE = "account.delete"

    val all: List<String> = listOf(ORG_EDIT, BRANCH_OPEN, BRANCH_EDIT, ROLES_SEE, ROLES_GRANT, GROUP_LEAD, NOTICE_PUBLISH, NOTICE_REMOVE, CONTENT_HIDE, CONTENT_PURGE, SECTIONS_MANAGE, ACCESS_INVITE, ACCOUNT_DELETE)
}
