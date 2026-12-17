package dev.keel.foundation.auth

import dev.keel.foundation.model.AppleCredential
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** What the auth/apple/ page does (encrypt with the URL's key) against what the app reads. */
class AppleRelayTest {

    private val relay = AppleRelay("https://keel-app.web.app/", "app:dev.keel.app", AppleSignInPurpose.SignIn)

    private fun fragment(): Map<String, String> = AppleRelay.query(relay.url.substringAfter("#"))

    /** Encrypts like the page (WebCrypto AES-GCM: the tag goes at the end). */
    private fun pageEncrypts(key: String, json: String): Map<String, String> {
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.ENCRYPT_MODE, SecretKeySpec(AppleRelay.base64Url.decode(key), "AES"), GCMParameterSpec(128, iv))
        }
        return mapOf("c" to AppleRelay.base64Url.encode(cipher.doFinal(json.toByteArray())), "iv" to AppleRelay.base64Url.encode(iv))
    }

    @Test
    fun theUrlCarriesTheReturnStateKeyAndPurposeAfterTheHash() {
        assertTrue(relay.url.startsWith("https://keel-app.web.app/auth/apple/#"))
        val params = fragment()
        assertEquals("app:dev.keel.app", params["r"])
        assertEquals("signin", params["m"])
        assertEquals(32, AppleRelay.base64Url.decode(params.getValue("k")).size)
    }

    @Test
    fun aSessionEncryptedWithTheKeyIsRead() {
        val params = fragment()
        val state = params.getValue("s")
        val back = pageEncrypts(params.getValue("k"), """{"s":"$state","idToken":"id","refreshToken":"rt","expiresIn":3600,"name":"Ana"}""")

        val result = relay.result(back + ("s" to state))

        val credential = assertIs<AppleCredential.FirebaseSession>(assertIs<AppleSignInResult.Success>(result).credential)
        assertEquals("id", credential.idToken)
        assertEquals("rt", credential.refreshToken)
        assertEquals(3600, credential.expiresInSeconds)
        assertEquals("Ana", credential.name)
    }

    @Test
    fun anotherStateIsRejected() {
        val params = fragment()
        val back = pageEncrypts(params.getValue("k"), """{"s":"other","idToken":"id","refreshToken":"rt"}""")
        assertIs<AppleSignInResult.Failure>(relay.result(back + ("s" to "other")))
    }

    @Test
    fun aDifferentKeyCannotRead() {
        val state = fragment().getValue("s")
        val otherKey = AppleRelay.base64Url.encode(ByteArray(32).also { SecureRandom().nextBytes(it) })
        val back = pageEncrypts(otherKey, """{"s":"$state","idToken":"id","refreshToken":"rt"}""")
        assertIs<AppleSignInResult.Failure>(relay.result(back + ("s" to state)))
    }

    @Test
    fun cancellingReturnsCancelled() {
        val state = fragment().getValue("s")
        assertEquals(AppleSignInResult.Cancelled, relay.result(mapOf("s" to state, "e" to "cancelled")))
    }

    @Test
    fun theQueryIsPercentDecoded() {
        assertEquals(mapOf("a" to "Ana López", "b" to "x y"), AppleRelay.query("a=Ana%20L%C3%B3pez&b=x+y"))
    }
}
