package dev.keel.app.desktop

import dev.keel.foundation.common.Texts
import dev.keel.foundation.data.firestore.FirestoreValue.bool
import dev.keel.foundation.data.firestore.FirestoreValue.list
import dev.keel.foundation.data.firestore.FirestoreValue.str
import dev.keel.foundation.testing.FakeFirestore
import kotlin.test.Test
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** A section turned off in Firestore, as a person sees it on home. */
class ReservedSectionTest {
    private fun FakeFirestore.savedOnlyFor(vararg lists: String, hidden: Boolean) = put("sections/saved", buildJsonObject {
        put("key", str("saved")); put("title", str("Your list")); put("message", str("We are testing it.")); put("hidden", bool(hidden))
        if (lists.isNotEmpty()) put("openTo", list(lists.map(::str)))
    })

    @Test
    fun whatIsForAListIsOnlySeenByWhoeverIsOnIt() = AppUnderTest.launch(setUp = { savedOnlyFor("team", hidden = true) }) {
        scrollTo(text(Texts.Home.shortcuts))
        waitUntilGone(text(Texts.Common.saved))

        server.put("viewers/${AppUnderTest.UID}", buildJsonObject { put("lists", list(listOf(str("team")))) })
        open()
        tap(text(Texts.Common.saved))
        waitUntilGone(text(Texts.Home.shortcuts))
    }

    @Test
    fun withALockItIsSeenAndSaysWhy() = AppUnderTest.launch(setUp = { savedOnlyFor(hidden = false) }) {
        waitForLocks()
        tap(text(Texts.Common.saved))
        waitFor(text("We are testing it."))
    }
}
