package dev.keel.foundation.data.cache

import com.russhwolf.settings.Settings
import dev.zacsweers.metro.Inject
import kotlin.time.Duration
import kotlinx.serialization.KSerializer

/** Makes [CachedResource]s, so a feature does not have to touch `Settings` itself. */
@Inject
class CachedResources(private val settings: Settings) {
    /** Stored on the phone: when the app opens, the latest value is there. */
    fun <T> create(name: String, serializer: KSerializer<T>, fresh: Duration, fetch: suspend (key: String) -> T?): CachedResource<T> =
        CachedResource(name, serializer, settings, fresh, fetch = fetch)

    /** In memory only, for what should not stay on the phone (other people's names). */
    fun <T> inMemory(name: String, serializer: KSerializer<T>, fresh: Duration, fetch: suspend (key: String) -> T?): CachedResource<T> =
        CachedResource(name, serializer, settings = null, fresh, fetch = fetch)
}
