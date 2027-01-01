package dev.keel.feature.profile.impl.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.keel.feature.profile.api.GuestProfileActions
import dev.keel.feature.profile.api.GuestProfileDesign
import dev.keel.feature.profile.api.GuestProfileState
import dev.keel.feature.profile.api.IdentityMethod
import dev.keel.feature.profile.api.ProfileActions
import dev.keel.feature.profile.api.ProfileDesign
import dev.keel.feature.profile.api.ProfilePrompt
import dev.keel.feature.profile.api.ProfilePromptActions
import dev.keel.feature.profile.api.ProfilePromptDesign
import dev.keel.feature.profile.api.ProfileState
import dev.keel.feature.profile.impl.dashboard.ProfileDashboard
import dev.keel.feature.profile.impl.dashboard.ProfileGroups
import dev.keel.feature.profile.impl.dashboard.ProfileOptionsSlot
import dev.keel.feature.profile.impl.presentation.ProfileUiState
import dev.keel.feature.profile.impl.presentation.ProfileViewModel
import dev.keel.feature.startup.api.StartupActions
import dev.keel.feature.startup.api.StartupDesign
import dev.keel.feature.startup.api.StartupState
import dev.keel.foundation.auth.AppleSignInPurpose
import dev.keel.foundation.auth.AppleSignInResult
import dev.keel.foundation.auth.GoogleSignInResult
import dev.keel.foundation.auth.rememberAppleSignInLauncher
import dev.keel.foundation.auth.rememberGoogleSignInLauncher
import dev.keel.foundation.common.AppIdentity
import dev.keel.foundation.common.Texts
import dev.keel.foundation.common.attempt
import dev.keel.foundation.dashboard.DashboardScreen
import dev.keel.foundation.designsystem.component.KeelBrandSplash
import dev.keel.foundation.model.ActionUri
import dev.keel.foundation.model.AppleCredential
import dev.keel.foundation.model.User
import dev.keel.foundation.navigation.screenDesign
import dev.keel.foundation.share.rememberSharer
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.launch

/** What Profile asks on top of itself because the person chose it; the rest comes from the ViewModel. */
private enum class Asking { Name, Delete }

/**
 * What Profile does, without drawing it. With a session it goes to the project's [ProfileDesign] or, without one, the server
 * assembles it (`perfil.json`); without a session, to the [GuestProfileDesign] or the base's. What it asks for, on top of any of them.
 */
@Composable
internal fun ProfileScreen(
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    onRegister: () -> Unit,
    onOpenRoles: (() -> Unit)? = null,
    onOpenStep: ((String) -> Unit)? = null,
    onOpenSavedItems: (() -> Unit)? = null,
    onOpenWhatsNew: (() -> Unit)? = null,
    onOpenHiddenItems: (() -> Unit)? = null,
    onOpenAction: ((String) -> Boolean)? = null,
    viewModel: ProfileViewModel = metroViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refreshNews() }
    val user = state.user
    var asking by remember { mutableStateOf<Asking?>(null) }
    var linkFailed by remember { mutableStateOf(false) }
    // During composition (not in an effect): the first frame already knows which rows go.
    remember(onOpenSavedItems, onOpenWhatsNew, onOpenRoles, onOpenStep, onOpenHiddenItems) {
        viewModel.opened(
            saved = onOpenSavedItems != null,
            news = onOpenWhatsNew != null,
            roles = onOpenRoles != null,
            steps = onOpenStep != null,
            hidden = onOpenHiddenItems != null,
        )
    }
    // Profile's own actions: what opens another screen, change name, sign out and delete. True if it was one of them.
    val onAction: (String) -> Boolean = { action ->
        var handled = true
        when {
            action == ProfileOptionsSlot.ACTION_NAME -> asking = Asking.Name
            action == ProfileOptionsSlot.ACTION_SAVED -> onOpenSavedItems?.invoke()
            action == ProfileOptionsSlot.ACTION_NEWS -> onOpenWhatsNew?.invoke()
            action == ProfileOptionsSlot.ACTION_ROLES -> onOpenRoles?.invoke()
            action == ProfileOptionsSlot.ACTION_HIDDEN -> onOpenHiddenItems?.invoke()
            action == ProfileOptionsSlot.ACTION_LOGOUT -> viewModel.logout()
            action == ProfileOptionsSlot.ACTION_DELETE -> if (!state.deleting) asking = Asking.Delete
            action == ProfileOptionsSlot.ACTION_EXPORT -> viewModel.exportData()
            action.startsWith(ProfileOptionsSlot.ACTION_STEP) -> onOpenStep?.invoke(action.removePrefix(ProfileOptionsSlot.ACTION_STEP))
            // The segments, the title on top and the bell: the app opens them.
            else -> handled = onOpenAction?.invoke(action) == true
        }
        handled
    }
    val design = screenDesign<ProfileDesign>()
    when {
        user == null -> GuestScreen(state, onBack, onSignIn, onRegister, onOpenSavedItems)
        design != null -> OwnProfile(design, user, viewModel.options, onBack, onAction, onLinkFail = { linkFailed = true })
        // Assembled by the server: the blue hero with your name and the groups of `profile.options`.
        else -> DashboardScreen(screenId = ProfileDashboard.SCREEN_ID, onBack = onBack, onOpenProfile = {}, onAction = onAction)
    }
    val prompt = when {
        state.reauth != null -> null
        asking == Asking.Delete -> ProfilePrompt.DeleteAccount
        asking == Asking.Name -> ProfilePrompt.ChangeName(user?.name.orEmpty(), state.savingName, state.nameError)
        linkFailed -> ProfilePrompt.Problem(Texts.Dashboard.linkFailed)
        else -> state.error?.let { ProfilePrompt.Problem(it) }
    }
    prompt?.let {
        Prompt(
            it,
            ProfilePromptActions(
                onDismiss = {
                    if (asking == Asking.Name) viewModel.nameEdited()
                    if (it is ProfilePrompt.Problem) viewModel.errorShown()
                    asking = null
                    linkFailed = false
                },
                onSaveName = { name -> viewModel.saveName(name) { asking = null } },
                onNameEdited = viewModel::nameEdited,
                onDeleteAccount = {
                    asking = null
                    viewModel.deleteAccount()
                },
                onPassword = {},
                onProvider = null,
            ),
        )
    }
    state.reauth?.let { provider ->
        ConfirmIdentity(
            provider = provider,
            email = user?.email.orEmpty(),
            state = state,
            setup = IdentitySetup(viewModel.googleWebClientId, viewModel.appleEnabled, viewModel.siteBaseUrl),
            onPassword = viewModel::confirmWithPassword,
            onGoogle = viewModel::confirmWithGoogle,
            onApple = viewModel::confirmWithApple,
            onFail = viewModel::reauthFailed,
            onDismiss = viewModel::cancelReauth,
        )
    }
    DeliverExport(state.export, onDeliver = viewModel::exportDelivered)
    if (state.showDeleting) Deleting()
}

@Composable
private fun Prompt(prompt: ProfilePrompt, actions: ProfilePromptActions) {
    screenDesign<ProfilePromptDesign>()?.Content(prompt, actions) ?: ProfilePrompts(prompt, actions)
}

@Composable
private fun GuestScreen(state: ProfileUiState, onBack: () -> Unit, onSignIn: () -> Unit, onRegister: () -> Unit, onOpenSavedItems: (() -> Unit)?) {
    val shown = GuestProfileState(savedCount = state.savedCount)
    val actions = GuestProfileActions(onBack = onBack, onSignIn = onSignIn, onRegister = onRegister, onSaved = onOpenSavedItems)
    screenDesign<GuestProfileDesign>()?.Content(shown, actions) ?: GuestProfile(shown, actions)
}

/** Profile drawn by the project: the same options the server's has, read again each time something in them changes. */
@Composable
private fun OwnProfile(
    design: ProfileDesign,
    user: User,
    options: ProfileGroups,
    onBack: () -> Unit,
    onAction: (String) -> Boolean,
    onLinkFail: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val content by remember(options) { options.read() }.collectAsState(remember(options) { options.snapshot() })
    val open: (String) -> Unit = { action ->
        // With no app to open it (e.g. "mailto:" on desktop) the system throws an exception.
        if (!onAction(action) && !(ActionUri.isExternal(action) && attempt { uriHandler.openUri(action) }.isSuccess)) onLinkFail()
    }
    design.Content(
        ProfileState(user = user, lead = content.lead, groups = content.groups, version = content.version),
        ProfileActions(
            onBack = onBack,
            onOption = { open(it.action) },
            onChangeName = { open(ProfileOptionsSlot.ACTION_NAME) },
            onOpen = open,
        ),
    )
}

/** What Google and Apple need to confirm who they are. */
private class IdentitySetup(val googleWebClientId: String?, val appleEnabled: Boolean, val siteBaseUrl: String?)

/** Opens what they signed in with ([provider]), or asks for the password, before deleting the account. */
@Composable
private fun ConfirmIdentity(
    provider: String,
    email: String,
    state: ProfileUiState,
    setup: IdentitySetup,
    onPassword: (String) -> Unit,
    onGoogle: (idToken: String) -> Unit,
    onApple: (AppleCredential) -> Unit,
    onFail: (message: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val method = when (provider) {
        "apple.com" -> IdentityMethod.Apple
        "google.com" -> IdentityMethod.Google
        else -> IdentityMethod.Password
    }
    val scope = rememberCoroutineScope()
    val google = if (method == IdentityMethod.Google) rememberGoogleSignInLauncher(setup.googleWebClientId) else null
    val apple = if (method == IdentityMethod.Apple) {
        rememberAppleSignInLauncher(setup.appleEnabled, setup.siteBaseUrl, AppleSignInPurpose.DeleteAccount)
    } else {
        null
    }
    val withGoogle: (() -> Unit)? = google?.let { launcher ->
        {
            scope.launch {
                when (val result = launcher.signIn()) {
                    is GoogleSignInResult.Success -> onGoogle(result.idToken)
                    GoogleSignInResult.Cancelled -> Unit
                    GoogleSignInResult.NoAccount -> onFail(Texts.Profile.Reauth.noGoogleAccount)
                    is GoogleSignInResult.Failure -> onFail(Texts.Profile.Reauth.googleFailed)
                }
            }
        }
    }
    val withApple: (() -> Unit)? = apple?.let { launcher ->
        {
            scope.launch {
                when (val result = launcher.signIn()) {
                    is AppleSignInResult.Success -> onApple(result.credential)
                    AppleSignInResult.Cancelled -> Unit
                    is AppleSignInResult.Failure -> onFail(Texts.Profile.Reauth.appleFailed)
                }
            }
        }
    }
    Prompt(
        ProfilePrompt.ConfirmIdentity(method, email, working = state.deleting, error = state.reauthError),
        ProfilePromptActions(
            onDismiss = onDismiss,
            onSaveName = {},
            onNameEdited = {},
            onDeleteAccount = {},
            onPassword = onPassword,
            onProvider = withGoogle ?: withApple,
        ),
    )
}

/** Their data already gathered: handed over once, as a file, through the share menu (save, email…). */
@Composable
private fun DeliverExport(export: String?, onDeliver: () -> Unit) {
    val sharer = rememberSharer()
    val currentOnDeliver by rememberUpdatedState(onDeliver)
    LaunchedEffect(export) {
        val json = export ?: return@LaunchedEffect
        sharer.shareFile(
            bytes = json.encodeToByteArray(),
            mime = "application/json",
            fileName = Texts.Profile.Options.exportFileName + ".json",
            caption = Texts.Profile.Options.exportCaption(AppIdentity.NAME),
            title = Texts.Profile.Options.exportData,
        )
        currentOnDeliver()
    }
}

/**
 * While deleting (already confirmed), a wait that covers everything until the session closes and login appears: without
 * it, it looked like nothing was happening. It is the same brand as startup, so the step to login does not jump.
 */
@Composable
private fun Deleting() {
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false, usePlatformDefaultWidth = false),
    ) {
        val label = Texts.Profile.Delete.working
        screenDesign<StartupDesign>()?.Content(StartupState(label), StartupActions())
            ?: KeelBrandSplash(modifier = Modifier.testTag("profile.deleting"), label = label)
    }
}
