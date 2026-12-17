package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.color
import kotlin.test.Test

/**
 * Screen skeletons are drawn and a screen reader hears them as "Loading" (once, not every block).
 * With KEEL_SNAPSHOTS=<folder> it saves how they look (to check them by eye).
 */
@OptIn(ExperimentalTestApi::class)
class SkeletonUiTest {
    private val shapes = listOf<Pair<String, @androidx.compose.runtime.Composable () -> Unit>>(
        "document" to { KeelDocumentSkeleton() },
        "list" to { KeelListSkeleton(count = 5, header = true, padded = true) },
        "cover" to { KeelCoverListSkeleton(count = 4) },
        "cards" to { KeelCardsSkeleton(count = 3, padded = true) },
        "video" to { KeelVideoSkeleton() },
    )

    @Test
    fun eachSkeletonIsDrawnAndSaysLoading() = runComposeUiTest {
        var current by androidx.compose.runtime.mutableStateOf(0)
        setContent {
            KeelTheme {
                Box(Modifier.width(390.dp).background(KeelTheme.colors.background.color).testTag("screen")) {
                    Column { shapes[current].second() }
                }
            }
        }
        val out = System.getenv("KEEL_SNAPSHOTS")
        shapes.indices.forEach { i ->
            current = i
            waitForIdle()
            onNodeWithContentDescription(Texts.Design.loading).assertIsDisplayed()
            if (out != null) {
                val image = onNodeWithTag("screen").captureToImage().toAwtImage()
                javax.imageio.ImageIO.write(image, "png", java.io.File(out, "skeleton-${shapes[i].first}.png"))
            }
        }
    }
}
