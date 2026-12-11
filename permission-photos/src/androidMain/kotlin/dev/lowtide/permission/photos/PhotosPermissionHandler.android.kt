package dev.lowtide.permission.photos

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.LimitedReason
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import dev.lowtide.permission.declaredPermissions

internal actual fun photosHandler(): PermissionHandler = AndroidPhotosPermissionHandler

/**
 * Photos on Android: media permissions from API 33, storage before it, selection as partial.
 *
 * The API split is what the app can declare on each level, while [declaredPermissions] decides
 * which half of the API 33+ pair the app really needs: an image-only app is never blocked by a
 * video permission it did not declare. `READ_MEDIA_VISUAL_USER_SELECTED` is not part of that pair:
 * it is the "some photos" state the system grants beside the denied full pair, which is
 * [PermissionStatus.Limited] with [LimitedReason.SelectedPhotos] and can be asked again for the
 * "select more" dialog.
 */
private object AndroidPhotosPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "photos"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> = when {
        sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> listOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
        )
        sdkInt >= Build.VERSION_CODES.TIRAMISU -> listOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
        )
        else -> listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    override fun requiredPermissions(context: Context, sdkInt: Int): List<String> =
        if (sdkInt < Build.VERSION_CODES.TIRAMISU) {
            listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        } else if (declaredPermissions(context).any { it in mediaPermissions }) {
            // One media permission declared: the other one is optional.
            emptyList()
        } else {
            // Nothing declared: name both, so the controller's error says what to add.
            mediaPermissions
        }

    override fun grantedStatus(context: Context): PermissionStatus? {
        val sdkInt = Build.VERSION.SDK_INT
        if (sdkInt < Build.VERSION_CODES.TIRAMISU) {
            return if (isGranted(context, Manifest.permission.READ_EXTERNAL_STORAGE)) {
                PermissionStatus.Granted
            } else {
                null
            }
        }
        return photosGrantedStatus(
            sdkInt = sdkInt,
            declared = declaredPermissions(context),
            granted = photoPermissions.filter { isGranted(context, it) }.toSet(),
        )
    }
}

/**
 * The API 33+ grant rule of [AndroidPhotosPermissionHandler].
 *
 * Separated from the handler so a test can pass the manifest's declared set directly: the
 * production cache is process-wide and cannot be reset from another module.
 */
internal fun photosGrantedStatus(
    sdkInt: Int,
    declared: Set<String>,
    granted: Set<String>,
): PermissionStatus? {
    // An undeclared one of the pair must not block a grant: declaring only IMAGES is enough.
    val declaredMedia = mediaPermissions.filter { it in declared }.ifEmpty { mediaPermissions }
    if (declaredMedia.all { it in granted }) return PermissionStatus.Granted

    // Partial selection is the only limited state, and it exists only from API 34.
    if (sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED in granted
    ) {
        return PermissionStatus.Limited(LimitedReason.SelectedPhotos)
    }
    return null
}

/** The two read permissions whose presence decides whether photos are readable. */
private val mediaPermissions: List<String> = listOf(
    Manifest.permission.READ_MEDIA_IMAGES,
    Manifest.permission.READ_MEDIA_VIDEO,
)

/** Everything that can signal access, including the partial-selection permission. */
private val photoPermissions: List<String> =
    mediaPermissions + Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED

private fun isGranted(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
