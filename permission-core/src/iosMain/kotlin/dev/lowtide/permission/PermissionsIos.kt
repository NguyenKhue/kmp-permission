package dev.lowtide.permission

/**
 * The iOS half of the library: one [PermissionController] for the process, with nothing to set up.
 *
 * Android needs an install step because it has to register for Activity results; iOS asks each
 * framework directly, so a caller can read [controller] wherever it needs one. The instance is
 * created lazily and shared, so every screen queues its prompts on the same controller — iOS shows
 * at most one system alert at a time, and two controllers would not know about each other.
 *
 * ```
 * SampleApp(PermissionsIos.controller)
 * ```
 *
 * The app must declare the Info.plist purpose string of each permission it asks for
 * (`NSCameraUsageDescription`, `NSMicrophoneUsageDescription`,
 * `NSLocationWhenInUseUsageDescription`); a missing key makes [PermissionController.request] throw
 * before the framework is touched. Notifications have no key, and the iOS side needs no privacy
 * manifest: it never uses a "required reason" API or a persisted "already asked" flag.
 */
public object PermissionsIos {

    /** The one controller for this process. */
    public val controller: PermissionController by lazy { IosPermissionController() }
}
