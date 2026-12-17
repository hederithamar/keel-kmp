package dev.keel.app

import dev.keel.foundation.data.local.DesktopSecureStore

/** Graph with this platform's secure storage. */
fun createAppGraph(): AppGraph = createAppGraph(secureStore = DesktopSecureStore(), debug = System.getenv("KEEL_DEBUG") == "1")
