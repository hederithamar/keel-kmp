package dev.keel.foundation.data.local

import dev.keel.foundation.domain.DeviceStore
import com.russhwolf.settings.Settings
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject

/** [DeviceStore] backed by multiplatform-settings (the same device preferences as the rest of foundation:data). */
@Inject
@ContributesBinding(AppScope::class)
class SettingsDeviceStore(private val settings: Settings) : DeviceStore {
    override fun getStringOrNull(key: String): String? = settings.getStringOrNull(key)
    override fun putString(key: String, value: String) = settings.putString(key, value)
    override fun getBoolean(key: String, default: Boolean): Boolean = settings.getBoolean(key, default)
    override fun putBoolean(key: String, value: Boolean) = settings.putBoolean(key, value)
    override fun getInt(key: String, default: Int): Int = settings.getInt(key, default)
    override fun putInt(key: String, value: Int) = settings.putInt(key, value)
    override fun getFloat(key: String, default: Float): Float = settings.getFloat(key, default)
    override fun putFloat(key: String, value: Float) = settings.putFloat(key, value)
    override fun getDoubleOrNull(key: String): Double? = settings.getDoubleOrNull(key)
    override fun putDouble(key: String, value: Double) = settings.putDouble(key, value)
    override fun remove(key: String) = settings.remove(key)
}
