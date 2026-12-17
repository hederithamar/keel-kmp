package dev.keel.foundation.dashboard

import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DashboardLayoutCacheTest {
    @Test
    fun aLayoutFromAnOlderBuildIsNotUsed() {
        val settings = MapSettings()
        SettingsDashboardLayoutCache(settings).apply { appBuild = 5 }.write("home", "viejo")
        assertEquals("viejo", SettingsDashboardLayoutCache(settings).apply { appBuild = 5 }.read("home"))
        // A newer build uses its bundled layout, not what the previous one saved.
        assertNull(SettingsDashboardLayoutCache(settings).apply { appBuild = 6 }.read("home"))
        // What was saved before the build was recorded does not count either.
        settings.putString("dashboard.layout.catalogo", "sin build")
        assertNull(SettingsDashboardLayoutCache(settings).apply { appBuild = 1 }.read("catalogo"))
    }
}
