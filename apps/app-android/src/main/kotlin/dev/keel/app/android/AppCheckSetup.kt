package dev.keel.app.android

import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import dev.keel.foundation.network.AppCheckTokens
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * App Check on Android (monitoring mode): registers this variant's provider ([appCheckProviderFactory]: Play
 * Integrity in release, the test one in debug) and gives the network a way to ask for the token. Without Firebase (without the configuration
 * in local.properties) it does nothing.
 */
internal fun installAppCheck(app: android.app.Application) {
    if (FirebaseApp.getApps(app).isEmpty()) return
    val appCheck = FirebaseAppCheck.getInstance()
    appCheck.installAppCheckProviderFactory(appCheckProviderFactory())
    appCheck.setTokenAutoRefreshEnabled(true)
    AppCheckTokens.install {
        suspendCancellableCoroutine { cont ->
            appCheck.getAppCheckToken(false)
                .addOnSuccessListener { cont.resume(it.token) }
                .addOnFailureListener { cont.resume(null) }
        }
    }
}
