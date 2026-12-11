package dev.lowtide.permission.bluetooth

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Decides when a Bluetooth prompt is over, from the status rather than a completion handler.
 *
 * `CBCentralManager` answers a prompt through `centralManagerDidUpdateState`, but that callback is
 * not guaranteed to fire again once the user has answered (Calf hits the same thing), and the
 * authorization is a process value the delegate callback reads anyway. So a wait ends the moment
 * `CBManager.authorization` leaves `notDetermined`, checked both when the delegate reports an
 * update ([onEvent]) and every [interval] as a fallback. There is no timeout: the prompt always
 * shows while authorization is undetermined and the purpose string is present.
 *
 * It is plain Kotlin so a test can drive it with a lambda on virtual time. [await] runs on the main
 * dispatcher, the delegate is called on the main run loop (the manager is created there), so every
 * event arrives on the main thread; a second resume is never attempted, and cancelling the caller
 * disarms the wait.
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
     * [start] is called after the waiter is installed, so a framework that reports synchronously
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
                // The poll is only a fallback for a callback that never comes; once the wait is
                // over it must not keep the caller (or a test) waiting for the next tick.
                poll.cancel()
                waiter = null
            }
        }
    }

    /** The delegate's nudge: the status may have changed, so check it without waiting a tick. */
    fun onEvent() {
        if (isDetermined()) finish()
    }

    private fun finish() {
        val continuation = waiter ?: return
        waiter = null
        if (continuation.isActive) continuation.resume(Unit)
    }
}
