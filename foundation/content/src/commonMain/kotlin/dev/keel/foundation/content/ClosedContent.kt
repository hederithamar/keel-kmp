package dev.keel.foundation.content

import dev.keel.foundation.common.Texts
import dev.keel.foundation.common.attempt
import dev.keel.foundation.domain.ContentGate
import dev.keel.foundation.domain.SectionLocks
import dev.keel.foundation.model.SectionLock
import dev.keel.foundation.startup.InitContext
import dev.keel.foundation.startup.InitPhase
import dev.keel.foundation.startup.Initializer
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.Multibinds
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/**
 * A section of the app that has nothing to show unless the [ContentGate] hands its content to this person: [key] is its
 * action ("screen/gifts"), the same as its content in the gate with `~`. A project feature contributes it with
 * `@Provides @IntoSet`. A list the gate already splits ([pieces]) does not need one: it only brings what is theirs.
 */
data class GatedSection(val key: String, val title: () -> String)

/** Declares the Set so that an app without a gate also compiles. */
@ContributesTo(AppScope::class)
interface GatedSectionBindings {
    @Multibinds(allowEmpty = true)
    val gatedSections: Set<GatedSection>
}

/** The [sections] that are not in [granted] (keys with `~`), hidden; none if there is no gate or it has not answered yet. */
internal fun closedSections(sections: Set<GatedSection>, granted: Set<String>?): Map<String, SectionLock> =
    if (granted == null) emptyMap()
    else sections.filterNot { it.key.replace('/', '~') in granted }
        .associate { it.key to SectionLock(it.key, it.title(), Texts.Content.closed, hidden = true) }

/**
 * What the gate keeps closed by default has nothing written in Firestore, so the app would not know: it would show a
 * section that never loads. It is hidden as soon as the gate answers, and comes back on its own when it opens.
 */
@Inject
@SingleIn(AppScope::class)
@ContributesIntoSet(AppScope::class, binding = binding<Initializer>())
class ClosedContentInitializer(
    private val content: HostedContent,
    private val locks: SectionLocks,
    private val sections: Set<GatedSection>,
) : Initializer {
    override val id = "closed-content"
    override val label: String get() = Texts.Content.closedInitializer
    override val phase = InitPhase.AppLaunch

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var started = false

    override suspend fun initialize(context: InitContext) {
        locks.setClosed(closedSections(sections, content.granted.value))
        if (started) return
        started = true
        scope.launch { content.granted.collect { locks.setClosed(closedSections(sections, it)) } }
        // The gate takes up to a minute to notice a change in Firestore: it is asked once it knows.
        scope.launch {
            locks.fromApp.drop(1).collectLatest {
                delay(GATE_DELAY)
                attempt { content.sync(force = true) }
            }
        }
    }

    private companion object {
        val GATE_DELAY = 65.seconds
    }
}
