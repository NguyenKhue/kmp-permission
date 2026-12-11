package dev.lowtide.permission.phone

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The answer-calls permission, as the app asks for it.
 *
 * Android: `android.permission.ANSWER_PHONE_CALLS` from API 26, for answering a call on the user's
 * behalf. Below API 26, or on a device without the telephony feature (`FEATURE_TELEPHONY`), the
 * status is [dev.lowtide.permission.PermissionStatus.Unavailable] and the request asks for
 * nothing.
 *
 * iOS: there is no answer-calls permission, so the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable] and no prompt is ever shown. CallKit
 * answers calls through the system UI instead.
 *
 * On Android the app must declare
 * `<uses-permission android:name="android.permission.ANSWER_PHONE_CALLS" />` itself; a missing
 * declaration makes `PermissionController.request` throw.
 */
public object AnswerPhoneCallsPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = answerPhoneCallsHandler()
}

/**
 * The platform implementation of [AnswerPhoneCallsPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature; the object itself stays a plain `commonMain` singleton.
 */
internal expect fun answerPhoneCallsHandler(): PermissionHandler
