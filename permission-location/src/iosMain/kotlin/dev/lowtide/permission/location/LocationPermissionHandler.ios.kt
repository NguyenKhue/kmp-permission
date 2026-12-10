@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.location

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.LimitedReason
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import platform.CoreLocation.CLAccuracyAuthorization
import platform.CoreLocation.CLAuthorizationStatus
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusDenied
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.CoreLocation.kCLAuthorizationStatusRestricted
import platform.Foundation.NSLog
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UIApplicationState
import platform.UIKit.UIApplicationWillResignActiveNotification
import platform.darwin.NSObject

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
 * Foreground location on iOS: `CLLocationManager` authorization plus its accuracy.
 *
 * The manager and its delegate live for the whole process: `CLLocationManager.delegate` is weak,
 * so the delegate is held strongly here, and creating the manager once keeps CoreLocation from
 * firing a fresh authorization callback for every request. `prompt()` uses [PromptWaiter] because
 * CoreLocation reports changes, not the moment the prompt closes.
 */
internal class LocationIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = listOf("NSLocationWhenInUseUsageDescription")

    private val waiter = PromptWaiter()

    // Strong reference on purpose: the manager's delegate property does not retain it.
    private val delegate = LocationDelegate(waiter)

    // Lazy because the app may never ask about location, and CLLocationManager wants a main run
    // loop: creating it eagerly from a background thread would be a problem the caller never sees.
    private val manager: CLLocationManager by lazy {
        CLLocationManager().also { it.delegate = delegate }
    }

    override suspend fun status(): PermissionStatus {
        // CLAccuracyAuthorization is a Kotlin enum, so a case from a newer iOS throws at the
        // interop boundary instead of arriving as an unknown number. Full accuracy is the safe
        // fold: it never claims more access than the app really has.
        val reduced = runCatching {
            manager.accuracyAuthorization ==
                CLAccuracyAuthorization.CLAccuracyAuthorizationReducedAccuracy
        }.getOrElse { error ->
            NSLog("kmp-permission: could not read location accuracy: $error")
            false
        }
        return locationStatusOf(manager.authorizationStatus, reduced)
    }

    override suspend fun prompt() {
        // A prompt from a background app is not shown and CoreLocation never calls back, so there
        // is nothing to wait for; the status read will pick up the answer whenever it comes.
        if (UIApplication.sharedApplication.applicationState !=
            UIApplicationState.UIApplicationStateActive
        ) {
            return
        }

        // Observers are registered only while the prompt is up: a resign/active pair from any
        // other moment of the app's life must not be mistaken for this prompt closing.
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
        try {
            waiter.await { manager.requestWhenInUseAuthorization() }
        } finally {
            center.removeObserver(resigned)
            center.removeObserver(becameActive)
        }
    }
}

/**
 * The CoreLocation delegate: one callback, forwarded to [PromptWaiter] as "determined or not".
 *
 * It exists because CLLocationManager reports through a delegate rather than a completion
 * handler, and it is separate from the handler so the decision logic stays testable without
 * CoreLocation.
 */
internal class LocationDelegate(
    private val waiter: PromptWaiter,
) : NSObject(), CLLocationManagerDelegateProtocol {

    override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) {
        waiter.onAuthorizationChanged(
            determined = manager.authorizationStatus != kCLAuthorizationStatusNotDetermined,
        )
    }
}

internal actual fun locationHandler(): PermissionHandler = LocationIosHandler()
