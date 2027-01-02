package dev.keel.foundation.domain

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/** [block] for each one, [atOnce] at a time and in order: for one request per place without opening hundreds together. */
suspend fun <T, R> List<T>.mapAtOnce(atOnce: Int = 8, block: suspend (T) -> R): List<R> =
    chunked(atOnce).flatMap { some -> coroutineScope { some.map { async { block(it) } }.awaitAll() } }
