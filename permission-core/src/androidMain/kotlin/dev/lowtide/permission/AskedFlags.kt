package dev.lowtide.permission

import android.content.Context
import androidx.core.content.edit

/**
 * The persisted "this permission has been asked since it was last granted" flag, one boolean per
 * [AndroidPermissionHandler.flagKey].
 *
 * Android's public API cannot say "the user refused for good": `shouldShowRequestPermissionRationale`
 * only turns false either before the first ask or after a permanent refusal. Remembering that an ask
 * happened is what tells the two apart, so the flag is written when a dialog was answered, or when
 * the system refused without one, and dropped with a grant: the system forgets its refusals then, too.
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
        preferences.edit { putBoolean(key, true) }
    }

    /** Forgets every ask of [key]. Called on each read of a grant, so it writes only when needed. */
    fun clear(key: String) {
        if (key !in preferences && key + UNANSWERED !in preferences) return
        preferences.edit { remove(key).remove(key + UNANSWERED) }
    }

    private companion object {
        const val PREFERENCES_NAME: String = "dev.lowtide.permission"

        /** Written by 0.1.2 and older, which counted dialogs without an answer. */
        const val UNANSWERED: String = "#unanswered"
    }
}
