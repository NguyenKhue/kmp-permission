package dev.lowtide.permission.imagecapture

import android.content.Context
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun imageCaptureContentsHandler(): PermissionHandler =
    AndroidImageCapturePermissionHandler(flagKey = "image_capture_contents")

internal actual fun imageCaptureControlHandler(): PermissionHandler =
    AndroidImageCapturePermissionHandler(flagKey = "image_capture_control")

/**
 * Image Capture on Android: no permission and no capability.
 *
 * Android has no Image Capture access — attached cameras speak MTP or the storage framework, and
 * controlling a device is not a permission the platform knows. [isAvailable] is false, so the
 * controller reports [PermissionStatus.Unavailable] without asking anything. The empty request
 * list keeps an accidental request from throwing, and the null grant status keeps it from reading
 * as denied. The two handlers differ only in their flag key, because the two iOS grants are
 * separate.
 */
private class AndroidImageCapturePermissionHandler(
    override val flagKey: String,
) : AndroidPermissionHandler {

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> = emptyList()

    override fun isAvailable(context: Context): Boolean = false

    override fun grantedStatus(context: Context): PermissionStatus? = null
}
