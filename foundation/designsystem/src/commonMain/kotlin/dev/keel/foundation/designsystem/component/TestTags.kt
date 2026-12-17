package dev.keel.foundation.designsystem.component

import androidx.compose.ui.Modifier

/**
 * On Android, makes the `testTag`s inside show up as ids (resource-id) for automated tests. It is needed in whatever opens another
 * window (sheets, dialogs): the app root's does not reach there. On iOS and desktop it does nothing.
 */
expect fun Modifier.testTagsAsIds(): Modifier
