package dev.keel.feature.login.api

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import dev.keel.foundation.common.AppError
import dev.keel.foundation.navigation.ScreenDesign

/**
 * How sign-in is drawn, when a project does not want the base's screen. It contributes a single one from its feature with
 * `@Provides @IntoSet`, as a [ScreenDesign]. What sign-in does stays in the base: checking the fields, the session, Google and Apple, the
 * analytics and where to go next. The base's own screen is drawn from this same [LoginState] and [LoginActions].
 *
 * It takes the whole window, behind the system bars. Giving [LoginTags] to its fields and its button lets the base's tests
 * sign in through it.
 */
fun interface LoginDesign : ScreenDesign {
    override val screen get() = LoginDesign::class

    @Composable
    fun Content(state: LoginState, actions: LoginActions)
}

/** What there is to show. */
@Immutable
data class LoginState(
    val email: String = "",
    val password: String = "",
    /** On trying to enter, the email did not look like one. Writing in it takes it away. */
    val emailInvalid: Boolean = false,
    /** On trying to enter, there was no password. Writing in it takes it away. */
    val passwordEmpty: Boolean = false,
    /** What it is signing in with right now; null = nothing, and the form can be used. */
    val signingInWith: LoginMethod? = null,
    /** What went wrong, for a design with its own words or its own gesture; null = nothing, or something with only a [message]. */
    val error: AppError? = null,
    /** What to tell the person, already in their language. It stays until [LoginActions.onMessageShown] or another try. */
    val message: String? = null,
    /** The app runs with the fake backend: the base shows the test account. */
    val demo: Boolean = false,
)

enum class LoginMethod { Password, Google, Apple }

/** What the person can do. What is null is not offered: its button is not drawn. */
@Immutable
class LoginActions(
    val onEmail: (String) -> Unit,
    val onPassword: (String) -> Unit,
    /** Enter with the email and the password. */
    val onSubmit: () -> Unit,
    /** Opens this platform's account picker; null if the app or the platform does not have it. */
    val onGoogle: (() -> Unit)?,
    /** The same with Apple. */
    val onApple: (() -> Unit)?,
    val onRegister: () -> Unit,
    /** Enter without an account; null in a closed beta. */
    val onExplore: (() -> Unit)?,
    /** The person already saw [LoginState.message]. */
    val onMessageShown: () -> Unit,
)

/** The ids the base's tests look for (`Modifier.testTag`), also in a project's own design. */
object LoginTags {
    const val EMAIL = "login.email"
    const val PASSWORD = "login.password"
    const val ENTER = "login.enter"
}
