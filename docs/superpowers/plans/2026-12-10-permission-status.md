# PermissionStatus Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the skeleton's 4-value `enum class PermissionStatus` with the approved 7-state sealed model, made Compose-stable through `@Immutable` instead of a stability-config file.

**Architecture:** Types live in `permission-core` commonMain (no Compose runtime/compiler; only the annotations artifact). Consumers (`permission-ui-compose`, `sample/shared`) drop their stability-config wiring and the sample's fake controller moves to the new states. No platform adapters exist yet, so mapping rules (iOS unknown cases, Android inference) stay in KDoc for the adapter plans.

**Tech Stack:** Kotlin 2.5.0 Multiplatform (Android + iosArm64 + iosSimulatorArm64), Compose Multiplatform 1.13.0, `androidx.compose.runtime:runtime-annotation` 1.13.0.

**Spec:** `docs/superpowers/specs/2026-12-10-permission-status-design.md`

## Global Constraints

- `explicitApi()` is on: every public declaration has an explicit visibility and KDoc.
- `permission-core` depends on no Compose runtime and no Compose compiler plugin; only `androidx.compose.runtime:runtime-annotation` (version `1.13.0`).
- States, exactly: `NotDetermined`, `Granted`, `Limited(reason: LimitedReason)`, `Denied`, `PermanentlyDenied`, `Restricted`, `Unavailable`.
- `LimitedReason`, exactly: `ApproximateLocation`, `ForegroundLocationOnly`, `SelectedPhotos`, `SelectedContacts`, `WriteOnlyCalendar`, `ProvisionalNotifications`.
- `isGranted` is true only for `Granted`.
- No `hasAccess`, no `Cancelled` result type, no `NotApplicable`.
- Verification is light (skeleton stage): host tests per task, one `./gradlew build` at the end; no emulator/simulator walkthrough.

## Review Focus

- A consumer module with no stability config must see `PermissionStatus` as stable → Task 2 checks the Compose compiler report of `sample/shared`.
- `Limited` equality must be by value (`Limited(SelectedPhotos) == Limited(SelectedPhotos)`) → Task 1 test.
- Every `when` over `PermissionStatus` in this repo must be exhaustive without `else` once all 7 states exist (the sample's fake) → Task 2 compiles it.
- KDoc must state the two platform asymmetries (Android `PermanentlyDenied` is inferred; `Restricted` is iOS-only) → Task 1 step 3.
- `toString()` of states is what the sample shows on screen; data objects print their name → no test, accepted.

---

### Task 1: The status model in permission-core

**Files:**
- Modify: `gradle/libs.versions.toml` (add version `composeRuntimeAnnotation = "1.13.0"`, library `compose-runtimeAnnotation = { module = "androidx.compose.runtime:runtime-annotation", version.ref = "composeRuntimeAnnotation" }`)
- Modify: `permission-core/build.gradle.kts` (commonMain `api(libs.compose.runtimeAnnotation)` — `api` because the annotations sit on public types)
- Rewrite: `permission-core/src/commonMain/kotlin/dev/lowtide/permission/PermissionStatus.kt`
- Create: `permission-core/src/commonMain/kotlin/dev/lowtide/permission/LimitedReason.kt`
- Modify: `permission-core/src/commonMain/kotlin/dev/lowtide/permission/PermissionController.kt` (KDoc only)
- Test: `permission-core/src/commonTest/kotlin/dev/lowtide/permission/PermissionStatusTest.kt`

**Interfaces:**
- Produces: `public sealed interface PermissionStatus` with `data object NotDetermined`, `data object Granted`, `data class Limited(val reason: LimitedReason)`, `data object Denied`, `data object PermanentlyDenied`, `data object Restricted`, `data object Unavailable`, and `public val isGranted: Boolean`; `public sealed interface LimitedReason` with the six `data object`s. All annotated `@Immutable`.

- [ ] **Step 1: Write the failing tests** (replace the file)

```kotlin
class PermissionStatusTest {
    private val everyStatus: List<PermissionStatus> = listOf(
        PermissionStatus.NotDetermined, PermissionStatus.Granted, PermissionStatus.Denied,
        PermissionStatus.PermanentlyDenied, PermissionStatus.Restricted, PermissionStatus.Unavailable,
    ) + listOf(
        LimitedReason.ApproximateLocation, LimitedReason.ForegroundLocationOnly, LimitedReason.SelectedPhotos,
        LimitedReason.SelectedContacts, LimitedReason.WriteOnlyCalendar, LimitedReason.ProvisionalNotifications,
    ).map { PermissionStatus.Limited(it) }

    @Test fun only_granted_counts_as_granted() =
        assertEquals(listOf<PermissionStatus>(PermissionStatus.Granted), everyStatus.filter { it.isGranted })

    @Test fun limited_compares_by_reason() {
        assertEquals(PermissionStatus.Limited(LimitedReason.SelectedPhotos), PermissionStatus.Limited(LimitedReason.SelectedPhotos))
        assertNotEquals<PermissionStatus>(PermissionStatus.Limited(LimitedReason.SelectedPhotos), PermissionStatus.Limited(LimitedReason.ApproximateLocation))
    }
}
```

- [ ] **Step 2: Run to verify it fails**

Run: `./gradlew :permission-core:testAndroidHostTest`
Expected: compilation FAILS (`Limited`, `LimitedReason`, `PermanentlyDenied`, `Unavailable` unresolved).

- [ ] **Step 3: Implement the types**

Add the catalog entry and `api` dependency, then write the two files with the Interfaces block's shapes. `@Immutable` (`androidx.compose.runtime.Immutable`) on both sealed interfaces and on every case. KDoc per case carries the spec table's "Nghĩa" column in English, plus:
- `PermanentlyDenied`: on Android it is inferred (persisted "requested once" flag + rationale before/after), so it can be wrong after a backup restore or a change in Settings.
- `Restricted`: iOS only; Android never reports it.
- `Unavailable`: device/OS lacks it or its state cannot be read; a permission renamed by API level (Bluetooth < 31) is mapped to its replacement instead.
- `LimitedReason`: new reasons may be added in minor versions — keep an `else` branch.

In `PermissionController`, KDoc of `request` says: returns the status re-read after the system prompt closes (a dismissed prompt reads `NotDetermined`), and throws when the app has not declared the permission (manifest / Info.plist usage key).

- [ ] **Step 4: Run to verify it passes**

Run: `./gradlew :permission-core:testAndroidHostTest :permission-core:iosSimulatorArm64Test`
Expected: BUILD SUCCESSFUL, 2 tests pass on each.

- [ ] **Step 5: Commit**

```bash
git add gradle/libs.versions.toml permission-core
git commit -m "PermissionStatus: seven states with Limited reasons, @Immutable"
```

### Task 2: Drop the stability config; move the sample to the new states

**Files:**
- Delete: `permission-ui-compose/compose-stability.conf`
- Modify: `permission-ui-compose/build.gradle.kts` (remove the `composeCompiler { … }` block)
- Modify: `sample/shared/build.gradle.kts` (remove the `composeCompiler { … }` block)
- Modify: `sample/shared/src/commonMain/kotlin/dev/lowtide/permission/sample/FakePermissionController.kt`
- Modify: `sample/shared/src/commonMain/kotlin/dev/lowtide/permission/sample/SampleApp.kt` (extract `StatusLines`)
- Modify: `README.md` only if it mentions the stability config (it does not today — check with grep)

**Interfaces:**
- Consumes: Task 1's `PermissionStatus` / `LimitedReason`.

- [ ] **Step 1: Remove the config wiring** — delete the file and both `composeCompiler` blocks; `grep -rn "compose-stability" .` (excluding `build/`) returns only docs/research and the spec.

- [ ] **Step 2: Update the fake's transitions** — exhaustive `when` (no `else`): `NotDetermined` → `Granted` or `Denied`; `Denied` → `Granted` or `PermanentlyDenied`; `Granted`, `PermanentlyDenied`, `Limited`, `Restricted`, `Unavailable` unchanged. Class KDoc lists the same walk. `openAppSettings()` still sets every permission to `Granted`.

- [ ] **Step 3: Check stability seen by a consumer** — in `SampleApp.kt`, move the two status `Text`s of `PermissionRow` into `@Composable private fun StatusLines(status: PermissionStatus?)` so a composable takes the type as a parameter. Temporarily add `composeCompiler { reportsDestination = layout.buildDirectory.dir("compose_compiler") }` to `sample/shared/build.gradle.kts`, run `./gradlew :sample:shared:compileAndroidMain`, and confirm `sample/shared/build/compose_compiler/*-composables.txt` shows `stable status: PermissionStatus?` for `StatusLines` and `stable permission: Permission` for `PermissionRow` (not `unstable`). Remove the temporary block; keep `StatusLines`.

- [ ] **Step 4: Full build once**

Run: `./gradlew build`
Expected: BUILD SUCCESSFUL (all host tests, iOS simulator tests, sample APKs).

- [ ] **Step 5: Commit**

```bash
git add -A permission-ui-compose sample
git commit -m "Drop compose-stability.conf; sample fake uses the seven states"
```
