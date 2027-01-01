package dev.keel.feature.login.impl

import app.cash.turbine.test
import dev.keel.feature.login.impl.ui.signInWith
import dev.keel.foundation.auth.AppleSignInLauncher
import dev.keel.foundation.auth.AppleSignInResult
import dev.keel.foundation.auth.AuthAppearance
import dev.keel.foundation.auth.AuthAppearanceProvider
import dev.keel.foundation.auth.GoogleSignInLauncher
import dev.keel.foundation.auth.GoogleSignInResult
import dev.keel.foundation.common.AppConfig
import kotlinx.coroutines.flow.MutableStateFlow
import dev.keel.foundation.common.AppError
import dev.keel.foundation.testing.FakeAuth
import dev.keel.feature.login.impl.domain.LoginUseCase
import dev.keel.feature.login.impl.presentation.LoginEffect
import dev.keel.feature.login.impl.presentation.LoginIntent
import dev.keel.feature.login.impl.presentation.LoginViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    private val repository = FakeAuth()
    private val appearance = object : AuthAppearanceProvider {
        override val appearance = MutableStateFlow(AuthAppearance.Default)
    }
    private lateinit var viewModel: LoginViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = LoginViewModel(LoginUseCase(repository), AppConfig(firebaseApiKey = "k", googleWebClientId = "web-client"), appearance)
    }

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun invalidEmailShowsFieldErrorWithoutCallingRepository() = runTest {
        viewModel.onIntent(LoginIntent.EmailChanged("no-es-correo"))
        viewModel.onIntent(LoginIntent.PasswordChanged("123456"))
        viewModel.onIntent(LoginIntent.Submit)

        assertTrue(viewModel.state.value.emailInvalid)
        assertEquals(emptyList(), repository.calls)
    }

    @Test
    fun validCredentialsEmitLoggedIn() = runTest {
        viewModel.effects.test {
            viewModel.onIntent(LoginIntent.EmailChanged("demo@keel.dev"))
            viewModel.onIntent(LoginIntent.PasswordChanged("123456"))
            viewModel.onIntent(LoginIntent.Submit)

            assertEquals(LoginEffect.LoggedIn, awaitItem())
        }
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun wrongPasswordShowsError() = runTest {
        viewModel.onIntent(LoginIntent.EmailChanged("demo@keel.dev"))
        viewModel.onIntent(LoginIntent.PasswordChanged("mala"))
        viewModel.onIntent(LoginIntent.Submit)

        assertEquals(AppError.InvalidCredentials, viewModel.state.value.error)
    }

    @Test
    fun googleButtonIsOfferedOnlyWithAClientId() {
        assertEquals("web-client", viewModel.state.value.googleWebClientId)
        assertFalse(viewModel.state.value.showDemoHint)
        val withoutGoogle = LoginViewModel(LoginUseCase(repository), AppConfig(firebaseApiKey = null, googleWebClientId = null), appearance)
        assertEquals(null, withoutGoogle.state.value.googleWebClientId)
        assertTrue(withoutGoogle.state.value.showDemoHint)
    }

    @Test
    fun googleTokenSignsInAndNavigates() = runTest {
        viewModel.effects.test {
            viewModel.onIntent(LoginIntent.GoogleStarted)
            assertTrue(viewModel.state.value.isGoogleLoading)
            viewModel.onIntent(LoginIntent.GoogleToken("google-ok"))
            assertEquals(LoginEffect.LoggedIn, awaitItem())
        }
        assertFalse(viewModel.state.value.isGoogleLoading)
    }

    @Test
    fun googleAccountWithOtherMethodShowsTheError() {
        viewModel.onIntent(LoginIntent.GoogleToken("otro"))
        assertEquals(AppError.AccountExistsWithDifferentMethod, viewModel.state.value.error)
        assertFalse(viewModel.state.value.isGoogleLoading)
    }

    @Test
    fun cancelledOrNoAccountStopsLoading() {
        viewModel.onIntent(LoginIntent.GoogleStarted)
        viewModel.onIntent(LoginIntent.GoogleCancelled)
        assertFalse(viewModel.state.value.isGoogleLoading)
        assertEquals(null, viewModel.state.value.notice)

        viewModel.onIntent(LoginIntent.GoogleStarted)
        viewModel.onIntent(LoginIntent.GoogleNoAccount)
        assertFalse(viewModel.state.value.isGoogleLoading)
        assertTrue(viewModel.state.value.notice != null)
    }

    @Test
    fun googlesPickerOpensOnceAndItsResultEnters() = runTest {
        val picker = CompletableDeferred<GoogleSignInResult>()
        var opened = 0
        val launcher = GoogleSignInLauncher { opened++; picker.await() }
        viewModel.effects.test {
            viewModel.signInWith(launcher, backgroundScope)
            viewModel.signInWith(launcher, backgroundScope)
            runCurrent()
            assertEquals(1, opened, "a second tap does not open it again")
            picker.complete(GoogleSignInResult.Success(FakeAuth.GOOGLE_TOKEN))
            assertEquals(LoginEffect.LoggedIn, awaitItem())
        }
    }

    @Test
    fun closingApplesSheetLeavesTheFormReady() = runTest {
        viewModel.signInWith(AppleSignInLauncher { AppleSignInResult.Cancelled }, backgroundScope)
        runCurrent()
        assertFalse(viewModel.state.value.isBusy)
        assertEquals(null, viewModel.state.value.error)
    }
}
