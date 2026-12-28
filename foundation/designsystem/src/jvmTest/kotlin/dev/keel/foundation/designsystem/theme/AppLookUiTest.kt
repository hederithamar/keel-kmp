package dev.keel.foundation.designsystem.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.component.KeelBackdrop
import dev.keel.foundation.designsystem.token.ColorValue
import dev.keel.foundation.designsystem.token.KeelColors
import dev.keel.foundation.designsystem.token.KeelThemeSpec
import kotlin.test.Test
import kotlin.test.assertEquals

/** What a project says in its [AppLook] reaches the screens, and what it does not say stays as the base has it. */
@OptIn(ExperimentalTestApi::class)
class AppLookUiTest {

    @Test
    fun eachTypefaceGoesWhereItsNameSays() = runComposeUiTest {
        val type = keelType(titles = FontFamily.Serif, text = FontFamily.SansSerif, reading = FontFamily.Cursive)
        var seen: List<FontFamily?> = emptyList()
        setContent {
            KeelTheme(type = type) {
                seen = listOf(
                    KeelTheme.typography.headlineMedium.fontFamily,
                    KeelTheme.text.sectionTitle.fontFamily,
                    KeelTheme.typography.bodyLarge.fontFamily,
                    KeelTheme.text.eyebrow.fontFamily,
                    KeelTheme.text.quote.fontFamily,
                )
            }
        }
        waitForIdle()
        assertEquals(listOf<FontFamily?>(FontFamily.Serif, FontFamily.Serif, FontFamily.SansSerif, FontFamily.SansSerif, FontFamily.Cursive), seen)
    }

    /** "Retry" at startup and the screens that are always dark: they darken the app's own look, not the base's. */
    @Test
    fun theDarkScreensKeepTheLookOfTheApp() = runComposeUiTest {
        val own = ColorValue(0xFF00FF00)
        val type = keelType(titles = FontFamily.Serif, text = FontFamily.Serif, reading = FontFamily.Serif)
        var action: ColorValue? = null
        var family: FontFamily? = null
        setContent {
            KeelTheme(spec = KeelThemeSpec(dark = KeelColors.Dark.copy(actionPrimary = own)), type = type) {
                KeelDarkTheme {
                    action = KeelTheme.colors.actionPrimary
                    family = KeelTheme.typography.labelLarge.fontFamily
                }
            }
        }
        waitForIdle()
        assertEquals(own, action)
        assertEquals<FontFamily?>(FontFamily.Serif, family)
    }

    @Test
    fun theDrawingOfTheProjectTakesThePlaceOfTheDots() = runComposeUiTest {
        val own = object : AppBackdrop {
            @Composable
            override fun BoxScope.Draw(progress: Float, heroHeight: Dp, modifier: Modifier) = Text("own $progress $heroHeight", modifier)
        }
        setContent {
            KeelTheme {
                CompositionLocalProvider(LocalAppBackdrop provides own) { Box { KeelBackdrop(1f, 300.dp) } }
            }
        }
        onNodeWithText("own 1.0 300.0.dp").assertIsDisplayed()
    }
}
