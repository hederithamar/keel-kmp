package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.model.TopBarAction
import dev.keel.foundation.designsystem.model.TopBarModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The top bar: the `trailing` content (the "⋯" menu) goes after the actions, without covering them. */
@OptIn(ExperimentalTestApi::class)
class KeelTopBarUiTest {
    @Test
    fun theMenuGoesAfterSaveWithoutCoveringIt() = runComposeUiTest {
        var tapped = ""
        setContent {
            KeelTheme {
                KeelTopBar(
                    TopBarModel("A very long screen title that does not fit completely in the bar", showBack = true, actions = listOf(TopBarAction.save(false))),
                    onAction = { tapped = it },
                    trailing = { Box(Modifier.size(48.dp).testTag("more")) },
                )
            }
        }
        val save = onNodeWithContentDescription(Texts.Common.save)
        assertTrue(save.getBoundsInRoot().right <= onNodeWithTag("more").getBoundsInRoot().left)
        save.performClick()
        assertEquals(TopBarAction.SAVE_ID, tapped)
    }
}
