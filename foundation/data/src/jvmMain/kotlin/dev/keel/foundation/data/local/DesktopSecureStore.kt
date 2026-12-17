package dev.keel.foundation.data.local

import dev.keel.foundation.common.DesktopData
import java.util.prefs.Preferences

/**
 * Desktop: the operating system's user preferences, **unencrypted** (only the user account protects them).
 * For production on desktop, switch to the system keychain (Keychain on macOS, Credential Manager on Windows).
 */
class DesktopSecureStore(node: String = DesktopData.secureNode) : SecureStore {
    private val prefs = Preferences.userRoot().node(node)
    override fun read(key: String): String? = prefs.get(key, null)
    override fun write(key: String, value: String) { prefs.put(key, value); prefs.flush() }
    override fun remove(key: String) { prefs.remove(key); prefs.flush() }
}
