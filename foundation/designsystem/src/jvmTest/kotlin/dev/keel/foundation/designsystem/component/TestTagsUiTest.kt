package dev.keel.foundation.designsystem.component

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The fixed ids used by the flow tests (`id: "actions.primary"`, `id: "dialog.confirm"`): if a change
 * removes them or moves them to another button, it fails here in seconds and not on the emulator.
 */
@OptIn(ExperimentalTestApi::class)
class TestTagsUiTest {
    @Test
    fun bottomActionsHaveTheirIdAndRespond() = runComposeUiTest {
        var primary = 0
        var secondary = 0
        setContent {
            KeelTheme {
                KeelBottomActions(
                    primary = ButtonModel("Next"),
                    onPrimary = { primary++ },
                    secondary = ButtonModel("Back"),
                    onSecondary = { secondary++ },
                )
            }
        }
        onNodeWithTag(TAG_PRIMARY).assertIsDisplayed().performClick()
        onNodeWithTag(TAG_SECONDARY).assertIsDisplayed().performClick()
        assertEquals(1, primary)
        assertEquals(1, secondary)
    }

    @Test
    fun dialogConfirmsAndCancelsById() = runComposeUiTest {
        var confirmed = 0
        var dismissed = 0
        setContent {
            KeelTheme {
                KeelDialog(onDismiss = { dismissed++ }, confirmLabel = "Finish", onConfirm = { confirmed++ }, title = "Finish?", dismissLabel = "Cancel")
            }
        }
        onNodeWithText("Finish?").assertIsDisplayed()
        onNodeWithTag("dialog.confirm").performClick()
        onNodeWithTag("dialog.cancel").performClick()
        assertEquals(1, confirmed)
        assertEquals(1, dismissed)
    }
}
