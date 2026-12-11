package dev.lowtide.permission.gamecenter

import dev.lowtide.permission.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import platform.GameKit.GKFriendsAuthorizationStatusAuthorized
import platform.GameKit.GKFriendsAuthorizationStatusDenied
import platform.GameKit.GKFriendsAuthorizationStatusNotDetermined
import platform.GameKit.GKFriendsAuthorizationStatusRestricted

/** The Game Center friends mapping, without a signed-in player. */
class GameCenterFriendsPermissionHandlerIosTest {

    @Test
    fun not_determined_reads_not_determined() = assertEquals(
        PermissionStatus.NotDetermined,
        gameCenterFriendsStatusOf(GKFriendsAuthorizationStatusNotDetermined),
    )

    @Test
    fun restricted_reads_restricted() = assertEquals(
        PermissionStatus.Restricted,
        gameCenterFriendsStatusOf(GKFriendsAuthorizationStatusRestricted),
    )

    @Test
    fun denied_reads_permanently_denied() = assertEquals(
        PermissionStatus.PermanentlyDenied,
        gameCenterFriendsStatusOf(GKFriendsAuthorizationStatusDenied),
    )

    @Test
    fun authorized_reads_granted() = assertEquals(
        PermissionStatus.Granted,
        gameCenterFriendsStatusOf(GKFriendsAuthorizationStatusAuthorized),
    )
}
