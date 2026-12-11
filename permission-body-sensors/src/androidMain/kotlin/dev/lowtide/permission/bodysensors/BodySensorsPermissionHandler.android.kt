package dev.lowtide.permission.bodysensors

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun bodySensorsHandler(): PermissionHandler = AndroidBodySensorsPermissionHandler

internal actual fun bodySensorsBackgroundHandler(): PermissionHandler =
    AndroidBodySensorsBackgroundPermissionHandler

/**
 * Body sensors on Android: `BODY_SENSORS`, or heart rate alone from Android 16.
 *
 * Android 16 introduced `android.permission.health.READ_HEART_RATE` as a narrower runtime
 * permission for heart rate, but only an app targeting 36 or later may rely on it; an app with an
 * older target keeps `BODY_SENSORS` on the same OS. The choice therefore needs both the running
 * API level and the app's target level, which is why it lives in a pure function.
 */
private object AndroidBodySensorsPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "body_sensors"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        listOf(
            bodySensorsPermission(
                sdkInt = sdkInt,
                targetSdk = context.applicationInfo.targetSdkVersion,
            ),
        )

    override fun grantedStatus(context: Context): PermissionStatus? {
        // Re-read the platform level here: `grantedStatus` has no sdkInt parameter, and the
        // controller's status and request paths must agree on which permission is in play.
        val permission = bodySensorsPermission(
            sdkInt = Build.VERSION.SDK_INT,
            targetSdk = context.applicationInfo.targetSdkVersion,
        )
        return if (ContextCompat.checkSelfPermission(context, permission) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            PermissionStatus.Granted
        } else {
            null
        }
    }
}

/**
 * Background body sensors on Android: the API 33 permission, or Health Connect's from 36.
 *
 * The choice is the same two-input problem as [BodySensorsPermission]: the running OS decides
 * whether `BODY_SENSORS_BACKGROUND` exists, and only an app targeting 36 on API 36 or later moves to
 * `READ_HEALTH_DATA_IN_BACKGROUND`. [BodySensorsPermission] is the prerequisite, so background is
 * never asked before the foreground grant.
 */
private object AndroidBodySensorsBackgroundPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "body_sensors_background"

    override val prerequisite: Permission? = BodySensorsPermission

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        listOf(
            bodySensorsBackgroundPermission(
                sdkInt = sdkInt,
                targetSdk = context.applicationInfo.targetSdkVersion,
            ),
        )

    override fun grantedStatus(context: Context): PermissionStatus? {
        // Re-read the platform level here: `grantedStatus` has no sdkInt parameter, and the
        // controller's status and request paths must agree on which permission is in play.
        val permission = bodySensorsBackgroundPermission(
            sdkInt = Build.VERSION.SDK_INT,
            targetSdk = context.applicationInfo.targetSdkVersion,
        )
        return if (ContextCompat.checkSelfPermission(context, permission) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            PermissionStatus.Granted
        } else {
            null
        }
    }
}

/**
 * The manifest permission background body sensors asks for on [sdkInt] and [targetSdk].
 *
 * Below API 33 background access is part of `BODY_SENSORS`, so the foreground permission is the
 * honest ask. From API 33 the background permission exists, and Android 16 gives an app targeting
 * 36 the Health Connect one instead. Pure, so every combination can be tested without a Robolectric
 * SDK level.
 */
internal fun bodySensorsBackgroundPermission(sdkInt: Int, targetSdk: Int): String = when {
    sdkInt < Build.VERSION_CODES.TIRAMISU -> bodySensorsPermission(sdkInt, targetSdk)
    sdkInt >= HEALTH_BACKGROUND_API && targetSdk >= HEALTH_BACKGROUND_API ->
        READ_HEALTH_DATA_IN_BACKGROUND
    else -> Manifest.permission.BODY_SENSORS_BACKGROUND
}

/** The Android 16 permission that replaces the body-sensors background permission. */
private const val READ_HEALTH_DATA_IN_BACKGROUND: String =
    "android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND"

/** The first API level that knows [READ_HEALTH_DATA_IN_BACKGROUND]. */
private const val HEALTH_BACKGROUND_API: Int = 36

/**
 * The manifest permission body sensors asks for on [sdkInt] when the app targets [targetSdk].
 *
 * The split is Android 16's: from API 36 an app targeting 36 asks for heart rate alone through
 * `android.permission.health.READ_HEART_RATE`, while an app targeting 35 or lower, or running on
 * API 35 or lower, still asks for `android.permission.BODY_SENSORS`. Pure, so the four
 * combinations can be tested without a Robolectric SDK level.
 */
internal fun bodySensorsPermission(sdkInt: Int, targetSdk: Int): String =
    if (sdkInt >= HEART_RATE_API && targetSdk >= HEART_RATE_API) {
        READ_HEART_RATE
    } else {
        Manifest.permission.BODY_SENSORS
    }

/** The Android 16 permission that narrows body sensors to heart rate. */
private const val READ_HEART_RATE: String = "android.permission.health.READ_HEART_RATE"

/** The first API level that knows [READ_HEART_RATE]. */
private const val HEART_RATE_API: Int = 36
