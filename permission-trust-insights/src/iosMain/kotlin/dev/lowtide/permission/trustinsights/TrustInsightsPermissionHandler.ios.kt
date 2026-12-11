@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.trustinsights

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSLog
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import swiftPMImport.dev.lowtide.permission.permission.trust.insights.KPTrustInsightsBridge
import kotlin.coroutines.resume

/**
 * Maps the raw answer of `KPTrustInsightsBridge` to the library's seven statuses.
 *
 * The bridge returns `-1` when TrustInsights is missing (iOS < 27) or a call threw, `0` for
 * `notDetermined`, `1` for `denied`, `2` for `authorized` and `3` for `deniedRequestable`. A
 * requestable denial reads [PermissionStatus.NotDetermined], because the system can still show the
 * prompt and the user can still change the answer. Anything else is a status a newer SDK added and
 * reads [PermissionStatus.PermanentlyDenied] with a log line rather than a false grant.
 */
internal fun trustInsightsStatusOf(raw: Long): PermissionStatus = when (raw) {
    -1L -> PermissionStatus.Unavailable
    0L, 3L -> PermissionStatus.NotDetermined
    1L -> PermissionStatus.PermanentlyDenied
    2L -> PermissionStatus.Granted
    else -> {
        NSLog(
            "kmp-permission: unknown TrustInsights authorization status $raw, " +
                "reading it as permanently denied",
        )
        PermissionStatus.PermanentlyDenied
    }
}

/**
 * Trust Insights on iOS: authorization for the context the permission names.
 *
 * Both the status and the request are `async throws`, so the bridge reports through a completion
 * and this handler suspends on it. TrustInsights has no `Info.plist` purpose string; the app needs
 * the `com.apple.developer.trustinsights.base` entitlement instead.
 */
internal class TrustInsightsIosHandler(
    private val operationCategory: TrustInsightsOperationCategory,
) : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = emptyList()

    override suspend fun status(): PermissionStatus = suspendCancellableCoroutine { continuation ->
        KPTrustInsightsBridge.statusWithCategory(operationCategory.bridgeCode) { raw ->
            dispatch_async(dispatch_get_main_queue()) {
                if (continuation.isActive) continuation.resume(trustInsightsStatusOf(raw))
            }
        }
    }

    override suspend fun prompt() {
        // The completion may arrive on any queue and may arrive twice; it hops to the main queue so
        // the continuation is resumed where the controller expects it, and a resume after
        // cancellation is dropped instead of crashing.
        suspendCancellableCoroutine<Unit> { continuation ->
            KPTrustInsightsBridge.requestWithCategory(operationCategory.bridgeCode) { _ ->
                dispatch_async(dispatch_get_main_queue()) {
                    if (continuation.isActive) continuation.resume(Unit)
                }
            }
        }
    }
}

/**
 * The bridge's category codes. The framework enum has no raw value, so the order is ours and is
 * documented in `TrustInsightsBridge.swift`.
 */
private val TrustInsightsOperationCategory.bridgeCode: Long
    get() = when (this) {
        TrustInsightsOperationCategory.Payment -> 0L
        TrustInsightsOperationCategory.Account -> 1L
        TrustInsightsOperationCategory.ResourceUse -> 2L
        TrustInsightsOperationCategory.Communication -> 3L
        TrustInsightsOperationCategory.Other -> 4L
    }

internal actual fun trustInsightsHandler(
    operationCategory: TrustInsightsOperationCategory,
): PermissionHandler = TrustInsightsIosHandler(operationCategory)
