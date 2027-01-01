package dev.lowtide.permission

import androidx.compose.runtime.Immutable

/**
 * Where a [Permission] stands, in terms both platforms can express.
 *
 * One state per UI role, so a single exhaustive `when` works for every permission. When a
 * platform reports something more specific, it is folded into the closest state here; the
 * per-permission detail a future version may expose (location precision, scope) belongs in a
 * separate API rather than in this type. A status value the OS adds later (an enum case this
 * version does not know) is mapped to the closest safe state and logged; it never crashes.
 *
 * Annotated [Immutable] so every consumer's Compose compiler sees it as stable without a
 * stability-config file: the annotation lives in this published class.
 */
@Immutable
public sealed interface PermissionStatus {

    /**
     * True only for [Granted]. [Limited] is deliberately false: the app has partial access, not
     * the access it asked for, and the UI shows an upgrade path instead of content.
     */
    public val isGranted: Boolean get() = this is Granted

    /**
     * Never asked: the system prompt will still show.
     *
     * Android: not granted, `shouldShowRequestPermissionRationale` is `false`, and no request has
     * been made since it was last granted (a persisted flag), which is how an "Only this time" grant
     * reads when it is over. Also the result of dismissing the prompt the first time,
     * and of a first ask that was refused without showing a dialog because a policy blocks it: the
     * public API cannot tell those two apart on the first ask. A second ask in a row without an
     * answer reads [PermanentlyDenied] instead; asking then still tries the prompt, so a user who
     * only dismissed it twice loses nothing.
     *
     * iOS: `notDetermined`, or an "Allow Once" grant that has expired.
     */
    @Immutable
    public data object NotDetermined : PermissionStatus

    /**
     * The app can access it.
     *
     * Android: `checkSelfPermission` granted, or the OS does not gate this permission at all
     * (for example `ACCESS_LOCAL_NETWORK` below target 37); notifications below API 33 read
     * `areNotificationsEnabled()`.
     *
     * iOS: `authorized`, `fullAccess`, `authorizedAlways`, and the equivalents.
     */
    @Immutable
    public data object Granted : PermissionStatus

    /**
     * Partial access, with a way to upgrade.
     *
     * Android: COARSE location only; `READ_MEDIA_VISUAL_USER_SELECTED` only; foreground location
     * without background location; only some of the requested Health Connect data types.
     *
     * iOS: `limited`, `writeOnly`, `provisional`/`ephemeral`, `reducedAccuracy`, When-In-Use
     * when Always was asked for, or only some Health types authorized for writing.
     *
     * [reason] says which partial grant it is; the UI offers "manage selection" or "upgrade".
     */
    @Immutable
    public data class Limited(public val reason: LimitedReason) : PermissionStatus

    /**
     * Refused, but asking again can still show the system prompt.
     *
     * Android: rationale `true` (`USER_SET`).
     *
     * iOS: App Tracking Transparency in the EU after a year.
     */
    @Immutable
    public data object Denied : PermissionStatus

    /**
     * Refused for good: only the system Settings app can change it.
     *
     * Android: inferred by the adapter from a persisted "requested once" flag plus the rationale
     * before and after the request, because the public API has no direct answer. Two asks in a row
     * without an answer count too: that is all an app sees whose user refused for good before the
     * app had this library. It can therefore
     * be wrong after a backup restore or after the user changes the permission in Settings.
     *
     * iOS: `denied`.
     */
    @Immutable
    public data object PermanentlyDenied : PermissionStatus

    /**
     * Blocked by a parent or an MDM profile; Settings does not help.
     *
     * Android: reported when the platform exposes a public policy signal for the permission — the
     * camera disabled by device policy, location sharing disallowed, or the microphone muted by a
     * user restriction. A per-permission policy block the public API cannot read is instead
     * inferred as [PermanentlyDenied], or as [NotDetermined] on the first ask.
     *
     * iOS: `restricted`.
     *
     * Explain the situation without a Settings button: the user cannot grant it there.
     */
    @Immutable
    public data object Restricted : PermissionStatus

    /**
     * The device or OS lacks the capability, or its state cannot be read.
     *
     * Android: the hardware is absent, or the permission does not exist at the current `SDK_INT`
     * and there is no replacement to map to. A permission merely renamed across API levels
     * (Bluetooth below 31, gated by location) is mapped to its replacement, not to this state.
     *
     * iOS: no API for the status (Local Network, Nearby Interaction), or an unsupported device.
     *
     * The UI hides the feature.
     */
    @Immutable
    public data object Unavailable : PermissionStatus
}
