package dev.lowtide.permission.cellularplan

import android.content.Context
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

@Suppress("UNUSED_PARAMETER") // the phone number is an iOS detail
internal actual fun cellularPlanStatusHandler(phoneNumber: String): PermissionHandler =
    AndroidCellularPlanStatusPermissionHandler

/**
 * Cellular-plan status on Android: no permission and no capability.
 *
 * `CTCellularPlanStatus` is Apple's carrier-plan API. Android has no public permission that tells
 * an app whether the user authorized reading a line's plan; subscription and carrier-privilege
 * APIs need carrier entitlements outside a runtime permission. [isAvailable] is false, so the
 * controller reports [PermissionStatus.Unavailable] without asking anything. The empty request
 * list keeps an accidental request from throwing, and the null grant status keeps it from reading
 * as denied.
 */
private object AndroidCellularPlanStatusPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "cellular_plan_status"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> = emptyList()

    override fun isAvailable(context: Context): Boolean = false

    override fun grantedStatus(context: Context): PermissionStatus? = null
}
