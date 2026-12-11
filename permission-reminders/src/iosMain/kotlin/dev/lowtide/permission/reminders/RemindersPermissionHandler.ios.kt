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
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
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
 * EventKit reads the authorization through the event stores that are alive in the process, and a
 * store keeps the answer it saw when it was created: measured on the iOS 27.2 simulator, a store
 * made before the prompt kept the class method reading `notDetermined` after the user allowed
 * access, and with no store alive it fell back to that stale value as well, until the next launch.
 * So the handler makes no store until it first asks, and once an answer is in it replaces the
 * store with a new one, kept until the next prompt, before [prompt] returns and the controller
 * reads the status. Each module keeps its own, so calendar and reminders do not share state.
 */
internal class RemindersIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> =
        listOf("NSRemindersFullAccessUsageDescription")

    // Written on the main thread only: prompt() runs there and the completion hops back to it.
    private var store: EKEventStore? = null

    override suspend fun status(): PermissionStatus =
        remindersStatusOf(
            EKEventStore.authorizationStatusForEntityType(EKEntityType.EKEntityTypeReminder),
        )

    override suspend fun prompt() {
        // The completion may arrive on any queue and may arrive twice; it hops to the main queue,
        // replaces the store (see the class comment), and resumes the continuation once. A
        // resume after cancellation is dropped instead of crashing.
        suspendCancellableCoroutine<Unit> { continuation ->
            val asking = store ?: EKEventStore().also { store = it }
            asking.requestFullAccessToRemindersWithCompletion { _: Boolean, _: NSError? ->
                dispatch_async(dispatch_get_main_queue()) {
                    store = EKEventStore()
                    if (continuation.isActive) continuation.resume(Unit)
                }
            }
        }
    }
}

internal actual fun remindersHandler(): PermissionHandler = RemindersIosHandler()
