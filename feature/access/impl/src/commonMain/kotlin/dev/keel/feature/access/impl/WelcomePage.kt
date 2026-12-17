package dev.keel.feature.access.impl

import dev.keel.foundation.common.Texts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.keel.foundation.common.AppIdentity
import dev.keel.foundation.designsystem.component.KeelHeroGoldButton
import dev.keel.foundation.designsystem.component.LightStatusBarIcons
import dev.keel.foundation.designsystem.component.MOTIF_DOTS
import dev.keel.foundation.designsystem.component.heroMotif
import dev.keel.foundation.designsystem.layout.contentWidth
import dev.keel.foundation.designsystem.motion.appearIn
import dev.keel.foundation.designsystem.motion.rememberEntrance
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.onboarding.LocalStepFullScreen
import dev.keel.foundation.onboarding.LocalStepTop

/**
 * The welcome (see [WelcomeStep]): it fills the whole screen, over the brand color, greets by name and says
 * in one line what comes next. A single button: [onStart] continues with the missing steps.
 */
@Composable
internal fun WelcomePage(name: String, onStart: () -> Unit) {
    val colors = KeelTheme.colors
    val fullScreen by rememberUpdatedState(LocalStepFullScreen.current)
    DisposableEffect(Unit) {
        fullScreen(true)
        onDispose { fullScreen(false) }
    }
    val top = LocalStepTop.current
    val reveal = rememberEntrance(delayMs = 250L, durationMs = 1_000)
    LightStatusBarIcons(enabled = true)
    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(colors.brandDeep.color, colors.brand.color)))
            .heroMotif(MOTIF_DOTS, colors.brandAccent.color, reveal = { reveal })
            .windowInsetsPadding(WindowInsets.statusBars).navigationBarsPadding(),
    ) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).contentWidth().padding(horizontal = Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), content = top)
            Spacer(Modifier.height(Spacing.l))
            Text(Texts.Access.Welcome.eyebrow, style = KeelTheme.text.eyebrow, color = colors.brandAccent.color, modifier = Modifier.appearIn(0))
            Text(
                if (name.isNotBlank()) Texts.Access.Welcome.hello(name = name, app = AppIdentity.NAME) else Texts.Access.Welcome.helloNoName(app = AppIdentity.NAME),
                style = KeelTheme.typography.headlineMedium,
                color = colors.onBrand.color,
                modifier = Modifier.appearIn(1),
            )
            Text(
                Texts.Access.Welcome.detail,
                style = KeelTheme.typography.bodyLarge,
                color = colors.onBrand.color.copy(alpha = 0.78f),
                modifier = Modifier.appearIn(2),
            )
        }
        Column(Modifier.contentWidth().padding(Spacing.l)) {
            KeelHeroGoldButton(Texts.Access.Welcome.start, onStart, Modifier.fillMaxWidth().appearIn(3).testTag("welcome.start"))
        }
    }
}
