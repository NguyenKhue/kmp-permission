package dev.lowtide.permission.alarm

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The alarm permission, as the app asks for it: permission to schedule alarms and timers through
 * AlarmKit.
 *
 * iOS 26 and later: `AlarmManager.shared.authorizationState`, asked with
 * `AlarmManager.shared.requestAuthorization()`. `authorized` reads
 * [dev.lowtide.permission.PermissionStatus.Granted], `denied` reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied], and `notDetermined` reads
 * [dev.lowtide.permission.PermissionStatus.NotDetermined]; a case from a newer iOS reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied] and is logged. AlarmKit has no
 * `restricted` case. Below iOS 26 the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable]. The app declares
 * `NSAlarmKitUsageDescription` in its `Info.plist`; a missing key makes
 * `PermissionController.request` throw. No entitlement is needed.
 *
 * Android: [dev.lowtide.permission.PermissionStatus.Granted], and the request asks for nothing.
 * Android has no runtime permission for alarms: `AlarmManager` always schedules inexact alarms, and
 * exact alarms are a special app access ("Alarms & reminders") the user grants in system Settings,
 * which this library does not model as a [dev.lowtide.permission.Permission]. An app that needs
 * exact alarms checks `AlarmManager.canScheduleExactAlarms()` itself and declares
 * `SCHEDULE_EXACT_ALARM` or `USE_EXACT_ALARM` in its manifest.
 *
 * An app that uses this module must run
 * `XCODEPROJ_PATH=… ./gradlew :permission-alarm:integrateLinkagePackage` once and commit the Xcode
 * project changes: the iOS handler calls AlarmKit through a Swift package, and SwiftPM import is an
 * Alpha feature in Kotlin 2.5.
 */
public object AlarmPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = alarmHandler()
}

/**
 * The platform implementation of [AlarmPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun alarmHandler(): PermissionHandler
