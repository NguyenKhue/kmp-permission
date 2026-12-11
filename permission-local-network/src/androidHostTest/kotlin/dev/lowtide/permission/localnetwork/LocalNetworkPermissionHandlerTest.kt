package dev.lowtide.permission.localnetwork

import android.Manifest
import android.app.Application
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LocalNetworkPermissionHandlerTest {

    private lateinit var application: Application
    private lateinit var handler: AndroidPermissionHandler

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        handler = LocalNetworkPermission.handler as AndroidPermissionHandler
    }

    @Test
    fun an_old_os_does_not_gate_the_local_network() {
        assertEquals(emptyList(), localNetworkRequestedPermissions(sdkInt = 36, targetSdk = 37))
    }

    @Test
    fun an_old_target_is_not_gated_on_a_new_os() {
        assertEquals(emptyList(), localNetworkRequestedPermissions(sdkInt = 37, targetSdk = 36))
    }

    @Test
    fun the_new_permission_is_asked_only_on_api_37_with_target_37() {
        assertEquals(
            listOf(Manifest.permission.ACCESS_LOCAL_NETWORK),
            localNetworkRequestedPermissions(sdkInt = 37, targetSdk = 37),
        )
        assertEquals(
            listOf(Manifest.permission.ACCESS_LOCAL_NETWORK),
            localNetworkRequestedPermissions(sdkInt = 38, targetSdk = 37),
        )
    }

    @Test
    fun below_api_37_android_is_granted_with_an_empty_request() {
        assertEquals(emptyList(), handler.requestedPermissions(application, 36))
        assertEquals(PermissionStatus.Granted, handler.grantedStatus(application))
    }
}
