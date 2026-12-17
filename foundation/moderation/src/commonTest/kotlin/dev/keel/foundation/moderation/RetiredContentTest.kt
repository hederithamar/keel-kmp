package dev.keel.foundation.moderation

import dev.keel.foundation.data.firestore.FirestoreValue
import dev.keel.foundation.domain.AccessTokenProvider
import dev.keel.foundation.domain.RetiredContent
import dev.keel.foundation.testing.FakeFirestore
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.buildJsonObject
import kotlin.test.Test
import kotlin.test.assertEquals

class RetiredContentTest {
    private val store = FakeFirestore().apply {
        put("retired/news~n1", buildJsonObject {
            put("kind", FirestoreValue.str(RetiredContent.NEWS))
            put("id", FirestoreValue.str("n1"))
        })
        query = { _, _ -> documents.keys.filter { it.startsWith("retired/") } }
    }

    /** The session takes a while to come back when the app opens: at first there is no token. */
    private class LateTokens : AccessTokenProvider {
        var token: String? = null
        override suspend fun accessToken() = token
    }

    @Test
    fun withoutASessionYetItDoesNotKeepTheEmptyList() = runBlocking {
        val tokens = LateTokens()
        val retired = RetiredContentRemote(store.rest, tokens)
        assertEquals(emptySet(), retired.retired())
        tokens.token = "token"
        assertEquals(setOf(RetiredContent.key(RetiredContent.NEWS, "n1")), retired.retired())
    }

    @Test
    fun afterHidingSomethingItReadsAgain() = runBlocking {
        val retired = RetiredContentRemote(store.rest, LateTokens().apply { token = "token" })
        assertEquals(1, retired.retired().size)
        store.put("retired/screen~horarios", buildJsonObject {
            put("kind", FirestoreValue.str(RetiredContent.SCREEN))
            put("id", FirestoreValue.str("horarios"))
        })
        assertEquals(1, retired.retired().size) // within the 10 minutes, the cached data
        retired.forget()
        assertEquals(2, retired.retired().size)
    }
}
