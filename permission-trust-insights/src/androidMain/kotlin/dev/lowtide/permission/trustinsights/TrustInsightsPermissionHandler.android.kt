package dev.lowtide.permission.trustinsights

import android.content.Context
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun trustInsightsHandler(
    operationCategory: TrustInsightsOperationCategory,
): PermissionHandler = AndroidTrustInsightsPermissionHandler

/**
 * Trust Insights on Android: no TrustInsights and no permission.
 *
 * The category is ignored: with no platform permission there is nothing it could change.
 * [isAvailable] is false, so the controller reports [PermissionStatus.Unavailable] without asking
 * anything; the empty request list keeps an accidental request from throwing, and the null grant
 * status keeps it from reading as denied.
 */
private object AndroidTrustInsightsPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "trust_insights"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> = emptyList()

    override fun isAvailable(context: Context): Boolean = false

    override fun grantedStatus(context: Context): PermissionStatus? = null
}
