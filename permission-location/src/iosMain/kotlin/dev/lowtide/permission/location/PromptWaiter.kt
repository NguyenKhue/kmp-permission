package dev.lowtide.permission.location

import kotlin.time.Duration
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
 * A wait has no "no prompt appeared" timeout by default. On iOS 27.2 the first location alert does
 * not resign the app at all (checked on the simulator), so a timer cannot tell "no prompt" from
 * "the user is still reading it", and it returned `NotDetermined` while the alert was on screen.
 * The cases where no prompt shows are ruled out before the request instead: the app not active, a
 * status other than `notDetermined`, a missing Info.plist key. Cancelling the caller still frees
 * it.
 *
 * The Always upgrade is the exception, and that is what [await]'s [noPromptLimit] is for: iOS may
 * ignore that request, and then no event ever arrives. With a limit, a wait that saw no resign
 * within that time ends without knowing: iOS 27.2 and 27.3 resign the app for that prompt only when
 * it closes (checked on the simulator), so the user may still be reading it. A resign cancels the
 * limit and the wait goes on until the app is active again or the delegate reports a change.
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

    // The running "no resign arrived" timer, non-null only while a limit is armed.
    private var limit: Job? = null

    /**
     * Arms itself, calls [start] (the framework's request), and suspends until the prompt is over.
     *
     * [start] is called after the waiter is installed, so a framework that answers synchronously
     * cannot beat the continuation. Cancelling the caller disarms: the system prompt may still be
     * on screen, but nobody is waiting for it, and the answer is picked up by the next status
     * read.
     *
     * [noPromptLimit] is null for a prompt that is always shown once its preconditions hold; it
     * then keeps waiting as long as it takes. A non-null limit ends the wait when no
     * [onWillResignActive] arrived within that time, and [onWillResignActive] cancels it: from
     * then on only the app coming back or the delegate can end the wait. The timer runs on the
     * caller's coroutine clock, so a test with virtual time controls it exactly.
     */
    suspend fun await(noPromptLimit: Duration? = null, start: () -> Unit) {
        resigned = false
        try {
            coroutineScope {
                suspendCancellableCoroutine<Unit> { continuation ->
                    waiter = continuation
                    continuation.invokeOnCancellation {
                        if (waiter === continuation) waiter = null
                    }
                    if (noPromptLimit != null) {
                        limit = launch {
                            delay(noPromptLimit.inWholeMilliseconds)
                            finish()
                        }
                    }
                    start()
                }
            }
        } finally {
            limit?.cancel()
            limit = null
            waiter = null
            resigned = false
        }
    }

    /** The delegate's answer: a status other than `notDetermined` means the prompt is over. */
    fun onAuthorizationChanged(determined: Boolean) {
        if (determined) finish()
    }

    /**
     * The app is leaving the foreground while the prompt is up.
     *
     * A resign also proves the prompt was shown, so it cancels [await]'s no-prompt limit: the
     * remaining ways out are the app coming back and the delegate reporting a change.
     */
    fun onWillResignActive() {
        if (waiter == null) return
        resigned = true
        limit?.cancel()
        limit = null
    }

    /**
     * The app is active again: if it resigned while waiting, the prompt may have closed without
     * the status changing, so the wait ends and the caller re-reads.
     */
    fun onDidBecomeActive() {
        if (resigned) finish()
    }

    private fun finish() {
        limit?.cancel()
        limit = null
        val continuation = waiter ?: return
        waiter = null
        if (continuation.isActive) continuation.resume(Unit)
    }
}
