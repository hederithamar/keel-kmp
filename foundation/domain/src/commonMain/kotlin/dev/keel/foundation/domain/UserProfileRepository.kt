package dev.keel.foundation.domain

import dev.keel.foundation.common.Texts
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.model.BranchRef
import dev.keel.foundation.model.Preferences
import dev.keel.foundation.model.User
import dev.keel.foundation.model.UserProfile
import kotlinx.coroutines.flow.Flow

/**
 * Profile of the signed-in user. Startup loads it (PostAuth phase) and screens read it,
 * for example the SDUI variables (`{{user.address.label}}`).
 */
/**
 * What a document ends up with for someone with no name (the rules ask for one). It is what is stored and shown, never
 * a key: to know whether someone has a name, ask [signingName], do not compare against this text.
 */
val UNNAMED: String get() = Texts.Common.noName

/** The name the person signs what they give, request or report with: the profile's or, if it has not loaded yet, the account's; null if they have none. */
fun signingName(profile: String?, account: String?, max: Int = 100): String? = (profile ?: account)?.trim()?.take(max)?.ifBlank { null }

interface UserProfileRepository {
    /** The signed-in user's profile; null without a session or while it has not loaded. */
    val profile: Flow<UserProfile?>

    fun current(): UserProfile?

    /** Fetches it from the server and, if it is the first time, creates it with [user]'s data. Without network it uses the saved copy. */
    suspend fun load(user: User): Outcome<UserProfile>

    /** Changes the profile's name (what others see on what they publish afterward). It only touches `name`. */
    suspend fun setName(name: String): Outcome<Unit> = Outcome.Success(Unit)

    /** Saves the branch chosen in the profile (null removes it). Requires a session. */
    suspend fun setBranch(branch: BranchRef?): Outcome<Unit>

    /** The other branches they also visit (up to 3). It only touches `otherBranches`. */
    suspend fun setOtherBranches(branches: List<BranchRef>): Outcome<Unit> = Outcome.Success(Unit)

    /** Accepts the privacy notice [version]; [sensitive] = also gives express consent for sensitive data. */
    suspend fun acceptConsent(version: String, sensitive: Boolean): Outcome<Unit> = Outcome.Success(Unit)

    /** The groups they take part in (their ids). */
    suspend fun setGroups(ids: List<String>): Outcome<Unit> = Outcome.Success(Unit)

    /** Marks an onboarding step as seen (done or skipped). */
    suspend fun markOnboardingSeen(stepId: String): Outcome<Unit> = Outcome.Success(Unit)

    /** Saves what they chose for the app (reminder, notices) in their account. Requires a session. */
    suspend fun setPreferences(preferences: Preferences): Outcome<Unit> = Outcome.Success(Unit)
}
