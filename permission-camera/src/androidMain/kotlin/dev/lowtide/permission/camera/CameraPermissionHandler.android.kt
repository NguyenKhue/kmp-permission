package dev.lowtide.permission.camera

import android.Manifest
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun cameraHandler(): PermissionHandler = AndroidCameraPermissionHandler

/**
 * Camera on Android: one manifest permission, one hardware feature, one policy signal.
 *
 * `getCameraDisabled(null)` asks whether any device admin turns the camera off; that is the public
 * signal that maps to [PermissionStatus.Restricted], where no dialog can grant the permission.
 */
private object AndroidCameraPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "camera"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        listOf(Manifest.permission.CAMERA)

    override fun isAvailable(context: Context): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)

    override fun isRestricted(context: Context): Boolean =
        context.getSystemService(DevicePolicyManager::class.java)?.getCameraDisabled(null) == true

    override fun grantedStatus(context: Context): PermissionStatus? =
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            PermissionStatus.Granted
        } else {
            null
        }
}
