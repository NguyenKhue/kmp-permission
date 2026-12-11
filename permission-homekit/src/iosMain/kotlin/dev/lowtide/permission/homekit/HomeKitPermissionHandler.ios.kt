@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.homekit

import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import platform.Foundation.NSLog
import platform.Foundation.NSUserDefaults
import platform.HomeKit.HMHomeManager
import platform.HomeKit.HMHomeManagerAuthorizationStatus
import platform.HomeKit.HMHomeManagerAuthorizationStatusAuthorized
import platform.HomeKit.HMHomeManagerAuthorizationStatusDetermined
import platform.HomeKit.HMHomeManagerAuthorizationStatusRestricted
import platform.HomeKit.HMHomeManagerDelegateProtocol
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.coroutines.resume

/**
 * The `NSUserDefaults` key that records that this app has shown HomeKit's prompt once.
 *
 * Creating an `HMHomeManager` is what makes iOS show the prompt, so the date of that first creation
 * is the only thing that tells [HomeKitIosHandler.status] whether it may read HomeKit at all.
 */
private const val ASKED_KEY = "dev.lowtide.permission.homekit.asked"

/** How long [HomeKitIosHandler.status] waits for a manager that already exists to report. */
private val STATUS_TIMEOUT = 2.seconds

/**
 * Maps HomeKit's authorization bitmask to the library's seven statuses.
 *
 * The Objective-C type is `NS_OPTIONS(NSUInteger, HMHomeManagerAuthorizationStatus)`, so the raw
 * value is a [ULong] of `HMHomeManagerAuthorizationStatusDetermined`, `…Restricted` and
 * `…Authorized` bits. `authorized` wins over `restricted`, because HomeKit reports the authorized
 * bit for a grant and a restricted app can never have it; a determined status without `authorized`
 * is a refusal only Settings could change. A bitmask without `determined` is an answer the OS has
 * not given yet, so it reads [PermissionStatus.NotDetermined]. An extra bit this version does not
 * know is logged: it can only come from a newer iOS, and without `determined` it is not an answer.
 */
internal fun homeKitStatusOf(rawBitmask: ULong): PermissionStatus = when {
    (rawBitmask and HMHomeManagerAuthorizationStatusAuthorized) != 0UL -> PermissionStatus.Granted
    (rawBitmask and HMHomeManagerAuthorizationStatusRestricted) != 0UL ->
        PermissionStatus.Restricted
    (rawBitmask and HMHomeManagerAuthorizationStatusDetermined) != 0UL ->
        PermissionStatus.PermanentlyDenied
    else -> {
        // `HMHomeManagerAuthorizationStatus` starts at 1, so a non-zero bitmask here is a bit this
        // SDK does not know. It cannot carry a decision without `determined`, so it is not an
        // answer; the log line exists to diagnose the day it happens.
        if (rawBitmask != 0UL) {
            NSLog(
                "kmp-permission: unknown HMHomeManagerAuthorizationStatus $rawBitmask, " +
                    "reading it as not determined",
            )
        }
        PermissionStatus.NotDetermined
    }
}

/**
 * HomeKit on iOS: `HMHomeManager.authorizationStatus`, prompted by creating a manager.
 *
 * HomeKit has no request API. Apple's own note is that the prompt appears "typically when you
 * create a `HMHomeManager` instance", so [status] must not create one before this app has asked:
 * doing so would show the prompt as a side effect of a status read. The handler therefore records
 * the ask in [ASKED_KEY] just before [prompt] creates the manager, and reads
 * [PermissionStatus.NotDetermined] without touching HomeKit until that flag is set.
 *
 * Once asked, one manager is created and reused for the life of the process, with its delegate held
 * strongly here — `HMHomeManager.delegate` is weak. A fresh manager answers through
 * `homeManager:didUpdateAuthorizationStatus:` (Objective-C) or `homeManagerDidUpdateHomes:`; the
 * handler waits for either, with a [STATUS_TIMEOUT] cap in [status] and no cap in [prompt], where
 * the prompt is up and only the user's answer ends it. The status is re-read from the manager
 * afterwards, never guessed from the callback's argument.
 *
 * The manager and delegate are only touched on the main thread: [status] and [prompt] are called
 * there, and the delegate hops back to the main queue before signalling.
 */
internal class HomeKitIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = listOf("NSHomeKitUsageDescription")

    // Written on the main thread only: status() and prompt() run there, and the delegate hops back.
    private var manager: HMHomeManager? = null
    private var delegate: HomeKitManagerDelegate? = null

    // Every status() or prompt() waiting for the delegate. A list, not one slot: a status() read
    // while the prompt is on screen also waits, and must not replace the prompt's continuation.
    private val waiters = mutableListOf<CancellableContinuation<Unit>>()

    override suspend fun status(): PermissionStatus {
        // Creating the manager is what shows the prompt, so a process that never asked must not
        // make one just to read the status.
        if (!hasAsked()) return PermissionStatus.NotDetermined

        val current = manager ?: createManager()
        val status = homeKitStatusOf(current.authorizationStatus)
        if (status != PermissionStatus.NotDetermined) return status

        // The manager was created here, so HomeKit will report its first update; two seconds
        // covers a loaded device without ever hanging a status read.
        awaitUpdate(timeout = STATUS_TIMEOUT)
        return homeKitStatusOf(current.authorizationStatus)
    }

    override suspend fun prompt() {
        // Marked before the manager exists: a status() that races this call reads "asked" and
        // reuses the manager instead of reporting NotDetermined and never prompting.
        NSUserDefaults.standardUserDefaults.setBool(true, forKey = ASKED_KEY)

        val current = manager ?: createManager()
        // HomeKit has already been answered — the app made its own manager earlier, or a previous
        // prompt was answered — so there is nothing left to wait for and nothing to show.
        if (homeKitStatusOf(current.authorizationStatus) != PermissionStatus.NotDetermined) return

        // No timeout: the prompt is on screen and the user has not answered yet. The wait ends on
        // the first delegate update even when it carries no decision, so prompt() never returns a
        // meaningless status.
        awaitUpdate(timeout = null)
    }

    /** Creates the one manager this handler keeps, with a delegate the manager cannot outlive. */
    private fun createManager(): HMHomeManager {
        manager?.let { return it }

        val created = HMHomeManager()
        // The manager holds its delegate weakly, so the handler keeps it for as long as it keeps
        // the manager.
        val strongDelegate = HomeKitManagerDelegate { onManagerUpdate() }
        created.delegate = strongDelegate
        manager = created
        delegate = strongDelegate
        return created
    }

    /** Suspends until the delegate signals an update, or until [timeout] passes when it is set. */
    private suspend fun awaitUpdate(timeout: Duration?) {
        if (timeout == null) {
            awaitSignal()
        } else {
            withTimeoutOrNull(timeout) { awaitSignal() }
        }
    }

    private suspend fun awaitSignal() {
        suspendCancellableCoroutine<Unit> { continuation ->
            waiters += continuation
            // Cancellation runs on the main thread here: the handler is only called there.
            continuation.invokeOnCancellation { waiters -= continuation }
        }
    }

    /** The delegate's signal; called on the main queue, after the callback hopped there. */
    private fun onManagerUpdate() {
        val waiting = waiters.toList()
        waiters.clear()
        waiting.forEach { if (it.isActive) it.resume(Unit) }
    }

    private fun hasAsked(): Boolean = NSUserDefaults.standardUserDefaults.boolForKey(ASKED_KEY)
}

/**
 * The home manager delegate: either update it reports can mean the authorization has changed.
 *
 * HomeKit calls its delegate on the queue the manager was created on — the main queue here — but
 * the hop is explicit so the handler's fields are only touched from the main thread, even if a
 * future SDK delivers the callback elsewhere. Either method signals, because the authorization
 * one is the direct answer and `homeManagerDidUpdateHomes:` is what a manager without a
 * determined status reports instead.
 */
internal class HomeKitManagerDelegate(
    private val onUpdate: () -> Unit,
) : NSObject(), HMHomeManagerDelegateProtocol {

    // Objective-C: -homeManagerDidUpdateHomes:
    override fun homeManagerDidUpdateHomes(manager: HMHomeManager) {
        dispatch_async(dispatch_get_main_queue()) { onUpdate() }
    }

    // Objective-C: -homeManager:didUpdateAuthorizationStatus:
    override fun homeManager(
        manager: HMHomeManager,
        didUpdateAuthorizationStatus: HMHomeManagerAuthorizationStatus,
    ) {
        dispatch_async(dispatch_get_main_queue()) { onUpdate() }
    }
}

internal actual fun homeKitHandler(): PermissionHandler = HomeKitIosHandler()
