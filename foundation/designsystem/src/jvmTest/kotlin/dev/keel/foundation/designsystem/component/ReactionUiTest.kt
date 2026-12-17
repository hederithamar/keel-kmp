package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.color
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * "Love" and "Your streak": the stamp changes when tapped and says how many people (from 5), and the streak shows the
 * week. With KEEL_SNAPSHOTS=<folder> it saves how they look.
 */
@OptIn(ExperimentalTestApi::class)
class ReactionUiTest {
    @Test
    fun theStampIsMarkedAndSaysHowMany() = runComposeUiTest {
        var liked by mutableStateOf(false)
        var count by mutableStateOf(132)
        setContent {
            KeelTheme {
                Box(Modifier.width(390.dp).background(KeelTheme.colors.background.color).padding(16.dp).testTag("screen")) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        KeelContentEnd("End of the article", liked, count, onToggle = { liked = !liked; count += if (liked) 1 else -1 })
                        KeelStreakPath(
                            streak = 4, best = 12, celebrate = false,
                            week = listOf(StreakDay.Done, StreakDay.Done, StreakDay.Done, StreakDay.Today, StreakDay.Future, StreakDay.Future, StreakDay.Future),
                        )
                    }
                }
            }
        }
        val out = System.getenv("KEEL_SNAPSHOTS")
        fun save(name: String) {
            if (out != null) javax.imageio.ImageIO.write(onNodeWithTag("screen").captureToImage().toAwtImage(), "png", java.io.File(out, "love-$name.png"))
        }
        onNodeWithText(Texts.Design.Reaction.love).assertIsDisplayed()
        onNodeWithText(Texts.Design.Reaction.lovedBy(132)).assertIsDisplayed()
        onNodeWithTag("reaction.love").assertIsOff()
        onNodeWithText(Texts.Design.Streak.days(4)).assertIsDisplayed()
        save("untouched")
        onNodeWithTag("reaction.love").performClick()
        mainClock.advanceTimeBy(1_000)
        onNodeWithTag("reaction.love").assertIsOn()
        onNodeWithText(Texts.Design.Reaction.loved).assertIsDisplayed()
        onNodeWithText(Texts.Design.Reaction.youAndOthers(132)).assertIsDisplayed()
        save("touched")
    }

    @Test
    fun withFewPeopleTheNumberIsNotShown() = runComposeUiTest {
        setContent { KeelTheme { KeelContentEnd(null, liked = false, count = 3, onToggle = {}) } }
        onNodeWithText(Texts.Design.Reaction.tapIfLiked).assertIsDisplayed()
    }

    @Test
    fun theCallerSaysTheRecordNotTheComponent() = runComposeUiTest {
        val week = listOf(StreakDay.Done, StreakDay.Done, StreakDay.Done, StreakDay.Today, StreakDay.Future, StreakDay.Future, StreakDay.Future)
        var record by mutableStateOf(false)
        setContent { KeelTheme { KeelStreakPath(streak = 12, best = 12, week = week, celebrate = true, record = record) } }
        mainClock.advanceTimeBy(3_000)
        onNodeWithText(Texts.Design.Streak.newRecord).assertDoesNotExist()
        record = true
        mainClock.advanceTimeBy(3_000)
        onNodeWithText(Texts.Design.Streak.newRecord).assertIsDisplayed()
        assertEquals(4, week.doneCount())
    }
}
