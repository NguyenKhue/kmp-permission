package dev.lowtide.permission

import android.Manifest
import android.app.Activity
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Looper
import android.util.Log
import androidx.activity.ComponentActivity
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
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
import org.robolectric.shadows.ShadowActivity
import org.robolectric.shadows.ShadowLog
import org.robolectric.util.ReflectionHelpers

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PermissionRequesterTest {

    private lateinit var application: Application
    private lateinit var tracker: ActivityTracker
    private lateinit var requester: PermissionRequester
    private lateinit var scope: CoroutineScope

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        tracker = ActivityTracker()
        application.registerActivityLifecycleCallbacks(tracker)
        requester = PermissionRequester(tracker)
        scope = CoroutineScope(Dispatchers.Main)
    }

    @AfterTest
    fun tearDown() {
        scope.cancel()
        application.unregisterActivityLifecycleCallbacks(tracker)
        idle()
    }

    @Test
    fun launches_on_the_started_activity_and_returns_the_grants() {
        val activity = startComponentActivity().get()

        val deferred = request(arrayOf(Manifest.permission.CAMERA))
        idle()

        val launched = shadowOf(activity).lastRequestedPermission
        assertNotNull(launched)
        assertEquals(listOf(Manifest.permission.CAMERA), launched.requestedPermissions.toList())

        deliver(activity, launched, granted = true)

        assertEquals(mapOf(Manifest.permission.CAMERA to true), completed(deferred))
    }

    @Test
    fun no_foreground_activity_returns_null_after_one_second_and_logs() {
        val deferred = request(arrayOf(Manifest.permission.CAMERA))
        idle()
        assertFalse(deferred.isCompleted)

        idleFor(1100.milliseconds)

        assertNull(completed(deferred))
        val warnings = ShadowLog.getLogsForTag("kmp-permission").filter { it.type == Log.WARN }
        assertEquals(1, warnings.size)
    }

    @Test
    fun activity_started_during_the_wait_gets_the_dialog() {
        val deferred = request(arrayOf(Manifest.permission.CAMERA))
        idle()
        idleFor(300.milliseconds)
        assertFalse(deferred.isCompleted)

        val activity = startComponentActivity().get()
        idle()

        val launched = shadowOf(activity).lastRequestedPermission
        assertNotNull(launched)
        assertEquals(listOf(Manifest.permission.CAMERA), launched.requestedPermissions.toList())

        deliver(activity, launched, granted = true)

        assertEquals(mapOf(Manifest.permission.CAMERA to true), completed(deferred))
    }

    @Test
    fun concurrent_requests_run_one_after_the_other() {
        val activity = startComponentActivity().get()

        val camera = request(arrayOf(Manifest.permission.CAMERA))
        val audio = request(arrayOf(Manifest.permission.RECORD_AUDIO))
        idle()

        // Only the first request is on screen; the second waits on the mutex.
        val first = shadowOf(activity).lastRequestedPermission
        assertNotNull(first)
        assertEquals(listOf(Manifest.permission.CAMERA), first.requestedPermissions.toList())

        deliver(activity, first, granted = true)

        val second = shadowOf(activity).lastRequestedPermission
        assertNotNull(second)
        assertEquals(listOf(Manifest.permission.RECORD_AUDIO), second.requestedPermissions.toList())

        deliver(activity, second, granted = true)

        assertEquals(mapOf(Manifest.permission.CAMERA to true), completed(camera))
        assertEquals(mapOf(Manifest.permission.RECORD_AUDIO to true), completed(audio))
    }

    @Test
    fun result_survives_rotation() {
        val controller = startComponentActivity()
        val original = controller.get()

        val deferred = request(arrayOf(Manifest.permission.CAMERA))
        idle()
        val launched = shadowOf(original).lastRequestedPermission
        assertNotNull(launched)

        controller.recreate()
        val recreated = controller.get()

        // The recreated Activity's registry restored the key, so the same request code comes back
        // to the callback registered on it.
        deliver(recreated, launched, granted = true)

        assertEquals(mapOf(Manifest.permission.CAMERA to true), completed(deferred))
    }

    @Test
    fun finishing_activity_returns_null_and_unregisters() {
        val controller = startComponentActivity()
        val activity = controller.get()

        val deferred = request(arrayOf(Manifest.permission.CAMERA))
        idle()
        assertNotNull(shadowOf(activity).lastRequestedPermission)

        activity.finish()
        controller.pause().stop().destroy()
        idle()

        assertNull(completed(deferred))

        // The launcher was unregistered with the dead Activity: a new Activity still works.
        val next = startComponentActivity().get()
        val nextDeferred = request(arrayOf(Manifest.permission.CAMERA))
        idle()

        val launched = shadowOf(next).lastRequestedPermission
        assertNotNull(launched)
        deliver(next, launched, granted = true)

        assertEquals(mapOf(Manifest.permission.CAMERA to true), completed(nextDeferred))
    }

    @Test
    fun another_activity_does_not_take_over_a_reclaimed_request() {
        val controller = startComponentActivity()
        val original = controller.get()

        val deferred = request(arrayOf(Manifest.permission.CAMERA))
        idle()
        val launched = shadowOf(original).lastRequestedPermission
        assertNotNull(launched)

        // The system reclaims the Activity in the background: destroyed, neither finishing nor
        // changing configuration. Its saved registry state still holds the launched key.
        val saved = android.os.Bundle()
        controller.saveInstanceState(saved).pause().stop().destroy()
        idle()

        // A different Activity starting meanwhile must not claim the key.
        Robolectric.buildActivity(OtherActivity::class.java).setup()
        idle()
        assertFalse(deferred.isCompleted)

        // The original comes back from saved state and receives the dialog's answer.
        val restored = Robolectric.buildActivity(ComponentActivity::class.java).setup(saved).get()
        deliver(restored, launched, granted = true)

        assertEquals(mapOf(Manifest.permission.CAMERA to true), completed(deferred))
    }

    @Test
    fun empty_result_returns_null() {
        val activity = startComponentActivity().get()

        val deferred = request(arrayOf(Manifest.permission.CAMERA))
        idle()
        val launched = shadowOf(activity).lastRequestedPermission
        assertNotNull(launched)

        // The system's cancellation: empty permission and grant arrays.
        answer(activity, launched.requestCode, emptyArray(), IntArray(0))

        assertNull(completed(deferred))
    }

    @Test
    fun cancelling_releases_the_next_request() {
        val activity = startComponentActivity().get()

        val cancelled = request(arrayOf(Manifest.permission.CAMERA))
        idle()
        val stale = shadowOf(activity).lastRequestedPermission
        assertNotNull(stale)

        cancelled.cancel()
        idle()

        // The cancelled caller's dialog is still on screen, and the framework allows one at a time:
        // a request made now is answered at once with an empty result, which reads as null.
        val whileStaleIsUp = request(arrayOf(Manifest.permission.RECORD_AUDIO))
        idle()
        assertNull(completed(whileStaleIsUp))

        // The stale dialog closes; its late answer reaches no caller.
        deliver(activity, stale, granted = true)

        // The mutex was released and the next request shows its own dialog and gets its own answer,
        // not the stale CAMERA grant.
        val next = request(arrayOf(Manifest.permission.RECORD_AUDIO))
        idle()
        val launched = shadowOf(activity).lastRequestedPermission
        assertNotNull(launched)
        assertEquals(listOf(Manifest.permission.RECORD_AUDIO), launched.requestedPermissions.toList())

        deliver(activity, launched, granted = true)

        assertEquals(mapOf(Manifest.permission.RECORD_AUDIO to true), completed(next))
    }

    @Test
    fun request_from_a_background_thread_launches_on_main() {
        val activity = startComponentActivity().get()

        val deferred = CoroutineScope(Dispatchers.Default).async {
            requester.request(arrayOf(Manifest.permission.CAMERA))?.grants
        }
        idleUntil { shadowOf(activity).lastRequestedPermission != null }

        val launched = shadowOf(activity).lastRequestedPermission
        assertNotNull(launched)
        assertEquals(listOf(Manifest.permission.CAMERA), launched.requestedPermissions.toList())

        deliver(activity, launched, granted = true)

        // The rest of the request runs back on the background dispatcher, so waiting here does not
        // need the main looper.
        assertEquals(mapOf(Manifest.permission.CAMERA to true), runBlocking { deferred.await() })
    }

    @Test
    fun plain_activity_throws() {
        startPlainActivity()

        val deferred = request(arrayOf(Manifest.permission.CAMERA))
        idle()

        assertFailsWith<IllegalStateException> { runBlocking { deferred.await() } }
    }

    private fun request(permissions: Array<String>): Deferred<Map<String, Boolean>?> =
        scope.async { requester.request(permissions)?.grants }

    private fun startComponentActivity(): ActivityController<ComponentActivity> =
        Robolectric.buildActivity(ComponentActivity::class.java).setup()

    private fun startPlainActivity(): ActivityController<Activity> =
        Robolectric.buildActivity(Activity::class.java).setup()

    /** Answers [launched] with every permission granted or every one denied. */
    private fun deliver(
        activity: Activity,
        launched: ShadowActivity.PermissionsRequest,
        granted: Boolean,
    ) {
        val grants = IntArray(launched.requestedPermissions.size) {
            if (granted) PackageManager.PERMISSION_GRANTED else PackageManager.PERMISSION_DENIED
        }
        answer(activity, launched.requestCode, launched.requestedPermissions, grants)
    }

    /**
     * Answers a permission dialog the way the platform does. The system calls the private
     * `Activity.dispatchRequestPermissionsResult`, which clears the Activity's "a permission request
     * is in flight" flag before calling `onRequestPermissionsResult`. Calling
     * `onRequestPermissionsResult` directly would leave that flag set, and the framework would then
     * answer the next request at once with an empty result.
     */
    private fun answer(activity: Activity, requestCode: Int, permissions: Array<String>, grants: IntArray) {
        val data = Intent()
            .putExtra("android.content.pm.extra.REQUEST_PERMISSIONS_NAMES", permissions)
            .putExtra("android.content.pm.extra.REQUEST_PERMISSIONS_RESULTS", grants)
        ReflectionHelpers.callInstanceMethod<Unit>(
            Activity::class.java,
            activity,
            "dispatchRequestPermissionsResult",
            ReflectionHelpers.ClassParameter.from(Int::class.javaPrimitiveType, requestCode),
            ReflectionHelpers.ClassParameter.from(Intent::class.java, data),
        )
        idle()
    }

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun idleFor(duration: Duration) {
        shadowOf(Looper.getMainLooper()).idleFor(duration.inWholeMilliseconds, TimeUnit.MILLISECONDS)
    }

    /** Pumps the main looper until [condition] holds, for work that arrives from another thread. */
    private fun idleUntil(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 5_000
        while (!condition() && System.currentTimeMillis() < deadline) {
            Thread.sleep(5)
            idle()
        }
    }

    private fun <T> completed(deferred: Deferred<T>): T {
        assertTrue(deferred.isCompleted, "the request had not completed yet")
        return runBlocking { deferred.await() }
    }
}

/** A second Activity class, for the case where another screen starts while a request waits. */
class OtherActivity : ComponentActivity()
