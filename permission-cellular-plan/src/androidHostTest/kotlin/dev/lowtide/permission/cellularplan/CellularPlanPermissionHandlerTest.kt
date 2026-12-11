package dev.lowtide.permission.cellularplan

import android.app.Application
import dev.lowtide.permission.AndroidPermissionHandler
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CellularPlanPermissionHandlerTest {

    private lateinit var application: Application

    private val sample = CellularPlanStatusPermission(phoneNumber = "+15551234567")

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
    }

    private fun handlerOf(permission: CellularPlanStatusPermission): AndroidPermissionHandler =
        permission.handler as AndroidPermissionHandler

    @Test
    fun android_has_no_cellular_plan_status_permission() {
        assertEquals(emptyList(), handlerOf(sample).requestedPermissions(application, 35))
        assertFalse(handlerOf(sample).isAvailable(application))
        assertNull(handlerOf(sample).grantedStatus(application))
    }

    @Test
    fun a_blank_phone_number_is_a_programming_error() {
        assertFailsWith<IllegalArgumentException> {
            CellularPlanStatusPermission(phoneNumber = "   ")
        }
    }

    @Test
    fun equality_is_by_phone_number() {
        val same = CellularPlanStatusPermission(phoneNumber = "+15551234567")
        val other = CellularPlanStatusPermission(phoneNumber = "+15557654321")

        assertEquals(sample, same)
        assertEquals(sample.hashCode(), same.hashCode())
        assertNotEquals(sample, other)
    }
}
