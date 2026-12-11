@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.bluetooth

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import platform.CoreBluetooth.CBCentralManager
import platform.CoreBluetooth.CBCentralManagerDelegateProtocol
import platform.CoreBluetooth.CBManager
import platform.CoreBluetooth.CBManagerAuthorizationAllowedAlways
import platform.CoreBluetooth.CBManagerAuthorizationDenied
import platform.CoreBluetooth.CBManagerAuthorizationNotDetermined
import platform.CoreBluetooth.CBManagerAuthorizationRestricted
import platform.Foundation.NSLog
import platform.darwin.NSObject

/**
 * Maps CoreBluetooth's answer to the library's seven statuses.
 *
 * `allowedAlways` is the grant this framework reports for any allowed use — CoreBluetooth does not
 * distinguish "while using" — and `restricted`/`denied` are the matching refusals. A value this
 * version does not know comes from a newer iOS than the SDK it was compiled with; reading it as
 * [PermissionStatus.PermanentlyDenied] is the safe fold and the log line is there to diagnose the
 * day it happens.
 */
internal fun bluetoothStatusOf(raw: Long): PermissionStatus = when (raw) {
    CBManagerAuthorizationNotDetermined -> PermissionStatus.NotDetermined
    CBManagerAuthorizationRestricted -> PermissionStatus.Restricted
    CBManagerAuthorizationDenied -> PermissionStatus.PermanentlyDenied
    CBManagerAuthorizationAllowedAlways -> PermissionStatus.Granted
    else -> {
        NSLog(
            "kmp-permission: unknown CBManagerAuthorization $raw, reading it as permanently denied",
        )
        PermissionStatus.PermanentlyDenied
    }
}

/**
 * Bluetooth on iOS: `CBManager.authorization`, prompted by creating a `CBCentralManager`.
 *
 * Creating the manager is what makes iOS show the Bluetooth prompt, and the answer arrives through
 * its delegate. The manager and the delegate are kept in fields until the wait ends: a central
 * manager deallocated while its prompt is up would lose the answer, and the manager's `delegate`
 * property does not retain the delegate. The radio's power state is deliberately never read — a
 * powered-off or missing radio is not an authorization state, so this permission never reads
 * [PermissionStatus.Unavailable].
 */
internal class BluetoothIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = listOf("NSBluetoothAlwaysUsageDescription")

    private val poller = AuthorizationPoller(
        isDetermined = { CBManager.authorization != CBManagerAuthorizationNotDetermined },
    )

    // Non-null only while a prompt is awaited; the delegate is held strongly, the manager weakly
    // holds it.
    private var manager: CBCentralManager? = null
    private var delegate: BluetoothDelegate? = null

    override suspend fun status(): PermissionStatus = bluetoothStatusOf(CBManager.authorization)

    override suspend fun prompt() {
        try {
            poller.await {
                val promptDelegate = BluetoothDelegate(poller)
                delegate = promptDelegate
                manager = CBCentralManager(delegate = promptDelegate, queue = null)
            }
        } finally {
            // The prompt is over: the manager has nothing left to report, and keeping it would keep
            // its delegate and the radio alive for the life of the process.
            manager = null
            delegate = null
        }
    }
}

/**
 * The central manager delegate: an authorization change is the only event this prompt needs.
 *
 * Kept separate from the handler so the decision logic stays in [AuthorizationPoller] and can be
 * tested without a radio.
 */
internal class BluetoothDelegate(
    private val poller: AuthorizationPoller,
) : NSObject(), CBCentralManagerDelegateProtocol {

    override fun centralManagerDidUpdateState(central: CBCentralManager) {
        // The state can still be "authorization undetermined" here — the manager was just created —
        // so the poller checks the authorization itself rather than trusting this callback.
        poller.onEvent()
    }
}

internal actual fun bluetoothHandler(): PermissionHandler = BluetoothIosHandler()

/**
 * Advertising on iOS: the same `CBManager.authorization` as [BluetoothPermission].
 *
 * CoreBluetooth reports one authorization for every Bluetooth use — scanning, connecting and
 * advertising — so this handler is [BluetoothIosHandler] again rather than a second mapping. A
 * separate instance keeps a prompt on one permission object from sharing its delegate state with
 * the other.
 */
internal actual fun bluetoothAdvertiseHandler(): PermissionHandler = BluetoothIosHandler()
