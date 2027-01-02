package dev.keel.feature.roles.impl

import dev.keel.feature.roles.api.RoleAsk
import dev.keel.foundation.domain.ActiveRole
import dev.keel.foundation.common.Texts
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.designsystem.component.defaultMessage
import dev.keel.foundation.domain.GrantOption
import dev.keel.foundation.domain.RoleCatalog
import dev.keel.foundation.domain.RoleGrants
import dev.keel.foundation.domain.RoleHolding
import dev.keel.foundation.domain.RoleInvite
import dev.keel.foundation.domain.MyBranchRepository
import dev.keel.foundation.domain.RoleMember
import dev.keel.foundation.domain.RoleRequest
import dev.keel.foundation.domain.RoleRequestState
import dev.keel.foundation.domain.Roles
import dev.keel.foundation.domain.covers
import dev.keel.foundation.domain.grantableBy
import dev.keel.foundation.domain.mapAtOnce
import dev.keel.foundation.domain.RolesRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock

/** A role of the person, ready to be read: "Owner of Acme" and what it allows them. */
data class HeldRole(val holding: RoleHolding, val text: String, val abilities: List<String>)

data class RolesUiState(
    val loading: Boolean = true,
    /** They could not be checked (no network): that is not the same as having none. */
    val unreachable: Boolean = false,
    val held: List<HeldRole> = emptyList(),
    /** Which of theirs they are in ([ActiveRole]); it only matters with more than one. */
    val active: RoleHolding? = null,
    /** The codes they created and nobody has redeemed. */
    val pending: List<RoleInvite> = emptyList(),
    /** What the person can give; empty if nothing (then that part does not show). */
    val options: List<GrantOption> = emptyList(),
    val members: List<RoleMember> = emptyList(),
    /** Whom they can change the role of, and to which. Whoever does not appear here has no "Change". */
    val changes: Map<RoleMember, List<String>> = emptyMap(),
    /** What they can request, and what they requested. */
    val asks: List<RoleAsk> = emptyList(),
    /** There are roles to request, but they have not chosen a branch. */
    val branchMissing: Boolean = false,
    /** What others requested and the person can answer. */
    val toReview: List<RoleRequest> = emptyList(),
    val code: String = "",
    val codeError: String? = null,
    /** Something is on its way (redeeming, creating, removing): the buttons wait. */
    val busy: Boolean = false,
    /** The code just created, to pass it on. */
    val invite: RoleInvite? = null,
    /** The latest thing that happened, good or bad, to say it once. */
    val message: String? = null,
)

/**
 * Profile › My roles: what the person has, redeem a code, request a role in their branch and, if any of their roles lets them
 * give others, answer who requests one, create codes, change someone's role and remove whoever no longer belongs. Everything goes through [RoleGrants]; the server rules decide.
 */
@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class RolesViewModel(
    private val roles: RolesRepository,
    private val grants: RoleGrants,
    private val activeRole: ActiveRole,
    private val myBranch: MyBranchRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(RolesUiState())
    val state: StateFlow<RolesUiState> = _state.asStateFlow()

    /** Opening the screen shows things as they arrive; whatever the person does meanwhile waits for it, so that it does not undo it. */
    private val opening = viewModelScope.launch { load() }

    init {
        // Back from choosing their branch: what they can request is another thing.
        viewModelScope.launch {
            combine(myBranch.selected, myBranch.otherBranches) { main, others -> main to others }
                .distinctUntilChanged().drop(1).collect {
                    opening.join()
                    loadAsks(roles.roles())
                }
        }
    }

    fun onCode(value: String) = _state.update { it.copy(code = RoleGrants.clean(value).take(MAX_CODE), codeError = null) }

    fun redeem() {
        val code = state.value.code
        if (code.length < RoleGrants.CODE_LENGTH) {
            _state.update { it.copy(codeError = Texts.Codes.length(RoleGrants.CODE_LENGTH)) }
            return
        }
        act {
            when (val result = grants.redeem(code)) {
                is Outcome.Success -> {
                    val text = grants.describe(result.value)
                    _state.update { it.copy(code = "", message = Texts.Roles.nowYouAre(text)) }
                    load()
                }
                is Outcome.Failure -> _state.update { it.copy(codeError = result.error.text()) }
            }
        }
    }

    fun invite(option: GrantOption) = act {
        when (val result = grants.invite(option)) {
            is Outcome.Success -> _state.update { it.copy(invite = result.value, pending = (it.pending + result.value).sortedBy { p -> p.expiresAt }) }
            is Outcome.Failure -> say(result.error.text())
        }
    }

    fun leave(role: HeldRole) = act {
        when (val result = grants.leave(role.holding)) {
            is Outcome.Success -> {
                say(Texts.Roles.youLeft(role.text))
                load()
            }
            is Outcome.Failure -> say(result.error.text())
        }
    }

    fun remove(member: RoleMember) = act {
        when (val result = grants.remove(member)) {
            is Outcome.Success -> {
                _state.update { s -> s.copy(members = s.members - member, changes = s.changes - member, message = Texts.Roles.memberRemoved(member.name)) }
            }
            is Outcome.Failure -> say(result.error.text())
        }
    }

    /** Changes [member]'s role to [kind], right there. */
    fun change(member: RoleMember, kind: String) = act {
        when (val result = grants.change(member, kind)) {
            is Outcome.Success -> {
                val changed = result.value
                val next = grants.changes(changed)
                _state.update { s ->
                    s.copy(
                        members = s.members.map { if (it == member) changed else it },
                        changes = if (next.isEmpty()) s.changes - member else s.changes - member + (changed to next),
                        message = Texts.Roles.memberChanged(member.name, RoleCatalog.of(kind)?.name ?: kind),
                    )
                }
            }
            is Outcome.Failure -> say(result.error.text())
        }
    }

    /** Chooses which of their roles they are in; the app remembers it. */
    fun choose(role: HeldRole) {
        if (role.holding == state.value.active) return
        activeRole.choose(role.holding)
        _state.update { it.copy(active = role.holding, message = Texts.Roles.nowAt(role.text)) }
    }

    fun cancel(invite: RoleInvite) = act {
        when (val result = grants.cancel(invite)) {
            is Outcome.Success -> _state.update { s -> s.copy(pending = s.pending - invite, message = Texts.Roles.codeCancelled) }
            is Outcome.Failure -> say(result.error.text())
        }
    }

    /** Requests the role of [ask], with a [note] for whoever reviews it. */
    fun request(ask: RoleAsk, note: String) = act {
        when (val result = grants.request(GrantOption(ask.kind, ask.place), note)) {
            is Outcome.Success -> say(Texts.Roles.Request.sent)
            is Outcome.Failure -> {
                say(result.error.text())
                // Without a network there is nothing newer to show.
                if (result.error == AppError.Network) return@act
            }
        }
        loadAsks(roles.roles())
    }

    fun withdraw(ask: RoleAsk) {
        val request = ask.request ?: return
        act {
            when (val result = grants.withdraw(request)) {
                is Outcome.Success -> say(Texts.Roles.Request.withdrawDone)
                is Outcome.Failure -> {
                    say(result.error.text())
                    if (result.error == AppError.Network) return@act
                }
            }
            // Also if it failed: it may have just been answered.
            loadAsks(roles.roles())
        }
    }

    /** Gives whoever asked the role they requested. */
    fun approve(request: RoleRequest) = act {
        when (val result = grants.approve(request)) {
            is Outcome.Success -> {
                val member = RoleMember(request.uid, request.name, request.kind, request.place)
                val next = grants.changes(member)
                _state.update { s ->
                    s.copy(
                        toReview = s.toReview - request,
                        members = s.members.filterNot { it.uid == member.uid && it.kind == member.kind && it.place.id == member.place.id } + member,
                        changes = if (next.isEmpty()) s.changes else s.changes + (member to next),
                        message = Texts.Roles.memberChanged(member.name, RoleCatalog.of(member.kind)?.name ?: member.kind),
                    )
                }
            }
            is Outcome.Failure -> failedToAnswer(result.error)
        }
    }

    fun reject(request: RoleRequest) = act {
        when (val result = grants.reject(request)) {
            is Outcome.Success -> _state.update { it.copy(toReview = it.toReview - request, message = Texts.Roles.Review.rejectDone(request.name)) }
            is Outcome.Failure -> failedToAnswer(result.error)
        }
    }

    /** Someone else may have answered it, or the person withdrew it: the list is asked for again. */
    private suspend fun failedToAnswer(error: AppError) {
        say(error.text())
        if (error == AppError.Network) return
        val waiting = grants.toReview(state.value.options)
        _state.update { it.copy(toReview = waiting) }
    }

    fun inviteShown() = _state.update { it.copy(invite = null) }

    fun messageShown() = _state.update { it.copy(message = null) }

    private suspend fun load() {
        val mine = roles.roles()
        showHeld(mine)
        loadAsks(mine)
        // Everyday things first; giving the one that is not allowed without handover (passing the organization to someone) is rare: last.
        val options = grants.options().sortedBy { RoleCatalog.of(it.kind)?.handover == true }
        // First what waits for the person; who has roles is one question per place, and with many it takes longer.
        val waiting = if (options.isEmpty()) emptyList() else grants.toReview(options)
        _state.update { it.copy(options = options, toReview = waiting) }
        val members = options.map { it.place }.distinct().mapAtOnce { grants.members(it) }.flatten()
        val changes = members.mapNotNull { m -> grants.changes(m).takeIf { it.isNotEmpty() }?.let { m to it } }.toMap()
        val pending = if (options.isEmpty()) emptyList() else grants.pending()
        _state.update { it.copy(members = members, changes = changes, pending = pending) }
    }

    private suspend fun showHeld(mine: Roles) {
        val held = mine.held.map { h -> HeldRole(h, grants.describe(h), RoleCatalog.of(h.kind)?.abilities.orEmpty()) }
        _state.update { it.copy(loading = false, unreachable = mine.unreachable, held = held, active = activeRole.of(mine)) }
    }

    /** What the person can request and what they already did, with their roles [known]. */
    private suspend fun loadAsks(known: Roles) {
        val requests = grants.requests()
        // Approved and not among their roles: the phone remembers the ones from before (they are kept for hours).
        val stale = requests.any { r -> r.state == RoleRequestState.APPROVED && known.held.none { it.kind == r.kind && it.covers(r.place) } }
        val mine = if (stale) roles.refresh().also { showHeld(it) } else known
        val now = Clock.System.now()
        val open = grants.requestable().map { option ->
            val last = requests.firstOrNull { it.kind == option.kind && it.place.id == option.place.id }
            RoleAsk(option.kind, option.place, last, last?.againAt?.takeIf { it >= now })
        }
        // One that waits stays in sight even if they changed branches: it can still be approved.
        val elsewhere = requests.filter { r -> r.state == RoleRequestState.PENDING && open.none { it.request == r } }.map { RoleAsk(it.kind, it.place, it) }
        val nobodyGivesIt = RoleCatalog.all.any { it.requestable } && RoleCatalog.grantableBy(mine).none { it.requestable }
        _state.update {
            it.copy(asks = open + elsewhere, branchMissing = open.isEmpty() && !mine.unreachable && nobodyGivesIt && myBranch.current() == null)
        }
    }

    private fun say(message: String) = _state.update { it.copy(message = message) }

    /** One thing at a time: while something is on its way, the rest waits. */
    private fun act(block: suspend () -> Unit) {
        if (state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                opening.join()
                block()
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    /** What the repository said, if it said anything; otherwise the usual message for that error. */
    private fun AppError.text(): String = (this as? AppError.Unknown)?.cause?.message?.takeIf { it.isNotBlank() } ?: defaultMessage()

    private companion object {
        const val MAX_CODE = 16
    }
}
