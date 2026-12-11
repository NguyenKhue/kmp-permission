@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.workout

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSLog
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import swiftPMImport.dev.lowtide.permission.permission.workout.KPWorkoutBridge
import kotlin.coroutines.resume

/**
 * Maps the raw answer of `KPWorkoutBridge` to the library's seven statuses.
 *
 * The bridge uses WorkoutKit's own `AuthorizationState` raw values: `-1` when the framework or the
 * hardware cannot schedule workouts, `0` `notDetermined`, `1` `restricted`, `2` `denied`, `3`
 * `authorized`. Anything else is a state a newer SDK added and reads
 * [PermissionStatus.PermanentlyDenied] with a log line rather than a false grant.
 */
internal fun workoutStatusOf(raw: Long): PermissionStatus = when (raw) {
    -1L -> PermissionStatus.Unavailable
    0L -> PermissionStatus.NotDetermined
    1L -> PermissionStatus.Restricted
    2L -> PermissionStatus.PermanentlyDenied
    3L -> PermissionStatus.Granted
    else -> {
        NSLog(
            "kmp-permission: unknown WorkoutKit authorization state $raw, " +
                "reading it as permanently denied",
        )
        PermissionStatus.PermanentlyDenied
    }
}

/**
 * Workout scheduling on iOS: WorkoutKit's `WorkoutScheduler` authorization.
 *
 * Both the state and the request are `async` in Swift, so the bridge reports through a completion
 * and this handler suspends on it. WorkoutKit has no `Info.plist` purpose string and no
 * entitlement; its authorization comes from the paired watch and is unavailable on devices that
 * cannot schedule workouts, which the bridge folds into `-1`.
 */
internal class WorkoutSchedulerIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = emptyList()

    override suspend fun status(): PermissionStatus =
        suspendCancellableCoroutine { continuation ->
            KPWorkoutBridge.statusWithCompletion { raw ->
                dispatch_async(dispatch_get_main_queue()) {
                    if (continuation.isActive) continuation.resume(workoutStatusOf(raw))
                }
            }
        }

    override suspend fun prompt() {
        // The completion may arrive on any queue and may arrive twice; it hops to the main queue so
        // the continuation is resumed where the controller expects it, and a resume after
        // cancellation is dropped instead of crashing.
        suspendCancellableCoroutine<Unit> { continuation ->
            KPWorkoutBridge.requestWithCompletion { _ ->
                dispatch_async(dispatch_get_main_queue()) {
                    if (continuation.isActive) continuation.resume(Unit)
                }
            }
        }
    }
}

internal actual fun workoutSchedulerHandler(): PermissionHandler = WorkoutSchedulerIosHandler()
