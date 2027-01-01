package dev.keel.foundation.notifications

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.domain.UserProfileRepository
import dev.keel.foundation.model.NoticePreference
import dev.keel.foundation.model.UserProfile
import dev.keel.foundation.navigation.LocalScreenDesigns
import dev.keel.foundation.navigation.ScreenDesign
import dev.keel.foundation.navigation.ScreenDesigns
import dev.keel.foundation.testing.FakeProfiles
import dev.keel.foundation.testing.FakeSession
import kotlin.test.Test
import kotlin.test.assertEquals

/** "Notices" keeps what was chosen with the base's screen and with a project's. */
@OptIn(ExperimentalTestApi::class)
class NoticesDesignTest {
    private val profiles = FakeProfiles(UserProfile(uid = "ana", name = "Ana", email = "ana@keel.test"))
    private val topics = object : RemoteTopics {
        override val supported = true
        override fun subscribe(topic: String) = Unit
        override fun unsubscribe(topic: String) = Unit
    }
    private var kept: NoticePreference? = null
    private val keeping = object : UserProfileRepository by profiles {
        override suspend fun setPreferences(preferences: dev.keel.foundation.model.Preferences): Outcome<Unit> {
            kept = preferences.notices
            return Outcome.Success(Unit)
        }
    }
    private var done = 0

    private val own = NoticesDesign { state, actions ->
        Column {
            BasicText("General ${state.general}", Modifier.clickable { actions.onGeneral(!state.general) })
            BasicText("Branch ${state.branch}", Modifier.clickable { actions.onBranch(!state.branch) })
            BasicText("Groups ${state.groups}", Modifier.clickable { actions.onGroups(!state.groups) })
            BasicText("Keep", Modifier.clickable(onClick = actions.onSave))
            if (state.denied) BasicText("The phone says no")
        }
    }

    private fun ComposeUiTest.open(vararg designs: ScreenDesign) = setContent {
        CompositionLocalProvider(LocalScreenDesigns provides ScreenDesigns(designs.toSet())) {
            KeelTheme { NoticesStep(keeping, FakeSession(), topics).Content(onDone = { done++ }) }
        }
    }

    @Test
    fun aProjectsScreenTurnsThemAllOffAndCloses() = runComposeUiTest {
        open(own)
        onNodeWithText("General true").performClick()
        onNodeWithText("Branch true").performClick()
        onNodeWithText("Groups true").performClick()
        onNodeWithText("Keep").performClick()
        waitUntil { done == 1 }
        assertEquals(NoticePreference(general = false, branch = false, groups = false), kept)
    }

    /** On desktop the permission is never given: what was chosen is kept and the screen stays to say so. */
    @Test
    fun withoutThePhonesPermissionItIsKeptAndSaid() = runComposeUiTest {
        open(own)
        onNodeWithText("General true").performClick()
        onNodeWithText("Keep").performClick()
        waitUntil { onAllNodesWithText("The phone says no").fetchSemanticsNodes().isNotEmpty() }
        waitUntil { kept != null }
        assertEquals(NoticePreference(general = false, branch = true, groups = true), kept)
        assertEquals(0, done)
    }

    @Test
    fun theBasesScreenKeepsThemToo() = runComposeUiTest {
        open()
        onNodeWithText(Texts.Common.save).performClick()
        waitUntil { kept != null }
        onNodeWithText(Texts.Notifications.Step.openSettings).assertExists()
    }
}
