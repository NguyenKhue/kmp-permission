@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.speech

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSLog
import platform.Speech.SFSpeechRecognizer
import platform.Speech.SFSpeechRecognizerAuthorizationStatus
import platform.Speech.SFSpeechRecognizerAuthorizationStatus.SFSpeechRecognizerAuthorizationStatusAuthorized
import platform.Speech.SFSpeechRecognizerAuthorizationStatus.SFSpeechRecognizerAuthorizationStatusDenied
import platform.Speech.SFSpeechRecognizerAuthorizationStatus.SFSpeechRecognizerAuthorizationStatusNotDetermined
import platform.Speech.SFSpeechRecognizerAuthorizationStatus.SFSpeechRecognizerAuthorizationStatusRestricted
import kotlin.coroutines.resume

/**
 * Maps Speech's answer to the library's seven statuses.
 *
 * The enum declares `denied` before `restricted`, which is unusual among Apple's frameworks, so the
 * cases are matched by name. This is a Kotlin enum rather than an integer constant: a case from a
 * newer iOS throws at the interop boundary before it can reach this function, which is why the
 * handler reads the status inside `runCatching` instead of expecting an "unknown" branch here.
 */
@Suppress("REDUNDANT_ELSE_IN_WHEN") // needed by the shared iOS metadata compile, redundant per target
internal fun speechStatusOf(raw: SFSpeechRecognizerAuthorizationStatus): PermissionStatus = when (raw) {
    SFSpeechRecognizerAuthorizationStatusNotDetermined -> PermissionStatus.NotDetermined
    SFSpeechRecognizerAuthorizationStatusDenied -> PermissionStatus.PermanentlyDenied
    SFSpeechRecognizerAuthorizationStatusRestricted -> PermissionStatus.Restricted
    SFSpeechRecognizerAuthorizationStatusAuthorized -> PermissionStatus.Granted
    // The shared iOS source set sees the platform enum as open, so it needs this branch; a case
    // from a newer SDK would land here too, and folds like every other handler.
    else -> {
        NSLog("kmp-permission: unknown SFSpeechRecognizerAuthorizationStatus $raw, reading it as permanently denied")
        PermissionStatus.PermanentlyDenied
    }
}

/**
 * Speech recognition on iOS: `SFSpeechRecognizer` authorization.
 *
 * The permission covers recognition only, not the microphone: an app that listens asks for
 * `MicrophonePermission` as well. `authorizationStatus()` returns a Kotlin enum, so an unknown raw
 * value from a newer iOS surfaces as an exception at the interop boundary rather than as a number;
 * the status read catches it, logs, and reads [PermissionStatus.PermanentlyDenied] — never a false
 * grant, and Settings remains a way out.
 */
internal class SpeechIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = listOf("NSSpeechRecognitionUsageDescription")

    override suspend fun status(): PermissionStatus = runCatching {
        speechStatusOf(SFSpeechRecognizer.authorizationStatus())
    }.getOrElse { error ->
        NSLog(
            "kmp-permission: unknown SFSpeechRecognizerAuthorizationStatus, " +
                "reading it as permanently denied: $error",
        )
        PermissionStatus.PermanentlyDenied
    }

    override suspend fun prompt() {
        // The handler is called on an arbitrary queue and may arrive twice; the continuation is
        // resumed once, and a resume after cancellation is dropped instead of crashing.
        suspendCancellableCoroutine<Unit> { continuation ->
            SFSpeechRecognizer.requestAuthorization { _: SFSpeechRecognizerAuthorizationStatus ->
                if (continuation.isActive) continuation.resume(Unit)
            }
        }
    }
}

internal actual fun speechHandler(): PermissionHandler = SpeechIosHandler()
