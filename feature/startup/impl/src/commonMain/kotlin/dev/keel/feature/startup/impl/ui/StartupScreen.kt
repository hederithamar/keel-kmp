package dev.keel.feature.startup.impl.ui

import dev.keel.foundation.common.Texts
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.keel.foundation.designsystem.component.KeelBrandSplash
import dev.keel.foundation.designsystem.component.KeelButton
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.theme.KeelDarkTheme
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.startup.InitPhase
import dev.keel.foundation.navigation.screenDesign
import dev.keel.feature.startup.api.StartupActions
import dev.keel.feature.startup.api.StartupDesign
import dev.keel.feature.startup.api.StartupState
import dev.keel.feature.startup.impl.presentation.StartupEffect
import dev.keel.feature.startup.impl.presentation.StartupIntent
import dev.keel.feature.startup.impl.presentation.StartupUiState
import dev.keel.feature.startup.impl.presentation.StartupViewModel
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable
internal fun StartupScreen(
    onFinish: (loggedIn: Boolean) -> Unit,
    viewModel: StartupViewModel = metroViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnFinished by rememberUpdatedState(onFinish)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is StartupEffect.Finished -> currentOnFinished(effect.loggedIn)
            }
        }
    }
    val failed = state.failed
    val shown = state.toStartupState()
    val actions = StartupActions(onRetry = if (failed != null) ({ viewModel.onIntent(StartupIntent.Retry) }) else null)
    val design = screenDesign<StartupDesign>()
    if (design != null) design.Content(shown, actions) else StartupContent(shown, actions)
}

internal fun StartupUiState.toStartupState() = StartupState(
    message = failed?.let { Texts.Startup.failed(what = it.joinToString()) }
        // Only the phase, stable: each step's name changed so fast that the texts overlapped.
        ?: when (phase) {
            InitPhase.AppLaunch -> Texts.Startup.starting
            InitPhase.PostAuth -> Texts.Startup.preparing
        },
    progress = progress,
    failed = failed != null,
)

/**
 * The base's brand splash (design system › Logo): the logo with its loading light over `brand`, identical to the system's startup
 * so the handover goes unnoticed, and the phase below. If something fails, the reason and "Retry". A project can bring its
 * own (`StartupDesign`).
 */
@Composable
internal fun StartupContent(state: StartupState, actions: StartupActions) {
    KeelBrandSplash(
        loading = !state.failed,
        label = state.message.takeIf { !state.failed },
        below = actions.onRetry?.let { onRetry ->
            {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = state.message,
                        style = KeelTheme.typography.bodyMedium,
                        color = KeelTheme.colors.onBrand.color,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(Spacing.m))
                    // On top of the brand: button in brand-accent (the brand's accent).
                    KeelDarkTheme {
                        KeelButton(model = ButtonModel(text = Texts.Common.retry, fullWidth = false), onClick = onRetry)
                    }
                }
            }
        },
    )
}
