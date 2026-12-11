package dev.lowtide.permission.medialibrary

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The media library (music) permission, as the app asks for it.
 *
 * Android: from API 33 it asks for `READ_MEDIA_AUDIO`; below API 33 for `READ_EXTERNAL_STORAGE`,
 * the permission the system gates audio files with there. One permission per API level, so a
 * granted one is [dev.lowtide.permission.PermissionStatus.Granted]; Android exposes no partial or
 * restricted state for it.
 *
 * iOS: `MPMediaLibrary.authorizationStatus()`. `authorized` reads
 * [dev.lowtide.permission.PermissionStatus.Granted]; the enum declares `denied` before `restricted`
 * and is mapped by name. The app declares `NSAppleMusicUsageDescription` in its `Info.plist`; a
 * missing key makes `PermissionController.request` throw.
 *
 * On Android the app must declare the `<uses-permission>` entry itself; a missing declaration makes
 * `PermissionController.request` throw.
 */
public object MediaLibraryPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = mediaLibraryHandler()
}

/**
 * The platform implementation of [MediaLibraryPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun mediaLibraryHandler(): PermissionHandler
