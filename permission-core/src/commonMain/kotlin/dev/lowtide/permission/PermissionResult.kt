package dev.lowtide.permission

import androidx.compose.runtime.Immutable

/**
 * How one run of a [PermissionFlow] ended: where its permissions stand now, and what the user did last.
 *
 * A feature that needs the permission looks at [status]. One that goes on either way, such as a
 * ride that only shows less without notifications, looks at [end], because a user who is in
 * Settings now has not decided yet.
 */
@Immutable
public class PermissionResult(
    /** Where each permission of the flow stands at the end of the run. */
    public val statuses: Map<Permission, PermissionStatus>,
    /** What ended the run. */
    public val end: End,
) {

    /**
     * Where the permission stands. For a flow of several it is [PermissionStatus.Granted] only when
     * all are; otherwise it is that of the first one that is missing, or else of the first one of
     * which only a part is given.
     */
    public val status: PermissionStatus =
        statuses.values.firstOrNull { !it.isGranted && it !is PermissionStatus.Limited }
            ?: statuses.values.firstOrNull { !it.isGranted }
            ?: PermissionStatus.Granted

    /** What ended a run. */
    public enum class End {
        /** The system has its answer, a new one or the one it already had. [status] says which. */
        Answered,

        /** The user closed the app's popup. The system was not asked, or not again. */
        Dismissed,

        /** The user went to Settings from the app's popup. [PermissionFlow.resume] goes on when they are back. */
        OpenedSettings,
    }

    override fun equals(other: Any?): Boolean =
        other is PermissionResult && other.statuses == statuses && other.end == end

    override fun hashCode(): Int = 31 * statuses.hashCode() + end.hashCode()

    override fun toString(): String = "PermissionResult(statuses=$statuses, end=$end)"
}
