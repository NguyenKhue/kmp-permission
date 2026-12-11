package dev.lowtide.permission.bluetooth

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import dev.lowtide.permission.declaredPermissions

internal actual fun bluetoothHandler(): PermissionHandler = AndroidBluetoothPermissionHandler

/**
 * Bluetooth on Android: the scan/connect pair from API 31, fine location before it.
 *
 * The API split is what the app can ask on each level. From API 31 an app that only connects needs
 * `BLUETOOTH_CONNECT` alone (no Play review for a scan it never does), so at least one of the pair
 * is required and the other is asked only when declared; every declared one must then be granted.
 * Below API 31 the system gates Bluetooth with `ACCESS_FINE_LOCATION`, so that one permission is
 * both requested and required.
 */
private object AndroidBluetoothPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "bluetooth"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> = when {
        sdkInt >= Build.VERSION_CODES.S -> bluetoothPermissions
        else -> listOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    override fun requiredPermissions(context: Context, sdkInt: Int): List<String> = when {
        sdkInt >= Build.VERSION_CODES.S -> bluetoothRequiredPermissions(declaredPermissions(context))
        else -> listOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    override fun isAvailable(context: Context): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH)

    override fun grantedStatus(context: Context): PermissionStatus? {
        val sdkInt = Build.VERSION.SDK_INT
        if (sdkInt < Build.VERSION_CODES.S) {
            return if (isGranted(context, Manifest.permission.ACCESS_FINE_LOCATION)) {
                PermissionStatus.Granted
            } else {
                null
            }
        }
        return bluetoothGrantedStatus(
            declared = declaredPermissions(context),
            granted = bluetoothPermissions.filter { isGranted(context, it) }.toSet(),
        )
    }
}

/**
 * The API 31+ required set of [AndroidBluetoothPermissionHandler].
 *
 * Separated from the handler so a test can pass the manifest's declared set directly: the
 * production cache is process-wide and internal to permission-core.
 */
internal fun bluetoothRequiredPermissions(declared: Set<String>): List<String> =
    if (declared.any { it in bluetoothPermissions }) {
        // One of the pair declared: the other one is optional.
        emptyList()
    } else {
        // Nothing declared: name both, so the controller's error says what to add.
        bluetoothPermissions
    }

/**
 * The API 31+ grant rule of [AndroidBluetoothPermissionHandler].
 *
 * A connect-only app must not be blocked by the scan permission it did not declare, and a scan-only
 * app must not be blocked by connect; so the declared half of the pair is the whole requirement.
 */
internal fun bluetoothGrantedStatus(
    declared: Set<String>,
    granted: Set<String>,
): PermissionStatus? {
    val declaredPair = bluetoothPermissions.filter { it in declared }.ifEmpty { bluetoothPermissions }
    return if (declaredPair.all { it in granted }) PermissionStatus.Granted else null
}

/** The API 31+ pair, scan first because it is the one Play reviews. */
private val bluetoothPermissions: List<String> = listOf(
    Manifest.permission.BLUETOOTH_SCAN,
    Manifest.permission.BLUETOOTH_CONNECT,
)

private fun isGranted(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
