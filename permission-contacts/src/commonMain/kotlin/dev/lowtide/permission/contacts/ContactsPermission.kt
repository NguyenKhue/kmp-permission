package dev.lowtide.permission.contacts

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The contacts permission, as the app asks for it.
 *
 * Android: asks for `READ_CONTACTS` and `WRITE_CONTACTS`, but only `READ_CONTACTS` is required: an
 * app that just lists contacts need not declare `WRITE_CONTACTS`, and the write half is asked only
 * when declared. A granted `READ_CONTACTS` reads
 * [dev.lowtide.permission.PermissionStatus.Granted]; Android has no partial-contacts state, so this
 * permission never reads [dev.lowtide.permission.PermissionStatus.Limited].
 *
 * iOS: `CNContactStore.authorizationStatusForEntityType(.contacts)`. `authorized` reads
 * [dev.lowtide.permission.PermissionStatus.Granted] and iOS 18's `limited` reads
 * [dev.lowtide.permission.PermissionStatus.Limited] with
 * [dev.lowtide.permission.LimitedReason.SelectedContacts]; a limited grant cannot show the prompt
 * again, because the app does not open the limited-contacts picker. The app declares
 * `NSContactsUsageDescription` in its `Info.plist`; a missing key makes
 * `PermissionController.request` throw.
 *
 * On Android the app must declare the `<uses-permission>` entries it wants itself; a missing
 * required declaration makes `PermissionController.request` throw.
 */
public object ContactsPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = contactsHandler()
}

/**
 * The platform implementation of [ContactsPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun contactsHandler(): PermissionHandler
