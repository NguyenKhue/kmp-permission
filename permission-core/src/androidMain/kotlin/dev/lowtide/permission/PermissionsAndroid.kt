package dev.lowtide.permission

import android.app.Application

/**
 * The Android half of the library: it finds the started Activity by itself and runs permission
 * dialogs through it, so a caller never has to hold or pass an Activity.
 *
 * A host installs it once, from `Application.onCreate`:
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
 * Everything else in this module is internal on purpose: the Android `PermissionController` that
 * will read status and turn results into [PermissionStatus] is a later addition, and until it
 * exists [install] is the whole public surface. `permission-ui-compose` gets its controller from
 * `permission-core` too, so both paths share one launcher.
 */
public object PermissionsAndroid {

    // Written once under the lock in install; read from whichever thread makes a request.
    @Volatile
    private var installed: PermissionRequester? = null

    /**
     * Registers the Activity tracker and builds the requester.
     *
     * Safe to call more than once: the second call keeps the instance the first one made, so a
     * host that installs from two places cannot end up with two trackers disagreeing about which
     * Activity is the current one.
     */
    public fun install(application: Application) {
        synchronized(this) {
            if (installed != null) return

            val tracker = ActivityTracker()
            application.registerActivityLifecycleCallbacks(tracker)
            installed = PermissionRequester(tracker)
        }
    }

    /** The launcher [install] built; asking before installing is a programming error. */
    internal val requester: PermissionRequester
        get() = installed
            ?: throw IllegalStateException("PermissionsAndroid.install was not called")

    /** Drops the singleton so each Robolectric test starts from "not installed yet". */
    internal fun resetForTest() {
        installed = null
    }
}
