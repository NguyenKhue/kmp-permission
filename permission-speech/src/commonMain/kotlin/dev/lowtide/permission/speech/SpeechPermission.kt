package dev.lowtide.permission.speech

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The speech recognition permission, as the app asks for it.
 *
 * Android: the platform has no speech permission — on-device and cloud recognizers are gated only
 * by the microphone — so the status is [dev.lowtide.permission.PermissionStatus.Granted] and the
 * request asks for nothing. An app that records audio asks for `MicrophonePermission` separately,
 * exactly as on iOS.
 *
 * iOS: `SFSpeechRecognizer.authorizationStatus()`. `authorized` reads
 * [dev.lowtide.permission.PermissionStatus.Granted]; the enum declares `denied` before `restricted`
 * and is mapped by name. Reading the status can throw at the interop boundary when a newer iOS
 * reports a case this SDK does not know; that reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied] and is logged. Speech recognition
 * does not include the microphone: an app that listens asks for `MicrophonePermission` too. The app
 * declares `NSSpeechRecognitionUsageDescription` in its `Info.plist`; a missing key makes
 * `PermissionController.request` throw.
 */
public object SpeechPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = speechHandler()
}

/**
 * The platform implementation of [SpeechPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun speechHandler(): PermissionHandler
