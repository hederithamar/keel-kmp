package dev.keel.foundation.designsystem.motion

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.keel.foundation.common.MotionPreference
import dev.keel.foundation.designsystem.theme.KeelTheme
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The motion pieces that are a `Modifier.Node` (MotionNodes.kt) do the same as when they were `composed`: they
 * move when they should, return to their place and, without motion, stay still. With the test clock, frame by frame.
 */
@OptIn(ExperimentalTestApi::class)
class MotionNodesUiTest {
    /** Where the marked piece is seen (with its layer's transform). */
    private fun ComposeUiTest.seen(): Rect = onNodeWithTag("piece", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    private fun near(a: Float, b: Float) = abs(a - b) < 0.5f

    /** A 100 dp piece with [effect] outside; [trigger] changes when the test asks. */
    private fun ComposeUiTest.piece(motion: MotionPreference = MotionPreference.Auto, effect: Modifier.(Int) -> Modifier): (Int) -> Unit {
        var trigger by mutableStateOf(0)
        mainClock.autoAdvance = false
        setContent {
            KeelTheme(motion = motion) {
                Box(Modifier.padding(40.dp).effect(trigger)) { Box(Modifier.size(100.dp).background(Color.Black).testTag("piece")) }
            }
        }
        mainClock.advanceTimeBy(50)
        return { trigger = it }
    }

    @Test
    fun theShakeMovesSidewaysAndReturns() = runComposeUiTest {
        val set = piece { shakeOn(it.takeIf { n -> n > 0 }) }
        val rest = seen()
        set(1)
        mainClock.advanceTimeBy(80)
        assertTrue(!near(seen().left, rest.left), "it did not shake")
        assertTrue(near(seen().top, rest.top), "the shake is sideways only")
        mainClock.advanceTimeBy(600)
        assertTrue(near(seen().left, rest.left), "it did not return to its place")
        // Once more with another error.
        set(2)
        mainClock.advanceTimeBy(80)
        assertTrue(!near(seen().left, rest.left), "it did not shake again")
        mainClock.advanceTimeBy(600)
        assertTrue(near(seen().left, rest.left))
    }

    @Test
    fun withoutMotionItNeitherShakesNorBounces() = runComposeUiTest {
        val set = piece(MotionPreference.Reduced) { shakeOn(it.takeIf { n -> n > 0 }).bounceOn(it) }
        val rest = seen()
        set(1)
        repeat(8) {
            mainClock.advanceTimeBy(40)
            assertEquals(rest, seen())
        }
    }

    @Test
    fun theBounceDoesNotPlayOnAppearingButDoesOnChange() = runComposeUiTest {
        val set = piece { bounceOn(it) }
        val rest = seen()
        mainClock.advanceTimeBy(300)
        assertEquals(rest, seen(), "it bounced on appearing")
        set(1)
        mainClock.advanceTimeBy(32)
        assertTrue(seen().width < rest.width - 1f, "it did not shrink to bounce")
        mainClock.advanceTimeBy(3000)
        assertTrue(near(seen().width, rest.width), "it did not return to its size")
    }

    @Test
    fun whenPressedItShrinksALittleAndReturnsOnRelease() = runComposeUiTest {
        mainClock.autoAdvance = false
        setContent {
            KeelTheme {
                val source = remember { MutableInteractionSource() }
                Box(Modifier.padding(40.dp).pressScale(source).clickable(interactionSource = source, indication = null) {}) {
                    Box(Modifier.size(100.dp).testTag("piece"))
                }
            }
        }
        mainClock.advanceTimeBy(50)
        val rest = seen()
        onNodeWithTag("piece", useUnmergedTree = true).performTouchInput { down(center) }
        mainClock.advanceTimeBy(600)
        assertTrue(near(seen().width, rest.width * 0.97f), "pressed it measures ${seen().width} and not 97 % of ${rest.width}")
        onNodeWithTag("piece", useUnmergedTree = true).performTouchInput { up() }
        mainClock.advanceTimeBy(600)
        assertTrue(near(seen().width, rest.width), "it did not return on release")
    }

    /**
     * A quick tap: the release arrives in the same frame as the press, before it has started to shrink. With a dispatcher
     * that queues, like the phone's: the test's usual one runs each `launch` right away and does not show it.
     */
    @Test
    fun aQuickTapDoesNotLeaveItShrunk() = runComposeUiTest(effectContext = StandardTestDispatcher()) {
        mainClock.autoAdvance = false
        val source = MutableInteractionSource()
        setContent {
            KeelTheme { Box(Modifier.padding(40.dp).pressScale(source)) { Box(Modifier.size(100.dp).testTag("piece")) } }
        }
        mainClock.advanceTimeBy(50)
        val rest = seen()
        val press = PressInteraction.Press(Offset.Zero)
        source.tryEmit(press)
        source.tryEmit(PressInteraction.Release(press))
        mainClock.advanceTimeBy(1000)
        assertTrue(near(seen().width, rest.width), "it stayed at ${seen().width} of ${rest.width}")
    }

    @Test
    fun theCoinSpinsOnceAndReportsWhenDone() = runComposeUiTest {
        var done = 0
        val set = piece { coinFlip(play = it > 0, onDone = { done++ }) }
        val rest = seen()
        mainClock.advanceTimeBy(500)
        assertEquals(0, done, "without being asked it neither spins nor reports")
        set(1)
        mainClock.advanceTimeBy(MotionDurations.MEDIUM + MotionDurations.CELEBRATE / 4L)
        assertTrue(seen().width < rest.width - 1f, "halfway around it looks narrower")
        assertEquals(0, done)
        mainClock.advanceTimeBy(MotionDurations.CELEBRATE + 200L)
        assertEquals(1, done)
        assertTrue(near(seen().width, rest.width), "when done it faces front")
    }

    @Test
    fun withoutAnimationsTheCoinReportsOnce() = runComposeUiTest {
        var done = 0
        val set = piece(MotionPreference.Off) { coinFlip(play = it > 0, onDone = { done++ }) }
        set(1)
        mainClock.advanceTimeBy(50)
        assertEquals(1, done)
    }

    @Test
    fun theShineSweepsOnceAndGoes() = runComposeUiTest {
        val set = piece { shineOnce(play = it > 0) }
        fun brightest(): Int {
            val image = onNodeWithTag("piece").captureToImage().toAwtImage()
            return (0 until image.width).maxOf { x -> image.getRGB(x, image.height / 2) and 0xFF }
        }
        assertEquals(0, brightest(), "without being asked it does not shine")
        set(1)
        mainClock.advanceTimeBy(MotionDurations.MEDIUM + MotionDurations.CELEBRATE / 2L + MotionDurations.CELEBRATE / 2L)
        assertTrue(brightest() > 60, "halfway the shine is not visible")
        mainClock.advanceTimeBy(MotionDurations.CELEBRATE + 200L)
        assertEquals(0, brightest(), "the shine did not go away")
    }
}
