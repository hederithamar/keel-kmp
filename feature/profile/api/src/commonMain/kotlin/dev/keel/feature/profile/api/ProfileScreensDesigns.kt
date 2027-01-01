package dev.keel.feature.profile.api

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import dev.keel.foundation.model.Hidden
import dev.keel.foundation.model.SavedItem
import dev.keel.foundation.navigation.ScreenDesign
import dev.keel.foundation.onboarding.tips.WhatsNewGroup

/** How Profile › Saved is drawn (a [ScreenDesign]). */
fun interface SavedDesign : ScreenDesign {
    override val screen get() = SavedDesign::class

    @Composable
    fun Content(state: SavedState, actions: SavedActions)
}

@Immutable
data class SavedState(
    /** Most recent first. */
    val items: List<SavedItem> = emptyList(),
)

@Immutable
class SavedActions(val onBack: () -> Unit, val onOpen: (SavedItem) -> Unit, val onRemove: (SavedItem) -> Unit)

/** How Profile › What's new is drawn (a [ScreenDesign]). On leaving, what was in it counts as seen. */
fun interface WhatsNewDesign : ScreenDesign {
    override val screen get() = WhatsNewDesign::class

    @Composable
    fun Content(state: WhatsNewState, actions: WhatsNewActions)
}

@Immutable
data class WhatsNewState(
    /** By week and month, newest first; null while it loads. */
    val groups: List<WhatsNewGroup>? = null,
)

@Immutable
class WhatsNewActions(
    val onBack: () -> Unit,
    /** Opens what an item leads to (`News.action`). */
    val onOpen: (action: String) -> Unit,
)

/** How Profile › Hidden content is drawn (a [ScreenDesign]). */
fun interface HiddenContentDesign : ScreenDesign {
    override val screen get() = HiddenContentDesign::class

    @Composable
    fun Content(state: HiddenContentState, actions: HiddenContentActions)
}

@Immutable
data class HiddenContentState(
    /** The people and the things they hid; only for them. */
    val hidden: Hidden = Hidden(),
)

@Immutable
class HiddenContentActions(val onBack: () -> Unit, val onShowAuthor: (uid: String) -> Unit, val onShowItem: (path: String) -> Unit)

/** How choosing one of several settings is drawn (a [ScreenDesign]): appearance, animations and language. It goes inside the onboarding frame. */
fun interface ChoiceDesign : ScreenDesign {
    override val screen get() = ChoiceDesign::class

    @Composable
    fun Content(state: ChoiceState, actions: ChoiceActions)
}

@Immutable
data class ChoiceState(
    /** Which setting it is: the `id` of its step. */
    val id: String,
    val title: String,
    val text: String,
    val options: List<ChoiceOption>,
    /** Something to know about all of them, for the bottom. */
    val note: String? = null,
)

@Immutable
data class ChoiceOption(val id: String, val title: String, val detail: String? = null, val selected: Boolean = false)

@Immutable
class ChoiceActions(
    /** It applies at once, without leaving the screen. */
    val onChoose: (ChoiceOption) -> Unit,
    val onDone: () -> Unit,
)
