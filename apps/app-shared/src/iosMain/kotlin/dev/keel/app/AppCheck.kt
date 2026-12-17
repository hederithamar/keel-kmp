package dev.keel.app

import dev.keel.foundation.network.AppCheckTokens
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Called by iOSApp.swift on startup, after configuring Firebase with its App Check provider (App Attest on the
 * iPhone, the test one on the simulator): [getToken] asks the Swift SDK for the token and calls back with it (or null if
 * there was none). From here the network puts it in requests to Firestore and login (AppCheckTokens).
 */
@Suppress("unused") // Used from Swift
fun installAppCheck(getToken: (callback: (String?) -> Unit) -> Unit) = AppCheckTokens.install {
    suspendCancellableCoroutine { cont -> getToken { token -> if (cont.isActive) cont.resume(token) } }
}
