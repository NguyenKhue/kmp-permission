# App-side UI/UX around runtime permissions (Android + iOS): case catalog and guideline reference

Scope: the screens an app shows before, around and after the system permission dialog, and what Android/Material,
Apple HIG, Google Play policy and App Store Review Guidelines allow or forbid for each. Researched 2026-12-10.
Note on source access: Apple HIG pages render with JS; content was read through Apple's documentation JSON endpoints
(`developer.apple.com/tutorials/data/...json`), which serve the same text. The Material permissions page
(m2.material.io) could not be fetched; Material guidance below comes from search snippets of m1/m2 pages only.

## 1. Case catalog: every case where the app needs its own UI, and the recommended UI for each

### Takeaway
There are about 14 distinct app-UI cases. Platforms agree on "ask in context, explain why, never block, degrade
gracefully, accept the decision", but they **disagree on the pre-prompt shape**: Apple wants a single "Continue/Next"
button with no cancel, Android/Google Play want an explicit cancel/"Not now" option. The library must therefore make
the pre-prompt's secondary action platform-dependent (or let the app choose), not hard-code one shape.

### Cited Findings

**(1) Priming / education before the first system prompt (in-context vs onboarding)**
- Android basic principles: "Ask for a permission in context, when the user starts to interact with the feature that requires it"; "Don't block the user. Always provide the option to cancel an educational UI flow" — [Android: Request runtime permissions](https://developer.android.com/training/permissions/requesting)
- Android: the system dialog "says what permission your app wants, but doesn't say why… It is a good idea to explain to the user why your app wants the permissions before you call requestPermissions()"; app "cannot customize the dialog"; instead change app UI, e.g. "change the text in the button that enables the feature" — [Android: Request runtime permissions](https://developer.android.com/training/permissions/requesting)
- Android workflow step 5: only show a rationale UI if the system says so (`shouldShowRequestPermissionRationale`); "If the system determines that your app shouldn't show a rationale, continue to the next step directly, without showing a UI element" — [Android: Request runtime permissions](https://developer.android.com/training/permissions/requesting). (So Android's official flow does *not* require a priming screen before the first prompt; priming is optional, rationale is the system-signalled case.)
- Material pattern: weigh importance vs clarity; "Critical permissions should be requested up-front. Secondary permissions may be requested in-context"; less-clear permissions should get education; a "warm welcome" can explain unexpected permissions — [Material m1 Permissions pattern](https://m1.material.io/patterns/permissions.html), [Material m2 Android permissions](https://m2.material.io/design/platform-guidance/android-permissions.html) (snippets via search; page not fetched)
- Apple HIG: "Request permission only when your app clearly needs access… Ideally, wait to request permission until people actually use an app feature that requires access." "Avoid requesting permission at launch unless the data or resource is required for your app to function." — [Apple HIG Privacy](https://developer.apple.com/design/human-interface-guidelines/privacy)
- Apple HIG pre-alert screens: "If it's essential to provide additional details, you can display a custom screen or window before the system alert appears." Rules: "Include only one button and make it clear that it opens the system alert"; use "Continue" or "Next", not "Allow"; "don't provide a way for people to leave the screen or window without viewing the system alert — like offering an option to close or cancel" (exception: "unless needed to obtain a legal consent") — [Apple HIG Privacy](https://developer.apple.com/design/human-interface-guidelines/privacy)
- Evidence on priming effect: Cluster's in-context ask raised photo-access acceptance from 67% to 89%; 46% of people who declined a pre-permission dialog granted later when asked at a better time — [TechCrunch: The Right Way To Ask Users For iOS Permissions](https://techcrunch.com/?p=983056). Vendor claims of "2–3x" opt-in with priming lack methodology — [Plotline](https://www.plotline.so/blog/how-to-improve-push-notification-opt-in-rates); [Appcues](https://www.appcues.com/blog/mobile-permission-priming)

**(2) Rationale after a first denial (Android `shouldShowRequestPermissionRationale == true`)**
- "If this method returns true, show an educational UI to the user. In this UI, describe why the feature that the user wants to enable needs a particular permission." Code comment: explain "what features are disabled if it's declined. In this UI, include a 'cancel' or 'no thanks' button that lets the user continue using your app without granting the permission." — [Android: Request runtime permissions](https://developer.android.com/training/permissions/requesting)
- Notifications flow: "Unless shouldShowRequestPermissionRationale() returns true, your app doesn't need to display the middle screen" ("Get notified!") — [Android: Notification runtime permission](https://developer.android.com/develop/ui/compose/notifications/notification-permission)
- iOS has no equivalent: after the first answer, iOS never re-prompts (e.g. notifications: "Subsequent authorization requests don't prompt the person") — [Apple: Asking permission to use notifications](https://developer.apple.com/documentation/usernotifications/asking-permission-to-use-notifications)

**(3) Permanently denied (Android) / denied (iOS) → explain + open Settings**
- Android: "if the user taps Deny for a specific permission more than once… the user will no longer see the system permissions dialog… considered a permanent denial" (flag `USER_FIXED`; one denial = `USER_SET`) — [Android: Request runtime permissions](https://developer.android.com/training/permissions/requesting)
- Android caution in the denial branch: "Explain to the user that the feature is unavailable… respect the user's decision. Don't link to system settings in an effort to convince the user to change their decision." — [Android: Request runtime permissions](https://developer.android.com/training/permissions/requesting) (sample comment). Interpretation: a Settings link is acceptable when the user actively tries to use the feature again, not as a nag.
- Android "Handle permission denial": "Minimize functionality loss", "Guide the user's attention" (message where results would appear, a different button with error icon/color), "Be specific", "Don't block the user interface… don't display a full-screen warning", "Accept the user's preference… persistent nagging to reconsider is not respectful" — [Android: Request runtime permissions](https://developer.android.com/training/permissions/requesting)
- Apple: system alert text is visible and editable "in Settings > Privacy" — [Apple HIG Privacy](https://developer.apple.com/design/human-interface-guidelines/privacy). App Review 5.1.1(iv): "Apps must respect the user's permission settings and not attempt to manipulate, trick, or force people to consent… Where possible, provide alternative solutions for users who don't grant consent. For example, if a user declines to share Location, offer the ability to manually enter an address." — [App Store Review Guidelines](https://developer.apple.com/app-store/review/guidelines/)
- moko-permissions models this as a distinct state: `DeniedAlwaysException` vs `DeniedException`, plus `openAppSettings()` which on iOS opens the app's page in Settings — [moko-permissions](https://github.com/icerockdev/moko-permissions)

**(4) Restricted (parental controls / MDM)**
- PhotoKit enumerates `.notDetermined, .restricted, .denied` separately from `.limited`/`.authorized` — [Apple: Delivering an enhanced privacy experience in your photos app](https://developer.apple.com/documentation/photokit/delivering-an-enhanced-privacy-experience-in-your-photos-app); Contacts guidance says to handle "denied or restricted access" — [Apple: Accessing the contact store](https://developer.apple.com/documentation/contacts/accessing-the-contact-store) (via search snippet)
- Android: permission state can be "denied manually by the user, the device corporate policy or by a permission auto-reset" — [Android 14 partial photo access](https://developer.android.com/about/versions/14/changes/partial-photo-video-access)

**(5) Limited / partial access → "manage selection" UI**
- Android 14 Selected Photos: "update your app's interface to let users grant your app access to a different set of images and videos"; "Create a UI element in your app that the user must press before you re-request the READ_MEDIA_IMAGES or READ_MEDIA_VIDEO permission. The user shouldn't be surprised to see the system dialog again"; "shouldn't assume that the device's photo library is empty, and should allow the user to grant more files"; re-check state on resume ("permission grant can be changed between the onStart and onResume"); "Don't store the permission state permanently"; prefer the photo picker (no permission) — [Android 14 partial photo/video access](https://developer.android.com/about/versions/14/changes/partial-photo-video-access)
- iOS limited Photos: use PHPicker when full access not needed ("private by default"); detect with `authorizationStatus(for:)` because legacy APIs return authorized for limited; system shows an automatic limited-access alert "once per app life cycle" that "isn't the preferred user experience for most apps" — suppress it (`PHPhotoLibraryPreventAutomaticLimitedAccessAlert`) and "add an affordance in your user interface so the user can update their limited-library selection", then call `presentLimitedLibraryPicker(from:)` — [Apple: Delivering an enhanced privacy experience in your photos app](https://developer.apple.com/documentation/photokit/delivering-an-enhanced-privacy-experience-in-your-photos-app)
- iOS 18 limited Contacts: `ContactAccessButton` (for search flows; not shown when already full access) and `contactAccessPicker` sheet to change the limited set; without them "the person needs to use the Settings app" — [WWDC24 Meet the Contact Access Button](https://developer.apple.com/videos/play/wwdc2024/10121/), [Apple: Accessing the contact store](https://developer.apple.com/documentation/contacts/accessing-the-contact-store)
- Flutter permission_handler had an open feature request to support iOS 18 limited contacts / ContactAccessButton — [permission_handler issue #1376](https://github.com/Baseflow/flutter-permission-handler/issues/1376)

**(6) Approximate vs precise location → ask to upgrade**
- Android 12+: always request FINE + COARSE together; user may grant approximate only; recommend coarse if enough. To upgrade: "If necessary, explain why your app needs the permission", then request FINE+COARSE again — the system shows a different dialog ("Change to precise location"). Downgrading precise→approximate restarts the app process — [Android: Request location permissions](https://developer.android.com/develop/sensors-and-location/location/permissions/runtime)
- iOS: `requestTemporaryFullAccuracyAuthorization(withPurposeKey:)` with a key from `NSLocationTemporaryUsageDescriptionDictionary` (localize in InfoPlist.strings); fails with `promptDeclined` if key missing, already full accuracy, or app in background; access expires, postponed while in use; "retry the request again the next time the user performs the action" — [Apple: requestTemporaryFullAccuracyAuthorization](https://developer.apple.com/documentation/corelocation/cllocationmanager/requesttemporaryfullaccuracyauthorization(withpurposekey:completion:))
- iOS `LocationButton`/`CLLocationButton` grants one-time location on tap without a pre-prompt; limited customization (title from a system set, glyph, colors, corner radius) — [Apple HIG Privacy](https://developer.apple.com/design/human-interface-guidelines/privacy)

**(7) Background location two-step + disclosure**
- Android 11+: requesting foreground and background together → "the system ignores the request and doesn't grant your app either permission"; do incremental requests, disable background-only features until foreground granted — [Android: Request location permissions](https://developer.android.com/develop/sensors-and-location/location/permissions/runtime)
- Google Play: prominent disclosure "must appear before an app's location runtime permission"; must contain the word "location", one of "background" / "when the app is closed" / "always in use" / "when the app is not in use"; must "List all of the app features that use location in the background"; ads use must be stated; example: "Fitness Funds collects location data to enable fitness tracking even when the app is closed or not in use." Declaration form + ≤30 s video showing disclosure + runtime prompt — [Google Play: Location permissions policy](https://support.google.com/googleplay/android-developer/answer/9799150)

**(8) Notifications**
- Android 13: newly installed apps have notifications off; targeting 33+ gives full control of timing; "Before you ask users to grant any permissions, let them familiarize themselves with your app"; trigger from a user action (tap bell, follow account, submit food order) or wait "until the third or fourth time the user launches your app"; swipe-away leaves state unchanged; "Don't allow" blocks all channels; existing apps upgraded to 13 are pre-granted; check `areNotificationsEnabled()` before posting (Android 16: also promoted/Live Update permission) — [Android: Notification runtime permission](https://developer.android.com/develop/ui/compose/notifications/notification-permission)
- iOS: request "in a context that helps people understand why" (e.g. after scheduling the first task); provisional authorization (`.provisional`) gives quiet delivery to Notification Center history with no prompt, with Keep / Turn Off buttons on each notification; "Always check your app's authorization status… People can change your app's authorization settings at any time" — [Apple: Asking permission to use notifications](https://developer.apple.com/documentation/usernotifications/asking-permission-to-use-notifications)
- App Review 4.5.4: "Push Notifications must not be required for the app to function"; marketing pushes require explicit opt-in "via consent language displayed in your app's UI" and an in-app opt-out — [App Store Review Guidelines](https://developer.apple.com/app-store/review/guidelines/)

**(9) Feature degraded / empty state when denied**
- Android: "Show a message where the feature's results or data would have appeared"; "Display a different button that contains an error icon and color"; tip: "if microphone access is denied, you must still promote full usability of text functionality" — [Android: Request runtime permissions](https://developer.android.com/training/permissions/requesting)
- Apple 5.1.1(iv) alternative-solution requirement (manual address entry example) — [App Store Review Guidelines](https://developer.apple.com/app-store/review/guidelines/)

**(10) Revoked while running / returning from Settings**
- Android: "You must check whether you have a permission every time you perform an operation that requires that permission"; revoking any permission kills the process; one-time revocation also terminates — [Android: Request runtime permissions](https://developer.android.com/training/permissions/requesting); state may change between onStart and onResume, refresh results in onResume — [Android 14 partial photo access](https://developer.android.com/about/versions/14/changes/partial-photo-video-access); special permissions: check the result in `onResume()` — [Android: Request special permissions](https://developer.android.com/training/permissions/requesting-special)

**(11) Multiple permissions at once**
- Android: `RequestMultiplePermissions` contract; "Don't assume any system behavior… don't assume that permissions appear in the same permission group" — [Android: Request runtime permissions](https://developer.android.com/training/permissions/requesting); request media + USER_SELECTED + ACCESS_MEDIA_LOCATION "in a single operation" to avoid multiple dialogs — [Android 14 partial photo access](https://developer.android.com/about/versions/14/changes/partial-photo-video-access)
- Apple 5.1.1(iv) example: a photo-posting app "must not also require microphone access before allowing the user to upload photos" (don't bundle unnecessary permissions) — [App Store Review Guidelines](https://developer.apple.com/app-store/review/guidelines/)

**(12) Special access via Settings screen (exact alarms, overlay, all-files, full-screen intent)**
- No system dialog; user grants in Settings > Apps > Special app access. Workflow: in-context; custom check function per permission (`canScheduleExactAlarms()`, `isExternalStorageManager()`); "Present a rationale… also include brief instructions that explain how users can grant the permission there. The rationale UI should provide a clear option for the user to opt-out"; send intent; check in `onResume()`; degrade (e.g. `setWindow` instead of `setExact`) — [Android: Request special permissions](https://developer.android.com/training/permissions/requesting-special)

**(13) App Tracking Transparency pre-prompt**
- HIG: a custom screen describing benefits is allowed, but "Never precede the system-provided alert with a custom screen or window that could confuse or mislead people"; forbidden: incentives ("can't offer people compensation… can't withhold functionality"), imitation request (no "Allow"-like button), image of the alert, visual cue pointing at the Allow button; legal-consent screens before/after ATT are allowed — [Apple HIG Privacy](https://developer.apple.com/design/human-interface-guidelines/privacy)
- 5.1.2(i): explicit permission via ATT APIs required; app "may not require users to enable system functionalities (such as push notifications, location services, tracking) in order to access functionality, content, use the app, or receive monetary or other compensation" — [App Store Review Guidelines](https://developer.apple.com/app-store/review/guidelines/)

**(14) One-time permissions / auto-reset / self-revoke**
- Android 11+ "Only this time" for location/mic/camera; app re-prompts next time; apps following best practices need no extra logic. Unused apps get permissions auto-reset (hibernation). Android 13 `revokeSelfPermissionOnKill()`; "show a dialog the next time the user launches your app" informing permissions were dropped — [Android: Request runtime permissions](https://developer.android.com/training/permissions/requesting)
- iOS LocationButton grants one-time authorization that "expire[s] when people stop using your app" — [Apple HIG Privacy](https://developer.apple.com/design/human-interface-guidelines/privacy)

### Inferences
- A library state model needs more than granted/denied: `NotDetermined`, `Granted`, `Denied(canAskAgain / shouldShowRationale)`, `PermanentlyDenied` (Android USER_FIXED inferred, iOS denied), `Restricted` (iOS), `Limited/Partial` (photos A14+/iOS, contacts iOS 18), `Approximate` (location), `Provisional` (iOS notifications), and "special access not granted" (Settings-only). One-time grants look like Granted but must be re-checked on resume.
- Each state maps cleanly to one of five UI roles: priming (optional), rationale (Android only), blocked → Settings, degraded/inline empty state, manage-selection/upgrade. Restricted is a sixth: explain, *no* Settings button.
- On Android, "permanently denied" cannot be read directly; it is inferred (denied + rationale false + previously requested). A library must persist "has been requested" — while Android 14 docs say not to persist *the permission state* itself, persisting "was asked" is the usual workaround (Accompanist critics note it doesn't distinguish never-asked vs permanently denied).

### Gaps
- iOS "Always" location upgrade (When-In-Use → Always, provisional Always, deferred system prompt) — not fetched; verify against CoreLocation docs `requestAlwaysAuthorization`.
- Android notification-channel-level blocking UI (deep-linking to `ACTION_CHANNEL_NOTIFICATION_SETTINGS`) — not covered by the fetched page beyond "all channels blocked".
- USE_FULL_SCREEN_INTENT (Android 14 restriction to calling/alarm apps) and Play policy for it — not fetched.
- Exact `.restricted` UX guidance from Apple — I found no Apple text prescribing UI for restricted; only enum handling.

## 2. Platform guidelines and app-store rules (what is required / allowed / forbidden)

### Takeaway
Google Play adds hard, reviewable requirements (prominent disclosure immediately before the runtime prompt, affirmative
consent, specific wording for background location) on top of Android's soft best practices. Apple's hard rules are
5.1.1(ii)/(iv), 5.1.2(i), 4.5.4, and HIG pre-alert/ATT rules that App Review enforces ("will lead to rejection").

### Cited Findings
- Google Play User Data — prominent disclosure: "Must be within the app itself"; "displayed in the normal usage of the app and not require the user to navigate into a menu or settings"; describe the data; explain use/sharing; "Cannot only be placed in a privacy policy or terms of service"; "Cannot be included with other disclosures unrelated to personal and sensitive user data collection" — [Google Play User Data policy](https://support.google.com/googleplay/android-developer/answer/10144311)
- Google Play consent: "must be immediately preceded by an in-app disclosure"; "Must require affirmative user action (for example, tap to accept, tick a check-box)"; "Must not interpret navigation away from the disclosure (including tapping away or pressing the back or home button)" as consent; "Must not use auto-dismissing or expiring messages". Common violation: "runtime permission requesting access to data before the prominent disclosure" — [Google Play User Data policy](https://support.google.com/googleplay/android-developer/answer/10144311)
- Google Play best practices for disclosure: show "right before requesting permission"; offer at least two options (grant / decline); "always provide an option to cancel"; use "Agree" rather than "Allow access" or "Got it"; "Not Now"/"Skip" allowed so the app can ask later; don't make it look like Android system UI; match app styling; readable at a 13-year-old level; disclose SDK third-party sharing; permissions declaration video must show consent and non-consent flows — [Google Play: Prominent disclosure best practices](https://support.google.com/googleplay/android-developer/answer/11150561)
- Google Play background location: core functionality only, never "for the sole purpose of advertising or analytics"; declare one feature — [Google Play: Location permissions](https://support.google.com/googleplay/android-developer/answer/9799150)
- Android special permissions: "There may be policy implications to adding them" — [Android: Request special permissions](https://developer.android.com/training/permissions/requesting-special)
- Apple 5.1.1(ii): "Paid functionality must not be dependent on or require a user to grant access"; "Ensure your purpose strings clearly and completely describe your use of the data" — [App Store Review Guidelines](https://developer.apple.com/app-store/review/guidelines/)
- Apple 5.1.1(iii) data minimization: "Where possible, use the out-of-process picker or a share sheet rather than requesting full access to protected resources like Photos or Contacts" — [App Store Review Guidelines](https://developer.apple.com/app-store/review/guidelines/)
- Apple 5.1.1(iv), 5.1.2(i), 4.5.4 — quoted in section 1 — [App Store Review Guidelines](https://developer.apple.com/app-store/review/guidelines/)
- Apple HIG on ATT pre-prompt: a misleading custom screen "will lead to rejection by App Store review" — [Apple HIG Privacy](https://developer.apple.com/design/human-interface-guidelines/privacy)

### Inferences
- **Direct conflict to design for:** Google Play disclosure (for sensitive data, background location) needs ≥2 actions incl. decline and affirmative "Agree"; Apple's pre-alert should have one "Continue/Next" button and no cancel. A shared KMP "pre-prompt" component should take platform-specific action sets, e.g. `secondaryAction` rendered on Android and omitted on iOS by default, and a `disclosure` variant (Agree / Not now) separate from a plain `primer` variant (Continue).
- Back/scrim dismissal of a disclosure dialog must map to "declined", never to "consent" (Play rule). A library dialog should not auto-dismiss and should not call the launcher on dismiss.
- Apple's "legal consent" exception permits a cancel action when the screen doubles as GDPR/consent UI — the library could expose that as an explicit opt-in flag rather than a default.

### Gaps
- The Google Play "Permissions and APIs that Access Sensitive Information" section text (request-in-context rules) was truncated in the fetch; not quoted.
- Play policies for Accessibility API and MANAGE_EXTERNAL_STORAGE (All files access) disclosure specifics were not fetched.
- No iOS 26 / Liquid Glass-era HIG changes on permission screens were found; HIG Privacy text as fetched showed none.

## 3. Wording guidance (button labels, purpose strings, localization)

### Takeaway
Pre-prompt buttons: iOS → "Continue"/"Next" (never "Allow"); Google Play disclosure → "Agree" + "Not now"/"No thanks"
(not "Allow access"/"Got it"). Purpose strings: one active, specific, complete sentence with a period.

### Cited Findings
- HIG: "using a term like 'Allow' to title the custom screen's button" is manipulation; "Use a term like 'Continue' or 'Next'"; "don't create a button title that uses 'Allow' or similar terms, because people don't allow anything in a pre-alert screen" — [Apple HIG Privacy](https://developer.apple.com/design/human-interface-guidelines/privacy)
- HIG purpose strings: "brief, complete sentence that's straightforward, specific… Use sentence case, avoid passive voice, and include a period at the end." Good: "The app records during the night to detect snoring sounds." Bad: "Microphone access is needed for a better experience." / "Turn on microphone access." — [Apple HIG Privacy](https://developer.apple.com/design/human-interface-guidelines/privacy)
- Temporary full-accuracy purpose strings live in `NSLocationTemporaryUsageDescriptionDictionary`; localize via `InfoPlist.strings` — [Apple: requestTemporaryFullAccuracyAuthorization](https://developer.apple.com/documentation/corelocation/cllocationmanager/requesttemporaryfullaccuracyauthorization(withpurposekey:completion:))
- Google Play: "Agree" rather than "Allow access" or "Got it"; "Not Now"/"Skip"; Why/What/How content; 13-year-old reading level — [Google Play: Prominent disclosure best practices](https://support.google.com/googleplay/android-developer/answer/11150561)
- Android rationale button: "cancel" or "no thanks" — [Android: Request runtime permissions](https://developer.android.com/training/permissions/requesting); feature button text can carry context ("change the text in the button that enables the feature") — same source
- Android notification sample uses "I'm in" on the in-context invitation and "Enable Notifications" as a trigger label — [Android: Notification runtime permission](https://developer.android.com/develop/ui/compose/notifications/notification-permission)

### Inferences
- Library default strings should be neutral and overridable per platform: iOS primer "Continue"; Android rationale "Continue" + "Not now"; Play disclosure "Agree" + "No thanks"; blocked state "Open Settings" (+ instructions for special access); limited state "Manage selection" / "Select more photos".
- Purpose strings are iOS Info.plist (not app UI); a KMP library can only document/lint them, not render them.

### Gaps
- No primary source found on whether "Enable"/"Turn on" on an iOS pre-alert is rejected; HIG only names "Allow or similar terms".
- Localization of Android disclosure text has no Play-specific rule found beyond clarity.

## 4. How existing libraries and big apps model this UI

### Takeaway
All mainstream libraries are headless (state + launcher + openSettings); none ships compliant rationale/disclosure
dialogs. Their recurring weakness is the missing "never asked vs permanently denied" distinction and no limited/
approximate/provisional states.

### Cited Findings
- Accompanist: `rememberPermissionState(permission, onPermissionResult, previewPermissionStatus = Granted)` returning `PermissionState`; `PermissionStatus.Denied(shouldShowRationale)`; still published (snapshots per commit), no official deprecation found — [Accompanist permissions docs](https://google.github.io/accompanist/permissions/), [API reference](https://google.github.io/accompanist/api/permissions/com.google.accompanist.permissions/index.html). Criticism: doesn't distinguish never-requested from permanently denied; breaks Compose Preview — [compose-permissionx](https://klibs.io/project/eygraber/compose-permissionx). Third-party guide claims Accompanist features moved to official APIs and recommends ActivityResultContracts — [DEV migration guide](https://dev.to/myougatheaxo/accompanist-migration-guide-official-api-alternativespermissionssystemuicontroller-77o) (not an official deprecation notice)
- moko-permissions: `PermissionsControllerFactory` + `BindEffect(controller)`; `providePermission` throws `DeniedAlwaysException` / `DeniedException`; `openAppSettings()`; latest 0.20.1; an issue reports openAppSettings not working on an Android emulator — [moko-permissions](https://github.com/icerockdev/moko-permissions), [Maven Central](https://central.sonatype.com/artifact/dev.icerock.moko/permissions-compose)
- Calf (KMP): Accompanist-like `rememberPermissionState(Permission.Camera)`, `status.isGranted`, `launchPermissionRequest()`, `rememberMultiplePermissionsState(...)` with `allPermissionsGranted`; per-module permissions (Gallery, Location, BackgroundLocation, Notification, RemoteNotification iOS-only, Camera, Mic, Bluetooth, Contacts, Calendar, Wi-Fi); no UI components — [Calf permissions docs](https://github.com/MohamedRejeb/Calf/blob/main/docs/permissions.md)
- Flutter permission_handler lagged on iOS 18 limited contacts — [issue #1376](https://github.com/Baseflow/flutter-permission-handler/issues/1376)
- Cluster (iOS app) public write-up: in-context ask and pre-permission dialog raised photo grant 67%→89% — [TechCrunch](https://techcrunch.com/?p=983056)

### Inferences
- Gap in the market for a KMP library: typed states for Limited/Approximate/Provisional/Restricted, built-in resume refresh, and optional, policy-aware UI slots (primer vs Play disclosure vs rationale vs blocked vs limited).

### Gaps
- Calf's `PermissionStatus` shape, iOS `shouldShowRationale` semantics and `openAppSettings` — not on the fetched page.
- No primary public write-ups found for WhatsApp, Instagram, Google Maps, Uber permission flows; not researched further (budget).
- Flutter UI add-on packages for rationale dialogs — not researched.
- Material 3 / M3 Expressive: no permissions-specific component or guidance found; m3.material.io appears to have no permissions pattern page (unverified).

## 5. What a library should provide vs leave to the app

### Takeaway
Ship a headless, platform-aware state holder as the core contract and ship UI as thin, optional, slot-based composables
that encode the policy rules (button sets, no consent-on-dismiss, Settings instructions) — not opinionated dialogs.

### Cited Findings
- Platforms forbid customizing the system dialog and put all explanatory burden on app UI — [Android: Request runtime permissions](https://developer.android.com/training/permissions/requesting); [Apple HIG Privacy](https://developer.apple.com/design/human-interface-guidelines/privacy)
- Google Play wants disclosure styling to "match the app" and not look like system UI — [Google Play: Prominent disclosure best practices](https://support.google.com/googleplay/android-developer/answer/11150561)
- Feature-specific copy is mandatory (Be specific; list all background features; describe data/use) — [Android](https://developer.android.com/training/permissions/requesting); [Google Play location](https://support.google.com/googleplay/android-developer/answer/9799150)
- Refresh on resume and never cache permission state — [Android 14 partial photo access](https://developer.android.com/about/versions/14/changes/partial-photo-video-access); [Android special permissions](https://developer.android.com/training/permissions/requesting-special)

### Inferences
- **Core (Compose-free, per CLAUDE.md):** status enum incl. Limited/Approximate/Provisional/Restricted/PermanentlyDenied; `shouldShowRationale` (always false on iOS); `request()`; `openAppSettings()` plus specific intents (exact alarm, overlay, all-files, channel settings, limited-photos picker, contacts picker); lifecycle-driven refresh; "was requested" bookkeeping for permanent-denial inference.
- **Compose module:** `rememberPermissionState` holder; a `PermissionGate`/`PermissionContent` composable with slots `primer`, `rationale`, `blocked`, `restricted`, `limited`, `content`; Material3 default implementations kept in a separate artifact (or behind defaults objects) so apps with their own design system pay no M3 dependency, and copy is always app-provided (styling must match the app, copy must be feature-specific).
- Encode rules in defaults: iOS primer has a single "Continue" button; Android rationale/disclosure has a decline action; dismissing never launches the request; blocked UI is inline (not full-screen) and only shown when the user acts on the feature; restricted shows no Settings button.

### Gaps
- No measured data on M3 dependency cost for library consumers; trade-off is a design judgement.
