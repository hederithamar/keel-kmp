package dev.keel.feature.login.impl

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
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.foundation.clickable
import dev.keel.feature.login.api.LoginActions
import dev.keel.feature.login.api.LoginDesign
import dev.keel.feature.login.api.LoginMethod
import dev.keel.feature.login.api.LoginState
import dev.keel.feature.login.api.LoginTags
import dev.keel.feature.login.impl.domain.LoginUseCase
import dev.keel.feature.login.impl.presentation.LoginUiState
import dev.keel.feature.login.impl.presentation.LoginViewModel
import dev.keel.feature.login.impl.ui.LoginScreen
import dev.keel.feature.login.impl.ui.toLoginState
import dev.keel.foundation.auth.AuthAppearance
import dev.keel.foundation.auth.AuthAppearanceProvider
import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.navigation.LocalScreenDesigns
import dev.keel.foundation.navigation.ScreenDesigns
import dev.keel.foundation.testing.FakeAuth
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.MutableStateFlow

/** Sign-in works the same with the base's screen and with a project's, drawn here with nothing from the design system. */
@OptIn(ExperimentalTestApi::class)
class LoginDesignTest {
    private val auth = FakeAuth()
    private var entered = 0
    private var seen: Pair<LoginState, LoginActions>? = null

    private val own = LoginDesign { state, actions ->
        seen = state to actions
        Column {
            BasicTextField(state.email, actions.onEmail, Modifier.testTag(LoginTags.EMAIL))
            BasicTextField(state.password, actions.onPassword, Modifier.testTag(LoginTags.PASSWORD))
            BasicText("Go", Modifier.testTag(LoginTags.ENTER).clickable(onClick = actions.onSubmit))
            state.message?.let { BasicText(it, Modifier.clickable(onClick = actions.onMessageShown)) }
        }
    }

    private fun ComposeUiTest.open(design: LoginDesign?, onExplore: (() -> Unit)? = null) {
        val appearance = object : AuthAppearanceProvider {
            override val appearance = MutableStateFlow(AuthAppearance.Default)
        }
        val viewModel = LoginViewModel(LoginUseCase(auth), AppConfig(firebaseApiKey = "k", googleWebClientId = null), appearance)
        setContent {
            CompositionLocalProvider(LocalScreenDesigns provides ScreenDesigns(setOfNotNull(design))) {
                KeelTheme { LoginScreen(onLoggedIn = { entered++ }, onNavigateToRegister = {}, onExplore = onExplore, viewModel = viewModel) }
            }
        }
    }

    private fun ComposeUiTest.enterWith(password: String) {
        // The id may be on the field or on its frame.
        fun field(tag: String) = onNode(hasSetTextAction() and (hasTestTag(tag) or hasAnyAncestor(hasTestTag(tag))))
        field(LoginTags.EMAIL).performTextInput("ana@keel.test")
        field(LoginTags.PASSWORD).performTextInput(password)
        onNodeWithTag(LoginTags.ENTER).apply { runCatching { performScrollTo() } }.performClick()
    }

    @Test
    fun entersWithTheBasesScreen() = runComposeUiTest {
        open(design = null)
        enterWith(FakeAuth.PASSWORD)
        waitUntil { entered == 1 }
    }

    @Test
    fun entersWithAProjectsScreen() = runComposeUiTest {
        open(own)
        onNodeWithText(Texts.Login.title).assertDoesNotExist()
        enterWith(FakeAuth.PASSWORD)
        waitUntil { entered == 1 }
    }

    @Test
    fun aProjectsScreenIsToldWhatWentWrongUntilItIsSeen() = runComposeUiTest {
        open(own)
        enterWith("wrong")
        waitUntil { seen?.first?.error == AppError.InvalidCredentials }
        onNodeWithText(Texts.Common.Errors.invalidCredentials).performClick()
        waitUntil { seen?.first?.message == null }
        assertEquals(0, entered)
    }

    @Test
    fun whatIsNotSetUpIsNotOffered() = runComposeUiTest {
        open(own)
        waitForIdle()
        val actions = assertNotNull(seen).second
        assertNull(actions.onGoogle)
        assertNull(actions.onApple)
        assertNull(actions.onExplore)
    }

    @Test
    fun enteringWithoutAnAccountIsOfferedIfTheAppAllowsIt() = runComposeUiTest {
        open(own, onExplore = {})
        waitForIdle()
        assertNotNull(assertNotNull(seen).second.onExplore)
    }

    @Test
    fun theStateSaysWhatItIsSigningInWithAndAlreadyBringsTheMessage() {
        assertNull(LoginUiState().toLoginState().signingInWith)
        assertEquals(LoginMethod.Password, LoginUiState(isLoading = true).toLoginState().signingInWith)
        assertEquals(LoginMethod.Google, LoginUiState(isGoogleLoading = true).toLoginState().signingInWith)
        assertEquals(LoginMethod.Apple, LoginUiState(isAppleLoading = true).toLoginState().signingInWith)
        assertEquals(Texts.Common.Errors.network, LoginUiState(error = AppError.Network).toLoginState().message)
        assertEquals("notice", LoginUiState(notice = "notice").toLoginState().message)
        assertTrue(LoginUiState(showDemoHint = true).toLoginState().demo)
        assertFalse(LoginUiState().toLoginState().demo)
    }
}
