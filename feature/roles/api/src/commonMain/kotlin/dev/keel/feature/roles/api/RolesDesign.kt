package dev.keel.feature.roles.api

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import dev.keel.foundation.domain.GrantOption
import dev.keel.foundation.domain.RoleHolding
import dev.keel.foundation.domain.RoleInvite
import dev.keel.foundation.domain.RoleMember
import dev.keel.foundation.navigation.ScreenDesign

/**
 * How Profile › My roles is drawn, when a project does not want the base's screen (a [ScreenDesign]). Who can give what, the
 * codes, the changes and what the server allows stay in the base.
 *
 * What a role is called comes from `RoleCatalog.of(kind)`. Leaving a role, removing someone, changing their role and
 * cancelling a code happen right away: the design asks first.
 */
fun interface RolesDesign : ScreenDesign {
    override val screen get() = RolesDesign::class

    @Composable
    fun Content(state: RolesState, actions: RolesActions)
}

/** One of the person's roles: "Owner of Acme", what it allows them and, with several, whether it is the one they are in. */
@Immutable
data class MyRole(val holding: RoleHolding, val text: String, val abilities: List<String> = emptyList(), val here: Boolean = false)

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
}
