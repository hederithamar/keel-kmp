package dev.keel.foundation.auth

import dev.keel.foundation.common.Texts
import dev.keel.foundation.common.AppIdentity
import dev.keel.foundation.common.AppLanguage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.sun.net.httpserver.HttpServer
import java.awt.Desktop
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Desktop: "Continue with Apple" in the system browser, through the site's `auth/apple/` page ([AppleRelay]).
 * The app opens a local port and the page returns there with the encrypted session.
 */
@Composable
actual fun rememberAppleSignInLauncher(enabled: Boolean, siteBaseUrl: String?, purpose: AppleSignInPurpose): AppleSignInLauncher? {
    if (!enabled || siteBaseUrl == null || !Desktop.isDesktopSupported()) return null
    return remember(siteBaseUrl, purpose) { AppleSignInLauncher { DesktopAppleSignIn.signIn(siteBaseUrl, purpose) } }
}

internal object DesktopAppleSignIn {
    private const val TIMEOUT_MS = 5 * 60_000L

    suspend fun signIn(siteBaseUrl: String, purpose: AppleSignInPurpose): AppleSignInResult = withContext(Dispatchers.IO) {
        val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0)
        val relay = AppleRelay(siteBaseUrl, "loopback:${server.address.port}", purpose)
        try {
            val params = withTimeoutOrNull(TIMEOUT_MS) {
                suspendCancellableCoroutine<Map<String, String>> { cont ->
                    server.createContext("/apple") { exchange ->
                        val query = AppleRelay.query(exchange.requestURI.rawQuery)
                        val body = page(
                            if (query["c"] != null) Texts.Auth.Browser.done(app = AppIdentity.NAME)
                            else Texts.Auth.Browser.failed(app = AppIdentity.NAME),
                        )
                        exchange.responseHeaders.add("Content-Type", "text/html; charset=utf-8")
                        exchange.sendResponseHeaders(200, body.size.toLong())
                        exchange.responseBody.use { it.write(body) }
                        if (cont.isActive) cont.resume(query)
                    }
                    server.start()
                    Desktop.getDesktop().browse(URI(relay.url))
                }
            } ?: return@withContext AppleSignInResult.Cancelled
            relay.result(params)
        } catch (e: Exception) {
            AppleSignInResult.Failure(e.message)
        } finally {
            server.stop(0)
        }
    }

    private fun page(message: String) = """
        <!doctype html><html lang="${AppLanguage.code}"><head><meta charset="utf-8"><title>${AppIdentity.NAME}</title></head>
        <body style="font-family: system-ui; background:#F4F6F9; color:#0A1C30; display:flex; align-items:center;
        justify-content:center; height:100vh; margin:0"><p style="font-size:18px">$message</p></body></html>
    """.trimIndent().toByteArray()
}

internal actual fun secureRandomBytes(size: Int): ByteArray = ByteArray(size).also { SecureRandom().nextBytes(it) }

internal actual fun aesGcmDecrypt(key: ByteArray, iv: ByteArray, cipherText: ByteArray): ByteArray =
    Cipher.getInstance("AES/GCM/NoPadding").run {
        init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
        doFinal(cipherText)
    }
