package dev.keel.feature.profile.impl.ui

import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.motion.appearIn
import dev.keel.foundation.designsystem.component.KeelListRow
import dev.keel.foundation.designsystem.layout.contentWidth
import androidx.compose.foundation.background
import dev.keel.foundation.designsystem.component.KeelIcons
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.component.KeelButton
import dev.keel.foundation.designsystem.component.KeelCard
import dev.keel.foundation.designsystem.component.KeelHighlight
import dev.keel.foundation.designsystem.component.KeelTopBar
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.model.ButtonStyle
import dev.keel.foundation.designsystem.model.CardModel
import dev.keel.foundation.designsystem.model.HighlightModel
import dev.keel.foundation.designsystem.model.TopBarModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.keel.feature.profile.api.GuestProfileActions
import dev.keel.feature.profile.api.GuestProfileState

/** The base's Profile without a session (guest mode): what is gained with an account. A project can bring its own (`GuestProfileDesign`). */
@Composable
internal fun GuestProfile(state: GuestProfileState, actions: GuestProfileActions) {
    Scaffold(
        topBar = { KeelTopBar(TopBarModel(title = Texts.Profile.accountTitle, showBack = true), onBack = actions.onBack) },
        containerColor = KeelTheme.colors.background.color,
    ) { padding ->
        // With scroll: with all the sections it does not fit on a phone.
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).contentWidth().padding(Spacing.m),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.l),
        ) {
            // Saved also works without a session (what is saved is added on signing in): it goes before what is gained with one.
            val saved: (@Composable () -> Unit)? = actions.onSaved?.let { { SavedGroup(state.savedCount, it) } }
            Guest(actions.onSignIn, actions.onRegister, saved)
        }
    }
}

/** "What is yours": Saved, with how many things they have. */
@Composable
private fun SavedGroup(savedCount: Int, onOpen: () -> Unit) {
    Group(Texts.Profile.yours) {
        KeelListRow(
            title = Texts.Common.saved,
            subtitle = Texts.Profile.Saved.rowSummary(savedCount),
            icon = KeelIcons.named("bookmark"),
            showChevron = true,
            onClick = onOpen,
        )
    }
}

@Composable
private fun Group(title: String, index: Int = 1, content: @Composable () -> Unit) {
    val colors = KeelTheme.colors
    Column(Modifier.appearIn(index), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text(title.uppercase(), style = KeelTheme.text.eyebrow, color = colors.textAccent.color, modifier = Modifier.padding(start = Spacing.xs))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(KeelTheme.shapes.large.dp)).background(colors.surface.color)) { content() }
    }
}

@Composable
private fun Guest(onSignIn: () -> Unit, onRegister: () -> Unit, saved: (@Composable () -> Unit)?) {
    val colors = KeelTheme.colors
    Column(
        modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        saved?.let {
            // What is saved as a guest is the only "yours" without an account: it goes before what is gained with one.
            it()
            Spacer(Modifier.height(Spacing.s))
        }
        KeelHighlight(
            HighlightModel(
                eyebrow = Texts.Profile.Guest.eyebrow,
                text = Texts.Profile.Guest.text,
            ),
        )
        KeelCard(CardModel(title = Texts.Profile.Guest.branchTitle, subtitle = Texts.Profile.Guest.branchText))
        KeelCard(CardModel(title = Texts.Profile.Guest.saveTitle, subtitle = Texts.Profile.Guest.saveText))
        KeelCard(CardModel(title = Texts.Profile.Guest.groupsTitle, subtitle = Texts.Profile.Guest.groupsText))
        Spacer(Modifier.height(Spacing.s))
        KeelButton(model = ButtonModel(text = Texts.Profile.Guest.signIn), onClick = onSignIn)
        KeelButton(model = ButtonModel(text = Texts.Profile.Guest.createAccount, style = ButtonStyle.Secondary), onClick = onRegister)
        Text(
            Texts.Profile.Guest.footnote,
            style = KeelTheme.typography.bodySmall,
            color = colors.textSecondary.color,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
