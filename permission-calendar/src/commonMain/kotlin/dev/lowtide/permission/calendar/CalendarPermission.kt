package dev.lowtide.permission.calendar

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The calendar permission, as the app asks for it.
 *
 * Android: asks for `READ_CALENDAR` and `WRITE_CALENDAR`; an app that only writes calendars need
 * not declare `READ_CALENDAR`, so at least one of the pair is required and both are asked when
 * declared. A granted `READ_CALENDAR` reads
 * [dev.lowtide.permission.PermissionStatus.Granted]; `WRITE_CALENDAR` without it reads
 * [dev.lowtide.permission.PermissionStatus.Limited] with
 * [dev.lowtide.permission.LimitedReason.WriteOnlyCalendar].
 *
 * iOS: `EKEventStore.authorizationStatusForEntityType(.event)` with full access. `fullAccess` reads
 * [dev.lowtide.permission.PermissionStatus.Granted] and `writeOnly` reads
 * [dev.lowtide.permission.PermissionStatus.Limited] with
 * [dev.lowtide.permission.LimitedReason.WriteOnlyCalendar]. A write-only grant can still show the
 * prompt: `requestFullAccessToEvents` offers the upgrade once, so the controller asks again from
 * that state instead of treating it as final. The app declares
 * `NSCalendarsFullAccessUsageDescription` in its `Info.plist`; a missing key makes
 * `PermissionController.request` throw.
 *
 * On Android the app must declare the `<uses-permission>` entries it wants itself; a missing
 * required declaration makes `PermissionController.request` throw.
 */
public object CalendarPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = calendarHandler()
}

/**
 * The platform implementation of [CalendarPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun calendarHandler(): PermissionHandler
