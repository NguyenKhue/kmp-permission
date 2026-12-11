package dev.lowtide.permission.personalvoice

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The Personal Voice permission, as the app asks for it.
 *
 * iOS 17+: `AVSpeechSynthesizer.personalVoiceAuthorizationStatus`, asked with
 * `requestPersonalVoiceAuthorization`. `authorized` reads
 * [dev.lowtide.permission.PermissionStatus.Granted], `denied` reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied], `unsupported` — the device or the
 * user's settings have no Personal Voice — reads
 * [dev.lowtide.permission.PermissionStatus.Unavailable], and `notDetermined` reads
 * [dev.lowtide.permission.PermissionStatus.NotDetermined]; a value from a newer iOS reads
 * [dev.lowtide.permission.PermissionStatus.PermanentlyDenied] and is logged. Below iOS 17 the
 * framework has no Personal Voice API, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable]. Personal Voice needs no `Info.plist` key;
 * the user creates a voice in Settings, and the app only asks to use it.
 *
 * Android: the platform has no Personal Voice, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable], the request asks for nothing, and the app
 * declares no permission for it.
 */
public object PersonalVoicePermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = personalVoiceHandler()
}

/**
 * The platform implementation of [PersonalVoicePermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun personalVoiceHandler(): PermissionHandler
