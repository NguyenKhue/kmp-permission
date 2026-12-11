package dev.lowtide.permission.contacts

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus

internal actual fun contactsHandler(): PermissionHandler = AndroidContactsPermissionHandler

internal actual fun getAccountsHandler(): PermissionHandler = AndroidGetAccountsPermissionHandler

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

/**
 * Accounts on Android: `GET_ACCOUNTS`, with no hardware check.
 *
 * The permission describes account records rather than a radio, so a tablet without telephony still
 * lists it. An app whose authenticator owns an account reads that account without the permission on
 * Android 6.0 and later; every other account needs the grant this handler checks.
 */
private object AndroidGetAccountsPermissionHandler : AndroidPermissionHandler {

    /** The stable key of this permission's "already asked" flag. */
    override val flagKey: String = "get_accounts"

    override fun requestedPermissions(context: Context, sdkInt: Int): List<String> =
        listOf(Manifest.permission.GET_ACCOUNTS)

    override fun grantedStatus(context: Context): PermissionStatus? =
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.GET_ACCOUNTS) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            PermissionStatus.Granted
        } else {
            null
        }
}
