package dev.keel.apps.shell

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.OverlayScene
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import dev.keel.foundation.navigation.NavScreens
import dev.keel.foundation.navigation.isSheet

/**
 * Draws what was registered with [NavScreens.sheet] on top of the screen below, without a window of its own: `KeelSheet`
 * already opens one.
 */
internal class SheetSceneStrategy : SceneStrategy<NavKey> {
    override fun SceneStrategyScope<NavKey>.calculateScene(entries: List<NavEntry<NavKey>>): Scene<NavKey>? {
        val sheet = entries.lastOrNull()?.takeIf { it.isSheet } ?: return null
        val below = entries.dropLast(1)
        // With nothing below there is nothing to go on top of: it is drawn as a screen.
        return if (below.isEmpty()) null else SheetScene(sheet, below)
    }
}

/** Equal if it shows the same: Navigation 3 compares scenes to know whether anything changed. */
private data class SheetScene(private val sheet: NavEntry<NavKey>, override val overlaidEntries: List<NavEntry<NavKey>>) : OverlayScene<NavKey> {
    override val key: Any = sheet.contentKey
    override val entries: List<NavEntry<NavKey>> = listOf(sheet)
    override val previousEntries: List<NavEntry<NavKey>> = overlaidEntries
    override val content: @Composable () -> Unit = { sheet.Content() }
}
