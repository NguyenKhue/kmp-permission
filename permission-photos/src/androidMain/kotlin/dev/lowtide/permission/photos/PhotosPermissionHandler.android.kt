package dev.lowtide.permission.photos

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.LimitedReason
import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import dev.lowtide.permission.declaredPermissions

internal actual fun photosHandler(): PermissionHandler = AndroidPhotosPermissionHandler

internal actual fun mediaLocationHandler(): PermissionHandler =
    AndroidMediaLocationPermissionHandler

internal actual fun photosAddOnlyHandler(): PermissionHandler =
    AndroidPhotosAddOnlyPermissionHandler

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
 * Media location on Android: `ACCESS_MEDIA_LOCATION` from API 29, photos' grant before it.
 *
 * The permission only unlocks location metadata inside files the photo library grant already
 * exposes, so `PhotosPermission` is the prerequisite: the controller reports the photo status and
 * asks for it first. Below API 29 there is no permission of its own and the photo grant (then
 * `READ_EXTERNAL_STORAGE`) covers metadata too, so this handler reads that grant as
 * [PermissionStatus.Granted] rather than reporting a permission the OS does not have.
 */
private object AndroidMediaLocationPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "media_location"

    override val prerequisite: Permission? = PhotosPermission

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        mediaLocationPermissions(sdkInt)

    override fun grantedStatus(context: Context): PermissionStatus? =
        if (isGranted(context, mediaLocationPermission(Build.VERSION.SDK_INT))) {
            PermissionStatus.Granted
        } else {
            null
        }
}

/**
 * Add-only photos on Android: `WRITE_EXTERNAL_STORAGE` through API 28, nothing from API 29.
 *
 * Scoped storage made adding media a permission-free MediaStore insert, and the permission string
 * itself is a no-op from API 29; below it, writing to shared storage is the only way to add a
 * photo. The grant never includes reading, which remains [PhotosPermission]'s business.
 */
private object AndroidPhotosAddOnlyPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "photos_add_only"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        photosAddOnlyPermissions(sdkInt)

    override fun grantedStatus(context: Context): PermissionStatus? =
        photosAddOnlyGrantedStatus(
            sdkInt = Build.VERSION.SDK_INT,
            granted = isGranted(context, Manifest.permission.WRITE_EXTERNAL_STORAGE),
        )
}

/**
 * The manifest permission media location asks for on [sdkInt].
 *
 * Pure, so both sides of the API 29 split can be tested without a Robolectric SDK level.
 */
internal fun mediaLocationPermissions(sdkInt: Int): List<String> =
    if (sdkInt >= Build.VERSION_CODES.Q) {
        listOf(mediaLocationPermission(sdkInt))
    } else {
        emptyList()
    }

/**
 * The permission whose grant carries photo location metadata on [sdkInt].
 *
 * From API 29 `ACCESS_MEDIA_LOCATION` is the second step after the photo grant; below it the photo
 * grant itself (`READ_EXTERNAL_STORAGE`, see [mediaLocationPermissions]) already includes the
 * metadata, so that is the permission to check. Pure, so the API 29 split can be tested.
 */
internal fun mediaLocationPermission(sdkInt: Int): String =
    if (sdkInt >= Build.VERSION_CODES.Q) {
        Manifest.permission.ACCESS_MEDIA_LOCATION
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

/**
 * The manifest permission add-only photos asks for on [sdkInt].
 *
 * Pure, so both sides of the API 29 split can be tested without a Robolectric SDK level.
 */
internal fun photosAddOnlyPermissions(sdkInt: Int): List<String> =
    if (sdkInt >= Build.VERSION_CODES.Q) {
        emptyList()
    } else {
        listOf(Manifest.permission.WRITE_EXTERNAL_STORAGE)
    }

/**
 * The grant rule of [AndroidPhotosAddOnlyPermissionHandler].
 *
 * From API 29 a MediaStore insert needs no permission at all, so the answer is
 * [PermissionStatus.Granted]; below it the `WRITE_EXTERNAL_STORAGE` check decides.
 */
internal fun photosAddOnlyGrantedStatus(
    sdkInt: Int,
    granted: Boolean,
): PermissionStatus? =
    if (sdkInt >= Build.VERSION_CODES.Q || granted) PermissionStatus.Granted else null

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
