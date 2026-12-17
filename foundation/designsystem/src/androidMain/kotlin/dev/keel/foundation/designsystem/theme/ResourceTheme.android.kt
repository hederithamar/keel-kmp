package dev.keel.foundation.designsystem.theme

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration

/** On Android the system theme is the configuration's night mode: a copy is published with the app's. */
@Composable
internal actual fun ResourceTheme(dark: Boolean, content: @Composable () -> Unit) {
    val system = LocalConfiguration.current
    val themed = remember(system, dark) {
        Configuration(system).apply {
            val night = if (dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or night
        }
    }
    CompositionLocalProvider(LocalConfiguration provides themed, content = content)
}
