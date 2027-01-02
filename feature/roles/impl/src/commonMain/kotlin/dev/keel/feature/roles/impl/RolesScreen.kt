package dev.keel.feature.roles.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.keel.feature.roles.api.MyRole
import dev.keel.feature.roles.api.RolesActions
import dev.keel.feature.roles.api.RolesDesign
import dev.keel.feature.roles.api.RolesState
import dev.keel.foundation.common.AppIdentity
import dev.keel.foundation.common.Texts
import dev.keel.foundation.domain.RoleGrants
import dev.keel.foundation.domain.RoleInvite
import dev.keel.foundation.navigation.screenDesign
import dev.keel.foundation.share.rememberSharer
import dev.zacsweers.metrox.viewmodel.metroViewModel

/** What Profile › My roles does, without drawing it: it hands it all to the project's [RolesDesign] or, without one, to [RolesContent]. */
@Composable
internal fun RolesScreen(onBack: () -> Unit, onChooseBranch: (() -> Unit)? = null, viewModel: RolesViewModel = metroViewModel()) {
    val uiState by viewModel.state.collectAsStateWithLifecycle()
    val sharer = rememberSharer()
    val state = uiState.toRolesState()
    val actions = RolesActions(
        onBack = onBack,
        onCode = viewModel::onCode,
        onRedeem = viewModel::redeem,
        onInvite = viewModel::invite,
        onChoose = { role -> uiState.held(role)?.let(viewModel::choose) },
        onLeave = { role -> uiState.held(role)?.let(viewModel::leave) },
        onRemove = viewModel::remove,
        onChange = viewModel::change,
        onCancel = viewModel::cancel,
        onRequest = viewModel::request,
        onWithdraw = viewModel::withdraw,
        onChooseBranch = onChooseBranch,
        onApprove = viewModel::approve,
        onReject = viewModel::reject,
        onShare = { invite -> sharer.shareText(inviteMessage(invite), Texts.Roles.shareCode) },
        onInviteShown = viewModel::inviteShown,
        onMessageShown = viewModel::messageShown,
    )
    val design = screenDesign<RolesDesign>()
    if (design != null) design.Content(state, actions) else RolesContent(state, actions)
}

internal fun RolesUiState.toRolesState() = RolesState(
    loading = loading,
    unreachable = unreachable,
    // With only one there is nothing to choose, so neither is there anything to say about where they are.
    mine = held.map { MyRole(it.holding, it.text, it.abilities, here = held.size > 1 && it.holding == active) },
    pending = pending,
    options = options,
    members = members,
    changes = changes,
    asks = asks,
    branchMissing = branchMissing,
    toReview = toReview,
    code = code,
    codeError = codeError,
    busy = busy,
    invite = invite,
    message = message,
)

private fun RolesUiState.held(role: MyRole): HeldRole? = held.firstOrNull { it.holding == role.holding }

/** What is sent when sharing a code: what it is, the code and until when it works. */
internal fun inviteMessage(invite: RoleInvite): String {
    return Texts.Roles.shareMessage(invite.option.kind.roleName(), invite.option.place.name, AppIdentity.NAME, invite.code, RoleGrants.INVITE_DAYS)
}
