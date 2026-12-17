package dev.keel.feature.profile.impl.ui

import dev.keel.foundation.common.AppIdentity
import dev.keel.foundation.share.rememberSharer
import dev.keel.foundation.common.Texts
import dev.keel.foundation.common.AppContact
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import dev.keel.foundation.designsystem.model.TextFieldType
import dev.keel.foundation.designsystem.model.TextFieldModel
import dev.keel.foundation.designsystem.component.KeelTextField
import dev.keel.foundation.auth.rememberGoogleSignInLauncher
import dev.keel.foundation.auth.AppleSignInButton
import dev.keel.foundation.auth.AppleSignInPurpose
import dev.keel.foundation.auth.AppleSignInResult
import dev.keel.foundation.auth.rememberAppleSignInLauncher
import dev.keel.foundation.model.AppleCredential
import dev.keel.foundation.auth.GoogleSignInResult
import dev.keel.foundation.auth.GoogleSignInButton
import dev.keel.foundation.designsystem.motion.appearIn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import dev.keel.foundation.designsystem.component.KeelListRow
import dev.keel.foundation.designsystem.component.KeelDialog
import dev.keel.foundation.designsystem.component.KeelSheet
import dev.keel.foundation.designsystem.layout.contentWidth
import androidx.compose.foundation.background
import dev.keel.foundation.designsystem.component.KeelIcons
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import dev.keel.foundation.onboarding.ProfileShortcut
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.keel.foundation.designsystem.component.KeelButton
import dev.keel.foundation.designsystem.component.KeelCard
import dev.keel.foundation.designsystem.component.KeelDivider
import dev.keel.foundation.designsystem.component.KeelHighlight
import dev.keel.foundation.designsystem.component.KeelTopBar
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.model.ButtonStyle
import dev.keel.foundation.designsystem.model.CardModel
import dev.keel.foundation.designsystem.model.HighlightModel
import dev.keel.foundation.designsystem.model.TopBarModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.common.AppVersion
import dev.keel.foundation.common.PrivacyPolicy
import androidx.compose.ui.platform.LocalUriHandler
import dev.keel.foundation.model.User
import dev.keel.feature.profile.impl.presentation.ProfileViewModel
import dev.zacsweers.metrox.viewmodel.metroViewModel
import dev.keel.foundation.dashboard.DashboardScreen
import dev.keel.feature.profile.impl.dashboard.ProfileDashboard
import dev.keel.feature.profile.impl.dashboard.ProfileOptionsSlot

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
    val deleting = state.deleting
    var editingName by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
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
    if (user != null) {
        // With a session, Profile is assembled by the server (perfil.json): the blue hero with your name and the groups of
        // `profile.options`. Here only its actions are handled: what opens another screen, change name, sign out and delete.
        DashboardScreen(
            screenId = ProfileDashboard.SCREEN_ID,
            onBack = onBack,
            onOpenProfile = {},
            onAction = { action ->
                when {
                    action == ProfileOptionsSlot.ACTION_NAME -> editingName = true
                    action == ProfileOptionsSlot.ACTION_SAVED -> onOpenSavedItems?.invoke()
                    action == ProfileOptionsSlot.ACTION_NEWS -> onOpenWhatsNew?.invoke()
                    action == ProfileOptionsSlot.ACTION_ROLES -> onOpenRoles?.invoke()
                    action == ProfileOptionsSlot.ACTION_HIDDEN -> onOpenHiddenItems?.invoke()
                    action == ProfileOptionsSlot.ACTION_LOGOUT -> viewModel.logout()
                    action == ProfileOptionsSlot.ACTION_DELETE -> if (!deleting) confirmDelete = true
                    action == ProfileOptionsSlot.ACTION_EXPORT -> viewModel.exportData()
                    action.startsWith(ProfileOptionsSlot.ACTION_STEP) -> onOpenStep?.invoke(action.removePrefix(ProfileOptionsSlot.ACTION_STEP))
                    // The segments, the title on top and the bell: the app opens them.
                    else -> return@DashboardScreen onOpenAction?.invoke(action) == true
                }
                true
            },
        )
    } else {
        ProfileContent(
            user = null,
            onBack = onBack,
            onLogout = viewModel::logout,
            onSignIn = onSignIn,
            onRegister = onRegister,
            onOpenSavedItems = onOpenSavedItems,
            savedCount = state.savedCount,
            onOpenWhatsNew = onOpenWhatsNew,
            unseenNews = state.unseenNews,
        )
    }
    if (confirmDelete) {
        KeelDialog(
            onDismiss = { confirmDelete = false },
            title = Texts.Profile.Delete.title,
            text = Texts.Profile.Delete.text,
            confirmLabel = Texts.Profile.Delete.confirm,
            onConfirm = { confirmDelete = false; viewModel.deleteAccount() },
            dismissLabel = Texts.Common.cancel,
            destructive = true,
        )
    }
    if (editingName) {
        NameSheet(
            current = user?.name.orEmpty(),
            saving = state.savingName,
            error = state.nameError,
            onEditSuccess = viewModel::nameEdited,
            onSave = { viewModel.saveName(it) { editingName = false } },
            onDismiss = { viewModel.nameEdited(); editingName = false },
        )
    }
    state.error?.let { message ->
        KeelDialog(onDismiss = viewModel::errorShown, text = message, confirmLabel = Texts.Profile.gotIt, onConfirm = viewModel::errorShown)
    }
    // While deleting (already confirmed), a wait that covers everything until the session closes and login appears: without
    // it, it looked like nothing was happening. It is the same brand as startup, so the step to login does not jump.
    // Their data already gathered: handed over once, as a file, through the share menu (save, email…).
    val sharer = rememberSharer()
    LaunchedEffect(state.export) {
        val json = state.export ?: return@LaunchedEffect
        sharer.shareFile(
            bytes = json.encodeToByteArray(),
            mime = "application/json",
            fileName = Texts.Profile.Options.exportFileName + ".json",
            caption = Texts.Profile.Options.exportCaption(AppIdentity.NAME),
            title = Texts.Profile.Options.exportData,
        )
        viewModel.exportDelivered()
    }
    if (state.showDeleting) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = {},
            properties = androidx.compose.ui.window.DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false,
                usePlatformDefaultWidth = false,
            ),
        ) {
            dev.keel.foundation.designsystem.component.KeelBrandSplash(
                modifier = Modifier.testTag("profile.deleting"),
                label = Texts.Profile.Delete.working,
            )
        }
    }
    state.reauth?.let { provider ->
        ReauthDialog(
            provider = provider,
            email = user?.email.orEmpty(),
            googleWebClientId = viewModel.googleWebClientId,
            appleEnabled = viewModel.appleEnabled,
            siteBaseUrl = viewModel.siteBaseUrl,
            working = deleting,
            error = state.reauthError,
            onPassword = viewModel::confirmWithPassword,
            onGoogle = viewModel::confirmWithGoogle,
            onGoogleError = viewModel::reauthFailed,
            onApple = viewModel::confirmWithApple,
            onDismiss = viewModel::cancelReauth,
        )
    }
}

/**
 * "Confirm it is you": Firebase only deletes an account if it was signed into recently. With a password, it asks for it; with Google,
 * it opens the picker (the same account must be chosen); with Apple, its sheet or its page, which also revokes the app's access
 * to the Apple account (Apple requires it when deleting the account). On confirming, the account is deleted without asking again.
 */
@Composable
private fun ReauthDialog(
    provider: String,
    email: String,
    googleWebClientId: String?,
    appleEnabled: Boolean,
    siteBaseUrl: String?,
    working: Boolean,
    error: String?,
    onPassword: (String) -> Unit,
    onGoogle: (String) -> Unit,
    onGoogleError: (String) -> Unit,
    onApple: (AppleCredential) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = KeelTheme.colors
    var password by remember { mutableStateOf("") }
    val apple = provider == "apple.com"
    val google = provider == "google.com"
    // With a provider there is no password: the provider's button confirms and "Cancel" closes.
    val external = google || apple
    val launcher = if (google) rememberGoogleSignInLauncher(googleWebClientId) else null
    val appleLauncher = if (apple) rememberAppleSignInLauncher(appleEnabled, siteBaseUrl, AppleSignInPurpose.DeleteAccount) else null
    val scope = rememberCoroutineScope()
    KeelDialog(
        onDismiss = onDismiss,
        title = Texts.Profile.Reauth.title,
        text = if (google) {
            Texts.Profile.Reauth.google(email)
        } else if (apple) {
            Texts.Profile.Reauth.apple
        } else {
            Texts.Profile.Reauth.password
        },
        confirmLabel = if (external) Texts.Common.cancel else Texts.Profile.Delete.confirm,
        onConfirm = { if (external) onDismiss() else onPassword(password) },
        dismissLabel = if (external) null else Texts.Common.cancel,
        destructive = !external,
        confirmEnabled = external || (password.isNotEmpty() && !working),
    ) {
        if (apple) {
            if (appleLauncher != null) {
                AppleSignInButton(
                    loading = working,
                    onClick = {
                        scope.launch {
                            when (val result = appleLauncher.signIn()) {
                                is AppleSignInResult.Success -> onApple(result.credential)
                                AppleSignInResult.Cancelled -> Unit
                                is AppleSignInResult.Failure -> onGoogleError(Texts.Profile.Reauth.appleFailed)
                            }
                        }
                    },
                )
            } else {
                Text(Texts.Profile.Reauth.appleUnavailable, style = KeelTheme.typography.bodyMedium, color = colors.textSecondary.color)
            }
        } else if (google) {
            if (launcher != null) {
                GoogleSignInButton(
                    loading = working,
                    onClick = {
                        scope.launch {
                            when (val result = launcher.signIn()) {
                                is GoogleSignInResult.Success -> onGoogle(result.idToken)
                                GoogleSignInResult.Cancelled -> Unit
                                GoogleSignInResult.NoAccount -> onGoogleError(Texts.Profile.Reauth.noGoogleAccount)
                                is GoogleSignInResult.Failure -> onGoogleError(Texts.Profile.Reauth.googleFailed)
                            }
                        }
                    },
                )
            } else {
                Text(Texts.Profile.Reauth.googleUnavailable, style = KeelTheme.typography.bodyMedium, color = colors.textSecondary.color)
            }
        } else {
            KeelTextField(
                model = TextFieldModel(label = Texts.Common.password, value = password, type = TextFieldType.Password, imeDone = true, enabled = !working),
                onValueChange = { password = it },
            )
        }
        error?.let { Text(it, style = KeelTheme.typography.bodySmall, color = colors.error.color) }
    }
}

/** With a session: account data and "Sign out". Without a session (guest mode): what is gained with an account. */
@Composable
internal fun ProfileContent(
    user: User?,
    onBack: () -> Unit,
    onLogout: () -> Unit,
    onSignIn: () -> Unit,
    onRegister: () -> Unit,
    onOpenRoles: (() -> Unit)? = null,
    shortcuts: List<Pair<String, ProfileShortcut>> = emptyList(),
    onOpenStep: (String) -> Unit = {},
    deleting: Boolean = false,
    onDeleteAccount: () -> Unit = {},
    onOpenSavedItems: (() -> Unit)? = null,
    savedCount: Int = 0,
    contentRelease: String? = null,
    onEditName: () -> Unit = {},
    onOpenWhatsNew: (() -> Unit)? = null,
    /** How many news items they have not seen; null = no current news (the row does not show). */
    unseenNews: Int? = null,
    onOpenHiddenItems: (() -> Unit)? = null,
) {
    Scaffold(
        topBar = { KeelTopBar(TopBarModel(title = if (user != null) Texts.Common.profile else Texts.Profile.accountTitle, showBack = true), onBack = onBack) },
        containerColor = KeelTheme.colors.background.color,
    ) { padding ->
        // With scroll: with all the sections it does not fit on a phone (and "Delete my account" ended up out of sight).
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).contentWidth().padding(Spacing.m),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.l),
        ) {
            // Saved also works without a session (what is saved is added on signing in): it goes in both views, below
            // the person's card or the guest notice.
            val news = onOpenWhatsNew?.takeIf { unseenNews != null && user != null }
            val saved: (@Composable () -> Unit)? = if (onOpenSavedItems != null || news != null) {
                { SavedGroup(savedCount, onOpenSavedItems, unseenNews ?: 0, news) }
            } else null
            // With a session, Profile is the server's dashboard (see ProfileScreen); here the guest view remains.
            Guest(onSignIn, onRegister, saved)
        }
    }
}

/**
 * "What is yours": Saved, with how many things they have, and What's new (with how many they have not seen) if there are news items.
 */
@Composable
private fun SavedGroup(savedCount: Int, onOpen: (() -> Unit)?, unseenNews: Int, onOpenWhatsNew: (() -> Unit)?) {
    Group(Texts.Profile.yours) {
        if (onOpen != null) ProfileRow(
            icon = ProfileGlyphs.Bookmark,
            title = Texts.Common.saved,
            value = Texts.Profile.Saved.rowSummary(savedCount),
            onClick = onOpen,
        )
        if (onOpen != null && onOpenWhatsNew != null) Divider()
        // What is unseen (features and content), in a red counter.
        if (onOpenWhatsNew != null) KeelListRow(
            title = Texts.Common.whatsNew,
            subtitle = if (unseenNews == 0) Texts.Profile.News.rowSeen else Texts.Profile.News.rowUnseen,
            icon = KeelIcons.Gift,
            showChevron = true,
            onClick = onOpenWhatsNew,
            trailing = if (unseenNews > 0) {
                {
                    Text(
                        "$unseenNews",
                        style = KeelTheme.typography.labelMedium,
                        color = KeelTheme.colors.onBrand.color,
                        modifier = Modifier.background(KeelTheme.colors.error.color, RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            } else null,
        )
    }
}

/**
 * Change their name: the field already has the current one, "Save" activates when it changes. What was already published keeps the name
 * it went out with; hence the note.
 */
@Composable
private fun NameSheet(
    current: String,
    saving: Boolean,
    error: String?,
    onEditSuccess: () -> Unit,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(current) }
    val changed = name.trim() != current && name.isNotBlank()
    KeelSheet(onDismiss = onDismiss, title = Texts.Profile.Name.title) {
        Text(
            Texts.Profile.Name.note,
            style = KeelTheme.typography.bodyMedium,
            color = KeelTheme.colors.textSecondary.color,
            modifier = Modifier.padding(bottom = Spacing.m),
        )
        KeelTextField(
            TextFieldModel(label = Texts.Profile.Name.label, value = name, error = error, enabled = !saving, imeDone = true),
            onValueChange = { name = it.take(ProfileViewModel.NAME_MAX + 10); onEditSuccess() },
            onDone = { if (changed) onSave(name) },
        )
        Spacer(Modifier.height(Spacing.m))
        KeelButton(ButtonModel(Texts.Common.save, enabled = changed, loading = saving), onClick = { onSave(name) })
    }
}

@Composable
private fun Group(title: String, index: Int = 1, content: @Composable () -> Unit) {
    val colors = KeelTheme.colors
    Column(Modifier.appearIn(index), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text(title.uppercase(), style = KeelTheme.text.eyebrow, color = colors.textAccent.color, modifier = Modifier.padding(start = Spacing.xs))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(KeelTheme.shapes.large.dp)).background(colors.surface.color)) { content() }
    }
}

@Composable
private fun Divider() = KeelDivider(inset = 64.dp)

/** A row: icon in its box, title and value; with [onClick], the arrow. */
@Composable
private fun ProfileRow(icon: ImageVector, title: String, value: String? = null, tint: Color? = null, tag: String? = null, onClick: (() -> Unit)? = null) =
    KeelListRow(title = title, subtitle = value, icon = icon, tint = tint, titleColor = tint, showChevron = onClick != null, onClick = onClick,
        modifier = tag?.let { Modifier.testTag(it) } ?: Modifier)

/** Line icons of the profile that are not in the design system's set. */
private object ProfileGlyphs {
    val Sliders by lazy { line("sliders", "M4 7h10", "M18 7h2", "M4 17h4", "M12 17h8", "M16 5v4", "M10 15v4") }
    val Shield by lazy { line("shield", "M12 3l7 3v6c0 4.5-3 7.5-7 9-4-1.5-7-4.5-7-9V6z", "M9 12l2 2 4-4") }
    val Logout by lazy { line("logout", "M10 5H6a2 2 0 0 0-2 2v10a2 2 0 0 0 2 2h4", "M15 8l4 4-4 4", "M19 12H9") }
    val Bookmark by lazy { line("bookmark", "M6 4h12v16l-6-4-6 4z") }
    val Trash by lazy { line("trash", "M5 7h14", "M10 11v6", "M14 11v6", "M6 7l1 13h10l1-13", "M9 7V4h6v3") }
    val Mail by lazy { line("mail", "M4 6h16v12H4z", "M4 7l8 6 8-6") }
    val EyeOff by lazy { line("eye-off", "M4 4l16 16", "M10 5.2A9 9 0 0 1 12 5c5 0 8.5 4 10 7a15 15 0 0 1-3 3.9", "M6.5 6.8A14 14 0 0 0 2 12c1.500 3 5 7 10 7a9.500 9.500 0 0 0 4.500-1.100", "M9.900 9.900a3 3 0 0 0 4.200 4.200") }
    val Chevron by lazy { line("chevron", "M9 6l6 6-6 6") }

    private fun line(name: String, vararg paths: String): ImageVector =
        ImageVector.Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .apply {
                paths.forEach { d ->
                    addPath(
                        pathData = PathParser().parsePathString(d).toNodes(),
                        stroke = SolidColor(Color.Black),
                        strokeLineWidth = 1.75f,
                        strokeLineCap = StrokeCap.Round,
                        strokeLineJoin = StrokeJoin.Round,
                    )
                }
            }.build()
}

@Composable
private fun Guest(onSignIn: () -> Unit, onRegister: () -> Unit, saved: (@Composable () -> Unit)?) {
    val colors = KeelTheme.colors
    Column(
        modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        saved?.let {
            // What is saved as a guest is the only "yours" without an account: it goes before what is gained with one.
            it()
            Spacer(Modifier.height(Spacing.s))
        }
        KeelHighlight(
            HighlightModel(
                eyebrow = Texts.Profile.Guest.eyebrow,
                text = Texts.Profile.Guest.text,
            ),
        )
        KeelCard(CardModel(title = Texts.Profile.Guest.branchTitle, subtitle = Texts.Profile.Guest.branchText))
        KeelCard(CardModel(title = Texts.Profile.Guest.saveTitle, subtitle = Texts.Profile.Guest.saveText))
        KeelCard(CardModel(title = Texts.Profile.Guest.groupsTitle, subtitle = Texts.Profile.Guest.groupsText))
        Spacer(Modifier.height(Spacing.s))
        KeelButton(model = ButtonModel(text = Texts.Profile.Guest.signIn), onClick = onSignIn)
        KeelButton(model = ButtonModel(text = Texts.Profile.Guest.createAccount, style = ButtonStyle.Secondary), onClick = onRegister)
        Text(
            Texts.Profile.Guest.footnote,
            style = KeelTheme.typography.bodySmall,
            color = colors.textSecondary.color,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
