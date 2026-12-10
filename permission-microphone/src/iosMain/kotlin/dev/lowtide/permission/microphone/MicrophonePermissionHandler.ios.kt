@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.microphone

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.AVFAudio.AVAudioApplication
import platform.AVFAudio.AVAudioApplicationRecordPermission
import platform.AVFAudio.AVAudioApplicationRecordPermissionDenied
import platform.AVFAudio.AVAudioApplicationRecordPermissionGranted
import platform.AVFAudio.AVAudioApplicationRecordPermissionUndetermined
import platform.Foundation.NSLog
import kotlin.coroutines.resume

/**
 * Maps AVAudioApplication's recording answer to the library's seven statuses.
 *
 * The iOS 17 API has no `restricted` case, so this mapping has no branch for one; a value from a
 * newer iOS reads as [PermissionStatus.PermanentlyDenied] and logs, like the other handlers.
 */
internal fun microphoneStatusOf(
    raw: AVAudioApplicationRecordPermission,
): PermissionStatus = when (raw) {
    AVAudioApplicationRecordPermissionUndetermined -> PermissionStatus.NotDetermined
    AVAudioApplicationRecordPermissionDenied -> PermissionStatus.PermanentlyDenied
    AVAudioApplicationRecordPermissionGranted -> PermissionStatus.Granted
    else -> {
        NSLog(
            "kmp-permission: unknown AVAudioApplicationRecordPermission $raw, " +
                "reading it as permanently denied",
        )
        PermissionStatus.PermanentlyDenied
    }
}

/**
 * The microphone on iOS: `AVAudioApplication` record permission.
 *
 * AVAudioApplication rather than the older AVAudioSession API: it is the iOS 17 replacement and
 * the one Apple documents for a permission check.
 */
internal class MicrophoneIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = listOf("NSMicrophoneUsageDescription")

    override suspend fun status(): PermissionStatus =
        microphoneStatusOf(AVAudioApplication.sharedInstance.recordPermission)

    override suspend fun prompt() {
        // Same double-answer and cancellation guard as camera: the callback is not ours.
        suspendCancellableCoroutine<Unit> { continuation ->
            AVAudioApplication.requestRecordPermissionWithCompletionHandler { _ ->
                if (continuation.isActive) continuation.resume(Unit)
            }
        }
    }
}

internal actual fun microphoneHandler(): PermissionHandler = MicrophoneIosHandler()
