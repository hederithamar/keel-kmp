package dev.keel.feature.roles.impl

import kotlin.time.Instant
import kotlin.time.Clock
import dev.keel.foundation.common.Texts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.keel.feature.roles.api.MyRole
import dev.keel.feature.roles.api.RolesActions
import dev.keel.feature.roles.api.RolesState
import dev.keel.feature.roles.api.RolesTags
import dev.keel.foundation.designsystem.component.KeelButton
import dev.keel.foundation.designsystem.component.KeelDialog
import dev.keel.foundation.designsystem.component.KeelDivider
import dev.keel.foundation.designsystem.component.KeelListRow
import dev.keel.foundation.designsystem.component.KeelPanel
import dev.keel.foundation.designsystem.component.KeelTextField
import dev.keel.foundation.designsystem.component.KeelTopBar
import dev.keel.foundation.designsystem.layout.contentWidth
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.model.TextFieldModel
import dev.keel.foundation.designsystem.model.TextFieldType
import dev.keel.foundation.designsystem.model.TopBarModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.domain.GrantOption
import dev.keel.foundation.domain.RoleCatalog
import dev.keel.foundation.domain.RoleGrants
import dev.keel.foundation.domain.RoleInvite
import dev.keel.foundation.domain.RoleMember

/** The base's My roles. A project can bring its own (`RolesDesign`). */
@Composable
internal fun RolesContent(state: RolesState, actions: RolesActions) {
    val snackbar = remember { SnackbarHostState() }
    var leaving by remember { mutableStateOf<MyRole?>(null) }
    var removing by remember { mutableStateOf<RoleMember?>(null) }
    var changing by remember { mutableStateOf<RoleMember?>(null) }
    var cancelling by remember { mutableStateOf<RoleInvite?>(null) }
    val currentActions by rememberUpdatedState(actions)

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            currentActions.onMessageShown()
        }
    }

    Scaffold(
        topBar = { KeelTopBar(TopBarModel(title = Texts.Roles.title, showBack = true), onBack = actions.onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = KeelTheme.colors.background.color,
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().contentWidth().testTag("roles.list"),
            contentPadding = PaddingValues(
                start = Spacing.m,
                end = Spacing.m,
                top = padding.calculateTopPadding() + Spacing.m,
                bottom = padding.calculateBottomPadding() + Spacing.l,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            item(key = "tuyas-titulo") { SectionTitle(Texts.Roles.yours) }
            item(key = "tuyas") { HeldRoles(state, onChoose = actions.onChoose, onLeave = { leaving = it }) }
            item(key = "canjear-titulo") { SectionTitle(Texts.Roles.redeemTitle) }
            item(key = "canjear") { RedeemCode(state, actions.onCode, actions.onRedeem) }
            if (state.options.isNotEmpty()) {
                item(key = "dar-titulo") { SectionTitle(Texts.Roles.giveTitle) }
                item(key = "dar") { GrantOptions(state, actions.onInvite) }
            }
            if (state.pending.isNotEmpty()) {
                item(key = "pendientes-titulo") { SectionTitle(Texts.Roles.pendingTitle) }
                item(key = "pendientes") { PendingCodes(state, onCancel = { cancelling = it }) }
            }
            if (state.members.isNotEmpty()) {
                item(key = "personas-titulo") { SectionTitle(Texts.Roles.whoHasRoles) }
                item(key = "personas") { Members(state, onRemove = { removing = it }, onChange = { changing = it }) }
            }
        }
    }

    leaving?.let { role ->
        KeelDialog(
            onDismiss = { leaving = null },
            title = Texts.Roles.Leave.title,
            text = Texts.Roles.Leave.text(role.text),
            confirmLabel = Texts.Roles.Leave.confirm,
            dismissLabel = Texts.Common.cancel,
            destructive = true,
            onConfirm = {
                leaving = null
                actions.onLeave(role)
            },
        )
    }
    removing?.let { member ->
        KeelDialog(
            onDismiss = { removing = null },
            title = Texts.Roles.Remove.title(member.name),
            text = Texts.Roles.Remove.text(member.kind.roleName(), member.place.name),
            confirmLabel = Texts.Roles.Remove.confirm,
            dismissLabel = Texts.Common.cancel,
            destructive = true,
            onConfirm = {
                removing = null
                actions.onRemove(member)
            },
        )
    }
    changing?.let { member ->
        ChangeDialog(
            member = member,
            kinds = state.changes[member].orEmpty(),
            onDismiss = { changing = null },
            onConfirm = { kind ->
                changing = null
                actions.onChange(member, kind)
            },
        )
    }
    cancelling?.let { invite ->
        KeelDialog(
            onDismiss = { cancelling = null },
            title = Texts.Roles.Cancel.title,
            text = Texts.Roles.Cancel.text,
            confirmLabel = Texts.Roles.Cancel.confirm,
            dismissLabel = Texts.Roles.Cancel.keep,
            destructive = true,
            onConfirm = {
                cancelling = null
                actions.onCancel(invite)
            },
        )
    }
    state.invite?.let { InviteDialog(it, onDismiss = actions.onInviteShown, onShare = actions.onShare) }
}

/** What the person holds, or why nothing is shown. */
@Composable
private fun HeldRoles(state: RolesState, onChoose: (MyRole) -> Unit, onLeave: (MyRole) -> Unit) {
    // With only one there is nothing to choose: the active place is only offered to whoever has several.
    val several = state.mine.size > 1
    when {
        state.loading -> Note(Texts.Roles.loading)
        state.unreachable -> Note(Texts.Roles.unreachable)
        state.mine.isEmpty() -> Note(Texts.Roles.none)
        else -> Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            if (several) Note(Texts.Roles.chooseWhere)
            KeelPanel {
            state.mine.forEachIndexed { i, role ->
                if (i > 0) KeelDivider()
                KeelListRow(
                    title = role.text,
                    subtitle = heldSubtitle(role),
                    onClick = if (several) ({ onChoose(role) }) else null,
                    modifier = Modifier.testTag(if (role.here) "roles.active" else "roles.yours"),
                    trailing = {
                        TextButton(onClick = { onLeave(role) }, enabled = !state.busy, modifier = Modifier.testTag("roles.leave")) { Text(Texts.Roles.leaveAction) }
                    },
                )
            }
            }
        }
    }
}

/** What the role allows and, if it is the one they are in, it says so first. */
internal fun heldSubtitle(role: MyRole): String? =
    (listOfNotNull(Texts.Roles.youAreHere.takeIf { role.here }) + role.abilities).takeIf { it.isNotEmpty() }?.joinToString(" · ")

/** The codes the person gave and nobody has redeemed: to remember who is still missing, or to cancel one. */
@Composable
private fun PendingCodes(state: RolesState, onCancel: (RoleInvite) -> Unit) {
    KeelPanel {
        state.pending.forEachIndexed { i, invite ->
            if (i > 0) KeelDivider()
            KeelListRow(
                title = Texts.Roles.pendingRow(invite.option.kind.roleName(), invite.option.place.name),
                subtitle = pendingDetail(invite, Clock.System.now()),
                trailing = {
                    TextButton(onClick = { onCancel(invite) }, enabled = !state.busy, modifier = Modifier.testTag("roles.cancel-code")) {
                        Text(Texts.Roles.cancelCode)
                    }
                },
            )
        }
    }
}

/** "ABCD2345 · expires in 7 days" (the days left, rounded up: just created says 7); the last day, "expires today". */
internal fun pendingDetail(invite: RoleInvite, now: Instant): String {
    val hours = (invite.expiresAt - now).inWholeHours
    val days = ((hours + HOURS_PER_DAY - 1) / HOURS_PER_DAY).toInt()
    return invite.code + " · " + if (hours < HOURS_PER_DAY) Texts.Roles.expiresToday else Texts.Roles.expiresIn(days)
}

@Composable
private fun RedeemCode(state: RolesState, onCode: (String) -> Unit, onRedeem: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Note(Texts.Roles.redeemHelp(RoleGrants.CODE_LENGTH))
        KeelTextField(
            TextFieldModel(label = Texts.Roles.code, value = state.code, type = TextFieldType.Code, error = state.codeError, imeDone = true),
            onValueChange = onCode,
            modifier = Modifier.fillMaxWidth().testTag(RolesTags.CODE),
            onDone = onRedeem,
        )
        KeelButton(
            ButtonModel(Texts.Roles.redeemAction, enabled = state.code.isNotEmpty(), loading = state.busy),
            onClick = onRedeem,
            modifier = Modifier.testTag(RolesTags.REDEEM),
        )
    }
}

/** What the person can give: each role with its place and its "Create code". */
@Composable
private fun GrantOptions(state: RolesState, onInvite: (GrantOption) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Note(Texts.Roles.giveHelp(RoleGrants.INVITE_DAYS))
        KeelPanel {
            state.options.forEachIndexed { i, option ->
                if (i > 0) KeelDivider()
                KeelListRow(
                    title = option.kind.roleName(),
                    subtitle = if (RoleCatalog.of(option.kind)?.handover == true) Texts.Roles.sharedWithYou(option.place.name) else option.place.name,
                    trailing = {
                        TextButton(onClick = { onInvite(option) }, enabled = !state.busy, modifier = Modifier.testTag("roles.create-code")) {
                            Text(Texts.Roles.createCode)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun Members(state: RolesState, onRemove: (RoleMember) -> Unit, onChange: (RoleMember) -> Unit) {
    KeelPanel {
        state.members.forEachIndexed { i, member ->
            if (i > 0) KeelDivider()
            KeelListRow(
                title = member.name,
                subtitle = "${member.kind.roleName()} · ${member.place.name}",
                trailing = {
                    Row {
                        // Only to whoever can be changed: changing is an everyday thing; removing, the rare one, goes last.
                        if (member in state.changes) {
                            TextButton(onClick = { onChange(member) }, enabled = !state.busy, modifier = Modifier.testTag("roles.change")) {
                                Text(Texts.Roles.Change.action)
                            }
                        }
                        TextButton(onClick = { onRemove(member) }, enabled = !state.busy, modifier = Modifier.testTag("roles.remove")) { Text(Texts.Roles.removeAction) }
                    }
                },
            )
        }
    }
}

/**
 * Change [member]'s role. With only one possible, it is just confirmed; with several, one is chosen first (and until
 * one is chosen, it cannot be confirmed).
 */
@Composable
private fun ChangeDialog(member: RoleMember, kinds: List<String>, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var chosen by remember(member) { mutableStateOf(kinds.singleOrNull()) }
    val colors = KeelTheme.colors
    KeelDialog(
        onDismiss = onDismiss,
        title = Texts.Roles.Change.title(member.name),
        text = if (kinds.size == 1) {
            Texts.Roles.Change.text(member.kind.roleName(), member.place.name, kinds.single().roleName())
        } else {
            Texts.Roles.Change.pick(member.kind.roleName(), member.place.name)
        },
        confirmLabel = Texts.Roles.Change.confirm,
        dismissLabel = Texts.Common.cancel,
        confirmEnabled = chosen != null,
        onConfirm = { chosen?.let(onConfirm) },
        content = if (kinds.size == 1) {
            null
        } else {
            {
                kinds.forEach { kind ->
                    KeelListRow(
                        title = kind.roleName(),
                        subtitle = RoleCatalog.of(kind)?.summary,
                        onClick = { chosen = kind },
                        modifier = Modifier.testTag("roles.change-to-$kind"),
                        trailing = {
                            RadioButton(
                                selected = chosen == kind,
                                onClick = { chosen = kind },
                                colors = RadioButtonDefaults.colors(selectedColor = colors.actionPrimary.color, unselectedColor = colors.border.color),
                            )
                        },
                    )
                }
            }
        },
    )
}

/** The code just created, large and selectable, with "Pass the code" (the share menu). */
@Composable
private fun InviteDialog(invite: RoleInvite, onDismiss: () -> Unit, onShare: (RoleInvite) -> Unit) {
    KeelDialog(
        onDismiss = onDismiss,
        title = Texts.Roles.codeReady,
        confirmLabel = Texts.Roles.shareCode,
        dismissLabel = Texts.Common.close,
        onConfirm = {
            onShare(invite)
            onDismiss()
        },
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            SelectionContainer {
                Text(
                    invite.code,
                    style = KeelTheme.typography.headlineMedium.copy(letterSpacing = 4.sp),
                    color = KeelTheme.colors.textPrimary.color,
                    modifier = Modifier.padding(vertical = 8.dp).testTag(RolesTags.CODE_CREATED),
                )
            }
            Text(
                Texts.Roles.codeFor(invite.option.kind.roleName(), invite.option.place.name, RoleGrants.INVITE_DAYS),
                style = KeelTheme.typography.bodyMedium,
                color = KeelTheme.colors.textSecondary.color,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** What the role [this] is called in the catalog ("Staff"); its `kind` if this version does not know it. */
internal fun String.roleName(): String = RoleCatalog.of(this)?.name ?: this

@Composable
private fun SectionTitle(text: String) = Text(text, style = KeelTheme.text.sectionTitle, color = KeelTheme.colors.textPrimary.color)

@Composable
private fun Note(text: String) = Text(text, style = KeelTheme.typography.bodyMedium, color = KeelTheme.colors.textSecondary.color)

private const val HOURS_PER_DAY = 24
