package dev.lowtide.permission

import android.app.Application

/**
 * The Android half of the library: it finds the started Activity by itself and runs permission
 * dialogs through it, so a caller never has to hold or pass an Activity.
 *
 * A host installs it once, from `Application.onCreate`, and keeps the controller it returns:
 *
 * ```
 * class App : Application() {
 *     override fun onCreate() {
 *         super.onCreate()
 *         PermissionsAndroid.install(this)
 *     }
 * }
 * ```
 *
 * Installing later is not an error, but the tracker only sees Activities that start afterwards;
 * a request made before the first Activity starts waits a second and is then skipped, with a
 * `kmp-permission` warning in the log. There is no `androidx.startup` here, because the install
 * point should be visible in the host's own Application class.
 *
 * Everything outside [install] and [controller] is internal on purpose: the tracker, the requester
 * and the flag store are one implementation of [PermissionController], not four public types.
 * `permission-ui-compose` gets its controller from here too, so both paths share one launcher.
 */
public object PermissionsAndroid {

    // Written once under the lock in install; read from whichever thread makes a request.
    @Volatile
    private var installedController: AndroidPermissionController? = null

    @Volatile
    private var installedRequester: PermissionRequester? = null

    /**
     * Registers the Activity tracker and builds the one [PermissionController] for the process.
     *
     * Safe to call more than once: every call returns the instance the first one made, so a host
     * that installs from two places cannot end up with two trackers disagreeing about which
     * Activity is the current one.
     */
    public fun install(application: Application): PermissionController = synchronized(this) {
        installedController ?: run {
            val tracker = ActivityTracker()
            application.registerActivityLifecycleCallbacks(tracker)
            val requester = PermissionRequester(tracker)
            val controller = AndroidPermissionController(
                context = application,
                tracker = tracker,
                requester = requester,
                flags = AskedFlags(application),
            )
            installedRequester = requester
            installedController = controller
            controller
        }
    }

    /**
     * The controller [install] built, for code that does not keep the return value (an Activity,
     * for example).
     *
     * Reading it before installing is a programming error and throws [IllegalStateException].
     */
    public val controller: PermissionController
        get() = installedController
            ?: throw IllegalStateException("PermissionsAndroid.install was not called")

    /** The launcher [install] built; asking before installing is a programming error. */
    internal val requester: PermissionRequester
        get() = installedRequester
            ?: throw IllegalStateException("PermissionsAndroid.install was not called")

    /** Drops the singleton so each Robolectric test starts from "not installed yet". */
    internal fun resetForTest() {
        installedController = null
        installedRequester = null
    }
}
