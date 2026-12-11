@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.motion

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import platform.CoreMotion.CMAuthorizationStatusAuthorized
import platform.CoreMotion.CMAuthorizationStatusDenied
import platform.CoreMotion.CMAuthorizationStatusNotDetermined
import platform.CoreMotion.CMAuthorizationStatusRestricted
import platform.CoreMotion.CMMotionActivityManager
import platform.Foundation.NSDate
import platform.Foundation.NSLog
import platform.Foundation.NSOperationQueue

/**
 * Maps CoreMotion's answer to the library's seven statuses.
 *
 * `authorized` is the grant, `denied` the refusal Settings can change, and `restricted` the refusal
 * a parent or profile owns. A value this version does not know comes from a newer iOS than the SDK
 * it was compiled with; reading it as [PermissionStatus.PermanentlyDenied] is the safe fold and the
 * log line is there to diagnose the day it happens.
 */
internal fun motionStatusOf(raw: Long): PermissionStatus = when (raw) {
    CMAuthorizationStatusNotDetermined -> PermissionStatus.NotDetermined
    CMAuthorizationStatusRestricted -> PermissionStatus.Restricted
    CMAuthorizationStatusDenied -> PermissionStatus.PermanentlyDenied
    CMAuthorizationStatusAuthorized -> PermissionStatus.Granted
    else -> {
        NSLog(
            "kmp-permission: unknown CMAuthorizationStatus $raw, reading it as permanently denied",
        )
        PermissionStatus.PermanentlyDenied
    }
}

/**
 * Motion on iOS: `CMMotionActivityManager` authorization, prompted by a throwaway query.
 *
 * CoreMotion has no request API: the prompt appears the first time an app queries activity data.
 * A query from now to now asks for nothing but still triggers the purpose-string prompt, and its
 * handler is only a nudge for [AuthorizationPoller] — it reports the query, not the answer. A
 * device without the activity coprocessor (the simulator, for one) reads
 * [PermissionStatus.Unavailable] from `isActivityAvailable()`: no prompt can bring a sensor that
 * does not exist, and the controller then never asks.
 */
internal class MotionIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = listOf("NSMotionUsageDescription")

    private val poller = AuthorizationPoller(
        isDetermined = {
            CMMotionActivityManager.authorizationStatus() != CMAuthorizationStatusNotDetermined
        },
    )

    // Non-null only while a prompt is awaited: the query needs its manager alive to report.
    private var manager: CMMotionActivityManager? = null

    override suspend fun status(): PermissionStatus =
        if (!CMMotionActivityManager.isActivityAvailable()) {
            PermissionStatus.Unavailable
        } else {
            motionStatusOf(CMMotionActivityManager.authorizationStatus())
        }

    override suspend fun prompt() {
        // Nothing to ask for on hardware that cannot record activity; asking would also have no
        // callback to wait for.
        if (!CMMotionActivityManager.isActivityAvailable()) return

        try {
            val queryManager = CMMotionActivityManager()
            manager = queryManager
            poller.await {
                // The dates are irrelevant: the query is only the excuse CoreMotion needs to show
                // the prompt. The handler ignores its result and lets the poller read the status.
                queryManager.queryActivityStartingFromDate(
                    NSDate(),
                    NSDate(),
                    NSOperationQueue.mainQueue,
                ) { _, _ -> poller.onEvent() }
            }
        } finally {
            manager = null
        }
    }
}

internal actual fun motionHandler(): PermissionHandler = MotionIosHandler()
