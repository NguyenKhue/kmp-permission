package dev.lowtide.permission

import android.app.Application
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PermissionsAndroidTest {

    @BeforeTest
    fun setUp() {
        // The object is a process-wide singleton; each test installs from scratch.
        PermissionsAndroid.resetForTest()
    }

    @Test
    fun install_returns_one_controller() {
        val application: Application = RuntimeEnvironment.getApplication()

        // Reading the controller before installing is a programming error, not a null.
        assertFailsWith<IllegalStateException> { PermissionsAndroid.controller }

        val first = PermissionsAndroid.install(application)
        val second = PermissionsAndroid.install(application)

        assertSame(first, second)
        assertSame(first, PermissionsAndroid.controller)
    }

    @Test
    fun install_twice_keeps_one_requester() {
        val application: Application = RuntimeEnvironment.getApplication()

        assertFailsWith<IllegalStateException> { PermissionsAndroid.requester }

        PermissionsAndroid.install(application)
        val requester = PermissionsAndroid.requester
        PermissionsAndroid.install(application)

        assertSame(requester, PermissionsAndroid.requester)
    }
}
