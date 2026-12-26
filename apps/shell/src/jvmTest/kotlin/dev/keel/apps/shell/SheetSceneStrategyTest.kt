package dev.keel.apps.shell

import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.ui.NavDisplay
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.component.KeelSheet
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.navigation.NavScreens
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.Serializable

@Serializable private data object Below : NavKey

@Serializable private data object Sheet : NavKey

/** A screen registered with [NavScreens.sheet]: a single window, on top of the one that opened it, which works again on closing. */
@OptIn(ExperimentalTestApi::class)
class SheetSceneStrategyTest {
    @Test
    fun theSheetOpensOverItsScreenInOneWindowAndClosesOnlyItself() = runComposeUiTest {
        val stack = mutableStateListOf<NavKey>(Below, Below, Sheet)
        val screens = NavScreens().apply {
            screen<Below> { Text("Below") }
            sheet<Sheet> { KeelSheet(onDismiss = { stack.removeAt(stack.lastIndex) }, title = "Orders") { Text("Order 1") } }
        }
        setContent {
            KeelTheme {
                NavDisplay(stack, sceneStrategies = listOf(SheetSceneStrategy(), DialogSceneStrategy()), entryProvider = screens.provider)
            }
        }
        onNodeWithText("Order 1").assertIsDisplayed()
        onNodeWithText("Below").assertExists()
        // The app's window and the sheet's: with one more, on iOS closing it left the app without touch.
        assertEquals(2, onAllNodes(isRoot()).fetchSemanticsNodes().size)

        onNodeWithContentDescription(Texts.Common.close).performClick()
        waitForIdle()
        assertEquals(listOf<NavKey>(Below, Below), stack.toList())
        assertEquals(1, onAllNodes(isRoot()).fetchSemanticsNodes().size)
        onNodeWithText("Below").assertIsDisplayed()
    }

    @Test
    fun aSheetWithNothingBelowIsStillDrawn() = runComposeUiTest {
        val screens = NavScreens().apply { sheet<Sheet> { Text("Order 1") } }
        setContent { NavDisplay(listOf<NavKey>(Sheet), sceneStrategies = listOf(SheetSceneStrategy()), entryProvider = screens.provider) }
        onNodeWithText("Order 1").assertIsDisplayed()
    }
}
