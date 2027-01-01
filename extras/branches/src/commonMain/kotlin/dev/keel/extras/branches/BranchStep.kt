package dev.keel.extras.branches

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.component.BranchOption
import dev.keel.foundation.designsystem.component.KeelBranchPicker
import dev.keel.foundation.designsystem.component.KeelButton
import dev.keel.foundation.designsystem.component.KeelSpinner
import dev.keel.foundation.designsystem.component.MOTIF_DOTS
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.domain.MyBranchRepository
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.onboarding.OnboardingPage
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
        BranchStepContent(
            state = state,
            onRetry = chooser::load,
            onQuery = chooser::search,
            onOrganization = chooser::filter,
            onPick = { chooser.pick(it, onDone) },
        )
    }

    private companion object {
        /** How long entering the app waits for the directory. */
        val PATIENCE = 3.seconds
    }
}

@Composable
internal fun BranchStepContent(
    state: BranchStepState,
    onRetry: () -> Unit,
    onQuery: (String) -> Unit,
    onOrganization: (String?) -> Unit,
    onPick: (String) -> Unit,
) {
    val directory = state.directory
    OnboardingPage(
        eyebrow = Texts.Branches.yours,
        title = Texts.Branches.title,
        detail = Texts.Branches.detail,
        motif = MOTIF_DOTS,
        bottom = {
            if (!state.loading && directory == null) {
                KeelButton(ButtonModel(Texts.Common.retry), onClick = onRetry, modifier = Modifier.testTag("branch.retry"))
            }
        },
    ) {
        when {
            state.loading || state.saving -> Waiting()
            directory == null -> Note(Texts.Common.Errors.network)
            directory.branches.isEmpty() -> Note(Texts.Branches.none)
            else -> Choices(state, directory, onQuery, onOrganization, onPick)
        }
    }
}

@Composable
private fun Choices(
    state: BranchStepState,
    directory: Directory,
    onQuery: (String) -> Unit,
    onOrganization: (String?) -> Unit,
    onPick: (String) -> Unit,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        if (state.saveFailed) {
            Text(Texts.Branches.saveFailed, style = KeelTheme.typography.bodyMedium, color = KeelTheme.colors.error.color)
        }
        directory.branches.firstOrNull { it.id == state.current }?.let { Note(Texts.Branches.current(it.displayName)) }
        KeelBranchPicker(
            organizations = directory.organizations.map { it.id },
            organization = state.organization,
            query = state.query,
            results = state.results.map { BranchOption(it.id, it.displayName, it.organization) },
            onOrganization = onOrganization,
            onQuery = onQuery,
            onPick = { onPick(it.id) },
            organizationName = directory::organizationName,
        )
        if (state.more) Note(Texts.Branches.more)
    }
}

@Composable
private fun Waiting() {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        KeelSpinner(loading = true, color = KeelTheme.colors.actionPrimary.color, size = 32.dp, strokeWidth = 3.dp)
    }
}

@Composable
private fun Note(text: String) = Text(text, style = KeelTheme.typography.bodyMedium, color = KeelTheme.colors.textSecondary.color)
