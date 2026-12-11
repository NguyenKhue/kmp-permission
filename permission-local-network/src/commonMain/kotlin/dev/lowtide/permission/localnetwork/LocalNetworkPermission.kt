package dev.lowtide.permission.localnetwork

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The local-network permission, as the app asks for it.
 *
 * Android 17 (API 37) and later, for an app targeting 37 or later:
 * `android.permission.ACCESS_LOCAL_NETWORK`, a runtime permission that gates talking to devices on
 * the local network. A device below API 37, or an app targeting below 37, is not gated — local
 * network traffic already works — so the status is
 * [dev.lowtide.permission.PermissionStatus.Granted] with an empty request. On Android the app
 * declares `<uses-permission android:name="android.permission.ACCESS_LOCAL_NETWORK" />` itself; a
 * missing declaration makes `PermissionController.request` throw.
 *
 * iOS 14+: there is no Local Network status API and no request API. The first network traffic on
 * the local network shows the system prompt; afterwards TCC remembers the answer. This module
 * therefore records that it has asked in `NSUserDefaults` under
 * `dev.lowtide.permission.localnetwork.asked`; until then the status is
 * [dev.lowtide.permission.PermissionStatus.NotDetermined] and the network is not touched (reading
 * the status must not show a prompt as a side effect). Once asked, a status read runs a short
 * probe: it advertises a Bonjour service of the first type listed in `NSBonjourServices` and
 * browses for it. Seeing the module's own service means
 * [dev.lowtide.permission.PermissionStatus.Granted]; a browser waiting with
 * `kDNSServiceErr_PolicyDenied` means [dev.lowtide.permission.PermissionStatus.PermanentlyDenied];
 * an inconclusive probe reads [dev.lowtide.permission.PermissionStatus.NotDetermined] after at most
 * two seconds. A request waits until the probe concludes, because that is when the prompt closes.
 * The listener and browser are cancelled when the probe ends.
 *
 * The app declares `NSLocalNetworkUsageDescription` and `NSBonjourServices` (an array of at least
 * one `_tcp` or `_udp` Bonjour service type the app uses) in its `Info.plist`; a missing entry
 * makes `PermissionController.request` throw. The probe browses the first type, so list the type
 * the app actually needs first.
 *
 * Consequence of the flag: like `HomeKitPermission`, an app that starts local network traffic
 * somewhere else and so answers the prompt without this library still reads
 * [dev.lowtide.permission.PermissionStatus.NotDetermined] until its first
 * `PermissionController.request`.
 */
public object LocalNetworkPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = localNetworkHandler()
}

/**
 * The platform implementation of [LocalNetworkPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun localNetworkHandler(): PermissionHandler
