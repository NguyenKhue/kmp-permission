@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.health

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.LimitedReason
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSError
import platform.Foundation.NSLog
import platform.HealthKit.HKAuthorizationRequestStatus
import platform.HealthKit.HKAuthorizationRequestStatusShouldRequest
import platform.HealthKit.HKAuthorizationRequestStatusUnnecessary
import platform.HealthKit.HKAuthorizationRequestStatusUnknown
import platform.HealthKit.HKAuthorizationStatus
import platform.HealthKit.HKAuthorizationStatusSharingAuthorized
import platform.HealthKit.HKClinicalType
import platform.HealthKit.HKHealthStore
import platform.HealthKit.HKObjectType
import kotlin.coroutines.resume

internal actual fun healthHandler(
    read: Set<HealthDataType>,
    write: Set<HealthDataType>,
): PermissionHandler = HealthIosHandler(read, write)

internal actual fun healthBackgroundHandler(): PermissionHandler = GrantedIosHandler

internal actual fun healthHistoryHandler(): PermissionHandler = GrantedIosHandler

/**
 * Maps HealthKit's answer to the library's seven statuses.
 *
 * HealthKit does not tell an app whether the user refused a *read* type — a refusal reads as
 * authorized and queries simply return nothing — so only the write side is informative. With no
 * write type requested, an answered request is therefore [PermissionStatus.Granted]. With write
 * types, the answer is the count of those still authorized: all
 * [PermissionStatus.Granted], none [PermissionStatus.PermanentlyDenied] (Settings can change it),
 * some [PermissionStatus.Limited] with [LimitedReason.PartialHealthData].
 *
 * `shouldRequest` means the prompt has not been answered for this exact type set, so the answer is
 * [PermissionStatus.NotDetermined]. `unknown` — and a request that failed, which the handler reads
 * as null and folds here — is also [PermissionStatus.NotDetermined], and a case from a newer iOS
 * falls into the same branch, so a value this version does not know never reads as a grant.
 */
internal fun healthStatusOf(
    requestStatus: HKAuthorizationRequestStatus,
    writeStatuses: List<HKAuthorizationStatus>,
    hasWrite: Boolean,
): PermissionStatus = when (requestStatus) {
    HKAuthorizationRequestStatusShouldRequest -> PermissionStatus.NotDetermined

    HKAuthorizationRequestStatusUnnecessary -> when {
        !hasWrite || writeStatuses.isEmpty() -> PermissionStatus.Granted
        writeStatuses.all { it == HKAuthorizationStatusSharingAuthorized } -> PermissionStatus.Granted
        writeStatuses.none { it == HKAuthorizationStatusSharingAuthorized } ->
            PermissionStatus.PermanentlyDenied
        else -> PermissionStatus.Limited(LimitedReason.PartialHealthData)
    }

    HKAuthorizationRequestStatusUnknown -> {
        NSLog("kmp-permission: HealthKit authorization request status is unknown")
        PermissionStatus.NotDetermined
    }

    else -> {
        NSLog(
            "kmp-permission: unknown HKAuthorizationRequestStatus $requestStatus, " +
                "reading it as not determined",
        )
        PermissionStatus.NotDetermined
    }
}

/**
 * Health on iOS: HealthKit authorization for the requested read and write types.
 *
 * One `HKHealthStore` per handler, because a store carries no authorization state of its own and
 * the handler is built once per [HealthPermission] instance. Types HealthKit has no counterpart
 * for are dropped, and if that leaves nothing to ask for the status is
 * [PermissionStatus.Unavailable]. Clinical record types are read-only in HealthKit, so they are
 * never passed as write types.
 */
internal class HealthIosHandler(
    private val read: Set<HealthDataType>,
    private val write: Set<HealthDataType>,
) : IosPermissionHandler {

    private val store = HKHealthStore()

    /** The HealthKit read types the request names. */
    private val readTypes: Set<HKObjectType> =
        read.flatMap { it.iosObjectTypes() }.toSet()

    /**
     * The HealthKit write types the request names.
     *
     * Clinical records are excluded: HealthKit grants them for reading only, and naming one in the
     * share set is not a request the framework can honour.
     */
    private val writeTypes: Set<HKObjectType> =
        write.flatMap { it.iosObjectTypes() }.filterNot { it is HKClinicalType }.toSet()

    override val usageDescriptionKeys: List<String> = buildList {
        if (read.isNotEmpty()) add("NSHealthShareUsageDescription")
        if (write.isNotEmpty()) add("NSHealthUpdateUsageDescription")
        if (readTypes.any { it is HKClinicalType }) {
            add("NSHealthClinicalHealthRecordsShareUsageDescription")
        }
    }

    override suspend fun status(): PermissionStatus {
        if (!HKHealthStore.isHealthDataAvailable()) return PermissionStatus.Unavailable
        if (readTypes.isEmpty() && writeTypes.isEmpty()) return PermissionStatus.Unavailable

        val requestStatus = requestStatus()
            ?: return PermissionStatus.NotDetermined
        return healthStatusOf(
            requestStatus = requestStatus,
            writeStatuses = writeTypes.map { type -> store.authorizationStatusForType(type) },
            hasWrite = writeTypes.isNotEmpty(),
        )
    }

    override suspend fun prompt() {
        // Nothing to ask for without HealthKit, and a request with no types would only show an
        // empty sheet.
        if (!HKHealthStore.isHealthDataAvailable()) return
        if (readTypes.isEmpty() && writeTypes.isEmpty()) return

        // The completion may arrive on any queue and may arrive twice; the continuation is
        // resumed once, and a resume after cancellation is dropped instead of crashing.
        suspendCancellableCoroutine<Unit> { continuation ->
            store.requestAuthorizationToShareTypes(
                typesToShare = writeTypes,
                readTypes = readTypes,
            ) { _: Boolean, error: NSError? ->
                if (error != null) {
                    NSLog("kmp-permission: HealthKit authorization prompt failed: $error")
                }
                if (continuation.isActive) continuation.resume(Unit)
            }
        }
    }

    /**
     * Whether the prompt still has to be shown for [readTypes] and [writeTypes], or null when
     * HealthKit could not answer.
     *
     * A failure is logged and read by [status] as not determined, the same fold the pure
     * [healthStatusOf] applies to `unknown`.
     */
    private suspend fun requestStatus(): HKAuthorizationRequestStatus? =
        suspendCancellableCoroutine { continuation ->
            store.getRequestStatusForAuthorizationToShareTypes(
                typesToShare = writeTypes,
                readTypes = readTypes,
            ) { requestStatus: HKAuthorizationRequestStatus, error: NSError? ->
                if (error != null) {
                    NSLog("kmp-permission: HealthKit authorization request status failed: $error")
                }
                if (continuation.isActive) {
                    continuation.resume(if (error == null) requestStatus else null)
                }
            }
        }
}

/**
 * The iOS side of a permission the platform does not gate: the status is
 * [PermissionStatus.Granted] and no purpose string or prompt is needed.
 *
 * Used by [HealthBackgroundPermission] and [HealthHistoryPermission], whose HealthKit
 * counterparts have no prompt of their own (background delivery is an entitlement and history is
 * not limited to 30 days).
 */
internal object GrantedIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = emptyList()

    override suspend fun status(): PermissionStatus = PermissionStatus.Granted

    override suspend fun prompt() = Unit
}
