package dev.keel.feature.access.impl

import dev.keel.foundation.common.Texts
import dev.keel.foundation.common.AppIdentity

/**
 * The privacy notice accepted on entry. Two versions:
 * - [VERSION]: that of today's text. Raise it with every change; it is the one accepted by whoever enters for the first time and the one
 *   saved in their profile.
 * - [REQUIRED]: the minimum that whoever already uses the app must have accepted. Raise it (equal to [VERSION]) only if the change
 *   asks something new of them: other data of theirs, another use, or sharing it with someone else. Then it is asked again.
 *
 * **It is a template.** It describes what the base stores (account, branch, groups, notices, usage). Each project
 * completes it with its own and reviews it with a lawyer before publishing. The owner comes from `identity.properties`.
 * The public version (for the stores and for whoever does not have the app) is [URL] and must say the same.
 */
object PrivacyNotice {
    /** Today's text (date `YYYY-MM-DD`; if there are two on the same day, `.2` … `.9`). */
    const val VERSION = "2027-01-01"

    /** The minimum accepted to continue without being asked again. */
    const val REQUIRED = "2027-01-01"

    /** Whether whoever accepted [accepted] can continue without accepting again (versions are compared as dates). */
    fun accepted(accepted: String?): Boolean = accepted != null && accepted >= REQUIRED

    /** Contact to exercise rights (access, rectification, cancellation, objection). */
    const val CONTACT = dev.keel.foundation.common.AppContact.EMAIL

    /** The full policy, published on the app's site. */
    const val URL = dev.keel.foundation.common.PrivacyPolicy.URL

    /** What is specific to the project that the person should know before accepting (e.g. "the app is in testing"). Empty: it does not show. */
    val notes: List<String> = emptyList()

    /** The summary, one row per item (`[privacy]` in `config/texts/access.toml`). It is read in the language of the moment. */
    val summary: List<String>
        get() = listOf(
            Texts.Access.Privacy.summaryAccount,
            Texts.Access.Privacy.summaryPlaces,
            Texts.Access.Privacy.summaryOperator,
            Texts.Access.Privacy.summaryActivity,
            Texts.Access.Privacy.summaryAnnouncements,
            Texts.Access.Privacy.summaryAnalytics,
            Texts.Access.Privacy.summaryRequests,
            Texts.Access.Privacy.summaryNoSale,
            Texts.Access.Privacy.summaryDelete,
        )

    /** The full notice, paragraph by paragraph (`[notice]` in `config/texts/access.toml`). It is read in the language of the moment. */
    val full: String
        get() = listOf(
            Texts.Access.Notice.responsible(owner = AppIdentity.OWNER, address = AppIdentity.OWNER_ADDRESS),
            Texts.Access.Notice.data,
            Texts.Access.Notice.purposes,
            Texts.Access.Notice.storage,
            Texts.Access.Notice.transfers,
            Texts.Access.Notice.rights(contact = CONTACT),
            Texts.Access.Notice.changes,
            Texts.Access.Notice.fullPolicy(url = URL),
        ).joinToString("\n\n")
}
