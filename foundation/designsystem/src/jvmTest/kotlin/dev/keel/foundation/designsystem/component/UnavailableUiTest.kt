package dev.keel.foundation.designsystem.component

import dev.keel.foundation.common.Texts
import dev.keel.foundation.model.SectionLock
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import kotlinx.coroutines.flow.MutableStateFlow

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.model.TileModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.color
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A section switched off from the server is still visible, dimmed and with "Unavailable" and its message; tapping it still
 * reaches whoever opens it (the navigation stops it and shows the sheet). With KEEL_SNAPSHOTS=<folder> it saves how it looks.
 */
@OptIn(ExperimentalTestApi::class)
class UnavailableUiTest {
    @Test
    fun theSwitchedOffCardSaysUnavailableAndItsMessage() = runComposeUiTest {
        val locks = MutableStateFlow(mapOf("screen/catalog" to SectionLock("screen/catalog", "The catalog", "We are back on Monday the 6th with what is new.")))
        var tapped = ""
        setContent {
            CompositionLocalProvider(LocalSectionLocks provides locks) { KeelTheme {
                Box(Modifier.width(390.dp).background(KeelTheme.colors.background.color).padding(16.dp).testTag("screen")) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        // A card that opens something switched off: in place of its button, the note with the reason.
                        val lock = rememberSectionLock("screen/catalog")
                        Column(Modifier.clickable { tapped = "screen/catalog" }) {
                            Text("Seasonal catalog")
                            if (lock != null) KeelUnavailableNote(lock) else Text("Start")
                        }
                        KeelTileApps(
                            listOf(
                                TileModel(title = "Catalog", icon = "book", action = "screen/catalog"),
                                TileModel(title = "Notices", icon = "megaphone", action = "notices"),
                            ),
                            onAction = { tapped = it },
                        )
                    }
                }
            } }
        }
        onNodeWithText(Texts.Design.unavailable).assertIsDisplayed()
        onNodeWithText("We are back on Monday the 6th with what is new.").assertIsDisplayed()
        // No bar and no "Start": the card says why.
        onNodeWithText("Start").assertDoesNotExist()
        onNodeWithTag("section.unavailable", useUnmergedTree = true).performClick()
        assertEquals("screen/catalog", tapped)
        System.getenv("KEEL_SNAPSHOTS")?.let { out ->
            javax.imageio.ImageIO.write(onNodeWithTag("screen").captureToImage().toAwtImage(), "png", java.io.File(out, "unavailable.png"))
        }
    }
}
