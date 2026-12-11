package dev.lowtide.permission.biometrics

import android.Manifest
import android.app.Application
import android.hardware.biometrics.BiometricManager
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowBiometricManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BiometricsPermissionHandlerTest {

    private lateinit var application: Application
    private lateinit var handler: AndroidPermissionHandler

    @BeforeTest
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        handler = BiometricsPermission.handler as AndroidPermissionHandler
    }

    @Test
    fun android_asks_for_no_runtime_permission() {
        // USE_BIOMETRIC is a normal permission: the manifest declaration grants it at install.
        assertEquals(emptyList(), handler.requestedPermissions(application, 35))
    }

    @Test
    fun a_device_that_can_authenticate_is_granted() {
        assertTrue(handler.isAvailable(application))
        assertEquals(PermissionStatus.Granted, handler.grantedStatus(application))
    }

    @Test
    fun a_device_that_cannot_authenticate_is_unavailable() {
        val manager = requireNotNull(application.getSystemService(BiometricManager::class.java))
        Shadow.extract<ShadowBiometricManager>(manager).setCanAuthenticate(false)

        assertFalse(handler.isAvailable(application))
        assertNull(handler.grantedStatus(application))
    }

    @Test
    fun the_manifest_must_declare_use_biometric() {
        assertEquals(listOf(Manifest.permission.USE_BIOMETRIC), handler.requiredPermissions(application, 35))
    }

    @Suppress("DEPRECATION")
    @Test
    fun before_api_28_the_declaration_is_use_fingerprint() {
        assertEquals(Manifest.permission.USE_FINGERPRINT, biometricDeclaration(27))
    }
}
