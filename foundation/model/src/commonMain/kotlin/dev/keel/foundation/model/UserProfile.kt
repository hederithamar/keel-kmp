package dev.keel.foundation.model

import kotlinx.serialization.Serializable

/**
 * User data that belongs to the app (not to their identity): it lives in Firestore, `users/{uid}`.
 * It is created with what sign-in provides (name and email) and from then on it is the source of truth.
 *
 * @property tier the user's level ("standard", "pro"…). Only the server changes it.
 * @property branch the branch they chose as theirs (My branch).
 * @property consent the privacy notice they accepted (null = not yet).
 * @property groups the groups they take part in (their ids).
 * @property onboarding the onboarding steps they already saw or skipped (they are not offered again).
 * @property preferences what they chose for the app (reminder, notices): kept when reinstalling or changing phones.
 */
@Serializable
data class UserProfile(
    val uid: String,
    val name: String,
    val email: String,
    val address: Address? = null,
    val tier: String = STANDARD,
    /** Their main branch: the one they chose as theirs ("your branch" notices). */
    val branch: BranchRef? = null,
    /** Other branches they also visit (up to [MAX_OTHER_BRANCHES]): they see their hours and receive their notices. */
    val otherBranches: List<BranchRef> = emptyList(),
    val consent: Consent? = null,
    val groups: List<String> = emptyList(),
    val onboarding: Set<String> = emptySet(),
    val preferences: Preferences = Preferences(),
) {
    val firstName: String get() = name.substringBefore(" ")

    companion object {
        const val STANDARD = "standard"
        const val MAX_OTHER_BRANCHES = 3
    }
}

/**
 * Acceptance of the privacy notice: the [version] of the accepted text, when ([acceptedAtMillis]) and whether they also
 * gave express consent for sensitive data ([sensitive]). Which data is sensitive is decided by each project (health,
 * beliefs, biometrics…); the base only stores the answer.
 */
@Serializable
data class Consent(val version: String, val acceptedAtMillis: Long, val sensitive: Boolean)

/** Delivery address: a short [label] ("Home") and the full [line] ("123 Main St, Springfield"). */
@Serializable
data class Address(val label: String = "", val line: String = "")

/** What the person chose for the app, on their account (`users/{uid}.preferences`). */
@Serializable
data class Preferences(
    /** null = never configured (the phone uses its defaults). */
    val reminder: ReminderPreference? = null,
    val notices: NoticePreference = NoticePreference(),
    /**
     * "Let your branch know you": appears in the people list of their branches (seen by their staff, the owner and the
     * admin). null = not decided yet; false = no.
     */
    val listed: Boolean? = null,
)

/** The daily reminder: [minuteOfDay] from 0 to 1439 (phone time); [days] 0 = Sunday … 6 = Saturday. */
@Serializable
data class ReminderPreference(val enabled: Boolean, val minuteOfDay: Int, val days: List<Int>)

/** Which push notices they receive: the general ones, their branch's and their groups'. All, by default. */
@Serializable
data class NoticePreference(val general: Boolean = true, val branch: Boolean = true, val groups: Boolean = true)
