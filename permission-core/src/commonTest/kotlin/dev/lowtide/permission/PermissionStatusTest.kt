package dev.lowtide.permission

import kotlin.test.Test
import kotlin.test.assertEquals

class PermissionStatusTest {

    @Test
    fun only_granted_counts_as_granted() {
        assertEquals(listOf(PermissionStatus.Granted), PermissionStatus.entries.filter { it.isGranted })
    }
}
