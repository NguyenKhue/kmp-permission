package dev.lowtide.permission.photos

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The add-only photo library permission, as the app asks for it.
 *
 * Android: from API 29 inserting an image or video into MediaStore is not a permission — scoped
 * storage lets an app add media without reading the library — so the status is
 * [dev.lowtide.permission.PermissionStatus.Granted] and the request asks for nothing. On API 28
 * and below adding a file to shared storage asks for `WRITE_EXTERNAL_STORAGE`. The permission
 * never grants reading: an app that lists the library asks for [PhotosPermission] as well.
 *
 * iOS: `PHPhotoLibrary.authorizationStatusForAccessLevel(.addOnly)`. `authorized` reads
 * [dev.lowtide.permission.PermissionStatus.Granted], `denied` reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied] and `restricted` reads
 * [dev.lowtide.permission.PermissionStatus.Restricted]; the level never reports `limited`, because
 * saving does not select anything. The app declares `NSPhotoLibraryAddUsageDescription` in its
 * `Info.plist`; a missing key makes `PermissionController.request` throw.
 *
 * On Android the app must declare
 * `<uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" />` itself when it
 * supports API 28 or lower; a missing declaration makes `PermissionController.request` throw.
 */
public object PhotosAddOnlyPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = photosAddOnlyHandler()
}

/**
 * The platform implementation of [PhotosAddOnlyPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun photosAddOnlyHandler(): PermissionHandler
