package dev.keel.foundation.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * A group's badge by its id (a team, a chapter, a club…): the one that fills a circle or an app tile ([Badge], from
 * `TileModel.badge`) and the small mark next to a row ([Mark]). The base draws none; the project installs its own when
 * the app opens with [GroupBadges.install].
 */
interface GroupBadge {
    /** true if [id] has a badge of its own; if not, the tile is drawn with its logo or its icon. */
    fun has(id: String): Boolean

    @Composable
    fun Badge(id: String, modifier: Modifier)

    /** The small mark (e.g. in a settings row); by default, the same badge. */
    @Composable
    fun Mark(id: String, modifier: Modifier) {
        Badge(id, modifier)
    }
}

/** The group badges the project installed (none in the base). */
object GroupBadges {
    @kotlin.concurrent.Volatile
    private var installed: GroupBadge? = null

    /** The project's badges, if it installed some. */
    val current: GroupBadge? get() = installed

    /** Replaces the installed badges with [badge] (null: none). */
    fun install(badge: GroupBadge?) {
        installed = badge
    }

    /** The badges that draw [id]'s, if any. */
    fun of(id: String?): GroupBadge? = id?.let { key -> installed?.takeIf { it.has(key) } }
}
