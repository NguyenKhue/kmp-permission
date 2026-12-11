package dev.lowtide.permission.phone

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The add-voicemail permission, as the app asks for it.
 *
 * Android: `com.android.voicemail.permission.ADD_VOICEMAIL`, for adding a voicemail to the system's
 * voicemail store. It has no hardware check — voicemail is data the platform keeps — so its status
 * never reads [dev.lowtide.permission.PermissionStatus.Unavailable], even on a device whose dialer
 * has no voicemail feature.
 *
 * iOS: there is no add-voicemail permission, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable] and no prompt is ever shown. CallKit and
 * the system Phone app own voicemail.
 *
 * On Android the app must declare
 * `<uses-permission android:name="com.android.voicemail.permission.ADD_VOICEMAIL" />` itself; a
 * missing declaration makes `PermissionController.request` throw.
 */
public object AddVoicemailPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = addVoicemailHandler()
}

/**
 * The platform implementation of [AddVoicemailPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun addVoicemailHandler(): PermissionHandler
