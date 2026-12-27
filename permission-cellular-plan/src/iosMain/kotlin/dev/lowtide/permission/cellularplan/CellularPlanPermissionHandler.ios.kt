@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.cellularplan

import kotlinx.cinterop.cValue
import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import dev.lowtide.permission.cellularplan.bridge.KPCellularPlanBridge
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSCocoaErrorDomain
import platform.Foundation.NSLog
import platform.Foundation.NSOperatingSystemVersion
import platform.Foundation.NSProcessInfo
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.coroutines.resume

/**
 * Maps CoreTelephony's plan answer to the library's seven statuses.
 *
 * `authorized` is the grant and `notAuthorized` the refusal Settings can change. `restricted` is
 * the refusal a carrier or profile owns, and `notSupported` means the line has no cellular plan or
 * the device cannot report one — there is nothing to unlock, so it reads
 * [PermissionStatus.Unavailable]. The numbers are Apple's own, and `-1` is `KPCellularPlanBridge` on an
 * iOS without these calls. A value this version does not know comes from a newer iOS than the SDK
 * it was compiled with; reading it as [PermissionStatus.PermanentlyDenied] is the safe fold and the
 * log line is there to diagnose the day it happens.
 */
internal fun cellularPlanStatusOf(raw: Long): PermissionStatus = when (raw) {
    -1L -> PermissionStatus.Unavailable
    0L -> PermissionStatus.PermanentlyDenied
    1L -> PermissionStatus.Granted
    2L -> PermissionStatus.Restricted
    3L -> PermissionStatus.Unavailable
    else -> {
        NSLog(
            "kmp-permission: unknown CTCellularPlanStatusAuthorization $raw, " +
                "reading it as permanently denied",
        )
        PermissionStatus.PermanentlyDenied
    }
}

/**
 * Cellular-plan status on iOS 27+: `CTCellularPlanStatus` for one phone number.
 *
 * The status belongs to a line, not to the app, which is why the permission takes a number. Below
 * iOS 27 the authorization methods do not exist, so the status is [PermissionStatus.Unavailable]
 * and [prompt] does nothing. A failed read is not a user's answer: it logs and reads
 * [PermissionStatus.NotDetermined], the same way the Game Center handler treats an error.
 *
 * The entitlement Apple issues for cellular-plan status is the app's job; no `Info.plist` key is
 * involved. Both calls report through a completion handler, which may arrive on any queue;
 * [status] and [prompt] hop to the main queue and resume exactly once.
 */
internal class CellularPlanStatusIosHandler(
    private val phoneNumber: String,
) : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = emptyList()

    override suspend fun status(): PermissionStatus {
        if (!isSupported()) return PermissionStatus.Unavailable

        return suspendCancellableCoroutine { continuation ->
            KPCellularPlanBridge.statusForPhoneNumber(phoneNumber) { raw, error ->
                dispatch_async(dispatch_get_main_queue()) {
                    if (!continuation.isActive) return@dispatch_async
                    if (error != null) {
                        NSLog("kmp-permission: cellular-plan status failed: $error")
                        // NSXPCConnectionInvalid: the cellular-plan service does not exist on this
                        // device (the simulator, an iPad without cellular), so nothing can be asked.
                        val noService = error.domain == NSCocoaErrorDomain && error.code == 4099L
                        continuation.resume(
                            if (noService) PermissionStatus.Unavailable else PermissionStatus.NotDetermined,
                        )
                    } else {
                        continuation.resume(cellularPlanStatusOf(raw))
                    }
                }
            }
        }
    }

    override suspend fun prompt() {
        if (!isSupported()) return

        suspendCancellableCoroutine<Unit> { continuation ->
            KPCellularPlanBridge.requestForPhoneNumber(phoneNumber) { _, _ ->
                dispatch_async(dispatch_get_main_queue()) {
                    if (continuation.isActive) continuation.resume(Unit)
                }
            }
        }
    }
}

/** Whether this process runs an OS that has cellular-plan authorization (iOS 27 and later). */
private fun isSupported(): Boolean =
    NSProcessInfo.processInfo.isOperatingSystemAtLeastVersion(
        cValue<NSOperatingSystemVersion> { majorVersion = 27; minorVersion = 0; patchVersion = 0 },
    )

internal actual fun cellularPlanStatusHandler(phoneNumber: String): PermissionHandler =
    CellularPlanStatusIosHandler(phoneNumber)
