package dev.lowtide.permission.gamecenter

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The Game Center friends permission, as the app asks for it.
 *
 * iOS 14.5+: `GKLocalPlayer.local.loadFriendsAuthorizationStatus`, which reports whether this app
 * may read the player's Game Center friends. `authorized` reads
 * [dev.lowtide.permission.PermissionStatus.Granted], `denied` reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied], `restricted` reads
 * [dev.lowtide.permission.PermissionStatus.Restricted], and `notDetermined` reads
 * [dev.lowtide.permission.PermissionStatus.NotDetermined]; a value from a newer iOS reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied] and is logged. Below iOS 14.5, and
 * when the device has no player signed in to Game Center, the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable]: the friends list cannot be read without
 * a player, and no prompt can change that. There is no separate request method — `loadFriends:`
 * shows the friends prompt — so a request loads the list and reads the status afterwards. The app
 * declares `NSGKFriendListUsageDescription` in its `Info.plist`; a missing key makes
 * `PermissionController.request` throw.
 *
 * Android: the platform has no Game Center, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable], the request asks for nothing, and the app
 * declares no permission for it.
 */
public object GameCenterFriendsPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = gameCenterFriendsHandler()
}

/**
 * The platform implementation of [GameCenterFriendsPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun gameCenterFriendsHandler(): PermissionHandler
