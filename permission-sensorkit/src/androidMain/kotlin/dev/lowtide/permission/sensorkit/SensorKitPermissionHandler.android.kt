package dev.lowtide.permission.sensorkit

import android.content.Context
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

@Suppress("UNUSED_PARAMETER") // the sensor set is an iOS concept
internal actual fun sensorKitHandler(sensors: Set<SensorKitSensor>): PermissionHandler =
    AndroidSensorKitPermissionHandler

/**
 * SensorKit on Android: no permission and no capability.
 *
 * SensorKit is Apple's research data store; Android's nearest equivalents are Health Connect and
 * the sensor APIs, which have their own modules and permissions. [isAvailable] is false, so the
 * controller reports [PermissionStatus.Unavailable] without asking anything. The empty request
 * list keeps an accidental request from throwing, and the null grant status keeps it from reading
 * as denied.
 */
private object AndroidSensorKitPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "sensorkit"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> = emptyList()

    override fun isAvailable(context: Context): Boolean = false

    override fun grantedStatus(context: Context): PermissionStatus? = null
}
