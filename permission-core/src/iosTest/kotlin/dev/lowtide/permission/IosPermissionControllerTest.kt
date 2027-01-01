package dev.lowtide.permission

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext

/**
 * The controller rules of [IosPermissionController], driven through a fake [IosPermissionHandler]
 * and a fake [InfoPlist] so the test never touches a framework or an app bundle.
 *
 * The controller is built with the test dispatcher: the iOS test runner already runs on the main
 * thread, and `Dispatchers.Main` there would wait for a run loop that never spins.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class IosPermissionControllerTest {

    private val clock = TestTimeSource()

    @Test
    fun status_reads_the_handler() = runTest {
        val handler = FakeHandler(current = PermissionStatus.Granted)

        assertEquals(
            PermissionStatus.Granted,
            iosController().status(FakePermission(handler)),
        )
        assertEquals(1, handler.statusReads)
    }

    @Test
    fun request_prompts_and_rereads() = runTest {
        val handler = FakeHandler().apply {
            onPrompt = { it.current = PermissionStatus.Granted }
        }

        assertEquals(
            PermissionStatus.Granted,
            iosController().request(FakePermission(handler)),
        )
        assertEquals(1, handler.prompts)
    }

    @Test
    fun request_skips_prompt_when_it_cannot_show() = runTest {
        val handler = FakeHandler(current = PermissionStatus.PermanentlyDenied)

        assertEquals(
            PermissionStatus.PermanentlyDenied,
            iosController().request(FakePermission(handler)),
        )
        assertEquals(0, handler.prompts)
    }

    @Test
    fun missing_key_throws_before_the_handler() = runTest {
        val handler = FakeHandler(usageDescriptionKeys = listOf("NSCameraUsageDescription"))

        // The plist is empty, so the purpose string is missing. iOS would kill the process at
        // the prompt; the controller has to fail first, and name the key.
        val error = assertFailsWith<IllegalStateException> {
            iosController().request(FakePermission(handler))
        }

        assertTrue(
            "NSCameraUsageDescription" in error.message.orEmpty(),
            "the message must name the missing key, was: ${error.message}",
        )
        assertEquals(0, handler.prompts)
        assertEquals(0, handler.statusReads, "the handler must not be touched before the check")
    }

    @Test
    fun declared_key_allows_the_prompt() = runTest {
        val handler = FakeHandler(usageDescriptionKeys = listOf("NSCameraUsageDescription")).apply {
            onPrompt = { it.current = PermissionStatus.Granted }
        }

        assertEquals(
            PermissionStatus.Granted,
            iosController(declared = setOf("NSCameraUsageDescription"))
                .request(FakePermission(handler)),
        )
        assertEquals(1, handler.prompts)
    }

    @Test
    fun requests_run_one_at_a_time() = runTest {
        val gate = CompletableDeferred<Unit>()
        val first = FakeHandler().apply {
            this.gate = gate
            onPrompt = { it.current = PermissionStatus.Granted }
        }
        // A fresh fake, still NotDetermined, so its own request has a prompt to show once the
        // first one lets go of the mutex.
        val second = FakeHandler().apply {
            onPrompt = { it.current = PermissionStatus.Granted }
        }
        val controller = iosController()

        var firstResult: PermissionStatus? = null
        var secondResult: PermissionStatus? = null

        launch { firstResult = controller.request(FakePermission(first)) }
        runCurrent()
        assertEquals(1, first.prompts)

        launch { secondResult = controller.request(FakePermission(second)) }
        runCurrent()
        assertEquals(0, second.prompts, "the second prompt must wait for the first to close")

        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(PermissionStatus.Granted, firstResult)
        assertEquals(PermissionStatus.Granted, secondResult)
        assertEquals(1, second.prompts)
    }

    @Test
    fun cancelled_request_releases_the_next() = runTest {
        // This prompt is never answered: the job is cancelled while it is still waiting.
        val first = FakeHandler().apply { gate = CompletableDeferred() }
        val second = FakeHandler().apply {
            onPrompt = { it.current = PermissionStatus.Granted }
        }
        val controller = iosController()

        val firstJob = launch { controller.request(FakePermission(first)) }
        runCurrent()
        assertEquals(1, first.prompts)

        firstJob.cancel()
        runCurrent()

        assertEquals(
            PermissionStatus.Granted,
            controller.request(FakePermission(second)),
        )
        assertEquals(1, second.prompts)
    }

    @Test
    fun the_framework_says_whether_it_can_still_ask() = runTest {
        val photos = PermissionStatus.Limited(LimitedReason.SelectedPhotos)

        assertTrue(iosController().canAsk(FakePermission(FakeHandler())))
        assertFalse(iosController().canAsk(FakePermission(FakeHandler(current = photos))))
        assertTrue(iosController().canAsk(FakePermission(FakeHandler(current = photos, asksFor = photos))))
    }

    @Test
    fun who_keeps_the_part_they_gave_has_seen_the_prompt() = runTest {
        val part = PermissionStatus.Limited(LimitedReason.ApproximateLocation)
        for ((took, isShown) in listOf(0.1.seconds to false, 0.8.seconds to true)) {
            val handler = FakeHandler(current = part, asksFor = part).apply { onPrompt = { clock += took } }

            assertEquals(PermissionAnswer(part, isAnswered = false, isShown), iosController().ask(FakePermission(handler)))
        }
    }

    @Test
    fun waiting_for_the_prompt_of_another_permission_is_not_a_prompt() = runTest {
        val controller = iosController()
        val first = FakeHandler().apply { gate = CompletableDeferred() }
        launch { controller.ask(FakePermission(first)) }
        runCurrent()
        val second = async { controller.ask(FakePermission(FakeHandler(current = PermissionStatus.PermanentlyDenied))) }
        runCurrent()
        clock += 5.seconds
        first.gate?.complete(Unit)

        assertFalse(second.await().isShown)
    }

    @Test
    fun foreign_handler_throws() = runTest {
        val error = assertFailsWith<IllegalStateException> {
            iosController().status(FakePermission(object : PermissionHandler {}))
        }

        assertTrue(
            "IosPermissionHandler" in error.message.orEmpty(),
            "the message must name the expected handler type, was: ${error.message}",
        )
    }

    @Test
    fun open_app_settings_uses_the_opener() = runTest {
        var opened = 0

        iosController(settings = SettingsOpener { page ->
            assertNull(page)
            opened++
        }).openAppSettings()

        assertEquals(1, opened)
    }

    @Test
    fun open_settings_uses_the_page_of_the_permission() = runTest {
        val opened = mutableListOf<String?>()
        val controller = iosController(settings = SettingsOpener { opened += it })

        controller.openSettings(FakePermission(FakeHandler(settingsUrl = "app-settings:test")))
        controller.openSettings(FakePermission(FakeHandler()))

        assertEquals(listOf("app-settings:test", null), opened)
    }

    @Test
    fun a_framework_with_a_property_is_read_at_once_and_when_waited_for() = runTest {
        val permission = FakePermission(PropertyHandler)

        assertEquals(PermissionStatus.Granted, iosController().statusNow(permission))
        assertEquals(PermissionStatus.Granted, iosController().status(permission))
    }

    @Test
    fun a_framework_that_calls_back_has_no_answer_yet() = runTest {
        val handler = FakeHandler(current = PermissionStatus.Granted)

        assertNull(iosController().statusNow(FakePermission(handler)))
        assertEquals(0, handler.statusReads)
    }

    @Test
    fun off_the_main_thread_there_is_no_answer_at_once() = runTest {
        val controller = iosController()

        assertNull(withContext(Dispatchers.Default) { controller.statusNow(FakePermission(PropertyHandler)) })
    }

    private fun TestScope.iosController(
        declared: Set<String> = emptySet(),
        settings: SettingsOpener = SettingsOpener { },
    ): IosPermissionController = IosPermissionController(
        infoPlist = InfoPlist { it in declared },
        settings = settings,
        mainDispatcher = StandardTestDispatcher(testScheduler),
        clock = clock,
    )
}

/** A switchable fake: the status, the prompt gate and the answer after the prompt are all vars. */
private class FakeHandler(
    override val usageDescriptionKeys: List<String> = emptyList(),
    var current: PermissionStatus = PermissionStatus.NotDetermined,
    override val settingsUrl: String? = null,
    private val asksFor: PermissionStatus = PermissionStatus.NotDetermined,
) : IosPermissionHandler {

    var prompts: Int = 0
    var statusReads: Int = 0
    var gate: CompletableDeferred<Unit>? = null
    var onPrompt: (FakeHandler) -> Unit = {}

    override suspend fun status(): PermissionStatus {
        statusReads++
        return current
    }

    override fun canPrompt(current: PermissionStatus): Boolean = current == asksFor

    override suspend fun prompt() {
        prompts++
        gate?.await()
        onPrompt(this)
    }
}

/** A framework whose status is a property, as most are. */
private object PropertyHandler : IosPermissionHandler {
    override val usageDescriptionKeys: List<String> = emptyList()
    override fun statusNow(): PermissionStatus = PermissionStatus.Granted
    override suspend fun prompt() = Unit
}

/** A permission whose handler the test chooses, standing in for a permission-* module's object. */
private class FakePermission(override val handler: PermissionHandler) : Permission
