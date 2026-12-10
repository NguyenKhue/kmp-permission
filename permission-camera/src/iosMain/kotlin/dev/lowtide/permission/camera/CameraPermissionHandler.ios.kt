package dev.lowtide.permission.camera

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler

/**
 * iOS placeholder: the iOS controller is a later design round.
 *
 * It only has to satisfy the `commonMain` object, so [CameraPermission] compiles on iOS in the same
 * shape it has on Android.
 */
internal actual fun cameraHandler(): PermissionHandler = object : IosPermissionHandler {}
