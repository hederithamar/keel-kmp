package dev.keel.foundation.dashboard

import dev.keel.foundation.common.Texts
import dev.keel.foundation.model.SectionLock
import dev.keel.foundation.model.SectionKeys
import dev.keel.foundation.domain.SectionLocks

import dev.keel.foundation.common.attempt
import dev.keel.foundation.content.HostedContent
import dev.keel.foundation.startup.InitContext
import dev.keel.foundation.startup.InitPhase
import dev.keel.foundation.startup.Initializer
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * `config/sections.json`: the sections switched off from the server and the reason for each. One per section:
 *
 * ```json
 * {"schemaVersion": 1, "sections": {
 *   "screen/catalogo": {"title": "El catálogo", "message": "Volvemos el lunes con lo nuevo."},
 *   "notices": {"title": "Avisos", "message": "Muy pronto.", "hidden": true}
 * }}
 * ```
 *
 * Without `hidden`, what is switched off shows with a lock; with `"hidden": true` it does not show (versions that do
 * not know the field show it with a lock).
 *
 * The keys are those of [SectionKeys.keyOf]: the action without a query («notices», «screen» or «screen/x»). What is
 * in the list is switched off; to switch it on, remove it. Without the file, or if it cannot be read, everything stays
 * available.
 */
@Serializable
internal data class SectionsConfig(val schemaVersion: Int = 1, val sections: Map<String, SectionEntry> = emptyMap())

@Serializable
internal data class SectionEntry(val title: String, val message: String = "", val hidden: Boolean = false)

internal fun parseSections(raw: String?): Map<String, SectionLock> {
    val config = raw?.let { attempt { json.decodeFromString(SectionsConfig.serializer(), it) }.getOrNull() } ?: return emptyMap()
    return config.sections.mapValues { (key, e) -> SectionLock(key.trim().trimEnd('/'), e.title, e.message, e.hidden) }
        .mapKeys { it.value.key }
}

private val json = Json { ignoreUnknownKeys = true }

/**
 * Reads `config/sections.json` when the app opens (what is saved, instantly) and keeps it up to date when a deploy
 * changes it ([HostedContent.observe]): switching a section off or on arrives by itself, without updating the app.
 */
@Inject
@ContributesIntoSet(AppScope::class, binding = binding<Initializer>())
class SectionAvailabilityInitializer(private val content: HostedContent, private val locks: SectionLocks) : Initializer {
    override val id = "sections"
    override val label: String get() = Texts.Dashboard.initializer
    override val phase = InitPhase.AppLaunch
    override val timeout = 1.seconds

    override suspend fun initialize(context: InitContext) {
        locks.set(parseSections(content.cached(PATH)))
        if (started) return
        started = true
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            content.observe(PATH).collect { locks.set(parseSections(it)) }
        }
    }

    private var started = false

    companion object {
        const val PATH = "config/sections.json"
    }
}
