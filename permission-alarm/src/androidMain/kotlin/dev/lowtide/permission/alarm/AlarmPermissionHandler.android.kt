package dev.lowtide.permission.alarm

import android.content.Context
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun alarmHandler(): PermissionHandler = AndroidAlarmPermissionHandler

/**
 * Alarms on Android: no runtime permission, so a grant.
 *
 * Android does not gate alarm scheduling behind a runtime permission. Exact alarms are a special
 * app access ("Alarms & reminders") the user grants in system Settings, plus an optional
 * `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` manifest declaration; neither is a dialog this library
 * can show. Reporting [PermissionStatus.Granted] with an empty request list is the honest answer,
 * and an app that needs exactness checks `AlarmManager.canScheduleExactAlarms()` itself.
 */
private object AndroidAlarmPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "alarm"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> = emptyList()

    override fun grantedStatus(context: Context): PermissionStatus = PermissionStatus.Granted
}
