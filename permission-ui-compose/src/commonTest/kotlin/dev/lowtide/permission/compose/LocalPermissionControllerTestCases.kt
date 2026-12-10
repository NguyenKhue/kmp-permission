package dev.lowtide.permission.compose

import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertNull

/** Runs on both platforms: concrete subclasses live in androidHostTest and iosTest. */
abstract class LocalPermissionControllerTestCases {

    @Test
    fun no_controller_until_the_host_provides_one() = runComposeUiTest {
        var seen: Any? = Unit
        setContent { seen = LocalPermissionController.current }

        waitForIdle()
        assertNull(seen)
    }
}
