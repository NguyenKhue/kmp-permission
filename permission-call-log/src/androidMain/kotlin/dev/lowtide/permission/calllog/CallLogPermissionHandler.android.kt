package dev.lowtide.permission.calllog

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun callLogHandler(): PermissionHandler = AndroidCallLogPermissionHandler

internal actual fun writeCallLogHandler(): PermissionHandler = AndroidWriteCallLogPermissionHandler

/**
 * Call log on Android: `READ_CALL_LOG`, with no hardware check.
 *
 * The permission describes data the platform keeps, not a radio, so it stays requestable on a
 * tablet. Play's *hard-restricted* class is the part that bites: a non-allowlisted install is
 * answered with no dialog, which this library cannot distinguish from a dismissal — see
 * [CallLogPermission]'s KDoc.
 */
private object AndroidCallLogPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "call_log"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        listOf(Manifest.permission.READ_CALL_LOG)

    override fun grantedStatus(context: Context): PermissionStatus? =
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            PermissionStatus.Granted
        } else {
            null
        }
}

/**
 * Writing the call log on Android: `WRITE_CALL_LOG`, with no hardware check.
 *
 * The same hard-restricted class as [CallLogPermission]: a non-allowlisted install is answered
 * with no dialog, which this library cannot distinguish from a dismissal — see
 * [WriteCallLogPermission]'s KDoc. The permission also covers reading, but an app that only reads
 * asks for `READ_CALL_LOG` instead.
 */
private object AndroidWriteCallLogPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "write_call_log"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        listOf(Manifest.permission.WRITE_CALL_LOG)

    override fun grantedStatus(context: Context): PermissionStatus? =
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALL_LOG) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            PermissionStatus.Granted
        } else {
            null
        }
}
