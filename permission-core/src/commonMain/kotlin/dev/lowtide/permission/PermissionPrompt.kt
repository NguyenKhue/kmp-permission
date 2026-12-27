package dev.lowtide.permission

import androidx.compose.runtime.Immutable

/**
 * What the app has to tell the user itself, before or after the system prompt.
 *
 * It says what to explain, not how it looks: each app shows it in its own dialog, sheet or banner,
 * in its own words. [action] is what the main button of that popup does, so its label can follow.
 */
@Immutable
public class PermissionPrompt(
    /** What there is to say. */
    public val kind: Kind,
    /** What it is about. For a flow of several permissions, only those that [kind] applies to. */
    public val permissions: List<Permission>,
    /**
     * The other permissions of the flow that it still has to see to after this popup, which need not
     * mention them. An app that saves an open popup itself saves them too, or their turn is lost.
     */
    public val waiting: List<Permission>,
) {

    /** A popup with nothing [waiting] after it. */
    public constructor(kind: Kind, permissions: List<Permission>) : this(kind, permissions, emptyList())

    /** What the main button of the popup does. */
    public val action: Action get() = kind.action

    /** What there is to say. Where several apply, a flow shows the first of them in this order. */
    public enum class Kind(public val action: Action) {

        /**
         * The user refused once, or closed the system prompt without choosing. Says why the app needs
         * the permission before the system asks again, because the next refusal is usually the last.
         * With `explainFirst` it also comes before the first system prompt.
         */
        Rationale(Action.Ask),

        /**
         * The user has just given a part, such as the approximate location, and the system can ask
         * for the rest. Where it cannot, as for photos on iOS, there is no popup now.
         */
        Upgrade(Action.Ask),

        /** Refused, and the system no longer asks: only its Settings can change it. */
        Settings(Action.OpenSettings),

        /** Only a part is given, and the system no longer asks for the rest. */
        UpgradeInSettings(Action.OpenSettings),

        /** Blocked by a parent or an administrator. Settings does not help, so there is only a way out. */
        Restricted(Action.None),
    }

    /** What [PermissionFlow.confirm] does. */
    public enum class Action {
        /** Shows the system prompt. */
        Ask,

        /** Opens the system Settings. */
        OpenSettings,

        /** Nothing but closing the popup, which then needs no main button. */
        None,
    }

    override fun equals(other: Any?): Boolean =
        other is PermissionPrompt && other.kind == kind && other.permissions == permissions && other.waiting == waiting

    override fun hashCode(): Int = 31 * (31 * kind.hashCode() + permissions.hashCode()) + waiting.hashCode()

    override fun toString(): String = "PermissionPrompt(kind=$kind, permissions=$permissions, waiting=$waiting)"
}
