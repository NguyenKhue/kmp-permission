@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.finance

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSLog
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import swiftPMImport.dev.lowtide.permission.permission.finance.KPFinanceBridge
import kotlin.coroutines.resume

/**
 * Maps the raw answer of `KPFinanceBridge` to the library's seven statuses.
 *
 * The bridge returns `-1` when FinanceKit is missing (iOS < 17.4) or a FinanceKit call threw, `0`
 * for `notDetermined`, `1` for `denied` and `2` for `authorized`. Anything else is a status a newer
 * SDK added and reads [PermissionStatus.PermanentlyDenied] with a log line rather than a false
 * grant.
 */
internal fun financeStatusOf(raw: Long): PermissionStatus = when (raw) {
    -1L -> PermissionStatus.Unavailable
    0L -> PermissionStatus.NotDetermined
    1L -> PermissionStatus.PermanentlyDenied
    2L -> PermissionStatus.Granted
    else -> {
        NSLog(
            "kmp-permission: unknown FinanceKit authorization status $raw, " +
                "reading it as permanently denied",
        )
        PermissionStatus.PermanentlyDenied
    }
}

/**
 * Financial data on iOS: FinanceKit authorization for bank accounts and transactions.
 *
 * Both the status and the request are `async throws` in Swift, so the bridge reports through a
 * completion and this handler suspends on it. The app needs the FinanceKit entitlement and
 * `NSFinancialDataUsageDescription`; without the entitlement the bridge reports unavailable rather
 * than a refusal the user never made.
 */
internal class FinanceIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = listOf("NSFinancialDataUsageDescription")

    override suspend fun status(): PermissionStatus =
        suspendCancellableCoroutine { continuation ->
            KPFinanceBridge.statusWithCompletion { raw ->
                dispatch_async(dispatch_get_main_queue()) {
                    if (continuation.isActive) continuation.resume(financeStatusOf(raw))
                }
            }
        }

    override suspend fun prompt() {
        // The completion may arrive on any queue and may arrive twice; it hops to the main queue so
        // the continuation is resumed where the controller expects it, and a resume after
        // cancellation is dropped instead of crashing.
        suspendCancellableCoroutine<Unit> { continuation ->
            KPFinanceBridge.requestWithCompletion { _ ->
                dispatch_async(dispatch_get_main_queue()) {
                    if (continuation.isActive) continuation.resume(Unit)
                }
            }
        }
    }
}

internal actual fun financeHandler(): PermissionHandler = FinanceIosHandler()
