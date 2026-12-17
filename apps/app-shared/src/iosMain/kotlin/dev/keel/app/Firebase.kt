package dev.keel.app

import dev.keel.foundation.analytics.IosFirebase

/**
 * Called by iOSApp.swift on startup, only if there is a GoogleService-Info.plist and it already configured Firebase: from here
 * analytics events and errors go to Firebase Analytics and Crashlytics (the Swift SDK).
 */
@Suppress("unused") // Used from Swift
fun installFirebase(
    logEvent: (String, Map<String, String>) -> Unit,
    log: (String) -> Unit,
    recordError: (String, String, List<String>) -> Unit,
    setKey: (String, String) -> Unit,
) {
    // The first Kotlin that iOS runs: the name, the id and the colors are this app's (AppIdentity).
    installThisApp()
    IosFirebase.install(IosFirebase(logEvent, log, recordError, setKey))
}
