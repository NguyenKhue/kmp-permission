package dev.lowtide.permission.wallet

import android.content.Context
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun walletBackgroundPassesHandler(): PermissionHandler =
    AndroidWalletBackgroundPassesPermissionHandler

/**
 * Wallet passes on Android: no permission and no capability.
 *
 * Android has Google Wallet, not Apple Wallet, and its pass APIs are part of Play services rather
 * than a platform authorization this library could read. [isAvailable] is false, so the
 * controller reports [PermissionStatus.Unavailable] without asking anything. The empty request
 * list keeps an accidental request from throwing, and the null grant status keeps it from reading
 * as denied.
 */
private object AndroidWalletBackgroundPassesPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "wallet_background_passes"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> = emptyList()

    override fun isAvailable(context: Context): Boolean = false

    override fun grantedStatus(context: Context): PermissionStatus? = null
}
