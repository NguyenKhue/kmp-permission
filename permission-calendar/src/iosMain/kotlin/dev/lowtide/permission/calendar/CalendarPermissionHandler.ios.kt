@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.calendar

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.LimitedReason
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.EventKit.EKAuthorizationStatusDenied
import platform.EventKit.EKAuthorizationStatusFullAccess
import platform.EventKit.EKAuthorizationStatusNotDetermined
import platform.EventKit.EKAuthorizationStatusRestricted
import platform.EventKit.EKAuthorizationStatusWriteOnly
import platform.EventKit.EKEntityType
import platform.EventKit.EKEventStore
import platform.Foundation.NSError
import platform.Foundation.NSLog
import kotlin.coroutines.resume

/**
 * Maps EventKit's answer to the library's seven statuses.
 *
 * `fullAccess` is the grant and `writeOnly` is the partial state with an upgrade path, so it is
 * [PermissionStatus.Limited] with [LimitedReason.WriteOnlyCalendar], not a grant.
 * `EKAuthorizationStatusAuthorized` is deliberately not used: it has the same value as
 * `fullAccess`, and the named constant says which access the app actually holds. A value this
 * version does not know comes from a newer iOS than the SDK it was compiled with; reading it as
 * [PermissionStatus.PermanentlyDenied] is the safe fold and the log line is there to diagnose the
 * day it happens.
 */
internal fun calendarStatusOf(raw: Long): PermissionStatus = when (raw) {
    EKAuthorizationStatusNotDetermined -> PermissionStatus.NotDetermined
    EKAuthorizationStatusRestricted -> PermissionStatus.Restricted
    EKAuthorizationStatusDenied -> PermissionStatus.PermanentlyDenied
    EKAuthorizationStatusFullAccess -> PermissionStatus.Granted
    EKAuthorizationStatusWriteOnly -> PermissionStatus.Limited(LimitedReason.WriteOnlyCalendar)
    else -> {
        NSLog(
            "kmp-permission: unknown EKAuthorizationStatus $raw, reading it as permanently denied",
        )
        PermissionStatus.PermanentlyDenied
    }
}

/**
 * Calendar on iOS: `EKEventStore` authorization for events, with full access requested.
 *
 * The store is kept for the life of the handler because the request is an instance method. A
 * write-only grant still has something to ask for — `requestFullAccessToEvents` offers the upgrade
 * once — so `canPrompt` includes it; a second call after that upgrade returns immediately without
 * hanging, which the controller's re-read of the status handles.
 */
internal class CalendarIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> =
        listOf("NSCalendarsFullAccessUsageDescription")

    private val store = EKEventStore()

    override suspend fun status(): PermissionStatus =
        calendarStatusOf(
            EKEventStore.authorizationStatusForEntityType(EKEntityType.EKEntityTypeEvent),
        )

    override fun canPrompt(current: PermissionStatus): Boolean =
        current == PermissionStatus.NotDetermined ||
            current == PermissionStatus.Limited(LimitedReason.WriteOnlyCalendar)

    override suspend fun prompt() {
        // The completion may arrive on any queue and may arrive twice; the continuation is
        // resumed once, and a resume after cancellation is dropped instead of crashing.
        suspendCancellableCoroutine<Unit> { continuation ->
            store.requestFullAccessToEventsWithCompletion { _: Boolean, _: NSError? ->
                if (continuation.isActive) continuation.resume(Unit)
            }
        }
    }
}

internal actual fun calendarHandler(): PermissionHandler = CalendarIosHandler()
