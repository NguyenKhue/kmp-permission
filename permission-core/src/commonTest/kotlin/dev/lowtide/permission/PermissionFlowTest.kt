package dev.lowtide.permission

import dev.lowtide.permission.PermissionPrompt.Kind
import dev.lowtide.permission.PermissionResult.End
import dev.lowtide.permission.PermissionStatus.Denied
import dev.lowtide.permission.PermissionStatus.Granted
import dev.lowtide.permission.PermissionStatus.Limited
import dev.lowtide.permission.PermissionStatus.NotDetermined
import dev.lowtide.permission.PermissionStatus.PermanentlyDenied
import dev.lowtide.permission.PermissionStatus.Restricted
import dev.lowtide.permission.PermissionStatus.Unavailable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

private object AnyPermission : Permission {
    @PermissionModuleApi
    override val handler: PermissionHandler get() = error("the fake controller needs none")
}

/** A system that gives the next of [answers] each time it is asked. */
private class FakeSystem(
    var status: PermissionStatus,
    vararg answers: PermissionAnswer,
) : PermissionController {
    private val left = answers.toMutableList()
    var asked = 0
    var settingsOpened = 0
    var gate: CompletableDeferred<Unit>? = null
    var failure: Throwable? = null
    var asksForTheRest = true
    var mayAskAgain = false

    override fun statusNow(permission: Permission): PermissionStatus = status

    override suspend fun status(permission: Permission): PermissionStatus = status

    override suspend fun request(permission: Permission): PermissionStatus = ask(permission).status

    override suspend fun canAsk(permission: Permission): Boolean = asksForTheRest

    override suspend fun mayAskAgain(permission: Permission): Boolean = mayAskAgain

    override suspend fun ask(permission: Permission): PermissionAnswer {
        asked++
        gate?.await()
        failure?.let { throw it }
        return left.removeAt(0).also { status = it.status }
    }

    override fun openSettings(permission: Permission) {
        settingsOpened++
    }

    override fun openAppSettings() = error("the flow knows its permission")
}

private object Camera : Permission by AnyPermission
private object Microphone : Permission by AnyPermission

private class Systems(val camera: FakeSystem, val microphone: FakeSystem) : PermissionController {
    var appSettingsOpened = 0

    private fun of(permission: Permission) = if (permission == Camera) camera else microphone
    override suspend fun status(permission: Permission) = of(permission).status(permission)
    override suspend fun request(permission: Permission) = of(permission).request(permission)
    override suspend fun ask(permission: Permission) = of(permission).ask(permission)
    override suspend fun mayAskAgain(permission: Permission) = of(permission).mayAskAgain(permission)
    override fun openSettings(permission: Permission) = of(permission).openSettings(permission)
    override fun openAppSettings() {
        appSettingsOpened++
    }
}

class PermissionFlowTest {

    private val approximate = Limited(LimitedReason.ApproximateLocation)
    private val results = mutableListOf<PermissionResult>()

    private fun result(status: PermissionStatus, end: End) = PermissionResult(mapOf(AnyPermission to status), end)
    private fun answered(status: PermissionStatus) = PermissionAnswer(status, isAnswered = true)
    private fun silent(status: PermissionStatus) = PermissionAnswer(status, isAnswered = false)
    private fun closed(status: PermissionStatus) = PermissionAnswer(status, isAnswered = false, isShown = true)
    private fun flow(system: FakeSystem, explainFirst: Boolean = false) =
        PermissionFlow(system, AnyPermission, CoroutineScope(Dispatchers.Unconfined), explainFirst) { results += it }

    @Test
    fun an_app_can_explain_before_the_first_system_prompt() {
        val system = FakeSystem(NotDetermined, answered(Denied))
        val flow = flow(system, explainFirst = true)

        flow.start()

        assertEquals(Kind.Rationale, flow.prompt.value?.kind)
        assertEquals(0, system.asked)

        flow.confirm()

        assertEquals(1, system.asked)
        assertNull(flow.prompt.value, "a no is left alone")
        assertEquals(listOf(result(Denied, End.Answered)), results)
    }

    @Test
    fun closing_the_first_explanation_asks_nothing_and_the_next_tap_explains_again() {
        val system = FakeSystem(NotDetermined)
        val flow = flow(system, explainFirst = true)

        flow.start()
        flow.dismiss()
        assertNull(flow.prompt.value)
        flow.start()

        assertEquals(Kind.Rationale, flow.prompt.value?.kind)
        assertEquals(0, system.asked)
    }

    @Test
    fun explaining_first_does_not_hold_up_what_is_granted_or_refused_for_good() {
        val granted = FakeSystem(Granted, silent(Granted))
        flow(granted, explainFirst = true).run {
            start()
            assertNull(prompt.value)
        }
        val refused = FakeSystem(PermanentlyDenied, silent(PermanentlyDenied))
        flow(refused, explainFirst = true).run {
            start()
            assertEquals(Kind.Settings, prompt.value?.kind)
        }
    }

    @Test
    fun the_first_time_the_system_asks_at_once_and_a_no_is_left_alone() {
        val system = FakeSystem(NotDetermined, answered(Denied))
        val flow = flow(system)

        flow.start()

        assertEquals(1, system.asked)
        assertNull(flow.prompt.value)
        assertEquals(listOf(result(Denied, End.Answered)), results)
    }

    @Test
    fun after_a_no_the_app_says_why_before_the_system_asks_again() {
        val system = FakeSystem(Denied, answered(PermanentlyDenied), silent(PermanentlyDenied))
        val flow = flow(system)

        flow.start()
        assertEquals(Kind.Rationale, flow.prompt.value?.kind)
        assertEquals(0, system.asked)

        flow.confirm()
        assertEquals(1, system.asked)
        assertNull(flow.prompt.value, "who has just said no is left alone")

        flow.start()
        assertEquals(Kind.Settings, flow.prompt.value?.kind)
        flow.confirm()
        assertEquals(1, system.settingsOpened)
        assertNull(flow.prompt.value)
    }

    @Test
    fun ios_refuses_for_good_the_first_time_and_is_left_alone_too() {
        val flow = flow(FakeSystem(NotDetermined, answered(PermanentlyDenied)))

        flow.start()

        assertNull(flow.prompt.value)
    }

    @Test
    fun a_refusal_from_before_the_library_leads_to_settings_without_a_dead_tap() {
        for (after in listOf(NotDetermined, PermanentlyDenied)) {
            val system = FakeSystem(NotDetermined, silent(after))
            val flow = flow(system)

            flow.start()
            assertEquals(Kind.Settings, flow.prompt.value?.kind, "one popup, not two")
            assertEquals(1, system.asked)
        }
    }

    @Test
    fun who_closes_the_system_prompt_is_left_alone_and_asked_at_the_next_tap() {
        for (status in listOf(NotDetermined, PermanentlyDenied)) {
            results.clear()
            val system = FakeSystem(status, closed(status), closed(status))
            val flow = flow(system)

            flow.start()
            assertNull(flow.prompt.value)
            assertEquals(listOf(result(status, End.Answered)), results)
            flow.start()
            assertEquals(2, system.asked)
        }
    }

    @Test
    fun explaining_first_lets_no_system_prompt_come_without_it() {
        // Refused for good is only what Android seems to say: asking might bring up the prompt.
        val refused = FakeSystem(PermanentlyDenied, answered(Granted)).also { it.mayAskAgain = true }
        flow(refused, explainFirst = true).run {
            start()
            assertEquals(Kind.Settings, prompt.value?.kind)
            assertEquals(0, refused.asked)
        }
        // The location in the background, for someone who has given it while the app is used.
        val part = FakeSystem(Limited(LimitedReason.ForegroundLocationOnly), answered(Granted))
        flow(part, explainFirst = true).run {
            start()
            assertEquals(Kind.Rationale, prompt.value?.kind)
            assertEquals(0, part.asked)
            confirm()
            assertEquals(1, part.asked)
        }
        // What the system never extends needs its Settings at once.
        val photos = FakeSystem(Limited(LimitedReason.SelectedPhotos)).also { it.asksForTheRest = false }
        flow(photos, explainFirst = true).run {
            start()
            assertEquals(Kind.UpgradeInSettings, prompt.value?.kind)
            assertEquals(0, photos.asked)
        }
    }

    @Test
    fun explaining_one_of_two_first_does_not_ask_for_the_other() {
        val system = Systems(FakeSystem(NotDetermined, answered(Granted)), FakeSystem(PermanentlyDenied, answered(Granted)).also { it.mayAskAgain = true })
        val flow = flow(system, explainFirst = true)

        flow.start()
        assertEquals(PermissionPrompt(Kind.Rationale, listOf(Camera), waiting = listOf(Microphone)), flow.prompt.value)
        flow.confirm()

        assertEquals(PermissionPrompt(Kind.Settings, listOf(Microphone)), flow.prompt.value)
        assertEquals(0, system.microphone.asked)
    }

    @Test
    fun back_from_settings_it_goes_on_with_what_was_changed_there() {
        val system = FakeSystem(PermanentlyDenied, silent(PermanentlyDenied), answered(Granted))
        val flow = flow(system)
        flow.resume()
        assertEquals(0, system.asked, "nobody was in Settings")
        flow.start()
        flow.resume()
        assertEquals(Kind.Settings, flow.prompt.value?.kind, "the popup is still open")
        flow.confirm()
        results.clear()

        // "Ask every time": the system asks now.
        flow.resume()

        assertEquals(listOf(result(Granted, End.Answered)), results)
        flow.resume()
        assertEquals(1, results.size, "once")
    }

    @Test
    fun back_from_settings_without_a_change_no_popup_comes_again_until_the_next_tap() {
        val system = FakeSystem(PermanentlyDenied, silent(PermanentlyDenied), silent(PermanentlyDenied), silent(PermanentlyDenied))
        val flow = flow(system)
        flow.start()
        flow.confirm()
        results.clear()

        flow.resume()
        assertNull(flow.prompt.value)
        assertEquals(listOf(result(PermanentlyDenied, End.Answered)), results)

        flow.start()
        assertEquals(Kind.Settings, flow.prompt.value?.kind)
    }

    @Test
    fun back_from_settings_without_a_change_the_other_one_is_left_alone_too() {
        for (other in listOf(Denied, NotDetermined)) {
            val answer = if (other == Denied) answered(Denied) else closed(NotDetermined)
            val systems = Systems(
                camera = FakeSystem(PermanentlyDenied, silent(PermanentlyDenied), silent(PermanentlyDenied)),
                microphone = FakeSystem(NotDetermined, answer, answered(Granted)),
            )
            val flow = flow(systems)
            flow.start()
            assertEquals(PermissionPrompt(Kind.Settings, listOf(Camera)), flow.prompt.value)
            flow.confirm()

            flow.resume()
            assertNull(flow.prompt.value)
            assertEquals(1, systems.microphone.asked)
        }
    }

    @Test
    fun back_from_settings_with_the_one_allowed_it_goes_on_with_the_other() {
        val systems = Systems(
            camera = FakeSystem(PermanentlyDenied, silent(PermanentlyDenied), silent(Granted)),
            microphone = FakeSystem(NotDetermined, closed(NotDetermined), answered(Granted)),
        )
        val flow = flow(systems)
        flow.start()
        flow.confirm()
        systems.camera.status = Granted

        flow.resume()

        assertEquals(2, systems.microphone.asked)
        assertEquals(Granted, systems.microphone.status)
    }

    @Test
    fun explaining_first_learns_that_the_system_does_not_ask_for_the_rest() {
        val system = FakeSystem(approximate, silent(approximate))
        val flow = flow(system, explainFirst = true)
        flow.start()
        flow.confirm()
        assertEquals(Kind.UpgradeInSettings, flow.prompt.value?.kind)
        flow.dismiss()

        flow.start()
        assertEquals(Kind.UpgradeInSettings, flow.prompt.value?.kind, "no explanation of a prompt that does not come")
        assertEquals(1, system.asked)
    }

    @Test
    fun explaining_first_remembers_that_also_after_settings_without_a_change() {
        val system = FakeSystem(approximate, silent(approximate))
        val flow = flow(system, explainFirst = true)
        flow.start()
        flow.confirm()
        flow.confirm()
        assertEquals(1, system.settingsOpened)
        flow.resume()
        assertNull(flow.prompt.value)

        flow.start()
        assertEquals(Kind.UpgradeInSettings, flow.prompt.value?.kind, "no explanation of a prompt that does not come")
        assertEquals(1, system.asked)
    }

    @Test
    fun explaining_first_forgets_that_once_the_part_was_taken_back() {
        val system = FakeSystem(approximate, silent(approximate), answered(approximate))
        val flow = flow(system, explainFirst = true)
        flow.start()
        flow.confirm()
        flow.dismiss()
        system.status = NotDetermined
        flow.start()
        flow.confirm()
        assertEquals(Kind.Upgrade, flow.prompt.value?.kind)
        flow.dismiss()

        flow.start()
        assertEquals(Kind.Rationale, flow.prompt.value?.kind)
    }

    @Test
    fun back_from_settings_with_only_a_part_nothing_is_asked() {
        for (explainFirst in listOf(false, true)) {
            results.clear()
            val system = FakeSystem(PermanentlyDenied, silent(PermanentlyDenied))
            val flow = flow(system, explainFirst)
            flow.start()
            flow.confirm()
            val asked = system.asked
            system.status = approximate

            flow.resume()

            assertNull(flow.prompt.value)
            assertEquals(asked, system.asked)
            assertEquals(result(approximate, End.Answered), results.last())
        }
    }

    @Test
    fun back_from_settings_explaining_first_the_system_is_asked_at_once() {
        for (mayAsk in listOf(true, false)) {
            results.clear()
            val system = FakeSystem(PermanentlyDenied, answered(Granted)).also { it.mayAskAgain = mayAsk }
            val flow = flow(system, explainFirst = true)
            flow.start()
            flow.confirm()
            flow.resume()

            // The popup that led to Settings was the explanation. An iPhone never asks again.
            assertNull(flow.prompt.value)
            assertEquals(if (mayAsk) 1 else 0, system.asked)
            assertEquals(result(if (mayAsk) Granted else PermanentlyDenied, End.Answered), results.last())
        }
    }

    @Test
    fun back_from_settings_explaining_first_without_a_change_no_popup_comes_until_the_next_tap() {
        val system = FakeSystem(PermanentlyDenied, silent(PermanentlyDenied)).also { it.mayAskAgain = true }
        val flow = flow(system, explainFirst = true)
        flow.start()
        flow.confirm()
        results.clear()

        flow.resume()
        assertNull(flow.prompt.value)
        assertEquals(listOf(result(PermanentlyDenied, End.Answered)), results)

        flow.start()
        assertEquals(Kind.Settings, flow.prompt.value?.kind)
        assertEquals(1, system.asked, "the next tap asks nothing without a popup")
    }

    @Test
    fun back_from_settings_explaining_first_the_location_in_the_background_is_explained_before_it_is_asked_for() {
        // Android asks for the location in the foreground first, and that is all the status speaks of.
        val system = FakeSystem(PermanentlyDenied, answered(Limited(LimitedReason.ForegroundLocationOnly)), answered(Granted))
            .also { it.mayAskAgain = true }
        val flow = flow(system, explainFirst = true)
        flow.start()
        flow.confirm()

        flow.resume()
        assertEquals(Kind.Upgrade, flow.prompt.value?.kind)
        assertEquals(1, system.asked)

        flow.confirm()
        assertEquals(result(Granted, End.Answered), results.last())
    }

    @Test
    fun back_from_settings_explaining_first_one_that_was_not_spoken_of_is_explained() {
        val camera = FakeSystem(PermanentlyDenied)
        val microphone = FakeSystem(NotDetermined, closed(NotDetermined), answered(Granted))
        val flow = PermissionFlow(Systems(camera, microphone), listOf(Camera, Microphone), CoroutineScope(Dispatchers.Unconfined), explainFirst = true) { results += it }
        flow.start()
        flow.confirm()
        assertEquals(PermissionPrompt(Kind.Settings, listOf(Camera)), flow.prompt.value)
        flow.confirm()

        camera.status = Granted
        flow.resume()

        assertEquals(PermissionPrompt(Kind.Rationale, listOf(Microphone)), flow.prompt.value)
        assertEquals(1, microphone.asked)
    }

    @Test
    fun back_from_settings_explaining_first_one_that_was_just_refused_for_good_gets_no_popup() {
        val camera = FakeSystem(PermanentlyDenied)
        val microphone = FakeSystem(Denied, answered(PermanentlyDenied), silent(PermanentlyDenied)).also { it.mayAskAgain = true }
        val flow = PermissionFlow(Systems(camera, microphone), listOf(Camera, Microphone), CoroutineScope(Dispatchers.Unconfined), explainFirst = true) { results += it }
        flow.start()
        flow.confirm()
        assertEquals(PermissionPrompt(Kind.Settings, listOf(Camera)), flow.prompt.value)
        flow.confirm()

        camera.status = Granted
        flow.resume()

        assertNull(flow.prompt.value, "it was explained and refused a moment ago")
        assertEquals(mapOf(Camera to Granted, Microphone to PermanentlyDenied), results.last().statuses)
    }

    @Test
    fun back_from_settings_explaining_first_what_was_allowed_there_is_the_result() {
        val system = FakeSystem(PermanentlyDenied).also { it.mayAskAgain = true }
        val flow = flow(system, explainFirst = true)
        flow.start()
        flow.confirm()

        system.status = Granted
        flow.resume()

        assertNull(flow.prompt.value)
        assertEquals(0, system.asked)
        assertEquals(result(Granted, End.Answered), results.last())
    }

    @Test
    fun back_from_settings_explaining_first_a_part_that_was_taken_back_is_explained_as_new() {
        val system = FakeSystem(approximate, answered(Granted)).also { it.asksForTheRest = false }
        val flow = flow(system, explainFirst = true)
        flow.start()
        assertEquals(Kind.UpgradeInSettings, flow.prompt.value?.kind)
        flow.confirm()

        system.status = NotDetermined
        flow.resume()

        assertEquals(Kind.Rationale, flow.prompt.value?.kind)
        assertEquals(0, system.asked)
    }

    /** The location in the background as the second, [Microphone], which reads like the one in the foreground, [Camera], until that is there. */
    private class Locations(private val foregroundAnswer: PermissionStatus) : PermissionController {
        var foreground: PermissionStatus = PermanentlyDenied
        var background = false
        var asked = 0
        override suspend fun status(permission: Permission) = when {
            permission == Camera || !foreground.isGranted -> foreground
            background -> Granted
            else -> Limited(LimitedReason.ForegroundLocationOnly)
        }
        override suspend fun request(permission: Permission) = ask(permission).status
        override suspend fun mayAskAgain(permission: Permission) = true
        override suspend fun ask(permission: Permission): PermissionAnswer {
            asked++
            if (foreground.isGranted) background = true else foreground = foregroundAnswer
            return PermissionAnswer(status(permission), isAnswered = true)
        }
        override fun openSettings(permission: Permission) = Unit
        override fun openAppSettings() = Unit
    }

    private fun backFromSettings(system: Locations) =
        PermissionFlow(system, listOf(Camera, Microphone), CoroutineScope(Dispatchers.Unconfined), explainFirst = true) { results += it }.apply {
            start()
            confirm()
            resume()
        }

    @Test
    fun back_from_settings_explaining_first_the_location_in_the_background_follows_the_one_in_the_foreground() {
        val system = Locations(foregroundAnswer = Granted)
        val flow = backFromSettings(system)

        assertEquals(PermissionPrompt(Kind.Upgrade, listOf(Microphone)), flow.prompt.value)
        assertEquals(1, system.asked)

        flow.confirm()
        assertEquals(Granted, results.last().status)
    }

    @Test
    fun back_from_settings_explaining_first_a_no_to_the_location_in_the_foreground_is_left_alone() {
        val system = Locations(foregroundAnswer = Denied)
        val flow = backFromSettings(system)

        assertNull(flow.prompt.value)
        assertEquals(1, system.asked)
        assertEquals(Denied, results.last().status)
    }

    @Test
    fun back_from_settings_explaining_first_a_popup_that_is_due_speaks_of_all_that_is_asked_next() {
        val camera = FakeSystem(PermanentlyDenied, answered(Granted)).also { it.mayAskAgain = true }
        val microphone = FakeSystem(PermanentlyDenied, answered(Granted)).also { it.mayAskAgain = true }
        val flow = PermissionFlow(Systems(camera, microphone), listOf(Camera, Microphone), CoroutineScope(Dispatchers.Unconfined), explainFirst = true) { results += it }
        flow.start()
        flow.confirm()

        // Switched on there and off again.
        microphone.status = Denied
        flow.resume()

        assertEquals(PermissionPrompt(Kind.Rationale, listOf(Camera, Microphone)), flow.prompt.value)
        flow.confirm()
        assertEquals(Granted, results.last().status)
    }

    @Test
    fun the_rest_of_a_part_is_offered_once() {
        val system = FakeSystem(NotDetermined, answered(approximate), answered(approximate), silent(approximate))
        val flow = flow(system)

        flow.start()
        assertEquals(Kind.Upgrade, flow.prompt.value?.kind)
        flow.confirm()
        assertNull(flow.prompt.value, "the user chose to keep the part")

        flow.start()
        assertEquals(Kind.UpgradeInSettings, flow.prompt.value?.kind)
    }

    @Test
    fun a_part_the_system_never_asks_to_extend_is_left_alone_until_the_next_tap() {
        val photos = Limited(LimitedReason.SelectedPhotos)
        val system = FakeSystem(NotDetermined, answered(photos), silent(photos)).also { it.asksForTheRest = false }
        val flow = flow(system)

        flow.start()
        assertNull(flow.prompt.value, "a button to ask again would do nothing")
        assertEquals(listOf(result(photos, End.Answered)), results)

        flow.start()
        assertEquals(Kind.UpgradeInSettings, flow.prompt.value?.kind)
    }

    @Test
    fun a_restriction_offers_only_a_way_out() {
        val system = FakeSystem(Restricted, silent(Restricted))
        val flow = flow(system)

        flow.start()
        assertEquals(Kind.Restricted, flow.prompt.value?.kind)
        flow.confirm()

        assertNull(flow.prompt.value)
        assertEquals(1, system.asked)
        assertEquals(0, system.settingsOpened)
    }

    @Test
    fun what_is_granted_or_missing_needs_no_popup() {
        assertNull(promptAfter(NotDetermined, answered(Granted)))
        assertNull(promptAfter(Granted, silent(Granted)))
        assertNull(promptAfter(Unavailable, silent(Unavailable)))
        assertNull(promptAfter(Denied, closed(Denied)), "closed without a choice; the button asks again")
    }

    @Test
    fun dismissing_asks_for_nothing() {
        val system = FakeSystem(Denied)
        val flow = flow(system)

        flow.start()
        flow.dismiss()
        flow.confirm()

        assertNull(flow.prompt.value)
        assertEquals(0, system.asked)
    }

    @Test
    fun a_second_tap_while_the_system_asks_does_nothing() {
        val gate = CompletableDeferred<Unit>()
        val system = FakeSystem(NotDetermined, answered(Granted)).also { it.gate = gate }
        val flow = flow(system)

        flow.start()
        flow.start()
        gate.complete(Unit)

        assertEquals(1, system.asked)
        assertEquals(listOf(result(Granted, End.Answered)), results)
    }

    @Test
    fun a_run_has_no_result_while_the_apps_popup_is_open_and_one_when_it_closes() {
        val flow = flow(FakeSystem(NotDetermined), explainFirst = true)

        flow.start()
        assertEquals(emptyList(), results)
        flow.dismiss()
        flow.dismiss()
        flow.confirm()

        assertEquals(listOf(result(NotDetermined, End.Dismissed)), results)
    }

    @Test
    fun a_popup_after_the_system_prompt_holds_the_result_back() {
        val flow = flow(FakeSystem(NotDetermined, answered(approximate), answered(Granted)))

        flow.start()
        assertEquals(Kind.Upgrade, flow.prompt.value?.kind)
        assertEquals(emptyList(), results, "the user is not through yet")
        flow.confirm()

        assertEquals(listOf(result(Granted, End.Answered)), results)
    }

    @Test
    fun going_to_settings_is_not_an_answer() {
        val flow = flow(FakeSystem(PermanentlyDenied, silent(PermanentlyDenied)))

        flow.start()
        flow.confirm()

        assertEquals(listOf(result(PermanentlyDenied, End.OpenedSettings)), results)
    }

    @Test
    fun a_restriction_ends_the_same_way_with_either_button() {
        for (close in listOf(PermissionFlow::confirm, PermissionFlow::dismiss)) {
            results.clear()
            val flow = flow(FakeSystem(Restricted, silent(Restricted)))
            flow.start()
            close(flow)
            assertEquals(listOf(result(Restricted, End.Dismissed)), results)
        }
    }

    @Test
    fun a_popup_from_a_saved_state_goes_on_to_its_result() {
        val system = FakeSystem(Denied, answered(Granted))
        val flow = PermissionFlow(
            system, AnyPermission, CoroutineScope(Dispatchers.Unconfined), initialPrompt = PermissionPrompt(Kind.Rationale, listOf(AnyPermission)),
        ) { results += it }

        flow.start()
        assertEquals(0, system.asked, "it is still the old run")
        flow.confirm()

        assertEquals(listOf(result(Granted, End.Answered)), results)
    }

    @Test
    fun the_result_can_start_the_next_run() {
        val system = FakeSystem(NotDetermined, answered(Denied))
        lateinit var flow: PermissionFlow
        flow = PermissionFlow(system, AnyPermission, CoroutineScope(Dispatchers.Unconfined)) {
            results += it
            flow.start()
        }

        flow.start()

        assertEquals(1, results.size)
        assertEquals(Kind.Rationale, flow.prompt.value?.kind)
    }

    @Test
    fun a_run_that_failed_leaves_a_button_that_works() {
        val failures = mutableListOf<Throwable>()
        val scope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob() + CoroutineExceptionHandler { _, e -> failures += e })
        val system = FakeSystem(NotDetermined, answered(Granted)).also { it.failure = IllegalStateException("not declared") }
        val flow = PermissionFlow(system, AnyPermission, scope) { results += it }

        flow.start()
        assertEquals(1, failures.size)
        assertEquals(emptyList(), results)
        system.failure = null
        flow.start()

        assertEquals(listOf(result(Granted, End.Answered)), results)
    }

    @Test
    fun several_permissions_have_one_popup_and_one_result() {
        val system = Systems(FakeSystem(NotDetermined, answered(Granted)), FakeSystem(NotDetermined, answered(Granted)))
        val flow = flow(system, explainFirst = true)

        flow.start()
        assertEquals(PermissionPrompt(Kind.Rationale, listOf(Camera, Microphone)), flow.prompt.value)
        flow.confirm()

        assertNull(flow.prompt.value)
        assertEquals(listOf(bothResult(Granted, Granted, End.Answered)), results)
        assertEquals(Granted, results.single().status)
    }

    @Test
    fun one_refusal_does_not_hold_back_the_other_permission() {
        val system = Systems(FakeSystem(NotDetermined, answered(Denied)), FakeSystem(NotDetermined, answered(Granted)))
        val flow = flow(system)

        flow.start()

        assertNull(flow.prompt.value, "a no is left alone")
        assertEquals(listOf(bothResult(Denied, Granted, End.Answered)), results)
        assertEquals(Denied, results.single().status)
    }

    @Test
    fun a_popup_speaks_only_of_the_permission_it_is_for() {
        val system = Systems(FakeSystem(PermanentlyDenied, silent(PermanentlyDenied)), FakeSystem(NotDetermined, answered(Granted)))
        val flow = flow(system)

        flow.start()
        assertEquals(PermissionPrompt(Kind.Settings, listOf(Camera)), flow.prompt.value)
        flow.confirm()

        assertEquals(1, system.camera.settingsOpened)
        assertEquals(listOf(bothResult(PermanentlyDenied, Granted, End.OpenedSettings)), results)
    }

    @Test
    fun two_that_only_settings_can_change_open_the_page_of_the_app() {
        val system = Systems(FakeSystem(PermanentlyDenied, silent(PermanentlyDenied)), FakeSystem(PermanentlyDenied, silent(PermanentlyDenied)))
        val flow = flow(system)

        flow.start()
        assertEquals(PermissionPrompt(Kind.Settings, listOf(Camera, Microphone)), flow.prompt.value)
        flow.confirm()

        assertEquals(1, system.appSettingsOpened)
    }

    @Test
    fun asking_once_more_leaves_the_one_alone_that_was_just_refused() {
        val system = Systems(FakeSystem(NotDetermined, answered(Denied)), FakeSystem(NotDetermined, answered(approximate), answered(Granted)))
        val flow = flow(system)

        flow.start()
        assertEquals(PermissionPrompt(Kind.Upgrade, listOf(Microphone)), flow.prompt.value)
        flow.confirm()

        assertEquals(1, system.camera.asked)
        assertEquals(2, system.microphone.asked)
        assertEquals(listOf(bothResult(Denied, Granted, End.Answered)), results)
    }

    @Test
    fun after_one_refusal_the_popup_speaks_of_all_that_the_system_asks_next() {
        val system = Systems(FakeSystem(Denied, answered(Granted)), FakeSystem(NotDetermined, answered(Granted)))
        val flow = flow(system)

        flow.start()

        assertEquals(PermissionPrompt(Kind.Rationale, listOf(Camera, Microphone)), flow.prompt.value)
    }

    @Test
    fun a_popup_from_a_saved_state_does_not_lose_the_permission_that_waits_after_it() {
        val system = Systems(
            FakeSystem(Denied, answered(Granted)),
            FakeSystem(PermanentlyDenied, silent(PermanentlyDenied)),
        )
        val old = flow(system)
        old.start()
        val open = old.prompt.value
        assertEquals(PermissionPrompt(Kind.Rationale, listOf(Camera), waiting = listOf(Microphone)), open)

        val flow = flow(system, initialPrompt = open)
        flow.confirm()

        assertEquals(PermissionPrompt(Kind.Settings, listOf(Microphone)), flow.prompt.value)
        assertEquals(emptyList(), results)
    }

    @Test
    fun what_is_granted_does_not_wait_after_a_popup() {
        val flow = flow(Systems(FakeSystem(Granted), FakeSystem(Denied)))

        flow.start()

        assertEquals(PermissionPrompt(Kind.Rationale, listOf(Microphone)), flow.prompt.value)
    }

    @Test
    fun the_status_of_several_is_the_one_furthest_from_granted() {
        assertEquals(PermanentlyDenied, bothResult(approximate, PermanentlyDenied, End.Answered).status)
        assertEquals(approximate, bothResult(Granted, approximate, End.Answered).status)
        assertEquals(Granted, bothResult(Granted, Granted, End.Answered).status)
    }

    private fun bothResult(camera: PermissionStatus, microphone: PermissionStatus, end: End) =
        PermissionResult(mapOf(Camera to camera, Microphone to microphone), end)

    private fun flow(systems: Systems, explainFirst: Boolean = false, initialPrompt: PermissionPrompt? = null) = PermissionFlow(
        systems, listOf(Camera, Microphone), CoroutineScope(Dispatchers.Unconfined), explainFirst, initialPrompt,
    ) { results += it }
}
