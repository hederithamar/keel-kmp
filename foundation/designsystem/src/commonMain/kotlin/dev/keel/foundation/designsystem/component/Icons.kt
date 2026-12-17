package dev.keel.foundation.designsystem.component

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.ui.graphics.vector.ImageVector
import dev.keel.foundation.designsystem.model.IconToken

/** Translates the icon name (data) into the Compose vector. */
val IconToken.imageVector: ImageVector
    get() = when (this) {
        // On iOS, the iPhone chevron; on Android and desktop, the Material arrow.
        IconToken.Back -> if (backIsChevron) Icons.AutoMirrored.Filled.ArrowBackIos else Icons.AutoMirrored.Filled.ArrowBack
        IconToken.Profile -> Icons.Filled.AccountCircle
        IconToken.ChevronRight -> Icons.AutoMirrored.Filled.KeyboardArrowRight
        IconToken.Logout -> Icons.AutoMirrored.Filled.Logout
        IconToken.Bookmark -> Icons.Filled.BookmarkBorder
        IconToken.BookmarkAdded -> Icons.Filled.Bookmark
    }
