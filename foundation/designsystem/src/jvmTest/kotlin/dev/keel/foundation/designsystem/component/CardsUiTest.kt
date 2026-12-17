package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import dev.keel.foundation.designsystem.model.NoticeStripModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Notices (the strip, the list and the gradient card) are drawn with their text and lead to their action when tapped.
 */
@OptIn(ExperimentalTestApi::class)
class CardsUiTest {
    @Test
    fun noticesShowTheirTitleAndOpen() = runComposeUiTest {
        val opened = mutableListOf<String>()
        val notice = NoticeStripModel(eyebrow = "Your branch", title = "We close early on Friday", action = "notices")
        setContent {
            KeelTheme {
                Column {
                    KeelNoticeStrip(notice, onClick = { opened += "strip" })
                    KeelNoticeList(listOf(notice.copy(title = "Inventory on Monday", action = "notice/2")), onAction = { opened += it })
                    KeelNoticeCard(NoticeStripModel(eyebrow = "Notice", title = "Team meeting", action = "notice/3"), onClick = { opened += "card" })
                }
            }
        }
        onNodeWithText("We close early on Friday", substring = true, useUnmergedTree = true).assertIsDisplayed().performClick()
        onNodeWithText("Inventory on Monday", substring = true, useUnmergedTree = true).assertIsDisplayed().performClick()
        onNodeWithText("Team meeting", substring = true, useUnmergedTree = true).assertIsDisplayed().performClick()
        assertEquals(listOf("strip", "notice/2", "card"), opened)
    }
}
