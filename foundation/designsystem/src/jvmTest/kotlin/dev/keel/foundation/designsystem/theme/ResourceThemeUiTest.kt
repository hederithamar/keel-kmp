package dev.keel.foundation.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import org.jetbrains.compose.resources.ResourceEnvironment
import org.jetbrains.compose.resources.rememberResourceEnvironment
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

@OptIn(ExperimentalTestApi::class)
class ResourceThemeUiTest {
    @Test
    fun imagesFollowTheThemeOfTheAppNotTheOneOfTheDevice() = runComposeUiTest {
        var dark by mutableStateOf(false)
        var seen: Boolean? = null
        val environments = mutableMapOf<Boolean, ResourceEnvironment>()
        setContent {
            KeelTheme(darkTheme = dark) {
                seen = isSystemInDarkTheme()
                environments[dark] = rememberResourceEnvironment()
            }
        }
        waitForIdle()
        assertEquals(false, seen)

        dark = true
        waitForIdle()
        assertEquals(true, seen)
        // The environment the library uses to pick the file (light or dark) changes with the app's theme.
        assertNotEquals(environments.getValue(false), environments.getValue(true))
    }

    @Test
    fun aScreenThatIsAlwaysDarkGetsItsDarkImages() = runComposeUiTest {
        var seen: Boolean? = null
        setContent { KeelTheme(darkTheme = false) { KeelDarkTheme { seen = isSystemInDarkTheme() } } }
        waitForIdle()
        assertEquals(true, seen)
    }
}
