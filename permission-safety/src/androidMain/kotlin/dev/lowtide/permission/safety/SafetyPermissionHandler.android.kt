package dev.lowtide.permission.safety

import android.content.Context
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun crashDetectionHandler(): PermissionHandler =
    AndroidCrashDetectionPermissionHandler

/**
 * Crash Detection on Android: no permission and no capability.
 *
 * `SACrashDetectionManager` is Apple's SafetyKit; Android exposes crash detection through Play
 * services and the platform's own emergency features, not as a permission this library can read.
 * [isAvailable] is false, so the controller reports [PermissionStatus.Unavailable] without asking
 * anything. The empty request list keeps an accidental request from throwing, and the null grant
 * status keeps it from reading as denied.
 */
private object AndroidCrashDetectionPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "crash_detection"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> = emptyList()

    override fun isAvailable(context: Context): Boolean = false

    override fun grantedStatus(context: Context): PermissionStatus? = null
}
