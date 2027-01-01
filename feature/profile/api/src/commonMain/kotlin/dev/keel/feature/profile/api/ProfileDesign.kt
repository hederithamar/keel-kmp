package dev.keel.feature.profile.api

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import dev.keel.foundation.model.User
import dev.keel.foundation.navigation.ScreenDesign

/**
 * How Profile is drawn for someone with a session (a [ScreenDesign]). With it, Profile stops being assembled by the server
 * (`screens/perfil.json`): the design decides the order and gets the same options, already filtered by what the app carries.
 * What each one does, the counters and the account stay in the base; what it asks for on top is a [ProfilePromptDesign].
 */
fun interface ProfileDesign : ScreenDesign {
    override val screen get() = ProfileDesign::class

    @Composable
    fun Content(state: ProfileState, actions: ProfileActions)
}

@Immutable
data class ProfileState(
    val user: User,
    /** What they chose, for under their name ("Downtown · Sales"); empty if nothing yet. */
    val lead: String = "",
    /** The options by topic, most relevant first. */
    val groups: List<ProfileGroup> = emptyList(),
    /** The app's name and version, for the bottom. */
    val version: String = "",
)

/** Options that go together; [title] is null for the account's. */
@Immutable
data class ProfileGroup(val id: String, val title: String?, val options: List<ProfileOption>)

/**
 * A Profile option. [icon] is a `KeelIcons` name; [value] is a short answer ("Yes", "Automatic") and [detail], a longer text;
 * [count], what is unseen. [id] is also the test id the base's tests look for (`Modifier.testTag`).
 */
@Immutable
data class ProfileOption(
    val id: String,
    val title: String,
    val detail: String? = null,
    val value: String? = null,
    val count: Int? = null,
    val icon: String? = null,
    /** It cannot be undone (deleting the account). */
    val destructive: Boolean = false,
    /** What it opens; [ProfileActions.onOption] takes care of it. */
    val action: String = "",
)

@Immutable
class ProfileActions(
    val onBack: () -> Unit,
    val onOption: (ProfileOption) -> Unit,
    /** Asks for the new name ([ProfilePrompt.ChangeName]). */
    val onChangeName: () -> Unit,
    /** Opens something else of the app, like any action ("home", "notices"). */
    val onOpen: (action: String) -> Unit,
)

/** How Profile is drawn without a session, in an app that can be used without an account (a [ScreenDesign]). */
fun interface GuestProfileDesign : ScreenDesign {
    override val screen get() = GuestProfileDesign::class

    @Composable
    fun Content(state: GuestProfileState, actions: GuestProfileActions)
}

@Immutable
data class GuestProfileState(
    /** How many things they saved on this phone. */
    val savedCount: Int = 0,
)

@Immutable
class GuestProfileActions(
    val onBack: () -> Unit,
    val onSignIn: () -> Unit,
    val onRegister: () -> Unit,
    /** Their saved things; null if the app does not have that screen. */
    val onSaved: (() -> Unit)?,
)

/** How what Profile asks or says on top of itself is drawn: a sheet or a dialog (a [ScreenDesign]). */
fun interface ProfilePromptDesign : ScreenDesign {
    override val screen get() = ProfilePromptDesign::class

    @Composable
    fun Content(prompt: ProfilePrompt, actions: ProfilePromptActions)
}

/** What is being asked or said. The texts that come here are already in the person's language. */
@Immutable
sealed interface ProfilePrompt {
    /** Writing their new name. It ends with [ProfilePromptActions.onSaveName]. */
    data class ChangeName(val current: String, val saving: Boolean = false, val error: String? = null) : ProfilePrompt

    /** Confirming that they want to delete their account, which cannot be undone: [ProfilePromptActions.onDeleteAccount]. */
    data object DeleteAccount : ProfilePrompt

    /**
     * Confirming who they are before deleting it, with what they signed in with: [ProfilePromptActions.onPassword] or
     * [ProfilePromptActions.onProvider]. On getting it right, the account is deleted without asking again.
     */
    data class ConfirmIdentity(val method: IdentityMethod, val email: String = "", val working: Boolean = false, val error: String? = null) : ProfilePrompt

    /** Something could not be done. */
    data class Problem(val message: String) : ProfilePrompt
}

enum class IdentityMethod { Password, Google, Apple }

@Immutable
class ProfilePromptActions(
    val onDismiss: () -> Unit,
    val onSaveName: (String) -> Unit,
    /** They changed what is written: what was wrong with the name goes away. */
    val onNameEdited: () -> Unit,
    val onDeleteAccount: () -> Unit,
    val onPassword: (String) -> Unit,
    /** Opens Google's picker or Apple's sheet; null if it is not available on this platform. */
    val onProvider: (() -> Unit)?,
)
