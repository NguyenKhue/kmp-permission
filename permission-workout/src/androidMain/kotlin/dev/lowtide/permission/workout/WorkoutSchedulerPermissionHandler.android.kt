package dev.lowtide.permission.workout

import android.content.Context
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun workoutSchedulerHandler(): PermissionHandler =
    AndroidWorkoutSchedulerPermissionHandler

/**
 * Workout scheduling on Android: no WorkoutKit and no permission.
 *
 * [isAvailable] is false, so the controller reports [PermissionStatus.Unavailable] without asking
 * anything; the empty request list keeps an accidental request from throwing, and the null grant
 * status keeps it from reading as denied.
 */
private object AndroidWorkoutSchedulerPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "workout"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> = emptyList()

    override fun isAvailable(context: Context): Boolean = false

    override fun grantedStatus(context: Context): PermissionStatus? = null
}
