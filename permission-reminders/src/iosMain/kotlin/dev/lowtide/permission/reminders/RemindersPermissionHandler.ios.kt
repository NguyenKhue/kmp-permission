@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.reminders

import dev.lowtide.permission.IosPermissionHandler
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
 * Maps EventKit's answer to the library's seven statuses for reminders.
 *
 * `fullAccess` is the grant. Reminders have no write-only access — the value exists in the shared
 * EventKit enum but is not a state the reminders prompt can produce — so `writeOnly` reads
 * [PermissionStatus.PermanentlyDenied] and logs, like a value from a newer iOS.
 * `EKAuthorizationStatusAuthorized` is deliberately not used: it has the same value as
 * `fullAccess`, and the named constant says which access the app actually holds.
 */
internal fun remindersStatusOf(raw: Long): PermissionStatus = when (raw) {
    EKAuthorizationStatusNotDetermined -> PermissionStatus.NotDetermined
    EKAuthorizationStatusRestricted -> PermissionStatus.Restricted
    EKAuthorizationStatusDenied -> PermissionStatus.PermanentlyDenied
    EKAuthorizationStatusFullAccess -> PermissionStatus.Granted
    EKAuthorizationStatusWriteOnly -> {
        NSLog(
            "kmp-permission: reminders cannot be write-only, reading it as permanently denied",
        )
        PermissionStatus.PermanentlyDenied
    }
    else -> {
        NSLog(
            "kmp-permission: unknown EKAuthorizationStatus $raw, reading it as permanently denied",
        )
        PermissionStatus.PermanentlyDenied
    }
}

/**
 * Reminders on iOS: `EKEventStore` authorization for reminders, with full access requested.
 *
 * The store is kept for the life of the handler because the request is an instance method. Each
 * module keeps its own, so calendar and reminders do not share state.
 */
internal class RemindersIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> =
        listOf("NSRemindersFullAccessUsageDescription")

    private val store = EKEventStore()

    override suspend fun status(): PermissionStatus =
        remindersStatusOf(
            EKEventStore.authorizationStatusForEntityType(EKEntityType.EKEntityTypeReminder),
        )

    override suspend fun prompt() {
        // The completion may arrive on any queue and may arrive twice; the continuation is
        // resumed once, and a resume after cancellation is dropped instead of crashing.
        suspendCancellableCoroutine<Unit> { continuation ->
            store.requestFullAccessToRemindersWithCompletion { _: Boolean, _: NSError? ->
                if (continuation.isActive) continuation.resume(Unit)
            }
        }
    }
}

internal actual fun remindersHandler(): PermissionHandler = RemindersIosHandler()
