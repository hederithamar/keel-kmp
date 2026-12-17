package dev.keel.feature.profile.impl.debug

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import dev.keel.foundation.common.AppIdentity
import dev.keel.foundation.common.DebugOverrides
import dev.keel.foundation.designsystem.catalog.KeelCatalog
import dev.keel.foundation.designsystem.catalog.KeelCatalogList
import dev.keel.foundation.designsystem.component.KeelButton
import dev.keel.foundation.designsystem.component.KeelDivider
import dev.keel.foundation.designsystem.component.KeelEyebrow
import dev.keel.foundation.designsystem.component.KeelListRow
import dev.keel.foundation.designsystem.component.KeelPanel
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.model.ButtonStyle
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.domain.DebugBackend
import dev.keel.foundation.domain.FeatureFlag
import dev.keel.foundation.domain.FeatureFlags
import dev.keel.foundation.onboarding.OnboardingStep
import dev.keel.foundation.onboarding.ProfileShortcut
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding

/**
 * Profile › Debug, **only in test versions** ([DebugOverrides.enabled]): the feature flags, what can
 * be simulated and the component catalog. Its texts are not translated: whoever uses the app does not see this.
 *
 * To add something here: a flag is contributed to the graph (`FeatureFlag`, it shows up on its own); a new simulation is a field
 * in [DebugOverrides] and its row in [Simulations].
 */
@Inject
@ContributesIntoSet(AppScope::class, binding = binding<OnboardingStep>())
class DebugStep(private val flags: FeatureFlags, private val backend: DebugBackend) : OnboardingStep {
    override val id = "debug"
    override val order = 99
    override val available: Boolean get() = DebugOverrides.enabled

    override suspend fun isDone(seen: Set<String>) = true

    override suspend fun profileShortcut(): ProfileShortcut {
        val changed = flags.overrides.value.size
        return ProfileShortcut(title = "Debug", value = changedLabel(changed), icon = "sliders", chosen = changed > 0)
    }

    @Composable
    override fun Content(onDone: () -> Unit) {
        var catalog by remember { mutableStateOf(false) }
        Column(Modifier.fillMaxSize().testTag("debug")) {
            if (catalog) {
                KeelCatalogList(Modifier.weight(1f))
                KeelButton(ButtonModel("Back to debug", style = ButtonStyle.Secondary), onClick = { catalog = false }, modifier = Modifier.padding(Spacing.m))
                return@Column
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.m, vertical = Spacing.s),
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                Text("Debug", style = KeelTheme.typography.headlineMedium, color = KeelTheme.colors.textPrimary.color)
                Text(
                    "Only shown in test builds of ${AppIdentity.NAME}.",
                    style = KeelTheme.typography.bodyLarge,
                    color = KeelTheme.colors.textSecondary.color,
                )
                KeelEyebrow("Feature flags")
                Flags(flags)
                KeelEyebrow("Server")
                Backend(backend)
                KeelEyebrow("Simulate (until the app is closed)")
                Simulations()
                KeelEyebrow("Design")
                KeelPanel(modifier = Modifier.fillMaxWidth()) {
                    KeelListRow(
                        title = "Components",
                        subtitle = "${KeelCatalog.size} samples with this project's theme",
                        showChevron = true,
                        onClick = { catalog = true },
                        contentPadding = RowPadding,
                    )
                }
            }
            KeelButton(ButtonModel("Done"), onClick = onDone, modifier = Modifier.padding(Spacing.m))
        }
    }
}

/** Each feature flag with its value; the one that differs from the store says so and can be reverted by tapping the row. */
@Composable
private fun Flags(flags: FeatureFlags) {
    val changes by flags.overrides.collectAsState()
    val remote by flags.remote.collectAsState()
    KeelPanel(modifier = Modifier.fillMaxWidth()) {
        flags.all.forEachIndexed { i, flag ->
            if (i > 0) KeelDivider()
            val on = changes[flag.id] ?: remote[flag.id] ?: flag.default
            Toggle(
                title = flag.title,
                subtitle = flagNote(flag, changed = flag.id in changes, remote = remote[flag.id]),
                on = on,
                tag = "flag-${flag.id}",
                onChange = { flags.override(flag, it) },
            )
        }
    }
}

/** What the app runs against: this version's server or the demo one. It applies on reopening. */
@Composable
private fun Backend(backend: DebugBackend) {
    var demo by remember { mutableStateOf(backend.demoNext) }
    KeelPanel(modifier = Modifier.fillMaxWidth()) {
        Toggle(
            title = "Demo backend",
            subtitle = backendNote(hasServer = backend.hasServer, demoNow = backend.demoNow, demoNext = demo),
            on = demo,
            tag = "demo-backend",
            enabled = backend.hasServer,
        ) {
            backend.useDemo(it)
            demo = backend.demoNext
        }
    }
}

/** What startup can also ask for with `keel.debug.*`, at hand. It is not saved: it goes back to normal on closing. */
@Composable
private fun Simulations() {
    var offline by remember { mutableStateOf(DebugOverrides.offline) }
    var noTips by remember { mutableStateOf(DebugOverrides.noTips) }
    KeelPanel(modifier = Modifier.fillMaxWidth()) {
        Toggle("Offline", "Every request fails as in airplane mode.", offline, "simulate-offline") {
            offline = it
            DebugOverrides.offline = it
        }
        KeelDivider()
        Toggle("No news", "What's new and the tour over home do not appear.", noTips, "simular-sin-novedades") {
            noTips = it
            DebugOverrides.noTips = it
        }
    }
}

@Composable
private fun Toggle(title: String, subtitle: String?, on: Boolean, tag: String, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    val colors = KeelTheme.colors
    KeelListRow(
        title = title,
        subtitle = subtitle,
        onClick = if (enabled) ({ onChange(!on) }) else null,
        contentPadding = RowPadding,
        modifier = Modifier.testTag(tag),
        trailing = {
            Switch(
                checked = on,
                enabled = enabled,
                onCheckedChange = onChange,
                colors = SwitchDefaults.colors(checkedTrackColor = colors.actionPrimary.color, uncheckedBorderColor = colors.border.color),
            )
        },
    )
}

/** What to say about a feature flag: whether you changed it here, and whether what applies in the store is decided by the server ([remote]). */
internal fun flagNote(flag: FeatureFlag, changed: Boolean, remote: Boolean? = null): String? {
    val inStore = if (remote ?: flag.default) "on" else "off"
    return when {
        changed && remote != null -> "Changed · the server has it $inStore"
        changed -> "Changed · in the store it is $inStore"
        remote != null -> "The server decides"
        else -> null
    }
}

/** What to say about the backend: what it uses now and, if it was just changed, that the app must be reopened. */
internal fun backendNote(hasServer: Boolean, demoNow: Boolean, demoNext: Boolean): String = when {
    !hasServer -> "This build has no server keys: it always uses the demo one."
    demoNext != demoNow -> "Close the app and open it again for the change to apply. Your session will be closed."
    demoNow -> "Everything lives in the device memory; nothing reaches the server."
    else -> "Uses this build's server. Turn it on to test without network or accounts."
}

internal fun changedLabel(changed: Int): String = when (changed) {
    0 -> "Everything as in the store"
    1 -> "1 flag changed"
    else -> "$changed flags changed"
}

private val RowPadding = PaddingValues(vertical = Spacing.s)
