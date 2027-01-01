package dev.lowtide.permission

import android.Manifest
import android.app.Activity
import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Looper
import android.provider.Settings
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
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource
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
// The first and the newest, and some where asking changed on the way.
@Config(sdk = [24, 29, 30, 33, 35, 37])
class AndroidPermissionControllerTest {

    private lateinit var application: Application
    private lateinit var tracker: ActivityTracker
    private lateinit var requester: PermissionRequester
    private lateinit var flags: AskedFlags
    private lateinit var controller: AndroidPermissionController
    private lateinit var scope: CoroutineScope
    private val clock = TestTimeSource()

    /** How long the answer takes: a user needs time, a system that shows nothing does not. */
    private var answersAfter = 3.seconds

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        tracker = ActivityTracker()
        application.registerActivityLifecycleCallbacks(tracker)
        requester = PermissionRequester(tracker, clock = clock)
        flags = AskedFlags(application)
        controller = AndroidPermissionController(application, tracker, requester, flags)
        scope = CoroutineScope(Dispatchers.Main)
        TestHandler.reset()
        resetDeclaredPermissionsCache()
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
        declareCamera()
        // The rationale is read through the started Activity, as on a device.
        startActivity()
        setRationale(true)

        assertEquals(PermissionStatus.Denied, status())
    }

    @Test
    fun flag_without_rationale_reads_permanently_denied() {
        declareCamera()
        flags.set(TestHandler.flagKey)

        assertEquals(PermissionStatus.PermanentlyDenied, status())
    }

    @Test
    fun fresh_reads_not_determined() {
        declareCamera()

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
    fun refused_before_the_library_becomes_permanently_denied() {
        // An update brought the library to an app whose user had refused for good: no dialog, no
        // rationale, and no flag to tell.
        declareCamera()
        val activity = startActivity()
        setRationale(false)

        answersAfter = 200.milliseconds

        assertEquals(PermissionAnswer(PermissionStatus.PermanentlyDenied, isAnswered = false, isShown = false), refuse(activity))
        assertEquals(PermissionStatus.PermanentlyDenied, status())
    }

    @Test
    fun switched_off_in_settings_and_then_refused_is_permanently_denied() {
        // Settings leaves a rationale, and the app was never told; measured on Android 12.
        declareCamera()
        val activity = startActivity()
        setRationale(true)
        assertEquals(PermissionStatus.Denied, status())

        assertEquals(PermissionAnswer(PermissionStatus.PermanentlyDenied, isAnswered = true), refuse(activity))
        assertEquals(PermissionStatus.PermanentlyDenied, status())
    }

    @Test
    fun a_dialog_closed_again_and_again_is_never_a_refusal() {
        declareCamera()
        val activity = startActivity()
        setRationale(false)

        // Quickly too, as one closes what came up by mistake.
        for (after in listOf(3.seconds, 1.seconds, 800.milliseconds)) {
            answersAfter = after
            assertEquals(PermissionAnswer(PermissionStatus.NotDetermined, isAnswered = false, isShown = true), refuse(activity))
        }
        assertFalse(flags.isSet(TestHandler.flagKey))
    }

    @Test
    fun a_quick_no_is_a_no() {
        declareCamera()
        val activity = startActivity()
        setRationale(true)
        answersAfter = 300.milliseconds

        assertEquals(PermissionAnswer(PermissionStatus.PermanentlyDenied, isAnswered = true, isShown = true), refuse(activity))
    }

    @Test
    fun a_slow_silence_after_a_refusal_for_good_is_still_silence() {
        declareCamera()
        flags.set(TestHandler.flagKey)
        setRationale(false)
        answersAfter = 1.2.seconds

        assertFalse(refuse(startActivity()).isShown)
    }

    @Test
    fun who_quickly_closes_the_question_for_the_rest_has_seen_it() {
        declareCamera()
        TestHandler.part = PermissionStatus.Limited(LimitedReason.SelectedPhotos)
        val activity = startActivity()
        setRationale(false)

        answersAfter = 1.seconds
        assertTrue(refuse(activity).isShown)
        answersAfter = 200.milliseconds
        assertFalse(refuse(activity).isShown, "nobody is that quick")
    }

    @Test
    fun refused_for_good_may_still_be_asked_for_where_there_is_a_dialog() {
        declareCamera()
        flags.set(TestHandler.flagKey)
        startActivity()
        assertEquals(PermissionStatus.PermanentlyDenied, status())

        assertFalse(runBlocking { controller.canAsk(TestPermission) })
        assertTrue(runBlocking { controller.mayAskAgain(TestPermission) }, "it may be back to asking every time")

        TestHandler.requests = emptyList()
        assertFalse(runBlocking { controller.mayAskAgain(TestPermission) }, "no dialog on this version")
    }

    @Test
    fun a_real_refusal_after_a_dismissal_is_denied() {
        declareCamera()
        val activity = startActivity()
        setRationale(false)
        refuse(activity)

        assertEquals(
            PermissionAnswer(PermissionStatus.Denied, isAnswered = true),
            refuse(activity, rationaleAfter = true),
        )
        // The final refusal is an answer; what follows shows no dialog and is not.
        assertEquals(PermissionAnswer(PermissionStatus.PermanentlyDenied, isAnswered = true), refuse(activity))
        answersAfter = 200.milliseconds
        assertEquals(PermissionAnswer(PermissionStatus.PermanentlyDenied, isAnswered = false), refuse(activity))
    }

    @Test
    fun a_dismissed_second_dialog_is_no_answer() {
        declareCamera()
        flags.set(TestHandler.flagKey)
        setRationale(true)

        assertEquals(
            PermissionAnswer(PermissionStatus.Denied, isAnswered = false, isShown = true),
            refuse(startActivity(), rationaleAfter = true),
        )
    }

    @Test
    fun a_grant_is_an_answer_and_a_standing_grant_is_none() {
        declareCamera()
        val activity = startActivity()
        val deferred = scope.async { controller.ask(TestPermission) }
        idle()
        val launched = assertNotNull(shadowOf(activity).lastRequestedPermission)
        shadowOf(application).grantPermissions(Manifest.permission.CAMERA)
        deliver(activity, launched, granted = true)

        assertEquals(PermissionAnswer(PermissionStatus.Granted, isAnswered = true), completed(deferred))
        assertEquals(
            PermissionAnswer(PermissionStatus.Granted, isAnswered = false),
            runBlocking { controller.ask(TestPermission) },
        )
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
    fun only_this_time_can_be_asked_again_when_it_is_over() {
        declareCamera()
        val activity = startActivity()
        assertEquals(PermissionStatus.Granted, allow(activity))

        // The system takes it back without a word, and would show its dialog again.
        shadowOf(application).denyPermissions(Manifest.permission.CAMERA)

        assertEquals(PermissionStatus.NotDetermined, status())
        // So a closed dialog is the first one without an answer, not a refusal for good.
        assertEquals(PermissionStatus.NotDetermined, refuse(activity).status)
        assertEquals(PermissionStatus.Granted, allow(activity))
    }

    @Test
    fun a_refusal_after_a_grant_that_is_over_counts_as_the_first() {
        declareCamera()
        val activity = startActivity()
        allow(activity)
        shadowOf(application).denyPermissions(Manifest.permission.CAMERA)

        assertEquals(PermissionStatus.Denied, refuse(activity, rationaleAfter = true).status)
        assertEquals(PermissionStatus.PermanentlyDenied, refuse(activity).status)
    }

    @Test
    fun a_grant_forgets_what_an_older_version_has_remembered() {
        // 0.1.1 and older set the flag on a grant too, and it is still there after the update.
        declareCamera()
        flags.set(TestHandler.flagKey)
        shadowOf(application).grantPermissions(Manifest.permission.CAMERA)
        assertEquals(PermissionStatus.Granted, status())

        shadowOf(application).denyPermissions(Manifest.permission.CAMERA)

        assertEquals(PermissionStatus.NotDetermined, status())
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
        declareCamera()
        flags.set(TestHandler.flagKey)

        // No started Activity: the rationale is unreadable, so it reads as false and the flag
        // makes the status permanent instead of crashing or flipping to Denied.
        assertEquals(PermissionStatus.PermanentlyDenied, status())
    }

    @Test
    fun optional_undeclared_permission_is_not_requested() {
        TestHandler.requests = listOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
        TestHandler.required = listOf(Manifest.permission.CAMERA)
        // The manifest declares only the required half: RECORD_AUDIO is optional.
        declare(Manifest.permission.CAMERA)
        val activity = startActivity()

        val deferred = request()
        idle()
        val launched = assertNotNull(shadowOf(activity).lastRequestedPermission)

        assertEquals(
            listOf(Manifest.permission.CAMERA),
            launched.requestedPermissions.toList(),
            "the dialog must not ask for a permission the app does not declare",
        )

        // The undeclared optional permission does not keep the declared half from reading Granted.
        shadowOf(application).grantPermissions(Manifest.permission.CAMERA)
        deliver(activity, launched, granted = true)

        assertEquals(PermissionStatus.Granted, completed(deferred))
    }

    @Test
    fun required_undeclared_permission_throws() {
        TestHandler.requests = listOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
        TestHandler.required = listOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
        declare(Manifest.permission.CAMERA)

        val error = assertFailsWith<IllegalStateException> {
            runBlocking { controller.request(TestPermission) }
        }

        assertTrue(
            "android.permission.RECORD_AUDIO" in error.message.orEmpty(),
            "the message must name the missing required permission, was: ${error.message}",
        )
    }

    @Test
    fun prerequisite_blocks_status() {
        TestHandler.prerequisitePermission = PrerequisitePermission
        // The prerequisite was asked and refused for good; the permission itself was never asked.
        declare(Manifest.permission.ACCESS_FINE_LOCATION)
        flags.set(PrerequisiteHandler.flagKey)

        assertEquals(PermissionStatus.PermanentlyDenied, status())
    }

    @Test
    fun prerequisite_is_requested_first() {
        TestHandler.prerequisitePermission = PrerequisitePermission
        declare(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.CAMERA)
        val activity = startActivity()

        val deferred = request()
        idle()
        val launched = assertNotNull(shadowOf(activity).lastRequestedPermission)

        assertEquals(
            listOf(Manifest.permission.ACCESS_FINE_LOCATION),
            launched.requestedPermissions.toList(),
            "the prerequisite has to be asked before this permission",
        )

        // The prerequisite's dialog answers; this permission's own dialog never opens.
        shadowOf(application).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
        deliver(activity, launched, granted = true)

        // Asking only the prerequisite reports where the original permission now stands.
        val result = completed(deferred)
        assertEquals(status(), result)
        assertEquals(PermissionStatus.NotDetermined, result)
    }

    @Test
    fun granted_prerequisite_requests_own_permissions() {
        TestHandler.prerequisitePermission = PrerequisitePermission
        declare(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.CAMERA)
        shadowOf(application).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
        val activity = startActivity()

        val deferred = request()
        idle()
        val launched = assertNotNull(shadowOf(activity).lastRequestedPermission)

        assertEquals(listOf(Manifest.permission.CAMERA), launched.requestedPermissions.toList())

        shadowOf(application).grantPermissions(Manifest.permission.CAMERA)
        deliver(activity, launched, granted = true)

        assertEquals(PermissionStatus.Granted, completed(deferred))
    }

    @Test
    fun the_status_is_there_without_waiting() {
        declareCamera()
        assertEquals(PermissionStatus.NotDetermined, controller.statusNow(TestPermission))

        flags.set(TestHandler.flagKey)
        assertEquals(PermissionStatus.PermanentlyDenied, controller.statusNow(TestPermission))

        shadowOf(application).grantPermissions(Manifest.permission.CAMERA)
        assertEquals(PermissionStatus.Granted, controller.statusNow(TestPermission))
    }

    @Test
    fun off_the_main_thread_only_a_grant_is_known_at_once() {
        declareCamera()
        assertNull(offMain { controller.statusNow(TestPermission) })

        shadowOf(application).grantPermissions(Manifest.permission.CAMERA)
        assertEquals(PermissionStatus.Granted, offMain { controller.statusNow(TestPermission) })
    }

    @Test
    fun waiting_off_the_main_thread_tells_how_it_was_refused() {
        declareCamera()
        startActivity()
        setRationale(true)

        val deferred = CoroutineScope(Dispatchers.Default).async { controller.status(TestPermission) }
        val end = System.nanoTime() + TimeUnit.SECONDS.toNanos(5)
        while (!deferred.isCompleted && System.nanoTime() < end) {
            idle()
            Thread.sleep(1)
        }

        assertEquals(PermissionStatus.Denied, completed(deferred))
    }

    @Test
    fun settings_open_at_the_page_of_the_permission() {
        TestHandler.settings = Intent("test.PAGE")

        controller.openSettings(TestPermission)

        assertEquals("test.PAGE", shadowOf(application).nextStartedActivity.action)
        assertNull(shadowOf(application).nextStartedActivity, "one page, not two")
    }

    @Test
    fun settings_open_at_the_page_of_the_app_when_the_permission_has_none() {
        controller.openSettings(TestPermission)

        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, shadowOf(application).nextStartedActivity.action)
    }

    @Test
    fun a_device_without_the_page_of_the_permission_opens_that_of_the_app() {
        shadowOf(application.packageManager).addActivityIfNotPresent(ComponentName("settings", "Details"))
        shadowOf(application.packageManager).addIntentFilterForActivity(
            ComponentName("settings", "Details"),
            IntentFilter(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                addCategory(Intent.CATEGORY_DEFAULT)
                addDataScheme("package")
            },
        )
        shadowOf(application).checkActivities(true)
        TestHandler.settings = Intent("test.PAGE")

        controller.openSettings(TestPermission)

        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, shadowOf(application).nextStartedActivity.action)
    }

    private fun <T> offMain(block: () -> T): T = runBlocking(Dispatchers.Default) { block() }

    private fun status(): PermissionStatus = runBlocking { controller.status(TestPermission) }

    private fun request(): Deferred<PermissionStatus> = scope.async { controller.request(TestPermission) }

    /** Declares CAMERA in the app's manifest as Robolectric reports it. */
    private fun declareCamera() = declare(Manifest.permission.CAMERA)

    /** Declares [permissions] in the app's manifest as Robolectric reports it. */
    private fun declare(vararg permissions: String) {
        shadowOf(application.packageManager)
            .getInternalMutablePackageInfo(application.packageName)
            .requestedPermissions = arrayOf(*permissions)
    }

    private fun setRationale(show: Boolean) {
        shadowOf(application.packageManager)
            .setShouldShowRequestPermissionRationale(Manifest.permission.CAMERA, show)
    }

    /** Asks, and answers with yes. */
    private fun allow(activity: Activity): PermissionStatus {
        val deferred = request()
        idle()
        val launched = assertNotNull(shadowOf(activity).lastRequestedPermission)
        shadowOf(application).grantPermissions(Manifest.permission.CAMERA)
        setRationale(false)
        deliver(activity, launched, granted = true)
        return completed(deferred)
    }

    /** Asks, and answers with no; [rationaleAfter] is what the system reports from then on. */
    private fun refuse(activity: Activity, rationaleAfter: Boolean = false): PermissionAnswer {
        val deferred = scope.async { controller.ask(TestPermission) }
        idle()
        val launched = assertNotNull(shadowOf(activity).lastRequestedPermission)
        setRationale(rationaleAfter)
        deliver(activity, launched, granted = false)
        return completed(deferred)
    }

    private fun startActivity(): Activity =
        Robolectric.buildActivity(ComponentActivity::class.java).setup().get()

    /** Answers [launched] with every permission granted or every one denied. */
    private fun deliver(
        activity: Activity,
        launched: ShadowActivity.PermissionsRequest,
        granted: Boolean,
    ) {
        clock += answersAfter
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

    private fun <T> completed(deferred: Deferred<T>): T {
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

    /** Null keeps the interface default: every requested permission is required. */
    var required: List<String>? = null
    var prerequisitePermission: Permission? = null
    var settings: Intent? = null

    /** What is there without the whole grant, such as some photos. */
    var part: PermissionStatus? = null

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> = requests

    override fun requiredPermissions(context: Context, sdkInt: Int): List<String> = required ?: requests

    override val prerequisite: Permission? get() = prerequisitePermission

    override fun isAvailable(context: Context): Boolean = available

    override fun isRestricted(context: Context): Boolean = restricted

    override fun grantedStatus(context: Context): PermissionStatus? =
        if (context.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            PermissionStatus.Granted
        } else {
            part
        }

    override fun settingsIntent(context: Context): Intent? = settings

    fun reset() {
        available = true
        restricted = false
        requests = listOf(Manifest.permission.CAMERA)
        required = null
        prerequisitePermission = null
        settings = null
        part = null
    }
}

private object TestPermission : Permission {
    override val handler: PermissionHandler = TestHandler
}

/**
 * The second fake, for the [TestHandler.prerequisitePermission] slot: one manifest permission,
 * granted exactly when the app holds it.
 */
private object PrerequisiteHandler : AndroidPermissionHandler {

    override val flagKey: String = "prerequisite"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        listOf(Manifest.permission.ACCESS_FINE_LOCATION)

    override fun grantedStatus(context: Context): PermissionStatus? =
        if (context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            PermissionStatus.Granted
        } else {
            null
        }
}

private object PrerequisitePermission : Permission {
    override val handler: PermissionHandler = PrerequisiteHandler
}

/** A permission whose handler was never implemented for Android. */
private class ForeignPermission : Permission {
    override val handler: PermissionHandler = object : PermissionHandler {}
}
