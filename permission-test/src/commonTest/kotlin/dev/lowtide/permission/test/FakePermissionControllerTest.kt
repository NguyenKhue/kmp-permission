package dev.lowtide.permission.test

import dev.lowtide.permission.LimitedReason
import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionAnswer
import dev.lowtide.permission.PermissionFlow
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi
import dev.lowtide.permission.PermissionPrompt
import dev.lowtide.permission.PermissionPrompt.Kind
import dev.lowtide.permission.PermissionStatus
import dev.lowtide.permission.PermissionStatus.Denied
import dev.lowtide.permission.PermissionStatus.Granted
import dev.lowtide.permission.PermissionStatus.NotDetermined
import dev.lowtide.permission.PermissionStatus.PermanentlyDenied
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest

private object Camera : Permission {
    @PermissionModuleApi
    override val handler: PermissionHandler get() = error("the fake needs none")
}

private object Microphone : Permission by Camera

class FakePermissionControllerTest {

    @Test
    fun it_refuses_for_good_the_second_time_and_then_asks_no_more() = runTest {
        val fake = FakePermissionController().apply { user = { FakeAnswer.Refuse } }

        assertEquals(PermissionAnswer(Denied, isAnswered = true), fake.ask(Camera))
        assertEquals(PermissionAnswer(PermanentlyDenied, isAnswered = true), fake.ask(Camera))
        assertEquals(PermissionAnswer(PermanentlyDenied, isAnswered = false), fake.ask(Camera))
        assertEquals(listOf<Permission>(Camera, Camera), fake.prompted)
    }

    @Test
    fun as_ios_it_refuses_for_good_the_first_time() = runTest {
        val fake = FakePermissionController(asksOnlyOnce = true).apply { user = { FakeAnswer.Refuse } }

        assertEquals(PermanentlyDenied, fake.request(Camera))
    }

    @Test
    fun a_closed_prompt_is_no_answer() = runTest {
        val fake = FakePermissionController().apply { user = { FakeAnswer.Close } }

        assertEquals(PermissionAnswer(NotDetermined, isAnswered = false, isShown = true), fake.ask(Camera))
    }

    @Test
    fun a_system_that_shows_nothing_leaves_only_settings() = runTest {
        val fake = FakePermissionController().apply { user = { FakeAnswer.NotAsked } }

        assertEquals(PermissionAnswer(PermanentlyDenied, isAnswered = false, isShown = false), fake.ask(Camera))
        assertEquals(emptyList(), fake.prompted)
    }

    @Test
    fun the_rest_of_a_part_is_asked_for_once() = runTest {
        val part = PermissionStatus.Limited(LimitedReason.ApproximateLocation)
        val fake = FakePermissionController().apply { user = { FakeAnswer.AllowPart(LimitedReason.ApproximateLocation) } }

        assertEquals(PermissionAnswer(part, isAnswered = true), fake.ask(Camera))
        assertEquals(PermissionAnswer(part, isAnswered = true), fake.ask(Camera))
        assertEquals(PermissionAnswer(part, isAnswered = false), fake.ask(Camera))
    }

    @Test
    fun as_ios_the_rest_of_a_part_is_not_asked_for() = runTest {
        val part = PermissionStatus.Limited(LimitedReason.SelectedPhotos)
        val fake = FakePermissionController(asksOnlyOnce = true).apply { user = { FakeAnswer.AllowPart(LimitedReason.SelectedPhotos) } }

        assertEquals(PermissionAnswer(part, isAnswered = true), fake.ask(Camera))
        assertEquals(PermissionAnswer(part, isAnswered = false), fake.ask(Camera))
    }

    @Test
    fun what_the_user_turns_on_in_settings_is_there() = runTest {
        val fake = FakePermissionController(Camera to PermanentlyDenied)
        fake.openSettings(Camera)
        fake[Camera] = Granted

        assertEquals(Granted, fake.status(Camera))
        assertEquals(listOf<Permission?>(Camera), fake.settingsOpened)
    }

    @Test
    fun several_are_asked_for_in_turn() = runTest {
        val fake = FakePermissionController().apply { user = { if (it == Camera) FakeAnswer.Refuse else FakeAnswer.Allow } }

        assertEquals(mapOf(Camera to Denied, Microphone to Granted), fake.request(listOf(Camera, Microphone)))
        assertEquals(listOf(Camera, Microphone), fake.prompted)
    }

    @Test
    fun it_drives_a_flow() {
        val fake = FakePermissionController(Camera to Denied)
        val statuses = mutableListOf<PermissionStatus>()
        val flow = PermissionFlow(fake, Camera, CoroutineScope(Dispatchers.Unconfined)) { statuses += it.status }

        flow.start()
        assertEquals(PermissionPrompt(Kind.Rationale, listOf(Camera)), flow.prompt.value)
        flow.confirm()

        assertEquals(listOf<PermissionStatus>(Granted), statuses)
    }
}
