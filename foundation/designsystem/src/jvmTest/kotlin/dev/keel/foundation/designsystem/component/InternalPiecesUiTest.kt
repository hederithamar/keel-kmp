package dev.keel.foundation.designsystem.component

import dev.keel.foundation.common.Texts
import dev.keel.foundation.model.SectionLock

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.model.NoticeModel
import dev.keel.foundation.designsystem.model.PromoBannerModel
import dev.keel.foundation.designsystem.model.ShortcutCardModel
import dev.keel.foundation.designsystem.model.ShortcutRecentModel
import dev.keel.foundation.designsystem.model.TileModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Shared pieces whose internal parts receive the `modifier` of whoever uses them (Compose rules in detekt): that
 * they keep measuring and responding the same. Covers KeelBrandSheet, KeelDirectory (the grid), KeelFeed (the banner),
 * KeelFloatingBars (the floating notice), KeelLiveCard (the "Live" pill), KeelSkeleton (the rows), KeelUnavailable
 * (the "unavailable" sheet).
 */
@OptIn(ExperimentalTestApi::class)
class InternalPiecesUiTest {
    @Test
    fun theSearchEntryOnlyInvitesAndOpensItsSection() = runComposeUiTest {
        var opened = 0
        setContent {
            KeelTheme {
                KeelSearchPrompt(
                    dev.keel.foundation.designsystem.model.SearchPromptModel("Catalog", "What are you looking for?", "A product or its number", action = "screen/catalog"),
                    onClick = { opened++ },
                )
            }
        }
        // On the home screen the field is not typed into here; tapping anywhere opens the section.
        onNodeWithText("CATALOG").assertIsDisplayed()
        onNodeWithText("A product or its number").performClick()
        assertEquals(1, opened)
    }

    @Test
    fun labeledSegmentsSayWhatWasPickedAtEachStep() = runComposeUiTest {
        var picked = -1
        setContent {
            KeelTheme {
                KeelSegmented(listOf("Acme", "3", "—"), selected = 2, onSelect = { picked = it }, eyebrows = listOf("BRAND", "MODEL", "SIZE"), tag = "step")
            }
        }
        // A tap on "MODEL 3" goes back to that step.
        onNodeWithText("MODEL").assertIsDisplayed()
        onNodeWithText("Acme").assertIsDisplayed()
        onNodeWithTag("step.1").performClick()
        assertEquals(1, picked)
    }

    @Test
    fun theBrandSheetDrawsItsHeroAndItsSheet() = runComposeUiTest {
        setContent {
            KeelTheme {
                Box(Modifier.width(360.dp).height(640.dp)) {
                    KeelBrandSheet(hero = { Text("The hero") }, modifier = Modifier.testTag("sheet")) { Text("The sheet") }
                }
            }
        }
        onNodeWithTag("sheet").assertIsDisplayed()
        onNodeWithText("The hero").assertIsDisplayed()
        onNodeWithText("The sheet").assertIsDisplayed()
    }

    @Test
    fun theGridSplitsTheWidthBetweenItsTilesAndReportsWhichWasTapped() = runComposeUiTest {
        var tapped = ""
        setContent {
            KeelTheme {
                Box(Modifier.width(360.dp)) {
                    KeelTileGrid(listOf(TileModel(title = "Orders", action = "screen/orders"), TileModel(title = "Notices", action = "notices")), onAction = { tapped = it })
                }
            }
        }
        // Two columns of the same width, side by side.
        val first = onNodeWithText("Orders").getUnclippedBoundsInRoot()
        val second = onNodeWithText("Notices").getUnclippedBoundsInRoot()
        assertEquals(first.top, second.top)
        assertTrue(second.left > first.left + 150.dp, "the tiles do not split the width")
        onNodeWithText("Notices").performClick()
        assertEquals("notices", tapped)
    }

    @Test
    fun theBannerMeasuresWhatItSaysAndRespondsToTaps() = runComposeUiTest {
        var taps = 0
        setContent {
            KeelTheme { KeelPromoBanner(PromoBannerModel(id = "b", title = "Camp"), onClick = { taps++ }, modifier = Modifier.testTag("banner")) }
        }
        onNodeWithTag("banner").assertWidthIsEqualTo(280.dp)
        onNodeWithText("Camp").performClick()
        assertEquals(1, taps)
    }

    @Test
    fun theFloatingNoticeRespondsToTaps() = runComposeUiTest {
        var taps = 0
        setContent {
            KeelTheme { Box(Modifier.width(360.dp)) { KeelNoticePill(NoticeModel(title = "There is a new notice"), onClick = { taps++ }) } }
        }
        onNodeWithText("There is a new notice").assertIsDisplayed().performClick()
        assertEquals(1, taps)
    }

    @Test
    fun theStreamCarouselShowsEachBroadcastAndOpensIt() = runComposeUiTest {
        val opened = mutableListOf<String>()
        setContent {
            KeelTheme {
                Box(Modifier.width(360.dp)) {
                    KeelStreamCarousel(
                        listOf(
                            dev.keel.foundation.designsystem.model.StreamRowModel("Season opener", meta = "Nov 28", duration = "1 h 42 min", action = "screen/one"),
                            dev.keel.foundation.designsystem.model.StreamRowModel("Without a link"),
                        ),
                        onAction = { opened += it },
                    )
                }
            }
        }
        onNodeWithText("1 h 42 min").assertIsDisplayed()
        onNodeWithText("Season opener").assertIsDisplayed().performClick()
        onNodeWithText("Without a link").performClick()
        assertEquals(listOf("screen/one"), opened)
    }

    @Test
    fun thePillSaysLiveOrWhatItIsAskedTo() = runComposeUiTest {
        setContent {
            KeelTheme {
                Column {
                    KeelLivePill()
                    KeelLivePill(label = "Recorded")
                }
            }
        }
        onNodeWithText("LIVE").assertIsDisplayed()
        onNodeWithText("RECORDED").assertIsDisplayed()
    }

    @Test
    fun theSkeletonRowsTakeTheirPlace() = runComposeUiTest {
        setContent {
            KeelTheme {
                Column(Modifier.width(360.dp)) {
                    KeelSkeleton(Modifier.width(120.dp).height(20.dp).testTag("block"))
                    KeelChipRowSkeleton(Modifier.testTag("chips"))
                    KeelStoreCarouselSkeleton(Modifier.testTag("stores"))
                    KeelBannerCarouselSkeleton(Modifier.testTag("banners"))
                }
            }
        }
        onNodeWithTag("block").assertWidthIsEqualTo(120.dp)
        // One below the other, each with a height.
        val tops = listOf("chips", "stores", "banners").map { onNodeWithTag(it).getUnclippedBoundsInRoot() }
        tops.forEach { assertTrue(it.bottom > it.top, "a skeleton row has no size") }
        assertTrue(tops[0].bottom <= tops[1].top && tops[1].bottom <= tops[2].top, "the skeleton rows overlap")
    }

    @Test
    fun theUnavailableSheetSaysWhyAndClosesWithGotIt() = runComposeUiTest {
        var dismissed = 0
        setContent {
            KeelTheme {
                KeelUnavailableSheet(SectionLock("screen/catalog", "The catalog", "We are back on Monday."), onDismiss = { dismissed++ })
            }
        }
        onNodeWithText(Texts.Design.unavailableTitle("The catalog")).assertIsDisplayed()
        onNodeWithText("We are back on Monday.").assertIsDisplayed()
        onNodeWithText(Texts.Design.gotIt).performClick()
        waitForIdle()
        assertTrue(dismissed >= 1, "\"Got it\" did not close the sheet")
    }

    /** The step bar: one you have not seen does not respond; one already seen does. */
    @Test
    fun theStepBarOnlyLeadsToWhatWasAlreadySeen() = runComposeUiTest {
        val picked = mutableListOf<Int>()
        setContent {
            KeelTheme {
                Box(Modifier.width(360.dp)) {
                    KeelStepProgress(total = 4, current = 1, style = StepProgressStyle.Bar, onSelect = { picked += it }, canSelect = { it <= 1 })
                }
            }
        }
        onNodeWithTag("step.bar.3").performClick()
        onNodeWithTag("step.bar.1").performClick()
        onNodeWithTag("step.bar.0").performClick()
        assertEquals(listOf(0), picked, "it should only lead to an already seen step (and not the one you are on)")
    }
}
