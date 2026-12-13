package com.example.familyos.domain

import kotlinx.coroutines.CancellationException

/**
 * Cancellation-safe replacement for Kotlin's [runCatching] inside `suspend` functions
 * and coroutine scopes. Always rethrows [CancellationException] so structured concurrency
 * and `withTimeout` cancellations propagate cleanly.
 */
inline fun <T> suspendRunCatching(block: () -> T): Result<T> =
  try {
    Result.success(block())
  } catch (e: CancellationException) {
    throw e
  } catch (e: Throwable) {
    Result.failure(e)
  }
