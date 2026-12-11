package dev.lowtide.permission.reminders

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The reminders permission, as the app asks for it.
 *
 * Android: reminders are not a capability the platform has, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable], the request asks for nothing, and the app
 * declares no permission for it.
 *
 * iOS: `EKEventStore.authorizationStatusForEntityType(.reminder)` with full access. `fullAccess`
 * reads [dev.lowtide.permission.PermissionStatus.Granted]; iOS has no write-only reminders access,
 * so a `writeOnly` value — or any value from a newer iOS — reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied] and is logged. The app declares
 * `NSRemindersFullAccessUsageDescription` in its `Info.plist`; a missing key makes
 * `PermissionController.request` throw.
 */
public object RemindersPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = remindersHandler()
}

/**
 * The platform implementation of [RemindersPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun remindersHandler(): PermissionHandler
