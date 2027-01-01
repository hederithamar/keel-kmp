package dev.keel.foundation.designsystem.motion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The transition from the card (KeelSharedBounds.kt: it returns to the card, one key per screen, the one you tap) and
 * "a section's arrival" (KeelArrival.kt), frame by frame.
 */
@OptIn(ExperimentalTestApi::class)
class SharedAndArrivalTest {
    /** What is behind stays still while what opens grows (like navigation with the card transition). */
    private fun hold() = fadeOut(tween(MotionDurations.LONG), targetAlpha = 0.999f)

    private val content = Color(0xFFE53935)

    private fun ComposeUiTest.pixel(x: Int, y: Int): Int = onNodeWithTag("root").captureToImage().toAwtImage().getRGB(x, y)

    @Test
    fun whatTheCardOpensReturnsExactlyToTheCard() = runComposeUiTest {
        var open by mutableStateOf(false)
        mainClock.autoAdvance = false
        setContent {
            KeelTheme {
                Box(Modifier.size(390.dp, 760.dp).background(KeelTheme.colors.background.color).testTag("root")) {
                    KeelSharedTransitions {
                        AnimatedContent(
                            open,
                            // Like navigation: when going back, what leaves stays on top of what returns.
                            transitionSpec = {
                                (EnterTransition.None togetherWith hold())
                                    .apply { targetContentZIndex = if (targetState) 1f else -1f }
                            },
                            label = "nav",
                        ) { isOpen ->
                            if (isOpen) {
                                KeelSharedDestination(this, "detail") { Box(Modifier.fillMaxSize().background(content)) }
                            } else {
                                ProvideNavScene(this) {
                                    // The brand card, at the bottom right (150 × 200 dp from 220, 520).
                                    Box(Modifier.fillMaxSize()) {
                                        Box(Modifier.padding(start = 220.dp, top = 520.dp).size(150.dp, 200.dp).keelSharedBounds("detail").background(Color.Blue))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        mainClock.advanceTimeBy(100)
        val bg = pixel(10, 10)
        open = true
        // Halfway open it has already grown outside the card, but does not cover the screen yet.
        mainClock.advanceTimeBy(MotionDurations.LONG / 2L)
        assertTrue(pixel(200, 480) != bg, "the place does not grow from the card")
        assertEquals(bg, pixel(10, 10), "the place does not come out of the card: it already covers the corner")
        mainClock.advanceTimeBy(MotionDurations.LONG + 300L)
        assertEquals(content.toArgb(), pixel(10, 10), "when opening finishes, the place covers the screen")
        open = false
        // Near the end of the return, what is visible is inside the card and the corner is already the home.
        mainClock.advanceTimeBy(MotionDurations.LONG - 40L)
        assertEquals(bg, pixel(10, 10), "the place did not return to the card")
        assertEquals(bg, pixel(200, 480), "the place spills out of the card when returning")
        assertTrue(pixel(295, 620) != bg, "nothing is visible in the card when returning")
        mainClock.advanceTimeBy(MotionDurations.LONG + 300L)
    }

    /** At rest the piece is not clipped: what it draws around itself (its shadow) is seen whole. */
    @Test
    fun atRestThePiecesShadowIsNotCut() = runComposeUiTest {
        setContent {
            KeelTheme {
                Box(Modifier.size(200.dp).background(Color.White).testTag("root")) {
                    KeelSharedTransitions {
                        AnimatedContent(Unit, label = "nav") { _ ->
                            ProvideNavScene(this) {
                                Box(
                                    Modifier.padding(50.dp).size(100.dp).keelSharedBounds("bar")
                                        .drawBehind { drawRect(Color.Blue, topLeft = Offset(0f, size.height), size = Size(size.width, 10f)) },
                                )
                            }
                        }
                    }
                }
            }
        }
        waitForIdle()
        assertEquals(Color.Blue.toArgb(), pixel(100, 155))
    }

    @Test
    fun twoPiecesWithTheSameKeyDoNotBreakTheTransition() = sameKeyTwice(touchSecond = false)

    @Test
    fun withTheSameKeyItGrowsFromTheOneYouTapped() = sameKeyTwice(touchSecond = true)

    private fun sameKeyTwice(touchSecond: Boolean) = runComposeUiTest {
        var open by mutableStateOf(false)
        mainClock.autoAdvance = false
        setContent {
            KeelTheme {
                Box(Modifier.size(390.dp, 760.dp).background(KeelTheme.colors.background.color).testTag("root")) {
                    KeelSharedTransitions {
                        AnimatedContent(open, transitionSpec = { EnterTransition.None togetherWith hold() }, label = "nav") { isOpen ->
                            ProvideNavScene(this) {
                                if (isOpen) {
                                    Box(Modifier.fillMaxSize().keelSharedBounds("card").background(content))
                                } else {
                                    // The same action twice on the screen (e.g. the hero and a row): it grows from the first one.
                                    Box(Modifier.fillMaxSize()) {
                                        Box(Modifier.padding(start = 20.dp, top = 20.dp).size(100.dp).keelSharedBounds("card").background(Color.Blue))
                                        Box(Modifier.padding(start = 260.dp, top = 600.dp).size(100.dp).keelSharedBounds("card").background(Color.Green).testTag("second"))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        mainClock.advanceTimeBy(100)
        val bg = pixel(200, 300)
        val green = pixel(310, 650)
        if (touchSecond) {
            // You tap the second one: it keeps the key (the first one no longer does).
            onNodeWithTag("second").performTouchInput { down(center) }
            mainClock.advanceTimeBy(32)
            // It opens on release, like a real tap.
            onNodeWithTag("second").performTouchInput { up() }
        }
        open = true
        mainClock.advanceTimeBy(48)
        if (touchSecond) {
            // At the start, what grows comes out of the second one (bottom right) and the first goes away with the start.
            assertTrue(pixel(310, 650) != green && pixel(310, 650) != bg, "it does not grow from the piece you tapped")
            assertEquals(bg, pixel(200, 300), "it grows from somewhere else")
        } else {
            // With none tapped, it grows from the first one.
            assertTrue(pixel(30, 30) != bg, "it does not grow from the first piece")
            assertEquals(bg, pixel(200, 300), "with the repeated key the transition falls out of place")
        }
        mainClock.advanceTimeBy(MotionDurations.LONG + 300L)
        assertEquals(content.toArgb(), pixel(200, 300), "when finished, the screen was not complete")
    }

    @Test
    fun theSectionPiecesArriveInOrder() = runComposeUiTest {
        mainClock.autoAdvance = false
        setContent {
            KeelTheme {
                val arrival = rememberArrival()
                Column(Modifier.padding(40.dp)) {
                    Box(Modifier.size(50.dp).arrive(arrival, 0).testTag("first"))
                    Box(Modifier.size(50.dp).arrive(arrival, 4).testTag("last"))
                }
            }
        }
        fun top(tag: String) = onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top
        mainClock.advanceTimeBy(16)
        mainClock.advanceTimeBy(120)
        val firstMid = top("first")
        val lastMid = top("last")
        mainClock.advanceTimeBy(MotionDurations.ARRIVAL + 100L)
        val firstLift = firstMid - top("first")
        val lastLift = lastMid - top("last")
        assertTrue(lastLift > firstLift + 1f, "the last one must come after the first ($firstLift, $lastLift)")
    }

    /** With the data already saved (no skeleton), what is inside arrives complete with its section: nothing moves. */
    @Test
    fun withSavedDataItArrivesAllAtOnce() = runComposeUiTest {
        mainClock.autoAdvance = false
        setContent {
            KeelTheme {
                val arrival = rememberArrivalAfterSkeleton()
                Column(Modifier.padding(40.dp)) { Box(Modifier.size(50.dp).arrive(arrival, 4).testTag("card")) }
            }
        }
        fun top() = onNodeWithTag("card", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top
        mainClock.advanceTimeBy(16)
        val first = top()
        mainClock.advanceTimeBy(MotionDurations.ARRIVAL + 100L)
        assertEquals(first, top(), "without a skeleton it must not animate inside")
    }

    /** When replacing its skeleton, its pieces fill it in order, right away (without waiting for anything). */
    @Test
    fun whenReplacingTheSkeletonItArrivesInOrder() = runComposeUiTest {
        mainClock.autoAdvance = false
        var loading by mutableStateOf(true)
        setContent {
            KeelTheme {
                if (loading) {
                    dev.keel.foundation.designsystem.component.KeelSkeleton(Modifier.size(100.dp))
                } else {
                    val arrival = rememberArrivalAfterSkeleton()
                    Column(Modifier.padding(40.dp)) {
                        Box(Modifier.size(50.dp).arrive(arrival, 0).testTag("title"))
                        Box(Modifier.size(50.dp).arrive(arrival, 4).testTag("card"))
                    }
                }
            }
        }
        mainClock.advanceTimeBy(100)
        loading = false
        fun top(tag: String) = onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top
        mainClock.advanceTimeBy(16)
        val title = top("title")
        val card = top("card")
        mainClock.advanceTimeBy(120)
        val titleLift = title - top("title")
        val cardLift = card - top("card")
        assertTrue(titleLift > 1f, "when the data arrived, the title did not start right away")
        assertTrue(titleLift > cardLift + 1f, "the card must come after the title ($titleLift, $cardLift)")
        mainClock.advanceTimeBy(MotionDurations.ARRIVAL + 100L)
        assertTrue(card - top("card") > 5f, "the card never arrived")
    }
}
