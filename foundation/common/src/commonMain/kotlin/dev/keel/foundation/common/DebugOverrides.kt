package dev.keel.foundation.common

/**
 * For automated end-to-end tests, **debug builds only**: what startup asks to simulate. Android startup (intent extras) and
 * iOS startup (launch arguments) set it only if the app is a debug build, along with
 * DebugLogin (apps/app-shared); a store build never fills it.
 */
object DebugOverrides {
    /**
     * true in a test build (each platform's startup sets it): the debug menu appears (Profile ›
     * Debug) and feature flags changed by hand count. In a store build it is never true.
     */
    var enabled: Boolean = false

    /** "Today" as "YYYY-MM-DD" (`keel.debug.date`): what the app shows as "today's" comes from that day. */
    var today: String? = null

    /**
     * The local Firebase emulator (`keel.debug.emulator`: the computer as seen from the device, `10.0.2.2` on the
     * Android emulator, `localhost` on the iOS simulator and on desktop): Firestore and sign-in go there and not to the
     * test project. No quota, with the repo's rules and data that starts from scratch on every run.
     */
    var emulator: String? = null

    /** Offline (`keel.debug.offline`): every request fails as if there were no connection (airplane mode, on all three platforms). */
    var offline: Boolean = false

    /** A minimum version the server asks for (`keel.debug.minVersion`): the update screen. */
    var minSupported: String? = null

    /**
     * No what's-new or tour over home (`keel.debug.noTips`): almost all flows just want to reach
     * home, and waiting for and closing the what's-new cost them about 20 s each time they entered. The flows that test
     * what's-new and the tour do not ask for it.
     */
    var noTips: Boolean = false

    /**
     * How many minutes after leaving the reminder for an unread notice arrives (`keel.debug.noticeReminder`; normally
     * 5): the flow that checks it no longer waits the full 5 minutes.
     */
    var noticeReminderMinutes: Int? = null
}
