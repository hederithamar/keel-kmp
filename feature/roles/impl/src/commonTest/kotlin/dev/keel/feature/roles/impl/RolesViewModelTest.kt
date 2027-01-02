package dev.keel.feature.roles.impl

import dev.keel.feature.roles.api.RoleAsk
import dev.keel.foundation.common.AppTime
import dev.keel.foundation.common.CivilDate
import dev.keel.foundation.domain.RoleRequest
import dev.keel.foundation.domain.RoleRequestState
import dev.keel.foundation.model.BranchRef
import dev.keel.foundation.testing.FakeMyBranch
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import dev.keel.feature.roles.api.MyRole
import dev.keel.foundation.domain.MemoryActiveRole
import dev.keel.foundation.common.AppLanguage
import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.domain.GrantOption
import dev.keel.foundation.domain.RoleGrants
import dev.keel.foundation.domain.RoleHolding
import dev.keel.foundation.domain.RoleInvite
import dev.keel.foundation.domain.RoleKinds
import dev.keel.foundation.domain.RoleMember
import dev.keel.foundation.domain.RolePlace
import dev.keel.foundation.domain.RoleScope
import dev.keel.foundation.domain.Roles
import dev.keel.foundation.domain.RolesRepository
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

/** My roles: what it shows and what happens on redeeming, giving, leaving and removing. */
@OptIn(ExperimentalCoroutinesApi::class)
class RolesViewModelTest {
    // These tests compare whole phrases (those of the role catalog and the notices): the language is fixed.
    @BeforeTest fun inSpanish() { AppLanguage.chosen = "es" }
    @AfterTest fun backToSystemLanguage() { AppLanguage.chosen = null }

    private val acme = RolePlace(RoleScope.ORGANIZATION, "acme", "Acme")
    private val centro = RolePlace(RoleScope.BRANCH, "centro", "Centro", organization = "acme")
    private val owner = RoleHolding(RoleKinds.OWNER, organization = "acme")
    private val staff = RoleHolding(RoleKinds.STAFF, organization = "acme")
    private val zoe = RoleMember("zoe", "Zoe", RoleKinds.STAFF, centro)

    private val backend = object : RolesRepository, RoleGrants {
        var held = listOf(owner)
        var unreachable = false
        var people = listOf(zoe)
        var redeemResult: Outcome<RoleHolding> = Outcome.Success(staff)
        val redeemed = mutableListOf<String>()

        /** What a fresh read would bring, if it is not the same as [held]. */
        var onServer: List<RoleHolding>? = null

        override suspend fun roles() = Roles(held = held, unreachable = unreachable)
        override suspend fun refresh(): Roles {
            onServer?.let { held = it }
            return roles()
        }
        var leaveResult: Outcome<Unit> = Outcome.Success(Unit)
        var offered = listOf(GrantOption(RoleKinds.STAFF, centro))

        override suspend fun options() = if (owner in held) offered else emptyList()
        var codes = listOf<RoleInvite>()

        override suspend fun invite(option: GrantOption): Outcome<RoleInvite> =
            Outcome.Success(RoleInvite("ABCD2345", option, Instant.fromEpochSeconds(0)).also { codes = codes + it })
        override suspend fun pending() = codes
        override suspend fun cancel(invite: RoleInvite): Outcome<Unit> {
            codes = codes - invite
            return Outcome.Success(Unit)
        }
        override suspend fun redeem(code: String): Outcome<RoleHolding> {
            redeemed += code
            return redeemResult.also { if (it is Outcome.Success) held = held + it.value }
        }
        override suspend fun leave(holding: RoleHolding): Outcome<Unit> {
            if (leaveResult is Outcome.Success) held = held - holding
            return leaveResult
        }
        var beforeMembers: suspend () -> Unit = {}
        override suspend fun members(place: RolePlace): List<RoleMember> = people.filter { it.place == place }.also { beforeMembers() }
        var changeable = mapOf<RoleMember, List<String>>()

        var requestable = emptyList<GrantOption>()
        var mine = emptyList<RoleRequest>()
        var waiting = emptyList<RoleRequest>()
        var answerResult: Outcome<Unit> = Outcome.Success(Unit)
        val sent = mutableListOf<Pair<GrantOption, String>>()

        override suspend fun requestable() = requestable
        override suspend fun requests() = mine
        override suspend fun request(option: GrantOption, note: String): Outcome<Unit> {
            sent += option to note
            if (answerResult is Outcome.Success) mine = mine + RoleRequest("ana", "Ana", option.kind, option.place, createdAt = Clock.System.now())
            return answerResult
        }
        override suspend fun withdraw(request: RoleRequest): Outcome<Unit> {
            if (answerResult is Outcome.Success) mine = mine.map { if (it == request) it.copy(state = RoleRequestState.WITHDRAWN) else it }
            return answerResult
        }
        override suspend fun toReview(options: List<GrantOption>) = waiting
        override suspend fun approve(request: RoleRequest) = answerResult
        override suspend fun reject(request: RoleRequest) = answerResult
        var changeResult: Outcome<RoleMember>? = null

        override suspend fun changes(member: RoleMember) = changeable[member].orEmpty()
        override suspend fun change(member: RoleMember, kind: String): Outcome<RoleMember> =
            changeResult ?: Outcome.Success(member.copy(kind = kind).also { changed -> people = people.map { if (it == member) changed else it } })
        override suspend fun remove(member: RoleMember): Outcome<Unit> {
            people = people - member
            return Outcome.Success(Unit)
        }
    }

    private val active = MemoryActiveRole()
    private val branch = FakeMyBranch()

    private fun viewModel() = RolesViewModel(backend, backend, active, branch)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun showsWhatYouHoldWhatYouCanGiveAndWhoHasRoles() {
        val state = viewModel().state.value
        assertFalse(state.loading)
        assertEquals(listOf("Dueño de acme"), state.held.map { it.text })
        assertTrue("Abrir sucursales" in state.held.single().abilities)
        assertEquals(listOf(GrantOption(RoleKinds.STAFF, centro)), state.options)
        assertEquals(listOf(zoe), state.members)
    }

    @Test
    fun withoutRolesThereIsNothingToGive() {
        backend.held = emptyList()
        val state = viewModel().state.value
        assertTrue(state.held.isEmpty() && state.options.isEmpty() && state.members.isEmpty())
    }

    @Test
    fun notBeingAbleToCheckIsNotTheSameAsHavingNone() {
        backend.held = emptyList()
        backend.unreachable = true
        assertTrue(viewModel().state.value.unreachable)
    }

    @Test
    fun aTypedCodeIsCleanedAndAShortOneIsNotSent() {
        val vm = viewModel()
        vm.onCode("abc-2")
        assertEquals("ABC2", vm.state.value.code)
        vm.redeem()
        assertEquals("El código tiene 8 letras y números.", vm.state.value.codeError)
        assertTrue(backend.redeemed.isEmpty())
        vm.onCode("abc-23")
        assertNull(vm.state.value.codeError, "al escribir se quita el error")
    }

    @Test
    fun redeemingAddsTheRoleSaysSoAndClearsTheField() {
        val vm = viewModel()
        vm.onCode("abcd 2345")
        vm.redeem()
        val state = vm.state.value
        assertEquals(listOf("ABCD2345"), backend.redeemed)
        assertEquals("", state.code)
        assertEquals(2, state.held.size)
        assertEquals("Listo: ahora eres Personal de una sucursal.", state.message)
        assertFalse(state.busy)
        vm.messageShown()
        assertNull(vm.state.value.message)
    }

    @Test
    fun aCodeThatFailsSaysWhyUnderTheField() {
        backend.redeemResult = Outcome.Failure(AppError.Unknown(IllegalStateException("Ese código ya se usó. Pide uno nuevo.")))
        val vm = viewModel()
        vm.onCode("ABCD2345")
        vm.redeem()
        assertEquals("Ese código ya se usó. Pide uno nuevo.", vm.state.value.codeError)
        assertEquals("ABCD2345", vm.state.value.code, "the code stays so it can be corrected")

        backend.redeemResult = Outcome.Failure(AppError.Network)
        vm.redeem()
        assertEquals("Sin conexión. Revisa tu internet e intenta de nuevo.", vm.state.value.codeError)
    }

    @Test
    fun creatingACodeShowsItUntilItIsClosed() {
        val vm = viewModel()
        vm.invite(vm.state.value.options.single())
        assertEquals("ABCD2345", vm.state.value.invite?.code)
        assertTrue("ABCD2345" in inviteMessage(vm.state.value.invite!!) && "Personal en Centro" in inviteMessage(vm.state.value.invite!!))
        vm.inviteShown()
        assertNull(vm.state.value.invite)
    }

    @Test
    fun leavingARoleTakesAwayWhatItLetYouGive() {
        val vm = viewModel()
        vm.leave(vm.state.value.held.single())
        val state = vm.state.value
        assertTrue(state.held.isEmpty() && state.options.isEmpty() && state.members.isEmpty())
        assertEquals("Dejaste de ser Dueño de acme.", state.message)
    }

    @Test
    fun beingTheOnlyOneWithARoleThatNeedsHandoverSaysWhatToDoAndKeepsIt() {
        backend.leaveResult = Outcome.Failure(AppError.Unknown(IllegalStateException(RoleGrants.NEEDS_HANDOVER)))
        val vm = viewModel()
        vm.leave(vm.state.value.held.single())
        val state = vm.state.value
        assertEquals(RoleGrants.NEEDS_HANDOVER, state.message)
        assertEquals(listOf(owner), state.held.map { it.holding })
        assertTrue(state.options.isNotEmpty())
    }

    @Test
    fun givingAwayTheRoleThatNeedsHandoverGoesLast() {
        // Giving "owner" (passing the organization) is rare: everyday ones go first.
        backend.offered = listOf(GrantOption(RoleKinds.OWNER, acme), GrantOption(RoleKinds.STAFF, centro))
        assertEquals(listOf(RoleKinds.STAFF, RoleKinds.OWNER), viewModel().state.value.options.map { it.kind })
    }

    @Test
    fun removingSomeoneTakesThemOffTheList() {
        val vm = viewModel()
        vm.remove(zoe)
        assertTrue(vm.state.value.members.isEmpty())
        assertEquals("Zoe ya no tiene esa función.", vm.state.value.message)
        assertTrue(backend.people.isEmpty())
    }

    @Test
    fun withSeveralRolesYouAreInTheFirstUntilYouChooseAnother() {
        backend.held = listOf(owner, staff)
        val vm = viewModel()
        assertEquals(owner, vm.state.value.active)

        vm.choose(vm.state.value.held.last())
        assertEquals(staff, vm.state.value.active)
        assertEquals(staff, active.of(Roles(held = backend.held)))
        // And it is remembered: on the screen again, it is still there.
        assertEquals(staff, viewModel().state.value.active)
    }

    @Test
    fun ifYouLoseTheRoleYouWereInYouFallBackToTheFirst() {
        backend.held = listOf(owner, staff)
        viewModel().let { it.choose(it.state.value.held.last()) }
        backend.held = listOf(owner)
        assertEquals(owner, viewModel().state.value.active)
    }

    @Test
    fun aCodeYouCreatedStaysListedUntilYouCancelIt() {
        val vm = viewModel()
        assertTrue(vm.state.value.pending.isEmpty())
        vm.invite(GrantOption(RoleKinds.STAFF, centro))
        val invite = vm.state.value.pending.single()
        assertEquals("ABCD2345", invite.code)
        assertEquals(listOf(invite), viewModel().state.value.pending)

        vm.inviteShown()
        vm.cancel(invite)
        assertTrue(vm.state.value.pending.isEmpty())
        assertTrue(backend.codes.isEmpty())
        assertEquals("Ese código ya no sirve.", vm.state.value.message)
    }

    @Test
    fun aPendingCodeSaysWhenItExpires() {
        val now = Instant.fromEpochSeconds(0)
        fun invite(hours: Int) = RoleInvite("ABCD2345", GrantOption(RoleKinds.STAFF, centro), now + hours.hours)
        assertEquals("ABCD2345 · vence en 7 días", pendingDetail(invite(7 * 24), now))
        assertEquals("ABCD2345 · vence en 7 días", pendingDetail(invite(6 * 24 + 5), now))
        assertEquals("ABCD2345 · vence en 2 días", pendingDetail(invite(30), now))
        assertEquals("ABCD2345 · vence en 1 día", pendingDetail(invite(24), now))
        assertEquals("ABCD2345 · vence hoy", pendingDetail(invite(5), now))
    }

    @Test
    fun theRoleYouAreInSaysSoBeforeWhatItAllows() {
        val role = MyRole(owner, "Dueño de acme", listOf("Abrir sucursales"))
        assertEquals("Estás aquí · Abrir sucursales", heldSubtitle(role.copy(here = true)))
        assertEquals("Abrir sucursales", heldSubtitle(role))
        assertEquals(null, heldSubtitle(role.copy(abilities = emptyList())))
    }

    @Test
    fun onlyThoseWhoseRoleCanBeChangedOfferIt() {
        val cleo = RoleMember("cleo", "Cleo", RoleKinds.CLIENT, acme)
        backend.offered = listOf(GrantOption(RoleKinds.OWNER, acme), GrantOption(RoleKinds.STAFF, centro))
        backend.people = listOf(zoe, cleo)
        backend.changeable = mapOf(cleo to listOf(RoleKinds.OWNER))
        val state = viewModel().state.value
        assertEquals(mapOf(cleo to listOf(RoleKinds.OWNER)), state.changes)
        assertTrue(zoe in state.members && zoe !in state.changes)
    }

    @Test
    fun changingARoleKeepsThePersonInTheListWithTheNewOne() {
        val cleo = RoleMember("cleo", "Cleo", RoleKinds.CLIENT, acme)
        backend.offered = listOf(GrantOption(RoleKinds.OWNER, acme))
        backend.people = listOf(cleo)
        backend.changeable = mapOf(cleo to listOf(RoleKinds.OWNER))
        val vm = viewModel()
        vm.change(cleo, RoleKinds.OWNER)
        val state = vm.state.value
        assertEquals(listOf(cleo.copy(kind = RoleKinds.OWNER)), state.members)
        assertEquals("Cleo ahora es Dueño.", state.message)
        // Already an owner, nobody here can change it: it stops being offered.
        assertTrue(state.changes.isEmpty())
        assertFalse(state.busy)
    }

    @Test
    fun ifTheChangeFailsNothingMovesAndItSaysWhy() {
        val cleo = RoleMember("cleo", "Cleo", RoleKinds.CLIENT, acme)
        backend.offered = listOf(GrantOption(RoleKinds.OWNER, acme))
        backend.people = listOf(cleo)
        backend.changeable = mapOf(cleo to listOf(RoleKinds.OWNER))
        backend.changeResult = Outcome.Failure(AppError.Unknown(IllegalStateException("No se pudo cambiar la función: no tienes permiso o ya no estaba vigente.")))
        val vm = viewModel()
        vm.change(cleo, RoleKinds.OWNER)
        assertEquals(listOf(cleo), vm.state.value.members)
        assertEquals(mapOf(cleo to listOf(RoleKinds.OWNER)), vm.state.value.changes)
        assertEquals("No se pudo cambiar la función: no tienes permiso o ya no estaba vigente.", vm.state.value.message)
    }

    private val asksStaff = GrantOption(RoleKinds.STAFF, centro)

    private fun ritas() = RoleRequest("rita", "Rita", RoleKinds.STAFF, centro, createdAt = Clock.System.now(), note = "Atiendo los sábados")

    @Test
    fun aRoleIsRequestedSeenWaitingAndWithdrawn() {
        backend.held = emptyList()
        branch.selected.value = BranchRef("centro", "Centro", "acme")
        backend.requestable = listOf(asksStaff)
        val vm = viewModel()
        val ask = vm.state.value.asks.single()
        assertTrue(ask.open && !ask.pending)
        assertEquals("Centro", askDetail(ask))

        vm.request(ask, "Hola")
        assertEquals(listOf(asksStaff to "Hola"), backend.sent)
        val waiting = vm.state.value.asks.single()
        assertTrue(waiting.pending && !waiting.open)
        assertEquals("Centro · esperando respuesta", askDetail(waiting))
        assertEquals("Solicitud enviada.", vm.state.value.message)

        vm.withdraw(waiting)
        val withdrawn = vm.state.value.asks.single()
        assertFalse(withdrawn.open || withdrawn.pending)
        assertTrue(askDetail(withdrawn).startsWith("Centro · la retiraste · puedes volver a solicitarla desde el "))
    }

    @Test
    fun afterTheWaitItCanBeRequestedAgain() {
        backend.held = emptyList()
        backend.requestable = listOf(asksStaff)
        val before = ritas().copy(uid = "ana", createdAt = Clock.System.now() - 40.days, state = RoleRequestState.REJECTED)
        backend.mine = listOf(before.copy(decidedAt = Clock.System.now() - 2.days))
        val waits = viewModel().state.value.asks.single()
        assertFalse(waits.open)
        assertTrue("por ahora no se aprobó" in askDetail(waits))

        backend.mine = listOf(before.copy(decidedAt = Clock.System.now() - 31.days))
        val again = viewModel().state.value.asks.single()
        assertTrue(again.open)
        assertEquals("Centro", askDetail(again))
    }

    @Test
    fun theWaitIsSaidWithItsDayAndTime() {
        val until = Instant.fromEpochSeconds(AppTime.startOfDay(CivilDate.epochDay(2027, 2, 3)) + 15 * 3600 + 29 * 60 + 30)
        val ask = RoleAsk(RoleKinds.STAFF, centro, ritas().copy(state = RoleRequestState.REJECTED), againAt = until)
        // The next whole minute: at the time it says, it is already possible.
        assertEquals("Centro · por ahora no se aprobó · puedes volver a solicitarla desde el 3 de febrero, 3:30 p. m.", askDetail(ask))
    }

    @Test
    fun withoutABranchItSaysToChooseOneAndChoosingItBringsWhatCanBeRequested() {
        backend.held = emptyList()
        val vm = viewModel()
        assertTrue(vm.state.value.branchMissing)
        backend.requestable = listOf(asksStaff)
        branch.selected.value = BranchRef("centro", "Centro", "acme")
        assertFalse(vm.state.value.branchMissing)
        assertEquals(listOf(centro), vm.state.value.asks.map { it.place })
    }

    @Test
    fun whoCanGiveTheRoleIsNotSentToChooseABranch() = assertFalse(viewModel().state.value.branchMissing)

    @Test
    fun oneThatWaitsStaysInSightAfterChangingBranches() {
        backend.held = emptyList()
        backend.mine = listOf(ritas().copy(uid = "ana"))
        assertTrue(viewModel().state.value.asks.single().pending)
    }

    @Test
    fun whenItIsApprovedTheRolesAreReadAgain() {
        backend.held = emptyList()
        backend.mine = listOf(ritas().copy(uid = "ana", state = RoleRequestState.APPROVED))
        // The phone still remembers the old ones; the server already has the new one.
        val granted = RoleHolding(RoleKinds.STAFF, organization = "acme", branch = BranchRef("centro", "Centro", "acme"))
        backend.onServer = listOf(granted)
        assertEquals(listOf(granted), viewModel().state.value.held.map { it.holding })
    }

    @Test
    fun approvingARequestMovesThePersonToWhoHasRoles() {
        backend.waiting = listOf(ritas())
        val vm = viewModel()
        vm.approve(vm.state.value.toReview.single())
        assertTrue(vm.state.value.toReview.isEmpty())
        assertEquals(listOf("Zoe", "Rita"), vm.state.value.members.map { it.name })
        assertEquals("Rita ahora es Personal.", vm.state.value.message)
    }

    @Test
    fun rejectingARequestTakesItOffTheListAndGivesNothing() {
        backend.waiting = listOf(ritas())
        val vm = viewModel()
        vm.reject(vm.state.value.toReview.single())
        assertTrue(vm.state.value.toReview.isEmpty())
        assertEquals(listOf(zoe), vm.state.value.members)
        assertEquals("Rechazaste la solicitud de Rita.", vm.state.value.message)
    }

    @Test
    fun anAnswerThatFailsSaysWhyAndAsksForTheListAgain() {
        backend.waiting = listOf(ritas())
        val vm = viewModel()
        backend.answerResult = Outcome.Failure(AppError.Unknown(IllegalStateException("Ya la respondieron.")))
        backend.waiting = emptyList()
        vm.approve(vm.state.value.toReview.single())
        assertEquals("Ya la respondieron.", vm.state.value.message)
        assertTrue(vm.state.value.toReview.isEmpty())
        assertEquals(listOf(zoe), vm.state.value.members)
    }

    @Test
    fun withoutANetworkWhatWasThereStays() {
        backend.waiting = listOf(ritas())
        val vm = viewModel()
        backend.answerResult = Outcome.Failure(AppError.Network)
        backend.waiting = emptyList()
        vm.reject(vm.state.value.toReview.single())
        assertEquals(1, vm.state.value.toReview.size)
    }

    @Test
    fun whatIsAnsweredWhileTheRestLoadsIsNotLost() {
        backend.waiting = listOf(ritas())
        val answer = CompletableDeferred<Unit>()
        backend.beforeMembers = { answer.await() }
        val vm = viewModel()
        // The request is already there; who has roles is still on its way.
        vm.approve(vm.state.value.toReview.single())
        answer.complete(Unit)
        assertEquals(listOf("Zoe", "Rita"), vm.state.value.members.map { it.name })
        assertFalse(vm.state.value.busy)
    }
}
