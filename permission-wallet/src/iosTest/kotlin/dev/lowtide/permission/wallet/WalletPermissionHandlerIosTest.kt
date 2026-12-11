package dev.lowtide.permission.wallet

import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import platform.PassKit.PKPassLibraryAuthorizationStatusAuthorized
import platform.PassKit.PKPassLibraryAuthorizationStatusDenied
import platform.PassKit.PKPassLibraryAuthorizationStatusNotDetermined
import platform.PassKit.PKPassLibraryAuthorizationStatusRestricted

/** The Wallet capability mapping, without a pass library. */
class WalletPermissionHandlerIosTest {

    @Test
    fun not_determined_reads_not_determined() = assertEquals(
        PermissionStatus.NotDetermined,
        walletBackgroundPassesStatusOf(PKPassLibraryAuthorizationStatusNotDetermined),
    )

    @Test
    fun denied_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        walletBackgroundPassesStatusOf(PKPassLibraryAuthorizationStatusDenied),
    )

    @Test
    fun restricted_reads_restricted() = assertEquals(
        PermissionStatus.Restricted,
        walletBackgroundPassesStatusOf(PKPassLibraryAuthorizationStatusRestricted),
    )

    @Test
    fun authorized_reads_granted() = assertEquals(
        PermissionStatus.Granted,
        walletBackgroundPassesStatusOf(PKPassLibraryAuthorizationStatusAuthorized),
    )

    @Test
    fun an_unknown_status_is_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        walletBackgroundPassesStatusOf(99L),
    )
}
