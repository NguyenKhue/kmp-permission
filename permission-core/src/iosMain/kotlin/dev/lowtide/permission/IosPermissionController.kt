package dev.lowtide.permission

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import platform.Foundation.NSBundle
import platform.Foundation.NSThread
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/**
 * The Info.plist as far as the controller cares: whether a usage key is declared.
 *
 * A one-method interface rather than a direct `NSBundle` read, so a unit test can say which keys
 * the app declares without an app bundle to put them in.
 */
internal fun interface InfoPlist {

    /** True when the app's Info.plist has a value for [key]. */
    fun has(key: String): Boolean

    companion object {

        /** The running app's own Info.plist. */
        val MainBundle: InfoPlist = InfoPlist { key ->
            NSBundle.mainBundle.objectForInfoDictionaryKey(key) != null
        }
    }
}

/**
 * Opens a page of the system Settings app: that of one permission, or this app's for null.
 *
 * The same one-method seam as [InfoPlist]: driving the real Settings app is not something a unit
 * test can assert on, but a fake can count that the controller asked for it.
 */
internal fun interface SettingsOpener {

    /** Opens [page], or the app's Settings page for null; returns before the switch happens. */
    fun open(page: String?)

    companion object {

        /**
         * The system Settings app, on the main queue.
         *
         * The one-argument `openURL` no longer does anything from iOS 18, and `canOpenURL` is
         * deprecated in iOS 27 in favour of trying the open, so this uses the three-argument
         * overload and lets it fail silently when Settings cannot present it.
         */
        @OptIn(ExperimentalForeignApi::class)
        val System: SettingsOpener = SettingsOpener { page ->
            dispatch_async(dispatch_get_main_queue()) {
                val url = NSURL.URLWithString(page ?: UIApplicationOpenSettingsURLString)
                if (url != null) {
                    UIApplication.sharedApplication.openURL(
                        url,
                        options = emptyMap<Any?, Any>(),
                        completionHandler = null,
                    )
                }
            }
        }
    }
}

/**
 * The iOS [PermissionController]: it keeps the platform-independent rules of a request and lets
 * each permission module's [IosPermissionHandler] talk to its own framework.
 *
 * The order in [request] is the design. The Info.plist check comes before anything else, because
 * prompting without a purpose string terminates the app. Then one request at a time, because iOS
 * shows at most one system alert at once and a second prompt while the first is up is lost. Then
 * the status is read before the prompt: a permission the user already answered returns as-is
 * instead of showing a prompt that some frameworks do not even call back from. Finally the status
 * is read again, because the prompt's Boolean is not the whole story.
 *
 * [mainDispatcher] is injected because the iOS test runner drives the controller from the main
 * thread; `Dispatchers.Main` there would wait for a run loop that never spins and deadlock.
 */
internal class IosPermissionController(
    private val infoPlist: InfoPlist = InfoPlist.MainBundle,
    private val settings: SettingsOpener = SettingsOpener.System,
    private val mainDispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
    private val clock: TimeSource = TimeSource.Monotonic,
) : PermissionController {

    private val mutex = Mutex()

    // The handlers read their frameworks on the main thread only; elsewhere the caller has to wait.
    override fun statusNow(permission: Permission): PermissionStatus? {
        val handler = handlerOf(permission)
        return if (NSThread.isMainThread) handler.statusNow() else null
    }

    override suspend fun status(permission: Permission): PermissionStatus =
        withContext(mainDispatcher) { handlerOf(permission).status() }

    override suspend fun request(permission: Permission): PermissionStatus = ask(permission).status

    override suspend fun ask(permission: Permission): PermissionAnswer {
        val handler = handlerOf(permission)
        requireUsageDescriptions(handler)

        return mutex.withLock {
            withContext(mainDispatcher) {
                val before = handler.status()
                val asked = clock.markNow()
                val canPrompt = handler.canPrompt(before)
                if (canPrompt) handler.prompt()
                // Who reads a prompt and keeps the part they gave has changed nothing, but taken their time.
                val isRead = canPrompt && asked.elapsedNow() >= READ_WITHIN
                val after = if (canPrompt) handler.status() else before
                val isAnswered = after != before
                // Still not determined is a prompt that was interrupted, not one that never came.
                PermissionAnswer(after, isAnswered, isShown = isAnswered || isRead || after == PermissionStatus.NotDetermined)
            }
        }
    }

    override suspend fun canAsk(permission: Permission): Boolean = withContext(mainDispatcher) {
        val handler = handlerOf(permission)
        handler.canPrompt(handler.status())
    }

    override fun openSettings(permission: Permission) {
        settings.open(handlerOf(permission).settingsUrl)
    }

    override fun openAppSettings() {
        settings.open(page = null)
    }

    /**
     * The permission's iOS handler, or a clear error when it was built for another platform or is
     * a custom permission that forgot one.
     */
    private fun handlerOf(permission: Permission): IosPermissionHandler =
        permission.handler as? IosPermissionHandler ?: throw IllegalStateException(
            "${permission::class.simpleName} is not usable on iOS: its handler is not an " +
                "IosPermissionHandler. Use a permission object from a permission-* module.",
        )

    /**
     * Fails when one of the handler's purpose strings is missing from Info.plist.
     *
     * iOS treats a prompt without its usage key as a crash, so the missing entry has to be named
     * before the framework is touched: a thrown `IllegalStateException` at the call site is far
     * easier to act on than a SIGKILL during a debug session.
     */
    private fun requireUsageDescriptions(handler: IosPermissionHandler) {
        val missing = handler.usageDescriptionKeys.firstOrNull { !infoPlist.has(it) } ?: return
        throw IllegalStateException(
            "$missing is not declared in Info.plist. Add <key>$missing</key> with a purpose " +
                "string: iOS terminates the app when a framework prompts without one, so the " +
                "app has to declare it before any request.",
        )
    }
}

/** Nobody reads a system prompt and answers it in less. */
private val READ_WITHIN: Duration = 0.7.seconds
