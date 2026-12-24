package dev.keel.foundation.data.sections

import dev.keel.foundation.common.Texts
import dev.keel.foundation.data.cache.CachedResources
import dev.keel.foundation.domain.SectionLocks
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.startup.InitContext
import dev.keel.foundation.startup.InitPhase
import dev.keel.foundation.startup.Initializer
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Brings what is turned off in Firestore ([AppLocksRemote]) to [SectionLocks]: on sign-in and every 10 minutes. Offline,
 * the last thing read stays, also when opening the app.
 */
@Inject
@SingleIn(AppScope::class)
class AppLocksSync(
    private val session: SessionRepository,
    private val remote: AppLocksRemote,
    private val locks: SectionLocks,
    caches: CachedResources,
    private val clock: Clock = Clock.System,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null
    private val _state = MutableStateFlow(AppLocks())

    /** One read at a time: the one asked for after saving starts over, it does not settle for one that left earlier. */
    private val reading = Mutex()

    private val cached = caches.create("sections", AppLocks.serializer(), EVERY) { remote.load(known = _state.value.mine) }

    /** Everything that is set, also what this person sees for being on a list: for the project's screen that manages it. */
    val state: StateFlow<AppLocks> = _state.asStateFlow()

    fun start() {
        if (job != null || !remote.available) return
        job = scope.launch {
            session.currentUser.map { it?.id }.distinctUntilChanged().collectLatest { uid ->
                cached.use(uid)
                show()
                while (uid != null) {
                    refresh()
                    delay(EVERY)
                }
            }
        }
    }

    /** Reads again: after changing something, so it shows right away. */
    suspend fun refresh() {
        reading.withLock { cached.refresh(force = true) }
        // Also offline: what has already ended is removed.
        show()
    }

    private fun show() {
        val all = cached.value.value ?: AppLocks()
        _state.value = all
        locks.setFromApp(all.forMe(clock.now()))
    }

    private companion object {
        val EVERY = 10.minutes
    }
}

@Inject
@ContributesIntoSet(AppScope::class, binding = binding<Initializer>())
class AppLocksInitializer(private val sync: AppLocksSync) : Initializer {
    override val id = "sections-app"
    override val label: String get() = Texts.Dashboard.initializer
    override val phase = InitPhase.AppLaunch

    override suspend fun initialize(context: InitContext) = sync.start()
}
