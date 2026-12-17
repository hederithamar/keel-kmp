package dev.keel.foundation.domain

/**
 * What is stored on the phone by key (preferences, what is pending upload, what was last opened): it does not leave the
 * phone. Features ask for it here and not with the storage SDK (multiplatform-settings), which lives in
 * foundation:data: that way the SDK can be swapped without touching them. Each feature names its keys with its prefix
 * ("orders.filter").
 */
interface DeviceStore {
    fun getStringOrNull(key: String): String?
    fun getString(key: String, default: String): String = getStringOrNull(key) ?: default
    fun putString(key: String, value: String)

    fun getBoolean(key: String, default: Boolean): Boolean
    fun putBoolean(key: String, value: Boolean)

    fun getInt(key: String, default: Int): Int
    fun putInt(key: String, value: Int)

    fun getFloat(key: String, default: Float): Float
    fun putFloat(key: String, value: Float)

    /** For what does not fit in a Float (e.g. the second where audio was left off). */
    fun getDoubleOrNull(key: String): Double?
    fun putDouble(key: String, value: Double)

    fun remove(key: String)
}
