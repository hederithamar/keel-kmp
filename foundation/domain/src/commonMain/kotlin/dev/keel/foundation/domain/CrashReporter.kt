package dev.keel.foundation.domain

/**
 * Crash reporting (Crashlytics on Android and iOS; the log elsewhere). Unexpected crashes are reported on their own;
 * this is for what the app catches and carries on, but someone should see.
 *
 * Like [AnalyticsTracker]: it never carries the person's data (no email, no uid, nothing they typed).
 *
 * It is also the point where a project connects its provider (Sentry, Bugsnag, its own): write an implementation in
 * a module of your own and contribute it to the graph with `@Provides @IntoSet`. The app sends it the same as the platform's; the
 * base ships no other provider (`docs/recipes.md` › "Another destination for errors").
 */
interface CrashReporter {
    /** A breadcrumb: it goes out with the next report to know what was happening before. */
    fun log(message: String)

    /** A caught error (it did not close the app). [where] says in which part it happened, e.g. "saved.pull". */
    fun record(error: Throwable, where: String? = null)

    /** A piece of data that accompanies all following reports (e.g. the current screen). */
    fun setKey(key: String, value: String)
}

/** No reports: the default where the reporter is optional (tests, apps without foundation:analytics). */
object NoCrashReporter : CrashReporter {
    override fun log(message: String) = Unit
    override fun record(error: Throwable, where: String?) = Unit
    override fun setKey(key: String, value: String) = Unit
}
