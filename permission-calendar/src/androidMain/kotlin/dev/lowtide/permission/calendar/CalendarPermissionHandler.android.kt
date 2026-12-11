package dev.lowtide.permission.calendar

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.LimitedReason
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import dev.lowtide.permission.declaredPermissions

internal actual fun calendarHandler(): PermissionHandler = AndroidCalendarPermissionHandler

/**
 * Calendar on Android: read and write, with write-only as the partial state.
 *
 * At least one of the pair is required, and the other is asked only when the app declares it: a
 * write-only app need not hold read access. `READ_CALENDAR` reads [PermissionStatus.Granted];
 * `WRITE_CALENDAR` alone reads [PermissionStatus.Limited] with [LimitedReason.WriteOnlyCalendar]
 * and can be asked again, which is how the system offers the read upgrade.
 */
private object AndroidCalendarPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "calendar"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        calendarPermissions

    override fun requiredPermissions(context: Context, sdkInt: Int): List<String> =
        if (declaredPermissions(context).any { it in calendarPermissions }) {
            // One half declared: the other one is optional.
            emptyList()
        } else {
            // Nothing declared: name both, so the controller's error says what to add.
            calendarPermissions
        }

    override fun grantedStatus(context: Context): PermissionStatus? = when {
        isGranted(context, Manifest.permission.READ_CALENDAR) -> PermissionStatus.Granted
        isGranted(context, Manifest.permission.WRITE_CALENDAR) ->
            PermissionStatus.Limited(LimitedReason.WriteOnlyCalendar)
        else -> null
    }
}

/** The read/write pair, read first because a read grant also covers what the app can display. */
private val calendarPermissions: List<String> = listOf(
    Manifest.permission.READ_CALENDAR,
    Manifest.permission.WRITE_CALENDAR,
)

private fun isGranted(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
