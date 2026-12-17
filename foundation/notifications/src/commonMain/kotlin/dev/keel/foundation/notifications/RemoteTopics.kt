package dev.keel.foundation.notifications

import dev.keel.foundation.common.Texts
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.domain.UserProfileRepository
import dev.keel.foundation.model.NoticePreference
import dev.keel.foundation.model.UserProfile
import dev.keel.foundation.startup.InitContext
import dev.keel.foundation.startup.InitPhase
import dev.keel.foundation.startup.Initializer
import com.russhwolf.settings.Settings
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Push notices by topic (FCM): the phone subscribes to "general", to its organization, to its branch and to its
 * groups, and when a notice is published the server sends it to the topic of its destination (it can also be sent by
 * hand from the Firebase console). That way nothing records which phone belongs to which branch: FCM only knows that
 * this device listens to that topic.
 *
 * Android and iPhone (on iPhone, Firebase Messaging from Swift through a bridge: RemoteTopics.ios.kt). On desktop
 * there is no push and [supported] is false.
 */
interface RemoteTopics {
    val supported: Boolean

    fun subscribe(topic: String)

    fun unsubscribe(topic: String)

    /**
     * Forgets this phone's FCM token (on sign-out, [PushDevices]): whatever the server sends to that token fails and
     * deletes its document. The phone gets a new one and reports it to [PushTokens].
     */
    fun forgetToken() = Unit
}

internal expect fun platformRemoteTopics(): RemoteTopics

/**
 * This person's topics: "general" and, for the organization of each of their branches, "organization-{id}" (both with
 * "General"); for each of their branches (the main one and the ones they also visit), "branch-{id}"; for each group,
 * "group-{id}". Each group only if they did not turn it off in Profile › Notices (`preferences.notices`). The server
 * sends to these same topics.
 */
fun topicsFor(profile: UserProfile?): Set<String> = buildSet {
    val wants = profile?.preferences?.notices ?: NoticePreference()
    val branches = listOfNotNull(profile?.branch) + profile?.otherBranches.orEmpty()
    if (wants.general) {
        add(GENERAL_TOPIC)
        branches.mapNotNull { it.organization }.forEach { add("organization-" + topicSafe(it)) }
    }
    if (wants.branch) branches.forEach { add("branch-" + topicSafe(it.id)) }
    if (wants.groups) profile?.groups?.forEach { add("group-" + topicSafe(it)) }
}

const val GENERAL_TOPIC = "general"

/** FCM accepts letters, digits and `-_.~%` in the topic name. */
internal fun topicSafe(id: String) = id.lowercase().map { if (it.isLetterOrDigit() && it.code < 128 || it in "-_.~") it else '_' }.joinToString("")

/**
 * Keeps subscriptions up to date with the profile: when picking or changing branch or group, on sign-out (only
 * "general" remains). It remembers on the phone what it is subscribed to so it only removes what is left over.
 */
@Inject
@SingleIn(AppScope::class)
class TopicSubscriptions(
    private val session: SessionRepository,
    private val profiles: UserProfileRepository,
    private val topics: RemoteTopics,
    private val settings: Settings,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null

    fun start() {
        if (job != null || !topics.supported) return
        job = scope.launch {
            combine(session.currentUser, profiles.profile, PushTokens.current) { user, profile, token ->
                when {
                    user == null -> setOf(GENERAL_TOPIC) to token // Without a session there are no preferences: only the general topic.
                    profile == null -> null // With a session, the profile is still loading: nothing is touched.
                    else -> topicsFor(profile) to token
                }
            }.filterNotNull().distinctUntilChanged().collect { (wanted, token) -> sync(wanted, token) }
        }
    }

    private fun sync(wanted: Set<String>, token: String?) {
        // A new token (after forgetting the previous one on sign-out) carries no topics: it subscribes to all of them again.
        val sameToken = token == null || settings.getStringOrNull(KEY_TOKEN) == token
        val current = if (!sameToken) emptySet() else settings.getStringOrNull(KEY)?.split(",")?.filter { it.isNotBlank() }?.toSet().orEmpty()
        (current - wanted).forEach(topics::unsubscribe)
        (wanted - current).forEach(topics::subscribe)
        settings.putString(KEY, wanted.sorted().joinToString(","))
        token?.let { settings.putString(KEY_TOKEN, it) }
    }

    private companion object {
        const val KEY = "notifications.topics"
        const val KEY_TOKEN = "notifications.topics.token"
    }
}

@Inject
@ContributesIntoSet(AppScope::class, binding = binding<Initializer>())
class TopicSubscriptionsInitializer(private val subscriptions: TopicSubscriptions) : Initializer {
    override val id = "push-topics"
    override val label: String get() = Texts.Notifications.title
    override val phase = InitPhase.AppLaunch

    override suspend fun initialize(context: InitContext) = subscriptions.start()
}

/** Platforms without push notices yet. */
internal object NoRemoteTopics : RemoteTopics {
    override val supported = false

    override fun subscribe(topic: String) = Unit

    override fun unsubscribe(topic: String) = Unit
}
