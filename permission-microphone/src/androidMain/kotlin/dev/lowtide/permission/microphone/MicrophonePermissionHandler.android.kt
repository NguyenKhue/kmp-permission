package dev.lowtide.permission.microphone

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.UserManager
import androidx.core.content.ContextCompat
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun microphoneHandler(): PermissionHandler = AndroidMicrophonePermissionHandler

/**
 * Microphone on Android: one manifest permission, one hardware feature, one user restriction.
 *
 * `DISALLOW_UNMUTE_MICROPHONE` is a restriction a parent or profile owner sets; it maps to
 * [PermissionStatus.Restricted] because the Settings app cannot lift it.
 */
private object AndroidMicrophonePermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "microphone"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        listOf(Manifest.permission.RECORD_AUDIO)

    override fun isAvailable(context: Context): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)

    override fun isRestricted(context: Context): Boolean =
        context.getSystemService(UserManager::class.java)
            ?.hasUserRestriction(UserManager.DISALLOW_UNMUTE_MICROPHONE) == true

    override fun grantedStatus(context: Context): PermissionStatus? =
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            PermissionStatus.Granted
        } else {
            null
        }
}
