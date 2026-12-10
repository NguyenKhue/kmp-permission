package dev.lowtide.permission.location

import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Decides when a location prompt is over, from the events iOS gives us.
 *
 * CoreLocation has no completion handler: it calls its delegate only when the authorization
 * *changes*. Answering the prompt always changes it (Allow Once, While Using and Don't Allow all
 * leave `notDetermined`), so the delegate is the signal. The one other way out is the app going to
 * the background with the prompt up and coming back: then [onDidBecomeActive] after
 * [onWillResignActive] ends the wait and the caller re-reads whatever the status is.
 *
 * There is deliberately no "no prompt appeared" timeout. On iOS 27.2 the location alert does not
 * resign the app at all (checked on the simulator), so a timer cannot tell "no prompt" from "the
 * user is still reading it", and it returned `NotDetermined` while the alert was on screen. The
 * cases where no prompt shows are ruled out before the request instead: the app not active, a
 * status other than `notDetermined`, a missing Info.plist key. Cancelling the caller still frees
 * it.
 *
 * It is plain Kotlin so the tests can feed it events without a location manager. It holds no
 * lock: [await] runs on the main dispatcher, the delegate is called on the main run loop (the
 * manager is created there) and the observers use the main queue, so every event arrives on the
 * main thread. Events outside [await] are ignored, and a second resume is never attempted.
 */
internal class PromptWaiter {

    // Non-null exactly while a prompt is being awaited: that is also the "armed" flag.
    private var waiter: CancellableContinuation<Unit>? = null
    private var resigned = false

    /**
     * Arms itself, calls [start] (the framework's request), and suspends until the prompt is over.
     *
     * [start] is called after the waiter is installed, so a framework that answers synchronously
     * cannot beat the continuation. Cancelling the caller disarms: the system prompt may still be
     * on screen, but nobody is waiting for it, and the answer is picked up by the next status
     * read.
     */
    suspend fun await(start: () -> Unit) {
        resigned = false
        try {
            suspendCancellableCoroutine<Unit> { continuation ->
                waiter = continuation
                continuation.invokeOnCancellation {
                    if (waiter === continuation) waiter = null
                }
                start()
            }
        } finally {
            waiter = null
            resigned = false
        }
    }

    /** The delegate's answer: a status other than `notDetermined` means the prompt is over. */
    fun onAuthorizationChanged(determined: Boolean) {
        if (determined) finish()
    }

    /** The app is leaving the foreground while the prompt is up. */
    fun onWillResignActive() {
        if (waiter == null) return
        resigned = true
    }

    /**
     * The app is active again: if it resigned while waiting, the prompt may have closed without
     * the status changing, so the wait ends and the caller re-reads.
     */
    fun onDidBecomeActive() {
        if (resigned) finish()
    }

    private fun finish() {
        val continuation = waiter ?: return
        waiter = null
        if (continuation.isActive) continuation.resume(Unit)
    }
}
