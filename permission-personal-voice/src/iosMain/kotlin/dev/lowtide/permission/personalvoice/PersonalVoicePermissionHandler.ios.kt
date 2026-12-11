@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.personalvoice

import kotlinx.cinterop.cValue
import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.AVFAudio.AVSpeechSynthesisPersonalVoiceAuthorizationStatus
import platform.AVFAudio.AVSpeechSynthesisPersonalVoiceAuthorizationStatus.AVSpeechSynthesisPersonalVoiceAuthorizationStatusAuthorized
import platform.AVFAudio.AVSpeechSynthesisPersonalVoiceAuthorizationStatus.AVSpeechSynthesisPersonalVoiceAuthorizationStatusDenied
import platform.AVFAudio.AVSpeechSynthesisPersonalVoiceAuthorizationStatus.AVSpeechSynthesisPersonalVoiceAuthorizationStatusNotDetermined
import platform.AVFAudio.AVSpeechSynthesisPersonalVoiceAuthorizationStatus.AVSpeechSynthesisPersonalVoiceAuthorizationStatusUnsupported
import platform.AVFAudio.AVSpeechSynthesizer
import platform.Foundation.NSLog
import platform.Foundation.NSOperatingSystemVersion
import platform.Foundation.NSProcessInfo
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.coroutines.resume

/**
 * Maps AVFAudio's Personal Voice answer to the library's seven statuses.
 *
 * `authorized` is the grant, `denied` the refusal Settings can change, and `unsupported` means the
 * device or the user's setup has no Personal Voice to offer — there is nothing to unlock, so it
 * reads [PermissionStatus.Unavailable]. `notDetermined` is the unanswered prompt. A value this
 * version does not know comes from a newer iOS than the SDK it was compiled with; reading it as
 * [PermissionStatus.PermanentlyDenied] is the safe fold and the log line is there to diagnose the
 * day it happens.
 */
@Suppress("REDUNDANT_ELSE_IN_WHEN") // needed by the shared iOS metadata compile, redundant per target
internal fun personalVoiceStatusOf(
    raw: AVSpeechSynthesisPersonalVoiceAuthorizationStatus,
): PermissionStatus = when (raw) {
    AVSpeechSynthesisPersonalVoiceAuthorizationStatusNotDetermined -> PermissionStatus.NotDetermined
    AVSpeechSynthesisPersonalVoiceAuthorizationStatusDenied -> PermissionStatus.PermanentlyDenied
    AVSpeechSynthesisPersonalVoiceAuthorizationStatusUnsupported -> PermissionStatus.Unavailable
    AVSpeechSynthesisPersonalVoiceAuthorizationStatusAuthorized -> PermissionStatus.Granted
    // The shared iOS source set sees the platform enum as open, so it needs this branch; a case
    // from a newer SDK would land here too, and folds like every other handler.
    else -> {
        NSLog(
            "kmp-permission: unknown AVSpeechSynthesisPersonalVoiceAuthorizationStatus $raw, " +
                "reading it as permanently denied",
        )
        PermissionStatus.PermanentlyDenied
    }
}

/**
 * Personal Voice on iOS 17+: `AVSpeechSynthesizer`'s personal voice authorization.
 *
 * The status is a class property and the request a class method, so no synthesizer instance is
 * needed — and none is created, because the app may use its own. Below iOS 17 the API does not
 * exist: the status is [PermissionStatus.Unavailable] and [prompt] does nothing. The status value
 * is a Kotlin enum, so an unknown raw value from a newer iOS throws at the interop boundary
 * instead of arriving as a number; [status] catches that, logs, and reads
 * [PermissionStatus.PermanentlyDenied] — never a false grant.
 */
internal class PersonalVoiceIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = emptyList()

    override suspend fun status(): PermissionStatus =
        if (!isSupported()) {
            PermissionStatus.Unavailable
        } else {
            runCatching {
                personalVoiceStatusOf(AVSpeechSynthesizer.personalVoiceAuthorizationStatus)
            }.getOrElse { error ->
                NSLog(
                    "kmp-permission: unknown AVSpeechSynthesisPersonalVoiceAuthorizationStatus, " +
                        "reading it as permanently denied: $error",
                )
                PermissionStatus.PermanentlyDenied
            }
        }

    override suspend fun prompt() {
        // Below iOS 17 there is nothing to ask, and no completion would ever arrive.
        if (!isSupported()) return

        // The completion may arrive on any queue and may arrive twice; it hops to the main queue,
        // where the handler lives, and resumes the continuation once. A resume after cancellation
        // is dropped instead of crashing.
        suspendCancellableCoroutine<Unit> { continuation ->
            AVSpeechSynthesizer.requestPersonalVoiceAuthorizationWithCompletionHandler { _ ->
                dispatch_async(dispatch_get_main_queue()) {
                    if (continuation.isActive) continuation.resume(Unit)
                }
            }
        }
    }
}

/** Whether this process runs an OS that has Personal Voice authorization (iOS 17 and later). */
private fun isSupported(): Boolean =
    NSProcessInfo.processInfo.isOperatingSystemAtLeastVersion(
        cValue<NSOperatingSystemVersion> { majorVersion = 17; minorVersion = 0; patchVersion = 0 },
    )

internal actual fun personalVoiceHandler(): PermissionHandler = PersonalVoiceIosHandler()
