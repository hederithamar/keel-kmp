package dev.keel.app

import dev.keel.foundation.data.local.AndroidSecureStore

/** Graph with this platform's secure storage. */
fun createAppGraph(context: android.content.Context): AppGraph = createAppGraph(
    secureStore = AndroidSecureStore(context),
    // Test version: the app is debuggable (same as MainActivity checks for DebugLogin).
    debug = context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0,
)
