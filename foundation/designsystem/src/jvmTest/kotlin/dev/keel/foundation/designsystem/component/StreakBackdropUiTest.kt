package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.keel.foundation.common.MotionPreference
import dev.keel.foundation.designsystem.theme.KeelTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/**
 * The streak background (KeelStreakBackdrop): when lit, the glow comes from whatever is marked with `streakOrigin()`; when the
 * flame leaves the screen, there is nowhere for it to come from and the background goes back to normal.
 */
@OptIn(ExperimentalTestApi::class)
class StreakBackdropUiTest {
    /** The background color where the flame is (60 dp from the corner). */
    private fun ComposeUiTest.atFlame(): Int {
        val image = onNodeWithTag("background").captureToImage().toAwtImage()
        val at = (60 * image.width / 300f).toInt()
        return image.getRGB(at, at)
    }

    @Test
    fun whenLitTheGlowComesFromTheFlameAndLeavesWithIt() = runComposeUiTest {
        var lit by mutableStateOf(false)
        var flame by mutableStateOf(true)
        setContent {
            KeelTheme(motion = MotionPreference.Off) {
                KeelStreakBackdrop(lit = lit, modifier = Modifier.size(300.dp).testTag("background")) {
                    if (flame) Box(Modifier.padding(50.dp).size(20.dp).streakOrigin())
                }
            }
        }
        waitForIdle()
        val plain = atFlame()
        lit = true
        waitForIdle()
        assertNotEquals(plain, atFlame(), "when lit the glow is not visible on the flame")
        flame = false
        waitForIdle()
        assertEquals(plain, atFlame(), "with the flame off screen the glow remains")
    }
}
