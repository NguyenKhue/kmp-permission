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
     * False when no prompt was shown, and also when the user dismissed it without choosing: the
     * platforms report both alike.
     */
    public val isAnswered: Boolean,
)
