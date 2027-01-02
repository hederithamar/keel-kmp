package dev.keel.foundation.domain

import dev.keel.foundation.common.Texts
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.model.BranchRef
import kotlin.time.Instant

/**
 * A place where a role lives: an organization, a branch or a group, with its [id] and [name]. A branch
 * states its [organization]; a group also states its [branch] (if it belongs to one).
 */
data class RolePlace(
    val scope: RoleScope,
    val id: String,
    val name: String,
    val organization: String? = null,
    val branch: BranchRef? = null,
)

/** A role the person can give: which one ([kind] from the catalog) and where. */
data class GrantOption(val kind: String, val place: RolePlace)

/** A single-use code that gives a role to whoever redeems it, until it expires. */
data class RoleInvite(val code: String, val option: GrantOption, val expiresAt: Instant)

/** Someone with a role in a place the person manages. */
data class RoleMember(val uid: String, val name: String, val kind: String, val place: RolePlace)

/**
 * Giving, receiving and removing roles from the app. The server rules are what decide; this only offers what
 * the catalog (`config/roles.toml`) says the person can do.
 *
 * A role is given with a **code**: whoever gives it creates it ([invite]) and passes it to the person, who redeems it
 * ([redeem]). That way nobody has to be looked up by email.
 *
 * The roles the catalog marks as `requestable` also work the other way around: the person asks for one in their branch or
 * organization ([request]) and whoever can give it approves it ([approve]) or not ([reject]).
 */
interface RoleGrants {
    /** What the person can give and where, according to their roles; empty if nothing. */
    suspend fun options(): List<GrantOption>

    /** Creates a code for [option], valid for [INVITE_DAYS] days. */
    suspend fun invite(option: GrantOption): Outcome<RoleInvite>

    /** The codes the person created that are still valid and unredeemed, the one expiring soonest first. */
    suspend fun pending(): List<RoleInvite> = emptyList()

    /** Cancels one of their codes that nobody has redeemed: it stops working. */
    suspend fun cancel(invite: RoleInvite): Outcome<Unit> =
        Outcome.Failure(dev.keel.foundation.common.AppError.Unknown(IllegalStateException(Texts.Roles.Errors.needServer)))

    /** Redeems [code]: the person ends up with that role. */
    suspend fun redeem(code: String): Outcome<RoleHolding>

    /**
     * The person leaves a role of theirs. A role that cannot be left without a replacement ([RoleSpec.handover]) can only be left if
     * another person holds it validly in that place; otherwise it fails and says so.
     */
    suspend fun leave(holding: RoleHolding): Outcome<Unit>

    /** Who has valid roles in [place] (not counting the person). */
    suspend fun members(place: RolePlace): List<RoleMember>

    /** Removes [member]'s role. */
    suspend fun remove(member: RoleMember): Outcome<Unit>

    /**
     * The roles the person can switch [member]'s current one to, right there (see [changesFor]).
     * Empty if none: then it is not offered.
     */
    suspend fun changes(member: RoleMember): List<String> = emptyList()

    /**
     * Switches [member]'s role to [kind], in the same place and in one step: they never end up with none or with
     * both. It is the only way someone receives a role without redeeming or requesting anything, and that is why it only applies to
     * someone who already has one there. Returns [member] with their new role.
     */
    suspend fun change(member: RoleMember, kind: String): Outcome<RoleMember> =
        Outcome.Failure(dev.keel.foundation.common.AppError.Unknown(IllegalStateException(Texts.Roles.Errors.needServer)))

    /** The roles the person can request and where: in their branches and their organization. Empty if none, or if they have not chosen a branch. */
    suspend fun requestable(): List<GrantOption> = emptyList()

    /** What the person has requested, whatever came of it. */
    suspend fun requests(): List<RoleRequest> = emptyList()

    /** Requests [option], with a [note] for whoever reviews it (up to [RoleRequest.NOTE_MAX] characters). */
    suspend fun request(option: GrantOption, note: String = ""): Outcome<Unit> =
        Outcome.Failure(dev.keel.foundation.common.AppError.Unknown(IllegalStateException(Texts.Roles.Errors.needServer)))

    /** The person withdraws a request of theirs that nobody has answered. */
    suspend fun withdraw(request: RoleRequest): Outcome<Unit> =
        Outcome.Failure(dev.keel.foundation.common.AppError.Unknown(IllegalStateException(Texts.Roles.Errors.needServer)))

    /** What others requested and waits for an answer, the oldest first, among what the person can give ([options]). */
    suspend fun toReview(options: List<GrantOption>): List<RoleRequest> = emptyList()

    /** Approves [request]: the person who asked ends up with the role, in one step with closing the request. */
    suspend fun approve(request: RoleRequest): Outcome<Unit> =
        Outcome.Failure(dev.keel.foundation.common.AppError.Unknown(IllegalStateException(Texts.Roles.Errors.needServer)))

    /** Rejects [request]: whoever asked cannot do it again for [RoleCatalog.REJECTED_WAIT_DAYS] days. */
    suspend fun reject(request: RoleRequest): Outcome<Unit> =
        Outcome.Failure(dev.keel.foundation.common.AppError.Unknown(IllegalStateException(Texts.Roles.Errors.needServer)))

    /** The role with its place, for reading: "Owner of Acme", "Staff at Downtown". Whoever knows the names supplies them. */
    suspend fun describe(holding: RoleHolding): String =
        RoleCatalog.of(holding.kind)?.describe(holding.organizationId, holding.branch?.name, holding.group) ?: holding.kind

    companion object {
        const val INVITE_DAYS = 7

        /** The letters and numbers of a code: no 0/O or 1/I, which get confused when read aloud. */
        const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        const val CODE_LENGTH = 8

        /** What is said to someone who wants to leave a role that cannot be left without a replacement and is the only person with it. */
        val NEEDS_HANDOVER: String get() = Texts.Roles.Errors.needsHandover

        /** What the person typed, as a code: uppercase, without spaces or hyphens. */
        fun clean(code: String): String = code.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }
    }
}

/**
 * What [roles] allows giving, without knowing yet in which places: each catalog role granted by any of theirs (or
 * all those the admin grants). Whoever implements [RoleGrants] crosses it with the places that exist.
 */
fun RoleCatalog.grantableBy(roles: Roles): List<RoleSpec> = all.filter { spec ->
    (roles.admin && RoleActors.ADMIN in spec.grantedBy) || roles.held.any { it.kind in spec.grantedBy }
}

/**
 * The roles [roles] can switch [member]'s own to: those of the same scope (they live in the same place)
 * that [roles] can give there, as long as they can also remove the one they have. The server rules ask for the same.
 */
fun RoleCatalog.changesFor(roles: Roles, member: RoleMember): List<RoleSpec> {
    val current = of(member.kind) ?: return emptyList()
    fun may(actors: List<String>) = (roles.admin && RoleActors.ADMIN in actors) || roles.held.any { it.kind in actors && it.covers(member.place) }
    if (current.scope != member.place.scope || !may(current.revokedBy)) return emptyList()
    return all.filter { it.kind != current.kind && it.scope == current.scope && may(it.grantedBy) }
}

/** Does the role [holding] reach [place]? It applies in its scope and in everything inside it. */
fun RoleHolding.covers(place: RolePlace): Boolean {
    val scope = RoleCatalog.of(kind)?.scope ?: return false
    val placeOrganization = if (place.scope == RoleScope.ORGANIZATION) place.id else place.organization ?: place.branch?.organization
    val placeBranch = if (place.scope == RoleScope.BRANCH) place.id else place.branch?.id
    return when (scope) {
        RoleScope.APP -> true
        RoleScope.ORGANIZATION -> organizationId != null && organizationId == placeOrganization
        RoleScope.BRANCH -> branch != null && branch.id == placeBranch
        RoleScope.GROUP -> place.scope == RoleScope.GROUP && group == place.id
    }
}

/** No roles server: there is nothing to give or redeem. */
object NoRoleGrants : RoleGrants {
    private val unavailable get() = Outcome.Failure(dev.keel.foundation.common.AppError.Unknown(IllegalStateException(Texts.Roles.Errors.needServer)))

    override suspend fun options(): List<GrantOption> = emptyList()
    override suspend fun invite(option: GrantOption): Outcome<RoleInvite> = unavailable
    override suspend fun redeem(code: String): Outcome<RoleHolding> = unavailable
    override suspend fun leave(holding: RoleHolding): Outcome<Unit> = unavailable
    override suspend fun members(place: RolePlace): List<RoleMember> = emptyList()
    override suspend fun remove(member: RoleMember): Outcome<Unit> = unavailable
}
