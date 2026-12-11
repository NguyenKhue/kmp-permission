@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.contacts

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.LimitedReason
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Contacts.CNAuthorizationStatusAuthorized
import platform.Contacts.CNAuthorizationStatusDenied
import platform.Contacts.CNAuthorizationStatusLimited
import platform.Contacts.CNAuthorizationStatusNotDetermined
import platform.Contacts.CNAuthorizationStatusRestricted
import platform.Contacts.CNContactStore
import platform.Contacts.CNEntityType
import platform.Foundation.NSError
import platform.Foundation.NSLog
import kotlin.coroutines.resume

/**
 * Maps Contacts' answer to the library's seven statuses.
 *
 * iOS 18's `limited` is the partial state with an upgrade path, so it is
 * [PermissionStatus.Limited] with [LimitedReason.SelectedContacts], not a grant. A value this
 * version does not know comes from a newer iOS than the SDK it was compiled with; reading it as
 * [PermissionStatus.PermanentlyDenied] is the safe fold and the log line is there to diagnose the
 * day it happens.
 */
internal fun contactsStatusOf(raw: Long): PermissionStatus = when (raw) {
    CNAuthorizationStatusNotDetermined -> PermissionStatus.NotDetermined
    CNAuthorizationStatusRestricted -> PermissionStatus.Restricted
    CNAuthorizationStatusDenied -> PermissionStatus.PermanentlyDenied
    CNAuthorizationStatusAuthorized -> PermissionStatus.Granted
    CNAuthorizationStatusLimited -> PermissionStatus.Limited(LimitedReason.SelectedContacts)
    else -> {
        NSLog(
            "kmp-permission: unknown CNAuthorizationStatus $raw, reading it as permanently denied",
        )
        PermissionStatus.PermanentlyDenied
    }
}

/**
 * Contacts on iOS: `CNContactStore` authorization for the contacts entity.
 *
 * The store is kept for the life of the handler because `requestAccessForEntityType` is an
 * instance method, unlike the class-level status check. A limited grant does not prompt again: the
 * app would have to open the limited-contacts picker, which this library leaves to the app.
 */
internal class ContactsIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = listOf("NSContactsUsageDescription")

    private val store = CNContactStore()

    override suspend fun status(): PermissionStatus =
        contactsStatusOf(
            CNContactStore.authorizationStatusForEntityType(CNEntityType.CNEntityTypeContacts),
        )

    override suspend fun prompt() {
        // The completion may arrive on any queue and may arrive twice; the continuation is
        // resumed once, and a resume after cancellation is dropped instead of crashing.
        suspendCancellableCoroutine<Unit> { continuation ->
            store.requestAccessForEntityType(
                CNEntityType.CNEntityTypeContacts,
            ) { _: Boolean, _: NSError? ->
                if (continuation.isActive) continuation.resume(Unit)
            }
        }
    }
}

internal actual fun contactsHandler(): PermissionHandler = ContactsIosHandler()

/**
 * The iOS side of the accounts permission: iOS has no such permission.
 *
 * The status is [PermissionStatus.Unavailable], no purpose string is needed, and [prompt] does
 * nothing. The controller's default `canPrompt` is false for [PermissionStatus.Unavailable], so
 * `PermissionController.request` never reaches [prompt]; the empty implementation only keeps a
 * direct caller from waiting for a prompt that cannot appear.
 */
internal class UnavailableIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = emptyList()

    override suspend fun status(): PermissionStatus = PermissionStatus.Unavailable

    override suspend fun prompt() = Unit
}

private val unavailableIosHandler: PermissionHandler = UnavailableIosHandler()

internal actual fun getAccountsHandler(): PermissionHandler = unavailableIosHandler
