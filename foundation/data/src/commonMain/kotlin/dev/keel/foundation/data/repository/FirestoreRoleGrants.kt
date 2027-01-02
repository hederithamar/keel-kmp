package dev.keel.foundation.data.repository

import dev.keel.foundation.common.Texts
import dev.keel.foundation.common.AppIdentity
import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.data.firestore.Firestore
import dev.keel.foundation.data.firestore.FirestoreRest
import dev.keel.foundation.data.firestore.FirestoreValue.NULL
import dev.keel.foundation.data.firestore.FirestoreValue.serverTime
import dev.keel.foundation.data.firestore.FirestoreValue.str
import dev.keel.foundation.data.firestore.FirestoreValue.time
import dev.keel.foundation.data.firestore.instant
import dev.keel.foundation.data.firestore.string
import dev.keel.foundation.domain.GrantOption
import dev.keel.foundation.domain.RoleActors
import dev.keel.foundation.domain.RoleCatalog
import dev.keel.foundation.domain.RoleGrants
import dev.keel.foundation.domain.changesFor
import dev.keel.foundation.domain.RoleHolding
import dev.keel.foundation.domain.RoleInvite
import dev.keel.foundation.domain.RoleMember
import dev.keel.foundation.domain.RoleRequest
import dev.keel.foundation.domain.RoleRequestState
import dev.keel.foundation.domain.MyBranchRepository
import dev.keel.foundation.domain.RolePlace
import dev.keel.foundation.domain.RoleScope
import dev.keel.foundation.domain.RolesRepository
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.domain.describe
import dev.keel.foundation.domain.grantableBy
import dev.keel.foundation.domain.mapAtOnce
import dev.keel.foundation.domain.requestableAt
import dev.keel.foundation.model.BranchRef
import dev.keel.foundation.model.User
import io.ktor.http.encodeURLParameter
import kotlin.coroutines.cancellation.CancellationException
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * Grant, redeem and revoke roles on Firestore, in the shape the rules require (`backend/firebase/rules/30-roles.rules`):
 * a code is `invites/{code}` with its role and its place; redeeming it writes the person's role
 * (`{scope}/roles/{uid}_{kind}`) and marks the code **in the same commit**; revoking does not delete, it marks `revoked`.
 *
 * Requesting a role writes `{scope}/roleRequests/{uid}_{kind}`; approving it grants the role and closes the request, also in
 * the same commit.
 *
 * The places offered by [options] come from what exists: for whoever operates the app, all of them; for everyone else, the ones
 * that hang from their roles (the branches of their organization, the groups of their branch), up to [PLACES_MAX] of each.
 * Where a role can be requested comes from [myBranch]: the rules only accept it in a branch the person chose, or its organization.
 */
internal class FirestoreRoleGrants(
    private val firestore: FirestoreRest,
    private val session: SessionRepository,
    private val roles: RolesRepository,
    private val now: () -> Instant = { Clock.System.now() },
    private val random: Random = Random.Default,
    private val myBranch: MyBranchRepository? = null,
) : RoleGrants {
    private val placeNames = mutableMapOf("app/${RoleScope.APP_ID}" to AppIdentity.NAME)

    override suspend fun options(): List<GrantOption> {
        val mine = roles.roles()
        val specs = RoleCatalog.grantableBy(mine)
        if (specs.isEmpty()) return emptyList()
        val token = firestore.token() ?: return emptyList()
        // Each role separately: if one place could not be read, the other options still come out.
        return specs.flatMap { spec ->
            quietly {
                val places = if (mine.admin && RoleActors.ADMIN in spec.grantedBy) {
                    every(spec.scope, token)
                } else {
                    mine.held.filter { it.kind in spec.grantedBy }.flatMap { within(it, spec.scope, token) }
                }
                places.distinctBy { it.id }.map { GrantOption(spec.kind, it) }
            }.orEmpty()
        }
    }

    override suspend fun invite(option: GrantOption): Outcome<RoleInvite> {
        val user = session.currentUser.value ?: return failure(Texts.Common.Errors.signInFirst)
        val token = firestore.token() ?: return failure(Texts.Common.Errors.signInFirst)
        val expires = now() + RoleGrants.INVITE_DAYS.days
        return guarded {
            // Two attempts: if the code already existed (almost impossible), another one is drawn.
            repeat(2) {
                val code = newCode()
                val write = buildJsonObject {
                    putJsonObject("update") {
                        put("name", firestore.names + "invites/$code")
                        putJsonObject("fields") {
                            put("kind", str(option.kind))
                            put("scope", str(option.place.scope.collection))
                            put("scopeId", str(option.place.id))
                            option.place.fields().forEach { (k, v) -> put(k, str(v)) }
                            put("createdBy", str(user.id))
                            put("createdByName", str(user.name.take(NAME_MAX)))
                            put("expiresAt", time(expires))
                            put("usedBy", NULL)
                        }
                    }
                    putJsonObject("currentDocument") { put("exists", false) }
                    putJsonArray("updateTransforms") { add(serverTime("createdAt")) }
                }
                when (val status = firestore.tryCommit(listOf(write), token)) {
                    null -> return@guarded Outcome.Success(RoleInvite(code, option, expires))
                    CONFLICT -> Unit
                    FORBIDDEN -> return@guarded failure(Texts.Roles.Errors.cannotGiveThere)
                    else -> return@guarded failure(Texts.Roles.Errors.createFailedStatus(status))
                }
            }
            failure(Texts.Roles.Errors.createFailed)
        }
    }

    override suspend fun pending(): List<RoleInvite> {
        val user = session.currentUser.value ?: return emptyList()
        val token = firestore.token() ?: return emptyList()
        val query = buildJsonObject {
            putJsonObject("structuredQuery") {
                putJsonArray("from") { add(buildJsonObject { put("collectionId", "invites") }) }
                putJsonObject("where") {
                    putJsonObject("fieldFilter") {
                        putJsonObject("field") { put("fieldPath", "createdBy") }
                        put("op", "EQUAL")
                        put("value", str(user.id))
                    }
                }
                put("limit", PAGE)
            }
        }
        return quietly {
            firestore.documents(query, token).mapNotNull { doc ->
                val code = Firestore.idOf(doc) ?: return@mapNotNull null
                val f = doc["fields"] as? JsonObject ?: return@mapNotNull null
                val spec = f.string("kind")?.let { RoleCatalog.of(it) } ?: return@mapNotNull null
                val id = f.string("scopeId")?.takeIf { it.isNotEmpty() && f.string("scope") == spec.scope.collection } ?: return@mapNotNull null
                val expires = f.instant("expiresAt")?.takeIf { it > now() } ?: return@mapNotNull null
                if (f.string("usedBy") != null) return@mapNotNull null
                val organization = f.string("organization")?.takeIf { it.isNotEmpty() }
                val name = f.string("branchName")?.takeIf { spec.scope == RoleScope.BRANCH && it.isNotBlank() }
                    ?: nameOf(spec.scope.collection, id, token) ?: id
                val branch = f.string("branch")?.takeIf { spec.scope == RoleScope.GROUP && it.isNotEmpty() }?.let { BranchRef(it, it, organization) }
                RoleInvite(code, GrantOption(spec.kind, RolePlace(spec.scope, id, name, organization.takeIf { spec.scope != RoleScope.ORGANIZATION }, branch)), expires)
            }.sortedBy { it.expiresAt }
        }.orEmpty()
    }

    override suspend fun cancel(invite: RoleInvite): Outcome<Unit> {
        val token = firestore.token() ?: return failure(Texts.Common.Errors.signInFirst)
        // Deleting it: the rules only allow whoever created it (or whoever operates the app). If it is gone, it is no longer valid: no matter.
        val write = buildJsonObject { put("delete", firestore.names + "invites/${invite.code}") }
        return guarded {
            when (val status = firestore.tryCommit(listOf(write), token)) {
                null, NOT_FOUND -> Outcome.Success(Unit)
                FORBIDDEN -> failure(Texts.Roles.Errors.becauseForbidden(Texts.Roles.Errors.cancelFailed))
                else -> failure(Texts.Roles.Errors.becauseStatus(Texts.Roles.Errors.cancelFailed, status))
            }
        }
    }

    override suspend fun redeem(code: String): Outcome<RoleHolding> {
        val user = session.currentUser.value ?: return failure(Texts.Common.Errors.signInFirst)
        val token = firestore.token() ?: return failure(Texts.Common.Errors.signInFirst)
        val clean = RoleGrants.clean(code)
        if (clean.length < RoleGrants.CODE_LENGTH) return failure(Texts.Codes.length(RoleGrants.CODE_LENGTH))
        return guarded {
            val f = try {
                firestore.json("invites/$clean", token)["fields"] as? JsonObject ?: JsonObject(emptyMap())
            } catch (e: Exception) {
                if (FirestoreRest.statusOf(e) == NOT_FOUND) return@guarded failure(Texts.Codes.notFound)
                throw e
            }
            val kind = f.string("kind").orEmpty()
            if (kind == BETA) return@guarded failure(Texts.Roles.Errors.codeIsForAccess)
            val spec = RoleCatalog.of(kind) ?: return@guarded failure(Texts.Roles.Errors.unknownRole)
            val scope = f.string("scope").orEmpty()
            val scopeId = f.string("scopeId").orEmpty()
            when {
                scope != spec.scope.collection || scopeId.isEmpty() -> return@guarded failure(Texts.Roles.Errors.codeUseless)
                f.string("usedBy") != null -> return@guarded failure(Texts.Codes.used)
                f.instant("expiresAt")?.let { it <= now() } == true -> return@guarded failure(Texts.Codes.expired)
            }
            val place = PLACE_KEYS.mapNotNull { k -> f.string(k)?.takeIf { it.isNotEmpty() }?.let { k to it } }
            val writes = listOf(
                buildJsonObject {
                    putJsonObject("update") {
                        put("name", firestore.names + "$scope/$scopeId/roles/${user.id}_$kind")
                        putJsonObject("fields") {
                            put("uid", str(user.id))
                            put("kind", str(kind))
                            put("name", str(user.name.take(NAME_MAX).ifBlank { Texts.Common.noName }))
                            put("state", str("active"))
                            put("grantedBy", str(f.string("createdBy").orEmpty()))
                            f.string("createdByName")?.let { put("grantedByName", str(it)) }
                            put("grantedVia", str("code"))
                            put("invite", str(clean))
                            place.forEach { (k, v) -> put(k, str(v)) }
                            // Those that expire: the catalog's term (the rules accept up to months × 31 days).
                            if (spec.months > 0) put("expiresAt", time(now() + (spec.months * DAYS_PER_MONTH).days))
                        }
                    }
                    putJsonArray("updateTransforms") { add(serverTime("grantedAt")) }
                },
                buildJsonObject {
                    putJsonObject("update") {
                        put("name", firestore.names + "invites/$clean")
                        putJsonObject("fields") { put("usedBy", str(user.id)) }
                    }
                    putJsonObject("updateMask") { putJsonArray("fieldPaths") { add(JsonPrimitive("usedBy")) } }
                    putJsonArray("updateTransforms") { add(serverTime("usedAt")) }
                },
            )
            when (val status = firestore.tryCommit(writes, token, signalDenied = false)) {
                null -> {
                    roles.refresh()
                    val values = place.toMap()
                    val organization = values["organization"]
                    Outcome.Success(
                        RoleHolding(
                            kind = kind,
                            organization = organization,
                            branch = values["branch"]?.let { BranchRef(it, values["branchName"] ?: it, organization) },
                            group = values["group"],
                        ),
                    )
                }
                FORBIDDEN -> failure(Texts.Roles.Errors.redeemForbidden)
                else -> failure(Texts.Codes.failedStatus(status))
            }
        }
    }

    override suspend fun leave(holding: RoleHolding): Outcome<Unit> {
        val user = session.currentUser.value ?: return failure(Texts.Common.Errors.signInFirst)
        val spec = RoleCatalog.of(holding.kind) ?: return failure(Texts.Roles.Errors.roleGone)
        val scope = spec.scope
        val id = when (scope) {
            RoleScope.APP -> RoleScope.APP_ID
            RoleScope.ORGANIZATION -> holding.organization
            RoleScope.BRANCH -> holding.branch?.id
            RoleScope.GROUP -> holding.group
        } ?: return failure(Texts.Roles.Errors.roleWithoutPlace)
        // Those that require a handover: another person who holds it there currently is named; the rules check it.
        val remains = if (spec.handover) {
            members(RolePlace(scope, id, "")).firstOrNull { it.kind == holding.kind }?.uid ?: return failure(RoleGrants.NEEDS_HANDOVER)
        } else {
            null
        }
        return revoke("${scope.collection}/$id/roles/${user.id}_${holding.kind}", Texts.Roles.Errors.leaveFailed, remains).also {
            if (it is Outcome.Success) roles.refresh()
        }
    }

    override suspend fun members(place: RolePlace): List<RoleMember> {
        val me = session.currentUser.value?.id ?: return emptyList()
        val token = firestore.token() ?: return emptyList()
        val query = buildJsonObject {
            putJsonObject("structuredQuery") { putJsonArray("from") { add(buildJsonObject { put("collectionId", "roles") }) } }
        }
        return quietly {
            firestore.documents(query, token, parent = "${place.scope.collection}/${place.id}").mapNotNull { doc ->
                val f = doc["fields"] as? JsonObject ?: return@mapNotNull null
                val uid = f.string("uid")?.takeIf { it != me } ?: return@mapNotNull null
                val kind = f.string("kind")?.takeIf { RoleCatalog.of(it) != null } ?: return@mapNotNull null
                if (f.string("state") != "active" || f.instant("expiresAt")?.let { it <= now() } == true) return@mapNotNull null
                RoleMember(uid, f.string("name")?.takeIf { it.isNotBlank() } ?: Texts.Common.noName, kind, place)
            }.sortedBy { it.name.lowercase() }
        }.orEmpty()
    }

    override suspend fun remove(member: RoleMember): Outcome<Unit> =
        revoke("${member.place.scope.collection}/${member.place.id}/roles/${member.uid}_${member.kind}", Texts.Roles.Errors.removeFailed)

    override suspend fun changes(member: RoleMember): List<String> = RoleCatalog.changesFor(roles.roles(), member).map { it.kind }

    override suspend fun change(member: RoleMember, kind: String): Outcome<RoleMember> {
        val user = session.currentUser.value ?: return failure(Texts.Common.Errors.signInFirst)
        val token = firestore.token() ?: return failure(Texts.Common.Errors.signInFirst)
        val spec = RoleCatalog.of(kind)?.takeIf { it.scope == member.place.scope && kind != member.kind } ?: return failure(Texts.Roles.Errors.cannotChange)
        val base = "${member.place.scope.collection}/${member.place.id}/roles/${member.uid}_"
        // A single commit: the new one granted and the previous one revoked. The rules do not accept one without the other.
        val writes = listOf(
            buildJsonObject {
                putJsonObject("update") {
                    put("name", firestore.names + base + kind)
                    putJsonObject("fields") {
                        put("uid", str(member.uid))
                        put("kind", str(kind))
                        put("name", str(member.name.take(NAME_MAX).ifBlank { Texts.Common.noName }))
                        put("state", str("active"))
                        put("grantedBy", str(user.id))
                        user.name.take(NAME_MAX).takeIf { it.isNotBlank() }?.let { put("grantedByName", str(it)) }
                        put("grantedVia", str("change"))
                        put("replaces", str(member.kind))
                        member.place.fields().forEach { (k, v) -> put(k, str(v)) }
                        if (spec.months > 0) put("expiresAt", time(now() + (spec.months * DAYS_PER_MONTH).days))
                    }
                }
                putJsonArray("updateTransforms") { add(serverTime("grantedAt")) }
            },
            revokeWrite(base + member.kind, user.id, user.name),
        )
        return guarded {
            when (val status = firestore.tryCommit(writes, token)) {
                null -> Outcome.Success(member.copy(kind = kind))
                FORBIDDEN -> failure(Texts.Roles.Errors.becauseForbidden(Texts.Roles.Errors.changeFailed))
                NOT_FOUND -> failure(Texts.Roles.Errors.becauseGone(Texts.Roles.Errors.changeFailed))
                else -> failure(Texts.Roles.Errors.becauseStatus(Texts.Roles.Errors.changeFailed, status))
            }
        }
    }

    override suspend fun requestable(): List<GrantOption> {
        val mine = roles.roles()
        val main = myBranch?.current()
        if (mine.unreachable || main == null) return emptyList()
        val token = firestore.token() ?: return emptyList()
        val organization = main.organization?.takeIf { it.isNotEmpty() && RoleCatalog.all.any { spec -> spec.requestable && spec.scope == RoleScope.ORGANIZATION } }
        val where = (listOf(main) + myBranch.otherBranchesNow()).map { RoleScope.BRANCH to it.id } + listOfNotNull(organization?.let { RoleScope.ORGANIZATION to it })
        return where.mapAtOnce { (scope, id) ->
            // The place as it is on the server: the rules compare the request with it, not with what the phone remembers.
            val place = quietly { place(scope, firestore.json("${scope.collection}/$id", token)) }
            place?.let { RoleCatalog.requestableAt(mine, it).map { spec -> GrantOption(spec.kind, it) } }.orEmpty()
        }.flatten()
    }

    override suspend fun requests(): List<RoleRequest> {
        val user = session.currentUser.value ?: return emptyList()
        val token = firestore.token() ?: return emptyList()
        return quietly { requestsWhere(mapOf("uid" to user.id), token) }.orEmpty().sortedByDescending { it.createdAt }
    }

    override suspend fun request(option: GrantOption, note: String): Outcome<Unit> {
        val user = session.currentUser.value ?: return failure(Texts.Common.Errors.signInFirst)
        val token = firestore.token() ?: return failure(Texts.Common.Errors.signInFirst)
        // Written whole: of a previous request that was already answered, nothing remains.
        val write = buildJsonObject {
            putJsonObject("update") {
                put("name", firestore.names + requestPath(option.place, user.id, option.kind))
                putJsonObject("fields") {
                    put("uid", str(user.id))
                    put("kind", str(option.kind))
                    put("name", str(user.name.take(NAME_MAX).ifBlank { Texts.Common.noName }))
                    note.trim().take(RoleRequest.NOTE_MAX).takeIf { it.isNotEmpty() }?.let { put("note", str(it)) }
                    put("state", str(PENDING))
                    // The rules do not admit the branch's name here: whoever reviews it reads it from the branch.
                    option.place.fields().filterNot { (k, _) -> k == "branchName" }.forEach { (k, v) -> put(k, str(v)) }
                }
            }
            putJsonArray("updateTransforms") { add(serverTime("createdAt")) }
        }
        return guarded {
            when (val status = firestore.tryCommit(listOf(write), token, signalDenied = false)) {
                null -> Outcome.Success(Unit)
                FORBIDDEN -> failure(Texts.Roles.Errors.requestForbidden)
                else -> failure(Texts.Roles.Errors.becauseStatus(Texts.Roles.Errors.requestFailed, status))
            }
        }
    }

    override suspend fun withdraw(request: RoleRequest): Outcome<Unit> =
        answer(listOf(closing(request, WITHDRAWN)), Texts.Roles.Errors.withdrawFailed)

    override suspend fun toReview(options: List<GrantOption>): List<RoleRequest> {
        val mine = roles.roles()
        val me = session.currentUser.value?.id ?: return emptyList()
        val token = firestore.token() ?: return emptyList()
        val givable = options.filter { RoleCatalog.of(it.kind)?.requestable == true }
        if (givable.isEmpty()) return emptyList()
        val waiting = if (mine.admin) {
            // Whoever operates the app asks once for all of them; the others, place by place and role by role: that is how the rules
            // can tell they may see them.
            quietly { requestsWhere(mapOf("state" to PENDING), token) }.orEmpty()
        } else {
            givable.mapAtOnce { quietly { requestsWhere(mapOf("kind" to it.kind, "state" to PENDING), token, it.place) }.orEmpty() }.flatten()
        }
        return waiting.filter { it.uid != me && it.state == RoleRequestState.PENDING }.sortedBy { it.createdAt }
    }

    override suspend fun approve(request: RoleRequest): Outcome<Unit> {
        val user = session.currentUser.value ?: return failure(Texts.Common.Errors.signInFirst)
        val spec = RoleCatalog.of(request.kind) ?: return failure(Texts.Roles.Errors.roleGone)
        // A single commit: the role granted and the request closed. The rules do not accept one without the other.
        val role = buildJsonObject {
            putJsonObject("update") {
                put("name", firestore.names + "${request.place.scope.collection}/${request.place.id}/roles/${request.uid}_${request.kind}")
                putJsonObject("fields") {
                    put("uid", str(request.uid))
                    put("kind", str(request.kind))
                    put("name", str(request.name.take(NAME_MAX).ifBlank { Texts.Common.noName }))
                    put("state", str("active"))
                    put("grantedBy", str(user.id))
                    user.name.take(NAME_MAX).takeIf { it.isNotBlank() }?.let { put("grantedByName", str(it)) }
                    put("grantedVia", str("request"))
                    request.place.fields().forEach { (k, v) -> put(k, str(v)) }
                    if (spec.months > 0) put("expiresAt", time(now() + (spec.months * DAYS_PER_MONTH).days))
                }
            }
            putJsonArray("updateTransforms") { add(serverTime("grantedAt")) }
        }
        return answer(listOf(role, closing(request, APPROVED, user)), Texts.Roles.Errors.approveFailed)
    }

    override suspend fun reject(request: RoleRequest): Outcome<Unit> {
        val user = session.currentUser.value ?: return failure(Texts.Common.Errors.signInFirst)
        return answer(listOf(closing(request, REJECTED, user)), Texts.Roles.Errors.rejectFailed)
    }

    override suspend fun describe(holding: RoleHolding): String {
        val spec = RoleCatalog.of(holding.kind) ?: return holding.kind
        val token = firestore.token()
        val organization = holding.organizationId?.takeIf { spec.scope == RoleScope.ORGANIZATION }?.let { nameOf("organizations", it, token) }
        val group = holding.group?.takeIf { spec.scope == RoleScope.GROUP }?.let { nameOf("groups", it, token) }
        return spec.describe(organization = organization ?: holding.organizationId, branch = holding.branch?.name, group = group ?: holding.group)
    }

    private fun requestPath(place: RolePlace, uid: String, kind: String) = "${place.scope.collection}/${place.id}/roleRequests/${uid}_$kind"

    /** The write that leaves [request] in [state], decided by [by] (nobody: the person withdrew it). */
    private fun closing(request: RoleRequest, state: String, by: User? = null): JsonObject = buildJsonObject {
        val fields = buildJsonObject {
            put("state", str(state))
            by?.let { put("decidedBy", str(it.id)) }
            by?.name?.take(NAME_MAX)?.takeIf { it.isNotBlank() }?.let { put("decidedByName", str(it)) }
        }
        putJsonObject("update") {
            put("name", firestore.names + requestPath(request.place, request.uid, request.kind))
            put("fields", fields)
        }
        putJsonObject("updateMask") { put("fieldPaths", JsonArray(fields.keys.map(::JsonPrimitive))) }
        putJsonObject("currentDocument") { put("exists", true) }
        if (by != null) putJsonArray("updateTransforms") { add(serverTime("decidedAt")) }
    }

    /** Sends what answers a request ([writes], all or none). */
    private suspend fun answer(writes: List<JsonObject>, problem: String): Outcome<Unit> {
        val token = firestore.token() ?: return failure(Texts.Common.Errors.signInFirst)
        return guarded {
            when (val status = firestore.tryCommit(writes, token)) {
                null -> Outcome.Success(Unit)
                FORBIDDEN, NOT_FOUND -> failure(Texts.Roles.Errors.requestGone(problem))
                else -> failure(Texts.Roles.Errors.becauseStatus(problem, status))
            }
        }
    }

    /** The requests whose fields are [equal]: those of [place], or of every place (collection group indexes on `uid` and `state`). */
    private suspend fun requestsWhere(equal: Map<String, String>, token: String, place: RolePlace? = null): List<RoleRequest> {
        val query = buildJsonObject {
            putJsonObject("structuredQuery") {
                putJsonArray("from") {
                    add(buildJsonObject {
                        put("collectionId", "roleRequests")
                        if (place == null) put("allDescendants", true)
                    })
                }
                putJsonObject("where") {
                    putJsonObject("compositeFilter") {
                        put("op", "AND")
                        putJsonArray("filters") {
                            equal.forEach { (field, value) ->
                                add(buildJsonObject {
                                    putJsonObject("fieldFilter") {
                                        putJsonObject("field") { put("fieldPath", field) }
                                        put("op", "EQUAL")
                                        put("value", str(value))
                                    }
                                })
                            }
                        }
                    }
                }
                put("limit", PLACES_MAX)
            }
        }
        return firestore.documents(query, token, parent = place?.let { "${it.scope.collection}/${it.id}" }.orEmpty())
            .mapAtOnce { request(it, token, place) }.filterNotNull()
    }

    /** The request in [doc]; null if it is not one this version understands. Without a known [place], it is built from what the request says. */
    private suspend fun request(doc: JsonObject, token: String, place: RolePlace?): RoleRequest? {
        val f = doc["fields"] as? JsonObject ?: return null
        val uid = f.string("uid") ?: return null
        val spec = f.string("kind")?.let { RoleCatalog.of(it) } ?: return null
        val state = when (f.string("state")) {
            PENDING -> RoleRequestState.PENDING
            APPROVED -> RoleRequestState.APPROVED
            REJECTED -> RoleRequestState.REJECTED
            WITHDRAWN -> RoleRequestState.WITHDRAWN
            else -> return null
        }
        val where = place ?: run {
            val organization = f.string("organization")?.takeIf { it.isNotEmpty() }
            val id = when (spec.scope) {
                RoleScope.ORGANIZATION -> organization
                RoleScope.BRANCH -> f.string("branch")?.takeIf { it.isNotEmpty() }
                else -> null
            } ?: return null
            RolePlace(spec.scope, id, nameOf(spec.scope.collection, id, token) ?: id, organization.takeIf { spec.scope != RoleScope.ORGANIZATION })
        }
        return RoleRequest(
            uid = uid,
            name = f.string("name")?.takeIf { it.isNotBlank() } ?: Texts.Common.noName,
            kind = spec.kind,
            place = where,
            createdAt = f.instant("createdAt") ?: return null,
            note = f.string("note")?.takeIf { it.isNotBlank() },
            state = state,
            decidedAt = f.instant("decidedAt"),
        )
    }

    /** Marks the role at [path] as revoked by whoever holds the session (it is not deleted: who and when remain). */
    private suspend fun revoke(path: String, problem: String, remains: String? = null): Outcome<Unit> {
        val user = session.currentUser.value ?: return failure(Texts.Common.Errors.signInFirst)
        val token = firestore.token() ?: return failure(Texts.Common.Errors.signInFirst)
        val write = revokeWrite(path, user.id, user.name, remains)
        return guarded {
            when (val status = firestore.tryCommit(listOf(write), token)) {
                null -> Outcome.Success(Unit)
                FORBIDDEN -> failure(Texts.Roles.Errors.becauseForbidden(problem))
                NOT_FOUND -> failure(Texts.Roles.Errors.becauseGone(problem))
                else -> failure(Texts.Roles.Errors.becauseStatus(problem, status))
            }
        }
    }

    /** The write that marks the role at [path] as revoked by [uid]. */
    private fun revokeWrite(path: String, uid: String, name: String, remains: String? = null): JsonObject = buildJsonObject {
        putJsonObject("update") {
            put("name", firestore.names + path)
            putJsonObject("fields") {
                put("state", str("revoked"))
                put("revokedBy", str(uid))
                put("revokedByName", str(name.take(NAME_MAX)))
                if (remains != null) put("remains", str(remains))
            }
        }
        putJsonObject("updateMask") { put("fieldPaths", JsonArray((listOf("state", "revokedBy", "revokedByName") + listOfNotNull(remains?.let { "remains" })).map(::JsonPrimitive))) }
        putJsonObject("currentDocument") { put("exists", true) }
        putJsonArray("updateTransforms") { add(serverTime("revokedAt")) }
    }

    /** All the places of [scope] (for whoever operates the app), page by page up to [PLACES_MAX]. */
    private suspend fun every(scope: RoleScope, token: String): List<RolePlace> {
        if (scope == RoleScope.APP) return listOf(appPlace)
        val found = mutableListOf<RolePlace>()
        var next: String? = null
        do {
            val page = firestore.json("${scope.collection}?pageSize=$PLACES_PAGE" + next?.let { "&pageToken=${it.encodeURLParameter()}" }.orEmpty(), token)
            (page["documents"] as? JsonArray).orEmpty().mapNotNullTo(found) { (it as? JsonObject)?.let { doc -> place(scope, doc) } }
            next = page["nextPageToken"]?.jsonPrimitive?.contentOrNull?.ifEmpty { null }
        } while (next != null && found.size < PLACES_MAX)
        return found.take(PLACES_MAX)
    }

    /** The places of [scope] that hang from the role [holding] (itself if it is of that scope). */
    private suspend fun within(holding: RoleHolding, scope: RoleScope, token: String): List<RolePlace> {
        val own = RoleCatalog.of(holding.kind)?.scope ?: return emptyList()
        return when {
            // An app role counts everywhere: every place of that scope.
            own == RoleScope.APP -> every(scope, token)
            own == RoleScope.BRANCH && scope == RoleScope.BRANCH ->
                listOfNotNull(holding.branch?.let { RolePlace(RoleScope.BRANCH, it.id, it.name, it.organization) })
            own == scope -> {
                val id = (if (scope == RoleScope.ORGANIZATION) holding.organization else holding.group) ?: return emptyList()
                listOfNotNull(place(scope, firestore.json("${scope.collection}/$id", token)))
            }
            own == RoleScope.ORGANIZATION -> children(scope, "organization", holding.organization ?: return emptyList(), token)
            own == RoleScope.BRANCH && scope == RoleScope.GROUP -> children(scope, "branch", holding.branch?.id ?: return emptyList(), token)
            else -> emptyList()
        }
    }

    private suspend fun children(scope: RoleScope, field: String, value: String, token: String): List<RolePlace> {
        val query = buildJsonObject {
            putJsonObject("structuredQuery") {
                putJsonArray("from") { add(buildJsonObject { put("collectionId", scope.collection) }) }
                putJsonObject("where") {
                    putJsonObject("fieldFilter") {
                        putJsonObject("field") { put("fieldPath", field) }
                        put("op", "EQUAL")
                        put("value", str(value))
                    }
                }
                put("limit", PLACES_MAX)
            }
        }
        return firestore.documents(query, token).mapNotNull { place(scope, it) }.sortedBy { it.name.lowercase() }
    }

    private fun place(scope: RoleScope, doc: JsonObject): RolePlace? {
        val id = Firestore.idOf(doc) ?: return null
        val f = doc["fields"] as? JsonObject ?: JsonObject(emptyMap())
        val name = f.string("name")?.takeIf { it.isNotBlank() } ?: id
        placeNames["${scope.collection}/$id"] = name
        val organization = f.string("organization")?.takeIf { it.isNotEmpty() }
        return when (scope) {
            RoleScope.APP -> appPlace
            RoleScope.ORGANIZATION -> RolePlace(scope, id, name)
            RoleScope.BRANCH -> RolePlace(scope, id, name, organization)
            RoleScope.GROUP -> RolePlace(scope, id, name, organization, f.string("branch")?.takeIf { it.isNotEmpty() }?.let { BranchRef(it, it, organization) })
        }
    }

    private suspend fun nameOf(collection: String, id: String, token: String?): String? =
        placeNames["$collection/$id"] ?: quietly {
            (firestore.json("$collection/$id", token)["fields"] as? JsonObject)?.string("name")?.takeIf { it.isNotBlank() }
        }?.also { placeNames["$collection/$id"] = it }

    private fun newCode(): String = (1..RoleGrants.CODE_LENGTH).map { RoleGrants.CODE_ALPHABET[random.nextInt(RoleGrants.CODE_ALPHABET.length)] }.joinToString("")

    private fun failure(message: String) = Outcome.Failure(AppError.Unknown(IllegalStateException(message)))

    /** What fails because of the network is reported as "offline"; cancelling is not a failure. */
    private suspend fun <T> guarded(block: suspend () -> Outcome<T>): Outcome<T> = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Outcome.Failure(AppError.Network)
    }

    private suspend fun <T> quietly(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    private companion object {
        const val BETA = "beta"
        const val NAME_MAX = 100
        const val PAGE = 50

        /** The places of each kind that are offered at most, and how many are read at a time. */
        const val PLACES_MAX = 500
        const val PLACES_PAGE = 250

        // How a request stands, as the rules write it.
        const val PENDING = "pending"
        const val APPROVED = "approved"
        const val REJECTED = "rejected"
        const val WITHDRAWN = "cancelled"
        const val DAYS_PER_MONTH = 30
        const val FORBIDDEN = 403
        const val NOT_FOUND = 404
        const val CONFLICT = 409
        val PLACE_KEYS = listOf("organization", "branch", "branchName", "group")
        val appPlace: RolePlace get() = RolePlace(RoleScope.APP, RoleScope.APP_ID, AppIdentity.NAME)
    }
}

/** The Firestore collection for each scope. */
internal val RoleScope.collection: String
    get() = when (this) {
        RoleScope.APP -> "app"
        RoleScope.ORGANIZATION -> "organizations"
        RoleScope.BRANCH -> "branches"
        RoleScope.GROUP -> "groups"
    }

/** The place fields a code or a role carries in [this] (only those that apply). */
internal fun RolePlace.fields(): List<Pair<String, String>> = when (scope) {
    RoleScope.APP -> emptyList()
    RoleScope.ORGANIZATION -> listOf("organization" to id)
    RoleScope.BRANCH -> listOfNotNull(organization?.let { "organization" to it }, "branch" to id, "branchName" to name)
    RoleScope.GROUP -> listOfNotNull(
        (organization ?: branch?.organization)?.let { "organization" to it },
        branch?.let { "branch" to it.id },
        "group" to id,
    )
}
