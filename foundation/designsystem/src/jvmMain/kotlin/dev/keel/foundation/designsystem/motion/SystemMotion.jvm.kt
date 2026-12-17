package dev.keel.foundation.designsystem.motion

import androidx.compose.runtime.Composable

/** Desktop: there is no system setting to read; whatever the person chooses rules. */
@Composable
internal actual fun rememberSystemMotion(): SystemMotion = SystemMotion()
