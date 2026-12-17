package dev.keel.foundation.domain

import dev.keel.foundation.common.attempt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * "Love it": a single reaction per person and per content item.
 *
 * Each account's own reactions live first on the phone ([mine] answers instantly, also offline) and are uploaded afterward; the
 * count of how many people reacted is read separately, per content item. Who reacted is never known, only how many.
 */
interface ReactionsRepository {
    /** The keys of what this account loves ([ReactionKeys]). */
    val mine: StateFlow<Set<String>>

    /** How many people, counting you if you already reacted. null while unknown (offline and nothing saved). */
    fun count(key: String): StateFlow<Int?>

    /** Reads the count from the server if what is saved has expired (the screen calls it when showing the content). */
    suspend fun refreshCount(key: String)

    /** Sets or removes. It shows immediately (the count too) and is uploaded afterward. Returns true if it ended up set. */
    fun toggle(key: String): Boolean

    companion object {
        /** The count is shown from this number: nothing shows with "0" or "1". */
        const val MIN_VISIBLE = 5
    }
}

/**
 * The key of each content item: `{type}~{id}`. It is also its document id in Firestore (without "/"). It is not changed once
 * published: the saved reactions use it.
 */
object ReactionKeys {
    /**
     * The key for [id] within its type ([kind]: "article", "screen", or whatever the project sets). An id with parts
     * ("guia/3") ends up with "~" instead of "/".
     */
    fun of(kind: String, id: String) = "$kind~${id.replace('/', '~')}"
}

/** What a content item's stamp shows: whether you love it and how many people (null while unknown). */
data class ReactionState(val liked: Boolean = false, val count: Int? = null)

/**
 * The state of [key]'s stamp for a screen, ready from the first frame (what is saved), and it requests the current count
 * at the start. Each content item's ViewModel uses it: `reactions.stateOf(key, viewModelScope)`.
 */
fun ReactionsRepository.stateOf(key: String, scope: CoroutineScope): StateFlow<ReactionState> {
    scope.launch { attempt { refreshCount(key) } }
    val counts = count(key)
    return combine(mine, counts) { m, c -> ReactionState(key in m, c) }
        .stateIn(scope, SharingStarted.Eagerly, ReactionState(key in mine.value, counts.value))
}

/** Same as [stateOf], for a screen whose content arrives later or changes ([keys] null while there is none). */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
fun ReactionsRepository.stateOf(keys: Flow<String?>, scope: CoroutineScope): StateFlow<ReactionState> =
    keys.distinctUntilChanged().flatMapLatest { key ->
        if (key == null) flowOf(ReactionState())
        else combine(mine, count(key)) { m, c -> ReactionState(key in m, c) }.onStart { scope.launch { attempt { refreshCount(key) } } }
    }.stateIn(scope, SharingStarted.Eagerly, ReactionState())

/** For an app or a test without "Love it": nothing marked, no count, and tapping does nothing. */
object NoReactions : ReactionsRepository {
    private val none = MutableStateFlow<Set<String>>(emptySet())
    private val unknown = MutableStateFlow<Int?>(null)
    override val mine: StateFlow<Set<String>> = none.asStateFlow()
    override fun count(key: String): StateFlow<Int?> = unknown.asStateFlow()
    override suspend fun refreshCount(key: String) = Unit
    override fun toggle(key: String): Boolean = false
}
