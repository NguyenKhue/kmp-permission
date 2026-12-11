package dev.lowtide.permission.medialibrary

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun mediaLibraryHandler(): PermissionHandler = AndroidMediaLibraryPermissionHandler

/**
 * Media library on Android: `READ_MEDIA_AUDIO` from API 33, storage before it.
 *
 * Audio is the only media type this permission covers (images and video belong to
 * `PhotosPermission`); from API 33 the system splits them, so the old shared storage permission is
 * only asked on the levels that still know it.
 */
private object AndroidMediaLibraryPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "media_library"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> = when {
        sdkInt >= Build.VERSION_CODES.TIRAMISU -> listOf(Manifest.permission.READ_MEDIA_AUDIO)
        else -> listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    override fun grantedStatus(context: Context): PermissionStatus? {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return if (isGranted(context, permission)) PermissionStatus.Granted else null
    }
}

private fun isGranted(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
