package dev.lowtide.permission

/**
 * What an iOS permission module tells [IosPermissionController] about its permission.
 *
 * Unlike Android, where every permission goes through one Activity dialog, each iOS framework
 * answers in its own way: a completion handler for camera and microphone, async notification
 * settings, a delegate for location. So the handler is behaviour rather than data: it reads its
 * framework and shows its own prompt, while the controller keeps the parts that are the same
 * everywhere — the Info.plist check, one prompt at a time, the main thread, and re-reading the
 * status after a prompt.
 *
 * [status] and [prompt] are called on the main thread, so a handler may use its framework without
 * worrying about which thread the caller came from.
 */
@PermissionModuleApi
public interface IosPermissionHandler : PermissionHandler {

    /**
     * The Info.plist keys the app must declare before [prompt] can show anything.
     *
     * iOS kills the process when a framework prompts without its purpose string, so the controller
     * checks these first and throws a message naming the missing key: that is a programming error
     * that should surface on the first debug run, not inside TCC's crash report.
     */
    public val usageDescriptionKeys: List<String>

    /**
     * The framework's current answer, as one of the seven [PermissionStatus] values.
     *
     * A value this version does not know (Apple added an enum case) is mapped by the handler to
     * the closest safe state and logged, never returned as a guess.
     */
    public suspend fun status(): PermissionStatus

    /**
     * Whether [prompt] can still show anything from [current].
     *
     * The default is [PermissionStatus.NotDetermined] because a request API is usually a silent
     * no-op once the user has answered. Notifications override it: a provisional grant has not
     * shown a prompt yet, so the full prompt can still upgrade it.
     */
    public fun canPrompt(current: PermissionStatus): Boolean =
        current == PermissionStatus.NotDetermined

    /**
     * Shows this framework's system prompt and returns once it has closed or can no longer show.
     *
     * The user's answer is not returned: the controller re-reads [status], because a framework's
     * `granted` bit folds several outcomes into one (notifications report "denied" for both a
     * refusal and an error).
     */
    public suspend fun prompt()
}
