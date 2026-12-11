@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.safety

import kotlinx.cinterop.cValue
import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSOperatingSystemVersion
import platform.Foundation.NSProcessInfo
import platform.SafetyKit.SACrashDetectionManager
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.coroutines.resume

/**
 * Crash Detection on iOS 16+: `SACrashDetectionManager` authorization.
 *
 * A device without Crash Detection hardware — most iPads, and Macs running the iPad app — reports
 * `isAvailable` false, so the status is [PermissionStatus.Unavailable] and [prompt] does nothing;
 * so is every OS before 16, where the framework does not exist.
 *
 * The app must carry the `com.apple.developer.safetykit` entitlement, which Apple grants by
 * request. Without it the request fails without showing a prompt, so [status] keeps reporting
 * [PermissionStatus.NotDetermined] rather than inventing a refusal.
 *
 * The manager is created per call; it holds no state this module needs. Its request reports
 * through a completion handler, which may arrive on any queue; [prompt] hops to the main queue and
 * resumes once.
 */
internal class CrashDetectionIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = emptyList()

    override suspend fun status(): PermissionStatus {
        if (!isSupported() || !SACrashDetectionManager.isAvailable()) {
            return PermissionStatus.Unavailable
        }
        return crashDetectionStatusOf(SACrashDetectionManager().authorizationStatus)
    }

    override suspend fun prompt() {
        if (!isSupported() || !SACrashDetectionManager.isAvailable()) return

        suspendCancellableCoroutine<Unit> { continuation ->
            SACrashDetectionManager().requestAuthorizationWithCompletionHandler { _: Long, _: platform.Foundation.NSError? ->
                dispatch_async(dispatch_get_main_queue()) {
                    if (continuation.isActive) continuation.resume(Unit)
                }
            }
        }
    }
}

/** Whether this process runs an OS that has SafetyKit authorization (iOS 16 and later). */
private fun isSupported(): Boolean =
    NSProcessInfo.processInfo.isOperatingSystemAtLeastVersion(
        cValue<NSOperatingSystemVersion> { majorVersion = 16; minorVersion = 0; patchVersion = 0 },
    )

internal actual fun crashDetectionHandler(): PermissionHandler = CrashDetectionIosHandler()
