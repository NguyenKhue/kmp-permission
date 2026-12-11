package dev.lowtide.permission.motion

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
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
 * [AuthorizationPoller] on virtual time: the status leaving `notDetermined` on its own, the
 * query handler reporting the same change first, and a cancel in the middle.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AuthorizationPollerTest {

    @Test
    fun poller_finishes_when_determined() = runTest {
        var determined = false
        val poller = AuthorizationPoller(interval = 500.milliseconds) { determined }
        val job = launch { poller.await { } }
        runCurrent()

        // The query handler never fired, but the poll sees the change on its next tick.
        determined = true
        advanceTimeBy(1.seconds)
        runCurrent()

        assertTrue(job.isCompleted)
    }

    @Test
    fun callback_and_poll_resume_once() = runTest {
        var determined = false
        var resumes = 0
        val poller = AuthorizationPoller(interval = 500.milliseconds) { determined }
        val job = launch {
            poller.await { }
            resumes++
        }
        runCurrent()

        // The query's handler and the poll both see the change; only one resume may happen.
        determined = true
        poller.onEvent()
        advanceTimeBy(1.seconds)
        runCurrent()

        assertTrue(job.isCompleted)
        assertEquals(1, resumes)
    }

    @Test
    fun cancel_releases_the_waiter() = runTest {
        var determined = false
        val poller = AuthorizationPoller(interval = 500.milliseconds) { determined }
        val job = launch { poller.await { } }
        runCurrent()

        job.cancelAndJoin()

        // A prompt can outlive the coroutine that asked for it; its late answer must go nowhere.
        determined = true
        poller.onEvent()

        // The waiter is clean again, so the next prompt is not stuck behind the cancelled one.
        val again = async { poller.await { } }
        advanceUntilIdle()

        assertTrue(again.isCompleted)
    }
}
