package dev.keel.feature.roles.api

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import dev.keel.foundation.domain.GrantOption
import dev.keel.foundation.domain.RoleHolding
import dev.keel.foundation.domain.RoleInvite
import dev.keel.foundation.domain.RoleMember
import dev.keel.foundation.domain.RolePlace
import dev.keel.foundation.domain.RoleRequest
import dev.keel.foundation.domain.RoleRequestState
import dev.keel.foundation.navigation.ScreenDesign
import kotlin.time.Instant

/**
 * How Profile › My roles is drawn, when a project does not want the base's screen (a [ScreenDesign]). Who can give what, the
 * codes, the changes and what the server allows stay in the base.
 *
 * What a role is called comes from `RoleCatalog.of(kind)`. Leaving a role, removing someone, changing their role and
 * cancelling a code happen right away, and so do withdrawing a request and rejecting someone's: the design asks first.
 */
fun interface RolesDesign : ScreenDesign {
    override val screen get() = RolesDesign::class

    @Composable
    fun Content(state: RolesState, actions: RolesActions)
}

/** One of the person's roles: "Owner of Acme", what it allows them and, with several, whether it is the one they are in. */
@Immutable
data class MyRole(val holding: RoleHolding, val text: String, val abilities: List<String> = emptyList(), val here: Boolean = false)

/**
 * A role the person can request, or already did: [request] says how it went (null: never requested) and [againAt], from when
 * they can request it again, if they still have to wait.
 */
@Immutable
data class RoleAsk(val kind: String, val place: RolePlace, val request: RoleRequest? = null, val againAt: Instant? = null) {
    /** It waits for an answer: it can be withdrawn. */
    val pending: Boolean get() = request?.state == RoleRequestState.PENDING

    /** It can be requested now. */
    val open: Boolean get() = !pending && againAt == null
}

/** What there is to show. */
@Immutable
data class RolesState(
    val loading: Boolean = true,
    /** They could not be checked (no network): that is not the same as having none. */
    val unreachable: Boolean = false,
    /** With more than one, the person chooses where they are ([RolesActions.onChoose]). */
    val mine: List<MyRole> = emptyList(),
    /** The codes they created and nobody has redeemed. */
    val pending: List<RoleInvite> = emptyList(),
    /** What the person can give; empty if nothing (then that part does not show). */
    val options: List<GrantOption> = emptyList(),
    val members: List<RoleMember> = emptyList(),
    /** Whom they can change the role of, and to which. Whoever does not appear here has no "Change". */
    val changes: Map<RoleMember, List<String>> = emptyMap(),
    /** What they can request, and what they requested and waits for an answer. Empty if nothing (then that part does not show). */
    val asks: List<RoleAsk> = emptyList(),
    /** There are roles to request, but they have not chosen a branch ([RolesActions.onChooseBranch]). */
    val branchMissing: Boolean = false,
    /** What others requested and the person can answer, the oldest first. */
    val toReview: List<RoleRequest> = emptyList(),
    val code: String = "",
    val codeError: String? = null,
    /** Something is on its way (redeeming, creating, removing): the buttons wait. */
    val busy: Boolean = false,
    /** The code just created, to pass it on; until [RolesActions.onInviteShown]. */
    val invite: RoleInvite? = null,
    /** The latest thing that happened, good or bad, already in their language; until [RolesActions.onMessageShown]. */
    val message: String? = null,
)

/** What the person can do. */
@Immutable
class RolesActions(
    val onBack: () -> Unit,
    /** They write a code someone gave them. */
    val onCode: (String) -> Unit,
    val onRedeem: () -> Unit,
    /** Create a code to give that role. */
    val onInvite: (GrantOption) -> Unit,
    /** Which of their roles they are in from now on. */
    val onChoose: (MyRole) -> Unit,
    val onLeave: (MyRole) -> Unit,
    val onRemove: (RoleMember) -> Unit,
    /** Change someone's role to another of [RolesState.changes]. */
    val onChange: (RoleMember, String) -> Unit,
    val onCancel: (RoleInvite) -> Unit,
    /** Request a role, with a note for whoever reviews it (empty: none; up to `RoleRequest.NOTE_MAX` characters). */
    val onRequest: (RoleAsk, String) -> Unit,
    val onWithdraw: (RoleAsk) -> Unit,
    /** Choose their branch; null if the app does not ask for one. */
    val onChooseBranch: (() -> Unit)?,
    /** Give whoever asked the role they requested. */
    val onApprove: (RoleRequest) -> Unit,
    val onReject: (RoleRequest) -> Unit,
    /** Pass the code on through the phone's share menu. */
    val onShare: (RoleInvite) -> Unit,
    val onInviteShown: () -> Unit,
    val onMessageShown: () -> Unit,
)

/** The ids the base's tests look for (`Modifier.testTag`), also in a project's own design. */
object RolesTags {
    const val CODE = "roles.code"
    const val REDEEM = "roles.redeem"
    const val CODE_CREATED = "roles.code-created"
    const val REQUEST = "roles.request"
    const val WITHDRAW = "roles.withdraw"
    const val CHOOSE_BRANCH = "roles.choose-branch"
    const val APPROVE = "roles.approve"
    const val REJECT = "roles.reject"
}
