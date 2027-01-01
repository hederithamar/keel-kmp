package dev.keel.feature.register.impl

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
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import dev.keel.feature.register.api.RegisterActions
import dev.keel.feature.register.api.RegisterDesign
import dev.keel.feature.register.api.RegisterMethod
import dev.keel.feature.register.api.RegisterState
import dev.keel.feature.register.api.RegisterTags
import dev.keel.feature.register.impl.domain.RegisterUseCase
import dev.keel.feature.register.impl.presentation.RegisterUiState
import dev.keel.feature.register.impl.presentation.RegisterViewModel
import dev.keel.feature.register.impl.ui.RegisterScreen
import dev.keel.feature.register.impl.ui.toRegisterState
import dev.keel.foundation.auth.AuthAppearance
import dev.keel.foundation.auth.AuthAppearanceProvider
import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.navigation.LocalScreenDesigns
import dev.keel.foundation.navigation.ScreenDesign
import dev.keel.foundation.navigation.ScreenDesigns
import dev.keel.foundation.testing.FakeAuth
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.flow.MutableStateFlow

/** Sign-up works the same with the base's screen and with a project's, drawn here with nothing from the design system. */
@OptIn(ExperimentalTestApi::class)
class RegisterDesignTest {
    private val auth = FakeAuth()
    private var registered = 0
    private var seen: Pair<RegisterState, RegisterActions>? = null

    private val own = RegisterDesign { state, actions ->
        seen = state to actions
        Column {
            BasicTextField(state.name, actions.onName, Modifier.testTag(RegisterTags.NAME))
            BasicTextField(state.email, actions.onEmail, Modifier.testTag(RegisterTags.EMAIL))
            BasicTextField(state.password, actions.onPassword, Modifier.testTag(RegisterTags.PASSWORD))
            BasicTextField(state.confirmPassword, actions.onConfirmPassword, Modifier.testTag(RegisterTags.CONFIRM))
            BasicText("Go", Modifier.testTag(RegisterTags.SUBMIT).clickable(onClick = actions.onSubmit))
            state.message?.let { BasicText(it, Modifier.clickable(onClick = actions.onMessageShown)) }
        }
    }

    private fun ComposeUiTest.open(vararg designs: ScreenDesign) {
        val appearance = object : AuthAppearanceProvider {
            override val appearance = MutableStateFlow(AuthAppearance.Default)
        }
        val viewModel = RegisterViewModel(RegisterUseCase(auth), AppConfig(firebaseApiKey = "k", googleWebClientId = null), appearance)
        setContent {
            CompositionLocalProvider(LocalScreenDesigns provides ScreenDesigns(designs.toSet())) {
                KeelTheme { RegisterScreen(onRegisterSuccess = { registered++ }, onBack = {}, viewModel = viewModel) }
            }
        }
    }

    private fun ComposeUiTest.fill(confirm: String = FakeAuth.PASSWORD) {
        fun write(tag: String, text: String) = onNode(hasSetTextAction() and (hasTestTag(tag) or hasAnyAncestor(hasTestTag(tag)))).performTextInput(text)
        write(RegisterTags.NAME, "Ana")
        write(RegisterTags.EMAIL, "ana@keel.test")
        write(RegisterTags.PASSWORD, FakeAuth.PASSWORD)
        write(RegisterTags.CONFIRM, confirm)
        onNodeWithTag(RegisterTags.SUBMIT).apply { runCatching { performScrollTo() } }.performClick()
    }

    @Test
    fun createsTheAccountWithTheBasesScreen() = runComposeUiTest {
        open()
        fill()
        waitUntil { registered == 1 }
    }

    @Test
    fun createsTheAccountWithAProjectsScreen() = runComposeUiTest {
        open(own)
        onNodeWithText(Texts.Register.title).assertDoesNotExist()
        fill()
        waitUntil { registered == 1 }
    }

    @Test
    fun aProjectsScreenIsToldWhatIsWrongWithTheFields() = runComposeUiTest {
        open(own)
        fill(confirm = "another")
        waitUntil { seen?.first?.passwordsDontMatch == true }
        assertEquals(0, registered)
        assertEquals(emptyList(), auth.calls)
    }

    @Test
    fun aProjectsScreenIsToldWhatWentWrongUntilItIsSeen() = runComposeUiTest {
        auth.failWith = AppError.EmailAlreadyInUse
        open(own)
        fill()
        waitUntil { seen?.first?.error == AppError.EmailAlreadyInUse }
        onNodeWithText(Texts.Common.Errors.emailInUse).performClick()
        waitUntil { seen?.first?.message == null }
    }

    @Test
    fun whatIsNotSetUpIsNotOffered() = runComposeUiTest {
        open(own)
        waitForIdle()
        val actions = assertNotNull(seen).second
        assertNull(actions.onGoogle)
        assertNull(actions.onApple)
    }

    @Test
    fun theStateSaysWhatTheAccountIsBeingCreatedWith() {
        assertNull(RegisterUiState().toRegisterState().registeringWith)
        assertEquals(RegisterMethod.Password, RegisterUiState(isLoading = true).toRegisterState().registeringWith)
        assertEquals(RegisterMethod.Google, RegisterUiState(isGoogleLoading = true).toRegisterState().registeringWith)
        assertEquals(RegisterMethod.Apple, RegisterUiState(isAppleLoading = true).toRegisterState().registeringWith)
    }
}
