package dev.lowtide.permission.camera

import android.Manifest
import android.app.Application
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.pm.PackageManager
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CameraPermissionHandlerTest {

    private lateinit var application: Application
    private lateinit var handler: AndroidPermissionHandler

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        handler = CameraPermission.handler as AndroidPermissionHandler
    }

    @Test
    fun requests_camera() {
        assertEquals(listOf(Manifest.permission.CAMERA), handler.requestedPermissions(application, 35))
    }

    @Test
    fun granted_is_granted() {
        shadowOf(application).grantPermissions(Manifest.permission.CAMERA)

        assertEquals(PermissionStatus.Granted, handler.grantedStatus(application))
    }

    @Test
    fun no_camera_feature_is_unavailable() {
        shadowOf(application.packageManager).setSystemFeature(PackageManager.FEATURE_CAMERA_ANY, false)

        assertFalse(handler.isAvailable(application))
    }

    @Test
    fun camera_disabled_by_policy_is_restricted() {
        val policy = application.getSystemService(DevicePolicyManager::class.java)
        // getCameraDisabled(null) reports any admin, so the signal has to come from an active one.
        val admin = ComponentName(application, "dev.lowtide.permission.camera.PolicyAdmin")
        shadowOf(policy).setActiveAdmin(admin)
        policy.setCameraDisabled(admin, true)

        assertTrue(handler.isRestricted(application))
    }
}
