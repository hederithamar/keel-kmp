package dev.keel.foundation.notifications

import android.content.Context
import android.content.pm.ApplicationInfo
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dev.keel.foundation.common.FirebaseAndroidApp

/** Firebase with the values from local.properties (no google-services.json). Without them, there are no push notices. */
internal fun initFirebase(context: Context) {
    val appId = FirebaseAndroidApp.appId ?: return
    val apiKey = FirebaseAndroidApp.apiKey ?: return
    if (FirebaseApp.getApps(context).isEmpty()) {
        val options = FirebaseOptions.Builder()
            .setApplicationId(appId)
            .setApiKey(apiKey)
            .apply { FirebaseAndroidApp.projectId?.let(::setProjectId) }
            .apply { FirebaseAndroidApp.senderId?.let(::setGcmSenderId) }
            .build()
        FirebaseApp.initializeApp(context, options)
    }
    // The token for the personal channel (PushDevices); in debug, also to the log for "Send test message".
    val debuggable = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    FirebaseMessaging.getInstance().token.addOnSuccessListener {
        PushTokens.update(it)
        if (debuggable) Log.d("Keel-FCM", "token: $it")
    }
}

internal actual val pushPlatform: String = "android"


internal actual fun platformRemoteTopics(): RemoteTopics = AndroidRemoteTopics

private object AndroidRemoteTopics : RemoteTopics {
    override val supported: Boolean
        get() = AndroidNotifications.context?.let { FirebaseApp.getApps(it).isNotEmpty() } == true

    // FCM stores the operation and retries it if there is no network.
    override fun subscribe(topic: String) {
        FirebaseMessaging.getInstance().subscribeToTopic(topic)
    }

    override fun unsubscribe(topic: String) {
        FirebaseMessaging.getInstance().unsubscribeFromTopic(topic)
    }

    override fun forgetToken() {
        PushTokens.update(null)
        val messaging = FirebaseMessaging.getInstance()
        messaging.deleteToken().addOnCompleteListener { messaging.token.addOnSuccessListener(PushTokens::update) }
    }
}

/**
 * Receives push notices. With the app closed, Android shows them on its own ("notices" channel); with the app open they
 * arrive here and are shown the same way.
 *
 * Data messages the app knows ([handleDataMessage], e.g. "check the published content") show nothing: they only
 * signal inside the app. If the app was not open, the next launch checks anyway; no background work is started here.
 */
class KeelMessagingService : FirebaseMessagingService() {
    override fun onMessageReceived(message: RemoteMessage) {
        if (message.notification == null && handleDataMessage(message.data)) return
        val title = message.notification?.title ?: message.data["title"] ?: return
        val body = message.notification?.body ?: message.data["body"].orEmpty()
        // Each notice with a link is its own notification: with the topic as the group, two notices to the same branch
        // replaced each other.
        val link = message.data["link"]
        postNotification(applicationContext, group = link ?: message.from ?: "push", title = title, body = body, channel = CHANNEL_NOTICES, link = link)
    }

    // Topic subscriptions carry over to the new token; the personal channel (PushDevices) saves it again.
    override fun onNewToken(token: String) = PushTokens.update(token)
}
