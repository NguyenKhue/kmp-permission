package dev.lowtide.permission.sample

import android.app.Application
import android.os.Build
import dev.lowtide.permission.AndroidPermissionHandler
import dev.lowtide.permission.PermissionModuleApi
import dev.lowtide.permission.PermissionsAndroid
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Every permission of the library on every Android version from the library's minSdk on: a status
 * is there, before and after a grant, and Settings opens. What a status should be is up to the
 * tests of each module; this one finds a call that a version does not have.
 */
@OptIn(PermissionModuleApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(minSdk = 24)
class EveryAndroidVersionTest {

    // One test, because the library is installed once in a process.
    @Test
    fun every_permission_can_be_read_and_changed_in_settings() {
        val application: Application = RuntimeEnvironment.getApplication()
        val controller = PermissionsAndroid.install(application)
        val sdk = Build.VERSION.SDK_INT
        val handlers = samplePermissions.associateWith { it.handler as AndroidPermissionHandler }
        val asked = handlers.values.flatMap { it.requestedPermissions(application, sdk) }.distinct()
        val packageInfo = shadowOf(application.packageManager)
            .getInternalMutablePackageInfo(application.packageName)
        packageInfo.requestedPermissions = asked.toTypedArray()

        samplePermissions.forEach {
            assertNotNull(controller.statusNow(it), "API $sdk: ${it::class.simpleName} has no status")
        }

        shadowOf(application).grantPermissions(*asked.toTypedArray())
        handlers.forEach { (permission, handler) ->
            val status = assertNotNull(controller.statusNow(permission))
            // Without the hardware (telephony, GPS) there is nothing to grant.
            if (handler.requestedPermissions(application, sdk).isNotEmpty() && handler.isAvailable(application)) {
                assertTrue(status.isGranted, "API $sdk: ${permission::class.simpleName} is $status after a grant")
            }

            controller.openSettings(permission)
            val page = assertNotNull(shadowOf(application).nextStartedActivity, "API $sdk: no Settings page")
            assertTrue(page.action.orEmpty().startsWith("android.settings."), "API $sdk: ${page.action}")
        }
    }
}
