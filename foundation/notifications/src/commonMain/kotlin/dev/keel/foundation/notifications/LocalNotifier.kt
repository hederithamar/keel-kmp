package dev.keel.foundation.notifications

import androidx.compose.runtime.Composable
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

/**
 * A day and a time in the phone's zone ("Tuesday at 8:00 p.m." for whoever uses it, wherever they travel).
 * [epochDay] is days since 1970-01-01 (see [CivilDate]); [minuteOfDay] ranges from 0 to 1439.
 */
data class WallTime(val epochDay: Long, val minuteOfDay: Int) : Comparable<WallTime> {
    override fun compareTo(other: WallTime) = compareValuesBy(this, other, { it.epochDay }, { it.minuteOfDay })
}

/**
 * A notification the phone shows on its own, at its time, even with the app closed and without internet. [link]: an
 * app action ("notices/abc") that opens when it is tapped (see [NotificationLinks]); without it, it only opens the app.
 */
data class LocalNotification(val title: String, val body: String, val at: WallTime, val link: String? = null)

/**
 * The action of the notification the app was opened with (Android: the intent extra; iPhone: the notification's data,
 * in the delegate in LocalNotifier.ios.kt). The app picks it up, navigates and consumes it.
 */
object NotificationLinks {
    private val _pending = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    val pending: kotlinx.coroutines.flow.StateFlow<String?> = _pending

    fun open(link: String?) {
        if (!link.isNullOrBlank()) _pending.value = link
    }

    fun consume() {
        _pending.value = null
    }

    private val _opened = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)

    /**
     * Which notification opened the app, for analytics (`notification_open`): "reminder" (a reminder), "notice" (push
     * notice), "unread" (unread notices) or "test" (the test one). The app records it and calls [openedHandled].
     */
    val opened: kotlinx.coroutines.flow.StateFlow<String?> = _opened

    fun openedFrom(type: String?) {
        if (!type.isNullOrBlank()) _opened.value = type
    }

    fun openedHandled() {
        _opened.value = null
    }
}

/**
 * Local notifications: the phone schedules them, not a server. They cost nothing, work without a network and no data
 * leaves the phone. Each feature manages its own group ("reminder", …) and replaces it entirely whenever
 * something changes, so no stale notices are left.
 *
 * Android (AlarmManager alarms) and iOS (UNUserNotificationCenter). On desktop [supported] is false and it does
 * nothing.
 */
interface LocalNotifier {
    val supported: Boolean

    /**
     * Notices fire at their exact time. On Android 12+ that needs the "Alarms & reminders" permission; without it they
     * still arrive, but Android may delay them by a few minutes. On iPhone, always.
     */
    val exact: Boolean get() = true

    /** Today and the current time in the phone's zone. */
    fun now(): WallTime

    /** Cancels what is scheduled for [group] and schedules [notifications] (past ones are ignored; at most [MAX_PER_GROUP]). */
    fun replace(group: String, notifications: List<LocalNotification>)

    /** Shows a notice right now (e.g. "Send test notice"), even with the app open. */
    fun showNow(group: String, title: String, body: String)

    companion object {
        /** iOS accepts 64 pending per app: this way several groups fit. */
        const val MAX_PER_GROUP = 20
    }
}

/**
 * Asks for permission to show notifications (Android 13+ and iOS) and reports whether it was granted. If it was
 * already granted, it answers immediately without asking.
 */
@Composable
expect fun rememberNotificationPermission(onResult: (granted: Boolean) -> Unit): () -> Unit

/**
 * Opens Keel's notification settings on the phone: for whoever denied the permission (the system will not ask again).
 * On desktop it does nothing.
 */
@Composable
expect fun rememberOpenNotificationSettings(): () -> Unit

/** Whether the phone allows scheduling notices at the exact time ([allowed]) and how to ask for it ([request]: opens its settings). */
class ExactAlarms(val allowed: Boolean, val request: () -> Unit)

/** The exact-time permission ([LocalNotifier.exact]); it is checked again when returning from settings. */
@Composable
expect fun rememberExactAlarms(): ExactAlarms

internal expect fun platformNotifier(): LocalNotifier

@BindingContainer
@ContributesTo(AppScope::class)
object NotificationBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun provideLocalNotifier(): LocalNotifier = platformNotifier()

    @Provides
    @SingleIn(AppScope::class)
    fun provideRemoteTopics(): RemoteTopics = platformRemoteTopics()
}

/**
 * The app's local notification groups. Notices go, on Android, to the "Notices" channel (turning it off in the phone's
 * settings silences them); the rest go to "Reminders".
 */
object NotificationGroups {
    const val REMINDER = "reminder"
    const val TEST = "test"
    const val UNREAD_NOTICES = "notices"

    /** Goes to the "Notices" channel (Android). */
    fun isNotice(group: String) = group == UNREAD_NOTICES

    /**
     * The type for analytics (`notification_open`): "reminder" (a reminder), "test" (the test one), "unread" (unread
     * notices) or "notice" (a push notice, whose group is its topic).
     */
    fun analyticsType(group: String) = when (group) {
        REMINDER -> "reminder"
        TEST -> "test"
        UNREAD_NOTICES -> "unread"
        else -> "notice"
    }
}

