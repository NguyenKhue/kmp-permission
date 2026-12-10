package dev.lowtide.permission

import android.Manifest
import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Looper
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
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowActivity
import org.robolectric.util.ReflectionHelpers

/**
 * The seven status branches and the request/flag rules of [AndroidPermissionController], driven
 * through a fake [AndroidPermissionHandler] so the test does not depend on a permission module.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AndroidPermissionControllerTest {

    private lateinit var application: Application
    private lateinit var tracker: ActivityTracker
    private lateinit var requester: PermissionRequester
    private lateinit var flags: AskedFlags
    private lateinit var controller: AndroidPermissionController
    private lateinit var scope: CoroutineScope

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        tracker = ActivityTracker()
        application.registerActivityLifecycleCallbacks(tracker)
        requester = PermissionRequester(tracker)
        flags = AskedFlags(application)
        controller = AndroidPermissionController(application, tracker, requester, flags)
        scope = CoroutineScope(Dispatchers.Main)
        TestHandler.reset()
    }

    @AfterTest
    fun tearDown() {
        scope.cancel()
        application.unregisterActivityLifecycleCallbacks(tracker)
        idle()
    }

    @Test
    fun unavailable_wins_over_everything() {
        shadowOf(application).grantPermissions(Manifest.permission.CAMERA)
        TestHandler.available = false

        assertEquals(PermissionStatus.Unavailable, status())
    }

    @Test
    fun restricted_wins_over_granted() {
        shadowOf(application).grantPermissions(Manifest.permission.CAMERA)
        TestHandler.restricted = true

        assertEquals(PermissionStatus.Restricted, status())
    }

    @Test
    fun granted_reads_granted() {
        shadowOf(application).grantPermissions(Manifest.permission.CAMERA)

        assertEquals(PermissionStatus.Granted, status())
    }

    @Test
    fun no_runtime_dialog_reads_permanently_denied() {
        val activity = startActivity()
        TestHandler.requests = emptyList()

        assertEquals(PermissionStatus.PermanentlyDenied, status())

        // No dialog exists to show on this API level, so the request is a read, not a launch.
        assertEquals(PermissionStatus.PermanentlyDenied, completed(request()))
        assertNull(shadowOf(activity).lastRequestedPermission)
    }

    @Test
    fun rationale_reads_denied() {
        // The rationale is read through the started Activity, as on a device.
        startActivity()
        setRationale(true)

        assertEquals(PermissionStatus.Denied, status())
    }

    @Test
    fun flag_without_rationale_reads_permanently_denied() {
        flags.set(TestHandler.flagKey)

        assertEquals(PermissionStatus.PermanentlyDenied, status())
    }

    @Test
    fun fresh_reads_not_determined() {
        assertEquals(PermissionStatus.NotDetermined, status())
    }

    @Test
    fun first_deny_is_denied_and_sets_flag() {
        declareCamera()
        val activity = startActivity()

        val deferred = request()
        idle()
        val launched = assertNotNull(shadowOf(activity).lastRequestedPermission)

        // A first refusal still explains itself: the dialog can show again.
        setRationale(true)
        deliver(activity, launched, granted = false)

        assertEquals(PermissionStatus.Denied, completed(deferred))
        assertTrue(flags.isSet(TestHandler.flagKey))
    }

    @Test
    fun second_deny_is_permanently_denied() {
        declareCamera()
        flags.set(TestHandler.flagKey)
        val activity = startActivity()

        // The previous refusal explained itself; asking again is still allowed while the
        // rationale bit is set, which is why the request must launch.
        setRationale(true)

        val deferred = request()
        idle()
        val launched = assertNotNull(shadowOf(activity).lastRequestedPermission)

        // "Don't ask again" (or Android 11's second refusal): the bit clears and the flag now
        // means a permanent denial.
        setRationale(false)
        deliver(activity, launched, granted = false)

        assertEquals(PermissionStatus.PermanentlyDenied, completed(deferred))
    }

    @Test
    fun first_dismiss_stays_not_determined() {
        declareCamera()
        val activity = startActivity()
        setRationale(false)

        val deferred = request()
        idle()
        val launched = assertNotNull(shadowOf(activity).lastRequestedPermission)

        setRationale(false)
        deliver(activity, launched, granted = false)

        assertEquals(PermissionStatus.NotDetermined, completed(deferred))
        assertFalse(flags.isSet(TestHandler.flagKey))
    }

    @Test
    fun stale_flag_heals_on_request() {
        declareCamera()
        flags.set(TestHandler.flagKey)
        setRationale(false)
        val activity = startActivity()

        // The flag says "permanently denied", but the user picked "ask every time" in Settings:
        // the request still launches, and a grant corrects the status.
        val deferred = request()
        idle()
        val launched = assertNotNull(shadowOf(activity).lastRequestedPermission)

        shadowOf(application).grantPermissions(Manifest.permission.CAMERA)
        deliver(activity, launched, granted = true)

        assertEquals(PermissionStatus.Granted, completed(deferred))
    }

    @Test
    fun null_result_writes_no_flag() {
        declareCamera()

        // No Activity started: the requester waits a second, then reports no answer.
        val deferred = request()
        idle()
        idleFor(1_100.milliseconds)

        assertEquals(PermissionStatus.NotDetermined, completed(deferred))
        assertFalse(flags.isSet(TestHandler.flagKey))
    }

    @Test
    fun undeclared_permission_throws() {
        // Robolectric's test manifest declares no permissions unless a test adds one.
        val error = assertFailsWith<IllegalStateException> {
            runBlocking { controller.request(TestPermission) }
        }

        assertTrue(
            "android.permission.CAMERA" in error.message.orEmpty(),
            "the message must name the missing permission, was: ${error.message}",
        )
    }

    @Test
    fun granted_does_not_launch() {
        declareCamera()
        shadowOf(application).grantPermissions(Manifest.permission.CAMERA)
        val activity = startActivity()

        assertEquals(PermissionStatus.Granted, completed(request()))
        assertNull(shadowOf(activity).lastRequestedPermission)
    }

    @Test
    fun foreign_handler_throws() {
        val error = assertFailsWith<IllegalStateException> {
            runBlocking { controller.status(ForeignPermission()) }
        }

        assertTrue(
            "AndroidPermissionHandler" in error.message.orEmpty(),
            "the message must name the expected handler type, was: ${error.message}",
        )
    }

    @Test
    fun status_without_activity_reads_rationale_as_false() {
        flags.set(TestHandler.flagKey)

        // No started Activity: the rationale is unreadable, so it reads as false and the flag
        // makes the status permanent instead of crashing or flipping to Denied.
        assertEquals(PermissionStatus.PermanentlyDenied, status())
    }

    private fun status(): PermissionStatus = runBlocking { controller.status(TestPermission) }

    private fun request(): Deferred<PermissionStatus> = scope.async { controller.request(TestPermission) }

    /** Declares CAMERA in the app's manifest as Robolectric reports it. */
    private fun declareCamera() {
        shadowOf(application.packageManager)
            .getInternalMutablePackageInfo(application.packageName)
            .requestedPermissions = arrayOf(Manifest.permission.CAMERA)
    }

    private fun setRationale(show: Boolean) {
        shadowOf(application.packageManager)
            .setShouldShowRequestPermissionRationale(Manifest.permission.CAMERA, show)
    }

    private fun startActivity(): Activity =
        Robolectric.buildActivity(ComponentActivity::class.java).setup().get()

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
     * `Activity.dispatchRequestPermissionsResult`, which clears the Activity's "a request is in
     * flight" flag before calling `onRequestPermissionsResult`; calling the latter directly would
     * make the framework answer the next request with an empty result.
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

    private fun completed(deferred: Deferred<PermissionStatus>): PermissionStatus {
        idle()
        assertTrue(deferred.isCompleted, "the request had not completed yet")
        return runBlocking { deferred.await() }
    }
}

/** A switchable fake: the request list, availability, restriction and grant all come from vars. */
private object TestHandler : AndroidPermissionHandler {

    override val flagKey: String = "test"

    var available: Boolean = true
    var restricted: Boolean = false
    var requests: List<String> = listOf(Manifest.permission.CAMERA)

    override fun requestedPermissions(sdkInt: Int): List<String> = requests

    override fun isAvailable(context: Context): Boolean = available

    override fun isRestricted(context: Context): Boolean = restricted

    override fun grantedStatus(context: Context): PermissionStatus? =
        if (context.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            PermissionStatus.Granted
        } else {
            null
        }

    fun reset() {
        available = true
        restricted = false
        requests = listOf(Manifest.permission.CAMERA)
    }
}

private object TestPermission : Permission {
    override val handler: PermissionHandler = TestHandler
}

/** A permission whose handler was never implemented for Android. */
private class ForeignPermission : Permission {
    override val handler: PermissionHandler = object : PermissionHandler {}
}
