package dev.lowtide.permission.personalvoice

import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import platform.AVFAudio.AVSpeechSynthesisPersonalVoiceAuthorizationStatus.AVSpeechSynthesisPersonalVoiceAuthorizationStatusAuthorized
import platform.AVFAudio.AVSpeechSynthesisPersonalVoiceAuthorizationStatus.AVSpeechSynthesisPersonalVoiceAuthorizationStatusDenied
import platform.AVFAudio.AVSpeechSynthesisPersonalVoiceAuthorizationStatus.AVSpeechSynthesisPersonalVoiceAuthorizationStatusNotDetermined
import platform.AVFAudio.AVSpeechSynthesisPersonalVoiceAuthorizationStatus.AVSpeechSynthesisPersonalVoiceAuthorizationStatusUnsupported

/** The Personal Voice mapping, without a synthesizer. */
class PersonalVoicePermissionHandlerIosTest {

    @Test
    fun not_determined_reads_not_determined() = assertEquals(
        PermissionStatus.NotDetermined,
        personalVoiceStatusOf(AVSpeechSynthesisPersonalVoiceAuthorizationStatusNotDetermined),
    )

    @Test
    fun denied_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        personalVoiceStatusOf(AVSpeechSynthesisPersonalVoiceAuthorizationStatusDenied),
    )

    @Test
    fun unsupported_reads_unavailable() = assertEquals(
        PermissionStatus.Unavailable,
        personalVoiceStatusOf(AVSpeechSynthesisPersonalVoiceAuthorizationStatusUnsupported),
    )

    @Test
    fun authorized_reads_granted() = assertEquals(
        PermissionStatus.Granted,
        personalVoiceStatusOf(AVSpeechSynthesisPersonalVoiceAuthorizationStatusAuthorized),
    )
}
