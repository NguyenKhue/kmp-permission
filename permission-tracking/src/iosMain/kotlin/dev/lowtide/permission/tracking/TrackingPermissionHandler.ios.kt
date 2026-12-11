@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.tracking

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.AppTrackingTransparency.ATTrackingManager
import platform.AppTrackingTransparency.ATTrackingManagerAuthorizationStatusAuthorized
import platform.AppTrackingTransparency.ATTrackingManagerAuthorizationStatusDenied
import platform.AppTrackingTransparency.ATTrackingManagerAuthorizationStatusNotDetermined
import platform.AppTrackingTransparency.ATTrackingManagerAuthorizationStatusRestricted
import platform.Foundation.NSLog
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationState
import kotlin.coroutines.resume

/**
 * Maps AppTrackingTransparency's answer to the library's seven statuses.
 *
 * `authorized` is the grant, `denied` the refusal Settings can change, and `restricted` the refusal
 * a parent or profile owns. The constants are `NSUInteger`, so the raw value is a [ULong]. A value
 * this version does not know comes from a newer iOS than the SDK it was compiled with; reading it
 * as [PermissionStatus.PermanentlyDenied] is the safe fold and the log line is there to diagnose
 * the day it happens.
 */
internal fun trackingStatusOf(raw: ULong): PermissionStatus = when (raw) {
    ATTrackingManagerAuthorizationStatusNotDetermined -> PermissionStatus.NotDetermined
    ATTrackingManagerAuthorizationStatusRestricted -> PermissionStatus.Restricted
    ATTrackingManagerAuthorizationStatusDenied -> PermissionStatus.PermanentlyDenied
    ATTrackingManagerAuthorizationStatusAuthorized -> PermissionStatus.Granted
    else -> {
        NSLog(
            "kmp-permission: unknown ATTrackingManagerAuthorizationStatus $raw, " +
                "reading it as permanently denied",
        )
        PermissionStatus.PermanentlyDenied
    }
}

/**
 * Ad tracking on iOS: `ATTrackingManager` authorization, prompted only from an active app.
 *
 * iOS shows the ATT prompt only when the app is in the foreground; a request from any other state
 * is dropped without a completion, so [prompt] returns at once there and the caller re-reads
 * whatever the status is. Asking again after a decision is a silent no-op, which is why the
 * controller only reaches [prompt] from `notDetermined` (plus the EU's yearly re-prompt, when the
 * system reports `notDetermined` again).
 */
internal class TrackingIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = listOf("NSUserTrackingUsageDescription")

    override suspend fun status(): PermissionStatus =
        trackingStatusOf(ATTrackingManager.trackingAuthorizationStatus)

    override suspend fun prompt() {
        // A request from a background app is dropped and its completion never arrives; there is
        // nothing to wait for, and the next status read picks up the answer whenever it comes.
        if (UIApplication.sharedApplication.applicationState !=
            UIApplicationState.UIApplicationStateActive
        ) {
            return
        }

        // The completion may arrive on any queue and may arrive twice; the continuation is
        // resumed once, and a resume after cancellation is dropped instead of crashing.
        suspendCancellableCoroutine<Unit> { continuation ->
            ATTrackingManager.requestTrackingAuthorizationWithCompletionHandler { _: ULong ->
                if (continuation.isActive) continuation.resume(Unit)
            }
        }
    }
}

internal actual fun trackingHandler(): PermissionHandler = TrackingIosHandler()
