package dev.keel.foundation.auth

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Android: "Continue with Apple" in the browser, through the site's `auth/apple/` page ([AppleRelay]). The page
 * returns to the app's scheme (its id, e.g. `com.mycompany.myapp://auth/apple`), which [AppleSignInReturnActivity] receives; the
 * session comes encrypted with a key only this app has, so another app with the same scheme could not read it.
 */
@Composable
actual fun rememberAppleSignInLauncher(enabled: Boolean, siteBaseUrl: String?, purpose: AppleSignInPurpose): AppleSignInLauncher? {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current
    if (!enabled || siteBaseUrl == null) return null
    return remember(context, siteBaseUrl, purpose) { AndroidAppleSignIn(context, lifecycle, siteBaseUrl, purpose) }
}

private class AndroidAppleSignIn(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val siteBaseUrl: String,
    private val purpose: AppleSignInPurpose,
) : AppleSignInLauncher {

    override suspend fun signIn(): AppleSignInResult {
        val relay = AppleRelay(siteBaseUrl, "app:${context.packageName}", purpose)
        val pending = CompletableDeferred<Map<String, String>>()
        AppleSignInReturn.pending = pending
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(relay.url)))
        } catch (e: Exception) {
            AppleSignInReturn.pending = null
            return AppleSignInResult.Failure("There is no browser to open Apple") // fixed-text: never reaches the screen; sign-in and sign-up show their own message
        }
        // If the person returns to the app without finishing (back, or from recent apps), there is no response: on coming back
        // to the foreground it waits a moment in case the response is on its way and, if it does not arrive, it cancels.
        val state = lifecycleOwner.lifecycle.currentStateFlow
        state.first { !it.isAtLeast(Lifecycle.State.RESUMED) }
        state.first { it.isAtLeast(Lifecycle.State.RESUMED) }
        val params = withTimeoutOrNull(1_500) { pending.await() }
        AppleSignInReturn.pending = null
        return params?.let(relay::result) ?: AppleSignInResult.Cancelled
    }
}

/** Where the sign-in in progress waits (one at a time). */
internal object AppleSignInReturn {
    @Volatile var pending: CompletableDeferred<Map<String, String>>? = null
}

/**
 * Receives the return from Apple's page (`<app id>://auth/apple?...`), hands the parameters to the sign-in
 * in progress and brings the app to the front by closing the browser. It is declared in each app's manifest, with the
 * scheme `${applicationId}`.
 */
class AppleSignInReturnActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val data = intent?.data
        if (data != null) AppleSignInReturn.pending?.complete(AppleRelay.query(data.encodedQuery))
        packageManager.getLaunchIntentForPackage(packageName)?.let {
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            startActivity(it)
        }
        finish()
    }
}

internal actual fun secureRandomBytes(size: Int): ByteArray = ByteArray(size).also { SecureRandom().nextBytes(it) }

internal actual fun aesGcmDecrypt(key: ByteArray, iv: ByteArray, cipherText: ByteArray): ByteArray =
    Cipher.getInstance("AES/GCM/NoPadding").run {
        init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
        doFinal(cipherText)
    }

