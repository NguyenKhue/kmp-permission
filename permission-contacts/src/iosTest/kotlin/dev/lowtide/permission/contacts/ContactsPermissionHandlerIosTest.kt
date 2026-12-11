package dev.lowtide.permission.contacts

import dev.lowtide.permission.LimitedReason
import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import platform.Contacts.CNAuthorizationStatusAuthorized
import platform.Contacts.CNAuthorizationStatusDenied
import platform.Contacts.CNAuthorizationStatusLimited
import platform.Contacts.CNAuthorizationStatusNotDetermined
import platform.Contacts.CNAuthorizationStatusRestricted

/** The Contacts mapping and the prompt rule of the contacts handler, without a contact store. */
class ContactsPermissionHandlerIosTest {

    @Test
    fun not_determined_reads_not_determined() = assertEquals(
        PermissionStatus.NotDetermined,
        contactsStatusOf(CNAuthorizationStatusNotDetermined),
    )

    @Test
    fun restricted_reads_restricted() = assertEquals(
        PermissionStatus.Restricted,
        contactsStatusOf(CNAuthorizationStatusRestricted),
    )

    @Test
    fun denied_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        contactsStatusOf(CNAuthorizationStatusDenied),
    )

    @Test
    fun authorized_reads_granted() = assertEquals(
        PermissionStatus.Granted,
        contactsStatusOf(CNAuthorizationStatusAuthorized),
    )

    @Test
    fun limited_reads_selected_contacts() = assertEquals(
        PermissionStatus.Limited(LimitedReason.SelectedContacts),
        contactsStatusOf(CNAuthorizationStatusLimited),
    )

    @Test
    fun unknown_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        contactsStatusOf(99L),
    )

    @Test
    fun can_prompt_only_when_not_determined() {
        val handler = ContactsIosHandler()

        assertTrue(handler.canPrompt(PermissionStatus.NotDetermined))
        assertFalse(handler.canPrompt(PermissionStatus.Granted))
        assertFalse(handler.canPrompt(PermissionStatus.Limited(LimitedReason.SelectedContacts)))
        assertFalse(handler.canPrompt(PermissionStatus.PermanentlyDenied))
    }
}
