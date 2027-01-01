package dev.keel.feature.register.api

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import dev.keel.foundation.common.AppError
import dev.keel.foundation.navigation.ScreenDesign

/**
 * How sign-up is drawn, when a project does not want the base's screen (a [ScreenDesign]). Checking the fields, creating the
 * account, Google and Apple, the analytics and where to go next stay in the base.
 *
 * It takes the whole window, behind the system bars. Keep the privacy notice within reach: it is read before giving any data.
 */
fun interface RegisterDesign : ScreenDesign {
    override val screen get() = RegisterDesign::class

    @Composable
    fun Content(state: RegisterState, actions: RegisterActions)
}

/** What there is to show. What is wrong with a field appears on trying to create the account; writing in it takes it away. */
@Immutable
data class RegisterState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val nameEmpty: Boolean = false,
    val emailInvalid: Boolean = false,
    val passwordTooShort: Boolean = false,
    val passwordsDontMatch: Boolean = false,
    /** What the account is being created with right now; null = nothing, and the form can be used. */
    val registeringWith: RegisterMethod? = null,
    /** What went wrong, for a design with its own words or its own gesture; null = nothing, or something with only a [message]. */
    val error: AppError? = null,
    /** What to tell the person, already in their language. It stays until [RegisterActions.onMessageShown] or another try. */
    val message: String? = null,
)

enum class RegisterMethod { Password, Google, Apple }

/** What the person can do. What is null is not offered: its button is not drawn. */
@Immutable
class RegisterActions(
    val onName: (String) -> Unit,
    val onEmail: (String) -> Unit,
    val onPassword: (String) -> Unit,
    val onConfirmPassword: (String) -> Unit,
    /** Create the account with what is written. */
    val onSubmit: () -> Unit,
    /** Opens this platform's account picker; null if the app or the platform does not have it. */
    val onGoogle: (() -> Unit)?,
    /** The same with Apple. */
    val onApple: (() -> Unit)?,
    /** Back to sign-in: they already have an account. */
    val onBack: () -> Unit,
    /** The person already saw [RegisterState.message]. */
    val onMessageShown: () -> Unit,
)

/** The ids the base's tests look for (`Modifier.testTag`), also in a project's own design. */
object RegisterTags {
    const val NAME = "register.name"
    const val EMAIL = "register.email"
    const val PASSWORD = "register.password"
    const val CONFIRM = "register.confirm"
    const val SUBMIT = "register.submit"
}
