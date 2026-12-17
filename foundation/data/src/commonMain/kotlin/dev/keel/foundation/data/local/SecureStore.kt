package dev.keel.foundation.data.local

/**
 * Encrypted storage for secrets (the session with its tokens). Each platform brings its own:
 * - Android: [AndroidSecureStore], encrypted with an AES key from the Android Keystore.
 * - iOS: `KeychainSecureStore`, in the Keychain.
 * - Desktop: `DesktopSecureStore`, in the system user preferences, **unencrypted**.
 *
 * The app creates it at its entry point and passes it to the graph (`createAppGraph(secureStore = ...)`).
 */
interface SecureStore {
    fun read(key: String): String?
    fun write(key: String, value: String)
    fun remove(key: String)
}

/** In memory, for tests and previews. */
class InMemorySecureStore : SecureStore {
    private val values = mutableMapOf<String, String>()
    override fun read(key: String): String? = values[key]
    override fun write(key: String, value: String) { values[key] = value }
    override fun remove(key: String) { values.remove(key) }
}
