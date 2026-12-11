package dev.lowtide.permission.photos

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The photo library permission, as the app asks for it.
 *
 * Android: on API 34 it asks for `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO` and
 * `READ_MEDIA_VISUAL_USER_SELECTED`; on API 33 for the first two; below API 33 for
 * `READ_EXTERNAL_STORAGE`, the permission the system gates photos with there. An app that only reads
 * images need not declare `READ_MEDIA_VIDEO` (Play reviews it): at least one of the pair is
 * required, the other is asked only when declared, and every declared one of the pair must be
 * granted for [dev.lowtide.permission.PermissionStatus.Granted]. A user who picked some photos
 * holds `READ_MEDIA_VISUAL_USER_SELECTED` and reads
 * [dev.lowtide.permission.PermissionStatus.Limited] with
 * [dev.lowtide.permission.LimitedReason.SelectedPhotos]; asking again offers the "select more"
 * dialog. Android exposes no unavailable or restricted signal for photos.
 *
 * iOS: `PHPhotoLibrary.authorizationStatusForAccessLevel(.readWrite)`. `authorized` reads
 * [dev.lowtide.permission.PermissionStatus.Granted] and `limited` reads
 * [dev.lowtide.permission.PermissionStatus.Limited] with
 * [dev.lowtide.permission.LimitedReason.SelectedPhotos]; a limited grant cannot show the prompt
 * again, because the app does not open the limited-library picker. The app declares
 * `NSPhotoLibraryUsageDescription` in its `Info.plist`; a missing key makes
 * `PermissionController.request` throw.
 *
 * On Android the app must declare the `<uses-permission>` entries itself; a missing required one
 * makes `PermissionController.request` throw.
 */
public object PhotosPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = photosHandler()
}

/**
 * The platform implementation of [PhotosPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun photosHandler(): PermissionHandler
