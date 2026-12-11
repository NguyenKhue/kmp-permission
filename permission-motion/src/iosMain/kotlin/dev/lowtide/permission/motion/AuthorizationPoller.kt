package dev.lowtide.permission.motion

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Decides when a motion prompt is over, from the status rather than a completion handler.
 *
 * `queryActivityStartingFromDate` has a handler, but it reports the query, not the authorization:
 * it can arrive before the user has answered, or after the app has been resumed. So a wait ends the
 * moment `CMMotionActivityManager.authorizationStatus()` leaves `notDetermined`, checked both when
 * the query's handler fires ([onEvent]) and every [interval] as a fallback. There is no timeout: the
 * prompt always shows while authorization is undetermined and the purpose string is present.
 *
 * It is plain Kotlin so a test can drive it with a lambda on virtual time. [await] runs on the main
 * dispatcher and the query uses the main queue, so every event arrives on the main thread; a second
 * resume is never attempted, and cancelling the caller disarms the wait.
 */
internal class AuthorizationPoller(
    private val interval: Duration = 500.milliseconds,
    private val isDetermined: () -> Boolean,
) {

    // Non-null exactly while a prompt is being awaited: that is also the "armed" flag.
    private var waiter: CancellableContinuation<Unit>? = null

    /**
     * Arms itself, calls [start] (the framework's request), and suspends until [isDetermined].
     *
     * [start] is called after the waiter is installed, so a framework that answers synchronously
     * cannot beat the continuation. Cancelling the caller disarms: the system prompt may still be
     * on screen, but nobody is waiting for it, and the answer is picked up by the next status read.
     */
    suspend fun await(start: () -> Unit) {
        coroutineScope {
            val poll = launch {
                while (!isDetermined()) delay(interval.inWholeMilliseconds)
                finish()
            }
            try {
                suspendCancellableCoroutine<Unit> { continuation ->
                    waiter = continuation
                    continuation.invokeOnCancellation {
                        if (waiter === continuation) waiter = null
                    }
                    start()
                }
            } finally {
                // The poll is only a fallback for a handler that reports late or not at all; once
                // the wait is over it must not keep the caller (or a test) waiting for the tick.
                poll.cancel()
                waiter = null
            }
        }
    }

    /** The query handler's nudge: the status may have changed, so check it without waiting a tick. */
    fun onEvent() {
        if (isDetermined()) finish()
    }

    private fun finish() {
        val continuation = waiter ?: return
        waiter = null
        if (continuation.isActive) continuation.resume(Unit)
    }
}
