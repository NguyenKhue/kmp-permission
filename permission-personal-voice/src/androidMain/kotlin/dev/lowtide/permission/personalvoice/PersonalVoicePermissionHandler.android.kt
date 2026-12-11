package dev.lowtide.permission.personalvoice

import android.content.Context
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun personalVoiceHandler(): PermissionHandler =
    AndroidPersonalVoicePermissionHandler

/**
 * Personal Voice on Android: no permission and no capability.
 *
 * The platform has no Personal Voice feature, so [isAvailable] is false and the controller reports
 * [PermissionStatus.Unavailable] without asking anything. The empty request list keeps an
 * accidental request from throwing, and the null grant status keeps it from reading as denied.
 */
private object AndroidPersonalVoicePermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "personal_voice"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> = emptyList()

    override fun isAvailable(context: Context): Boolean = false

    override fun grantedStatus(context: Context): PermissionStatus? = null
}
