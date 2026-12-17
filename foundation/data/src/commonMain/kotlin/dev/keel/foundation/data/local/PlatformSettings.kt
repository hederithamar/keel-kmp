package dev.keel.foundation.data.local

import com.russhwolf.settings.Settings

/**
 * Where the app stores its non-sensitive data (Hosting content, progress, preferences). On Android and iOS, the
 * platform's own store; on desktop, a file of its own: Java Preferences does not accept values over 8 KB and the
 * Hosting content (home, directory, screens) is larger.
 */
internal expect fun platformSettings(): Settings
