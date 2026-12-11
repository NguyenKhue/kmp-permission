package dev.lowtide.permission.homekit

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The HomeKit permission, as the app asks for it.
 *
 * iOS: `HMHomeManager.authorizationStatus`, a bitmask. `authorized` reads
 * [dev.lowtide.permission.PermissionStatus.Granted], `restricted` reads
 * [dev.lowtide.permission.PermissionStatus.Restricted], `determined` without `authorized` reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied], and a bitmask without `determined`
 * reads [dev.lowtide.permission.PermissionStatus.NotDetermined]. HomeKit has no request API:
 * creating an `HMHomeManager` is what shows the prompt, so reading the status never creates one
 * until the library has prompted once (it records that in `NSUserDefaults` under
 * `dev.lowtide.permission.homekit.asked`); before that, the status is `NotDetermined` and HomeKit
 * is not touched. The app declares `NSHomeKitUsageDescription` in its `Info.plist`; a missing key
 * makes `PermissionController.request` throw.
 *
 * Consequence of that flag: an app that creates its own `HMHomeManager` somewhere else, and so
 * answers the prompt without this library, still reads `NotDetermined` until its first
 * `PermissionController.request` — that ask shows nothing (HomeKit has already been answered) and
 * the status is correct immediately afterwards.
 *
 * The app must also enable the HomeKit capability in Xcode, which adds the entitlement
 * `com.apple.developer.homekit` to its signature. Without the entitlement the framework cannot read
 * home data: the manager reports an error and no authorization update, and the status keeps reading
 * whatever the OS reports rather than a state this module would invent.
 *
 * Android: the platform has no HomeKit, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable], the request asks for nothing, and the app
 * declares no permission for it.
 */
public object HomeKitPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = homeKitHandler()
}

/**
 * The platform implementation of [HomeKitPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun homeKitHandler(): PermissionHandler
