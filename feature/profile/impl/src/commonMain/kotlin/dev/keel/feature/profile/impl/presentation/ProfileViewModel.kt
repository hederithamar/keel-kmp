package dev.keel.feature.profile.impl.presentation

import dev.keel.foundation.common.Texts
import dev.keel.feature.profile.impl.dashboard.NoProfileGroups
import dev.keel.feature.profile.impl.dashboard.ProfileGroups
import dev.keel.foundation.onboarding.tips.Tips
import dev.keel.foundation.domain.NoAnalytics
import dev.keel.foundation.domain.AnalyticsTracker
import dev.keel.foundation.domain.AnalyticsEvents
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.map
import dev.keel.foundation.domain.SavedRepository
import androidx.lifecycle.viewModelScope
import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.content.HostedContent
import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.domain.AccountRepository
import dev.keel.foundation.domain.AuthRepository
import dev.keel.foundation.domain.UserProfileRepository
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.model.AppleCredential
import dev.keel.foundation.model.User
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * What Profile paints, in a single state: the person, their counters and where deleting the account or changing the name stands.
 */
data class ProfileUiState(
    /** The person; null without a session. */
    val user: User? = null,
    /** How many things they have in Saved. */
    val savedCount: Int = 0,
    /** How many news items they have not seen (Profile › What's new); null = none current and the row does not show. */
    val unseenNews: Int? = null,
    /** The account is being deleted (or confirming who they are in order to delete it). */
    val deleting: Boolean = false,
    /** Why it could not be deleted. */
    val error: String? = null,
    /**
     * Asks to confirm who they are before deleting the account: Firebase only deletes it if they signed in recently. It is what they signed in with
     * ("password", "google.com" or "apple.com"); null = not needed.
     */
    val reauth: String? = null,
    val reauthError: String? = null,
    val savingName: Boolean = false,
    /** Gathering their data to download it. */
    val exporting: Boolean = false,
    /** Their data already gathered (JSON), to hand it over once through the share menu. */
    val export: String? = null,
    val nameError: String? = null,
) {
    /**
     * Already confirmed and deleting: the wait that covers everything until the session closes. While they are asked to confirm
     * who they are, no: there the wait goes on the dialog's button.
     */
    val showDeleting: Boolean get() = deleting && reauth == null
}

/**
 * Profile reads the shared user (null in guest mode) and can sign out. It does not navigate:
 * AppShell observes the session and decides where to go when it becomes null.
 */
@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class ProfileViewModel(
    sessionRepository: SessionRepository,
    private val authRepository: AuthRepository,
    private val accounts: AccountRepository,
    private val profiles: UserProfileRepository,
    saved: SavedRepository,
    config: AppConfig,
    private val content: HostedContent,
    private val tips: Tips,
    private val capabilities: dev.keel.feature.profile.impl.dashboard.ProfileCapabilities,
    private val analytics: AnalyticsTracker = NoAnalytics,
    /** The options as data, for a project that draws its own Profile. */
    internal val options: ProfileGroups = NoProfileGroups,
) : ViewModel() {

    /**
     * Profile assembled by the server: what the app opens from Profile (what it does not provide does not show) and that the shortcuts are recomputed
     * on opening it.
     */
    fun opened(saved: Boolean, news: Boolean, roles: Boolean, steps: Boolean, hidden: Boolean) {
        capabilities.value.value = dev.keel.feature.profile.impl.dashboard.ProfileCapabilities.Capabilities(saved, news, roles, steps, hidden)
        capabilities.refresh()
    }

    /** To confirm with Google before deleting the account (null = no Google button). */
    val googleWebClientId: String? = config.googleWebClientId

    /** To confirm with Apple: whether it is configured, and the site of its page on Android and desktop. */
    val appleEnabled: Boolean = config.appleSignIn
    val siteBaseUrl: String? = config.layoutsBaseUrl

    /** With which backend release the app is ("2026.11.26.1"), for the profile footer and reports. */
    val contentRelease: String? get() = content.release

    private val savedCount: StateFlow<Int> = saved.items.map { it.size }.stateIn(viewModelScope, SharingStarted.Eagerly, saved.items.value.size)

    /**
     * The person, with the name from their profile (Firestore, loaded on opening the app) if it already arrived: so a name changed on
     * another device shows here. The session's is the one from when they signed in on this device.
     */
    private val user: StateFlow<User?> = kotlinx.coroutines.flow.combine(sessionRepository.currentUser, profiles.profile) { u, p ->
        u?.let { if (p != null && p.uid == it.id && p.name.isNotBlank()) it.copy(name = p.name) else it }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, sessionRepository.currentUser.value)

    // Before `init`: on iOS the first load runs immediately and would find it uncreated.
    private val local = MutableStateFlow(ProfileUiState())

    val state: StateFlow<ProfileUiState> = kotlinx.coroutines.flow.combine(local, user, savedCount) { s, u, n ->
        s.copy(user = u, savedCount = n)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ProfileUiState(user = user.value, savedCount = savedCount.value))

    init {
        // What was chosen (branch, groups) may arrive from the server after the profile opens.
        viewModelScope.launch { profiles.profile.collect { refreshNews() } }
    }

    /** On opening or returning to the profile: the news they have not seen. */
    fun refreshNews() {
        viewModelScope.launch {
            val unseen = tips.whatsNew().takeIf { it.isNotEmpty() }?.count { it.unseen }
            local.update { it.copy(unseenNews = unseen) }
        }
    }

    fun logout() {
        viewModelScope.launch { authRepository.logout() }
    }

    /** Gathers everything the app stores about the person; the screen hands it over through the share menu. */
    fun exportData() {
        if (local.value.exporting) return
        local.update { it.copy(exporting = true, error = null) }
        viewModelScope.launch {
            val result = accounts.exportData()
            local.update {
                if (result is Outcome.Success) it.copy(exporting = false, export = result.value)
                else it.copy(exporting = false, error = Texts.Profile.Options.exportFailed)
            }
        }
    }

    fun exportDelivered() = local.update { it.copy(export = null) }

    /** Deletes the account and all its data; when finished the session closes (and AppShell leads to login). */
    fun deleteAccount() {
        if (local.value.deleting) return
        local.update { it.copy(deleting = true) }
        viewModelScope.launch { delete() }
    }

    /**
     * With `deleting` already on. If it goes well, it stays on: the session closes and AppShell leads to login, and
     * meanwhile the screen keeps saying "Deleting your account…" (before, it turned off and it looked like nothing was happening).
     */
    private suspend fun delete() {
        local.update { it.copy(error = null) }
        val result = accounts.deleteAccount()
        if (result is Outcome.Success) {
            analytics.track(AnalyticsEvents.ACCOUNT_DELETE)
            return
        }
        val e = (result as? Outcome.Failure)?.error
        local.update {
            if (e is AppError.RecentLoginRequired) it.copy(deleting = false, reauth = e.provider ?: PASSWORD)
            else it.copy(deleting = false, error = Texts.Profile.Delete.failed)
        }
    }

    /** Confirmed with their password: if correct, the account is deleted. */
    fun confirmWithPassword(password: String) = confirm { authRepository.reauthenticate(password) }

    /** Confirmed with Google: if it is the same account, the account is deleted. */
    fun confirmWithGoogle(idToken: String) = confirm { authRepository.reauthenticateWithGoogle(idToken) }

    /** Confirmed with Apple: if it is the same account, the app's access to Apple is revoked and the account is deleted. */
    fun confirmWithApple(credential: AppleCredential) = confirm { authRepository.reauthenticateWithApple(credential) }

    fun reauthFailed(message: String) {
        local.update { it.copy(reauthError = message) }
    }

    fun cancelReauth() {
        local.update { it.copy(reauth = null, reauthError = null) }
    }

    private fun confirm(call: suspend () -> Outcome<Unit>) {
        if (local.value.deleting) return
        local.update { it.copy(deleting = true, reauthError = null) }
        viewModelScope.launch {
            when (val result = call()) {
                is Outcome.Success -> {
                    local.update { it.copy(reauth = null) }
                    delete()
                }
                is Outcome.Failure -> local.update { it.copy(deleting = false, reauthError = reauthProblem(result.error)) }
            }
        }
    }

    /**
     * Changes their name in the account (session and Profile) and in their Firestore profile. What was already published (programs, notices,
     * roles) keeps the name it went out with. [onDone] closes the sheet on saving.
     */
    fun saveName(name: String, onDone: () -> Unit) {
        if (local.value.savingName) return
        nameProblem(name)?.let { problem -> local.update { it.copy(nameError = problem) }; return }
        val clean = cleanName(name)
        if (clean == user.value?.name) { onDone(); return }
        local.update { it.copy(savingName = true, nameError = null) }
        viewModelScope.launch {
            val result = authRepository.updateName(clean).let { if (it is Outcome.Success) profiles.setName(clean) else it }
            val problem = (result as? Outcome.Failure)?.let {
                if (it.error == AppError.Network) Texts.Common.Errors.network
                else Texts.Profile.Name.saveFailed
            }
            local.update { it.copy(savingName = false, nameError = problem) }
            if (problem == null) onDone()
        }
    }

    fun nameEdited() {
        local.update { it.copy(nameError = null) }
    }

    fun errorShown() {
        local.update { it.copy(error = null) }
    }

    internal companion object {
        private const val PASSWORD = "password"
        const val NAME_MAX = 60

        /** What the name lacks to be saved; null if fine. */
        fun nameProblem(name: String): String? {
            val clean = name.trim()
            return when {
                clean.length < 2 -> Texts.Profile.Name.empty
                clean.length > NAME_MAX -> Texts.Profile.Name.tooLong(NAME_MAX)
                else -> null
            }
        }

        /** The name as it is saved: no spaces at the sides nor doubled in the middle. */
        fun cleanName(name: String): String = name.trim().replace(Regex("\\s+"), " ")

        /** Why it could not be confirmed who they are, said to the person. */
        fun reauthProblem(error: AppError): String = when (error) {
            AppError.InvalidCredentials -> Texts.Profile.Reauth.wrongPassword
            AppError.WrongAccount -> Texts.Profile.Reauth.wrongAccount
            AppError.Network -> Texts.Common.Errors.network
            else -> Texts.Profile.Reauth.failed
        }
    }
}
