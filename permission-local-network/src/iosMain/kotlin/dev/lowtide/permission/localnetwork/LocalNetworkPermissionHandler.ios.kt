@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.localnetwork

import kotlinx.cinterop.cValue
import dev.lowtide.permission.IosPermissionHandler
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionStatus
import kotlin.time.Duration.Companion.seconds
import kotlinx.cinterop.toKString
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import platform.Foundation.NSBundle
import platform.Foundation.NSLog
import platform.Foundation.NSOperatingSystemVersion
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSUUID
import platform.Foundation.NSUserDefaults
import platform.Network.nw_advertise_descriptor_create_bonjour_service
import platform.Network.nw_browse_descriptor_create_bonjour_service
import platform.Network.nw_browser_cancel
import platform.Network.nw_browser_create
import platform.Network.nw_browser_set_browse_results_changed_handler
import platform.Network.nw_browser_set_queue
import platform.Network.nw_browser_set_state_changed_handler
import platform.Network.nw_browser_start
import platform.Network.nw_browser_state_failed
import platform.Network.nw_browser_state_waiting
import platform.Network.nw_endpoint_get_bonjour_service_name
import platform.Network.nw_browse_result_copy_endpoint
import platform.Network.nw_error_domain_dns
import platform.Network.nw_error_get_error_code
import platform.Network.nw_error_get_error_domain
import platform.Network.nw_listener_cancel
import platform.Network.nw_listener_create
import platform.Network.nw_listener_set_advertise_descriptor
import platform.Network.nw_listener_set_queue
import platform.Network.nw_listener_set_state_changed_handler
import platform.Network.nw_listener_start
import platform.Network.nw_listener_state_failed
import platform.Network.NW_PARAMETERS_DEFAULT_CONFIGURATION
import platform.Network.NW_PARAMETERS_DISABLE_PROTOCOL
import platform.Network.nw_parameters_create_secure_tcp
import platform.Network.nw_parameters_create_secure_udp
import platform.darwin.NSObject
import platform.darwin.dispatch_get_main_queue
import platform.darwin.kDNSServiceErr_PolicyDenied
import kotlin.coroutines.resume

/** The `NSUserDefaults` key that records that this app has tried to use the local network once. */
private const val ASKED_KEY = "dev.lowtide.permission.localnetwork.asked"

/**
 * How long a status read waits for the probe before it reads "not determined".
 *
 * Local Network has no status API, so a probe is the only way to see the answer. Two seconds is
 * long enough for a local Bonjour exchange on a loaded device and short enough that a status read
 * in a composition does not block visibly; a prompt waits without this cap, because the system
 * alert is up and only the user's answer ends it.
 */
private val STATUS_TIMEOUT = 2.seconds

/** How long [LocalNetworkIosHandler.prompt] waits for the probe to conclude. */
private val PROMPT_TIMEOUT = 120.seconds

/**
 * What a Local Network probe concluded.
 *
 * The platform has no status value to map: the answer comes from whether the app can talk on the
 * local network ([Granted]), whether TCC refused the access ([Denied]), or neither within the
 * observation window ([Inconclusive]).
 */
internal enum class LocalNetworkOutcome {
    Granted,
    Denied,
    Inconclusive,
}

/**
 * Maps a probe's conclusion to the library's seven statuses.
 *
 * A grant is a grant; a TCC refusal is permanent from the app's point of view (Settings is the
 * only way out); no conclusion is "not determined", because the next observation may still show
 * either answer. There is no [PermissionStatus.Restricted] or [PermissionStatus.Unavailable]
 * branch: Local Network has no policy value and every supported device has the capability.
 */
internal fun localNetworkStatusOf(outcome: LocalNetworkOutcome): PermissionStatus = when (outcome) {
    LocalNetworkOutcome.Granted -> PermissionStatus.Granted
    LocalNetworkOutcome.Denied -> PermissionStatus.PermanentlyDenied
    LocalNetworkOutcome.Inconclusive -> PermissionStatus.NotDetermined
}

/**
 * Local Network on iOS 14+: a Bonjour probe, because the OS exposes no status or request API.
 *
 * The first local network traffic shows the system prompt and TCC remembers the answer, so the
 * module records the ask in [ASKED_KEY] and only then starts a probe. The probe advertises a
 * service of the same type the browser looks for; seeing its own service proves the app may talk
 * on the local network. A browser stuck in `waiting` with `kDNSServiceErr_PolicyDenied` is TCC's
 * refusal. A listener or browser failure, a service type this OS rejects, or no result within
 * [STATUS_TIMEOUT] is inconclusive and reads [PermissionStatus.NotDetermined] rather than
 * inventing an answer.
 *
 * The app declares `NSLocalNetworkUsageDescription` and `NSBonjourServices`. The first element of
 * `NSBonjourServices` is the type probed, so it has to be a type the app really uses and a
 * `_tcp`/`_udp` type (the listener's protocol stack follows the suffix). A missing key is caught
 * by the controller before this handler runs; an empty array throws here, because there is no type
 * to probe.
 *
 * All Network callbacks run on the main queue, which the handler is called on; the probe's
 * continuation is resumed there, exactly once. Everything is cancelled when the probe ends.
 */
internal class LocalNetworkIosHandler : IosPermissionHandler {

    override val usageDescriptionKeys: List<String> = listOf(
        "NSLocalNetworkUsageDescription",
        "NSBonjourServices",
    )

    override suspend fun status(): PermissionStatus {
        if (!isSupported()) return PermissionStatus.Unavailable
        // Starting the probe is what shows the prompt when TCC has not answered yet, so a status
        // read must not do it before this module has asked.
        if (!hasAsked()) return PermissionStatus.NotDetermined
        val serviceType = bonjourServiceType() ?: return PermissionStatus.NotDetermined

        val probe = LocalNetworkProbe(serviceType)
        return try {
            val outcome = withTimeoutOrNull(STATUS_TIMEOUT) { probe.await() }
            localNetworkStatusOf(outcome ?: LocalNetworkOutcome.Inconclusive)
        } finally {
            probe.cancel()
        }
    }

    override suspend fun prompt() {
        if (!isSupported()) return
        val serviceType = bonjourServiceType() ?: throw IllegalStateException(
            "NSBonjourServices is empty or has no _tcp/_udp entry. Add <key>NSBonjourServices</key> " +
                "with at least one Bonjour service type the app browses, so Local Network can be " +
                "probed: the OS has no status API and the module has to observe real traffic.",
        )

        // Marked before the probe starts: a status() that races this call reads "asked" and
        // probes, instead of reporting NotDetermined and never showing the prompt.
        NSUserDefaults.standardUserDefaults.setBool(true, forKey = ASKED_KEY)

        val probe = LocalNetworkProbe(serviceType)
        try {
            // Capped although the prompt is on screen: with no usable network (Wi-Fi off) the
            // browser never reports, and request() must never hang. Two minutes is longer than a
            // user takes to answer; past it the status reads NotDetermined and can be asked again.
            withTimeoutOrNull(PROMPT_TIMEOUT) { probe.await() }
        } finally {
            probe.cancel()
        }
    }

    private fun hasAsked(): Boolean = NSUserDefaults.standardUserDefaults.boolForKey(ASKED_KEY)
}

/** Whether this process runs an OS that shows the Local Network prompt (iOS 14 and later). */
private fun isSupported(): Boolean =
    NSProcessInfo.processInfo.isOperatingSystemAtLeastVersion(
        cValue<NSOperatingSystemVersion> { majorVersion = 14; minorVersion = 0; patchVersion = 0 },
    )

/**
 * The first Bonjour type declared in `NSBonjourServices`, or null when there is none.
 *
 * Only `_tcp` and `_udp` types can be advertised by a listener, so anything else is ignored here;
 * a list with no usable type is a configuration error the prompt reports.
 */
private fun bonjourServiceType(): String? =
    (NSBundle.mainBundle.objectForInfoDictionaryKey("NSBonjourServices") as? List<*>)
        ?.filterIsInstance<String>()
        ?.firstOrNull { it.endsWith("._tcp") || it.endsWith("._udp") }

/**
 * One Bonjour advertisement plus one browse, run together until they conclude.
 *
 * The listener advertises a uniquely named service of the app's type; the browser browses that
 * type. Seeing the listener's own name proves local network access. The browser's `waiting` error
 * is TCC's refusal; a failure on either side is inconclusive. Both are cancelled by [cancel],
 * which [LocalNetworkIosHandler] calls in a `finally` and which is safe to call twice.
 */
private class LocalNetworkProbe(private val serviceType: String) {

    private val serviceName = "kmp-permission-${NSUUID().UUIDString}"

    private var listener: NSObject? = null
    private var browser: NSObject? = null
    private var continuation: CancellableContinuation<LocalNetworkOutcome>? = null
    private var outcome: LocalNetworkOutcome? = null

    /**
     * Arms the continuation, starts both network objects, and suspends until one of them concludes.
     *
     * Cancelling the caller cancels both objects and drops a late answer, the same way the other
     * handlers treat a prompt that outlives its request.
     */
    suspend fun await(): LocalNetworkOutcome = suspendCancellableCoroutine { continuation ->
        this.continuation = continuation
        continuation.invokeOnCancellation { cancel() }
        start()
    }

    /** Cancels the listener and the browser; safe to call after they already concluded. */
    fun cancel() {
        val createdListener = listener
        val createdBrowser = browser
        listener = null
        browser = null
        createdBrowser?.let { nw_browser_cancel(it) }
        createdListener?.let { nw_listener_cancel(it) }
    }

    private fun start() {
        // Bonjour advertises a plain service, so TLS and DTLS are disabled; the transport still
        // has to match the service type's suffix, because a listener needs one to advertise on.
        val parameters = if (serviceType.endsWith("._udp")) {
            nw_parameters_create_secure_udp(
                NW_PARAMETERS_DISABLE_PROTOCOL,
                NW_PARAMETERS_DEFAULT_CONFIGURATION,
            )
        } else {
            nw_parameters_create_secure_tcp(
                NW_PARAMETERS_DISABLE_PROTOCOL,
                NW_PARAMETERS_DEFAULT_CONFIGURATION,
            )
        }
        if (parameters == null) return finish(LocalNetworkOutcome.Inconclusive)

        val advertiseDescriptor = nw_advertise_descriptor_create_bonjour_service(
            name = serviceName,
            type = serviceType,
            domain = null,
        )
        val createdListener = nw_listener_create(parameters)
        if (advertiseDescriptor == null || createdListener == null) {
            return finish(LocalNetworkOutcome.Inconclusive)
        }

        nw_listener_set_queue(createdListener, dispatch_get_main_queue())
        nw_listener_set_advertise_descriptor(createdListener, advertiseDescriptor)
        nw_listener_set_state_changed_handler(createdListener) { state, _ ->
            if (state == nw_listener_state_failed) {
                // Advertising cannot work, so the probe can never see its own service.
                finish(LocalNetworkOutcome.Inconclusive)
            }
        }
        nw_listener_start(createdListener)
        listener = createdListener

        val browseDescriptor = nw_browse_descriptor_create_bonjour_service(
            type = serviceType,
            domain = null,
        )
        val createdBrowser = nw_browser_create(browseDescriptor, parameters)
        if (createdBrowser == null) return finish(LocalNetworkOutcome.Inconclusive)

        nw_browser_set_queue(createdBrowser, dispatch_get_main_queue())
        nw_browser_set_state_changed_handler(createdBrowser) { state, error ->
            if (state == nw_browser_state_waiting && error != null &&
                nw_error_get_error_domain(error) == nw_error_domain_dns &&
                nw_error_get_error_code(error) == kDNSServiceErr_PolicyDenied
            ) {
                // TCC refused local network access: the browser waits instead of reporting results.
                finish(LocalNetworkOutcome.Denied)
            } else if (state == nw_browser_state_failed) {
                finish(LocalNetworkOutcome.Inconclusive)
            }
        }
        nw_browser_set_browse_results_changed_handler(createdBrowser) { newResult, oldResult, _ ->
            // A batch reports additions in new_result and removals in old_result; either copy can
            // carry the name of the service this probe advertised.
            val result = newResult ?: oldResult ?: return@nw_browser_set_browse_results_changed_handler
            val endpoint = nw_browse_result_copy_endpoint(result)
                ?: return@nw_browser_set_browse_results_changed_handler
            if (nw_endpoint_get_bonjour_service_name(endpoint)?.toKString() == serviceName) {
                finish(LocalNetworkOutcome.Granted)
            }
        }
        nw_browser_start(createdBrowser)
        browser = createdBrowser
    }

    private fun finish(result: LocalNetworkOutcome) {
        if (outcome != null) return
        outcome = result
        // Cancel before resuming, so the system has stopped both objects by the time the caller
        // re-reads anything. A failed listener/browser may be the object calling back right now;
        // Network allows cancel from its own handler.
        cancel()
        val waiting = continuation
        continuation = null
        if (waiting != null && waiting.isActive) waiting.resume(result)
    }
}

internal actual fun localNetworkHandler(): PermissionHandler = LocalNetworkIosHandler()
