@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.camera

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.AVFoundation.AVAuthorizationStatus
import platform.AVFoundation.AVAuthorizationStatusAuthorized
import platform.AVFoundation.AVAuthorizationStatusDenied
import platform.AVFoundation.AVAuthorizationStatusNotDetermined
import platform.AVFoundation.AVAuthorizationStatusRestricted
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.authorizationStatusForMediaType
import platform.AVFoundation.requestAccessForMediaType
import platform.Foundation.NSLog
import kotlin.coroutines.resume

/**
 * Maps AVFoundation's camera answer to the library's seven statuses.
 *
 * A value this version does not know comes from a newer iOS than the SDK it was compiled with;
 * reading it as [PermissionStatus.PermanentlyDenied] is the safe fold (never a false grant, and
 * Settings is still a way out) and the log line is there to diagnose the day it happens.
 */
internal fun cameraStatusOf(raw: AVAuthorizationStatus): PermissionStatus = when (raw) {
    AVAuthorizationStatusNotDetermined -> PermissionStatus.NotDetermined
    AVAuthorizationStatusRestricted -> PermissionStatus.Restricted
    AVAuthorizationStatusDenied -> PermissionStatus.PermanentlyDenied
    AVAuthorizationStatusAuthorized -> PermissionStatus.Granted
    else -> {
        NSLog(
            "kmp-permission: unknown AVAuthorizationStatus $raw, reading it as permanently denied",
        )
        PermissionStatus.PermanentlyDenied
    }
}

/**
 * The camera on iOS: `AVCaptureDevice` authorization for video.
 *
 * It always plays a system prompt from `notDetermined` and never reports `Unavailable`: every iOS
 * 18.2 device has a camera, and the simulator still shows the prompt.
 */
internal class CameraIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = listOf("NSCameraUsageDescription")

    override suspend fun status(): PermissionStatus =
        cameraStatusOf(
            AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo),
        )

    override suspend fun prompt() {
        // The completion may arrive on any queue and may arrive twice; the continuation is
        // resumed once, and a resume after cancellation is dropped instead of crashing.
        suspendCancellableCoroutine<Unit> { continuation ->
            AVCaptureDevice.requestAccessForMediaType(AVMediaTypeVideo) { _: Boolean ->
                if (continuation.isActive) continuation.resume(Unit)
            }
        }
    }
}

internal actual fun cameraHandler(): PermissionHandler = CameraIosHandler()
