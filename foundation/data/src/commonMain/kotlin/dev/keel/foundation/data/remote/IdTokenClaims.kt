package dev.keel.foundation.data.remote

import dev.keel.foundation.common.attempt
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * What the app needs to read from the Firebase ID token (without verifying it: the server does that): when the
 * person signed in ([authTimeSeconds], it does not change when the token is renewed), with what ([signInProvider]: "password", "google.com") and
 * whether they already confirmed their email ([emailVerified]; it changes in the next token after opening the link).
 */
internal data class IdTokenClaims(val authTimeSeconds: Long?, val signInProvider: String?, val emailVerified: Boolean? = null) {
    companion object {
        @OptIn(ExperimentalEncodingApi::class)
        fun parse(token: String): IdTokenClaims? = attempt {
            val payload = token.split('.')[1]
            val json = Json.parseToJsonElement(
                Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT_OPTIONAL).decode(payload).decodeToString(),
            ).jsonObject
            IdTokenClaims(
                authTimeSeconds = json["auth_time"]?.jsonPrimitive?.longOrNull,
                signInProvider = json["firebase"]?.jsonObject?.get("sign_in_provider")?.jsonPrimitive?.contentOrNull,
                emailVerified = json["email_verified"]?.jsonPrimitive?.booleanOrNull,
            )
        }.getOrNull()
    }
}
