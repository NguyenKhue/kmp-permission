package dev.lowtide.permission.health

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.LimitedReason
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun healthHandler(
    read: Set<HealthDataType>,
    write: Set<HealthDataType>,
): PermissionHandler = AndroidHealthPermissionHandler(read, write)

internal actual fun healthBackgroundHandler(): PermissionHandler =
    AndroidHealthBackgroundPermissionHandler

internal actual fun healthHistoryHandler(): PermissionHandler =
    AndroidHealthHistoryPermissionHandler

/**
 * Health on Android: one Health Connect permission per requested data type.
 *
 * The permissions are framework runtime permissions from Android 14 (API 34), so they go through
 * the normal dialog. Below API 34 the standalone Health Connect app needs the `connect-client`
 * library instead, which this module does not support: [isAvailable] is false and the controller
 * reads [PermissionStatus.Unavailable].
 */
internal class AndroidHealthPermissionHandler(
    read: Set<HealthDataType>,
    write: Set<HealthDataType>,
) : AndroidPermissionHandler {

    /**
     * Sorted and distinct, so the same type sets always produce the same request and the same
     * "already asked" flag.
     */
    private val permissions: List<String> = healthPermissions(read, write)

    /**
     * The stable key of this permission's "already asked" flag.
     *
     * The requested permissions do not depend on the API level (every one of them first exists at
     * 34), so the key built here is the list the running SDK asks for.
     */
    override val flagKey: String = healthFlagKey(permissions)

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> = permissions

    override fun isAvailable(context: Context): Boolean = healthAvailable(Build.VERSION.SDK_INT)

    override fun grantedStatus(context: Context): PermissionStatus? {
        if (permissions.isEmpty()) return null

        val granted = permissions.count { permission ->
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }
        return healthGrantedStatus(granted = granted, requested = permissions.size)
    }
}

/** Background health reads on Android 14 and later. */
private object AndroidHealthBackgroundPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "health_background"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        listOf(READ_HEALTH_DATA_IN_BACKGROUND)

    override fun isAvailable(context: Context): Boolean = healthAvailable(Build.VERSION.SDK_INT)

    override fun grantedStatus(context: Context): PermissionStatus? =
        singlePermissionStatus(context, READ_HEALTH_DATA_IN_BACKGROUND)
}

/** Health history beyond 30 days, on Android 14 and later. */
private object AndroidHealthHistoryPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "health_history"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        listOf(READ_HEALTH_DATA_HISTORY)

    override fun isAvailable(context: Context): Boolean = healthAvailable(Build.VERSION.SDK_INT)

    override fun grantedStatus(context: Context): PermissionStatus? =
        singlePermissionStatus(context, READ_HEALTH_DATA_HISTORY)
}

/**
 * The Health Connect permissions [read] and [write] ask for on Android.
 *
 * Read types become `READ_…`, write types `WRITE_…`, sorted and distinct. A suffix can differ
 * from the entry name where Health Connect does (exercise routes, medical data), and a type
 * without a suffix in that direction contributes nothing — so every name here exists in Health
 * Connect's list. Pure, so the mapping can be tested without a device.
 */
internal fun healthPermissions(
    read: Set<HealthDataType>,
    write: Set<HealthDataType>,
): List<String> {
    val readPermissions = read.mapNotNull { type ->
        type.androidReadSuffix?.let { suffix -> HEALTH_PERMISSION_PREFIX + "READ_" + suffix }
    }
    val writePermissions = write.mapNotNull { type ->
        type.androidWriteSuffix?.let { suffix -> HEALTH_PERMISSION_PREFIX + "WRITE_" + suffix }
    }
    return (readPermissions + writePermissions).distinct().sorted()
}

/**
 * The "already asked" flag key for Health Connect [permissions]: `health:` plus the sorted names
 * joined by `,`, stable for one set regardless of iteration order.
 */
internal fun healthFlagKey(permissions: List<String>): String =
    "health:" + permissions.sorted().joinToString(",")

/**
 * The status of a Health Connect request where [granted] of [requested] permissions are granted:
 * none reads null (nothing to report, the controller infers the rest), all reads
 * [PermissionStatus.Granted], and anything between reads [PermissionStatus.Limited] with
 * [LimitedReason.PartialHealthData]. Pure, so each branch is testable without a device.
 */
internal fun healthGrantedStatus(granted: Int, requested: Int): PermissionStatus? = when {
    granted <= 0 -> null
    granted >= requested -> PermissionStatus.Granted
    else -> PermissionStatus.Limited(LimitedReason.PartialHealthData)
}

/**
 * Whether this API level has the Health Connect permissions as framework runtime permissions.
 *
 * Android 14 (API 34) introduced them; older versions reach Health Connect only through its
 * standalone APK and the separate client library, which this module does not support. Pure, so
 * the boundary can be tested at any SDK level.
 */
internal fun healthAvailable(sdkInt: Int): Boolean = sdkInt >= HEALTH_PERMISSIONS_API

/** The current state of [permission], the all-or-nothing case of a single permission. */
private fun singlePermissionStatus(context: Context, permission: String): PermissionStatus? =
    if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) {
        PermissionStatus.Granted
    } else {
        null
    }

/** The prefix Health Connect permissions share with every framework permission. */
private const val HEALTH_PERMISSION_PREFIX: String = "android.permission.health."

/** `android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND`. */
private const val READ_HEALTH_DATA_IN_BACKGROUND: String =
    "android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND"

/** `android.permission.health.READ_HEALTH_DATA_HISTORY`. */
private const val READ_HEALTH_DATA_HISTORY: String =
    "android.permission.health.READ_HEALTH_DATA_HISTORY"

/** The first API level with the Health Connect permissions in the framework. */
private const val HEALTH_PERMISSIONS_API: Int = 34
