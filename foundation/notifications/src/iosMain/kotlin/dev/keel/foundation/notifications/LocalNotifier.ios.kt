package dev.keel.foundation.notifications

import dev.keel.foundation.common.CivilDate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitHour
import platform.Foundation.NSCalendarUnitMinute
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSDate
import platform.Foundation.NSDateComponents
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UIKit.UIApplication
import platform.Foundation.NSURL
import platform.darwin.NSObject
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNNotification
import platform.UserNotifications.UNNotificationPresentationOptionBanner
import platform.UserNotifications.UNNotificationPresentationOptionList
import platform.UserNotifications.UNNotificationPresentationOptionSound
import platform.UserNotifications.UNNotificationPresentationOptions
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenterDelegateProtocol
import platform.UserNotifications.UNNotificationResponse
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNUserNotificationCenter
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

internal actual fun platformNotifier(): LocalNotifier = IosNotifier()

/** Each notice is a request with a calendar date: iOS shows it at that local time even if the app is closed. */
private class IosNotifier : LocalNotifier {
    override val supported = true

    init {
        // Without a delegate, iOS does not show notices while the app is open. iOSApp.swift already set it at launch
        // ([installNotificationDelegate]); here it is a fallback in case another app does not.
        installNotificationDelegate()
    }

    override fun now(): WallTime {
        val units = NSCalendarUnitYear or NSCalendarUnitMonth or NSCalendarUnitDay or NSCalendarUnitHour or NSCalendarUnitMinute
        val c = NSCalendar.currentCalendar.components(units, fromDate = NSDate())
        return WallTime(CivilDate.epochDay(c.year.toInt(), c.month.toInt(), c.day.toInt()), (c.hour * 60 + c.minute).toInt())
    }

    override fun replace(group: String, notifications: List<LocalNotification>) {
        val center = UNUserNotificationCenter.currentNotificationCenter()
        center.removePendingNotificationRequestsWithIdentifiers((0 until LocalNotifier.MAX_PER_GROUP).map { id(group, it) })
        val now = now()
        notifications.take(LocalNotifier.MAX_PER_GROUP).forEachIndexed { i, n ->
            if (n.at <= now) return@forEachIndexed
            val content = UNMutableNotificationContent().apply {
                setTitle(n.title)
                setBody(n.body)
                setSound(UNNotificationSound.defaultSound)
                setThreadIdentifier(group)
                // When tapped: the action it opens ([NotificationLinks]) and its type (analytics).
                setUserInfo(listOfNotNull(n.link?.let { KEY_LINK to it }, KEY_TYPE to NotificationGroups.analyticsType(group)).toMap<Any?, Any?>())
            }
            val (y, m, d) = CivilDate.date(n.at.epochDay)
            val components = NSDateComponents().apply {
                year = y.toLong()
                month = m.toLong()
                day = d.toLong()
                hour = (n.at.minuteOfDay / 60).toLong()
                minute = (n.at.minuteOfDay % 60).toLong()
            }
            val trigger = UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(components, repeats = false)
            center.addNotificationRequest(UNNotificationRequest.requestWithIdentifier(id(group, i), content, trigger), null)
        }
    }

    override fun showNow(group: String, title: String, body: String) {
        val content = UNMutableNotificationContent().apply {
            setTitle(title)
            setBody(body)
            setSound(UNNotificationSound.defaultSound)
            setThreadIdentifier(group)
            setUserInfo(mapOf<Any?, Any?>(KEY_TYPE to NotificationGroups.analyticsType(group)))
        }
        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(1.0, repeats = false)
        UNUserNotificationCenter.currentNotificationCenter()
            .addNotificationRequest(UNNotificationRequest.requestWithIdentifier("keel-$group-now", content, trigger), null)
    }

    private fun id(group: String, index: Int) = "keel-$group-$index"
}

/**
 * Sets the notification delegate. It goes at launch (`didFinishLaunching`, from iOSApp.swift): with the app closed,
 * iOS delivers the notification tap only to a delegate that already exists when launch finishes; if it was set when
 * creating [IosNotifier] (later, with the first screen that uses it), the link was lost.
 */
fun installNotificationDelegate() {
    UNUserNotificationCenter.currentNotificationCenter().delegate = foregroundPresenter
}

/**
 * Shows the notice as a banner also with the app open. A class and not an `object`: Kotlin/Native does not compile an
 * `object` that inherits from NSObject. The delegate is weak: this reference keeps it alive.
 */
private val foregroundPresenter = ForegroundPresenter()

private class ForegroundPresenter : NSObject(), UNUserNotificationCenterDelegateProtocol {
    override fun userNotificationCenter(
        center: UNUserNotificationCenter,
        willPresentNotification: UNNotification,
        withCompletionHandler: (UNNotificationPresentationOptions) -> Unit,
    ) {
        withCompletionHandler(UNNotificationPresentationOptionBanner or UNNotificationPresentationOptionList or UNNotificationPresentationOptionSound)
    }

    /**
     * A notification was tapped (local or push notice): it opens its link if it has one ("link" in the notice's or the
     * local one's data) and reports its type, like the intent on Android. A push notice (it carries "gcm.message_id") is
     * "notice".
     */
    override fun userNotificationCenter(
        center: UNUserNotificationCenter,
        didReceiveNotificationResponse: UNNotificationResponse,
        withCompletionHandler: () -> Unit,
    ) {
        val info = didReceiveNotificationResponse.notification.request.content.userInfo
        NotificationLinks.open(info[KEY_LINK] as? String)
        NotificationLinks.openedFrom(info[KEY_TYPE] as? String ?: info["gcm.message_id"]?.let { "notice" })
        withCompletionHandler()
    }
}

private const val KEY_LINK = "link"
private const val KEY_TYPE = "keel.type"

@Composable
actual fun rememberNotificationPermission(onResult: (granted: Boolean) -> Unit): () -> Unit {
    val callback = rememberUpdatedState(onResult)
    return {
        UNUserNotificationCenter.currentNotificationCenter()
            .requestAuthorizationWithOptions(UNAuthorizationOptionAlert or UNAuthorizationOptionSound) { granted, _ ->
                dispatch_async(dispatch_get_main_queue()) { callback.value(granted) }
            }
    }
}

@Composable
actual fun rememberOpenNotificationSettings(): () -> Unit = {
    NSURL.URLWithString(UIApplicationOpenSettingsURLString)?.let {
        UIApplication.sharedApplication.openURL(it, options = emptyMap<Any?, Any>(), completionHandler = null)
    }
}

/** On iPhone, notices always fire at their time. */
@Composable
actual fun rememberExactAlarms(): ExactAlarms = ExactAlarms(allowed = true) {}
