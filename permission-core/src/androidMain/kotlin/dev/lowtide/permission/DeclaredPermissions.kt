package dev.lowtide.permission

import android.content.Context
import android.content.pm.PackageManager

/**
 * The permissions the app's own manifest declares.
 *
 * Read once per process through `GET_PERMISSIONS`: a manifest does not change while the app runs,
 * so every handler and the controller see the same set without hitting `PackageManager` per call.
 *
 * A module uses it to keep an undeclared permission from blocking a status: an app that only
 * reads photos is [PermissionStatus.Granted] with `READ_MEDIA_IMAGES` alone, even though
 * `PhotosPermission` can also ask for `READ_MEDIA_VIDEO`.
 */
@PermissionModuleApi
public fun declaredPermissions(context: Context): Set<String> =
    cache ?: readDeclared(context).also { cache = it }

// Written on the first call, read from any thread afterwards; null means "not read yet".
@Volatile
private var cache: Set<String>? = null

private fun readDeclared(context: Context): Set<String> =
    context.packageManager
        .getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        .requestedPermissions
        ?.toSet()
        .orEmpty()

/** Drops the process cache so a test can install a different manifest between cases. */
internal fun resetDeclaredPermissionsCache() {
    cache = null
}
