package dev.lowtide.permission

/**
 * Marks the permission-module plumbing: [Permission.handler] and the platform handler interfaces.
 *
 * Nothing here is meant for app code; an app asks a [PermissionController] for a [PermissionStatus]
 * instead. The opt-in is an error rather than a warning, so a handler cannot be reached by accident,
 * while a permission module (and the tests of one) opts in once in its compiler options.
 */
@RequiresOptIn(level = RequiresOptIn.Level.ERROR)
@Retention(AnnotationRetention.BINARY)
public annotation class PermissionModuleApi
