package dev.lowtide.permission.storage

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The external-storage write permission, as the app asks for it.
 *
 * Android: `WRITE_EXTERNAL_STORAGE` through API 28, the permission that lets an app write to
 * shared storage there. From API 29 scoped storage replaced it — an app writes its own files
 * without a permission, and shared media through MediaStore — so the permission is a no-op and the
 * status is [dev.lowtide.permission.PermissionStatus.Granted] with an empty request. It never
 * reads [dev.lowtide.permission.PermissionStatus.Unavailable]: every supported device has external
 * storage.
 *
 * iOS: every app writes inside its own sandbox, so no permission is involved and the status is
 * [dev.lowtide.permission.PermissionStatus.Granted] with no prompt; sharing outside the sandbox
 * goes through the document picker, which is the user's choice rather than a permission.
 *
 * On Android the app must declare
 * `<uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" />` itself when it
 * supports API 28 or lower; a missing declaration makes `PermissionController.request` throw.
 */
public object WriteExternalStoragePermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = writeExternalStorageHandler()
}

/**
 * The platform implementation of [WriteExternalStoragePermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun writeExternalStorageHandler(): PermissionHandler
