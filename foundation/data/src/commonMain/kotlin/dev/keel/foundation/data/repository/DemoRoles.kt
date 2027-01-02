package dev.keel.foundation.data.repository

import dev.keel.foundation.common.Texts
import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.domain.GrantOption
import dev.keel.foundation.domain.RoleCatalog
import dev.keel.foundation.domain.RoleGrants
import dev.keel.foundation.domain.RoleHolding
import dev.keel.foundation.domain.RoleInvite
import dev.keel.foundation.domain.RoleKinds
import dev.keel.foundation.domain.RoleMember
import dev.keel.foundation.domain.RolePlace
import dev.keel.foundation.domain.RoleRequest
import dev.keel.foundation.domain.RoleRequestState
import dev.keel.foundation.domain.MyBranchRepository
import dev.keel.foundation.domain.RoleScope
import dev.keel.foundation.domain.Roles
import dev.keel.foundation.domain.RolesRepository
import dev.keel.foundation.domain.changesFor
import dev.keel.foundation.domain.covers
import dev.keel.foundation.domain.describe
import dev.keel.foundation.domain.grantableBy
import dev.keel.foundation.domain.requestableAt
import dev.keel.foundation.model.BranchRef
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

/**
 * Roles with the fake backend (without `local.properties`): everything lives in memory and is lost when the app closes. The
 * demo account owns a sample organization with two branches and a group, so the
 * "My roles" screen can be tried without a server: create a code, redeem it, remove someone, change their role (the
 * sample customer can be made an owner), answer the request of someone who wants to join, and leave a role. Someone who is
 * no longer the owner can request one in the branch they chose ([myBranch]); nobody answers it here.
 */
internal class DemoRoles(private val random: Random = Random.Default, private val myBranch: MyBranchRepository? = null) : RolesRepository, RoleGrants {
    private val organization = RolePlace(RoleScope.ORGANIZATION, "ejemplo", Texts.Demo.organization)
    private val downtown = RolePlace(RoleScope.BRANCH, "centro", Texts.Demo.branchCenter, organization.id)
    private val north = RolePlace(RoleScope.BRANCH, "norte", Texts.Demo.branchNorth, organization.id)
    private val group = RolePlace(RoleScope.GROUP, "manana", Texts.Demo.group, organization.id, BranchRef(downtown.id, downtown.name, organization.id))
    private val places = listOf(organization, downtown, north, group)

    private var held = listOf(RoleHolding(RoleKinds.OWNER, organization = organization.id))
    private var people = listOf(
        RoleMember("demo-2", Texts.Demo.person, RoleKinds.STAFF, downtown),
        RoleMember("demo-3", Texts.Demo.otherPerson, RoleKinds.GROUP_LEAD, group),
        RoleMember("demo-4", Texts.Demo.customer, RoleKinds.CLIENT, organization),
    )
    private val invites = mutableMapOf<String, RoleInvite>()
    private var asked = listOf(
        RoleRequest("demo-5", Texts.Demo.applicant, RoleKinds.STAFF, north, createdAt = Clock.System.now() - 3.hours, note = Texts.Demo.requestNote),
    )

    override suspend fun roles(): Roles = Roles(held = held)

    override suspend fun options(): List<GrantOption> = RoleCatalog.grantableBy(roles()).flatMap { spec ->
        places.filter { place -> place.scope == spec.scope && held.any { it.kind in spec.grantedBy && it.covers(place) } }.map { GrantOption(spec.kind, it) }
    }

    override suspend fun invite(option: GrantOption): Outcome<RoleInvite> {
        val code = (1..RoleGrants.CODE_LENGTH).map { RoleGrants.CODE_ALPHABET[random.nextInt(RoleGrants.CODE_ALPHABET.length)] }.joinToString("")
        return Outcome.Success(RoleInvite(code, option, Clock.System.now() + RoleGrants.INVITE_DAYS.days).also { invites[code] = it })
    }

    override suspend fun pending(): List<RoleInvite> = invites.values.sortedBy { it.expiresAt }

    override suspend fun cancel(invite: RoleInvite): Outcome<Unit> {
        invites.remove(invite.code)
        return Outcome.Success(Unit)
    }

    override suspend fun redeem(code: String): Outcome<RoleHolding> {
        val option = invites.remove(RoleGrants.clean(code))?.option
            ?: return failure(Texts.Roles.Errors.demoCodeNotFound)
        val holding = option.holding()
        held = held.filterNot { it == holding } + holding
        return Outcome.Success(holding)
    }

    override suspend fun leave(holding: RoleHolding): Outcome<Unit> {
        val alone = people.none { it.kind == holding.kind && holding.covers(it.place) && it.place.scope == RoleCatalog.of(holding.kind)?.scope }
        if (RoleCatalog.of(holding.kind)?.handover == true && alone) return failure(RoleGrants.NEEDS_HANDOVER)
        held = held - holding
        return Outcome.Success(Unit)
    }

    override suspend fun members(place: RolePlace): List<RoleMember> = people.filter { it.place == place }

    override suspend fun remove(member: RoleMember): Outcome<Unit> {
        people = people - member
        return Outcome.Success(Unit)
    }

    override suspend fun changes(member: RoleMember): List<String> = RoleCatalog.changesFor(roles(), member).map { it.kind }

    override suspend fun change(member: RoleMember, kind: String): Outcome<RoleMember> {
        if (member !in people || kind !in changes(member)) return failure(Texts.Roles.Errors.cannotChange)
        val changed = member.copy(kind = kind)
        people = people.map { if (it == member) changed else it }
        return Outcome.Success(changed)
    }

    override suspend fun requestable(): List<GrantOption> {
        val mine = listOfNotNull(myBranch?.current()) + myBranch?.otherBranchesNow().orEmpty()
        return places.filter { place -> mine.any { it.id == place.id || it.organization == place.id } }
            .flatMap { place -> RoleCatalog.requestableAt(roles(), place).map { GrantOption(it.kind, place) } }
    }

    override suspend fun requests(): List<RoleRequest> = asked.filter { it.uid == ME }

    override suspend fun request(option: GrantOption, note: String): Outcome<Unit> {
        val before = asked.firstOrNull { it.uid == ME && it.kind == option.kind && it.place == option.place }
        val now = Clock.System.now()
        if (before != null && (before.againAt ?: return failure(Texts.Roles.Errors.requestForbidden)) >= now) return failure(Texts.Roles.Errors.requestForbidden)
        val text = note.trim().take(RoleRequest.NOTE_MAX).ifEmpty { null }
        asked = asked - listOfNotNull(before).toSet() + RoleRequest(ME, Texts.Common.you, option.kind, option.place, createdAt = now, note = text)
        return Outcome.Success(Unit)
    }

    override suspend fun withdraw(request: RoleRequest): Outcome<Unit> = close(request, RoleRequestState.WITHDRAWN)

    override suspend fun toReview(options: List<GrantOption>): List<RoleRequest> =
        asked.filter { it.uid != ME && it.state == RoleRequestState.PENDING && GrantOption(it.kind, it.place) in options }.sortedBy { it.createdAt }

    override suspend fun approve(request: RoleRequest): Outcome<Unit> = close(request, RoleRequestState.APPROVED).also {
        if (it is Outcome.Success) people = people + RoleMember(request.uid, request.name, request.kind, request.place)
    }

    override suspend fun reject(request: RoleRequest): Outcome<Unit> = close(request, RoleRequestState.REJECTED)

    private fun close(request: RoleRequest, state: RoleRequestState): Outcome<Unit> {
        if (request !in asked || request.state != RoleRequestState.PENDING) return failure(Texts.Roles.Errors.requestGone(Texts.Roles.Errors.requestFailed))
        asked = asked.map { if (it == request) it.copy(state = state, decidedAt = Clock.System.now()) else it }
        return Outcome.Success(Unit)
    }

    override suspend fun describe(holding: RoleHolding): String = RoleCatalog.of(holding.kind)?.describe(
        organization = places.firstOrNull { it.scope == RoleScope.ORGANIZATION && it.id == holding.organizationId }?.name,
        branch = holding.branch?.name,
        group = places.firstOrNull { it.scope == RoleScope.GROUP && it.id == holding.group }?.name,
    ) ?: holding.kind

    private fun GrantOption.holding() = when (place.scope) {
        RoleScope.APP -> RoleHolding(kind)
        RoleScope.ORGANIZATION -> RoleHolding(kind, organization = place.id)
        RoleScope.BRANCH -> RoleHolding(kind, organization = place.organization, branch = BranchRef(place.id, place.name, place.organization))
        RoleScope.GROUP -> RoleHolding(kind, organization = place.organization, branch = place.branch, group = place.id)
    }

    private fun failure(message: String) = Outcome.Failure(AppError.Unknown(IllegalStateException(message)))

    private companion object {
        /** Whoever is trying the demo. */
        const val ME = "me"
    }
}
