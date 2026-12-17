package dev.keel.foundation.designsystem.component

import androidx.compose.material3.Icon
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.theme.KeelTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** The line icons of [KeelIcons]: they are painted in their 24 box (the ▾ of a title that opens a sheet). */
@OptIn(ExperimentalTestApi::class)
class KeelIconsUiTest {
    @Test
    fun theDownChevronIsPaintedInItsBox() = runComposeUiTest {
        setContent { KeelTheme { Icon(KeelIcons.ChevronDown, contentDescription = null, modifier = Modifier.testTag("icon")) } }
        onNodeWithTag("icon").assertIsDisplayed().assertHeightIsEqualTo(24.dp)
        assertEquals(24f, KeelIcons.ChevronDown.viewportWidth)
    }
}
