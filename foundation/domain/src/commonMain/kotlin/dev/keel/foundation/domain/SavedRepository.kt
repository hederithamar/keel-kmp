package dev.keel.foundation.domain

import dev.keel.foundation.model.SavedItem
import kotlinx.coroutines.flow.StateFlow

/**
 * What the person saved to see again (Profile › Saved). When signed in it lives in their account
 * (`users/{uid}/saved`); when signed out, on the phone, and it is uploaded on sign-in.
 */
interface SavedRepository {
    /** What is saved, most recent first. */
    val items: StateFlow<List<SavedItem>>

    /** Saves it or, if it was already saved, removes it. Returns true if it ended up saved. */
    suspend fun toggle(item: SavedItem): Boolean

    suspend fun remove(id: String)
}
