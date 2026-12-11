@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.wallet

import kotlinx.cinterop.cValue
import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSLog
import platform.Foundation.NSOperatingSystemVersion
import platform.Foundation.NSProcessInfo
import platform.PassKit.PKPassLibrary
import platform.PassKit.PKPassLibraryAuthorizationStatusAuthorized
import platform.PassKit.PKPassLibraryAuthorizationStatusDenied
import platform.PassKit.PKPassLibraryAuthorizationStatusNotDetermined
import platform.PassKit.PKPassLibraryAuthorizationStatusRestricted
import platform.PassKit.PKPassLibraryCapability
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.coroutines.resume

/**
 * The capability this module asks for: adding passes to Wallet in the background.
 *
 * A `PKPassLibraryCapability` value rather than a raw integer, so the interop layer keeps the
 * declaration in step with the SDK.
 */
private val backgroundAddPasses: PKPassLibraryCapability =
    PKPassLibraryCapability.PKPassLibraryCapabilityBackgroundAddPasses

/**
 * Maps PassKit's capability answer to the library's seven statuses.
 *
 * Not determined has the unusual value -1 in PassKit, which is why the cases are matched by name
 * rather than by declaration order. A value this version does not know comes from a newer iOS
 * than the SDK it was compiled with; reading it as [PermissionStatus.PermanentlyDenied] is the
 * safe fold and the log line is there to diagnose the day it happens.
 */
internal fun walletBackgroundPassesStatusOf(raw: Long): PermissionStatus = when (raw) {
    PKPassLibraryAuthorizationStatusNotDetermined -> PermissionStatus.NotDetermined
    PKPassLibraryAuthorizationStatusDenied -> PermissionStatus.PermanentlyDenied
    PKPassLibraryAuthorizationStatusRestricted -> PermissionStatus.Restricted
    PKPassLibraryAuthorizationStatusAuthorized -> PermissionStatus.Granted
    else -> {
        NSLog(
            "kmp-permission: unknown PKPassLibraryAuthorizationStatus $raw, " +
                "reading it as permanently denied",
        )
        PermissionStatus.PermanentlyDenied
    }
}

/**
 * Wallet background passes on iOS 26+: `PKPassLibrary`'s capability authorization.
 *
 * Below iOS 26 there is no capability API, and a device without the Wallet pass library cannot
 * answer either, so both read [PermissionStatus.Unavailable] and [prompt] does nothing. The
 * library instance is created lazily because a status read is the first time the app needs it.
 *
 * `requestAuthorizationForCapability` reports its answer through a completion handler, which may
 * arrive on any queue; [prompt] hops to the main queue and resumes once. Whether the user granted
 * is not returned: the controller re-reads [status], the same as every other handler.
 */
internal class WalletBackgroundPassesIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = emptyList()

    private val library: PKPassLibrary by lazy { PKPassLibrary() }

    override suspend fun status(): PermissionStatus {
        if (!isSupported() || !PKPassLibrary.isPassLibraryAvailable()) {
            return PermissionStatus.Unavailable
        }
        return walletBackgroundPassesStatusOf(
            library.authorizationStatusForCapability(backgroundAddPasses),
        )
    }

    override suspend fun prompt() {
        if (!isSupported() || !PKPassLibrary.isPassLibraryAvailable()) return

        suspendCancellableCoroutine<Unit> { continuation ->
            library.requestAuthorizationForCapability(backgroundAddPasses) { _: Long ->
                dispatch_async(dispatch_get_main_queue()) {
                    if (continuation.isActive) continuation.resume(Unit)
                }
            }
        }
    }
}

/** Whether this process runs an OS that has Wallet capability authorization (iOS 26 and later). */
private fun isSupported(): Boolean =
    NSProcessInfo.processInfo.isOperatingSystemAtLeastVersion(
        cValue<NSOperatingSystemVersion> { majorVersion = 26; minorVersion = 0; patchVersion = 0 },
    )

internal actual fun walletBackgroundPassesHandler(): PermissionHandler =
    WalletBackgroundPassesIosHandler()
