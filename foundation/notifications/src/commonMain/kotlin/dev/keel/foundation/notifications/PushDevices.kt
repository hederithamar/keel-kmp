package dev.keel.foundation.notifications

import dev.keel.foundation.common.AppLanguage
import dev.keel.foundation.common.Texts
import dev.keel.foundation.common.attempt
import dev.keel.foundation.data.firestore.FirestoreRest
import dev.keel.foundation.data.firestore.FirestoreValue
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.startup.InitContext
import dev.keel.foundation.startup.InitPhase
import dev.keel.foundation.startup.Initializer
import dev.keel.foundation.domain.DeviceStore
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import kotlin.random.Random

/**
 * This phone's FCM token: set by Android (`initFirebase`, `onNewToken`) and iPhone (iOSApp.swift through
 * `pushTokenChanged`). Null while there is none (no Firebase, iPhone without APNs) or after forgetting it.
 */
object PushTokens {
    private val state = MutableStateFlow<String?>(null)
    val current: StateFlow<String?> = state.asStateFlow()

    fun update(token: String?) {
        state.value = token?.takeIf { it.isNotBlank() }
    }
}

/**
 * The personal channel: stores this phone's token in `users/{uid}/devices/{id}` so the server can notify a specific
 * person (a visit to their branch, a request awaiting a decision, the answer to theirs). Topics
 * ([TopicSubscriptions]) remain for whatever goes to a whole branch.
 *
 * - The document id belongs to this installation (created once); the token changes and is rewritten in the same place.
 * - It is written only if the account or the token changed (the last saved value lives on the phone).
 * - On sign-out there is nothing to delete the document with (the session's token is gone): the **FCM token is
 *   forgotten**, so the server receives "no longer exists" when sending to it and deletes the document. The phone gets
 *   a new token and [TopicSubscriptions] subscribes to its topics again with it.
 */
@Inject
@SingleIn(AppScope::class)
class PushDevices(
    private val session: SessionRepository,
    private val topics: RemoteTopics,
    private val firestore: FirestoreRest,
    private val settings: DeviceStore,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null

    fun start() {
        if (job != null || !topics.supported || !firestore.available) return
        job = scope.launch {
            combine(session.currentUser.map { it?.id }.distinctUntilChanged(), PushTokens.current) { uid, token -> uid to token }
                .distinctUntilChanged()
                .collect { (uid, token) -> sync(uid, token) }
        }
    }

    internal suspend fun sync(uid: String?, token: String?) {
        val saved = settings.getStringOrNull(KEY_SAVED)
        if (uid == null) {
            if (saved != null) {
                settings.remove(KEY_SAVED)
                topics.forgetToken()
            }
            return
        }
        if (token == null) return
        // Including the language: if the person changes it, the server finds out on the next launch.
        val now = "$uid|$token|${AppLanguage.tag}"
        if (saved == now) return
        val written = attempt { write(uid, token) }.isSuccess
        // If it fails (no network, no session yet), it is retried on the next change or when the app is reopened.
        if (written) settings.putString(KEY_SAVED, now)
    }

    private suspend fun write(uid: String, token: String) {
        val names = firestore.names ?: return
        val write = buildJsonObject {
            putJsonObject("update") {
                put("name", names + "users/$uid/devices/${deviceId()}")
                put("fields", JsonObject(mapOf("token" to FirestoreValue.str(token), "platform" to FirestoreValue.str(pushPlatform), "language" to FirestoreValue.str(AppLanguage.tag.take(LANGUAGE_MAX)))))
            }
            putJsonArray("updateTransforms") { add(FirestoreValue.serverTime("updatedAt")) }
        }
        firestore.commit(listOf(write), firestore.token() ?: error("No session"), signalDenied = false)
    }

    /** This installation's id: 20 letters and digits, created the first time. */
    private fun deviceId(): String = settings.getStringOrNull(KEY_DEVICE) ?: newDeviceId().also { settings.putString(KEY_DEVICE, it) }

    internal companion object {
        /** The maximum length of the language tag sent to the server ("es-MX"). */
        const val LANGUAGE_MAX = 20
        const val KEY_SAVED = "notifications.device.saved"
        const val KEY_DEVICE = "notifications.device.id"
        private const val ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789"

        fun newDeviceId(random: Random = Random.Default): String = (1..20).map { ALPHABET[random.nextInt(ALPHABET.length)] }.joinToString("")
    }
}

/** "android" or "ios": stored in the phone's document (the rules only accept those two). */
internal expect val pushPlatform: String

@Inject
@ContributesIntoSet(AppScope::class, binding = binding<Initializer>())
class PushDevicesInitializer(private val devices: PushDevices) : Initializer {
    override val id = "push-devices"
    override val label: String get() = Texts.Notifications.forYou
    override val phase = InitPhase.AppLaunch

    override suspend fun initialize(context: InitContext) = devices.start()
}
