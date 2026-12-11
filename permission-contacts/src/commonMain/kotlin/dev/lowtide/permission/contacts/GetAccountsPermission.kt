package dev.lowtide.permission.contacts

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The accounts permission, as the app asks for it.
 *
 * Android: `android.permission.GET_ACCOUNTS`, for reading the device's account list. It is a
 * normal runtime permission with no hardware check — accounts are data the platform keeps — so its
 * status never reads [dev.lowtide.permission.PermissionStatus.Unavailable]. Since Android 6.0 an
 * app that shares its signature with the authenticator managing an account reads that account
 * without the permission; listing every account still asks for it.
 *
 * iOS: there is no accounts permission, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable] and no prompt is ever shown. An app reads
 * its own accounts through its framework; reading every account is not possible.
 *
 * On Android the app must declare
 * `<uses-permission android:name="android.permission.GET_ACCOUNTS" />` itself; a missing
 * declaration makes `PermissionController.request` throw.
 */
public object GetAccountsPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = getAccountsHandler()
}

/**
 * The platform implementation of [GetAccountsPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun getAccountsHandler(): PermissionHandler
