package dev.keel.foundation.designsystem.motion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.component.KeelDocumentSkeleton
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.color
import kotlin.test.Test

/**
 * The transition from the card with a screen that is still loading: the card grows into the screen with its
 * skeleton (whole, in miniature) and in the end the screen remains. With KEEL_SNAPSHOTS=<folder> it saves the frames at 0, 60,
 * 120, 200, 300 and 450 ms, to check it by eye: the screen must not start with the top bar and a piece of the
 * skeleton.
 */
@OptIn(ExperimentalTestApi::class)
class SharedTransitionFramesTest {
    @Test
    fun theCardGrowsIntoTheScreenWithItsSkeleton() = runComposeUiTest {
        mainClock.autoAdvance = false
        var open by mutableStateOf(false)
        setContent {
            KeelTheme {
                Box(Modifier.size(390.dp, 760.dp).background(KeelTheme.colors.background.color).testTag("root")) {
                    KeelSharedTransitions {
                        AnimatedContent(open, transitionSpec = { fadeIn(tween(450)) togetherWith fadeOut(tween(450)) }, label = "nav") { isOpen ->
                            ProvideNavScene(this) {
                                if (!isOpen) {
                                    Column(Modifier.padding(16.dp)) {
                                        Spacer(Modifier.height(260.dp))
                                        Box(
                                            Modifier.fillMaxWidth().height(140.dp).keelSharedBounds("card")
                                                .clip(RoundedCornerShape(20.dp)).background(KeelTheme.colors.surface.color).padding(16.dp),
                                        ) { Text("Order 10 · Delivery downtown") }
                                    }
                                } else {
                                    Box(Modifier.fillMaxSize().keelSharedBounds("card").background(KeelTheme.colors.background.color)) {
                                        Column {
                                            Text("‹  Orders", Modifier.padding(16.dp))
                                            KeelDocumentSkeleton()
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        mainClock.advanceTimeBy(100)
        open = true
        val out = System.getenv("KEEL_SNAPSHOTS")
        var at = 0L
        listOf(0L, 60L, 120L, 200L, 300L, 450L).forEach { t ->
            mainClock.advanceTimeBy(t - at)
            at = t
            if (out != null) {
                val image = onNodeWithTag("root").captureToImage().toAwtImage()
                javax.imageio.ImageIO.write(image, "png", java.io.File(out, "transition-${t}ms.png"))
            }
        }
        mainClock.advanceTimeBy(600)
        onNodeWithContentDescription(Texts.Design.loading).assertIsDisplayed()
    }
}
