package dev.keel.foundation.network

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.js.Js

internal actual fun httpEngine(): HttpClientEngineFactory<*> = Js
