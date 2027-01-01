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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionController
import dev.lowtide.permission.PermissionFlow
import dev.lowtide.permission.PermissionPrompt
import dev.lowtide.permission.PermissionResult
import dev.lowtide.permission.PermissionStatus
import dev.lowtide.permission.alarm.AlarmPermission
import dev.lowtide.permission.biometrics.BiometricsPermission
import dev.lowtide.permission.bluetooth.BluetoothAdvertisePermission
import dev.lowtide.permission.bluetooth.BluetoothPermission
import dev.lowtide.permission.bodysensors.BodySensorsBackgroundPermission
import dev.lowtide.permission.bodysensors.BodySensorsPermission
import dev.lowtide.permission.calendar.CalendarPermission
import dev.lowtide.permission.calllog.CallLogPermission
import dev.lowtide.permission.calllog.WriteCallLogPermission
import dev.lowtide.permission.camera.CameraPermission
import dev.lowtide.permission.cellularplan.CellularPlanStatusPermission
import dev.lowtide.permission.compose.LocalPermissionController
import dev.lowtide.permission.compose.rememberPermissionFlow
import dev.lowtide.permission.contacts.ContactsPermission
import dev.lowtide.permission.contacts.GetAccountsPermission
import dev.lowtide.permission.criticalmessaging.CriticalMessagingPermission
import dev.lowtide.permission.finance.FinanceKitPermission
import dev.lowtide.permission.focus.FocusStatusPermission
import dev.lowtide.permission.gamecenter.GameCenterFriendsPermission
import dev.lowtide.permission.health.HealthBackgroundPermission
import dev.lowtide.permission.health.HealthDataType
import dev.lowtide.permission.health.HealthHistoryPermission
import dev.lowtide.permission.health.HealthPermission
import dev.lowtide.permission.homekit.HomeKitPermission
import dev.lowtide.permission.imagecapture.ImageCaptureContentsPermission
import dev.lowtide.permission.imagecapture.ImageCaptureControlPermission
import dev.lowtide.permission.localnetwork.LocalNetworkPermission
import dev.lowtide.permission.location.LocationAlwaysPermission
import dev.lowtide.permission.location.LocationPermission
import dev.lowtide.permission.location.PreciseLocationPermission
import dev.lowtide.permission.medialibrary.MediaLibraryPermission
import dev.lowtide.permission.microphone.MicrophonePermission
import dev.lowtide.permission.motion.MotionPermission
import dev.lowtide.permission.nearbywifi.NearbyWifiPermission
import dev.lowtide.permission.notifications.NotificationsPermission
import dev.lowtide.permission.personalvoice.PersonalVoicePermission
import dev.lowtide.permission.phone.AcceptHandoverPermission
import dev.lowtide.permission.phone.AddVoicemailPermission
import dev.lowtide.permission.phone.AnswerPhoneCallsPermission
import dev.lowtide.permission.phone.CallPhonePermission
import dev.lowtide.permission.phone.PhoneNumbersPermission
import dev.lowtide.permission.phone.PhoneStatePermission
import dev.lowtide.permission.phone.ProcessOutgoingCallsPermission
import dev.lowtide.permission.phone.UseSipPermission
import dev.lowtide.permission.photos.MediaLocationPermission
import dev.lowtide.permission.photos.PhotosAddOnlyPermission
import dev.lowtide.permission.photos.PhotosPermission
import dev.lowtide.permission.ranging.RangingPermission
import dev.lowtide.permission.ranging.UwbRangingPermission
import dev.lowtide.permission.reminders.RemindersPermission
import dev.lowtide.permission.safety.CrashDetectionPermission
import dev.lowtide.permission.screentime.ScreenTimeMember
import dev.lowtide.permission.screentime.ScreenTimePermission
import dev.lowtide.permission.sensorkit.SensorKitPermission
import dev.lowtide.permission.sensorkit.SensorKitSensor
import dev.lowtide.permission.siri.SiriPermission
import dev.lowtide.permission.sms.ReadCellBroadcastsPermission
import dev.lowtide.permission.sms.ReadSmsPermission
import dev.lowtide.permission.sms.ReceiveMmsPermission
import dev.lowtide.permission.sms.ReceiveSmsPermission
import dev.lowtide.permission.sms.ReceiveWapPushPermission
import dev.lowtide.permission.sms.SendSmsPermission
import dev.lowtide.permission.speech.SpeechPermission
import dev.lowtide.permission.storage.WriteExternalStoragePermission
import dev.lowtide.permission.tracking.TrackingPermission
import dev.lowtide.permission.trustinsights.TrustInsightsOperationCategory
import dev.lowtide.permission.trustinsights.TrustInsightsPermission
import dev.lowtide.permission.wallet.WalletBackgroundPassesPermission
import dev.lowtide.permission.wifisharing.WifiNetworkSharingPermission
import dev.lowtide.permission.workout.WorkoutSchedulerPermission
import kotlinx.coroutines.launch

// The parameterised permissions keep one instance in a top-level val: the classes compare by
// value, but a new instance per composition would still build a new handler each time.
private val preciseLocationPermission = PreciseLocationPermission(purposeKey = "SampleNavigation")
private val healthPermission = HealthPermission(
    read = setOf(HealthDataType.Steps, HealthDataType.HeartRate),
    write = setOf(HealthDataType.Steps),
)
private val sensorKitPermission = SensorKitPermission(
    sensors = setOf(SensorKitSensor.AmbientLightSensor),
)
private val cellularPlanStatusPermission = CellularPlanStatusPermission(phoneNumber = "+15555550123")
private val screenTimePermission = ScreenTimePermission(member = ScreenTimeMember.Individual)
private val criticalMessagingPermission =
    CriticalMessagingPermission(recipients = listOf("+15555550123"))
private val trustInsightsPermission =
    TrustInsightsPermission(operationCategory = TrustInsightsOperationCategory.Other)

/** Every permission object the library publishes, in the order the screen lists them. */
internal val samplePermissions: List<Permission> = listOf(
    CameraPermission,
    MicrophonePermission,
    NotificationsPermission,
    LocationPermission,
    LocationAlwaysPermission,
    preciseLocationPermission,
    PhotosPermission,
    PhotosAddOnlyPermission,
    MediaLocationPermission,
    ContactsPermission,
    GetAccountsPermission,
    CalendarPermission,
    RemindersPermission,
    BluetoothPermission,
    BluetoothAdvertisePermission,
    MotionPermission,
    MediaLibraryPermission,
    SpeechPermission,
    TrackingPermission,
    PhoneStatePermission,
    PhoneNumbersPermission,
    CallPhonePermission,
    AnswerPhoneCallsPermission,
    UseSipPermission,
    AcceptHandoverPermission,
    AddVoicemailPermission,
    ProcessOutgoingCallsPermission,
    SendSmsPermission,
    ReadSmsPermission,
    ReceiveSmsPermission,
    ReceiveMmsPermission,
    ReceiveWapPushPermission,
    ReadCellBroadcastsPermission,
    CallLogPermission,
    WriteCallLogPermission,
    BodySensorsPermission,
    BodySensorsBackgroundPermission,
    healthPermission,
    HealthBackgroundPermission,
    HealthHistoryPermission,
    NearbyWifiPermission,
    SiriPermission,
    FocusStatusPermission,
    HomeKitPermission,
    WriteExternalStoragePermission,
    RangingPermission,
    UwbRangingPermission,
    LocalNetworkPermission,
    BiometricsPermission,
    PersonalVoicePermission,
    GameCenterFriendsPermission,
    ImageCaptureContentsPermission,
    ImageCaptureControlPermission,
    WalletBackgroundPassesPermission,
    sensorKitPermission,
    CrashDetectionPermission,
    cellularPlanStatusPermission,
    AlarmPermission,
    WorkoutSchedulerPermission,
    FinanceKitPermission,
    screenTimePermission,
    criticalMessagingPermission,
    trustInsightsPermission,
    WifiNetworkSharingPermission,
)

/**
 * The name shown for [permission]. The permissions are plain objects in their own modules, not enum
 * entries, so they have no `name` of their own. The labels are unique: the list uses them as keys.
 */
private fun Permission.label(): String = when (this) {
    CameraPermission -> "Camera"
    MicrophonePermission -> "Microphone"
    NotificationsPermission -> "Notifications"
    LocationPermission -> "Location"
    LocationAlwaysPermission -> "Location (Always)"
    preciseLocationPermission -> "Location (precise)"
    PhotosPermission -> "Photos"
    PhotosAddOnlyPermission -> "Photos (add only)"
    MediaLocationPermission -> "Photo location"
    ContactsPermission -> "Contacts"
    GetAccountsPermission -> "Accounts"
    CalendarPermission -> "Calendar"
    RemindersPermission -> "Reminders"
    BluetoothPermission -> "Bluetooth"
    BluetoothAdvertisePermission -> "Bluetooth advertise"
    MotionPermission -> "Motion"
    MediaLibraryPermission -> "Media library"
    SpeechPermission -> "Speech"
    TrackingPermission -> "Tracking"
    PhoneStatePermission -> "Phone state"
    PhoneNumbersPermission -> "Phone numbers"
    CallPhonePermission -> "Call phone"
    AnswerPhoneCallsPermission -> "Answer calls"
    UseSipPermission -> "Use SIP"
    AcceptHandoverPermission -> "Accept call handover"
    AddVoicemailPermission -> "Add voicemail"
    ProcessOutgoingCallsPermission -> "Process outgoing calls"
    SendSmsPermission -> "Send SMS"
    ReadSmsPermission -> "Read SMS"
    ReceiveSmsPermission -> "Receive SMS"
    ReceiveMmsPermission -> "Receive MMS"
    ReceiveWapPushPermission -> "Receive WAP push"
    ReadCellBroadcastsPermission -> "Cell broadcasts"
    CallLogPermission -> "Call log"
    WriteCallLogPermission -> "Write call log"
    BodySensorsPermission -> "Body sensors"
    BodySensorsBackgroundPermission -> "Body sensors (background)"
    healthPermission -> "Health"
    HealthBackgroundPermission -> "Health (background)"
    HealthHistoryPermission -> "Health (history)"
    NearbyWifiPermission -> "Nearby Wi-Fi"
    SiriPermission -> "Siri"
    FocusStatusPermission -> "Focus status"
    HomeKitPermission -> "HomeKit"
    WriteExternalStoragePermission -> "External storage (write)"
    RangingPermission -> "Ranging"
    UwbRangingPermission -> "UWB ranging"
    LocalNetworkPermission -> "Local network"
    BiometricsPermission -> "Biometrics"
    PersonalVoicePermission -> "Personal voice"
    GameCenterFriendsPermission -> "Game Center friends"
    ImageCaptureContentsPermission -> "Image Capture (contents)"
    ImageCaptureControlPermission -> "Image Capture (control)"
    WalletBackgroundPassesPermission -> "Wallet background passes"
    sensorKitPermission -> "SensorKit"
    CrashDetectionPermission -> "Crash detection"
    cellularPlanStatusPermission -> "Cellular plan status"
    AlarmPermission -> "Alarm"
    WorkoutSchedulerPermission -> "Workout scheduler"
    FinanceKitPermission -> "FinanceKit"
    screenTimePermission -> "Screen Time"
    criticalMessagingPermission -> "Critical messaging"
    trustInsightsPermission -> "Trust insights"
    WifiNetworkSharingPermission -> "Wi-Fi sharing"
    else -> "Permission"
}

/**
 * The whole sample UI, over [controller].
 *
 * Provides [LocalPermissionController] once at the root, the way a host app does. The host picks the
 * implementation: Android installs the real one from its `Application` and passes it in, and iOS
 * passes `PermissionsIos.controller`. [FakePermissionController] stays as an example of a
 * controller a test or a preview can substitute.
 */
@Composable
public fun SampleApp(controller: PermissionController) {
    val colors = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
    MaterialTheme(colorScheme = colors) {
        CompositionLocalProvider(LocalPermissionController provides controller) {
            SampleScreen(controller)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SampleScreen(controller: PermissionController) {
    // Read through the CompositionLocal, as a library screen would.
    val provided = checkNotNull(LocalPermissionController.current) { "No PermissionController provided" }
    val fake = controller as? FakePermissionController
    // status() is a suspend read, not a flow: re-read after every action on this screen.
    var readTick by remember { mutableIntStateOf(0) }
    var lastResult by remember { mutableStateOf("—") }
    var usesSheet by remember { mutableStateOf(false) }
    var explainsFirst by remember { mutableStateOf(false) }
    // The user may change a permission in Settings while the app is in the background, so read
    // again each time the app comes back to the foreground.
    LifecycleResumeEffect(Unit) {
        readTick++
        onPauseOrDispose { }
    }
    val answerAllowState = if (fake != null) fake.answerAllow.collectAsState() else null
    val answerAllow = answerAllowState?.value == true

    Scaffold(topBar = { TopAppBar(title = { Text("permission sample") }) }) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // The fake's own switches only make sense when the fake is the controller on screen.
            if (fake != null) {
                item {
                    Section("Fake controller") {
                        SwitchLine("System prompt answers \"Allow\"", answerAllow) { fake.answerAllow.value = it }
                        Text("last: $lastResult", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                provided.openAppSettings()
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
            }
            item {
                Section("The app's own popup") {
                    SwitchLine("Bottom sheet instead of a dialog", usesSheet) { usesSheet = it }
                    SwitchLine("Explain before the first system prompt", explainsFirst) { explainsFirst = it }
                }
            }
            // One feature that needs two permissions, then each permission by itself.
            items(listOf(listOf(CameraPermission, MicrophonePermission)) + samplePermissions.map(::listOf), key = { it.label() }) { permissions ->
                PermissionRow(
                    permissions = permissions,
                    controller = provided,
                    readTick = readTick,
                    usesSheet = usesSheet,
                    explainsFirst = explainsFirst,
                    onResult = { result ->
                        lastResult = "${permissions.label()} → ${result.status}, ${result.end}"
                        readTick++
                    },
                    onOpenSettings = {
                        provided.openSettings(it)
                        lastResult = "openSettings(${it.label()})"
                        // The real controller re-reads on resume; the fake changes at once.
                        readTick++
                    },
                )
            }
        }
    }
}

@Composable
private fun PermissionRow(
    permissions: List<Permission>,
    controller: PermissionController,
    readTick: Int,
    usesSheet: Boolean,
    explainsFirst: Boolean,
    onResult: (PermissionResult) -> Unit,
    onOpenSettings: (List<Permission>) -> Unit,
) {
    // The first frame already has the status; null only where iOS has to be waited for.
    var statuses by remember { mutableStateOf(permissions.map { controller.statusNow(it) }) }
    LaunchedEffect(permissions, readTick) { statuses = permissions.map { controller.status(it) } }
    val flow = rememberPermissionFlow(permissions, controller, explainsFirst, onOpenSettings, onResult)
    // Back from Settings it goes on by itself; at any other time this does nothing.
    LifecycleResumeEffect(flow) {
        flow.resume()
        onPauseOrDispose {}
    }
    val shown by flow.prompt.collectAsState()
    shown?.let { prompt ->
        // Each prompt has a popup of its own: a sheet that was hidden would keep the next one hidden.
        key(prompt) {
            if (usesSheet) PermissionSheet(flow, prompt) else PermissionDialog(flow, prompt)
        }
    }

    Section(permissions.label()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                statuses.forEach { StatusLines(it) }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Button(onClick = flow::start, enabled = statuses.any { it?.isGranted == false }) { Text("Request") }
                // Only Settings can change these: the system no longer shows a prompt for them.
                if (statuses.any { it.needsSettings() }) {
                    OutlinedButton(onClick = { onOpenSettings(permissions) }) { Text("Settings") }
                }
            }
        }
    }
}

/*
 * The sample's own look and words for what PermissionFlow wants to say, once as a dialog and once
 * as a bottom sheet. A real app picks one, writes why *it* needs the permission, and uses its own
 * style; nothing here comes from the library.
 */

private fun List<Permission>.label(): String = joinToString(" and ") { it.label() }

private fun PermissionPrompt.text(label: String = permissions.label()): String = when (kind) {
    PermissionPrompt.Kind.Rationale -> "The sample needs $label to show what granting it looks like."
    PermissionPrompt.Kind.Upgrade -> "You allowed a part of $label. The sample works better with all of it."
    PermissionPrompt.Kind.UpgradeInSettings -> "You allowed a part of $label. The rest is in Settings."
    PermissionPrompt.Kind.Settings -> "The sample needs $label to show what granting it looks like. Turn it on in Settings."
    PermissionPrompt.Kind.Restricted -> "Whoever manages this device has blocked $label."
}

private fun PermissionPrompt.Action.text(): String = when (this) {
    PermissionPrompt.Action.Ask -> "Continue"
    PermissionPrompt.Action.OpenSettings -> "Open Settings"
    PermissionPrompt.Action.None -> "OK"
}

@Composable
private fun PermissionDialog(flow: PermissionFlow, prompt: PermissionPrompt) {
    AlertDialog(
        onDismissRequest = flow::dismiss,
        title = { Text("${prompt.permissions.label()} access") },
        text = { Text(prompt.text()) },
        confirmButton = { TextButton(onClick = flow::confirm) { Text(prompt.action.text()) } },
        dismissButton = {
            if (prompt.action != PermissionPrompt.Action.None) {
                TextButton(onClick = flow::dismiss) { Text("Not now") }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PermissionSheet(flow: PermissionFlow, prompt: PermissionPrompt) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    // The sheet slides away before the system prompt or Settings comes.
    fun leave(then: () -> Unit) {
        scope.launch { sheet.hide() }.invokeOnCompletion { if (it == null) then() }
    }
    ModalBottomSheet(onDismissRequest = flow::dismiss, sheetState = sheet) {
        Column(
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("${prompt.permissions.label()} access", style = MaterialTheme.typography.headlineSmall)
            Text(prompt.text())
            Button(onClick = { leave(flow::confirm) }, Modifier.fillMaxWidth()) { Text(prompt.action.text()) }
            if (prompt.action != PermissionPrompt.Action.None) {
                TextButton(onClick = { leave(flow::dismiss) }, Modifier.fillMaxWidth()) { Text("Not now") }
            }
        }
    }
}

@Composable
private fun SwitchLine(text: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** Whether the user has to go to Settings to grant more than [this] status gives. */
private fun PermissionStatus?.needsSettings(): Boolean =
    this == PermissionStatus.PermanentlyDenied || this is PermissionStatus.Limited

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
