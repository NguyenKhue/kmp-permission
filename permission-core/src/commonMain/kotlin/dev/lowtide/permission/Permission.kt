package dev.lowtide.permission

import androidx.compose.runtime.Stable

/**
 * A runtime permission the library knows how to ask for.
 *
 * Each permission is a public object from its own module (`CameraPermission` in
 * `permission-camera`, `LocationPermission` in `permission-location`, and so on) rather than a
 * case in a library enum. Adding a permission is then a new module: an app's `when` over the
 * permissions it uses keeps compiling, and on iOS an app links only the frameworks of the
 * permissions it actually asks for.
 *
 * The platform-specific work sits behind [handler], hidden from app code by
 * [PermissionModuleApi]. Callers go through [PermissionController] and never touch a handler.
 *
 * Annotated [Stable] so a composable that takes a `Permission` stays skippable in every
 * consumer: implementations are singleton objects, compared by identity.
 */
@Stable
public interface Permission {

    /**
     * The platform implementation of this permission.
     *
     * Reading it requires opting in to [PermissionModuleApi]; that is for the permission modules
     * themselves and for tests that drive a handler directly, not for app code.
     */
    @PermissionModuleApi
    public val handler: PermissionHandler
}

/**
 * Marker for a [Permission]'s implementation on one platform.
 *
 * Android handlers implement `AndroidPermissionHandler` and iOS handlers implement
 * `IosPermissionHandler`; this bare type exists so [Permission.handler] has a common return type
 * and a permission object can be written in `commonMain`.
 */
public interface PermissionHandler
