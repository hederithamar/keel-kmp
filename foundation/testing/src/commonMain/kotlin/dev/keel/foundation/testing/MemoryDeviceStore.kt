package dev.keel.foundation.testing

import dev.keel.foundation.domain.DeviceStore

/** An in-memory [DeviceStore]: what the test stores reads back the same, without touching the phone. */
class MemoryDeviceStore : DeviceStore {
    val values = mutableMapOf<String, Any>()

    override fun getStringOrNull(key: String): String? = values[key] as? String
    override fun putString(key: String, value: String) { values[key] = value }
    override fun getBoolean(key: String, default: Boolean): Boolean = values[key] as? Boolean ?: default
    override fun putBoolean(key: String, value: Boolean) { values[key] = value }
    override fun getInt(key: String, default: Int): Int = values[key] as? Int ?: default
    override fun putInt(key: String, value: Int) { values[key] = value }
    override fun getFloat(key: String, default: Float): Float = values[key] as? Float ?: default
    override fun putFloat(key: String, value: Float) { values[key] = value }
    override fun getDoubleOrNull(key: String): Double? = values[key] as? Double
    override fun putDouble(key: String, value: Double) { values[key] = value }
    override fun remove(key: String) { values.remove(key) }
}
