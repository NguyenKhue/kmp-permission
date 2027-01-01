package dev.lowtide.permission

import android.app.Activity
import android.util.Log
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContracts
import java.lang.ref.WeakReference
import kotlin.coroutines.resume
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Runs one permission dialog at a time through the started Activity's
 * [androidx.activity.result.ActivityResultRegistry], and returns what the dialog answered.
 *
 * This is the layer that makes `request()` callable from a ViewModel or any non-Compose code: the
 * caller never hands us an Activity. The mutex keeps the system's "one request at a time" rule —
 * two requests fired together ask in order, the second only after the first result — so one
 * registry key serves every request until a cancellation forces a new one.
 *
 * A null result is not an error: no Activity started within [foregroundWait], the Activity
 * finished, the system cancelled the dialog (an empty result), or the caller went away. The
 * controller above re-reads `status()` then, which is always authoritative. Process death is not
 * covered: the coroutine dies with the process, and a fresh read after the app comes back is the
 * answer.
 */
internal class PermissionRequester(
    private val tracker: ActivityTracker,
    private val foregroundWait: Duration = 1.seconds,
    private val clock: TimeSource = TimeSource.Monotonic,
) : ActivityTracker.Listener {

    private val mutex = Mutex()

    // Guarded by the main thread: everything that reads or writes these runs inside
    // withContext(Dispatchers.Main.immediate).
    private var pending: Pending? = null
    private var generation: Int = 0

    init {
        tracker.addListener(this)
    }

    /**
     * Asks for [permissions] and returns each one's grant as the dialog reported it, and whether
     * there was a dialog.
     *
     * Null when there is no dialog result to report; see the class comment. Throws
     * [IllegalStateException] when the started Activity cannot host a registry — an app that
     * starts a plain `android.app.Activity` cannot be asked for permissions at all.
     */
    suspend fun request(permissions: Array<String>): Outcome? =
        mutex.withLock {
            // Whatever thread the caller is on, register/launch/unregister happen on main, which
            // is where the registry and the lifecycle callbacks live.
            withContext(Dispatchers.Main.immediate) {
                val activity = tracker.awaitTop(foregroundWait)
                if (activity == null) {
                    Log.w(
                        LOG_TAG,
                        "No started Activity for ${permissions.joinToString()}; " +
                            "skipping the request and leaving the status to be re-read",
                    )
                    return@withContext null
                }

                val owner = activity as? ActivityResultRegistryOwner
                    ?: throw IllegalStateException(
                        "${activity.javaClass.name} is not an ActivityResultRegistryOwner, so " +
                            "it cannot show a permission dialog; start a ComponentActivity " +
                            "(AppCompatActivity extends it) instead",
                    )

                // From here on, without the wait for an Activity or for another request.
                val asked = clock.markNow()
                requestOn(activity, owner, permissions)?.let { Outcome(it, isShown = asked.elapsedNow() >= SILENT_WITHIN) }
            }
        }

    private suspend fun requestOn(
        activity: Activity,
        owner: ActivityResultRegistryOwner,
        permissions: Array<String>,
    ): Map<String, Boolean>? {
        val request = Pending(nextKey(), activity.javaClass)
        request.activity = WeakReference(activity)
        pending = request

        return try {
            suspendCancellableCoroutine<Map<String, Boolean>?> { continuation ->
                request.continuation = continuation
                continuation.invokeOnCancellation { request.cancelled = true }

                registerOn(owner, request)
                // A registry restored from saved state can hand back a result during register();
                // launching then would show the dialog a second time.
                if (!request.done) request.launcher?.launch(permissions)
            }
        } finally {
            // Result, finish, exception or cancellation: the launcher goes either way, and the
            // cleanup runs on main before the mutex is released, so the next request cannot race
            // it. A cancelled caller's late dialog result is dropped by the registry without a
            // callback.
            forget(request)
            if (request.cancelled) generation++
        }
    }

    private fun registerOn(owner: ActivityResultRegistryOwner, request: Pending) {
        val launcher = owner.activityResultRegistry.register(
            request.key,
            ActivityResultContracts.RequestMultiplePermissions(),
        ) { grants ->
            // An empty map is the system cancelling the dialog (or a request that was dropped);
            // both read as "no answer", not as "denied".
            deliver(request, if (grants.isEmpty()) null else grants)
        }

        // register() hands back a restored result synchronously when the registry kept one, and
        // that resumed the caller while we were inside register(); forget() then saw no launcher
        // to unregister. Do it here instead of leaving a callback registered for nobody.
        if (request.done) {
            launcher.unregister()
        } else {
            request.launcher = launcher
        }
    }

    private fun deliver(request: Pending, grants: Map<String, Boolean>?) {
        val continuation = request.continuation ?: return
        if (request.done) return
        request.done = true
        continuation.resume(grants)
    }

    private fun forget(request: Pending) {
        request.done = true
        if (pending === request) pending = null
        request.launcher?.unregister()
        request.launcher = null
        request.activity = null
    }

    /**
     * The registry key of the next request.
     *
     * Normally the fixed [KEY]: the mutex serializes requests, so one key is enough. A cancelled
     * request is the exception — its dialog stays up, so the registry still has a launch in
     * flight for that key, and androidx keeps a launched key's request code. Registering again
     * under the same key would let that dialog's late result answer the next request. A new
     * generation takes a new key, and the stale request code ends up pointing at a key nobody
     * listens to.
     */
    private fun nextKey(): String = if (generation == 0) KEY else "$KEY#$generation"

    /**
     * The launcher follows the Activity across a configuration change: the old registry saved the
     * key and its request code, so the recreated Activity's registry hands the result to the key
     * once we register it there again.
     */
    override fun onCreated(activity: Activity) {
        val request = pending ?: return
        if (!request.awaitingReRegister) return

        // Only a new instance of the Activity that launched can have the key in its restored
        // registry. Another screen that starts in between must not take the request over, or the
        // launcher's real successor would find nobody registered and the request would hang.
        if (activity.javaClass != request.activityClass) return
        val owner = activity as? ActivityResultRegistryOwner ?: return

        request.awaitingReRegister = false
        request.activity = WeakReference(activity)
        registerOn(owner, request)
    }

    override fun onDestroyed(activity: Activity) {
        val request = pending ?: return
        if (request.activity?.get() !== activity) return

        request.launcher?.unregister()
        request.launcher = null
        request.activity = null

        if (activity.isChangingConfigurations || !activity.isFinishing) {
            // Rotation: the request survives on the next Activity, whose registry restored the
            // pending key.
            request.awaitingReRegister = true
            return
        }

        // Gone for good: there is no dialog result to wait for any more.
        deliver(request, null)
    }

    /** What a request came back with. */
    internal class Outcome(val grants: Map<String, Boolean>, val isShown: Boolean)

    private class Pending(val key: String, val activityClass: Class<out Activity>) {
        var continuation: CancellableContinuation<Map<String, Boolean>?>? = null
        var activity: WeakReference<Activity>? = null
        var launcher: ActivityResultLauncher<Array<String>>? = null
        var awaitingReRegister: Boolean = false
        var done: Boolean = false
        var cancelled: Boolean = false
    }

    internal companion object {
        const val KEY: String = "dev.lowtide.permission.request"
        const val LOG_TAG: String = "kmp-permission"

        /**
         * A refusal without a dialog comes back within this time: 0.2 s on a phone of 2020, more on a
         * busy one. It is generous, because the wrong way round a tap would have no effect at all.
         */
        val SILENT_WITHIN: Duration = 1.5.seconds
    }
}
