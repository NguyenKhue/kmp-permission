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

internal actual fun bluetoothAdvertiseHandler(): PermissionHandler =
    AndroidBluetoothAdvertisePermissionHandler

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
 * Advertising on Android: `BLUETOOTH_ADVERTISE` from API 31, nothing before it.
 *
 * Before API 31 advertising is not a permission of its own: the system gates it with the same
 * location-backed Bluetooth access the scan/connect pair replaces, so this handler reports
 * [PermissionStatus.Granted] and asks for nothing there. From API 31 the permission exists and the
 * manifest has to declare it — a missing declaration is the controller's error to report.
 */
private object AndroidBluetoothAdvertisePermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "bluetooth_advertise"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        bluetoothAdvertisePermissions(sdkInt)

    // Advertising needs the radio itself, so a device without Bluetooth reads Unavailable on every
    // API level rather than Granted below 31.
    override fun isAvailable(context: Context): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH)

    override fun grantedStatus(context: Context): PermissionStatus? =
        bluetoothAdvertiseGrantedStatus(
            sdkInt = Build.VERSION.SDK_INT,
            granted = isGranted(context, Manifest.permission.BLUETOOTH_ADVERTISE),
        )
}

/**
 * The manifest permission advertising asks for on [sdkInt].
 *
 * Pure, so both sides of the API 31 split can be tested without a Robolectric SDK level.
 */
internal fun bluetoothAdvertisePermissions(sdkInt: Int): List<String> =
    if (sdkInt >= Build.VERSION_CODES.S) {
        listOf(Manifest.permission.BLUETOOTH_ADVERTISE)
    } else {
        emptyList()
    }

/**
 * The grant rule of [AndroidBluetoothAdvertisePermissionHandler].
 *
 * Below API 31 there is no permission to hold, and the location-backed Bluetooth grant already
 * covers advertising, so the answer is [PermissionStatus.Granted]; from API 31 only the
 * `BLUETOOTH_ADVERTISE` check matters.
 */
internal fun bluetoothAdvertiseGrantedStatus(
    sdkInt: Int,
    granted: Boolean,
): PermissionStatus? =
    if (sdkInt < Build.VERSION_CODES.S || granted) PermissionStatus.Granted else null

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
