package dev.lowtide.permission.compose

import dev.lowtide.permission.LimitedReason
import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionAnswer
import dev.lowtide.permission.PermissionController
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi
import dev.lowtide.permission.PermissionStatus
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

internal object TestPermission : Permission {
    @PermissionModuleApi
    override val handler: PermissionHandler get() = error("the fake controller needs none")
}

/** A system that gives the next of [answers] each time it is asked. */
internal class FakeSystem(
    var status: PermissionStatus,
    vararg answers: PermissionAnswer,
) : PermissionController {
    private val left = answers.toMutableList()
    var asked = 0
    var settingsOpened = 0
    var gate: CompletableDeferred<Unit>? = null

    override fun statusNow(permission: Permission): PermissionStatus = status

    override suspend fun status(permission: Permission): PermissionStatus = status

    override suspend fun request(permission: Permission): PermissionStatus = ask(permission).status

    override suspend fun ask(permission: Permission): PermissionAnswer {
        asked++
        gate?.await()
        return left.removeAt(0).also { status = it.status }
    }

    override fun openSettings(permission: Permission) {
        settingsOpened++
    }

    override fun openAppSettings() = error("the flow knows its permission")
}

class PermissionFlowTest {

    private val approximate = Limited(LimitedReason.ApproximateLocation)
    private val seen = mutableListOf<PermissionStatus>()

    private fun answered(status: PermissionStatus) = PermissionAnswer(status, isAnswered = true)
    private fun silent(status: PermissionStatus) = PermissionAnswer(status, isAnswered = false)
    private fun flow(system: FakeSystem, explainFirst: Boolean = false) =
        PermissionFlow(system, TestPermission, CoroutineScope(Dispatchers.Unconfined), explainFirst) { seen += it }

    @Test
    fun an_app_can_explain_before_the_first_system_prompt() {
        val system = FakeSystem(NotDetermined, answered(Denied))
        val flow = flow(system, explainFirst = true)

        flow.start()

        assertEquals(PermissionPrompt.Rationale, flow.prompt)
        assertEquals(0, system.asked)

        flow.confirm()

        assertEquals(1, system.asked)
        assertNull(flow.prompt, "a no is left alone")
        assertEquals(listOf<PermissionStatus>(Denied), seen)
    }

    @Test
    fun closing_the_first_explanation_asks_nothing_and_the_next_tap_explains_again() {
        val system = FakeSystem(NotDetermined)
        val flow = flow(system, explainFirst = true)

        flow.start()
        flow.dismiss()
        assertNull(flow.prompt)
        flow.start()

        assertEquals(PermissionPrompt.Rationale, flow.prompt)
        assertEquals(0, system.asked)
    }

    @Test
    fun explaining_first_does_not_hold_up_what_is_granted_or_refused_for_good() {
        val granted = FakeSystem(Granted, silent(Granted))
        flow(granted, explainFirst = true).run {
            start()
            assertNull(prompt)
        }
        val refused = FakeSystem(PermanentlyDenied, silent(PermanentlyDenied))
        flow(refused, explainFirst = true).run {
            start()
            assertEquals(PermissionPrompt.Settings, prompt)
        }
    }

    @Test
    fun the_first_time_the_system_asks_at_once_and_a_no_is_left_alone() {
        val system = FakeSystem(NotDetermined, answered(Denied))
        val flow = flow(system)

        flow.start()

        assertEquals(1, system.asked)
        assertNull(flow.prompt)
        assertEquals(listOf<PermissionStatus>(Denied), seen)
    }

    @Test
    fun after_a_no_the_app_says_why_before_the_system_asks_again() {
        val system = FakeSystem(Denied, answered(PermanentlyDenied), silent(PermanentlyDenied))
        val flow = flow(system)

        flow.start()
        assertEquals(PermissionPrompt.Rationale, flow.prompt)
        assertEquals(0, system.asked)

        flow.confirm()
        assertEquals(1, system.asked)
        assertNull(flow.prompt, "who has just said no is left alone")

        flow.start()
        assertEquals(PermissionPrompt.Settings, flow.prompt)
        flow.confirm()
        assertEquals(1, system.settingsOpened)
        assertNull(flow.prompt)
    }

    @Test
    fun ios_refuses_for_good_the_first_time_and_is_left_alone_too() {
        val flow = flow(FakeSystem(NotDetermined, answered(PermanentlyDenied)))

        flow.start()

        assertNull(flow.prompt)
    }

    @Test
    fun a_refusal_from_before_the_library_leads_to_settings_without_a_dead_tap() {
        val system = FakeSystem(NotDetermined, silent(NotDetermined), silent(PermanentlyDenied))
        val flow = flow(system)

        flow.start()
        assertEquals(PermissionPrompt.Rationale, flow.prompt)

        flow.confirm()
        assertEquals(PermissionPrompt.Settings, flow.prompt)
    }

    @Test
    fun the_rest_of_a_part_is_offered_once() {
        val system = FakeSystem(NotDetermined, answered(approximate), answered(approximate), silent(approximate))
        val flow = flow(system)

        flow.start()
        assertEquals(PermissionPrompt.Upgrade, flow.prompt)
        flow.confirm()
        assertNull(flow.prompt, "the user chose to keep the part")

        flow.start()
        assertEquals(PermissionPrompt.UpgradeInSettings, flow.prompt)
    }

    @Test
    fun a_restriction_offers_only_a_way_out() {
        val system = FakeSystem(Restricted, silent(Restricted))
        val flow = flow(system)

        flow.start()
        assertEquals(PermissionPrompt.Restricted, flow.prompt)
        flow.confirm()

        assertNull(flow.prompt)
        assertEquals(1, system.asked)
        assertEquals(0, system.settingsOpened)
    }

    @Test
    fun what_is_granted_or_missing_needs_no_popup() {
        assertNull(promptAfter(NotDetermined, answered(Granted)))
        assertNull(promptAfter(Granted, silent(Granted)))
        assertNull(promptAfter(Unavailable, silent(Unavailable)))
        assertNull(promptAfter(Denied, silent(Denied)), "closed without a choice; the button asks again")
    }

    @Test
    fun dismissing_asks_for_nothing() {
        val system = FakeSystem(Denied)
        val flow = flow(system)

        flow.start()
        flow.dismiss()
        flow.confirm()

        assertNull(flow.prompt)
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
        assertEquals(listOf<PermissionStatus>(Granted), seen)
    }
}
