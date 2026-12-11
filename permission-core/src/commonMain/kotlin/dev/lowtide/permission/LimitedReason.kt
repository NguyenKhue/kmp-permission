package dev.lowtide.permission

import androidx.compose.runtime.Immutable

/**
 * Why [PermissionStatus.Limited] is limited: which partial grant the user gave.
 *
 * The set may grow in a minor version, so a `when` over it should keep an `else` branch rather
 * than assume the list is closed.
 *
 * Annotated [Immutable] so every consumer's Compose compiler sees it as stable without a
 * stability-config file.
 */
@Immutable
public sealed interface LimitedReason {

    /** Location: coarse only (Android COARSE, iOS reduced accuracy). */
    @Immutable
    public data object ApproximateLocation : LimitedReason

    /** Location: foreground only; background was denied or not yet asked. */
    @Immutable
    public data object ForegroundLocationOnly : LimitedReason

    /** Photos: the user picked some, not all. */
    @Immutable
    public data object SelectedPhotos : LimitedReason

    /** Contacts: the user picked some, not all. */
    @Immutable
    public data object SelectedContacts : LimitedReason

    /** Calendar: write access without read access. */
    @Immutable
    public data object WriteOnlyCalendar : LimitedReason

    /**
     * Notifications: iOS provisional (delivered quietly, no prompt shown yet) or ephemeral
     * (App Clips) authorization.
     */
    @Immutable
    public data object ProvisionalNotifications : LimitedReason

    /** Health: some of the requested data types were granted, not all. */
    @Immutable
    public data object PartialHealthData : LimitedReason
}
