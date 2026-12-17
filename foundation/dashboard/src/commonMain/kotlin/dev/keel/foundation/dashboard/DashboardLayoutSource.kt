package dev.keel.foundation.dashboard

import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.content.HostedContent
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import kotlinx.coroutines.delay

/** Where a screen's JSON comes from. */
interface DashboardLayoutSource {
    suspend fun fetch(screenId: String): String
}

/**
 * `{baseUrl}screens/{screenId}.json` from the content server, via [HostedContent]: the saved copy while the
 * manifest says it has not changed, without requesting it again.
 */
class HostedDashboardLayoutSource(private val content: HostedContent) : DashboardLayoutSource {
    override suspend fun fetch(screenId: String): String =
        content.get(path(screenId)) ?: throw NoSuchElementException("No layout for '$screenId'")

    companion object {
        fun path(screenId: String) = "screens/$screenId.json"
    }
}

/**
 * Simulates the server by returning each feature's bundled layout, with a delay so that the skeletons are visible.
 * It is used while there is no `keel.layouts.baseUrl`.
 */
class MockDashboardLayoutSource(
    private val definitions: Set<DashboardDefinition>,
) : DashboardLayoutSource {
    override suspend fun fetch(screenId: String): String {
        delay(700)
        return definitions.firstOrNull { it.screenId == screenId }?.fallback
            ?: throw NoSuchElementException("No layout for '$screenId'")
    }
}

/** With `AppConfig.layoutsBaseUrl` the layouts come from the server; without it, from the mock. */
@BindingContainer
@ContributesTo(AppScope::class)
object DashboardSourceBindings {
    @Provides
    fun provideDashboardLayoutSource(
        config: AppConfig,
        definitions: Set<DashboardDefinition>,
        content: HostedContent,
    ): DashboardLayoutSource =
        if (config.layoutsBaseUrl != null) HostedDashboardLayoutSource(content) else MockDashboardLayoutSource(definitions)
}
