package dev.lowtide.permission.bodysensors

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The background body-sensors permission, as the app asks for it.
 *
 * Android: background read of the body sensors is a second step after [BodySensorsPermission],
 * which is the handler's prerequisite — while the foreground grant is missing the controller
 * reports that status and asks for it first. From API 33 through 35, and on any API level for an
 * app still targeting below 36, the permission is `BODY_SENSORS_BACKGROUND`. On API 36 and later an
 * app targeting 36 asks for the Health Connect permission
 * `android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND` instead. On API 32 and below
 * background access is part of `BODY_SENSORS` itself, so this object asks for the same permission
 * as [BodySensorsPermission]. The permission never reads
 * [dev.lowtide.permission.PermissionStatus.Unavailable] — a device without the sensor still reports
 * a permission — so the app checks sensor availability through the sensor API itself.
 *
 * iOS: there is no background body-sensors permission, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable] and no prompt is ever shown. HealthKit
 * background delivery is configured through `HKHealthStore` and needs no second permission.
 *
 * On Android the app must declare the matching permission itself: `BODY_SENSORS_BACKGROUND`, or
 * `android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND` when it targets API 36 or later and
 * runs there; a missing declaration makes `PermissionController.request` throw. The background
 * health permission is a Health Connect permission: Health Connect closes its request screen at
 * once, with no dialog, unless the app also has an activity (or alias) exported with the action
 * `android.intent.action.VIEW_PERMISSION_USAGE`, the category
 * `android.intent.category.HEALTH_PERMISSIONS` and the permission
 * `android.permission.START_VIEW_PERMISSION_USAGE` — the screen that explains the app's use of
 * health data (measured on an API 37 emulator; the sample's manifest shows one).
 */
public object BodySensorsBackgroundPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = bodySensorsBackgroundHandler()
}

/**
 * The platform implementation of [BodySensorsBackgroundPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun bodySensorsBackgroundHandler(): PermissionHandler
