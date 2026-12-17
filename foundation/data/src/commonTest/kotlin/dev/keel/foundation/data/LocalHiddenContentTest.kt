package dev.keel.foundation.data

import dev.keel.foundation.data.repository.LocalHiddenContent
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.model.HiddenAuthor
import dev.keel.foundation.model.HiddenItem
import dev.keel.foundation.model.User
import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout

/** What is hidden is stored on the phone, per account, and can be undone. */
class LocalHiddenContentTest {
    private val user = MutableStateFlow<User?>(User("ana", "Ana", "ana@x"))
    private val session = object : SessionRepository { override val currentUser = user }
    private val settings = MapSettings()

    @Test
    fun hidesByPersonAndByContentAndIsStored() {
        val content = LocalHiddenContent(session, settings)
        content.hide(HiddenAuthor("beto", "Centro", "Aviso"))
        content.hide(HiddenItem("notices/a", "notice", "Aviso"))
        val again = LocalHiddenContent(session, settings).hidden.value
        assertTrue(again.hides("notices/otro", "beto"))
        assertTrue(again.hides("notices/a", "carla"))
        assertFalse(again.hides("notices/otro", "carla"))
        // Without knowing who published it, it is not hidden by person.
        assertFalse(again.hides("notices/otro", ""))
        content.showAuthor("beto")
        content.showItem("notices/a")
        assertTrue(content.hidden.value.isEmpty)
        assertTrue(settings.keys.isEmpty())
    }

    @Test
    fun yourOwnIsNotHidden() {
        val content = LocalHiddenContent(session, settings)
        content.hide(HiddenAuthor("ana", "Yo", ""))
        assertTrue(content.hidden.value.isEmpty)
    }

    @Test
    fun eachAccountHasItsOwn() = runBlocking {
        val content = LocalHiddenContent(session, settings)
        content.hide(HiddenItem("notices/a", "notice", "Aviso"))
        user.value = User("beto", "Beto", "beto@x")
        withTimeout(5_000) { while (!content.hidden.value.isEmpty) delay(10) }
        user.value = User("ana", "Ana", "ana@x")
        withTimeout(5_000) { while (content.hidden.value.isEmpty) delay(10) }
        assertEquals("notices/a", content.hidden.value.items.single().path)
    }
}
