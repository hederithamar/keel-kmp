package dev.keel.foundation.data

import com.russhwolf.settings.MapSettings
import dev.keel.foundation.common.DebugOverrides
import dev.keel.foundation.data.repository.SettingsFeatureFlags
import dev.keel.foundation.domain.FeatureFlag
import dev.keel.foundation.domain.RemoteFlags
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FeatureFlagsTest {
    private val on = FeatureFlag("a", "A", default = true)
    private val off = FeatureFlag("b", "B", default = false)
    private val settings = MapSettings()

    @AfterTest fun reset() {
        DebugOverrides.enabled = false
    }

    @Test
    fun withoutChangesEachFlagIsItsDefault() {
        DebugOverrides.enabled = true
        val flags = SettingsFeatureFlags(settings, setOf(on, off))
        assertTrue(flags.isOn(on))
        assertFalse(flags.isOn(off))
        assertTrue(flags.overrides.value.isEmpty())
    }

    @Test
    fun aChangeIsKeptOnTheDevice() {
        DebugOverrides.enabled = true
        SettingsFeatureFlags(settings, setOf(on, off)).override(on, false)
        val later = SettingsFeatureFlags(settings, setOf(on, off))
        assertFalse(later.isOn(on))
        assertEquals(mapOf("a" to false), later.overrides.value)
    }

    @Test
    fun goingBackToTheDefaultRemovesTheChange() {
        DebugOverrides.enabled = true
        val flags = SettingsFeatureFlags(settings, setOf(on, off))
        flags.override(off, true)
        flags.override(off, false)
        flags.override(on, false)
        flags.override(on, null)
        assertTrue(flags.overrides.value.isEmpty())
        assertTrue(flags.isOn(on))
    }

    private class Server(vararg values: Pair<String, Boolean>) : RemoteFlags {
        override val values = MutableStateFlow(values.toMap())
        override suspend fun refresh() = Unit
    }

    @Test
    fun whatTheServerSaysWinsOverTheCodeAlsoInAStoreBuild() {
        val flags = SettingsFeatureFlags(settings, setOf(on, off), Server("a" to false, "b" to true))
        assertFalse(flags.isOn(on))
        assertTrue(flags.isOn(off))
    }

    @Test
    fun aChangeOnTheDeviceWinsOverTheServerOnlyInATestBuild() {
        DebugOverrides.enabled = true
        val server = Server("a" to false)
        SettingsFeatureFlags(settings, setOf(on), server).override(on, true)
        assertTrue(SettingsFeatureFlags(settings, setOf(on), server).isOn(on))
        DebugOverrides.enabled = false
        assertFalse(SettingsFeatureFlags(settings, setOf(on), server).isOn(on))
    }

    @Test
    fun goingBackToWhatTheServerSaysRemovesTheChange() {
        DebugOverrides.enabled = true
        val flags = SettingsFeatureFlags(settings, setOf(on), Server("a" to false))
        flags.override(on, true)
        flags.override(on, false)
        assertTrue(flags.overrides.value.isEmpty())
    }

    @Test
    fun aStoreBuildIgnoresWhatATestBuildLeftBehind() {
        DebugOverrides.enabled = true
        SettingsFeatureFlags(settings, setOf(on)).override(on, false)
        DebugOverrides.enabled = false
        assertTrue(SettingsFeatureFlags(settings, setOf(on)).isOn(on))
    }
}
