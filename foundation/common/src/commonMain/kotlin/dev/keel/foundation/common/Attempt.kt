package dev.keel.foundation.common

import kotlin.coroutines.cancellation.CancellationException

/**
 * Like `runCatching`, but lets cancellation through. `runCatching` also catches `CancellationException`: if the
 * screen closes mid-request, the cancelled coroutine would keep running and treat the cancellation as a
 * network failure (saving an error, showing "offline", retrying). In common code this one is always used.
 */
inline fun <T> attempt(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(e)
    }
