package dev.lowtide.permission.contacts

import android.Manifest
import android.app.Application
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionStatus
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ContactsPermissionHandlerTest {

    private lateinit var application: Application
    private lateinit var handler: AndroidPermissionHandler

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        handler = ContactsPermission.handler as AndroidPermissionHandler
    }

    @Test
    fun required_is_read_only() {
        assertEquals(
            listOf(Manifest.permission.READ_CONTACTS),
            handler.requiredPermissions(application, 35),
        )
    }

    @Test
    fun read_granted_is_granted() {
        shadowOf(application).grantPermissions(Manifest.permission.READ_CONTACTS)

        assertEquals(PermissionStatus.Granted, handler.grantedStatus(application))
    }

    @Test
    fun get_accounts_requests_get_accounts() {
        assertEquals(
            listOf(Manifest.permission.GET_ACCOUNTS),
            handlerOf(GetAccountsPermission).requestedPermissions(application, 35),
        )
    }

    @Test
    fun every_flag_key_is_distinct() {
        val flagKeys = listOf(ContactsPermission, GetAccountsPermission)
            .map { handlerOf(it).flagKey }

        assertEquals(flagKeys.size, flagKeys.toSet().size)
    }

    private fun handlerOf(permission: Permission): AndroidPermissionHandler =
        permission.handler as AndroidPermissionHandler
}
