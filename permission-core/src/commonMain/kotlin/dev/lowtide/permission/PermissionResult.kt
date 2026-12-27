package dev.lowtide.permission

import androidx.compose.runtime.Immutable

/**
 * How one run of a [PermissionFlow] ended: where the permission stands now, and what the user did last.
 *
 * A feature that needs the permission looks at [status]. One that goes on either way, such as a
 * ride that only shows less without notifications, looks at [end], because a user who is in
 * Settings now has not decided yet.
 */
@Immutable
public class PermissionResult(
    /** Where the permission stands at the end of the run. */
    public val status: PermissionStatus,
    /** What ended the run. */
    public val end: End,
) {

    /** What ended a run. */
    public enum class End {
        /** The system has its answer, a new one or the one it already had. [status] says which. */
        Answered,

        /** The user closed the app's popup. The system was not asked, or not again. */
        Dismissed,

        /** The user went to Settings from the app's popup. Read the status again when they are back. */
        OpenedSettings,
    }

    override fun equals(other: Any?): Boolean =
        other is PermissionResult && other.status == status && other.end == end

    override fun hashCode(): Int = 31 * status.hashCode() + end.hashCode()

    override fun toString(): String = "PermissionResult(status=$status, end=$end)"
}
