package dev.lowtide.permission.microphone

import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import platform.AVFAudio.AVAudioApplicationRecordPermissionDenied
import platform.AVFAudio.AVAudioApplicationRecordPermissionGranted
import platform.AVFAudio.AVAudioApplicationRecordPermissionUndetermined

/** The AVAudioApplication mapping and the prompt rule of the microphone handler, without a mic. */
class MicrophonePermissionHandlerIosTest {

    @Test
    fun undetermined_reads_not_determined() = assertEquals(
        PermissionStatus.NotDetermined,
        microphoneStatusOf(AVAudioApplicationRecordPermissionUndetermined),
    )

    @Test
    fun denied_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        microphoneStatusOf(AVAudioApplicationRecordPermissionDenied),
    )

    @Test
    fun granted_reads_granted() = assertEquals(
        PermissionStatus.Granted,
        microphoneStatusOf(AVAudioApplicationRecordPermissionGranted),
    )

    @Test
    fun unknown_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        microphoneStatusOf(99L),
    )

    @Test
    fun can_prompt_only_when_not_determined() {
        val handler = MicrophoneIosHandler()

        assertTrue(handler.canPrompt(PermissionStatus.NotDetermined))
        assertFalse(handler.canPrompt(PermissionStatus.Granted))
        assertFalse(handler.canPrompt(PermissionStatus.PermanentlyDenied))
    }
}
