package dev.keel.foundation.domain

import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/** How a request stands. Withdrawing it is the person's; approving and rejecting, whoever can give that role. */
enum class RoleRequestState { PENDING, APPROVED, REJECTED, WITHDRAWN }

/** Someone ([uid], [name]) asks for the role [kind] in [place], with a [note] for whoever reviews it, if they wrote one. */
data class RoleRequest(
    val uid: String,
    val name: String,
    val kind: String,
    val place: RolePlace,
    val createdAt: Instant,
    val note: String? = null,
    val state: RoleRequestState = RoleRequestState.PENDING,
    val decidedAt: Instant? = null,
) {
    /** From when the person can request it again; null while it is pending. The server rules ask for the same. */
    val againAt: Instant?
        get() {
            val usual = createdAt + RoleCatalog.REQUEST_WAIT_DAYS.days
            return when (state) {
                RoleRequestState.PENDING -> null
                RoleRequestState.REJECTED -> maxOf(usual, (decidedAt ?: createdAt) + RoleCatalog.REJECTED_WAIT_DAYS.days)
                else -> usual
            }
        }

    companion object {
        /** How long the note can be (the server rules reject a longer one). */
        const val NOTE_MAX = 140
    }
}

/**
 * The roles [roles] can request in [place]: those the catalog lets be requested (`requestable`), of that scope, that they
 * do not already have there and could not give themselves (an owner does not ask for a role they hand out).
 */
fun RoleCatalog.requestableAt(roles: Roles, place: RolePlace): List<RoleSpec> = all.filter { spec ->
    spec.requestable && spec.scope == place.scope &&
        roles.held.none { (it.kind == spec.kind || it.kind in spec.grantedBy) && it.covers(place) } &&
        !(roles.admin && RoleActors.ADMIN in spec.grantedBy)
}
