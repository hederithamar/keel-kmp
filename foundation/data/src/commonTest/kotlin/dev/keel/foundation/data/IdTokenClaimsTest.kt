package dev.keel.foundation.data

import dev.keel.foundation.data.remote.IdTokenClaims
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** For "Delete my account": when and with what the person signed in, read from the ID token. */
@OptIn(ExperimentalEncodingApi::class)
class IdTokenClaimsTest {
    private fun token(payload: String) = "h." + Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT).encode(payload.encodeToByteArray()) + ".s"

    @Test
    fun readsAuthTimeAndProvider() {
        val claims = IdTokenClaims.parse(token("""{"auth_time":1795700000,"firebase":{"sign_in_provider":"google.com"}}"""))
        assertEquals(IdTokenClaims(1795700000, "google.com"), claims)
    }

    @Test
    fun readsWhetherTheEmailIsConfirmed() {
        assertEquals(false, IdTokenClaims.parse(token("""{"email_verified":false}"""))?.emailVerified)
        assertEquals(true, IdTokenClaims.parse(token("""{"email_verified":true}"""))?.emailVerified)
        assertNull(IdTokenClaims.parse(token("""{"auth_time":1}"""))?.emailVerified)
    }

    @Test
    fun aBrokenTokenIsNull() {
        assertNull(IdTokenClaims.parse("not-a-token"))
    }
}
