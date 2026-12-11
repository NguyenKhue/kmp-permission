package dev.lowtide.permission.bodysensors

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The body sensors permission, as the app asks for it.
 *
 * Android: `android.permission.BODY_SENSORS`. Android 16 (API 36) splits heart-rate access out of
 * it into the Health Connect permission `android.permission.health.READ_HEART_RATE`, but only for
 * an app that also targets API 36 or later: an app with an older target keeps `BODY_SENSORS` even
 * on the newer OS. The handler picks the permission at runtime from the running OS and the app's
 * target level, so the same app asks for `BODY_SENSORS` on API 35 and for `READ_HEART_RATE` on
 * API 36 once it targets 36. It never reads
 * [dev.lowtide.permission.PermissionStatus.Unavailable] — a device without the sensor still
 * reports a permission — so the app checks sensor availability through the sensor API itself.
 *
 * iOS: there is no body-sensors permission, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable] and no prompt is ever shown.
 *
 * On Android the app must declare `BODY_SENSORS`, or
 * `android.permission.health.READ_HEART_RATE` when it targets API 36 or later and runs there; a
 * missing declaration makes `PermissionController.request` throw. `READ_HEART_RATE` is a Health
 * Connect permission: Health Connect closes its request screen at once, with no dialog, unless
 * the app also has an activity (or alias) exported with the action
 * `android.intent.action.VIEW_PERMISSION_USAGE`, the category
 * `android.intent.category.HEALTH_PERMISSIONS` and the permission
 * `android.permission.START_VIEW_PERMISSION_USAGE` — the screen that explains the app's use of
 * health data (measured on an API 37 emulator; the sample's manifest shows one).
 */
public object BodySensorsPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = bodySensorsHandler()
}

/**
 * The platform implementation of [BodySensorsPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun bodySensorsHandler(): PermissionHandler
