package dev.keel.foundation.designsystem.catalog

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.foundation.layout.Box
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Each catalog sample, in light and in dark, looks like its saved snapshot (`src/jvmTest/snapshots`): a visual change
 * nobody asked for shows up here before reaching the projects that are born from the base.
 *
 * If the change is on purpose, record again and review the images before saving them in git:
 * `KEEL_SNAPSHOTS_RECORD=1 ./gradlew :foundation:designsystem:jvmTest --tests "*CatalogSnapshotTest*"`.
 * What does not match is left in `build/snapshot-diffs/` to compare by eye.
 *
 * The snapshots are recorded on a Mac, and text is drawn a little differently on another system: there (the CI on
 * Linux) every sample is still drawn, so one that breaks fails, but it is not compared. `tools/verify.sh` on a Mac does.
 */
@OptIn(ExperimentalTestApi::class)
class CatalogSnapshotTest {
    private val snapshots = File("src/jvmTest/snapshots")
    private val different = File("build/snapshot-diffs")
    private val recording = System.getenv("KEEL_SNAPSHOTS_RECORD") == "1"
    private val comparing = System.getProperty("os.name").orEmpty().startsWith("Mac")

    @Test
    fun idsAreUniqueAndFileSafe() {
        assertEquals(KeelCatalog.size, KeelCatalog.map { it.id }.toSet().size, "two samples with the same id")
        KeelCatalog.forEach { assertTrue(Regex("[a-z0-9-]+").matches(it.id), "id «${it.id}»: only lowercase letters, numbers and hyphens") }
    }

    @Test
    fun everySampleLooksLikeItsSnapshot() {
        val problems = mutableListOf<String>()
        for (entry in KeelCatalog) for (dark in listOf(false, true)) {
            val name = "${entry.id}-${if (dark) "dark" else "light"}.png"
            val image = render(entry, dark)
            val file = File(snapshots, name)
            when {
                recording -> { snapshots.mkdirs(); ImageIO.write(image, "png", file) }
                !file.exists() -> problems += "$name: has no saved snapshot (record it with KEEL_SNAPSHOTS_RECORD=1)"
                !comparing -> Unit
                else -> differenceFrom(ImageIO.read(file), image)?.let { why ->
                    different.mkdirs()
                    ImageIO.write(image, "png", File(different, name))
                    problems += "$name: $why"
                }
            }
        }
        if (problems.isNotEmpty()) fail("Snapshots that do not match (${problems.size}):\n" + problems.joinToString("\n"))
    }

    /** The sample already still: the clock is manual so the entrances and the loading shimmer always land the same way. */
    private fun render(entry: CatalogEntry, dark: Boolean): BufferedImage {
        lateinit var image: BufferedImage
        runComposeUiTest {
            mainClock.autoAdvance = false
            setContent { Box(Modifier.testTag("sample")) { KeelPreview(dark = dark) { CatalogSample(entry) } } }
            mainClock.advanceTimeBy(SETTLE_MS)
            image = onNodeWithTag("sample").captureToImage().toAwtImage()
        }
        return image
    }

    /** `null` if they look the same; if not, why not. It tolerates edge smoothing, not a change of shape or color. */
    private fun differenceFrom(expected: BufferedImage, actual: BufferedImage): String? {
        if (expected.width != actual.width || expected.height != actual.height) {
            return "it is ${actual.width}×${actual.height} and the saved one is ${expected.width}×${expected.height}"
        }
        var off = 0
        for (y in 0 until expected.height) for (x in 0 until expected.width) {
            if (channelGap(expected.getRGB(x, y), actual.getRGB(x, y)) > CHANNEL_TOLERANCE) off++
        }
        val share = off.toDouble() / (expected.width * expected.height)
        return if (share > PIXEL_SHARE_TOLERANCE) "${"%.2f".format(share * 100)} % of the image changed" else null
    }

    private fun channelGap(a: Int, b: Int): Int =
        maxOf(abs((a shr 16 and 0xFF) - (b shr 16 and 0xFF)), abs((a shr 8 and 0xFF) - (b shr 8 and 0xFF)), abs((a and 0xFF) - (b and 0xFF)))

    private companion object {
        const val SETTLE_MS = 3_000L
        const val CHANNEL_TOLERANCE = 12
        const val PIXEL_SHARE_TOLERANCE = 0.002
    }
}
