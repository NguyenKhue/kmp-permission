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
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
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
 * EventKit reads the authorization through the event stores that are alive in the process, and a
 * store keeps the answer it saw when it was created: measured on the iOS 27.2 simulator, a store
 * made before the prompt kept the class method reading `notDetermined` after the user allowed
 * access, and with no store alive it fell back to that stale value as well, until the next launch.
 * So the handler makes no store until it first asks, and once an answer is in it replaces the
 * store with a new one, kept until the next prompt, before [prompt] returns and the controller
 * reads the status. Each module keeps its own, so calendar and reminders do not share state.
 *
 * A write-only grant still has something to ask for — `requestFullAccessToEvents` offers the
 * upgrade once — so `canPrompt` includes it; a second call after that upgrade returns immediately
 * without hanging, which the controller's re-read of the status handles.
 */
internal class CalendarIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> =
        listOf("NSCalendarsFullAccessUsageDescription")

    // Written on the main thread only: prompt() runs there and the completion hops back to it.
    private var store: EKEventStore? = null

    override suspend fun status(): PermissionStatus =
        calendarStatusOf(
            EKEventStore.authorizationStatusForEntityType(EKEntityType.EKEntityTypeEvent),
        )

    override fun canPrompt(current: PermissionStatus): Boolean =
        current == PermissionStatus.NotDetermined ||
            current == PermissionStatus.Limited(LimitedReason.WriteOnlyCalendar)

    override suspend fun prompt() {
        // The completion may arrive on any queue and may arrive twice; it hops to the main queue,
        // replaces the store (see the class comment), and resumes the continuation once. A
        // resume after cancellation is dropped instead of crashing.
        suspendCancellableCoroutine<Unit> { continuation ->
            val asking = store ?: EKEventStore().also { store = it }
            asking.requestFullAccessToEventsWithCompletion { _: Boolean, _: NSError? ->
                dispatch_async(dispatch_get_main_queue()) {
                    store = EKEventStore()
                    if (continuation.isActive) continuation.resume(Unit)
                }
            }
        }
    }
}

internal actual fun calendarHandler(): PermissionHandler = CalendarIosHandler()
