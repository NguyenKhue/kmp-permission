package dev.lowtide.permission.contacts

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun contactsHandler(): PermissionHandler = AndroidContactsPermissionHandler

/**
 * Contacts on Android: read and write, with only read required.
 *
 * `WRITE_CONTACTS` is asked only when the manifest declares it, because an app that lists contacts
 * does not need write access and Play reviews the declaration. The grant is read's alone: Android
 * has no partial-contacts state, so write without read reads no access and the controller asks for
 * both again.
 */
private object AndroidContactsPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "contacts"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        listOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS)

    override fun requiredPermissions(context: Context, sdkInt: Int): List<String> =
        listOf(Manifest.permission.READ_CONTACTS)

    override fun grantedStatus(context: Context): PermissionStatus? =
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            PermissionStatus.Granted
        } else {
            null
        }
}
