package dev.lowtide.permission.gamecenter

import android.content.Context
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun gameCenterFriendsHandler(): PermissionHandler =
    AndroidGameCenterFriendsPermissionHandler

/**
 * Game Center friends on Android: no permission and no capability.
 *
 * The platform has no Game Center, so [isAvailable] is false and the controller reports
 * [PermissionStatus.Unavailable] without asking anything. The empty request list keeps an
 * accidental request from throwing, and the null grant status keeps it from reading as denied.
 */
private object AndroidGameCenterFriendsPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "game_center_friends"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> = emptyList()

    override fun isAvailable(context: Context): Boolean = false

    override fun grantedStatus(context: Context): PermissionStatus? = null
}
