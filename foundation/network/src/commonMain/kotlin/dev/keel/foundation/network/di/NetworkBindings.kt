package dev.keel.foundation.network.di

import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.network.createHttpClient
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient

/** It joins the app graph on its own by being on the classpath; nobody has to register it. */
@BindingContainer
@ContributesTo(AppScope::class)
object NetworkBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun provideHttpClient(config: AppConfig): HttpClient = createHttpClient(config)
}
