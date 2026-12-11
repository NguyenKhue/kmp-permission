package dev.lowtide.permission.calendar

import android.Manifest
import android.app.Application
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.LimitedReason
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
class CalendarPermissionHandlerTest {

    private lateinit var application: Application
    private lateinit var handler: AndroidPermissionHandler

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        handler = CalendarPermission.handler as AndroidPermissionHandler
    }

    @Test
    fun write_only_is_limited() {
        shadowOf(application).grantPermissions(Manifest.permission.WRITE_CALENDAR)

        assertEquals(
            PermissionStatus.Limited(LimitedReason.WriteOnlyCalendar),
            handler.grantedStatus(application),
        )
    }

    @Test
    fun read_granted_is_granted() {
        shadowOf(application).grantPermissions(Manifest.permission.READ_CALENDAR)

        assertEquals(PermissionStatus.Granted, handler.grantedStatus(application))
    }
}
