package dev.keel.app

import dev.keel.foundation.data.local.KeychainSecureStore

/** Graph with this platform's secure storage. */
@OptIn(kotlin.experimental.ExperimentalNativeApi::class)
fun createAppGraph(): AppGraph = createAppGraph(secureStore = KeychainSecureStore(), debug = Platform.isDebugBinary)
