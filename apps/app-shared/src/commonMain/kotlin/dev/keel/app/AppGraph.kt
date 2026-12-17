package dev.keel.app

import dev.keel.apps.shell.ShellGraph
import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.data.local.SecureStore
import dev.keel.foundation.data.local.forThisStart
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.createGraphFactory

/** This app's graph: Metro gathers only what this app has as a dependency. */
@DependencyGraph(AppScope::class)
interface AppGraph : ShellGraph {

    /** For [DebugLogin] (debug versions only): sign in or out on opening the app, without the login. */
    val authRepository: dev.keel.foundation.domain.AuthRepository

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(@Provides config: AppConfig, @Provides secureStore: SecureStore): AppGraph
    }
}

/**
 * Each platform passes its [SecureStore] (Keystore, Keychain or preferences) and says whether it is a test version
 * ([debug]); see the `createAppGraph` of androidMain, iosMain and jvmMain. In a test one, the backend can be the demo
 * one even if the version carries keys (Profile › Debug, [forThisStart]).
 */
fun createAppGraph(secureStore: SecureStore, config: AppConfig = AppConfig(), debug: Boolean = false): AppGraph {
    installThisApp()
    return createGraphFactory<AppGraph.Factory>().create(config.forThisStart(secureStore, debug), secureStore)
}
