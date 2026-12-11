@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.criticalmessaging

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSLog
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import swiftPMImport.dev.lowtide.permission.permission.critical.messaging.KPCriticalMessagingBridge
import kotlin.coroutines.resume

/**
 * Maps the aggregate answer of `KPCriticalMessagingBridge` to the library's seven statuses.
 *
 * The bridge returns `-1` when the API is missing (iOS < 18.2) or a call threw, `0` when no
 * recipient is denied but not every one is approved, `1` when any recipient is denied, and `2`
 * when every recipient is approved. Critical messaging has no `restricted` answer. Anything else
 * is an answer a newer SDK added and reads [PermissionStatus.PermanentlyDenied] with a log line
 * rather than a false grant.
 */
internal fun criticalMessagingStatusOf(raw: Long): PermissionStatus = when (raw) {
    -1L -> PermissionStatus.Unavailable
    0L -> PermissionStatus.NotDetermined
    1L -> PermissionStatus.PermanentlyDenied
    2L -> PermissionStatus.Granted
    else -> {
        NSLog(
            "kmp-permission: unknown critical messaging authorization status $raw, " +
                "reading it as permanently denied",
        )
        PermissionStatus.PermanentlyDenied
    }
}

/**
 * Critical messaging on iOS: per-recipient authorization through `MSCriticalSMSMessenger`.
 *
 * Both the status and the request are `async throws`, so the bridge reports through a completion
 * and this handler suspends on it. The app declares `NSCriticalMessagingUsageDescription` and
 * needs the `com.apple.developer.messages.critical-messaging` entitlement.
 */
internal class CriticalMessagingIosHandler(
    private val recipients: List<String>,
) : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> =
        listOf("NSCriticalMessagingUsageDescription")

    override suspend fun status(): PermissionStatus = suspendCancellableCoroutine { continuation ->
        KPCriticalMessagingBridge.statusForRecipients(recipients) { raw ->
            dispatch_async(dispatch_get_main_queue()) {
                if (continuation.isActive) {
                    continuation.resume(criticalMessagingStatusOf(raw))
                }
            }
        }
    }

    override suspend fun prompt() {
        // The alerts appear one recipient at a time and the callback may arrive on any queue; it
        // hops to the main queue so the continuation is resumed where the controller expects it,
        // and a resume after cancellation is dropped instead of crashing.
        suspendCancellableCoroutine<Unit> { continuation ->
            KPCriticalMessagingBridge.requestForRecipients(recipients) { _ ->
                dispatch_async(dispatch_get_main_queue()) {
                    if (continuation.isActive) continuation.resume(Unit)
                }
            }
        }
    }
}

internal actual fun criticalMessagingHandler(recipients: List<String>): PermissionHandler =
    CriticalMessagingIosHandler(recipients)
