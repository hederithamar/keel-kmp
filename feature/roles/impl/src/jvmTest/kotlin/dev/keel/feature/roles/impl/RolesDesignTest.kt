package dev.keel.feature.roles.impl

import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onAllNodesWithTag
import dev.keel.foundation.common.Texts
import dev.keel.foundation.domain.RoleRequest
import dev.keel.foundation.domain.RoleScope
import dev.keel.foundation.model.BranchRef
import dev.keel.foundation.testing.FakeMyBranch
import kotlin.time.Clock
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import dev.keel.feature.roles.api.RolesDesign
import dev.keel.feature.roles.api.RolesTags
import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.domain.GrantOption
import dev.keel.foundation.domain.MemoryActiveRole
import dev.keel.foundation.domain.RoleGrants
import dev.keel.foundation.domain.RoleHolding
import dev.keel.foundation.domain.RoleInvite
import dev.keel.foundation.domain.RoleKinds
import dev.keel.foundation.domain.RoleMember
import dev.keel.foundation.domain.RolePlace
import dev.keel.foundation.domain.Roles
import dev.keel.foundation.domain.RolesRepository
import dev.keel.foundation.navigation.LocalScreenDesigns
import dev.keel.foundation.navigation.ScreenDesign
import dev.keel.foundation.navigation.ScreenDesigns
import kotlin.test.Test
import kotlin.test.assertEquals

/** My roles redeems and leaves the same with the base's screen and with a project's. */
@OptIn(ExperimentalTestApi::class)
class RolesDesignTest {
    private val centro = RolePlace(RoleScope.BRANCH, "centro", "Centro", organization = "acme")
    private val branch = FakeMyBranch()

    private val backend = object : RolesRepository, RoleGrants {
        var held = emptyList<RoleHolding>()
        override suspend fun roles() = Roles(held = held)
        override suspend fun options() = if (toAnswer.isEmpty()) emptyList() else listOf(GrantOption(RoleKinds.STAFF, centro))
        override suspend fun invite(option: GrantOption): Outcome<RoleInvite> = Outcome.Failure(AppError.Network)
        override suspend fun pending() = emptyList<RoleInvite>()
        override suspend fun cancel(invite: RoleInvite): Outcome<Unit> = Outcome.Success(Unit)
        override suspend fun redeem(code: String): Outcome<RoleHolding> {
            val staff = RoleHolding(RoleKinds.STAFF, organization = code)
            held = held + staff
            return Outcome.Success(staff)
        }
        override suspend fun leave(holding: RoleHolding): Outcome<Unit> {
            held = held - holding
            return Outcome.Success(Unit)
        }
        override suspend fun members(place: RolePlace) = emptyList<RoleMember>()
        override suspend fun changes(member: RoleMember) = emptyList<String>()
        override suspend fun change(member: RoleMember, kind: String): Outcome<RoleMember> = Outcome.Failure(AppError.Network)
        override suspend fun remove(member: RoleMember): Outcome<Unit> = Outcome.Success(Unit)

        var asked: RoleRequest? = null
        var toAnswer = emptyList<RoleRequest>()
        val approved = mutableListOf<String>()
        override suspend fun requestable() = if (branch.current() == null) emptyList() else listOf(GrantOption(RoleKinds.STAFF, centro))
        override suspend fun requests() = listOfNotNull(asked)
        override suspend fun request(option: GrantOption, note: String): Outcome<Unit> {
            asked = RoleRequest("ana", "Ana", option.kind, option.place, createdAt = Clock.System.now(), note = note)
            return Outcome.Success(Unit)
        }
        override suspend fun toReview(options: List<GrantOption>) = toAnswer
        override suspend fun approve(request: RoleRequest): Outcome<Unit> {
            approved += request.uid
            return Outcome.Success(Unit)
        }
    }

    private val own = RolesDesign { state, actions ->
        Column {
            BasicTextField(state.code, actions.onCode, Modifier.testTag(RolesTags.CODE))
            BasicText("Use", Modifier.testTag(RolesTags.REDEEM).clickable(onClick = actions.onRedeem))
            actions.onChooseBranch?.takeIf { state.branchMissing }?.let { choose -> BasicText("Where", Modifier.testTag(RolesTags.CHOOSE_BRANCH).clickable(onClick = choose)) }
            state.asks.filter { it.open }.forEach { ask -> BasicText("Ask", Modifier.testTag(RolesTags.REQUEST).clickable { actions.onRequest(ask, "Hi") }) }
            state.toReview.forEach { request -> BasicText("Yes", Modifier.testTag(RolesTags.APPROVE).clickable { actions.onApprove(request) }) }
            state.mine.forEach { role -> BasicText("Leave it", Modifier.clickable { actions.onLeave(role) }) }
        }
    }

    private fun ComposeUiTest.open(vararg designs: ScreenDesign) = setContent {
        CompositionLocalProvider(LocalScreenDesigns provides ScreenDesigns(designs.toSet())) {
            KeelTheme { RolesScreen(onBack = {}, onChooseBranch = { branch.selected.value = BranchRef("centro", "Centro", "acme") }, viewModel = RolesViewModel(backend, backend, MemoryActiveRole(), branch)) }
        }
    }

    private fun ComposeUiTest.redeem() {
        waitForIdle()
        onNode(hasSetTextAction() and (hasTestTag(RolesTags.CODE) or hasAnyAncestor(hasTestTag(RolesTags.CODE)))).performTextInput("ABCD2345")
        onNodeWithTag(RolesTags.REDEEM).performClick()
        waitUntil { backend.held.isNotEmpty() }
    }

    @Test
    fun redeemsACodeWithTheBasesScreen() = runComposeUiTest {
        open()
        redeem()
        assertEquals(RoleKinds.STAFF, backend.held.single().kind)
    }

    @Test
    fun redeemsACodeAndLeavesTheRoleWithAProjectsScreen() = runComposeUiTest {
        open(own)
        redeem()
        waitUntil { onAllNodesWithText("Leave it").fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText("Leave it").performClick()
        waitUntil { backend.held.isEmpty() }
    }

    /** From having no branch to having requested a role; [send] is what each screen asks for between one and the other. */
    private fun ComposeUiTest.request(send: ComposeUiTest.() -> Unit) {
        waitForIdle()
        onNodeWithTag(RolesTags.CHOOSE_BRANCH).performClick()
        waitUntil { onAllNodesWithTag(RolesTags.REQUEST).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithTag(RolesTags.REQUEST).performClick()
        send()
        waitUntil { backend.asked != null }
    }

    @Test
    fun choosesTheBranchAndRequestsARoleWithTheBasesScreen() = runComposeUiTest {
        open()
        request {
            onNode(hasSetTextAction() and hasAnyAncestor(isDialog())).performTextInput("Atiendo los sábados")
            onNodeWithText(Texts.Roles.Request.send).performClick()
        }
        assertEquals("Atiendo los sábados", backend.asked?.note)
        waitUntil { onAllNodesWithTag(RolesTags.WITHDRAW).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun choosesTheBranchAndRequestsARoleWithAProjectsScreen() = runComposeUiTest {
        open(own)
        request {}
        assertEquals("Hi", backend.asked?.note)
    }

    @Test
    fun approvesARequestWithEitherScreen() {
        listOf(emptyArray(), arrayOf<ScreenDesign>(own)).forEach { designs ->
            backend.toAnswer = listOf(RoleRequest("rita", "Rita", RoleKinds.STAFF, centro, createdAt = Clock.System.now(), note = "Hola"))
            backend.approved.clear()
            runComposeUiTest {
                open(*designs)
                waitUntil { onAllNodesWithTag(RolesTags.APPROVE).fetchSemanticsNodes().isNotEmpty() }
                onNodeWithTag(RolesTags.APPROVE).performClick()
                waitUntil { backend.approved == listOf("rita") }
            }
        }
    }
}
