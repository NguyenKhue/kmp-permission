package dev.lowtide.permission

import android.app.Activity
import android.app.Application
import android.os.Looper
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ActivityTrackerTest {

    private lateinit var application: Application
    private lateinit var tracker: ActivityTracker
    private lateinit var scope: CoroutineScope

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        tracker = ActivityTracker()
        // Attached before any Activity is built, so no creation is missed.
        application.registerActivityLifecycleCallbacks(tracker)
        scope = CoroutineScope(Dispatchers.Main)
    }

    @AfterTest
    fun tearDown() {
        scope.cancel()
        application.unregisterActivityLifecycleCallbacks(tracker)
        idle()
    }

    @Test
    fun top_is_the_most_recently_started() {
        startActivity()
        val second = startActivity()

        assertSame(second.get(), tracker.top())
    }

    @Test
    fun stopping_the_top_falls_back_to_the_previous_started() {
        val first = startActivity()
        val second = startActivity()

        second.pause().stop()

        assertSame(first.get(), tracker.top())
    }

    @Test
    fun destroyed_activity_is_forgotten() {
        val activity = startActivity()

        activity.pause().stop().destroy()

        assertNull(tracker.top())
    }

    @Test
    fun await_returns_an_activity_started_within_the_timeout() {
        val awaiting = scope.async { tracker.awaitTop(1.seconds) }
        idleFor(300.milliseconds)
        assertFalse(awaiting.isCompleted)

        val activity = startActivity()
        idle()

        assertSame(activity.get(), completed(awaiting))
    }

    @Test
    fun await_times_out_with_null() {
        val awaiting = scope.async { tracker.awaitTop(1.seconds) }

        idleFor(1100.milliseconds)

        assertTrue(awaiting.isCompleted)
        assertNull(completed(awaiting))
    }

    @Test
    fun listener_sees_create_and_destroy() {
        val events = mutableListOf<String>()
        tracker.addListener(
            object : ActivityTracker.Listener {
                override fun onCreated(activity: Activity) {
                    events += "created ${activity.javaClass.simpleName}"
                }

                override fun onDestroyed(activity: Activity) {
                    events += "destroyed ${activity.javaClass.simpleName}"
                }
            },
        )

        val activity = startActivity()
        activity.pause().stop().destroy()

        assertEquals(listOf("created Activity", "destroyed Activity"), events)
    }

    private fun startActivity(): ActivityController<Activity> =
        Robolectric.buildActivity(Activity::class.java).setup()

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun idleFor(duration: Duration) {
        shadowOf(Looper.getMainLooper()).idleFor(duration.inWholeMilliseconds, TimeUnit.MILLISECONDS)
    }

    private fun <T> completed(deferred: Deferred<T>): T {
        assertTrue(deferred.isCompleted, "the coroutine had not completed yet")
        return runBlocking { deferred.await() }
    }
}
