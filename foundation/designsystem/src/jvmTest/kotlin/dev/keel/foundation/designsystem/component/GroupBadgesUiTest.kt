package dev.keel.foundation.designsystem.component

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import dev.keel.foundation.designsystem.model.TileModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertNull

/** A tile with a `badge` shows the project's group badge; without one installed, its icon as always. */
@OptIn(ExperimentalTestApi::class)
class GroupBadgesUiTest {
    private object Teams : GroupBadge {
        override fun has(id: String) = id == "red"

        @Composable
        override fun Badge(id: String, modifier: Modifier) {
            Text("badge:$id", modifier)
        }
    }

    @AfterTest fun reset() = GroupBadges.install(null)

    @Test
    fun anInstalledBadgeFillsTheCircleOfItsGroupOnly() = runComposeUiTest {
        GroupBadges.install(Teams)
        setContent {
            KeelTheme {
                KeelTileCircles(listOf(TileModel("Red", badge = "red"), TileModel("Blue", badge = "blue")), onAction = {})
            }
        }
        onNodeWithText("badge:red").assertIsDisplayed()
        onNodeWithText("Blue").assertIsDisplayed()
    }

    @Test
    fun withoutBadgesNoGroupHasOne() {
        assertNull(GroupBadges.of("red"))
        GroupBadges.install(Teams)
        assertNull(GroupBadges.of("blue"))
        assertNull(GroupBadges.of(null))
    }
}
