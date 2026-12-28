package dev.keel.apps.shell

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import dev.keel.foundation.common.MotionPreference
import dev.keel.foundation.designsystem.theme.AppBackdrop
import dev.keel.foundation.designsystem.theme.AppLook
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.LocalAppBackdrop
import dev.keel.foundation.designsystem.token.ColorValue
import dev.keel.foundation.designsystem.token.KeelColors
import dev.keel.foundation.designsystem.token.KeelThemeSpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame

@OptIn(ExperimentalTestApi::class)
class AppLooksTest {
    private class Look : AppLook {
        override val theme = colored(0xFF00FF00)
        override val backdrop = AppBackdrop { _, _, _ -> }
    }

    @Test
    fun withoutALookTheAppIsTheBases() = assertNull(onlyLook(emptySet()))

    @Test
    fun theOneContributedIsUsed() {
        val own = Look()
        assertSame(own, onlyLook(setOf(own)))
    }

    /** Which one won would depend on the order of the set: better to know when opening the app. */
    @Test
    fun twoLooksAreAMistake() {
        assertFailsWith<IllegalStateException> { onlyLook(setOf(Look(), Look())) }
    }

    @Test
    fun theLookReachesTheScreensAndAThemeFromTheServerWins() = runComposeUiTest {
        val own = Look()
        var fromServer by mutableStateOf<KeelThemeSpec?>(null)
        var seen: Pair<ColorValue, AppBackdrop?>? = null
        setContent {
            AppLookTheme(setOf(own), fromServer, dark = false, motion = MotionPreference.Off) {
                seen = KeelTheme.colors.actionPrimary to LocalAppBackdrop.current
            }
        }
        waitForIdle()
        assertEquals(ColorValue(0xFF00FF00) to own.backdrop, seen)

        fromServer = colored(0xFF0000FF)
        waitForIdle()
        assertEquals(ColorValue(0xFF0000FF) to own.backdrop, seen)
    }

    private companion object {
        fun colored(argb: Long) = KeelThemeSpec(light = KeelColors.Light.copy(actionPrimary = ColorValue(argb)))
    }
}
