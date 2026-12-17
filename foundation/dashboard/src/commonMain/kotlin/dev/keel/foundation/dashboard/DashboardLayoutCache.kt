package dev.keel.foundation.dashboard

import dev.keel.foundation.common.AppVersion
import com.russhwolf.settings.Settings
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject

/**
 * The last layout that arrived correctly from the server, per screen. With it the app starts offline showing what
 * the user last saw, before falling back to the bundled layout. What an earlier build saved no longer counts: this
 * build's bundled layout is newer (if the server asks for a newer version, the app used to stay with the old one).
 */
interface DashboardLayoutCache {
    fun read(screenId: String): String?
    fun write(screenId: String, raw: String)
}

@Inject
@ContributesBinding(AppScope::class)
class SettingsDashboardLayoutCache(private val settings: Settings) : DashboardLayoutCache {
    /** This build's number (tests set another). */
    internal var appBuild: Int = AppVersion.build

    override fun read(screenId: String): String? =
        settings.getStringOrNull(key(screenId))?.takeIf { settings.getInt(buildKey(screenId), 0) >= appBuild }

    override fun write(screenId: String, raw: String) {
        settings.putString(key(screenId), raw)
        settings.putInt(buildKey(screenId), appBuild)
    }

    private fun key(screenId: String) = "dashboard.layout.$screenId"
    private fun buildKey(screenId: String) = "dashboard.layout.build.$screenId"
}
