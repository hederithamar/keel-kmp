package dev.keel.foundation.notifications

/**
 * Push notices on iPhone. The Firebase Messaging SDK is Swift: iOSApp.swift configures it, registers the phone with
 * APNs and passes Kotlin how to subscribe to a topic ([install], from `installPush` in apps/app-shared). Without
 * GoogleService-Info.plist it is not installed and [RemoteTopics.supported] stays false (as before).
 */
object IosRemoteTopics : RemoteTopics {
    private var subscribeTopic: ((String) -> Unit)? = null
    private var unsubscribeTopic: ((String) -> Unit)? = null
    private var deleteToken: (() -> Unit)? = null

    fun install(subscribe: (String) -> Unit, unsubscribe: (String) -> Unit) {
        subscribeTopic = subscribe
        unsubscribeTopic = unsubscribe
    }

    /**
     * The personal channel ([PushDevices]): [fetch] requests the FCM token (it arrives once there is an APNs token; it
     * also arrives on its own through the Messaging delegate, `pushTokenChanged`) and [forget] deletes it on sign-out.
     */
    fun installToken(fetch: ((String?) -> Unit) -> Unit, forget: (() -> Unit) -> Unit) {
        fetchToken = fetch
        deleteToken = { forget { fetch(PushTokens::update) } }
        fetch(PushTokens::update)
    }

    private var fetchToken: (((String?) -> Unit) -> Unit)? = null

    override val supported: Boolean get() = subscribeTopic != null

    // Firebase keeps the operation until it has the APNs token and retries it without a network.
    override fun subscribe(topic: String) {
        subscribeTopic?.invoke(topic)
    }

    override fun unsubscribe(topic: String) {
        unsubscribeTopic?.invoke(topic)
    }

    override fun forgetToken() {
        PushTokens.update(null)
        deleteToken?.invoke()
    }
}

internal actual val pushPlatform: String = "ios"


internal actual fun platformRemoteTopics(): RemoteTopics = IosRemoteTopics

/**
 * A silent push (`content-available`) that iOS delivers to `didReceiveRemoteNotification` in iOSApp.swift (through
 * `receivePushData` in apps/app-shared). [userInfo] is iOS's dictionary: the FCM message data arrives as top-level
 * keys next to `aps`. True if it was a data message the app knows ([handleDataMessage]).
 */
fun handleIosRemoteData(userInfo: Map<Any?, *>): Boolean =
    handleDataMessage(userInfo.entries.mapNotNull { (k, v) -> if (k is String && v is String) k to v else null }.toMap())
