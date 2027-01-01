package dev.lowtide.permission

import androidx.compose.runtime.Immutable

/**
 * What came of [PermissionController.ask]: where the permission stands now, and whether the user
 * had a say in it.
 *
 * The status alone cannot tell a refusal from a system that showed nothing. An app needs the
 * difference: a user who has just said no is left alone, while a button that did nothing needs an
 * explanation and a way to Settings.
 */
@Immutable
public data class PermissionAnswer(
    /** The status after the request, the same one [PermissionController.request] returns. */
    public val status: PermissionStatus,
    /**
     * True when the user answered the system prompt.
     *
     * False when no prompt was shown, and also when the user dismissed it without choosing;
     * [isShown] tells the two apart.
     */
    public val isAnswered: Boolean,
) {

    /**
     * False when the system showed nothing and refused by itself: the permission is refused for good, or
     * was switched off in Settings. Only Settings can change it then.
     *
     * True for a prompt that came up, also when the user only closed it, and where it is not known.
     * Android does not say which of the two it was; there it is told by how long the answer took.
     */
    public var isShown: Boolean = isAnswered
        private set

    /** An answer that also says whether the system showed its prompt at all. */
    public constructor(status: PermissionStatus, isAnswered: Boolean, isShown: Boolean) : this(status, isAnswered) {
        this.isShown = isShown || isAnswered
    }

    // isShown is no constructor property, for it came after the first release.
    override fun equals(other: Any?): Boolean =
        other is PermissionAnswer && other.status == status && other.isAnswered == isAnswered && other.isShown == isShown

    override fun hashCode(): Int = 31 * (31 * status.hashCode() + isAnswered.hashCode()) + isShown.hashCode()

    override fun toString(): String = "PermissionAnswer(status=$status, isAnswered=$isAnswered, isShown=$isShown)"
}
