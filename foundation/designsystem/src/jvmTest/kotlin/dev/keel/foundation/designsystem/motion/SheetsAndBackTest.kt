package dev.keel.foundation.designsystem.motion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.CompositionLocalProvider
import dev.keel.foundation.designsystem.layout.LocalWindowWidth
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.component.KeelSheet
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.color
import kotlinx.coroutines.launch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Sheets and the back gesture that follows the
 * finger (KeelNavTransitions: halfway through the gesture, halfway through the transition).
 */
@OptIn(ExperimentalTestApi::class)
class SheetsAndBackTest {
    @Test
    fun theCommonSheetCanSitOverTheBackgroundAndClosesWithTheX() = runComposeUiTest {
        var dismissed = 0
        setContent {
            KeelTheme {
                KeelSheet(onDismiss = { dismissed++ }, title = "Orders", containerColor = KeelTheme.colors.background.color) {
                    Text("Order 1")
                }
            }
        }
        onNodeWithText("Orders").assertIsDisplayed()
        onNodeWithText("Order 1").assertIsDisplayed()
        onNodeWithContentDescription(Texts.Common.close).performClick()
        waitForIdle()
        assertTrue(dismissed >= 1, "the \"×\" did not close the sheet")
    }

    /** A sheet whose content has its own title: a short line next to the "×", on a phone and as a window. */
    @Test
    fun withoutATitleTheShortLineTakesItsPlace() = listOf(390.dp, 1000.dp).forEach { width ->
        runComposeUiTest {
            var dismissed = 0
            setContent {
                CompositionLocalProvider(LocalWindowWidth provides width) {
                    KeelTheme { KeelSheet(onDismiss = { dismissed++ }, title = null, eyebrow = "Returns") { Text("How to return an order") } }
                }
            }
            onNodeWithText("Returns", ignoreCase = true).assertIsDisplayed()
            onNodeWithContentDescription(Texts.Common.close).performClick()
            waitForIdle()
            assertTrue(dismissed >= 1, "the \"×\" did not close the sheet ($width)")
        }
    }

    @Test
    fun theTappableTitleCarriesItsArrowAndOpensItsOwn() = runComposeUiTest {
        var opened = 0
        setContent {
            KeelTheme {
                KeelSheet(onDismiss = {}, title = "Downtown", onTitleClick = { opened++ }) { Text("Schedule") }
            }
        }
        // "Downtown ▾" opens the sheet to switch branch.
        onNodeWithTag("sheet.title").assertIsDisplayed().performClick()
        waitForIdle()
        assertTrue(opened == 1, "tapping the title did not open anything")
    }

    @Test
    fun theSheetOfItsOwnRouteRisesFromBelowAndDescendsWhenClosing() = runComposeUiTest {
        mainClock.autoAdvance = false
        var closed = false
        var close: () -> Unit = {}
        setContent {
            KeelTheme {
                val rise = rememberSheetRise()
                val scope = rememberCoroutineScope()
                close = { scope.launch { rise.hide(); closed = true } }
                Box(Modifier.size(390.dp, 760.dp)) {
                    Box(Modifier.align(Alignment.BottomCenter).size(390.dp, 300.dp).sheetRise(rise).testTag("sheet"))
                }
            }
        }
        fun top() = onNodeWithTag("sheet", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top
        mainClock.advanceTimeBy(16)
        val start = top()
        mainClock.advanceTimeBy(MotionDurations.MEDIUM + 100L)
        val placed = top()
        assertTrue(start - placed > 200f, "it did not rise from below ($start → $placed)")
        close()
        mainClock.advanceTimeBy(MotionDurations.MEDIUM / 2L)
        assertTrue(top() > placed + 20f, "it does not descend when closing")
        assertTrue(!closed, "it closed before finishing descending")
        mainClock.advanceTimeBy(MotionDurations.MEDIUM.toLong())
        assertTrue(closed, "it did not close after finishing descending")
    }

    @Test
    fun halfwayBackTheScreenIsStillVisible() = runComposeUiTest {
        mainClock.autoAdvance = false
        var back by mutableStateOf(false)
        val leaving = Color(0xFFE53935)
        setContent {
            KeelTheme {
                val motion = KeelTheme.motion
                Box(Modifier.size(200.dp).background(Color.White).testTag("root")) {
                    AnimatedContent(back, transitionSpec = { KeelNavTransitions.popEnter(motion) togetherWith KeelNavTransitions.popExit(motion) }, label = "back") { isBack ->
                        if (isBack) Box(Modifier.fillMaxSize()) else Box(Modifier.fillMaxSize().background(leaving))
                    }
                }
            }
        }
        mainClock.advanceTimeBy(100)
        back = true
        mainClock.advanceTimeBy(16)
        // Halfway through the transition (like halfway through the gesture), what leaves is halfway along: it exits whole to the right
        // (it does not fade before the finger), so the left half is already uncovered and the right one is still covered.
        mainClock.advanceTimeBy(MotionDurations.NAV / 2L - 16L)
        val image = onNodeWithTag("root").captureToImage().toAwtImage()
        assertEquals(Color.White.toArgb(), image.getRGB(50, 100), "halfway back the left should already look uncovered")
        assertEquals(leaving.toArgb(), image.getRGB(170, 100), "halfway back the leaving screen should still cover the right")
        mainClock.advanceTimeBy(MotionDurations.NAV + 100L)
        val end = onNodeWithTag("root").captureToImage().toAwtImage().getRGB(150, 100)
        assertEquals(Color.White.toArgb(), end, "when finished the one that left is still visible")
    }
}
