package dev.lowtide.permission.wallet

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The Wallet "add passes in the background" permission, as the app asks for it.
 *
 * iOS 26+: `PKPassLibrary.authorizationStatusForCapability(PKPassLibraryCapabilityBackgroundAddPasses)`,
 * asked with `requestAuthorizationForCapability`. `authorized` reads
 * [dev.lowtide.permission.PermissionStatus.Granted], `denied` reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied], `restricted` reads
 * [dev.lowtide.permission.PermissionStatus.Restricted], and `notDetermined` reads
 * [dev.lowtide.permission.PermissionStatus.NotDetermined]; a value from a newer iOS reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied] and is logged. Below iOS 26 the
 * capability has no authorization API, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable]. The capability lets the app add passes to
 * Wallet without user interaction; no `Info.plist` key is needed.
 *
 * Adding a pass with the user present (`PKAddPassesViewController`) needs no capability, and the
 * other Wallet capabilities are not exposed by this module.
 *
 * Android: the platform has no Wallet pass authorization, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable], the request asks for nothing, and the app
 * declares no permission for it.
 */
public object WalletBackgroundPassesPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = walletBackgroundPassesHandler()
}

/**
 * The platform implementation of [WalletBackgroundPassesPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun walletBackgroundPassesHandler(): PermissionHandler
