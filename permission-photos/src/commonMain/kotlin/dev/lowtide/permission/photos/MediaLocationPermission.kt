package dev.lowtide.permission.photos

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The media location permission, as the app asks for it.
 *
 * Android: `ACCESS_MEDIA_LOCATION` from API 29, for reading the geographic location stored in a
 * photo's Exif metadata. It is a second step after the photo library itself: [PhotosPermission] is
 * the handler's prerequisite, so while photos are not granted the controller reports the photo
 * status and asks for that first. Below API 29 the photo permission already carries metadata
 * access, so the status is [dev.lowtide.permission.PermissionStatus.Granted] once photos are
 * granted and the request asks for nothing. The permission says nothing about location hardware:
 * it exposes metadata the library already holds, so it never reads
 * [dev.lowtide.permission.PermissionStatus.Unavailable].
 *
 * iOS: there is no separate media-location permission. Reading a photo's location comes with the
 * library grant, so this object reuses [PhotosPermission]'s handler (`PHPhotoLibrary` read-write
 * authorization, `NSPhotoLibraryUsageDescription`).
 *
 * On Android the app must declare
 * `<uses-permission android:name="android.permission.ACCESS_MEDIA_LOCATION" />` itself; a missing
 * declaration makes `PermissionController.request` throw.
 */
public object MediaLocationPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = mediaLocationHandler()
}

/**
 * The platform implementation of [MediaLocationPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun mediaLocationHandler(): PermissionHandler
