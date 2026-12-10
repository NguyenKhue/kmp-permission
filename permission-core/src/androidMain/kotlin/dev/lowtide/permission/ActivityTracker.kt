package dev.lowtide.permission

import android.app.Activity
import android.app.Application
import android.os.Bundle
import java.lang.ref.WeakReference
import kotlin.time.Duration
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The Activities that are currently started, most recently started last.
 *
 * Started rather than resumed: an `ActivityResultRegistry` launches its dialog fine from
 * `onStart`, and a dialog or a translucent Activity on top pauses us without backgrounding the
 * app, so a resumed-only holder would be empty exactly while the permission dialog is up.
 *
 * Activities are held through [WeakReference] and dropped on stop and destroy, so a tracker that
 * lives as long as the Application can never keep an Activity alive. The lifecycle callbacks
 * arrive on the main thread and every method here assumes it; a caller on another thread hops
 * through `Dispatchers.Main` first.
 */
internal class ActivityTracker : Application.ActivityLifecycleCallbacks {

    private val started = mutableListOf<WeakReference<Activity>>()

    // Completed from onActivityStarted, which is the only moment a waiting requester can be
    // served. A list rather than a single slot so a second waiter cannot silently replace one.
    private val waiters = mutableListOf<CompletableDeferred<Activity>>()

    private val listeners = mutableListOf<Listener>()

    /** The most recently started Activity that is still started, or null when none is. */
    fun top(): Activity? {
        started.removeAll { it.get() == null }
        return started.lastOrNull()?.get()
    }

    /**
     * [top] when there is one, else suspends until the next Activity starts, for at most [timeout].
     *
     * Null means nothing started in time. A request made while the app is transitioning between
     * two Activities is the case this covers: the next `onActivityStarted` arrives well inside a
     * second, whereas an app that is genuinely in the background has no Activity to show a dialog
     * on and the caller gets null straight back.
     */
    suspend fun awaitTop(timeout: Duration): Activity? {
        top()?.let { return it }

        val waiter = CompletableDeferred<Activity>()
        waiters += waiter
        return try {
            withTimeoutOrNull(timeout) { waiter.await() }
        } finally {
            waiters -= waiter
        }
    }

    fun addListener(listener: Listener) {
        if (listener !in listeners) listeners += listener
    }

    fun removeListener(listener: Listener) {
        listeners -= listener
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        // A copy: a listener may add or remove one while being called.
        listeners.toList().forEach { it.onCreated(activity) }
    }

    override fun onActivityStarted(activity: Activity) {
        // A start can follow a stop without a destroy (restart), so drop any older entry first.
        started.removeAll { it.get() == null || it.get() === activity }
        started += WeakReference(activity)

        val waiting = waiters.toList()
        waiters.clear()
        waiting.forEach { it.complete(activity) }
    }

    override fun onActivityResumed(activity: Activity) = Unit

    override fun onActivityPaused(activity: Activity) = Unit

    override fun onActivityStopped(activity: Activity) {
        started.removeAll { it.get() == null || it.get() === activity }
    }

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

    override fun onActivityDestroyed(activity: Activity) {
        started.removeAll { it.get() == null || it.get() === activity }
        listeners.toList().forEach { it.onDestroyed(activity) }
    }

    /**
     * Told about every Activity's creation and destruction, so a launcher registered on one
     * instance follows the Activity across a configuration change.
     */
    internal interface Listener {
        fun onCreated(activity: Activity)

        fun onDestroyed(activity: Activity)
    }
}
