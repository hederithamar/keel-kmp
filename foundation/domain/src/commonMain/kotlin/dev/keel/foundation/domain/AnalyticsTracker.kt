package dev.keel.foundation.domain

/**
 * Anonymous analytics (plan v1): what gets opened and from where, to decide which content deserves a native screen.
 * It never carries the person's data (no email, no uid, nothing they type): only screens, actions, content ids
 * (screens, articles) and timings. Each event's names and parameters are in [AnalyticsEvents].
 *
 * On Android and iOS they go to Firebase Analytics (foundation:analytics) if the app started Firebase; elsewhere, to the log.
 */
interface AnalyticsTracker {
    fun track(event: String, params: Map<String, String> = emptyMap())

    /**
     * User property (anonymous: Firebase uses it to compare groups). For example `has_branch` and `reminder_on`
     * ("true"/"false"). null removes it.
     */
    fun setUserProperty(name: String, value: String?) = Unit
}

/** No analytics: the default where the tracker is optional (tests, apps without foundation:analytics). */
object NoAnalytics : AnalyticsTracker {
    override fun track(event: String, params: Map<String, String>) = Unit
}

/**
 * The app's events. The recommended Firebase ones (`login`, `sign_up`) use their name so they show up in its
 * reports; parameters must be registered in Analytics › Custom definitions to see them in reports.
 */
object AnalyticsEvents {
    /**
     * The screen changed (sent by the app, not Firebase: it is a single activity). `screen_name` and `screen_class`: the
     * screen in words ("home", "profile"); `content`: what was opened (the content screen's id).
     */
    const val SCREEN_VIEW = "screen_view"

    /**
     * A tap on a dashboard. `screen`, `action`, `kind` (screen, vertical, reader, external, custom, profile, save,
     * unavailable) and `from` (navigation chip, ⌄, or section: a section).
     */
    const val ACTION = "action"

    /** Tapped something the app does not have yet ("Coming soon", vertical not installed). `screen`, `target` (the action). */
    const val CONTENT_UNAVAILABLE = "content_unavailable"

    /** A screen could not load and was left on "Retry". `screen`; `content` (which content) if applicable. */
    const val LOAD_ERROR = "load_error"

    /** Searched for something. `results`: some or none (never what they typed). */
    const val SEARCH = "search"

    /** Signed in. `method`: password, google or apple. */
    const val LOGIN = "login"

    /** Created their account. `method`: password, google or apple. */
    const val SIGN_UP = "sign_up"

    /** An onboarding step. `step` (the step's id), `result`: done or skipped. */
    const val ONBOARDING_STEP = "onboarding_step"

    /** Finished onboarding (with "Sign in" or without a summary). `steps`: how many steps they were shown. */
    const val ONBOARDING_COMPLETE = "onboarding_complete"

    /** Opened a notice for the first time. `urgent`: true or false. */
    const val NOTICE_OPEN = "notice_open"

    /** Reported something another person published. `kind`: the content type; never what or from whom. */
    const val CONTENT_REPORT = "content_report"

    /** Hid what someone publishes. `kind`: from which content type; never whom. */
    const val AUTHOR_HIDE = "author_hide"

    /** Saved their reminder. `enabled`, `days` (how many days), `hour`. */
    const val REMINDER_SET = "reminder_set"

    /** Opened the app by tapping a notification. `type`: reminder, notice (push notice), unread (unread notices), test. */
    const val NOTIFICATION_OPEN = "notification_open"

    /** Responded to the notifications permission. `source`: reminder, notices or branch; `granted`. */
    const val NOTIFICATIONS_PERMISSION = "notifications_permission"

    /** Finished the welcome tour. `result`: done or skipped; `steps`: how many marks they saw. */
    const val TOUR = "tour"

    /** A news item on home. `id` ; `result`: shown, opened ("See it") or closed. */
    const val NEWS = "news"

    /** User property: picked their branch ("true"/"false"); never which. */
    const val HAS_BRANCH = "has_branch"

    /** User property: has the reminder turned on ("true"/"false"). */
    const val REMINDER_ON = "reminder_on"

    /** Deleted their account. */
    const val ACCOUNT_DELETE = "account_delete"

    /** People: opened someone's card. `scope` (branch | organization | country), never whose. */
    const val PEOPLE_OPEN = "people_open"

    /** People: gave someone a role directly. `kind`. */
    const val PEOPLE_GRANT = "people_grant"

    /** People: suspended an account. `reason` (conduct | content | spam | other). */
    const val PEOPLE_SUSPEND = "people_suspend"

    /** People: reactivated an account. */
    const val PEOPLE_LIFT = "people_lift"

    /** People: the admin deleted an account. `reason` (requested | spam | conduct | other). */
    const val PEOPLE_DELETE = "people_delete"
}
