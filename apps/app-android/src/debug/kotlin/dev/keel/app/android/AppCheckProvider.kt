package dev.keel.app.android

import com.google.firebase.appcheck.AppCheckProviderFactory
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * Debug: the test provider. The first time it writes a token to logcat (`DebugAppCheckProvider`) that must be
 * registered in the console (App Check › Apps › Manage debug tokens); without registering it, requests go out
 * without a token (in monitoring mode nothing happens).
 */
internal fun appCheckProviderFactory(): AppCheckProviderFactory = DebugAppCheckProviderFactory.getInstance()
