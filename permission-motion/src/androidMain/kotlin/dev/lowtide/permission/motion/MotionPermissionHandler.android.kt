package dev.lowtide.permission.motion

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun motionHandler(): PermissionHandler = AndroidMotionPermissionHandler

/**
 * Motion on Android: `ACTIVITY_RECOGNITION` from API 29, nothing before it.
 *
 * API 29 is where activity recognition started being a runtime permission; below it every app has
 * the access, so the status is [PermissionStatus.Granted] rather than a prompt for a permission
 * that does not exist yet.
 */
private object AndroidMotionPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "motion"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        if (sdkInt >= Build.VERSION_CODES.Q) {
            listOf(Manifest.permission.ACTIVITY_RECOGNITION)
        } else {
            emptyList()
        }

    override fun grantedStatus(context: Context): PermissionStatus? =
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            isGranted(context, Manifest.permission.ACTIVITY_RECOGNITION)
        ) {
            PermissionStatus.Granted
        } else {
            null
        }
}

private fun isGranted(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
