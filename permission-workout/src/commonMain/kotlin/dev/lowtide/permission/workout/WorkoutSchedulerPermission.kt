package dev.lowtide.permission.workout

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The workout-scheduling permission, as the app asks for it: permission to schedule workouts on the
 * user's Apple Watch through WorkoutKit.
 *
 * iOS 17 and later: `WorkoutScheduler.shared.authorizationState` (an `async` property), asked with
 * `WorkoutScheduler.shared.requestAuthorization()`. `authorized` reads
 * [dev.lowtide.permission.PermissionStatus.Granted]; `denied` reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied]; `restricted` reads
 * [dev.lowtide.permission.PermissionStatus.Restricted]; `notDetermined` reads
 * [dev.lowtide.permission.PermissionStatus.NotDetermined]; a case from a newer iOS reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied] and is logged. Below iOS 17, or on a
 * device where `WorkoutScheduler.isSupported` is false, the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable]. There is no `Info.plist` usage key and no
 * entitlement: the authorization is granted to the app from the watch's Workout app.
 *
 * Android: [dev.lowtide.permission.PermissionStatus.Unavailable], the request asks for nothing,
 * and the app declares no permission for it. Android has no WorkoutKit counterpart; an app stores
 * its own workout plans and starts them through `HealthServices`.
 *
 * The iOS handler calls WorkoutKit through a small Swift bridge (`permission-workout/swift`) that this
 * module compiles and ships inside its klib: an app adds the Gradle dependency and nothing else,
 * with no Swift package or Xcode project change.
 */
public object WorkoutSchedulerPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = workoutSchedulerHandler()
}

/**
 * The platform implementation of [WorkoutSchedulerPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun workoutSchedulerHandler(): PermissionHandler
