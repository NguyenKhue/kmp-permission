@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.location

import kotlinx.cinterop.cValue
import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.LimitedReason
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.CoreLocation.CLAccuracyAuthorization
import platform.CoreLocation.CLAuthorizationStatus
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusDenied
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.CoreLocation.kCLAuthorizationStatusRestricted
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSBundle
import platform.Foundation.NSFileManager
import platform.Foundation.NSLog
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperatingSystemVersion
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UIApplicationState
import platform.UIKit.UIApplicationWillResignActiveNotification
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.concurrent.Volatile
import kotlin.coroutines.resume

/**
 * Maps CoreLocation's answer to the library's seven statuses.
 *
 * [reducedAccuracy] only matters for an authorized manager: "Allow Once"/"While Using" with
 * approximate accuracy is [PermissionStatus.Limited], the state with an upgrade path, not a grant.
 * A value this version does not know reads as permanently denied and logs, like the other
 * handlers.
 */
internal fun locationStatusOf(
    raw: CLAuthorizationStatus,
    reducedAccuracy: Boolean,
): PermissionStatus = when (raw) {
    kCLAuthorizationStatusNotDetermined -> PermissionStatus.NotDetermined
    kCLAuthorizationStatusRestricted -> PermissionStatus.Restricted
    kCLAuthorizationStatusDenied -> PermissionStatus.PermanentlyDenied
    kCLAuthorizationStatusAuthorizedWhenInUse,
    kCLAuthorizationStatusAuthorizedAlways -> if (reducedAccuracy) {
        PermissionStatus.Limited(LimitedReason.ApproximateLocation)
    } else {
        PermissionStatus.Granted
    }
    else -> {
        NSLog(
            "kmp-permission: unknown CLAuthorizationStatus $raw, " +
                "reading it as permanently denied",
        )
        PermissionStatus.PermanentlyDenied
    }
}

/**
 * Maps CoreLocation's answer to the background-permission statuses.
 *
 * Always is the grant; When-In-Use is the partial state whose upgrade is the second request. There
 * is no accuracy here on purpose: precise or approximate foreground access is [LocationPermission]'s
 * business, and Always with reduced accuracy is still background access, so it reads as a grant. A
 * value this version does not know reads as permanently denied and logs.
 */
internal fun locationAlwaysStatusOf(raw: CLAuthorizationStatus): PermissionStatus = when (raw) {
    kCLAuthorizationStatusNotDetermined -> PermissionStatus.NotDetermined
    kCLAuthorizationStatusAuthorizedWhenInUse ->
        PermissionStatus.Limited(LimitedReason.ForegroundLocationOnly)
    kCLAuthorizationStatusAuthorizedAlways -> PermissionStatus.Granted
    kCLAuthorizationStatusDenied -> PermissionStatus.PermanentlyDenied
    kCLAuthorizationStatusRestricted -> PermissionStatus.Restricted
    else -> {
        NSLog(
            "kmp-permission: unknown CLAuthorizationStatus $raw, " +
                "reading it as permanently denied",
        )
        PermissionStatus.PermanentlyDenied
    }
}

/**
 * Foreground location on iOS: `CLLocationManager` authorization plus its accuracy.
 *
 * The manager and its delegate live for the whole process: `CLLocationManager.delegate` is weak,
 * so the delegate is held strongly by [SharedLocationManager], and creating the manager once keeps
 * CoreLocation from firing a fresh authorization callback for every request. The manager is shared
 * with [LocationAlwaysIosHandler], because CoreLocation has one authorization per app, not one per
 * request kind, and two managers would each fire a callback for the same change.
 *
 * `prompt()` uses [PromptWaiter] because CoreLocation reports changes, not the moment the prompt
 * closes.
 */
internal class LocationIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = listOf("NSLocationWhenInUseUsageDescription")

    private val waiter = PromptWaiter()

    override fun statusNow(): PermissionStatus {
        // CLAccuracyAuthorization is a Kotlin enum, so a case from a newer iOS throws at the
        // interop boundary instead of arriving as an unknown number. Full accuracy is the safe
        // fold: it never claims more access than the app really has.
        val reduced = runCatching {
            SharedLocationManager.manager.accuracyAuthorization ==
                CLAccuracyAuthorization.CLAccuracyAuthorizationReducedAccuracy
        }.getOrElse { error ->
            NSLog("kmp-permission: could not read location accuracy: $error")
            false
        }
        return locationStatusOf(SharedLocationManager.authorization, reduced)
    }

    override suspend fun prompt() {
        // A prompt from a background app is not shown and CoreLocation never calls back, so there
        // is nothing to wait for; the status read will pick up the answer whenever it comes.
        if (UIApplication.sharedApplication.applicationState !=
            UIApplicationState.UIApplicationStateActive
        ) {
            return
        }

        awaitLocationPrompt(waiter, ::isDetermined) {
            SharedLocationManager.manager.requestWhenInUseAuthorization()
        }
    }
}

/**
 * Background location on iOS: When-In-Use first, then the Always upgrade, once.
 *
 * `canPrompt` is what encodes the two steps: `notDetermined` still has the foreground prompt to
 * show, and When-In-Use can be upgraded only while the app has not asked for Always yet.
 * [LocationAlwaysAsked] remembers that, because iOS ignores a second `requestAlwaysAuthorization`
 * without calling anything back: without the flag the second request would look like a prompt that
 * never showed.
 *
 * The Always prompt resigns the app when it closes, so [PromptWaiter] sees that. It still gets a
 * [alwaysNoPromptLimit], because iOS ignores the request after "Allow Once": that ends with no event
 * at all, and must not hold the controller's mutex. A prompt the user is still reading looks the
 * same. Nothing tells the two apart: a `CLServiceSession` reports the same for both, and the keyboard
 * focus moves to the prompt on iOS 27.3 but not on 27.2 (checked on the simulator). The controller
 * takes both for a prompt that was shown: a popup over the one being read would be worse than one tap
 * without an effect, and the next tap leads to Settings.
 */
internal class LocationAlwaysIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = listOf(
        "NSLocationWhenInUseUsageDescription",
        "NSLocationAlwaysAndWhenInUseUsageDescription",
    )

    private val waiter = PromptWaiter()

    override fun statusNow(): PermissionStatus =
        locationAlwaysStatusOf(SharedLocationManager.authorization)

    override fun canPrompt(current: PermissionStatus): Boolean = when {
        current == PermissionStatus.NotDetermined -> true
        current == PermissionStatus.Limited(LimitedReason.ForegroundLocationOnly) ->
            !LocationAlwaysAsked.asked
        else -> false
    }

    override suspend fun prompt() {
        // Same rule as foreground location: a background app would never see the alert.
        if (UIApplication.sharedApplication.applicationState !=
            UIApplicationState.UIApplicationStateActive
        ) {
            return
        }

        when (val current = status()) {
            PermissionStatus.NotDetermined -> awaitLocationPrompt(waiter, ::isDetermined) {
                SharedLocationManager.manager.requestWhenInUseAuthorization()
            }
            is PermissionStatus.Limited ->
                // The flag makes this once even if a caller reaches prompt() without
                // consulting canPrompt(): iOS would ignore the repeat without calling back.
                if (current.reason == LimitedReason.ForegroundLocationOnly &&
                    !LocationAlwaysAsked.asked
                ) {
                    // Set before requesting, so every later call (including one
                    // that runs while the prompt is still up) reads the upgrade as already asked.
                    LocationAlwaysAsked.asked = true
                    // Only a move away from when-in-use answers this prompt: the manager's own
                    // creation callback reports when-in-use too, and must not end the wait.
                    awaitLocationPrompt(
                        waiter,
                        finishesOn = { it != kCLAuthorizationStatusAuthorizedWhenInUse },
                        noPromptLimit = alwaysNoPromptLimit,
                    ) {
                        SharedLocationManager.manager.requestAlwaysAuthorization()
                    }
                }
            else -> Unit
        }
    }
}

/**
 * Precise location on iOS 14+: When-In-Use first, then the temporary full-accuracy upgrade.
 *
 * The status is [LocationPermission]'s, because CoreLocation has one authorization and one accuracy
 * per app. What differs is [canPrompt]: `Limited` with [LimitedReason.ApproximateLocation] is a
 * state with an upgrade path here, while a plain [LocationPermission] request treats it as already
 * answered. `notDetermined` still has the When-In-Use prompt to show, so the first call is the
 * same request as [LocationPermission]'s.
 *
 * The upgrade calls `requestTemporaryFullAccuracyAuthorizationWithPurposeKey` with the caller's
 * purpose key. It is temporary — full accuracy lasts until the app spends long enough in the
 * background or restarts — and iOS looks the reason up in
 * `NSLocationTemporaryUsageDescriptionDictionary`, so the key must be in that dictionary. The
 * completion arrives on an arbitrary queue, hops to the main queue, and resumes once.
 */
internal class PreciseLocationIosHandler(
    private val purposeKey: String,
) : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = listOf(
        "NSLocationWhenInUseUsageDescription",
        "NSLocationTemporaryUsageDescriptionDictionary",
    )

    private val waiter = PromptWaiter()

    override fun statusNow(): PermissionStatus {
        if (!isPreciseLocationSupported()) return PermissionStatus.Unavailable
        val reduced = runCatching {
            SharedLocationManager.manager.accuracyAuthorization ==
                CLAccuracyAuthorization.CLAccuracyAuthorizationReducedAccuracy
        }.getOrElse { error ->
            NSLog("kmp-permission: could not read location accuracy: $error")
            false
        }
        return locationStatusOf(SharedLocationManager.authorization, reduced)
    }

    override fun canPrompt(current: PermissionStatus): Boolean = when (current) {
        PermissionStatus.NotDetermined -> true
        PermissionStatus.Limited(LimitedReason.ApproximateLocation) -> true
        else -> false
    }

    override suspend fun prompt() {
        if (!isPreciseLocationSupported()) return

        // Same rule as the other location prompts: a background app would never see the alert.
        if (UIApplication.sharedApplication.applicationState !=
            UIApplicationState.UIApplicationStateActive
        ) {
            return
        }

        when (val current = status()) {
            PermissionStatus.NotDetermined ->
                awaitLocationPrompt(waiter, ::isDetermined) {
                    SharedLocationManager.manager.requestWhenInUseAuthorization()
                }

            PermissionStatus.Limited(LimitedReason.ApproximateLocation) -> {
                requirePurposeKey(purposeKey)
                suspendCancellableCoroutine<Unit> { continuation ->
                    SharedLocationManager.manager
                        .requestTemporaryFullAccuracyAuthorizationWithPurposeKey(purposeKey) { _ ->
                            dispatch_async(dispatch_get_main_queue()) {
                                if (continuation.isActive) continuation.resume(Unit)
                            }
                        }
                }
            }

            else -> Unit
        }
    }
}

/** Whether this process runs an OS that has the accuracy APIs (iOS 14 and later). */
private fun isPreciseLocationSupported(): Boolean =
    NSProcessInfo.processInfo.isOperatingSystemAtLeastVersion(
        cValue<NSOperatingSystemVersion> { majorVersion = 14; minorVersion = 0; patchVersion = 0 },
    )

/**
 * Fails when the purpose key is not in `NSLocationTemporaryUsageDescriptionDictionary`.
 *
 * The controller checks that the dictionary exists; only the handler can see inside it. Naming the
 * key in the exception turns a silent no-prompt into an actionable programming error, the same way
 * the controller names a missing usage string.
 */
private fun requirePurposeKey(purposeKey: String) {
    val dictionary =
        NSBundle.mainBundle.objectForInfoDictionaryKey(
            "NSLocationTemporaryUsageDescriptionDictionary",
        ) as? Map<*, *>
    if (dictionary?.containsKey(purposeKey) != true) {
        throw IllegalStateException(
            "$purposeKey is not a key in NSLocationTemporaryUsageDescriptionDictionary. Add " +
                "<key>$purposeKey</key> with the reason the app needs full location accuracy: " +
                "iOS shows the temporary full-accuracy prompt with that string.",
        )
    }
}

/**
 * How long the Always upgrade wait lasts without a resign. What the user answers after that is in the
 * status, which an app reads again when it becomes active.
 */
private val alwaysNoPromptLimit: Duration = 2.seconds

/**
 * Whether iOS was asked for Always since the permission was last undetermined.
 *
 * iOS shows that prompt once and ignores every later request without a word, also those of a later
 * launch. So it is kept in an empty file, which is there or not, and goes with the app like the
 * permission does. It is not in `UserDefaults`, because those need an entry in the privacy manifest
 * of every app that uses this library.
 *
 * `internal` so a test can start each case as an app that was just installed.
 */
internal object LocationAlwaysAsked {

    // What the file says, read once. It also holds while the disk refuses to write.
    @Volatile
    private var known: Boolean? = null

    /** True from the moment the app first asked for Always. */
    var asked: Boolean
        get() = known ?: marker.let { it != null && files.fileExistsAtPath(it) }.also { known = it }
        set(value) {
            if (value == asked) return
            known = value
            val path = marker ?: return
            if (value) {
                files.createDirectoryAtPath(path.substringBeforeLast('/'), true, null, null)
                files.createFileAtPath(path, null, null)
            } else {
                files.removeItemAtPath(path, null)
            }
        }

    /**
     * To be told each authorization that is read, for whichever permission. An undetermined one means
     * that iOS asks from the beginning again ("Allow Once" is over, or "Ask Next Time" in Settings),
     * the Always prompt included.
     */
    fun onRead(status: CLAuthorizationStatus) {
        if (status == kCLAuthorizationStatusNotDetermined) asked = false
    }

    /** What a launch does: only the file is left. For tests. */
    fun startOver() {
        known = null
    }

    private val files get() = NSFileManager.defaultManager

    private val marker: String?
        get() = NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true)
            .firstOrNull()?.let { "$it/dev.lowtide.permission/location-always-asked" }
}

/**
 * The one `CLLocationManager` of this module, shared by both location handlers.
 *
 * CoreLocation keeps a single authorization per app; a manager per handler would ask twice and
 * report every change twice. The manager is lazy because the app may never ask about location and
 * `CLLocationManager` wants a main run loop: creating it eagerly from a background thread would be
 * a problem the caller never sees. The delegate is held strongly here, because the manager's
 * `delegate` property does not retain it.
 */
internal object SharedLocationManager {

    private val delegate = LocationDelegate()

    val manager: CLLocationManager by lazy {
        CLLocationManager().also { it.delegate = delegate }
    }

    /** What the app holds now. Every permission reads it here, so that [LocationAlwaysAsked] knows. */
    val authorization: CLAuthorizationStatus
        get() = manager.authorizationStatus.also(LocationAlwaysAsked::onRead)

    /** Starts forwarding authorization changes to [waiter]; called while a prompt is awaited. */
    fun add(waiter: PromptWaiter, finishesOn: (CLAuthorizationStatus) -> Boolean) {
        delegate.add(waiter, finishesOn)
    }

    /** Stops forwarding to [waiter]; safe when it was never added. */
    fun remove(waiter: PromptWaiter) {
        delegate.remove(waiter)
    }
}

/** The when-in-use prompt is answered by any status other than `notDetermined`. */
private fun isDetermined(status: CLAuthorizationStatus): Boolean =
    status != kCLAuthorizationStatusNotDetermined

/**
 * Registers the prompt observers and the shared delegate's waiter, requests the prompt, waits.
 *
 * Observers exist only while the prompt is up: a resign/active pair from any other moment of the
 * app's life must not be mistaken for this prompt closing.
 */
private suspend fun awaitLocationPrompt(
    waiter: PromptWaiter,
    finishesOn: (CLAuthorizationStatus) -> Boolean,
    noPromptLimit: Duration? = null,
    start: () -> Unit,
) {
    val center = NSNotificationCenter.defaultCenter
    val resigned = center.addObserverForName(
        UIApplicationWillResignActiveNotification,
        null,
        NSOperationQueue.mainQueue,
    ) { waiter.onWillResignActive() }
    val becameActive = center.addObserverForName(
        UIApplicationDidBecomeActiveNotification,
        null,
        NSOperationQueue.mainQueue,
    ) { waiter.onDidBecomeActive() }
    SharedLocationManager.add(waiter, finishesOn)
    try {
        waiter.await(noPromptLimit, start)
    } finally {
        SharedLocationManager.remove(waiter)
        center.removeObserver(resigned)
        center.removeObserver(becameActive)
    }
}

/**
 * The CoreLocation delegate: one callback, forwarded to every waiting [PromptWaiter].
 *
 * It exists because CLLocationManager reports through a delegate rather than a completion
 * handler, and it is separate from the handlers so the decision logic stays testable without
 * CoreLocation.
 */
internal class LocationDelegate : NSObject(), CLLocationManagerDelegateProtocol {

    // Each waiter with the statuses that answer its prompt.
    private val waiters = mutableMapOf<PromptWaiter, (CLAuthorizationStatus) -> Boolean>()

    fun add(waiter: PromptWaiter, finishesOn: (CLAuthorizationStatus) -> Boolean) {
        waiters[waiter] = finishesOn
    }

    fun remove(waiter: PromptWaiter) {
        waiters.remove(waiter)
    }

    override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) {
        // Each waiter decides whether this status answers its prompt. A copy, because a waiter
        // may unregister itself while being told.
        val status = manager.authorizationStatus
        waiters.toList().forEach { (waiter, finishesOn) ->
            waiter.onAuthorizationChanged(determined = finishesOn(status))
        }
    }
}

internal actual fun locationHandler(): PermissionHandler = LocationIosHandler()

internal actual fun locationAlwaysHandler(): PermissionHandler = LocationAlwaysIosHandler()

internal actual fun preciseLocationHandler(purposeKey: String): PermissionHandler =
    PreciseLocationIosHandler(purposeKey)
