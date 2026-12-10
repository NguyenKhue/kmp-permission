package dev.lowtide.permission.location

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

/**
 * [PromptWaiter] against the events a location prompt really produces, on virtual time: the status
 * change, the app coming back, a long silence while the user reads, and a cancel in the middle.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PromptWaiterTest {

    @Test
    fun changed_finishes() = runTest {
        val waiter = PromptWaiter()
        val job = launch { waiter.await { } }
        runCurrent()

        waiter.onAuthorizationChanged(determined = true)
        advanceUntilIdle()

        assertTrue(job.isCompleted)
    }

    @Test
    fun not_determined_change_is_ignored() = runTest {
        val waiter = PromptWaiter()
        val job = launch { waiter.await { } }
        runCurrent()

        // A callback that still says notDetermined is the manager being created, not an answer.
        waiter.onAuthorizationChanged(determined = false)
        advanceTimeBy(2.seconds)
        runCurrent()
        assertFalse(job.isCompleted)

        waiter.onAuthorizationChanged(determined = true)
        advanceUntilIdle()
        assertTrue(job.isCompleted)
    }

    @Test
    fun active_again_after_resign_finishes() = runTest {
        val waiter = PromptWaiter()
        val job = launch { waiter.await { } }
        runCurrent()

        // The prompt closed without changing the status: the app was pulled down and back up.
        waiter.onWillResignActive()
        waiter.onDidBecomeActive()
        advanceUntilIdle()

        assertTrue(job.isCompleted)
    }

    @Test
    fun active_without_resign_does_not_finish() = runTest {
        val waiter = PromptWaiter()
        val job = launch { waiter.await { } }
        runCurrent()

        // Became active without having resigned: no prompt of ours has closed.
        waiter.onDidBecomeActive()
        advanceTimeBy(2.seconds)
        runCurrent()

        assertFalse(job.isCompleted)
        job.cancelAndJoin()
    }

    @Test
    fun waits_while_the_prompt_is_up() = runTest {
        val waiter = PromptWaiter()
        val job = launch { waiter.await { } }
        runCurrent()

        // On iOS 27.2 the location alert does not resign the app, so a quiet minute is a user
        // still reading the prompt, not a prompt that never appeared: keep waiting.
        advanceTimeBy(60.seconds)
        runCurrent()
        assertFalse(job.isCompleted)

        waiter.onAuthorizationChanged(determined = true)
        advanceUntilIdle()
        assertTrue(job.isCompleted)
    }

    @Test
    fun resign_alone_does_not_finish() = runTest {
        val waiter = PromptWaiter()
        val job = launch { waiter.await { } }
        runCurrent()

        // The app went to the background with the prompt up; only coming back ends the wait.
        waiter.onWillResignActive()
        advanceTimeBy(60.seconds)
        runCurrent()
        assertFalse(job.isCompleted)

        waiter.onDidBecomeActive()
        advanceUntilIdle()
        assertTrue(job.isCompleted)
    }

    @Test
    fun finishes_once() = runTest {
        val waiter = PromptWaiter()
        val job = launch { waiter.await { } }
        runCurrent()

        // A late or duplicated event after the first answer must be dropped, not resume twice.
        waiter.onAuthorizationChanged(determined = true)
        waiter.onAuthorizationChanged(determined = true)
        waiter.onWillResignActive()
        waiter.onDidBecomeActive()
        advanceUntilIdle()

        assertTrue(job.isCompleted)
    }

    @Test
    fun events_before_await_are_ignored() = runTest {
        val waiter = PromptWaiter()

        // The manager's creation callback and any app lifecycle event can arrive before a prompt
        // exists; they must not finish a wait that has not started.
        waiter.onAuthorizationChanged(determined = true)
        waiter.onWillResignActive()
        waiter.onDidBecomeActive()

        val job = launch { waiter.await { } }
        runCurrent()
        advanceTimeBy(2.seconds)
        runCurrent()
        assertFalse(job.isCompleted)

        waiter.onAuthorizationChanged(determined = true)
        advanceUntilIdle()
        assertTrue(job.isCompleted)
    }

    @Test
    fun cancel_disarms() = runTest {
        val waiter = PromptWaiter()
        val job = launch { waiter.await { } }
        runCurrent()

        job.cancelAndJoin()

        // A prompt can outlive the coroutine that asked for it; its late answer must go nowhere.
        waiter.onAuthorizationChanged(determined = true)

        // The waiter is clean again, so the next request is not stuck behind the cancelled one.
        val again = async { waiter.await { waiter.onAuthorizationChanged(determined = true) } }
        advanceUntilIdle()

        assertTrue(again.isCompleted)
    }
}
