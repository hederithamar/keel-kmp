package dev.keel.app

import dev.keel.foundation.common.attempt
import dev.keel.foundation.common.DebugOverrides
import dev.keel.foundation.domain.AuthRepository

/**
 * For automated tests, **debug versions only**: sign in with an account or sign out on opening the app,
 * without going through the login screen. MainActivity sets it (intent extras `keel.debug.email`, `keel.debug.password`,
 * `keel.debug.signOut`) and iOS (launch arguments with the same names), and only if the app is debug; a store version
 * never reads it. It saves about 40 s on every account change.
 */
object DebugLogin {
    data class Request(val email: String?, val password: String?, val signOut: Boolean)

    /** What the startup asked for; used once. */
    var pending: Request? = null

    /**
     * From each platform's startup (already checked to be debug). It also passes [date] (test "today"),
     * [minVersion], [offline], [noTips] and [noticeReminder] to [DebugOverrides]; empty ones remove what an earlier startup set.
     */
    fun request(email: String?, password: String?, signOut: Boolean, date: String? = null, minVersion: String? = null, offline: Boolean = false, emulator: String? = null, noTips: Boolean = false, noticeReminder: String? = null) {
        // Only called in a test version: this is what makes the debug menu exist (Profile › Debug).
        DebugOverrides.enabled = true
        DebugOverrides.offline = offline
        DebugOverrides.noTips = noTips
        DebugOverrides.noticeReminderMinutes = noticeReminder?.toIntOrNull()
        DebugOverrides.emulator = emulator?.takeIf { it.isNotBlank() }
        DebugOverrides.today = date?.takeIf { it.isNotBlank() }
        DebugOverrides.minSupported = minVersion?.takeIf { it.isNotBlank() }
        if (!email.isNullOrBlank() && !password.isNullOrBlank()) pending = Request(email, password, signOut = true)
        else if (signOut) pending = Request(null, null, signOut = true)
    }

    /** Signs out whatever session exists and, if asked, signs in with the account. */
    suspend fun apply(auth: AuthRepository) {
        val r = pending ?: return
        pending = null
        if (r.signOut) attempt { auth.logout() }
        if (r.email != null && r.password != null) attempt { auth.login(r.email, r.password) }
    }
}
