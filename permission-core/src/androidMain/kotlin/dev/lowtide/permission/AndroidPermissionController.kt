package dev.lowtide.permission

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Looper
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The Android [PermissionController]: it infers one of the seven [PermissionStatus] values from the
 * public API set and runs dialogs through [PermissionRequester].
 *
 * Reading the status needs only the application context; only the rationale bit borrows the started
 * Activity from [ActivityTracker], and with no started Activity the rationale reads as `false`.
 *
 * The order in [status] is the design: `Unavailable` beats `Restricted` beats an unmet
 * [AndroidPermissionHandler.prerequisite] beats a grant; a permission with no runtime dialog on
 * this API level is `PermanentlyDenied` (Settings only); a lingering rationale means the dialog
 * can still show (`Denied`); and a permission that was asked before but no longer explains itself
 * is inferred as `PermanentlyDenied`. An ask that ended with no grant and no rationale is either a
 * dismissal, which stays [PermissionStatus.NotDetermined], or a system that showed nothing, which is
 * `PermanentlyDenied`: switched off in Settings, or refused before the app had this library. How
 * long the answer took tells them apart. Reading a grant forgets all of that.
 *
 * Optional permissions the app's manifest does not declare never reach the rationale check or the
 * dialog, so a module can list them without forcing every host to declare them.
 */
internal class AndroidPermissionController(
    context: Context,
    private val tracker: ActivityTracker,
    private val requester: PermissionRequester,
    private val flags: AskedFlags,
    private val sdkInt: Int = Build.VERSION.SDK_INT,
) : PermissionController {

    private val appContext: Context = context.applicationContext

    override suspend fun status(permission: Permission): PermissionStatus =
        statusNow(permission) ?: withContext(Dispatchers.Main.immediate) {
            checkNotNull(statusNow(permission)) { "on the main thread there is always a status" }
        }

    override fun statusNow(permission: Permission): PermissionStatus? {
        val handler = handlerOf(permission)

        if (!handler.isAvailable(appContext)) return PermissionStatus.Unavailable
        if (handler.isRestricted(appContext)) return PermissionStatus.Restricted
        // Background location cannot be asked before foreground location: while the prerequisite
        // is missing, its status is the honest answer for this permission too.
        unmetPrerequisite(handler)?.let { prerequisite -> return statusNow(prerequisite) }
        handler.grantedStatus(appContext)?.let { granted ->
            // A grant ends the story of refusals before it. Once it is over ("only this time", or
            // taken back from an unused app), the system shows its dialog as if never asked.
            flags.clear(handler.flagKey)
            return granted
        }

        val requested = requestedDeclared(handler)
        // No runtime dialog on this API level (notifications below 33): the prompt will never
        // show, so only the Settings app can change it.
        if (requested.isEmpty()) return PermissionStatus.PermanentlyDenied
        // Only the Activity tells a first refusal from the rest, and it is there on main only.
        if (!Looper.getMainLooper().isCurrentThread) return null
        if (explainedNow(requested).isNotEmpty()) return PermissionStatus.Denied
        if (flags.isSet(handler.flagKey)) return PermissionStatus.PermanentlyDenied
        return PermissionStatus.NotDetermined
    }

    override suspend fun request(permission: Permission): PermissionStatus = ask(permission).status

    override suspend fun ask(permission: Permission): PermissionAnswer {
        val handler = handlerOf(permission)
        // Only the permissions the app cannot do without have to be declared: an optional one it
        // never declared is simply not asked, rather than throwing.
        requireDeclared(handler.requiredPermissions(appContext, sdkInt))

        // The dialog belongs to the prerequisite; the caller then learns where this permission
        // stands (foreground granted, background still to ask).
        unmetPrerequisite(handler)?.let { prerequisite ->
            val answer = ask(prerequisite)
            return PermissionAnswer(status(permission), answer.isAnswered, answer.isShown)
        }

        val requested = requestedDeclared(handler)
        val before = status(permission)
        when (before) {
            // Asking is pointless: an existing grant, a missing capability, a policy block, or an
            // API level with no dialog. `PermanentlyDenied` is intentionally absent: the flag can
            // be stale after the user picks "ask every time" in Settings, so the dialog is tried and
            // the status heals itself.
            PermissionStatus.Granted,
            PermissionStatus.Unavailable,
            PermissionStatus.Restricted -> return PermissionAnswer(before, isAnswered = false)

            else -> Unit
        }
        if (requested.isEmpty()) return PermissionAnswer(before, isAnswered = false)

        val accessBefore = access(requested)
        val outcome = requester.request(requested.toTypedArray())
        val isUnrefused = before == PermissionStatus.NotDetermined || before is PermissionStatus.Limited
        val isShown = outcome == null || outcome.took >= if (isUnrefused) SILENT_AT_FIRST else SILENT_WITHIN
        val accessAfter = access(requested)
        // A null result is "no answer" — no Activity, a finished Activity, a cancelled dialog —
        // and must leave the flag alone, and so does a dialog that was only closed, or it would
        // later read as permanent.
        if (outcome != null && !flags.isSet(handler.flagKey)) {
            // A rationale that is gone is an answer too: switched off in Settings once, then refused here.
            if (accessAfter != accessBefore || accessAfter.explained.isNotEmpty() || !isShown) {
                flags.set(handler.flagKey)
            }
        }

        // Read back rather than building from the map: the grants a dialog reports are not the
        // whole story (notifications can be off, a location grant can be coarse only).
        return PermissionAnswer(status(permission), isAnswered = accessAfter != accessBefore, isShown = isShown)
    }

    override suspend fun mayAskAgain(permission: Permission): Boolean =
        canAsk(permission) || status(permission) == PermissionStatus.PermanentlyDenied && requestedDeclared(handlerOf(permission)).isNotEmpty()

    override fun openSettings(permission: Permission) {
        val own = handlerOf(permission).settingsIntent(appContext) ?: return openAppSettings()
        try {
            appContext.startActivity(own.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
            openAppSettings()
        }
    }

    override fun openAppSettings() {
        val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData(Uri.fromParts("package", appContext.packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            appContext.startActivity(details)
        } catch (_: ActivityNotFoundException) {
            // A device without the app-details screen (some OEM builds, some TV images) still has
            // the top-level Settings, which is where the user would have to navigate anyway.
            appContext.startActivity(
                Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    /**
     * The permission's Android handler, or a clear error when it was built for another platform or
     * is a custom permission that forgot one.
     */
    private fun handlerOf(permission: Permission): AndroidPermissionHandler =
        permission.handler as? AndroidPermissionHandler ?: throw IllegalStateException(
            "${permission::class.simpleName} is not usable on Android: its handler is not an " +
                "AndroidPermissionHandler. Use a permission object from a permission-* module.",
        )

    /**
     * What the dialog asks for: the handler's permissions minus the optional ones the app does not
     * declare.
     *
     * A required permission stays even when undeclared, so `status()` of a misconfigured app keeps
     * reading as it did before the filter, and `request()` reports the missing declaration instead
     * of silently asking for less. An empty result keeps its old meaning: this API level has no
     * dialog for the permission.
     */
    private fun requestedDeclared(handler: AndroidPermissionHandler): List<String> {
        val declared = declaredPermissions(appContext)
        val required = handler.requiredPermissions(appContext, sdkInt).toSet()
        return handler.requestedPermissions(appContext, sdkInt)
            .filter { it in declared || it in required }
    }

    /**
     * The [AndroidPermissionHandler.prerequisite] while it blocks the permission, null when there
     * is none or it is already `Granted`/`Limited`.
     */
    private fun unmetPrerequisite(handler: AndroidPermissionHandler): Permission? {
        val prerequisite = handler.prerequisite ?: return null
        return when (statusNow(prerequisite)) {
            PermissionStatus.Granted, is PermissionStatus.Limited -> null
            else -> prerequisite
        }
    }

    /**
     * What every answer in a dialog changes: a grant is added, the first refusal turns a rationale
     * on, the final one turns it off. The status is coarser: refusing the upgrade to precise
     * location leaves it `Limited`.
     */
    private data class Access(val granted: Set<String>, val explained: Set<String>)

    private suspend fun access(permissions: List<String>) = Access(
        granted = permissions.filterTo(mutableSetOf()) {
            ContextCompat.checkSelfPermission(appContext, it) == PackageManager.PERMISSION_GRANTED
        },
        explained = withContext(Dispatchers.Main.immediate) { explainedNow(permissions) },
    )

    /**
     * Those of [permissions] with a rationale, as the public API reports it; no started Activity
     * reads as no rationale.
     *
     * Call it on main, because [ActivityTracker] is main-thread only.
     */
    private fun explainedNow(permissions: List<String>): Set<String> {
        val activity = tracker.top() ?: return emptySet()
        return permissions.filterTo(mutableSetOf()) {
            ActivityCompat.shouldShowRequestPermissionRationale(activity, it)
        }
    }

    /**
     * Fails when the app's manifest does not declare one of [permissions].
     *
     * The dialog would silently answer "denied" for an undeclared permission, which reads to the
     * app as a user refusal; a missing `<uses-permission>` is the host's bug, so it throws and
     * names the permission. Only required permissions are checked: an optional one the app skipped
     * is filtered out of the dialog instead.
     */
    private fun requireDeclared(permissions: List<String>) {
        if (permissions.isEmpty()) return

        val declared = declaredPermissions(appContext)
        val missing = permissions.firstOrNull { it !in declared } ?: return
        throw IllegalStateException(
            "$missing is not declared in AndroidManifest.xml. Add " +
                "<uses-permission android:name=\"$missing\" /> to the app's manifest: the " +
                "system answers a dialog for an undeclared permission with a denial, so the app " +
                "has to declare it.",
        )
    }

    internal companion object {
        /**
         * A refusal without a dialog comes back within this time: 0.15 s on a phone of 2020, more on a
         * busy one. It is generous, because the wrong way round a tap would have no effect at all.
         */
        val SILENT_WITHIN: Duration = 1.5.seconds

        /**
         * The same where nothing speaks for a refusal yet. Somebody who closes the first dialog of all, or
         * the one for the rest of what they gave, at once must not be told that only Settings can help.
         */
        val SILENT_AT_FIRST: Duration = 0.7.seconds
    }
}
