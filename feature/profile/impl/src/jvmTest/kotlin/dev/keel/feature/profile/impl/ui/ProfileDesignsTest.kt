package dev.keel.feature.profile.impl.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import dev.keel.feature.profile.api.ChoiceActions
import dev.keel.feature.profile.api.ChoiceDesign
import dev.keel.feature.profile.api.ChoiceOption
import dev.keel.feature.profile.api.ChoiceState
import dev.keel.feature.profile.api.GuestProfileDesign
import dev.keel.feature.profile.api.HiddenContentDesign
import dev.keel.feature.profile.api.IdentityMethod
import dev.keel.feature.profile.api.ProfileDesign
import dev.keel.feature.profile.api.ProfileGroup
import dev.keel.feature.profile.api.ProfileOption
import dev.keel.feature.profile.api.ProfilePrompt
import dev.keel.feature.profile.api.ProfilePromptDesign
import dev.keel.feature.profile.api.SavedDesign
import dev.keel.feature.profile.api.WhatsNewDesign
import dev.keel.feature.profile.impl.dashboard.ProfileCapabilities
import dev.keel.feature.profile.impl.dashboard.ProfileGroups
import dev.keel.feature.profile.impl.presentation.HiddenContentViewModel
import dev.keel.feature.profile.impl.presentation.ProfileViewModel
import dev.keel.feature.profile.impl.presentation.SavedViewModel
import dev.keel.feature.profile.impl.presentation.WhatsNewViewModel
import dev.keel.feature.startup.api.StartupDesign
import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.common.Texts
import dev.keel.foundation.content.HostedContent
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.domain.AccountRepository
import dev.keel.foundation.domain.HiddenContent
import dev.keel.foundation.domain.SavedRepository
import dev.keel.foundation.model.Hidden
import dev.keel.foundation.model.HiddenAuthor
import dev.keel.foundation.model.HiddenItem
import dev.keel.foundation.model.SavedItem
import dev.keel.foundation.model.User
import dev.keel.foundation.model.UserProfile
import dev.keel.foundation.navigation.LocalScreenDesigns
import dev.keel.foundation.navigation.ScreenDesign
import dev.keel.foundation.navigation.ScreenDesigns
import dev.keel.foundation.onboarding.tips.HomeTip
import dev.keel.foundation.onboarding.tips.Tips
import dev.keel.foundation.onboarding.tips.WhatsNewItem
import dev.keel.foundation.testing.FakeAuth
import dev.keel.foundation.testing.FakeProfiles
import dev.keel.foundation.testing.FakeSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Profile and what hangs from it do the same when a project draws them, with nothing from the design system. */
@OptIn(ExperimentalTestApi::class)
class ProfileDesignsTest {
    private object NoContent : HostedContent {
        override val release: String? = null
        override val changes = MutableSharedFlow<Set<String>>()
        override fun cached(path: String): String? = null
        override suspend fun get(path: String): String? = null
        override suspend fun sync(force: Boolean) = Unit
    }

    private object NoTips : Tips {
        override suspend fun forHome(returning: Boolean): HomeTip? = null
        override fun startTour() = Unit
        override suspend fun tourFinished(skipped: Boolean, shown: Int) = Unit
        override fun newsClosed(id: String, opened: Boolean) = Unit
        override suspend fun whatsNew(): List<WhatsNewItem> = emptyList()
        override fun markSeen(ids: Collection<String>) = Unit
    }

    private val saved = object : SavedRepository {
        override val items = MutableStateFlow(listOf(SavedItem("a", SavedItem.SCREEN, "Lesson", action = "screen/a", savedAt = 0)))
        override suspend fun toggle(item: SavedItem) = error("not used")
        override suspend fun remove(id: String) {
            items.value = items.value.filterNot { it.id == id }
        }
    }

    /** The server asks who they are the first time; after that it deletes the account. */
    private val accounts = object : AccountRepository {
        var provider = "password"
        var asked = 0
        var deleted = false
        override suspend fun deleteAccount(): Outcome<Unit> {
            if (asked++ == 0) return Outcome.Failure(AppError.RecentLoginRequired(provider))
            deleted = true
            return Outcome.Success(Unit)
        }
        override suspend fun exportData(): Outcome<String> = Outcome.Failure(AppError.Network)
    }

    private val labels = MutableStateFlow("Automatic")
    private val groups = object : ProfileGroups {
        override val changes: Flow<Unit> = labels.map { }
        override val lead = "Downtown"
        override val version = "Keel 1"
        override fun groups() = listOf(
            ProfileGroup("app", "The app", listOf(ProfileOption("help", "Help", value = labels.value, action = "screen/help"), ProfileOption("mail", "Write to us", action = "mail"))),
            ProfileGroup("account", null, listOf(ProfileOption("delete", "Delete", destructive = true, action = "profile/delete"), ProfileOption("export", "My data", action = "profile/export"))),
        )
    }

    private val auth = FakeAuth()
    private val opened = mutableListOf<String>()
    private val prompts = mutableListOf<ProfilePrompt>()

    private val profile = ProfileDesign { state, actions ->
        Column {
            BasicText("${state.user.name}, ${state.lead}, ${state.version}")
            state.groups.flatMap { it.options }.forEach { option -> BasicText("${option.title} ${option.value.orEmpty()}", Modifier.clickable { actions.onOption(option) }) }
        }
    }

    private val prompt = ProfilePromptDesign { prompt, actions ->
        prompts += prompt
        when (prompt) {
            ProfilePrompt.DeleteAccount -> BasicText("Yes, delete", Modifier.clickable(onClick = actions.onDeleteAccount))
            is ProfilePrompt.ConfirmIdentity -> Column {
                BasicText("Right", Modifier.clickable { actions.onPassword(FakeAuth.PASSWORD) })
                BasicText("Wrong", Modifier.clickable { actions.onPassword("no") })
                BasicText("Never mind", Modifier.clickable(onClick = actions.onDismiss))
            }
            is ProfilePrompt.Problem -> BasicText("Problem: ${prompt.message}", Modifier.clickable(onClick = actions.onDismiss))
            is ProfilePrompt.ChangeName -> Unit
        }
    }

    private fun ComposeUiTest.design(vararg designs: ScreenDesign, content: @Composable () -> Unit) = setContent {
        CompositionLocalProvider(LocalScreenDesigns provides ScreenDesigns(designs.toSet())) { KeelTheme { content() } }
    }

    private fun ComposeUiTest.profile(user: User? = User("ana", "Ana", "ana@keel.test"), vararg designs: ScreenDesign, onSignIn: () -> Unit = {}) {
        val profiles = FakeProfiles(user?.let { UserProfile(uid = it.id, name = it.name, email = it.email) })
        val viewModel = ProfileViewModel(FakeSession(user), auth, accounts, profiles, saved, AppConfig(), NoContent, NoTips, ProfileCapabilities(), options = groups)
        design(*designs) {
            ProfileScreen(
                onBack = {}, onSignIn = onSignIn, onRegister = {}, onOpenSavedItems = { opened += "saved" },
                onOpenAction = { action -> action.startsWith("screen/").also { if (it) opened += action } },
                viewModel = viewModel,
            )
        }
    }

    private fun ComposeUiTest.see(text: String) = waitUntil("$text in view", 5_000L) { onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }

    private fun ComposeUiTest.tap(text: String) {
        see(text)
        onNodeWithText(text, substring = true).performClick()
        waitForIdle()
    }

    @Test
    fun aProjectsProfileOpensItsOptionsAndKeepsThemUpToDate() = runComposeUiTest {
        profile(designs = arrayOf(profile, prompt))
        see("Ana, Downtown, Keel 1")
        tap("Help Automatic")
        assertEquals(listOf("screen/help"), opened)
        labels.value = "New"
        see("Help New")
    }

    @Test
    fun anOptionThatNobodyOpensSaysSo() = runComposeUiTest {
        profile(designs = arrayOf(profile, prompt))
        tap("Write to us")
        tap("Problem: ${Texts.Dashboard.linkFailed}")
        onNodeWithText("Problem", substring = true).assertDoesNotExist()
    }

    @Test
    fun whatFailedIsSaidUntilItIsSeen() = runComposeUiTest {
        profile(designs = arrayOf(profile, prompt))
        tap("My data")
        tap("Problem: ${Texts.Profile.Options.exportFailed}")
        onNodeWithText("Problem", substring = true).assertDoesNotExist()
    }

    @Test
    fun deletesTheAccountConfirmingWhoTheyAre() = runComposeUiTest {
        // While deleting, the wait is the project's startup screen too.
        profile(designs = arrayOf(profile, prompt, StartupDesign { state, _ -> BasicText("Wait: ${state.message}") }))
        tap("Delete")
        assertEquals(0, accounts.asked)
        tap("Yes, delete")
        tap("Wrong")
        waitUntil { (prompts.last() as? ProfilePrompt.ConfirmIdentity)?.error != null }
        assertTrue(!accounts.deleted)
        tap("Right")
        waitUntil { accounts.deleted }
        see("Wait: ${Texts.Profile.Delete.working}")
    }

    @Test
    fun changingTheirMindDeletesNothing() = runComposeUiTest {
        profile(designs = arrayOf(profile, prompt))
        tap("Delete")
        tap("Yes, delete")
        tap("Never mind")
        onNodeWithText("Right").assertDoesNotExist()
        assertTrue(!accounts.deleted)
    }

    @Test
    fun theDesignKnowsWhatTheySignedInWith() = runComposeUiTest {
        accounts.provider = "google.com"
        profile(designs = arrayOf(profile, prompt))
        tap("Delete")
        tap("Yes, delete")
        see("Right")
        assertEquals(IdentityMethod.Google, (prompts.last() as ProfilePrompt.ConfirmIdentity).method)
    }

    @Test
    fun theBasesPromptsDeleteTheAccountToo() = runComposeUiTest {
        profile(designs = arrayOf(profile))
        tap("Delete")
        onAllNodesWithText(Texts.Profile.Delete.confirm).fetchSemanticsNodes().single()
        onNodeWithText(Texts.Profile.Delete.confirm).performClick()
        see(Texts.Profile.Reauth.password)
        assertTrue(!accounts.deleted)
    }

    @Test
    fun withoutASessionAProjectsScreenInvitesToSignIn() = runComposeUiTest {
        var signIns = 0
        val guest = GuestProfileDesign { state, actions ->
            Column {
                BasicText("Saved ${state.savedCount}", Modifier.clickable { actions.onSaved?.invoke() })
                BasicText("Enter", Modifier.clickable(onClick = actions.onSignIn))
            }
        }
        profile(user = null, designs = arrayOf(guest), onSignIn = { signIns++ })
        tap("Saved 1")
        tap("Enter")
        assertEquals(listOf("saved"), opened)
        assertEquals(1, signIns)
    }

    @Test
    fun withoutASessionTheBasesScreenInvitesToSignIn() = runComposeUiTest {
        profile(user = null)
        tap(Texts.Common.saved)
        assertEquals(listOf("saved"), opened)
    }

    @Test
    fun aProjectsSavedOpensAndRemoves() = runComposeUiTest {
        val own = SavedDesign { state, actions ->
            Column {
                state.items.forEach { item ->
                    BasicText("Open ${item.title}", Modifier.clickable { actions.onOpen(item) })
                    BasicText("Remove ${item.title}", Modifier.clickable { actions.onRemove(item) })
                }
                if (state.items.isEmpty()) BasicText("Nothing")
            }
        }
        design(own) { SavedScreen(onBack = {}, onOpen = { opened += it.action }, viewModel = SavedViewModel(saved)) }
        tap("Open Lesson")
        assertEquals(listOf("screen/a"), opened)
        tap("Remove Lesson")
        see("Nothing")
    }

    @Test
    fun aProjectsHiddenContentBringsSomeoneBack() = runComposeUiTest {
        val hidden = object : HiddenContent {
            override val hidden = MutableStateFlow(Hidden(authors = listOf(HiddenAuthor("zoe", "Zoe"))))
            override fun hide(author: HiddenAuthor) = Unit
            override fun hide(item: HiddenItem) = Unit
            override fun showAuthor(uid: String) {
                hidden.value = Hidden()
            }
            override fun showItem(path: String) = Unit
        }
        val own = HiddenContentDesign { state, actions ->
            Column {
                state.hidden.authors.forEach { BasicText("Show ${it.label}", Modifier.clickable { actions.onShowAuthor(it.uid) }) }
                if (state.hidden.isEmpty) BasicText("Nobody")
            }
        }
        design(own) { HiddenContentScreen(onBack = {}, viewModel = HiddenContentViewModel(hidden)) }
        tap("Show Zoe")
        see("Nobody")
    }

    @Test
    fun aProjectsWhatsNewKnowsWhenThereIsNothing() = runComposeUiTest {
        val own = WhatsNewDesign { state, _ -> BasicText(state.groups?.let { "News ${it.size}" } ?: "Loading") }
        design(own) { WhatsNewScreen(onBack = {}, onAction = {}, viewModel = WhatsNewViewModel(NoTips)) }
        see("News 0")
    }

    @Test
    fun aSettingIsChosenWithEitherScreen() {
        val own = ChoiceDesign { state, actions -> Column { state.options.forEach { BasicText("own ${it.title}", Modifier.clickable { actions.onChoose(it) }) } } }
        for (design in listOf(null, own)) runComposeUiTest {
            val chosen = mutableListOf<String>()
            val state = ChoiceState("size", "Size", "Of the text", listOf(ChoiceOption("small", "Small", selected = true), ChoiceOption("big", "Big")))
            design(*listOfNotNull(design).toTypedArray()) { ChoiceScreen(state, ChoiceActions(onChoose = { chosen += it.id }, onDone = {})) }
            if (design == null) onNodeWithTag("size.big").performClick() else onNodeWithText("own Big").performClick()
            assertEquals(listOf("big"), chosen)
        }
    }
}
