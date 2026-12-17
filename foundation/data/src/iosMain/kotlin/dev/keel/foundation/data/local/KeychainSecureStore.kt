package dev.keel.foundation.data.local

import com.russhwolf.settings.ExperimentalSettingsImplementation
import com.russhwolf.settings.KeychainSettings

/**
 * Stores each value in the iOS Keychain (encrypted by the system, outside the app sandbox).
 *
 * The Keychain can refuse (-34018 if the app was built without signing or entitlements; -25308 if the phone has not been
 * unlocked since it booted). That does not crash the app: reading returns `null` (as if there were no session) and writing or deleting does nothing.
 */
@OptIn(ExperimentalSettingsImplementation::class)
class KeychainSecureStore(service: String = "dev.keel.secure") : SecureStore {
    private val keychain = KeychainSettings(service)
    override fun read(key: String): String? = runCatching { keychain.getStringOrNull(key) }.getOrNull()
    override fun write(key: String, value: String) { runCatching { keychain.putString(key, value) } }
    override fun remove(key: String) { runCatching { keychain.remove(key) } }
}
