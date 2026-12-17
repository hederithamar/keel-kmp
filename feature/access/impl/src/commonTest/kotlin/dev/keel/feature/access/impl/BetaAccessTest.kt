package dev.keel.feature.access.impl

import dev.keel.foundation.designsystem.component.ColorFamilies
import dev.keel.foundation.dashboard.ScreenVariables
import dev.keel.foundation.onboarding.StartWelcome
import dev.keel.foundation.onboarding.StartSuggestions
import dev.keel.foundation.onboarding.StartLine
import androidx.compose.runtime.Composable
import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.domain.AccessRepository
import dev.keel.foundation.domain.AccessStatus
import dev.keel.foundation.domain.AuthRepository
import dev.keel.foundation.domain.PermissionSignals
import dev.keel.foundation.model.User
import dev.keel.foundation.model.UserProfile
import dev.keel.foundation.onboarding.OnboardingStep
import dev.keel.foundation.onboarding.tips.HomeTip
import dev.keel.foundation.onboarding.tips.Tips
import dev.keel.foundation.onboarding.tips.WhatsNewItem
import dev.keel.foundation.testing.FakeProfiles
import dev.keel.foundation.testing.FakeSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Closed beta: the code goes before the steps and `betaTesters/{uid}` decides it ([AccessStatus]), not a text. */
@OptIn(ExperimentalCoroutinesApi::class)
class BetaAccessTest {
    private class FakeAccess(var status: AccessStatus, private val redeemResult: Outcome<Unit> = Outcome.Success(Unit)) : AccessRepository {
        var redeemed: String? = null
        override suspend fun status() = status
        override suspend fun redeem(code: String): Outcome<Unit> {
            redeemed = code
            if (redeemResult is Outcome.Success) status = AccessStatus.Granted
            return redeemResult
        }
    }

    private class FakeAuth(var verified: Boolean? = true, var verifiedAfterRefresh: Boolean = false) : AuthRepository {
        var refreshes = 0
        var sent = 0
        override suspend fun login(email: String, password: String): Outcome<User> = Outcome.Failure(AppError.Unknown())
        override suspend fun register(name: String, email: String, password: String): Outcome<User> = Outcome.Failure(AppError.Unknown())
        override suspend fun signInWithGoogle(idToken: String): Outcome<User> = Outcome.Failure(AppError.Unknown())
        override suspend fun logout() = Unit
        override fun isEmailVerified() = verified
        override suspend fun refreshEmailVerified(): Outcome<Boolean> {
            refreshes++
            verified = verifiedAfterRefresh
            return Outcome.Success(verifiedAfterRefresh)
        }
        override suspend fun sendEmailVerification(): Outcome<Unit> {
            sent++
            return Outcome.Success(Unit)
        }
    }

    private object NoTips : Tips {
        override suspend fun forHome(returning: Boolean): HomeTip? = null
        override fun startTour() = Unit
        override suspend fun tourFinished(skipped: Boolean, shown: Int) = Unit
        override fun newsClosed(id: String, opened: Boolean) = Unit
        override suspend fun whatsNew(): List<WhatsNewItem> = emptyList()
        override fun markSeen(ids: Collection<String>) = Unit
    }

    /** A required step that is missing (the privacy notice, for example). */
    private class PendingStep(override val id: String = "privacy") : OnboardingStep {
        override val order = 10
        override val required = true
        override suspend fun isDone(seen: Set<String>) = id in seen

        @Composable
        override fun Content(onDone: () -> Unit) = Unit
    }

    private val profiles = FakeProfiles(UserProfile(uid = "ana", name = "Ana López", email = "ana@keel.test"))

    private fun onboarding(access: AccessRepository, steps: Set<OnboardingStep> = setOf(PendingStep()), requireCode: Boolean = true) =
        OnboardingViewModel(steps, profiles, access, FakeAuth(), FakeSession(), NoTips, requireCode = requireCode)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun theCodeIsOffByDefault() = assertFalse(REQUIRE_CODE)

    @Test
    fun withTheCodeOffANewAccountGoesStraightToTheSteps() = runTest {
        val vm = onboarding(FakeAccess(AccessStatus.NeedsCode), requireCode = false)
        vm.start(editing = false)
        assertEquals(OnboardingPhase.Steps, vm.state.value.phase)
        assertEquals("privacy", vm.state.value.step?.id)
    }

    @Test
    fun withoutBetaTesterTheCodeComesBeforeTheSteps() = runTest {
        val vm = onboarding(FakeAccess(AccessStatus.NeedsCode))
        vm.start(editing = false)
        assertEquals(OnboardingPhase.Code, vm.state.value.phase)
        assertTrue(vm.state.value.steps.isEmpty())
    }

    @Test
    fun aBetaTesterOrAnAdminNeverSeesTheCode() = runTest {
        // status() is Granted if the access or the admin permission exists.
        val vm = onboarding(FakeAccess(AccessStatus.Granted))
        vm.start(editing = false)
        assertEquals(OnboardingPhase.Steps, vm.state.value.phase)
        assertEquals("privacy", vm.state.value.step?.id)
    }

    @Test
    fun withNothingPendingABetaTesterGoesStraightIn() = runTest {
        val vm = onboarding(FakeAccess(AccessStatus.Granted), steps = emptySet())
        vm.start(editing = false)
        assertEquals(OnboardingPhase.Done, vm.state.value.phase)
    }

    @Test
    fun redeemingTheCodeContinuesWithThePendingSteps() = runTest {
        val access = FakeAccess(AccessStatus.NeedsCode)
        val vm = onboarding(access)
        vm.start(editing = false)
        vm.onCode("abcd-2345 efgh")
        vm.redeem()
        assertEquals("ABCD2345EFGH", access.redeemed)
        assertEquals(OnboardingPhase.Steps, vm.state.value.phase)
        assertEquals("privacy", vm.state.value.step?.id)
    }

    @Test
    fun aBadCodeStaysOnTheCodeWithItsMessage() = runTest {
        val access = FakeAccess(AccessStatus.NeedsCode, Outcome.Failure(AppError.Unknown(IllegalStateException("Ese código ya se usó. Pide uno nuevo."))))
        val vm = onboarding(access)
        vm.start(editing = false)
        vm.onCode("ABCD2345")
        vm.redeem()
        assertEquals(OnboardingPhase.Code, vm.state.value.phase)
        assertEquals("Ese código ya se usó. Pide uno nuevo.", vm.state.value.error)
    }

    @Test
    fun withoutNetworkItSaysSoAndRetries() = runTest {
        val access = FakeAccess(AccessStatus.Unknown)
        val vm = onboarding(access)
        vm.start(editing = false)
        assertEquals(OnboardingPhase.Offline, vm.state.value.phase)
        access.status = AccessStatus.Granted
        vm.load()
        assertEquals(OnboardingPhase.Steps, vm.state.value.phase)
    }

    @Test
    fun fromProfileTheCodeIsNotAsked() = runTest {
        val vm = onboarding(FakeAccess(AccessStatus.NeedsCode))
        vm.start(editing = true, only = "privacy")
        assertEquals(OnboardingPhase.Steps, vm.state.value.phase)
    }

    // ---------- Unconfirmed email: "Confirm your email to publish" ----------

    @Test
    fun onlyAnUnconfirmedEmailAsksToVerify() {
        assertTrue(mustVerifyToPublish(false))
        // Confirmed, or not applicable (Google, Apple, fake backend): the 403 is something else.
        assertFalse(mustVerifyToPublish(true))
        assertFalse(mustVerifyToPublish(null))
    }

    @Test
    fun aDenialWithAnUnconfirmedEmailOpensTheSheet() = runTest {
        val auth = FakeAuth(verified = false)
        val vm = VerifyToPublishViewModel(auth, FakeSession())
        PermissionSignals.denied()
        assertTrue(vm.state.value.asking)
        assertEquals("ana@keel.test", vm.state.value.email)
        vm.resend()
        assertEquals(1, auth.sent)
    }

    @Test
    fun aDenialWithAConfirmedEmailSaysNothing() = runTest {
        val auth = FakeAuth(verified = true)
        val vm = VerifyToPublishViewModel(auth, FakeSession())
        vm.onDenied()
        assertFalse(vm.state.value.asking)
        assertEquals(0, auth.refreshes)
    }

    @Test
    fun anOldTokenIsRenewedBeforeAsking() = runTest {
        // It already opened the link, but the saved token still said no: with the new one it is no longer asked for.
        val auth = FakeAuth(verified = false, verifiedAfterRefresh = true)
        val vm = VerifyToPublishViewModel(auth, FakeSession())
        vm.onDenied()
        assertFalse(vm.state.value.asking)
        assertEquals(1, auth.refreshes)
    }

    @Test
    fun confirmingRenewsTheTokenAndClosesTheSheet() = runTest {
        val auth = FakeAuth(verified = false)
        val vm = VerifyToPublishViewModel(auth, FakeSession())
        vm.onDenied()
        assertTrue(vm.state.value.asking)
        vm.check()
        assertTrue(vm.state.value.asking, "Sin abrir el enlace, sigue pidiéndolo")
        auth.verifiedAfterRefresh = true
        vm.check()
        assertFalse(vm.state.value.asking)
        assertEquals(3, auth.refreshes)
    }

    /** An optional step already done: onboarding ends on "All set". */
    private class OptionalStep : OnboardingStep {
        override val id = "theme"
        override val order = 20
        override val required = false
        override suspend fun isDone(seen: Set<String>) = false

        @Composable
        override fun Content(onDone: () -> Unit) = Unit
    }

    private object Suggestions : StartSuggestions {
        override fun title(exploring: Boolean) = if (exploring) "To get started" else "This week"
        override fun lines(vars: Map<String, String>, exploring: Boolean) = listOfNotNull(
            vars["lesson"]?.let { StartLine(ColorFamilies.Teal, "Lesson", it, null, "Start", "lesson") },
        )
        override val welcome = StartWelcome("Who we are", "Come and see.", emptyList())
    }

    private object Vars : ScreenVariables {
        override fun current() = mapOf("lesson" to "Lesson 1")
        override val changes = kotlinx.coroutines.flow.emptyFlow<Unit>()
    }

    @Test
    fun allSetShowsWhatTheProjectSuggestsAndARowOpensItsAction() = runTest {
        val vm = OnboardingViewModel(
            setOf(OptionalStep()), profiles, FakeAccess(AccessStatus.Granted), FakeAuth(), FakeSession(), NoTips,
            variables = setOf(Vars), suggestions = setOf(Suggestions), requireCode = false,
        )
        vm.start(editing = false)
        vm.next()
        val state = vm.state.value
        assertEquals(OnboardingPhase.Summary, state.phase)
        assertEquals("This week", state.startTitle)
        assertEquals(listOf("lesson"), state.start.map { it.action })
        assertEquals(null, state.welcome, "the welcome is only for someone just looking around")
        vm.enterTo("lesson")
        assertEquals(OnboardingPhase.Done, vm.state.value.phase)
        assertEquals("lesson", vm.state.value.openAfter)
    }

    @Test
    fun withoutSuggestionsAllSetIsHowItTurnedOut() = runTest {
        val vm = onboarding(FakeAccess(AccessStatus.Granted), steps = setOf(OptionalStep()), requireCode = false)
        vm.start(editing = false)
        vm.next()
        assertEquals(OnboardingPhase.Summary, vm.state.value.phase)
        assertTrue(vm.state.value.start.isEmpty())
    }
}
