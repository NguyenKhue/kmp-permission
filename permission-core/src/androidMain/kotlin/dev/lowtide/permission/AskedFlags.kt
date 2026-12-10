package dev.lowtide.permission

import android.content.Context

/**
 * The persisted "this permission has been asked at least once" flag, one boolean per
 * [AndroidPermissionHandler.flagKey].
 *
 * Android's public API cannot say "the user refused for good": `shouldShowRequestPermissionRationale`
 * only turns false either before the first ask or after a permanent refusal. Remembering that an ask
 * happened is what tells the two apart, so the flag is written only when a dialog produced a result.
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
        preferences.edit().putBoolean(key, true).apply()
    }

    private companion object {
        const val PREFERENCES_NAME: String = "dev.lowtide.permission"
    }
}
