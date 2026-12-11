@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.imagecapture

import kotlinx.cinterop.cValue
import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSLog
import platform.Foundation.NSOperatingSystemVersion
import platform.Foundation.NSProcessInfo
import platform.ImageCaptureCore.ICAuthorizationStatusAuthorized
import platform.ImageCaptureCore.ICAuthorizationStatusDenied
import platform.ImageCaptureCore.ICAuthorizationStatusNotDetermined
import platform.ImageCaptureCore.ICAuthorizationStatusRestricted
import platform.ImageCaptureCore.ICDeviceBrowser
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.coroutines.resume

/**
 * Maps Image Capture's answer to the library's seven statuses.
 *
 * The authorization status is an `NSString` constant rather than an enum, so a value this version
 * does not know can arrive at runtime; reading it as [PermissionStatus.PermanentlyDenied] is the
 * safe fold and the log line is there to diagnose the day it happens. `null` (the framework not
 * having an answer) lands in the same branch.
 */
internal fun imageCaptureStatusOf(raw: String?): PermissionStatus = when (raw) {
    // No answer at all: ImageCaptureCore has no device browser to ask here (measured on the iOS 27
    // simulator, which returns nil), so the feature is unavailable rather than refused.
    null -> PermissionStatus.Unavailable
    ICAuthorizationStatusNotDetermined -> PermissionStatus.NotDetermined
    ICAuthorizationStatusDenied -> PermissionStatus.PermanentlyDenied
    ICAuthorizationStatusRestricted -> PermissionStatus.Restricted
    ICAuthorizationStatusAuthorized -> PermissionStatus.Granted
    else -> {
        NSLog(
            "kmp-permission: unknown ICAuthorizationStatus $raw, " +
                "reading it as permanently denied",
        )
        PermissionStatus.PermanentlyDenied
    }
}

/**
 * Image Capture on iOS 14+: `ICDeviceBrowser`'s contents or control authorization.
 *
 * Reading media from an attached camera or scanner is one grant and controlling the device —
 * taking a picture, deleting a file, changing a setting — is another, so one handler class serves
 * both with [control] choosing the property and the request method.
 *
 * The browser is created lazily and kept, because it is the object that talks to the Image Capture
 * agent process; creating one for a status read and throwing it away would repeat that handshake.
 * [status] reads the property without showing anything. [prompt] runs the framework's request
 * with a completion handler, which may arrive on any queue, so it hops to the main queue where
 * the handler lives and resumes exactly once.
 */
internal class ImageCaptureIosHandler(
    private val control: Boolean,
) : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = emptyList()

    private val browser: ICDeviceBrowser by lazy { ICDeviceBrowser() }

    override suspend fun status(): PermissionStatus {
        if (!isSupported()) return PermissionStatus.Unavailable
        val raw = if (control) {
            browser.controlAuthorizationStatus
        } else {
            browser.contentsAuthorizationStatus
        }
        return imageCaptureStatusOf(raw)
    }

    override suspend fun prompt() {
        if (!isSupported()) return

        // The reply may arrive on any queue and may arrive twice; it hops to the main queue,
        // where the handler lives, and resumes the continuation once. A resume after cancellation
        // is dropped instead of crashing.
        suspendCancellableCoroutine<Unit> { continuation ->
            val reply: (String?) -> Unit = {
                dispatch_async(dispatch_get_main_queue()) {
                    if (continuation.isActive) continuation.resume(Unit)
                }
            }
            if (control) {
                browser.requestControlAuthorizationWithCompletion(reply)
            } else {
                browser.requestContentsAuthorizationWithCompletion(reply)
            }
        }
    }
}

/** Whether this process runs an OS that has Image Capture authorization (iOS 14 and later). */
private fun isSupported(): Boolean =
    NSProcessInfo.processInfo.isOperatingSystemAtLeastVersion(
        cValue<NSOperatingSystemVersion> { majorVersion = 14; minorVersion = 0; patchVersion = 0 },
    )

internal actual fun imageCaptureContentsHandler(): PermissionHandler =
    ImageCaptureIosHandler(control = false)

internal actual fun imageCaptureControlHandler(): PermissionHandler =
    ImageCaptureIosHandler(control = true)
