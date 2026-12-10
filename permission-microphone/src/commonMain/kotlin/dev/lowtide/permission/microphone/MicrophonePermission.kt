package dev.lowtide.permission.microphone

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The microphone permission, as the app asks for it.
 *
 * Android: `android.permission.RECORD_AUDIO`. Its status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable] when the device has no microphone and
 * [dev.lowtide.permission.PermissionStatus.Restricted] when a user restriction mutes the microphone
 * (`DISALLOW_UNMUTE_MICROPHONE`), which Settings cannot undo.
 *
 * iOS: placeholder for now; this module has no iOS implementation yet.
 *
 * The app must declare `<uses-permission android:name="android.permission.RECORD_AUDIO" />` itself; a
 * missing declaration makes `PermissionController.request` throw.
 */
public object MicrophonePermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = microphoneHandler()
}

/**
 * The platform implementation of [MicrophonePermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun microphoneHandler(): PermissionHandler
