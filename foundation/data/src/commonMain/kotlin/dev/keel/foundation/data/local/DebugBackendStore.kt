package dev.keel.foundation.data.local

import com.russhwolf.settings.Settings
import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.data.cache.CachedResource
import dev.keel.foundation.data.repository.PERSON_KEYS
import dev.keel.foundation.domain.DebugBackend
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

private const val CHOICE = "debug.backend"
private const val LAST = "debug.backend.last"
private const val DEMO = "demo"
private const val SERVER = "server"

/**
 * The configuration the app starts with. In a test build ([debug], decided by each platform: the debuggable flag on
 * Android, the debug binary on iOS, `KEEL_DEBUG` on desktop) where the demo backend was chosen, it is the same but with
 * no keys: the app runs as if freshly cloned, with no server. In a store build [debug] is false and what was saved is
 * not even read.
 */
fun AppConfig.forThisStart(secureStore: SecureStore, debug: Boolean): AppConfig =
    if (debug && firebaseApiKey != null && secureStore.read(CHOICE) == DEMO) {
        copy(firebaseApiKey = null, firebaseProjectId = null, layoutsBaseUrl = null, googleWebClientId = null, appleSignIn = false, useFakeBackend = true)
    } else {
        this
    }

/**
 * If the app starts against a different backend than last time, the previous session is useless here (its tokens belong
 * to the other one): the session, the profile and what was read from the server are forgotten, and the app opens on the
 * sign-in screen.
 */
internal fun forgetSessionIfBackendChanged(secureStore: SecureStore, settings: Settings, demo: Boolean) {
    val now = if (demo) DEMO else SERVER
    val last = secureStore.read(LAST)
    if (last != null && last != now) {
        SessionLocalDataSource(secureStore, legacy = settings).clear()
        ProfileLocalDataSource(secureStore).clear()
        CachedResource.forgetAll(settings)
        PERSON_KEYS.forEach(settings::remove)
    }
    if (last != now) secureStore.write(LAST, now)
}

/** [DebugBackend] on top of the [SecureStore]: it is the only thing the app has at hand before building its graph. */
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class StoredDebugBackend(private val secureStore: SecureStore, private val config: AppConfig) : DebugBackend {
    // What the build ships with, not what runs now: with the demo backend chosen, `config` already has no keys.
    override val hasServer: Boolean = AppConfig().firebaseApiKey != null || config.firebaseApiKey != null
    override val demoNow: Boolean get() = config.useFakeBackend
    override val demoNext: Boolean get() = !hasServer || secureStore.read(CHOICE) == DEMO

    override fun useDemo(on: Boolean) {
        if (on) secureStore.write(CHOICE, DEMO) else secureStore.remove(CHOICE)
    }
}
