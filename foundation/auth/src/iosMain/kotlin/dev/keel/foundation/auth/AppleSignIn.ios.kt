@file:OptIn(ExperimentalForeignApi::class, ExperimentalEncodingApi::class)

package dev.keel.foundation.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import dev.keel.foundation.model.AppleCredential
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import platform.AuthenticationServices.ASAuthorization
import platform.AuthenticationServices.ASAuthorizationAppleIDCredential
import platform.AuthenticationServices.ASAuthorizationAppleIDProvider
import platform.AuthenticationServices.ASAuthorizationController
import platform.AuthenticationServices.ASAuthorizationControllerDelegateProtocol
import platform.AuthenticationServices.ASAuthorizationControllerPresentationContextProvidingProtocol
import platform.AuthenticationServices.ASAuthorizationErrorCanceled
import platform.AuthenticationServices.ASAuthorizationScopeEmail
import platform.AuthenticationServices.ASAuthorizationScopeFullName
import platform.AuthenticationServices.ASPresentationAnchor
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH
import platform.Foundation.NSData
import platform.Foundation.NSError
import platform.Security.SecRandomCopyBytes
import platform.Security.kSecRandomDefault
import platform.UIKit.UIApplication
import platform.UIKit.UIWindow
import platform.darwin.NSObject
import platform.posix.memcpy
import kotlin.coroutines.resume
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * iPhone: "Continue with Apple" with the system sheet (Face ID), without going through the site. Apple's ID token goes into
 * Firebase with its nonce. It needs the "Sign in with Apple" capability in the app (the Xcode project) and the Apple
 * provider enabled in Firebase.
 */
@Composable
actual fun rememberAppleSignInLauncher(enabled: Boolean, siteBaseUrl: String?, purpose: AppleSignInPurpose): AppleSignInLauncher? {
    if (!enabled) return null
    return remember { AppleSignInLauncher { IosAppleSignIn.signIn() } }
}

/** Receives the sheet's response. A class and not an `object`: Kotlin/Native does not compile an NSObject `object`. */
private class AppleDelegate(
    private val onResult: (AppleSignInResult) -> Unit,
    private val rawNonce: String,
) : NSObject(), ASAuthorizationControllerDelegateProtocol, ASAuthorizationControllerPresentationContextProvidingProtocol {

    override fun authorizationController(controller: ASAuthorizationController, didCompleteWithAuthorization: ASAuthorization) {
        val credential = didCompleteWithAuthorization.credential as? ASAuthorizationAppleIDCredential
        val idToken = credential?.identityToken?.toByteArray()?.decodeToString()
        if (credential == null || idToken == null) {
            onResult(AppleSignInResult.Failure("Apple did not return a token")) // fixed-text: never reaches the screen; sign-in and sign-up show their own message
            return
        }
        val name = credential.fullName?.let { listOfNotNull(it.givenName, it.familyName).joinToString(" ").trim() }
            ?.takeIf { it.isNotEmpty() }
        onResult(
            AppleSignInResult.Success(
                AppleCredential.AppleToken(
                    idToken = idToken,
                    rawNonce = rawNonce,
                    authorizationCode = credential.authorizationCode?.toByteArray()?.decodeToString(),
                    name = name,
                ),
            ),
        )
    }

    override fun authorizationController(controller: ASAuthorizationController, didCompleteWithError: NSError) {
        onResult(
            if (didCompleteWithError.code == ASAuthorizationErrorCanceled) AppleSignInResult.Cancelled
            else AppleSignInResult.Failure(didCompleteWithError.localizedDescription),
        )
    }

    @Suppress("DEPRECATION") // keyWindow: the app has a single scene.
    override fun presentationAnchorForAuthorizationController(controller: ASAuthorizationController): ASPresentationAnchor =
        UIApplication.sharedApplication.keyWindow ?: UIWindow()
}

// The sheet keeps weak references: the delegate and the controller live here while it is open.
private var openDelegate: AppleDelegate? = null
private var openController: ASAuthorizationController? = null

internal object IosAppleSignIn {
    suspend fun signIn(): AppleSignInResult = withContext(Dispatchers.Main) {
        // Apple gets the hashed nonce (SHA-256) and Firebase the original: so nobody can reuse the token.
        val rawNonce = AppleRelay.base64Url.encode(secureRandomBytes(32))
        suspendCancellableCoroutine { cont ->
            val delegate = AppleDelegate(
                onResult = { result ->
                    openDelegate = null
                    openController = null
                    if (cont.isActive) cont.resume(result)
                },
                rawNonce = rawNonce,
            )
            val request = ASAuthorizationAppleIDProvider().createRequest().apply {
                requestedScopes = listOf(ASAuthorizationScopeFullName, ASAuthorizationScopeEmail)
                nonce = sha256Hex(rawNonce)
            }
            val controller = ASAuthorizationController(listOf(request)).apply {
                this.delegate = delegate
                presentationContextProvider = delegate
            }
            openDelegate = delegate
            openController = controller
            controller.performRequests()
        }
    }

    private fun sha256Hex(input: String): String {
        val bytes = input.encodeToByteArray()
        val digest = UByteArray(CC_SHA256_DIGEST_LENGTH)
        bytes.usePinned { i -> digest.usePinned { d -> CC_SHA256(i.addressOf(0), bytes.size.convert(), d.addressOf(0)) } }
        return digest.joinToString("") { it.toString(16).padStart(2, '0') }
    }
}

internal actual fun secureRandomBytes(size: Int): ByteArray {
    val bytes = ByteArray(size)
    bytes.usePinned { SecRandomCopyBytes(kSecRandomDefault, size.convert(), it.addressOf(0)) }
    return bytes
}

/** On iPhone the site's page is not used. */
internal actual fun aesGcmDecrypt(key: ByteArray, iv: ByteArray, cipherText: ByteArray): ByteArray =
    throw UnsupportedOperationException("Apple on iPhone does not go through the site")

private fun NSData.toByteArray(): ByteArray {
    val out = ByteArray(length.toInt())
    if (out.isNotEmpty()) out.usePinned { memcpy(it.addressOf(0), bytes, length) }
    return out
}
