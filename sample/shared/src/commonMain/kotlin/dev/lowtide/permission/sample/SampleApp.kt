package dev.lowtide.permission.sample

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionController
import dev.lowtide.permission.PermissionStatus
import dev.lowtide.permission.compose.LocalPermissionController
import kotlinx.coroutines.launch

/**
 * The whole sample UI. Provides [LocalPermissionController] once at the root, the way a host
 * app does; until the library has platform code, the controller is [FakePermissionController].
 */
@Composable
public fun SampleApp() {
    val colors = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
    val fake = remember { FakePermissionController() }
    MaterialTheme(colorScheme = colors) {
        CompositionLocalProvider(LocalPermissionController provides fake) {
            SampleScreen(fake)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SampleScreen(fake: FakePermissionController) {
    // Read through the CompositionLocal, as a library screen would: only the fake's own
    // switches below reach for [fake] directly.
    val controller = checkNotNull(LocalPermissionController.current) { "No PermissionController provided" }
    val scope = rememberCoroutineScope()
    // status() is a suspend read, not a flow: re-read after every action on this screen.
    var readTick by remember { mutableIntStateOf(0) }
    var lastResult by remember { mutableStateOf("—") }
    val answerAllow by fake.answerAllow.collectAsState()

    Scaffold(topBar = { TopAppBar(title = { Text("permission sample") }) }) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Section("Fake controller") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("System prompt answers \"Allow\"", Modifier.weight(1f))
                        Switch(checked = answerAllow, onCheckedChange = { fake.answerAllow.value = it })
                    }
                    Text("last: $lastResult", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            controller.openAppSettings()
                            lastResult = "openAppSettings (fake: everything turned on)"
                            readTick++
                        }) { Text("Open Settings") }
                        OutlinedButton(onClick = {
                            fake.reset()
                            lastResult = "reset"
                            readTick++
                        }) { Text("Reset") }
                    }
                }
            }
            items(Permission.entries, key = { it.name }) { permission ->
                PermissionRow(
                    permission = permission,
                    controller = controller,
                    readTick = readTick,
                    onRequest = {
                        lastResult = "request($permission)…"
                        scope.launch {
                            lastResult = "request($permission) → ${controller.request(permission)}"
                            readTick++
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun PermissionRow(
    permission: Permission,
    controller: PermissionController,
    readTick: Int,
    onRequest: () -> Unit,
) {
    var status by remember { mutableStateOf<PermissionStatus?>(null) }
    LaunchedEffect(permission, readTick) { status = controller.status(permission) }

    Section(permission.name) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                StatusLines(status)
            }
            Button(onClick = onRequest, enabled = status?.isGranted == false) { Text("Request") }
        }
    }
}

@Composable
private fun StatusLines(status: PermissionStatus?) {
    Text("status: ${status ?: "…"}")
    Text(
        "isGranted: ${status?.isGranted ?: "…"}",
        style = MaterialTheme.typography.bodySmall,
    )
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}
