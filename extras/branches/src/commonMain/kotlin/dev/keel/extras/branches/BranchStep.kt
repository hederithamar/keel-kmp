package dev.keel.extras.branches

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.keel.foundation.common.Texts
import dev.keel.foundation.domain.MyBranchRepository
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.navigation.screenDesign
import dev.keel.foundation.onboarding.OnboardingStep
import dev.keel.foundation.onboarding.ProfileShortcut
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.withTimeoutOrNull

/**
 * "Your branch": the person picks the one they go to. It can be skipped, and changed later in Profile. It is only offered
 * when there is something to choose: with no branches, or if the directory cannot be read, entering does not wait for it
 * (unread, it is offered again next time).
 */
internal class BranchStep(
    private val branches: Branches,
    private val myBranch: MyBranchRepository,
    private val session: SessionRepository,
) : OnboardingStep {
    // Profile places this id under "Your branch" (ProfileOptionsSlot).
    override val id = "branch"
    override val order = 20
    override val available get() = session.currentUser.value != null
    override val summaryIcon = "pin"

    override suspend fun isDone(seen: Set<String>): Boolean {
        if (id in seen || myBranch.current() != null) return true
        return withTimeoutOrNull(PATIENCE) { branches.load() }?.branches.isNullOrEmpty()
    }

    /** With what is already known: Profile does not wait for the network to draw its rows. */
    override suspend fun profileShortcut(): ProfileShortcut? {
        val chosen = myBranch.current()?.name
        if (chosen == null && branches.known()?.branches?.isEmpty() == true) return null
        return ProfileShortcut(title = Texts.Branches.yours, value = chosen ?: Texts.Branches.notChosen, icon = "pin", chosen = chosen != null)
    }

    override suspend fun summary(): Pair<String, String>? = myBranch.current()?.let { Texts.Branches.yours to it.name }

    @Composable
    override fun Content(onDone: () -> Unit) {
        val scope = rememberCoroutineScope()
        val chooser = remember { BranchChooser(branches, myBranch, scope) }
        LaunchedEffect(chooser) { chooser.load() }
        val state by chooser.state.collectAsStateWithLifecycle()
        val shown = state.toBranchState()
        val actions = BranchActions(
            onRetry = chooser::load,
            onQuery = chooser::search,
            onOrganization = chooser::filter,
            onPick = { chooser.pick(it.id, onDone) },
        )
        screenDesign<BranchDesign>()?.Content(shown, actions) ?: BranchPage(shown, actions)
    }

    private companion object {
        /** How long entering the app waits for the directory. */
        val PATIENCE = 3.seconds
    }
}

internal fun BranchStepState.toBranchState() = BranchState(
    loading = loading,
    offline = !loading && directory == null,
    empty = directory?.branches?.isEmpty() == true,
    current = directory?.branches?.firstOrNull { it.id == current },
    query = query,
    organizations = directory?.organizations.orEmpty(),
    organization = organization,
    results = results,
    more = more,
    saving = saving,
    saveFailed = saveFailed,
)
