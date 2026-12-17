package dev.keel.foundation.dashboard

import dev.keel.foundation.common.attempt
import dev.keel.foundation.domain.SessionRepository
import com.russhwolf.settings.Settings
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.serialization.json.Json

/**
 * How many times you open each thing from the server-built screens (per action: "notices", "vertical/catalogo"…).
 * It lives only on the phone, with no ids of the person: it fills «Lo que más usas» on the «Todo» screen.
 */
interface UsageCounter {
    fun count(action: String)
    fun counts(): Map<String, Int>
}

object NoUsage : UsageCounter {
    override fun count(action: String) = Unit
    override fun counts(): Map<String, Int> = emptyMap()
}

@Inject
@ContributesBinding(AppScope::class)
class SettingsUsageCounter(private val settings: Settings, private val session: SessionRepository = NoSession) : UsageCounter {
    // "Lo que más usas" belongs to each account: another person on the same phone does not see the previous one's habits.
    private fun key() = "$KEY.${session.currentUser.value?.id ?: "guest"}"

    override fun count(action: String) {
        val all = counts().toMutableMap()
        all[action] = (all[action] ?: 0) + 1
        // Only the most used: so that the list does not grow endlessly.
        val kept = all.entries.sortedByDescending { it.value }.take(MAX).associate { it.key to it.value }
        settings.putString(key(), Json.encodeToString(kept))
    }

    override fun counts(): Map<String, Int> =
        settings.getStringOrNull(key())?.let { attempt { Json.decodeFromString<Map<String, Int>>(it) }.getOrNull() }.orEmpty()

    private object NoSession : SessionRepository {
        override val currentUser: kotlinx.coroutines.flow.StateFlow<dev.keel.foundation.model.User?> = kotlinx.coroutines.flow.MutableStateFlow(null)
    }

    private companion object {
        const val KEY = "dashboard.usage"
        const val MAX = 40
    }
}

/**
 * Fills the `usage` sections (see [dev.keel.foundation.sdui.home.TileGridSection.usage]) with the tiles from the same screen
 * that you open the most, up to [limit]; the ones the section carries fill in whatever is missing.
 */
internal fun ScreenLayout.withUsage(counts: Map<String, Int>, limit: Int = 4): ScreenLayout {
    val tiles = sections.filterIsInstance<dev.keel.foundation.sdui.home.TileGridSection>()
    if (tiles.none { it.usage }) return this
    val others = tiles.filter { !it.usage }.flatMap { it.tiles }.filter { it.action != null }.distinctBy { it.action }
    return copy(
        sections = sections.map { section ->
            if (section !is dev.keel.foundation.sdui.home.TileGridSection || !section.usage) return@map section
            val used = others.filter { (counts[it.action] ?: 0) > 0 }.sortedByDescending { counts[it.action] ?: 0 }
            section.copy(tiles = (used + section.tiles).distinctBy { it.action }.take(limit))
        },
    )
}
