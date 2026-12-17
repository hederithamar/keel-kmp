package dev.keel.foundation.data.repository

import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.data.local.ProfileLocalDataSource
import dev.keel.foundation.data.remote.ProfileAlreadyExistsException
import dev.keel.foundation.data.remote.UserProfileRemoteDataSource
import dev.keel.foundation.domain.AccessTokenProvider
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.domain.UserProfileRepository
import dev.keel.foundation.model.BranchRef
import dev.keel.foundation.model.Consent
import dev.keel.foundation.model.Preferences
import kotlin.time.Clock
import dev.keel.foundation.model.User
import dev.keel.foundation.model.UserProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.io.IOException

/**
 * - With [remote] (Firestore): reads it and, the first time, creates it with the name and email from sign-in.
 *   Stores an encrypted copy ([local]) for when there is no network.
 * - Without [remote] (fake backend): the profile is the signed-in user and never leaves the device.
 * It only exposes the profile of the user with a session: another user's (or none, without a session) is null.
 */
class DefaultUserProfileRepository internal constructor(
    private val remote: UserProfileRemoteDataSource?,
    private val local: ProfileLocalDataSource,
    private val tokens: AccessTokenProvider,
    private val session: SessionRepository,
) : UserProfileRepository {

    private val loaded = MutableStateFlow<UserProfile?>(session.currentUser.value?.let { local.read(it.id) })

    override val profile: Flow<UserProfile?> =
        combine(session.currentUser, loaded) { user, profile -> profile?.takeIf { it.uid == user?.id } }.distinctUntilChanged()

    override fun current(): UserProfile? = loaded.value?.takeIf { it.uid == session.currentUser.value?.id }

    override suspend fun load(user: User): Outcome<UserProfile> {
        val fromLogin = UserProfile(uid = user.id, name = user.name, email = user.email)
        if (remote == null) return Outcome.Success(publish(local.read(user.id) ?: fromLogin))
        return try {
            val token = tokens.accessToken() ?: return Outcome.Failure(AppError.Unknown(IllegalStateException("No session")))
            val profile = remote.get(user.id, token) ?: createOrRead(fromLogin, token)
            Outcome.Success(publish(profile))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Offline (or the server failed): the last good copy, and if there is none, what sign-in provided.
            publish(local.read(user.id) ?: fromLogin)
            Outcome.Failure(if (e is IOException) AppError.Network else AppError.Unknown(e))
        }
    }

    override suspend fun setName(name: String): Outcome<Unit> {
        val clean = name.trim()
        return update(change = { it.copy(name = clean) }, remoteWrite = { uid, token -> remote?.setName(uid, clean, token) })
    }

    override suspend fun setBranch(branch: BranchRef?): Outcome<Unit> {
        val profile = current() ?: return Outcome.Failure(AppError.Unknown(IllegalStateException("No profile")))
        return try {
            if (remote != null) {
                val token = tokens.accessToken() ?: return Outcome.Failure(AppError.Unknown(IllegalStateException("No session")))
                remote.setBranch(profile.uid, branch, token)
            }
            publish(profile.copy(branch = branch))
            Outcome.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Outcome.Failure(if (e is IOException) AppError.Network else AppError.Unknown(e))
        }
    }

    override suspend fun setOtherBranches(branches: List<BranchRef>): Outcome<Unit> {
        val profile = current() ?: return Outcome.Failure(AppError.Unknown(IllegalStateException("No profile")))
        // Without removing the principal: when it changes (DefaultMyBranchRepository.makePrincipal), the previous one enters the
        // list while it is still the principal; this filter used to take it out and it was lost. Whoever reads the list omits it.
        val list = branches.distinctBy { it.id }.take(UserProfile.MAX_OTHER_BRANCHES)
        return try {
            if (remote != null) {
                val token = tokens.accessToken() ?: return Outcome.Failure(AppError.Unknown(IllegalStateException("No session")))
                remote.setOtherBranches(profile.uid, list, token)
            }
            publish(profile.copy(otherBranches = list))
            Outcome.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Outcome.Failure(if (e is IOException) AppError.Network else AppError.Unknown(e))
        }
    }

    override suspend fun acceptConsent(version: String, sensitive: Boolean): Outcome<Unit> {
        val profile = current() ?: return Outcome.Failure(AppError.Unknown(IllegalStateException("No profile")))
        val consent = Consent(version, Clock.System.now().toEpochMilliseconds(), sensitive)
        return try {
            if (remote != null) {
                val token = tokens.accessToken() ?: return Outcome.Failure(AppError.Unknown(IllegalStateException("No session")))
                remote.setConsent(profile.uid, consent, token)
            }
            publish(profile.copy(consent = consent))
            Outcome.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Outcome.Failure(if (e is IOException) AppError.Network else AppError.Unknown(e))
        }
    }

    override suspend fun setGroups(ids: List<String>): Outcome<Unit> {
        return update(
            change = { it.copy(groups = ids.distinct()) },
            remoteWrite = { uid, token -> remote?.setStrings(uid, "groups", ids.distinct(), token) },
        )
    }

    override suspend fun markOnboardingSeen(stepId: String): Outcome<Unit> {
        val seen = current()?.onboarding.orEmpty()
        if (stepId in seen) return Outcome.Success(Unit)
        return update(
            change = { it.copy(onboarding = it.onboarding + stepId) },
            remoteWrite = { uid, token -> remote?.setStrings(uid, "onboarding", (seen + stepId).toList(), token) },
        )
    }

    override suspend fun setPreferences(preferences: Preferences): Outcome<Unit> {
        if (current()?.preferences == preferences) return Outcome.Success(Unit)
        return update(
            change = { it.copy(preferences = preferences) },
            remoteWrite = { uid, token -> remote?.setPreferences(uid, preferences, token) },
        )
    }

    /** Stores a profile change: in Firestore (if there is one) and in the local copy. */
    private suspend fun update(
        change: (UserProfile) -> UserProfile,
        remoteWrite: suspend (uid: String, token: String) -> Unit?,
    ): Outcome<Unit> {
        val profile = current() ?: return Outcome.Failure(AppError.Unknown(IllegalStateException("No profile")))
        return try {
            if (remote != null) {
                val token = tokens.accessToken() ?: return Outcome.Failure(AppError.Unknown(IllegalStateException("No session")))
                remoteWrite(profile.uid, token)
            }
            publish(change(profile))
            Outcome.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Outcome.Failure(if (e is IOException) AppError.Network else AppError.Unknown(e))
        }
    }

    private suspend fun createOrRead(profile: UserProfile, token: String): UserProfile = try {
        remote!!.create(profile, token)
        profile
    } catch (e: ProfileAlreadyExistsException) {
        remote!!.get(profile.uid, token) ?: profile
    }

    private fun publish(profile: UserProfile): UserProfile {
        local.write(profile)
        loaded.value = profile
        return profile
    }
}
