package dev.lowtide.permission.criticalmessaging

import android.content.Context
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun criticalMessagingHandler(recipients: List<String>): PermissionHandler =
    AndroidCriticalMessagingPermissionHandler

/**
 * Critical messaging on Android: no Messages API and no permission.
 *
 * The recipients are ignored: with no platform permission there is nothing they could change.
 * [isAvailable] is false, so the controller reports [PermissionStatus.Unavailable] without asking
 * anything; the empty request list keeps an accidental request from throwing, and the null grant
 * status keeps it from reading as denied.
 */
private object AndroidCriticalMessagingPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "critical_messaging"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> = emptyList()

    override fun isAvailable(context: Context): Boolean = false

    override fun grantedStatus(context: Context): PermissionStatus? = null
}
