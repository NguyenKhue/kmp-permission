package dev.lowtide.permission.storage

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun writeExternalStorageHandler(): PermissionHandler =
    AndroidWriteExternalStoragePermissionHandler

/**
 * Writing external storage on Android: `WRITE_EXTERNAL_STORAGE` through API 28, a grant from 29.
 *
 * Scoped storage is the split: from API 29 the permission is deprecated and grants nothing extra,
 * so asking for it would be a dialog with no effect. Below it the permission is real and
 * `request()` opens the normal dialog.
 */
private object AndroidWriteExternalStoragePermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "write_external_storage"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        writeExternalStoragePermissions(sdkInt)

    override fun grantedStatus(context: Context): PermissionStatus? =
        writeExternalStorageGrantedStatus(
            sdkInt = Build.VERSION.SDK_INT,
            granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
            ) == PackageManager.PERMISSION_GRANTED,
        )
}

/**
 * The manifest permission external-storage writing asks for on [sdkInt].
 *
 * Pure, so both sides of the API 29 split can be tested without a Robolectric SDK level.
 */
internal fun writeExternalStoragePermissions(sdkInt: Int): List<String> =
    if (sdkInt < Build.VERSION_CODES.Q) {
        listOf(Manifest.permission.WRITE_EXTERNAL_STORAGE)
    } else {
        emptyList()
    }

/**
 * The grant rule of [AndroidWriteExternalStoragePermissionHandler].
 *
 * From API 29 scoped storage lets the app write its own files and MediaStore without a permission,
 * so the answer is [PermissionStatus.Granted]; below it the check decides.
 */
internal fun writeExternalStorageGrantedStatus(
    sdkInt: Int,
    granted: Boolean,
): PermissionStatus? =
    if (sdkInt >= Build.VERSION_CODES.Q || granted) PermissionStatus.Granted else null
