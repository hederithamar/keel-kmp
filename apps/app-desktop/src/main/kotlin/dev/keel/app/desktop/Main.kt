package dev.keel.app.desktop

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyShortcut
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.MenuBar
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import dev.keel.app.KeelApp
import dev.keel.foundation.common.AppIdentity
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.component.KeelMark
import dev.keel.app.createAppGraph
import dev.keel.app.refreshContent
import java.awt.Dimension
import java.awt.GraphicsEnvironment
import kotlinx.coroutines.launch

fun main() {
    // Before anything else: the name, the id and the colors are this app's (AppIdentity).
    dev.keel.app.installThisApp()
    // The debug menu: `./gradlew :apps:app-desktop:run -Dkeel.debug=true` does not reach the app; it is requested with the
    // environment variable KEEL_DEBUG=1.
    dev.keel.foundation.common.DebugOverrides.enabled = System.getenv("KEEL_DEBUG") == "1"
    val graph = createAppGraph()
    application {
        val scope = rememberCoroutineScope()
        Window(
            onCloseRequest = ::exitApplication,
            title = AppIdentity.NAME,
            icon = rememberVectorPainter(KeelMark.appIcon),
            // Starts at portrait tablet size, centered. Afterward it can be resized or maximized freely.
            state = rememberWindowState(size = tabletWindowSize(), position = WindowPosition(Alignment.Center)),
        ) {
            // Minimum size so as not to crush the design (in the system's logical points/pixels).
            LaunchedEffect(Unit) { window.minimumSize = Dimension(360, 640) }
            MenuBar {
                Menu(Texts.Shell.Desktop.viewMenu) {
                    // Checks whether new content was published (the equivalent of pull to refresh).
                    Item(Texts.Shell.Desktop.refresh, shortcut = KeyShortcut(Key.R, meta = true)) { scope.launch { refreshContent(graph) } }
                }
            }
            // Screens adapt on their own to the window width (KeelContentWidth): no fixed column is needed.
            KeelApp(graph)
        }
    }
}

/**
 * Size of a portrait iPad (820x1180). If it does not fit on the screen (e.g. a laptop), it is scaled
 * keeping the proportion to take up at most 90% of the available area.
 */
private fun tabletWindowSize(): DpSize {
    val width = 820f
    val height = 1180f
    val screen = runCatching { GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds }.getOrNull()
    val scale = if (screen == null) 1f else minOf(1f, screen.width * 0.9f / width, screen.height * 0.9f / height)
    return DpSize((width * scale).dp, (height * scale).dp)
}
