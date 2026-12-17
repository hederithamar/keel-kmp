package dev.keel.app

import dev.keel.foundation.notifications.IosRemoteTopics
import dev.keel.foundation.notifications.PushTokens
import dev.keel.foundation.notifications.handleIosRemoteData
import dev.keel.foundation.notifications.installNotificationDelegate

/**
 * Called by iOSApp.swift on startup, after configuring Firebase: subscribe and unsubscribe from a notice topic
 * (general, organization, branch, group) with Swift's Firebase Messaging. From here TopicSubscriptions keeps the topics up to
 * date, as on Android.
 */
@Suppress("unused") // Used from Swift
fun installPush(subscribe: (String) -> Unit, unsubscribe: (String) -> Unit) = IosRemoteTopics.install(subscribe, unsubscribe)

/**
 * Called by iOSApp.swift together with [installPush]: ask for this iPhone's FCM token and delete it on sign-out, for
 * the personal channel (PushDevices).
 */
@Suppress("unused") // Used from Swift
fun installPushToken(fetch: (callback: (String?) -> Unit) -> Unit, forget: (done: () -> Unit) -> Unit) =
    IosRemoteTopics.installToken(fetch, forget)

/** Called by Firebase Messaging's delegate (iOSApp.swift) when the FCM token arrives or changes. */
@Suppress("unused") // Used from Swift
fun pushTokenChanged(token: String?) = PushTokens.update(token)

/**
 * Called by iOSApp.swift in `didFinishLaunching`: the delegate that opens a notification's link must be in place
 * before startup finishes, or the tap that opened the closed app does not arrive.
 */
@Suppress("unused") // Used from Swift
fun installNotificationTaps() = installNotificationDelegate()

/**
 * Called by iOSApp.swift on receiving a silent push (`content-available`). True if the app handled it (e.g. "check
 * the published content").
 */
@Suppress("unused") // Used from Swift
fun receivePushData(userInfo: Map<Any?, *>): Boolean = handleIosRemoteData(userInfo)
