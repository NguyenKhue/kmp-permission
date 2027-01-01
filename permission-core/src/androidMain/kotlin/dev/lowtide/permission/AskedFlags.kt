package dev.lowtide.permission

import android.content.Context

/**
 * The persisted "this permission has been asked since it was last granted" flag, one boolean per
 * [AndroidPermissionHandler.flagKey].
 *
 * Android's public API cannot say "the user refused for good": `shouldShowRequestPermissionRationale`
 * only turns false either before the first ask or after a permanent refusal. Remembering that an ask
 * happened is what tells the two apart, so the flag is written only when a dialog produced a result,
 * and dropped with a grant: the system forgets its refusals then, too.
 *
 * The store is its own `SharedPreferences` file rather than DataStore because a single boolean is
 * read synchronously while composing a status. It is deliberately not backed up separately: clearing
 * the app data or reinstalling drops the flag together with the system's own permission state, which
 * keeps the two consistent.
 */
internal class AskedFlags(context: Context) {

    private val preferences =
        context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    /** Whether [key] has been asked; a flag that was never written reads as false. */
    fun isSet(key: String): Boolean = preferences.getBoolean(key, false)

    /**
     * Records that [key] has been asked.
     *
     * The in-memory value changes before this returns (`apply` writes to disk in the background),
     * so the status read right after a request already sees the flag.
     */
    fun set(key: String) {
        preferences.edit().putBoolean(key, true).remove(key + UNANSWERED).apply()
    }

    /**
     * Records an ask of [key] that ended without an answer, and counts as [set] the second time.
     *
     * Once can be a dismissed dialog. Twice in a row is what a permission looks like that was
     * refused for good before this store existed, for example by users of an app that adopts the
     * library in an update: no dialog, no rationale and no flag, for ever.
     */
    fun setUnanswered(key: String) {
        if (preferences.getBoolean(key + UNANSWERED, false)) {
            set(key)
        } else {
            preferences.edit().putBoolean(key + UNANSWERED, true).apply()
        }
    }

    /** Forgets every ask of [key]. Called on each read of a grant, so it writes only when needed. */
    fun clear(key: String) {
        if (key !in preferences && key + UNANSWERED !in preferences) return
        preferences.edit().remove(key).remove(key + UNANSWERED).apply()
    }

    private companion object {
        const val PREFERENCES_NAME: String = "dev.lowtide.permission"

        /** Not a character of a flag key, so it cannot collide with one. */
        const val UNANSWERED: String = "#unanswered"
    }
}
