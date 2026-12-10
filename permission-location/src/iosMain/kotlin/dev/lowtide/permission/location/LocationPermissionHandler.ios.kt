package dev.lowtide.permission.location

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler

/**
 * iOS placeholder: the iOS controller is a later design round.
 *
 * It only has to satisfy the `commonMain` object, so [LocationPermission] compiles on iOS in the same
 * shape it has on Android.
 */
internal actual fun locationHandler(): PermissionHandler = object : IosPermissionHandler {}
