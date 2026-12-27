package dev.lowtide.permission.compose

import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionAnswer
import dev.lowtide.permission.PermissionController
import dev.lowtide.permission.PermissionFlow
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi
import dev.lowtide.permission.PermissionPrompt
import dev.lowtide.permission.PermissionResult
import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private object TestPermission : Permission {
    @PermissionModuleApi
    override val handler: PermissionHandler get() = error("the fake controller needs none")
}

private object GrantedPermission : Permission by TestPermission
private object BlockedPermission : Permission by TestPermission

/** A system that gives [answer] when it is asked. */
private class FakeSystem(
    private var status: PermissionStatus,
    private val answer: PermissionAnswer? = null,
) : PermissionController {
    var asked = 0

    override suspend fun status(permission: Permission): PermissionStatus =
        when (permission) {
            GrantedPermission -> PermissionStatus.Granted
            BlockedPermission -> PermissionStatus.PermanentlyDenied
            else -> status
        }

    override suspend fun request(permission: Permission): PermissionStatus = ask(permission).status

    override suspend fun ask(permission: Permission): PermissionAnswer {
        asked++
        return checkNotNull(answer).also { status = it.status }
    }

    override fun openAppSettings() = error("nothing here leads there")
}

/** Runs on both platforms: concrete subclasses live in androidHostTest and iosTest. */
@OptIn(ExperimentalTestApi::class)
abstract class RememberPermissionFlowTestCases {

    @Test
    fun the_apps_own_popup_leads_to_the_answer() = runComposeUiTest {
        val system = FakeSystem(PermissionStatus.Denied, PermissionAnswer(PermissionStatus.Granted, isAnswered = true))
        val results = mutableListOf<PermissionResult>()
        setContent {
            CompositionLocalProvider(LocalPermissionController provides system) {
                val flow = rememberPermissionFlow(TestPermission) { results += it }
                BasicText("start", Modifier.clickable(onClick = flow::start))
                val prompt by flow.prompt.collectAsState()
                prompt?.let { BasicText("popup ${it.kind}", Modifier.clickable(onClick = flow::confirm)) }
            }
        }

        onNodeWithText("start").performClick()
        onNodeWithText("popup Rationale").performClick()

        onNodeWithText("popup Rationale").assertDoesNotExist()
        assertEquals(listOf(PermissionResult(mapOf(TestPermission to PermissionStatus.Granted), PermissionResult.End.Answered)), results)
    }

    @Test
    fun the_apps_own_popup_can_come_before_the_first_system_prompt() = runComposeUiTest {
        val system = FakeSystem(PermissionStatus.NotDetermined)
        setContent {
            val flow = rememberPermissionFlow(TestPermission, system, explainFirst = true)
            BasicText("start", Modifier.clickable(onClick = flow::start))
            val prompt by flow.prompt.collectAsState()
            prompt?.let { BasicText("popup ${it.kind}") }
        }

        onNodeWithText("start").performClick()

        onNodeWithText("popup Rationale").assertExists()
        assertEquals(0, system.asked)
    }

    @Test
    fun an_open_popup_survives_a_new_screen() = runComposeUiTest {
        var registry by mutableStateOf(SaveableStateRegistry(null) { true })
        var isShown by mutableStateOf(true)
        lateinit var flow: PermissionFlow
        val system = FakeSystem(PermissionStatus.Denied)
        val results = mutableListOf<PermissionResult>()
        setContent {
            CompositionLocalProvider(LocalSaveableStateRegistry provides registry) {
                if (isShown) flow = rememberPermissionFlow(listOf(GrantedPermission, BlockedPermission, TestPermission), system) { results += it }
            }
        }
        waitForIdle()
        val first = flow
        first.start()
        waitForIdle()

        val saved = registry.performSave()
        isShown = false
        waitForIdle()
        registry = SaveableStateRegistry(saved) { true }
        isShown = true
        waitForIdle()

        assertEquals(PermissionPrompt(PermissionPrompt.Kind.Rationale, listOf(TestPermission), waiting = listOf(BlockedPermission)), flow.prompt.value)
        flow.dismiss()
        assertNull(flow.prompt.value)
        assertEquals(PermissionPrompt.Kind.Rationale, first.prompt.value?.kind, "it is a new flow, not the old one")
        waitForIdle()
        val statuses = mapOf(
            GrantedPermission to PermissionStatus.Granted,
            BlockedPermission to PermissionStatus.PermanentlyDenied,
            TestPermission to PermissionStatus.Denied,
        )
        assertEquals(listOf(PermissionResult(statuses, PermissionResult.End.Dismissed)), results)
    }
}
