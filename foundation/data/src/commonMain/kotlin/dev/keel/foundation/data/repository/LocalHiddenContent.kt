package dev.keel.foundation.data.repository

import dev.keel.foundation.common.attempt
import dev.keel.foundation.domain.HiddenContent
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.model.Hidden
import dev.keel.foundation.model.HiddenAuthor
import dev.keel.foundation.model.HiddenItem
import com.russhwolf.settings.Settings
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

/**
 * What is hidden on the phone, per account (`hidden.{uid}`): nobody else knows whom each person hid. Deleting the account
 * deletes it along with everything else on the phone.
 */
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class, binding = binding<HiddenContent>())
class LocalHiddenContent(private val session: SessionRepository, private val settings: Settings) : HiddenContent {
    private val json = Json { ignoreUnknownKeys = true }
    private val _hidden = MutableStateFlow(read())
    override val hidden: StateFlow<Hidden> = _hidden.asStateFlow()

    init {
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            session.currentUser.map { it?.id }.distinctUntilChanged().collect { _hidden.value = read() }
        }
    }

    override fun hide(item: HiddenItem) = save { h -> h.copy(items = listOf(item) + h.items.filterNot { it.path == item.path }) }

    override fun hide(author: HiddenAuthor) {
        if (author.uid.isBlank() || author.uid == session.currentUser.value?.id) return
        save { h -> h.copy(authors = listOf(author) + h.authors.filterNot { it.uid == author.uid }) }
    }

    override fun showItem(path: String) = save { h -> h.copy(items = h.items.filterNot { it.path == path }) }

    override fun showAuthor(uid: String) = save { h -> h.copy(authors = h.authors.filterNot { it.uid == uid }) }

    private fun save(change: (Hidden) -> Hidden) {
        // Always over what is stored for the current account: right when switching accounts, the flow still carries the previous one's.
        val next = change(read())
        if (next.isEmpty) settings.remove(key()) else settings.putString(key(), json.encodeToString(Hidden.serializer(), next))
        _hidden.value = next
    }

    private fun read(): Hidden = settings.getStringOrNull(key())
        ?.let { attempt { json.decodeFromString(Hidden.serializer(), it) }.getOrNull() } ?: Hidden()

    private fun key() = KEY + (session.currentUser.value?.id ?: "guest")

    private companion object {
        const val KEY = "hidden."
    }
}
