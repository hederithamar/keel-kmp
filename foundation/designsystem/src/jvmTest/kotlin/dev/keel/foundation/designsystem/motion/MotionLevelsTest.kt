package dev.keel.foundation.designsystem.motion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.keel.foundation.common.MotionPreference
import dev.keel.foundation.designsystem.component.KeelShortcutCards
import dev.keel.foundation.designsystem.model.ShortcutCardModel
import dev.keel.foundation.designsystem.model.ShortcutRecentModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.color
import kotlinx.coroutines.launch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The pieces of the motion plan with Reduced and Off animations:
 * reduced, only fades (nothing grows from the card or slides); off, everything instant. And in dark mode:
 * with KEEL_SNAPSHOTS=<folder> it saves the pieces to check them by eye.
 */
@OptIn(ExperimentalTestApi::class)
class MotionLevelsTest {
    private val content = Color(0xFFE53935)

    private fun ComposeUiTest.pixel(x: Int, y: Int): Int = onNodeWithTag("root").captureToImage().toAwtImage().getRGB(x, y)

    /** Opens "detail" from a card at the bottom right, with the [motion] level; returns the top-left pixel halfway through the opening. */
    private fun openFromCard(motion: MotionPreference, check: ComposeUiTest.(bg: Int) -> Unit) = runComposeUiTest {
        var open by mutableStateOf(false)
        mainClock.autoAdvance = false
        setContent {
            KeelTheme(darkTheme = false, motion = motion) {
                val level = KeelTheme.motion
                Box(Modifier.size(390.dp, 760.dp).background(Color.White).testTag("root")) {
                    KeelSharedTransitions {
                        AnimatedContent(open, transitionSpec = { KeelNavTransitions.enter(level) togetherWith KeelNavTransitions.exit(level) }, label = "nav") { isOpen ->
                            if (isOpen) {
                                KeelSharedDestination(this, "detail") { Box(Modifier.fillMaxSize().background(content)) }
                            } else {
                                ProvideNavScene(this) {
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
        check(bg)
    }

    @Test
    fun reducedDoesNotGrowFromTheCardItOnlyFades() = openFromCard(MotionPreference.Reduced) { bg ->
        mainClock.advanceTimeBy(MotionDurations.SHORT / 2L)
        // Halfway through the fade, the corner is already tinted red (it does not wait for a card to grow up to it).
        val corner = pixel(10, 10)
        assertTrue(corner != bg && corner != content.toArgb(), "with Reduced it must fade, not grow")
        mainClock.advanceTimeBy(MotionDurations.SHORT + 100L)
        assertEquals(content.toArgb(), pixel(10, 10))
    }

    @Test
    fun offOpensInstantly() = openFromCard(MotionPreference.Off) { _ ->
        mainClock.advanceTimeBy(32)
        assertEquals(content.toArgb(), pixel(10, 10), "with Off it must open instantly")
    }

    private fun sheet(motion: MotionPreference, check: ComposeUiTest.(close: () -> Unit, closed: () -> Boolean) -> Unit) = runComposeUiTest {
        mainClock.autoAdvance = false
        var closed = false
        var close: () -> Unit = {}
        setContent {
            KeelTheme(darkTheme = false, motion = motion) {
                val rise = rememberSheetRise()
                val scope = rememberCoroutineScope()
                close = { scope.launch { rise.hide(); closed = true } }
                Box(Modifier.size(390.dp, 760.dp)) {
                    Box(Modifier.align(Alignment.BottomCenter).size(390.dp, 300.dp).sheetRise(rise).testTag("sheet"))
                }
            }
        }
        check({ close() }, { closed })
    }

    @Test
    fun withReducedTheSheetDoesNotSlide() = sheet(MotionPreference.Reduced) { close, closed ->
        fun top() = onNodeWithTag("sheet", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top
        mainClock.advanceTimeBy(16)
        val start = top()
        mainClock.advanceTimeBy(MotionDurations.SHORT + 100L)
        assertEquals(start, top(), "with Reduced the sheet only appears, it does not rise")
        close()
        mainClock.advanceTimeBy(MotionDurations.SHORT + 100L)
        assertTrue(closed(), "with Reduced it did not close")
    }

    @Test
    fun withOffTheSheetClosesInstantly() = sheet(MotionPreference.Off) { close, closed ->
        mainClock.advanceTimeBy(16)
        close()
        mainClock.advanceTimeBy(32)
        assertTrue(closed(), "with Off it must close instantly")
    }

    @Test
    fun withOffGoingBackIsInstant() = runComposeUiTest {
        mainClock.autoAdvance = false
        var back by mutableStateOf(false)
        setContent {
            KeelTheme(darkTheme = false, motion = MotionPreference.Off) {
                val level = KeelTheme.motion
                Box(Modifier.size(200.dp).background(Color.White).testTag("root")) {
                    AnimatedContent(back, transitionSpec = { KeelNavTransitions.popEnter(level) togetherWith KeelNavTransitions.popExit(level) }, label = "back") { isBack ->
                        if (isBack) Box(Modifier.fillMaxSize()) else Box(Modifier.fillMaxSize().background(content))
                    }
                }
            }
        }
        mainClock.advanceTimeBy(100)
        back = true
        mainClock.advanceTimeBy(32)
        assertEquals(Color.White.toArgb(), pixel(150, 100), "with Off going back must be instant")
    }

    @Test
    fun inDarkModeTheShortcutsAreReadable() = runComposeUiTest {
        setContent {
            KeelTheme(darkTheme = true) {
                Box(Modifier.width(360.dp).background(KeelTheme.colors.background.color).testTag("root")) {
                    KeelShortcutCards(
                        items = listOf(
                            ShortcutCardModel(title = "Orders", subtitle = "12 this month", icon = "list", action = "screen/orders", recent = ShortcutRecentModel("186", "Delivery downtown", "screen/order-186")),
                            ShortcutCardModel(title = "Catalog", subtitle = "300 products", icon = "book", action = "screen/catalog"),
                        ),
                        onAction = {},
                    )
                }
            }
        }
        waitForIdle()
        val image = onNodeWithTag("root").captureToImage().toAwtImage()
        System.getenv("KEEL_SNAPSHOTS")?.let { javax.imageio.ImageIO.write(image, "png", java.io.File(it, "shortcuts-dark.png")) }
        // The screen background is dark (the card did not end up with fixed light-mode colors around it).
        val corner = image.getRGB(2, image.height - 2)
        val luma = ((corner shr 16) and 0xFF) * 0.3 + ((corner shr 8) and 0xFF) * 0.59 + (corner and 0xFF) * 0.11
        assertTrue(luma < 80, "in dark mode the background came out light ($luma)")
    }

    @Test
    fun inDarkModeTheSheetIsVisible() = runComposeUiTest {
        setContent {
            KeelTheme(darkTheme = true) {
                val rise = rememberSheetRise()
                Box(Modifier.size(360.dp, 640.dp).background(KeelTheme.colors.background.color).testTag("root")) {
                    Box(Modifier.align(Alignment.BottomCenter).size(360.dp, 260.dp).sheetRise(rise).background(KeelTheme.colors.surface.color)) {
                        Text("Your branches", color = KeelTheme.colors.textPrimary.color, modifier = Modifier.padding(24.dp))
                    }
                }
            }
        }
        waitForIdle()
        val image = onNodeWithTag("root").captureToImage().toAwtImage()
        System.getenv("KEEL_SNAPSHOTS")?.let { javax.imageio.ImageIO.write(image, "png", java.io.File(it, "sheet-dark.png")) }
        assertTrue(image.getRGB(180, 600) != image.getRGB(180, 100), "the sheet cannot be told apart from the background in dark mode")
    }
}
