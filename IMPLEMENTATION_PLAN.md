# Setronomo Android — implementation plan (native port)

**Status: plan only — no code yet.** This document is the plan for a native Android port
of Setronomo. Nothing in this directory is built: there is no Gradle project, no Kotlin
source and no APK. Every task below is open.

**What.** A Kotlin + Jetpack Compose Android app that is the same product as
[`../Setronomo`](../Setronomo): a metronome with a tempo and a measure, plus songs and
ordered setlists that store that tempo and measure so a rehearsal does not start with
"what was the BPM for this one?".

**Why.** The source repository's own reason, unchanged in substance and in goal. `SPEC.md`
§1: "A portfolio artifact with three jobs: it closes a real React Native depth gap, it
exercises React concepts and red-green testing on something with an actual clock in it,
and it is a tool real bandmates use at rehearsal." The port is the same artifact pointed at
a different depth gap — a real Android audio and platform surface, where the interesting
part is no longer a JavaScript clock but a device frame counter — for the same users, on
the same distribution channel, judged by the same success criterion: `SPEC.md` §1,
"3 bandmates install it, at least one uses it across two rehearsals, and the feedback
becomes repo issues."

**Source of truth.** The React Native repository is authoritative for behaviour, wording
and scope. This plan cites it and never replaces it; where a rule's text matters, the plan
quotes `SPEC.md` §5 verbatim rather than paraphrasing.

- `../Setronomo/SPEC.md` — §1 problem, §2 scope, §3 decisions D1–D11, §4 architecture,
  §5 rules R1–R21, §6 data model, §7 screens, §8 the D1 spike, §9 testing, §10 plan, §11
  open decisions, §12 log.
- `../Setronomo/odd/tasks/0.1b.md` — milestone `0.1b`, tasks T01–T16 plus T10a.
- `../Setronomo/odd/tasks/0.1c.md` — increment `0.1c`, tasks T01–T08.
- `../Setronomo/docs/audio.md` — the audio chain, the audio-clock mapping, "Traps that must
  survive".
- `../Setronomo/docs/adr/0001-tick-clock.md` — the tick clock and its measurement protocol.
- `../Setronomo/docs/adr/0007-release-signing.md` — the local signing decision.
- `../Setronomo/src/strings.ts` — the one UI string table (D6), and
  `../Setronomo/src/data/migrations.ts` — the schema as executable DDL.

## Contents

1. [What this port is and why](#1-what-this-port-is-and-why)
2. [Feature parity scope](#2-feature-parity-scope)
3. [Verified toolchain](#3-verified-toolchain)
4. [Decisions: D1–D11 re-decided, plus native-only decisions](#4-decisions)
5. [Rules R1–R21, verbatim, and where each lives](#5-rules-r1r21)
6. [Architecture](#6-architecture)
7. [Audio design](#7-audio-design)
8. [Data model](#8-data-model)
9. [UI](#9-ui)
10. [Task breakdown](#10-task-breakdown)
11. [Testing strategy](#11-testing-strategy)
12. [Release](#12-release)
13. [Open decisions and risks](#13-open-decisions-and-risks)
14. [Parity traceability](#14-parity-traceability)

---

## 1 What this port is and why

The source app is a React Native + Expo Android app: Expo SDK 58, React Native 0.88,
TypeScript strict, `expo-sqlite` behind a repository interface, and
`react-native-audio-api` for the tick clock (`SPEC.md`, header). It is built and shipped:
`SPEC.md` records MVP 0.1b running on the owner's Pixel 10, with `odd/tasks/0.1c.md` as the
increment in flight.

The port keeps the product identical and replaces the runtime. The four things that are
genuinely different, and are why this is worth doing rather than re-skinning:

1. **The clock stops being a JavaScript timer.** In the source, beats are computed in pure
   TypeScript and handed to `AudioBufferSourceNode.start(when)` on the audio clock, because
   the JS thread cannot be trusted to fire on time. Natively there is a frame cursor: the
   beat grid is expressed in sample frames and the click is mixed into the outgoing buffer
   at the exact frame offset. Same arithmetic (`origin + beatIndex * interval`), expressed
   in the unit the device actually counts.
2. **State stops being `useSyncExternalStore`.** A `ViewModel` exposing a `StateFlow`
   carries the same session, and the engine's external store becomes a read-only flow.
3. **Persistence stops being `expo-sqlite`.** The same DDL, the same `user_version`
   migrations, the same seed — reached through `androidx.sqlite` instead of a JS bridge
   (decision N2), because the schema's `check` constraints are part of the contract the
   source's test suite deliberately exercises.
4. **The screens stop being React.** Two Compose destinations with a `NavigationBar`, and
   one Kotlin string table standing in for `src/strings.ts`.

What does not change: the rules, the data model, the screens, the seed, the click
waveform, the drift thresholds, the scope boundary, and the discipline that each rule is
written as a failing test before its implementation.

---

## 2 Feature parity scope

Parity means the union of what the source repository has now: `0.1b`'s milestone plus the
`0.1c` increment, since `0.1c` is the state the source intends to put on `main` as the first
beta (`odd/tasks/0.1c.md`, "Purpose").

### IN

- **Metronome.** Start/stop, BPM, measure 2/4 3/4 4/4 6/8, beat dots with the accent
  rendered distinctly, accent on beat 1, secondary accent on tick 4 of 6/8 (`SPEC.md` §2).
- **All four BPM paths.** Increment, decrement, direct numeric entry and tap tempo — the
  numeric field and tap surface are `0.1c` T01, closed because §2 promised them and R4 was
  written and tested with no screen that ever called it.
- **Save the current configuration as a song**, from the metronome screen, through R18's
  form: one name field, a read-only capture of BPM and measure, Save and Cancel, and
  (decision D11, `0.1c` T08) a destination picker when more than one setlist exists, with
  no list preselected.
- **Songs managed inside their setlist**: name, BPM, measure, optional duration, with
  one-tap load, edit and delete.
- **Ordered setlists** with move up/down, a "next song" advance, and one Start/Stop for the
  current song inside the opened setlist (`0.1c` T03).
- **Saving with no setlist at all** (`0.1c` T04): the save form hands off to the setlist
  naming form, then appends.
- **Optional song duration** (R21, `0.1c` T05): `m:ss` display, set/change/clear on edit,
  never asked for by the save form.
- **Local persistence across restarts**, with the seed of `SPEC.md` §6.
- **Foreground-only playback, keep-awake, ducking, interruption stop** (R15–R17).

### OUT, with the constraints each imposes on this port

The constraint column is `SPEC.md` §2's, carried verbatim in intent, because the constraint
is what a reviewer has to be able to check:

- **Drag-and-drop reordering** beyond move up/down. Constraint: ordering is stored as an
  explicit integer position, never as array order (R13).
- **Backend sync** in v1.1. Constraint: every read and write goes through a repository
  interface (`SPEC.md` §2, §4; D5).
- **Tuner and microphone tempo detection** in v1.2, a separate DSP project. Note the
  consequence for this port: no microphone input, no `RECORD_AUDIO`, no onset detection.
- **Practice log.** Rejected by the owner (`SPEC.md` §12 L5).
- **Eighth-note subdivisions** beyond each measure's natural grouping (D2).
- **Song key field.** Schema column stays nullable, no UI (`SPEC.md` §2, §6).
- **iOS build, store publishing, accounts, monetization.**
- **UI polish** beyond what an item's own Done-when requires: `0.1c` records the owner's
  "Los botones y la UI en general tienen muchas mejoras por hacer, pero eso se puede dejar
  para el final", so the port keeps plain styling deliberately, exactly as `0.1c` does.

**No new features.** This port adds nothing the source does not have. Two categories are
explicitly not features and are allowed only because parity requires them:

- **Platform-necessary equivalents** of a source mechanism, where the mechanism does not
  exist on Android (an in-app `ConfirmDialog` composable for R20 instead of `Alert.alert`,
  because `Alert` cannot be answered by a test — `odd/tasks/0.1b.md` T15's reason, kept).
- **A drift measurement harness** (`SPEC.md` §8's instrument A) and a device-evidence
  checklist, which are proof, not product.

Anything that would be a *new* product capability — a second click sound, a subdivision
setting, a song key field, a practice counter, a widget, a foreground service — is out of
scope even if it looks cheap.

---

## 3 Verified toolchain

Researched February 2026 from first-party sources. Every row carries the verification the
row itself needs: **versions move, and this table is a plan, not a lockfile.**

| Tool | Pinned version (T01, 2026-12-12) | Verify at implementation start | Source |
|---|---|---|---|
| Kotlin | 2.3.10 | Yes — confirm the current stable and that the Compose compiler plugin ships with it | <https://kotlinlang.org/docs/releases.html> |
| Jetpack Compose BOM | 2026.02.01 | Yes — confirm the newest BOM and read the internal versions from its POM; `material3 1.4.0` is the mapped version at this BOM | <https://developer.android.com/develop/ui/compose/bom/bom-mapping> |
| Android Gradle Plugin | 8.13.2 | Yes — pin at kickoff; decide 8.13.x vs 9.x against the Gradle and Kotlin versions then current | <https://developer.android.com/build/releases/gradle-plugin> |
| Gradle wrapper | 8.13 | Yes — take the AGP compatibility table's minimum, not a guess | <https://developer.android.com/build/releases/gradle-plugin#updating-gradle> |
| JDK | 21 | Yes — the source repo already builds on JDK 21, so this is a continuity choice, not a new one | <https://developer.android.com/build/jdks> |
| Navigation Compose | 2.9.8 | Yes — confirm and read the `NavHost` + `NavigationBar` pattern from the current guide | <https://developer.android.com/jetpack/androidx/releases/navigation>, <https://developer.android.com/develop/ui/compose/navigation> |
| `androidx.sqlite` | 2.7.1 | Yes — confirm the artifact split (`androidx.sqlite:sqlite`, `sqlite-framework`) and whether the bundled driver is the right one | <https://developer.android.com/jetpack/androidx/releases/sqlite> |
| `AudioTrack` low-latency | platform API, `PERFORMANCE_MODE_LOW_LATENCY` (API 26+) | Yes — confirm on the owner's device with `getPerformanceMode()` returning the requested value | <https://developer.android.com/reference/android/media/AudioTrack.Builder#setPerformanceMode(int)> |
| Oboe (escalation only) | 1.10.x | Yes — only if the gate in N1 opens | <https://github.com/google/oboe/releases>, <https://developer.android.com/ndk/guides/audio/oboe> |
| Google's audio-latency guidance | current | Yes — it recommends Oboe for lowest latency and blesses `AudioTrack` low-latency for generated content | <https://developer.android.com/ndk/guides/audio/audio-latency> |
| JUnit 5 / `kotlin.test` | 5.14.5 | Yes | <https://junit.org/junit5/> |
| Turbine | 1.2.1 | Yes | <https://github.com/cashapp/turbine> |
| Compose UI Test (`androidx.compose.ui:ui-test-junit4`) | matched to the BOM | Yes | <https://developer.android.com/develop/ui/compose/testing> |
| Robolectric | 4.18.1 | Yes — needed only if the SQLite contract run uses it (see §11) | <https://robolectric.org/> |
| Detekt | 1.23.8 | Yes | <https://detekt.dev/> |

**Pins recorded 2026-12-12 (T01) and carried in `gradle/libs.versions.toml`.** Navigation stays
on the 2.9 line and the Compose BOM on 2026.02.01 because the 2.10 line and the newer Compose
generation ship with AGP 9.2.0+ / compileSdk 37 requirements that the pinned AGP 8.13.2 cannot
meet — Kotlin 2.3.10's tested AGP range is 8.2.2–9.0.0. Detekt 2.0.0-alpha is excluded for the
same reason (it requires Kotlin 2.5, Gradle 9.9, AGP 9.5 and JDK 25).

**No first-party source recommends View XML for a new app in February 2026.** Compose via
the BOM is the plan's assumption, and the plan's screens (§9) are Compose.

**What the plan does not claim.** `minSdk`, `targetSdk` and `compileSdk` are not in this
table, because the source repository does not record them either: its `android/` directory
is gitignored and regenerated by `npx expo prebuild`, and the SDK levels come from Expo's
Gradle plugin defaults rather than from a tracked file. The decision carried over from
`SPEC.md` §3 is the *policy*, not the number: "keep Expo's default minimum. Do not raise
the floor. Nothing in the app needs a newer API, and raising it only risks excluding a
bandmate's older phone." Reading the generated defaults at kickoff and writing them down is
task T01's job; see §13.

**The SDK levels, recorded at kickoff (T01).** The source's installed toolchain — Expo ~58.1.0
on React Native 0.88.1 — builds its generated Android project with `minSdk 24`, `targetSdk 36`
and `compileSdk 37`. This port takes `minSdk 24` and `targetSdk 36` unchanged, because the
policy above is to keep Expo's default minimum and not to raise the floor. `compileSdk` is 36
rather than the source's 37: AGP 8.13.2's release notes state that the maximum API level it
supports is 36.1, and API 37 requires the AGP 9.1.1+ line this toolchain deliberately rejected.
`compileSdk` is a build-time number, and which devices an install reaches is governed by
`targetSdk`, so the difference excludes no device. With `minSdk 24` below API 26, §13.1 item 6
resolves together with item 3: `java.time` needs core-library desugaring, so it is enabled and
`desugar_jdk_libs` is pinned at 2.1.5, its latest stable. provisional — owner may override.

---

## 4 Decisions

### 4.1 D1–D11 re-decided for native

The source's decision table is `SPEC.md` §3. Each row is re-decided here rather than
inherited blindly, because the runtime that made the original resolution is gone. `D4` is
absent from `SPEC.md`'s table for a reason — it is the one the source still lists as open in
§11 — and it stays open here.

| ID | Source resolution (`SPEC.md` §3) | Native re-decision | Status |
|----|----------------------------------|--------------------|--------|
| D1 | "Resolved: absolute origin in pure domain code plus a lookahead scheduler on `react-native-audio-api`. Spike protocol in §8, ADR-0001." | **A sample-frame origin in pure `core-domain` Kotlin plus a frame-cursor mixer on a low-latency `AudioTrack`**, with Oboe + JNI as a gated escalation (N1). The pure half is the same arithmetic in the same unit; the impure half stops being "schedule a source at time *t*" and becomes "mix the click into the outgoing block at frame *f*". | **Resolved, with a gate** — the escalation criteria are N1's and T16 measures them. |
| D2 | "No subdivisions in 0.1b." | Same. No subdivision setting, no UI, no engine branch. | Resolved |
| D3 | "Exactly **two** samples, accent and plain. The accent sample plays on tick 1 and, on 6/8, on tick 4." | Same two levels, now two synthesized `ShortArray`s rather than two `AudioBuffer`s. `Accent` stays a two-valued enum. | Resolved |
| D4 | Still open: app name and Android package id. Recommendation `com.danielneira.setronomo`. | **Still OPEN.** The source's `app.json` already sets `"package": "com.danielneira.setronomo"`, so reusing it is the obvious candidate — and it carries a consequence with teeth: the same package id plus the same signing key makes the native APK an *upgrade* over the installed React Native app, keeping the bandmates' rows through migration instead of requiring an uninstall. A distinct package id makes the two apps coexist and loses that. | **OPEN** — owner's call, §13. |
| D5 | "`expo-sqlite` behind one `SetlistRepository` interface over both tables, with an in-memory implementation used first so the UI never blocks on migrations." | Same seam, same two implementations, same "in-memory first" order. The platform driver becomes raw SQLite via `androidx.sqlite` so the schema's `check` constraints survive as real constraints (N2). | Resolved |
| D6 | "English in the UI. … Every user-facing string lives in `src/strings.ts` … No i18n library, and single-language in 0.1b: no locale detection, no two tables." | English UI, one string table, no i18n library. The table becomes one Kotlin object, `Strings`, and **not** `res/values/strings.xml` (N4), because the source's table is a *typed* table: `bpm: (bpm) => "${bpm} BPM"` and `deleteMessage: (name, songCount) => …` are functions, and the loader's own count. | Resolved |
| D7 | "Setlist is already in 0.1b, so v1.1 is sync; the tuner and microphone tempo detection stay in v1.2." | Same priority order, unchanged. Nothing in this port moves it. | Resolved |
| — | "Session state starts with plain React state. The metronome engine is exposed through `useSyncExternalStore`. No state library." | `ViewModel` + `StateFlow` with `collectAsStateWithLifecycle()` (N5). The *shape* is deliberately the same: one session object, a read-only snapshot flow, no state library, no DI framework. | Resolved |
| D8 | "Foreground only. No foreground service, no background audio, no new Android permissions. R15 to R17." | Same, and it is easier to keep natively: `DefaultLifecycleObserver.onStop` stops the run, `FLAG_KEEP_SCREEN_ON` holds the screen while running, no service, and the manifest declares no permission at all (N7, N9). | Resolved |
| D9 | "A song is created from the metronome screen through the save form of R18; nothing picks an existing song." | Same. There is no song library and no picker. | Resolved |
| D10 | "Tabs with two areas: Metronome and Setlists. Decided rather than deferred, because three screens with no stated entry point would stall weekend 2 on a layout choice." | Same two areas, as a Compose `NavigationBar` over a `NavHost` with two top-level destinations and one nested setlist-detail destination (N6). | Resolved |
| D11 | "Resolved: the save form of R18 asks which setlist receives the song when more than one exists, with exactly one it appends there and asks nothing, and with none the naming step creates the list first. No list is preselected." | Same, and it stays structural: the picker reads `listSetlists()` at save time and has no default, because a silent first-row default is the defect `0.1c` L5 reports. | Resolved |

### 4.2 Native-only decisions

| ID | Decision | Why | Status |
|----|----------|-----|--------|
| N1 | **Tick clock on `AudioTrack` low-latency, Kotlin-first, with a gated Oboe escalation.** A dedicated thread writes blocks with a blocking `write()`; the beat grid is a frame origin plus `beatIndex * samplesPerBeat`; the click is mixed into the block at the exact frame offset. Oboe 1.10.x over JNI is adopted **only** if measured onset jitter on the owner's Pixel 10 fails the §8 thresholds (drift ≤ 5 ms over 60 s at 120 BPM, p95 ≤ 10 ms). | Google's latency guidance recommends Oboe for the lowest latency and Oboe's own FAQ blesses `AudioTrack` in `PERFORMANCE_MODE_LOW_LATENCY` for generated content; the content here is a 30 ms synthesized click, not a sampler. Kotlin-only means no NDK, no JNI boundary, no second language in the build, and every non-audio piece stays JVM-testable. | **Resolved as the starting point**, escalation OPEN until T16 measures. |
| N2 | **Persistence: raw SQLite DDL through `androidx.sqlite`, preserving today's schema and `user_version` migrations exactly.** Rejected: **Room** (its annotation model cannot express the schema's `check` constraints — `bpm between 30 and 300`, `measure in ('2/4','3/4','4/4','6/8')`, `duration_seconds between 1 and 3599`; foreign-key cascade and `unique(setlist_id, position)` are expressible, `check` is not, so a Room port would quietly move enforcement into the domain and lose the constraint the source's contract suite deliberately exercises against real SQLite). Rejected: **SQLDelight** (it *would* preserve the `check` constraints and generate Kotlin, but it adds a code generator and a `.sq` build step, and rewrites the DDL into its own dialect, where a two-table schema with one `alter table` gains little). The repository seam and the contract suite are identical either way, so this decision is reversible without touching R1–R21. | The schema is the contract. `SPEC.md` §6's `check` clauses are not decoration: `odd/tasks/0.1b.md` T13 records that the battery "meets real CHECKs, the real cascade and the real `unique(setlist_id, position)` with no test dependency and no mock". | Resolved |
| N3 | **Domain purity enforced by module, not by convention.** A Gradle module `:core-domain` applies `kotlin("jvm")` only. It has no Android Gradle Plugin, no `android.*` on its compile classpath, and its tests are plain JUnit on the JVM. Purity of the *clock* (no time read, no IO) is enforced by two mechanical checks: an API shape where every function takes its time and its interval as parameters, and a `PurityTest` that reads the module's own sources and fails on `System.currentTimeMillis`, `System.nanoTime`, `java.io`, `java.nio`, `java.util.Random`, `kotlinx.coroutines` or `android.`. Detekt's `ForbiddenImport` is the second gate. | The source proves R9 "mechanically", because "a React Native import would fail to load" in its node jest project (`SPEC.md` §9). A Kotlin module with no Android plugin gives the same proof one level stronger: the import does not fail a test, it fails to compile. | Resolved |
| N4 | **UI strings live in one Kotlin object `Strings`, not in `res/values/strings.xml`.** Functions for interpolated copy, a `plurals`-equivalent helper (`songsText(count)`) written once, `const val` for fixed copy. | D6's promise is "a later Spanish translation is a change to one table and touches no component". `res/values/strings.xml` would split that table across XML with no compile-time typing and would drag in locale plumbing the spec explicitly does not want. A Kotlin object is JVM-testable (MUTED_INK-style colour constants and copy both), and its interpolations cannot drift from a row to a form. | Resolved |
| N5 | **State: one `ViewModel` per app session plus read-only `StateFlow`s.** `MetronomeSessionViewModel` owns BPM, measure, running, beat index and the setlist cursor; it exposes `StateFlow<MetronomeState>` and `StateFlow<...>` for the repository-backed lists. UI collects with `collectAsStateWithLifecycle()`. The audio engine is *owned by* the ViewModel and never by a composable. | Same shape as `src/state/appSession.tsx` + `metronomeEngine.ts`, without a state library. One long-lived owner is what makes R12 and R15–R17 expressible: there is one `running` flag and both the focus controller and the lifecycle observer mirror it. | Resolved |
| N6 | **Navigation: `NavHost` + `NavigationBar`**, two top-level destinations (`metronome`, `setlists`) and one nested `setlist/{id}` detail. Back from the detail returns to the list. | D10. Navigation Compose 2.9.7 is the current first-party answer; a `NavigationBar` maps 1:1 to the source's two tabs. | Resolved |
| N7 | **Playback lifecycle: foreground only.** No foreground service, no `MediaSession`, no `WAKE_LOCK`, no permissions in the manifest. A `DefaultLifecycleObserver` registered on the process's `ProcessLifecycleOwner` calls the session's ordinary `stop()` from `onStop`. | D8 and R15, with less machinery than the source needed: the source's `foregroundLifecycle.ts` polls app state, where Android delivers `onStop` to a lifecycle observer directly. | Resolved |
| N8 | **Ducking: `AudioManager.requestAudioFocus(AudioFocusRequest)` with `AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK`, `setWillPauseWhenDucked(false)`, requested on start and abandoned on stop.** On `AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK` the click's gain is scaled down (a duck, not a stop); on `AUDIOFOCUS_LOSS` the run stops and focus is abandoned. The focus listener is registered before the first request and lives for the app's lifetime. | R16/R17 and the source's hard-won finding (`odd/tasks/0.1b.md` L5): on Android the configuration *is* the request, so holding it while stopped ducks other people's music while the metronome merely sits open. One path from running to focus-released, driven by the session's own `running`. | Resolved |
| N9 | **Keep awake: `FLAG_KEEP_SCREEN_ON` on the window**, set while `running` and cleared when it stops, via the activity's `window`. No `WakeLock`. | R15, natively, with no permission and no lock to leak. | Resolved |
| N10 | **Signing: `keystore.properties` at the repository root, read in `app/build.gradle.kts`.** Four keys — `storeFile`, `storePassword`, `keyAlias`, `keyPassword` — the file and the keystore gitignored; a release build fails with a clear message when the file is missing, and a debug build does not. | ADR-0007's decision, adapted: there is no `prebuild` step to survive, so the config plugin that existed only to re-inject the signing config into a regenerated project is not needed — a tracked `build.gradle.kts` *is* the durable file. Every other part of ADR-0007 stands: own key, outside the repository, backed up, and the password in no tracked file. | Resolved |
| N11 | **The drift harness is its own JVM module `:tools:driftlog`**, with a `main` that drives the pure clock over a virtual 60 seconds at 120 BPM and prints beat index, timestamp and interval plus a summary drift line. | `SPEC.md` §8's instrument A, and the equivalent of `scripts/ticklog.ts` (`odd/tasks/0.1b.md` T07). Living in a JVM module rather than in the app is what lets `./gradlew :tools:driftlog:run` be the weekend-1 exit criterion with no device. | Resolved |
| N12 | **Package id and app name: still open (D4).** Candidate: `com.danielneira.setronomo`, which the source's `app.json` already declares, and which makes the native build an in-place upgrade if the same key signs it. | Not the implementer's to choose: `SPEC.md` §11 lists D4 as open and needed before the first APK. | **OPEN** |

---

## 5 Rules R1–R21

Every rule is quoted verbatim from `../Setronomo/SPEC.md` §5. Under each: one line saying
where it lives natively and how it is tested. The §5 "Enforcement" paragraph is also
carried, because it states what each test is allowed to claim:

> **Enforcement.** Each rule is written as a failing test before its implementation. R7 and
> R8 additionally run against the shared repository contract suite in `test/contract/`. The
> remaining rules — R1 to R6 and R9 to R14 — live in the pure-domain jest project, where the
> absence of a React Native runtime is itself part of the proof for R9. R15 to R20 are
> behaviour rules with no pure-domain surface: they are covered by the repository contract
> suite where they touch data (R18, R19) and by device verification for the audio behaviour
> (R15, R16, R17), which cannot be asserted in jest. R21 spans both: its column is asserted
> by the contract suite and its `m:ss` conversion is a pure function in the domain project,
> beside the rest of the arithmetic.

**R1.** BPM is an integer from 30 to 300 inclusive. Out-of-range input clamps to the nearest bound and the screen shows the clamped value. This applies to increment, decrement, direct numeric entry and tap tempo. A direct-entry value that is empty or not numeric is rejected and the previous BPM is kept unchanged.

- **Lives in** `:core-domain` `tempo.kt` (`clampBpm`, `increment`, `decrement`); the parse-and-reject branch is `bpmEntry.kt`'s pure reducer, and the readout is `MetronomeScreen`. **Tested by** JVM tests for both bounds, exactly-30, exactly-300, non-integer input and the clamp reflected in the returned value, plus Compose tests for in-range, clamped-low, clamped-high, empty and non-numeric entry (T02, T19).

**R2.** The measure decides ticks per bar and accent position: 2/4 gives 2 ticks, 3/4 gives 3, 4/4 gives 4, and 6/8 gives 6 ticks grouped as 3 plus 3, with an accent on tick 1 and a second accent on tick 4. Every other tick is plain. There are exactly two accent levels, accent and plain.

- **Lives in** `:core-domain` `measure.kt` (`ticksPerBar`, `accentAt`, `Accent` enum of exactly two values); painted by `BeatDots` and consumed by the audio engine's per-tick level choice. **Tested by** a JVM test with an explicit expected accent array per measure, including 6/8 accenting ticks 1 and 4 and nothing else (T03, T13, T20).

**R3.** Changing the measure while running stops playback, keeps the current tempo, resets the beat index to 1, and the next start begins at beat 1.

- **Lives in** `MetronomeSessionViewModel.setMeasure` → the session's shared `haltPlayback` path, reaching the engine's ordinary `stop()`. **Tested by** JVM state tests driving the session with a fake engine and a fake clock, plus Compose tests that the dots show beat 1 after a measure change both stopped and running (T12, T20, T14).

**R4.** Tap tempo sets BPM to the rounded value of 60000 divided by the mean of the last up to four valid intervals. The first tap only records a timestamp and produces no interval. An interval longer than 2000 ms starts a new series, and the tap that breaks the series becomes the first tap of the new one. An interval shorter than 200 ms is discarded and does not break the series. Fewer than two taps leave BPM unchanged. The result clamps per R1.

- **Lives in** `:core-domain` `tapTempo.kt`, a reducer that takes its timestamps as input and never reads a clock. **Tested by** JVM tests with injected timestamps for the first-tap case, the four-interval mean, the two-second series break, the discarded sub-200 ms interval, one tap only, and the R1 clamp; plus a Compose test that drives the series through the screen with injected timestamps (T04, T19).

**R5.** Saving requires a non-empty trimmed name of at most 60 characters. BPM and measure come from the current session and are not editable in the save form. Duplicate names are allowed.

- **Lives in** `:core-domain` `song.kt` (`SONG_NAME_MAX = 60`, `validateSongName` returning a trimmed value), and in `SaveSongDialog`'s capture of `{ bpm, measure }` when it *opens* rather than when Save is pressed. **Tested by** JVM tests for empty, whitespace-only, 60 characters, 61 characters and a trimmed return value; Compose tests for the inline message, the read-only preview, and the duplicate-name case flowing through the repository contract (T05, T18, T23).

**R6.** Loading a song sets BPM and measure exactly as stored, resets the beat index to 1, and leaves the metronome stopped.

- **Lives in** `MetronomeSessionViewModel.loadSong`, which goes through the same `haltPlayback` early-return the source uses. **Tested by** the repository contract suite for what "as stored" means plus JVM state tests, and by Compose tests that one tap on a row loads it stopped and at the stored values (T09, T22).

**R7.** Saved songs and setlists survive an app restart.

- **Lives in** the SQLite implementation and migration 1. **Tested by** the shared contract suite over both implementations, plus T28's device check: write, `adb shell am force-stop`, relaunch, rows still there.

**R8.** Deleting a song removes its row and leaves the surviving positions contiguous starting at 1, and does not change the metronome session state of BPM, measure, running or beat index.

- **Lives in** `SqliteSetlistRepository.deleteSong` (renumber inside one transaction) and `InMemorySetlistRepository.deleteSong`; the second half lives in the session, which is not touched by a delete. **Tested by** the contract suite for the positions half and by Compose tests that the session's readout is unchanged by a delete (T09, T10, T22).

**R9.** Every domain function is pure: same input, same output, no timers, no storage, no I/O, no clock read. The domain layer must not import `react`, `react-native` or any `expo-*` module.

- **Lives in** `:core-domain`, a `kotlin("jvm")` module with no Android plugin. **Tested by** two mechanical proofs: an `android.*` import in that module fails to compile, and `PurityTest` scans its sources for clock reads, IO packages and coroutines and fails on any hit (T01, T06, T07).

**R10.** Changing BPM while running takes effect from the next beat without resetting the bar position, and never skips a beat.

- **Lives in** `:core-domain` `clock.kt`'s tempo segments — a tempo change opens a new segment at the first beat not yet committed to audio, so committed beats keep their frames — plus the audio engine's "next uncommitted beat" boundary. **Tested by** a JVM test where BPM changes mid-bar and every beat timestamp and bar position is asserted across the change, plus an engine test with a recording double (T06, T12, T14).

**R11.** Start from stopped always begins at beat 1.

- **Lives in** `MetronomeSessionViewModel.start`, which anchors a new origin and sets the beat index to 1. **Tested by** JVM state tests and the drift harness's first-beat assertion (T06, T07, T12).

**R12.** Stop keeps BPM, measure and beat index; it only stops audio.

- **Lives in** `MetronomeSessionViewModel.stop`: flush the audio engine, keep the snapshot. **Tested by** JVM state tests, and by Compose tests that Start/Stop inside the setlist keeps BPM, measure and beat index (T12, T22).

**R13.** Setlist order is stored as an explicit integer position, and reordering neither loses nor duplicates a song.

- **Lives in** `moveSong` on the repository seam, implemented as a swap that parks the setlist's positions on negatives inside one transaction. **Tested by** the contract suite — a moved song keeps its own values, nothing disappears, nothing appears twice (T09, T10, T22).

**R14.** Setlist advance moves to the next song, loads it per R6 and leaves the metronome stopped. At the last song, advance is disabled.

- **Lives in** `SetlistDetailViewModel.advance` plus the disabled state of the `Next song` control. **Tested by** Compose tests: advance loads the next song stopped, and the control is disabled at the last song (T22).

**R15.** Playback is foreground only. While the metronome is running the screen stays awake. When the app leaves the foreground, playback stops, and the session keeps its BPM, measure and beat index per R12.

- **Lives in** N7's `DefaultLifecycleObserver` and N9's `FLAG_KEEP_SCREEN_ON`. **Tested by** a JVM test over a fake lifecycle owner and a fake window flag holder, plus T28's device evidence — no unit test can claim that Android delivered `onStop` or that the screen stayed lit.

**R16.** When another app is playing audio, the click plays and the other app's audio is ducked. Our click is never silenced in favour of the other app.

- **Lives in** N8's focus request and the gain scale on `AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK`. **Tested by** JVM tests over a fake `AudioManager` and a fake engine: focus is requested on start, abandoned on stop, requested again on a second start, never touched by a beat, and a duck event scales gain instead of stopping. Whether the duck *sounds* like a duck is T28's device fact.

**R17.** An audio interruption, such as an incoming call or another app taking audio focus, stops playback and leaves it stopped. Playback never resumes automatically.

- **Lives in** the same focus listener: `AUDIOFOCUS_LOSS` calls the session's ordinary `stop()`. **Tested by** JVM tests that a loss stops the session, that a loss while stopped changes nothing, and that five further seconds of fake clock after a loss starts nothing. The `shouldResume`-shaped hint has no native counterpart to ignore, which is one fewer thing to get wrong.

**R18.** A song is created from the metronome screen: the save form asks for the song name, captures the current BPM and measure, and appends the song to the end of a setlist. With exactly one setlist that list receives the song and the form asks nothing else. With two or more, the form lists them and the song goes to the one chosen: no list is preselected, and saving with no destination chosen writes nothing and says a setlist has to be picked. With no setlist at all, Save asks for the list's name through the same form the Setlists screen creates with, then appends the song to the list it made. Saving the same name and tempo twice creates two rows, and editing or deleting one leaves the other unchanged.

- **Lives in** `SaveSongDialog` plus `SetlistNameDialog` (the same composable the Setlists screen creates with), reading `listSetlists()` at save time. **Tested by** the contract suite for the duplicate-row half and a Compose suite for the four destination cases — one list, two or more with nothing chosen, two or more with a choice, zero lists — with a refused `listSetlists()` surfacing as a message rather than a fallback (T09, T23).

**R19.** Deleting a setlist deletes the setlist and every song in it.

- **Lives in** the schema's `on delete cascade` and the repository's `deleteSetlist`. **Tested by** the contract suite over both implementations, including a real-SQLite run where the cascade is the database's and not the repository's (T09, T10).

**R20.** Deleting a setlist or a song asks for confirmation first, in a dialog that names what goes: a setlist's dialog names the setlist and the number of songs that will be deleted with it, a song's dialog names the song. Cancelling changes nothing, in either case.

- **Lives in** `ConfirmDialog`, an in-app composable rather than `AlertDialog`-free improvisation — its *content* is the rule, so both answers must be testable. **Tested by** Compose tests that assert each dialog's exact sentence, that Cancel leaves every row where it was, and that only confirming removes anything (T21, T22).

**R21.** A song's duration is optional. When set, it is a whole number of seconds from 1 to 3599 inclusive, stored as `duration_seconds` per §6 and shown as minutes and seconds — `3:45`, and `0:45` under a minute — on the song row and in the edit form. A song without one is valid and shows no duration rather than a placeholder, and editing a song may set, change or clear it. The save form does not ask for a duration; R18's one-field form is unchanged.

- **Lives in** `:core-domain` `duration.kt` (`formatDuration`, `parseDuration`, the 1..3599 range), migration 2's column, and the song row / edit form. **Tested by** JVM tests on the bounds and the `m:ss` format and parse, the contract suite for round trip, null, set and clear, a migration test that opens a version-1 database and finds every duration empty, and Compose tests that a duration-less song shows nothing rather than a placeholder (T08, T11, T24).

---

## 6 Architecture

Four layers, with dependencies pointing inward, mirroring `SPEC.md` §4:

```text
ui (Compose) → state (ViewModel + StateFlow) → domain (:core-domain, pure Kotlin)
                                        ↑
                        data (repository) + platform (audio, lifecycle, window)
```

The source's diagram is `screens → state → domain ← data/platform adapters`; the arrow
directions are identical. The difference is that "inward" is now a Gradle module boundary
that the compiler enforces, not only a lint rule.

### Modules

```text
Setronomo-Android/
  settings.gradle.kts
  build.gradle.kts
  gradle/libs.versions.toml            version catalog: every pin above
  gradle/wrapper/                      the wrapper (the build's own invariants)
  core-domain/                         kotlin("jvm") ONLY — no Android, no exceptions
    build.gradle.kts
    src/main/kotlin/com/danielneira/setronomo/domain/
      tempo.kt measure.kt tapTempo.kt song.kt duration.kt clock.kt bpmEntry.kt
    src/test/kotlin/com/danielneira/setronomo/domain/
      TempoTest.kt MeasureTest.kt TapTempoTest.kt SongTest.kt DurationTest.kt
      ClockTest.kt PurityTest.kt
  app/                                 com.android.application + Compose
    build.gradle.kts                   signing config (N10), versionCode/versionName
    src/main/AndroidManifest.xml       no <uses-permission>, portrait, no service
    src/main/kotlin/com/danielneira/setronomo/
      MainActivity.kt                  sets content, window flags, lifecycle observer
      ui/AppNavHost.kt                 NavHost + NavigationBar (N6)
      ui/strings/Strings.kt            the one table (N4)
      ui/ink/Ink.kt                    MUTED_INK and the shared colour constants
      ui/components/Control.kt BeatDots.kt ConfirmDialog.kt
      ui/metronome/MetronomeScreen.kt SaveSongDialog.kt BpmEntryDialog.kt
      ui/setlists/SetlistsScreen.kt SetlistDetailScreen.kt SetlistNameDialog.kt
                   EditSongDialog.kt
      state/MetronomeSessionViewModel.kt MetronomeState.kt SetlistViewModels.kt
            AppSession.kt              one owner for engine, database, focus, lifecycle
      data/SetlistRepository.kt InMemorySetlistRepository.kt
           SqliteSetlistRepository.kt Migrations.kt Seed.kt SqliteDriver.kt
      platform/audio/ClickSamples.kt AudioTrackEngine.kt BeatScheduler.kt
      platform/AudioFocusController.kt KeepAwakeController.kt ForegroundObserver.kt
      platform/RepositoryProvider.kt
    src/test/kotlin/...               state and data tests, contract battery (JVM)
    src/androidTest/kotlin/...        Compose UI tests + device-risk tests
  tools/driftlog/                      JVM main, `./gradlew :tools:driftlog:run` (N11)
  docs/
    adr/0001-tick-clock.md             the port's own ADR, with the measured numbers
    adr/0002-persistence.md            N2, written when T10 lands
    adr/0003-release-signing.md        N10, adapted from ADR-0007
    parity.md                          the R#/task checklist that §14 seeds
  README.md
  IMPLEMENTATION_PLAN.md
```

### The four layers

**Domain — `:core-domain`, pure Kotlin, no Android imports.** The same six concerns as the
source's `src/domain/`: `tempo.kt` (R1), `measure.kt` (R2), `tapTempo.kt` (R4), `song.kt`
(R5), `duration.kt` (R21) and `clock.kt` (R9–R12). `clock.kt` keeps the source's exact
shape: an origin, a list of `TempoSegment`s, and `beatsBetween(origin, segments, window,
measure)` returning every beat whose absolute time falls in the window, each with its
`beatIndex` and accent. **Nothing in this module reads a clock.** Time arrives as a
parameter; that is what makes R9 a compile-time fact and R11 testable with no device.

**State — ViewModel + StateFlow.** `MetronomeSessionViewModel` owns BPM, measure, running
and the beat index, and exposes `StateFlow<MetronomeState>`; `SetlistsViewModel` and
`SetlistDetailViewModel` expose `StateFlow` views of the repository.
`AppSession` constructs the one engine, the one repository and the platform observers, and
releases them together — the analogue of `src/state/appSession.tsx`, kept because two
areas act on one session (`odd/tasks/0.1b.md` T15's reason).

Two source findings transfer as structural decisions:

- **The snapshot is one object, replaced only when it changes.** The source needed a frozen,
  referentially stable snapshot because `useSyncExternalStore` re-renders forever otherwise
  (`docs/audio.md`, "State decisions worth knowing"). `StateFlow` gives the same property
  natively by dropping equal values, so the *rule* survives and the hand-rolled cache does
  not.
- **The stale-list defect is designed out, not fixed again.** `odd/tasks/0.1b.md` L14
  records a setlists list reading `3 songs` after a save that worked, because the screen
  read its rows once and the tabs kept it mounted, and the fix added a focus-triggered
  reload. Here the lists are `StateFlow`s from the repository, so a write from the
  metronome screen updates the composed list with no focus event, no revision counter and
  no hook. T21 keeps a test for it anyway (save through the metronome destination while the
  setlists destination is composed, then assert the count moved), because a regression in
  the flow wiring would look identical to L14.

**Data — `SetlistRepository` + two implementations + one contract suite.** The seam is the
source's, method for method (`SPEC.md` D5, `odd/tasks/0.1b.md` T12):

```text
listSetlists(): List<Setlist>
createSetlist(name): Setlist
renameSetlist(id, name)
deleteSetlist(id)
listSongs(setlistId): List<Song>
getSong(id): Song?
createSong(setlistId, SongValues): Song
updateSong(id, SongValues)
deleteSong(id)
moveSong(id, direction: MoveDirection)
```

Both implementations are built against one parameterised contract battery, in-memory first.
The seed is *values* in `data/Seed.kt` — `SEED_SETLIST_NAME = "Example list"` and the three
songs — imported by the in-memory constructor and by migration 1, so the two first runs
cannot drift (`odd/tasks/0.1b.md` T12's decision, carried). The database access is behind a
three-call driver (`execute`, `run`, `all`), again like the source's, so the repository
holds every statement and the driver holds none.

**Platform — audio, focus, window, lifecycle.** `AudioTrackEngine` owns a dedicated thread
and the `AudioTrack`; `BeatScheduler` turns the pure grid into block offsets;
`ClickSamples` synthesizes the two buffers; `AudioFocusController` mirrors `running` onto
the focus request and turns a loss into a stop; `KeepAwakeController` mirrors `running` onto
the window flag; `ForegroundObserver` calls `stop()` from `onStop`. None of them is in the
beat path except the engine, and every one of them is driven by the session's own `running`
rather than by a second flag — the source's rule, and the reason `odd/tasks/0.1b.md` L5
could be corrected in one place.

---

## 7 Audio design

The source's chain is `src/domain/clock.ts → metronomeEngine.ts → clickScheduler.ts →
clickSamples.ts`, with `audioLifecycle.ts` and `foregroundLifecycle.ts` beside it, and its
argument lives in `docs/audio.md` and `docs/adr/0001-tick-clock.md`. This section is the
native translation, and it keeps the same three-way error vocabulary the source opens with
because the whole design follows from it:

- **Latency** — a constant output delay. Inaudible as instability, compensatable, not a
  correctness problem.
- **Jitter** — beat-to-beat variation. This is what sounds unstable.
- **Drift** — accumulated error. This is what ruins a rehearsal.

### 7.1 The absolute sample origin

The source's formula, `nextBeatTime = startTime + beatIndex * 60000 / bpm` (ADR-0001), keeps
its shape and changes its unit:

```text
samplesPerBeat = sampleRate * 60 / bpm          // a Double, never an Int
beatFrame(n)   = originFrame + round(n * samplesPerBeat)
```

`originFrame` is the `AudioTrack` frame index of beat 1 of the current run — a
`Long` frame counter, not a wall-clock time. Drift is zero by construction for the same
reason it was before: **no beat depends on the beat before it.** The frame index *is* the
device's own unit, so there is no mapping between two clocks to keep honest — which is the
one place the native design is simpler than the source's.

The source needed a measured `Date.now()` → `AudioContext.currentTime` offset, re-anchored
only forwards, because it had two clocks (`docs/audio.md`, "The mapping onto the audio
clock"). Here there is one: the track's frame counter. `AudioTrack.getPlaybackHeadPosition()`
is used for **progress and underrun detection only** — never to place a beat — so a head
position that lags or truncates cannot move a click. That is a deliberate narrowing of the
source's problem, and it is why trap 5 (§7.4) survives in a strictly weaker form.

`beatFrame` uses `round`, not truncation, so a non-integer `samplesPerBeat` does not bias
every beat in one direction: at 48 kHz and 120 BPM `samplesPerBeat` is exactly 24000, but at
137 BPM it is 21021.897…, and truncating would accumulate ~1 frame per beat. Rounding from
the origin keeps every beat within half a frame of the ideal, which is 10 µs at 48 kHz.

### 7.2 Frame-cursor mixing

The source *schedules a source node*: `AudioBufferSourceNode.start(when)`. There is no such
call here, and this is the biggest mechanical change in the port. The engine does the
opposite:

> Never "schedule a beat". Maintain an absolute **write cursor** and a **frame range**, and
> mix each click's pre-synthesized PCM into the outgoing block at the exact frame offset
> where `beatFrame(n)` falls.

Concretely, on a dedicated `Thread` with priority `THREAD_PRIORITY_URGENT_AUDIO`:

1. Create the track: `AudioTrack.Builder()` with `AudioAttributes` `USAGE_MEDIA` /
   `CONTENT_TYPE_SONIFICATION`, `AudioFormat` `ENCODING_PCM_16BIT` mono at the device's
   native output rate, `setTransferMode(MODE_STREAM)`, `setPerformanceMode(
   PERFORMANCE_MODE_LOW_LATENCY)`, buffer size `2 * minBufferSize`, and `setBufferSizeInFrames`
   once the track reports its real minimum.
2. Compute `blockFrames` as the track's buffer size in frames; the write block *is* the
   control-loop period, so there is no separate 25 ms timer.
3. Loop: while `writeCursor - headFrame < lookaheadFrames` (100 ms), fill one block with
   silence, mix in every beat whose `beatFrame` falls inside `[writeCursor, writeCursor +
   blockFrames)`, then `write(block, 0, blockFrames)` — **blocking**, which parks the thread
   in step with the device instead of on a timer.
4. A beat that spans a block boundary is mixed in both, with the offset computed from
   `beatFrame - blockStartFrame`; the click is 30 ms, longer than one block on many
   devices, so partial mixes are normal and not an error.

The source's lookahead arithmetic keeps its purpose and changes its meaning. There, a 25 ms
timer scheduled 100 ms ahead "so a wake-up delayed by the JS thread still has beats already
committed and none is dropped" (`docs/audio.md`). Here the lookahead is *buffered audio*:
100 ms of frames already handed to the track. A slow fill loop cannot drop a beat, because
the beat is mixed when its frames are filled, not when a timer fires.

### 7.3 Click synthesis — the parameters, verbatim

The source's buffer, unchanged in every number (`docs/audio.md`, "Why the click is
synthesised instead of decoded"; `odd/tasks/0.1b.md` T09):

- **30 ms** long, mono, **synthesized at the device's own output sample rate.**
- **Accent:** 1500 Hz, peak **0.7**. **Plain:** 1000 Hz, peak **0.5**.
- **1 ms linear attack**, **6 ms exponential decay**, **2 ms cubed release ending at exactly
  zero.**
- **No asset files.** Nothing bundled, nothing decoded, nothing resampled.
- Two levels only (D3). The accent plays on tick 1 and, on 6/8, on tick 4.

Native specifics: `AudioFormat.ENCODING_PCM_16BIT`, so amplitude is `peak * Short.MAX_VALUE`
and the values are rounded once, at synthesis. The rate comes from
`AudioManager.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)` (falling back to
`AudioTrack.getNativeOutputSampleRate(STREAM_MUSIC)`), read **before** the buffers are built
and cached with them. The `ClickSamples` function is pure Kotlin (`synthesizeClick(rate,
level): ShortArray`) and JVM-tested, because nothing about it needs a device.

### 7.4 The five traps, translated

The source lists five facts "that stop a future change from silently breaking something"
(`docs/audio.md`, "Traps that must survive"). Each is restated for this platform, and each
belongs in the code next to the line it guards.

1. **"Declarations in this library have lied three times."** Native equivalent: **the
   platform's documentation and its constants lie too.** `PERFORMANCE_MODE_LOW_LATENCY` is a
   *request*: `setPerformanceMode` is honoured, silently downgraded, or ignored per device
   and per OEM, and `getPerformanceMode()` after `play()` is the only authority.
   `setBufferSizeInFrames` may return a different value than it was given.
   `getPlaybackHeadPosition()` wraps and, on some devices, resets. Verify on the owner's
   Pixel 10 and cite the observed value, never the doc.
2. **"The click buffer must never pass through a resampler."** Native equivalent:
   **synthesize at the device's own output rate and never resample.** The source's failure
   mode was a decoder whose resampler's filter delay exceeded a 30 ms buffer, returning zero
   frames and reporting a format error. The native version of that mistake is building the
   `ShortArray` at 44.1 kHz on a 48 kHz device "because the file is 44.1" — there is no
   file, and the rate must come from the device property or the click will be pitched and
   time-scaled.
3. **"The first and last samples must be exactly zero."** Unchanged, and asserted on the
   `ShortArray` in a JVM test. A buffer that starts or ends on a non-zero sample is a step,
   and a step is a click on top of the click.
4. **"Beats come from the clock, never from a counter."** Native equivalent: **beat frames
   come from the origin, never from the previous beat.** `writeCursor += blockFrames` is
   progress; `beatFrame(n) = originFrame + round(n * samplesPerBeat)` is placement. Adding
   `samplesPerBeat` to the previous beat's frame reintroduces exactly the accumulation the
   origin exists to prevent, and R10's "never skips a beat" stops being structural.
5. **"A re-anchor is an interval."** Native equivalent: **a correction is a beat of the
   wrong length, so it may only move forward.** The source corrected its two-clock offset in
   one direction only: a mapping the audio clock had run past was re-anchored, because those
   beats would otherwise be dropped one by one, and a run merely behind wall time was left
   alone (`docs/audio.md`). Here the only live correction is a **stall**: if the track
   underruns (`getUnderrunCount()` moved) or the fill loop was suspended, the run's grid may
   have fallen behind the write cursor. Then the engine advances the origin to the next
   grid frame at or after the cursor and **counts the skipped beats as dropped** — it never
   replays them late and never squeezes them into one interval to catch up. Re-anchoring
   forward is cheap and honest; re-anchoring backwards is what produced the source's
   −139.333252 ms first interval (`docs/adr/0001-tick-clock.md`, "The defect instrument A
   caught").

### 7.5 Lookahead control loop

```text
thread priority: THREAD_PRIORITY_URGENT_AUDIO
lookaheadFrames: 100 ms worth of frames, computed once from sampleRate
blockFrames:     the track's buffer size in frames

loop until stopped:
  if (writeCursor - headFrame) < lookaheadFrames:
      fill blockFrames of silence
      for each beat whose beatFrame falls in this block: mix at its exact offset
      write(block)            // blocking; this call paces the loop
  else:
      tiny sleep (1 ms)       // only reachable if the track is already ahead
```

The lookahead (100 ms) is deliberately longer than the block, so a delayed fill still has
beats already committed and none is dropped — the same relationship the source's 25 ms
timer had to its 100 ms horizon. A `synchronized` handoff carries `start`, `stop`,
`setBpm` and `setMeasure` from the UI thread into the loop; nothing on the audio thread
allocates after the first block (the block buffer and the two click arrays are reused).

### 7.6 Late beats are dropped, not played late

A beat whose `beatFrame < writeCursor` is **dropped** and counted. It is never written at
`writeCursor` (which would play it late, audibly, and shove the next one), and it never
moves the grid. The counter is surfaced in the on-device drift harness (T16) so a run that
drops beats cannot report a clean drift number without saying so. This is the source's
rule — "a beat whose audio time has already passed is dropped rather than played late"
(`docs/audio.md`) — reached by the same reasoning.

### 7.7 Tempo-change semantics — decided explicitly

The source's decision, which this port adopts: **a BPM change takes effect from the next
beat not yet committed to audio, and committed beats keep their frames.** `clock.kt` opens a
new `TempoSegment` there, so R10's "takes effect from the next beat without resetting the
bar position, and never skips a beat" is structural rather than bookkeeping.

The alternative — **flush the track and reschedule from the new tempo** — is rejected:

- Flushing truncates up to 100 ms of already-committed audio, so a beat that was scheduled
  can vanish: that is exactly the "skips a beat" R10 forbids.
- The re-anchor that follows is a beat of the wrong length (trap 5), so a tempo change would
  be audible as a hiccup at the moment the player least wants one.
- It buys nothing: at the fastest tempo the app supports (300 BPM, a 200 ms beat) the
  100 ms lookahead commits at most one beat ahead, so "next beat" and "next uncommitted
  beat" are the same beat.

**The arithmetic that makes that claim checkable:** `lookaheadMs (100) < minBeatIntervalMs
(60_000 / 300 = 200)`, so at most one beat is ever committed ahead of the clock. If a future
change raises the lookahead past 200 ms, this decision has to be revisited with it — that is
why the two constants live next to each other with this paragraph cited.

### 7.8 Audio focus, ducking and interruption

- **Request per run, abandon per stop.** `AudioFocusRequest.Builder(AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)`
  with `setWillPauseWhenDucked(false)`, built once and reused; requested when the session
  starts and abandoned when it stops. The source's finding, carried: on Android the
  configuration *is* the request, so holding it while stopped would duck other people's
  music while the metronome merely sits open, which R16 does not ask for.
- **Duck ≠ stop.** `AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK` scales the click's gain (to 0.3 of
  nominal) on the audio thread; it does not stop the run and does not abandon focus. R16
  says our click is never silenced in favour of the other app, so the gain never reaches
  zero here.
- **`AUDIOFOCUS_LOSS` is a stop** (R17), through the session's ordinary `stop()`, which
  abandons focus on the same path — "one path from running to focus released, not a second
  one kept in sync beside it" (`docs/audio.md`).
- **The listener is registered before the first request** and lives for the app's lifetime,
  because requesting focus is what makes Android start calling back, and a listener
  registered afterwards can miss an interruption delivered while the request was in flight.
- **Never auto-resume** (R17). The session has no paused state to resume from, so there is
  no resume path to test and no hint to ignore.

### 7.9 Foreground only, and the screen

`ForegroundObserver` on `ProcessLifecycleOwner` calls `stop()` from `onStop` (R15) and
`KeepAwakeController` sets `FLAG_KEEP_SCREEN_ON` while `running` (R15). Both mirror the
session's own `running`, both land in the same `stop()` that keeps BPM, measure and beat
index (R12), and neither adds a permission, a service or a wake lock (D8).

### 7.10 What cannot be proven without a device

Carried verbatim in intent from `odd/tasks/0.1b.md` T10a: "whether the native interruption
event is delivered, whether the duck sounds like a duck with another app playing music, and
whether the other app's audio comes back up when the click stops" are device facts. Add, for
this platform: whether `PERFORMANCE_MODE_LOW_LATENCY` was actually granted, whether the
screen stayed on, and whether the onset jitter on the owner's Pixel 10 passes §8's
thresholds. T28 is where those are recorded, with the device model and the commit.

---

## 8 Data model

### 8.1 The schema, as the source's migration 1 writes it

Quoted from `../Setronomo/src/data/migrations.ts`, which is `SPEC.md` §6 as executable DDL:

```sql
create table setlist (
  id text primary key,
  name text not null,
  created_at text not null,
  updated_at text not null
);

create table song (
  id text primary key,
  setlist_id text not null references setlist(id) on delete cascade,
  name text not null,
  bpm integer not null check (bpm between 30 and 300),
  measure text not null check (measure in ('2/4', '3/4', '4/4', '6/8')),
  position integer not null,
  song_key text,
  created_at text not null,
  updated_at text not null,
  unique (setlist_id, position)
);
```

And migration 2, which is one statement and nothing else:

```sql
alter table song add column duration_seconds integer check (duration_seconds between 1 and 3599);
```

`SPEC.md` §6's constraints on the shape, all preserved:

- The key column is `song_key`, **never** `key`, "to avoid the SQL and React `key` prop
  collision". In Kotlin the property is `songKey`; the reason to keep the column name is
  that a shared database or a later export must not be a special case.
- `duration_seconds` is **whole seconds in an integer**, not `m:ss` text: "`3:45` is the
  display format R21 fixes, never the stored value."
- **A song belongs to exactly one setlist.** The same song in two setlists is two
  independent rows, and editing one does not change the other.
- **Setlists list in creation order, and a setlist's songs list in `position` order.**
- **Deleting a setlist deletes its songs**, through the cascade.
- The first run seeds one setlist named `Example list` with three songs: `Song 1` at 120 in
  4/4, `Song 2` at 100 in 3/4 and `Song 3` at 90 in 6/8 — "the three measures differ so the
  seeded list exercises the measure path before anyone has edited it."

### 8.2 Mapping to Kotlin

| SQL | Kotlin |
|---|---|
| `id text primary key` | `String`, an opaque generated id (`UUID.randomUUID().toString()`), never a sequence — the source's `newRowId(prefix)` |
| `name text not null` | `String` (length is R5's, enforced in the domain, not in the column — `odd/tasks/0.1b.md` T12's decision) |
| `bpm integer not null check (bpm between 30 and 300)` | `Int`, wrapped by `Tempo`'s range in the domain; the `check` is a backstop that documents the column |
| `measure text ... check (measure in (...))` | `Measure` enum (`TWO_FOUR`, `THREE_FOUR`, `FOUR_FOUR`, `SIX_EIGHT`) with a `wire: String` (`"2/4"` …) for storage and display |
| `duration_seconds integer check (... 1 and 3599)` | `Int?`; `null` is "no duration", never `0` |
| `position integer not null, unique (setlist_id, position)` | `Int`, 1-based within its setlist |
| `song_key text` | `String?`, always `null` in this milestone (no UI) |
| `created_at` / `updated_at text not null` (ISO 8601) | `Instant`, written as `Instant.toString()`. Ordering leans on it (see 8.4) |
| `setlist_id text not null references setlist(id) on delete cascade` | `setlistId: String`; the cascade is the database's, and `PRAGMA foreign_keys = ON` is set on every connection open |

`java.time` needs core-library desugaring below API 26; that is one build flag, recorded in
§13 rather than guessed at here.

### 8.3 Migrations

`user_version` is the gate, exactly as in the source: `0` or absent → migration 1 (create,
seed, set `user_version = 1`), then migration 2 (`alter table`, set `user_version = 2`),
all inside one `begin immediate` … `commit` with a rollback on failure. A database already
at 2 is left untouched, so **a seed the user deleted stays deleted** and a second run writes
nothing.

The seed is *values* in `data/Seed.kt`, imported by both the in-memory constructor and
migration 1:

```kotlin
const val SEED_SETLIST_NAME = "Example list"
val SEED_SONGS = listOf(
  SeedSong(name = "Song 1", bpm = 120, measure = Measure.FOUR_FOUR, position = 1),
  SeedSong(name = "Song 2", bpm = 100, measure = Measure.THREE_FOUR, position = 2),
  SeedSong(name = "Song 3", bpm = 90,  measure = Measure.SIX_EIGHT, position = 3),
)
```

The seed stays duration-less, which is "the optional column's own first case rather than an
omission" (`odd/tasks/0.1c.md` T05).

### 8.4 Two invariants the source paid for, carried

1. **Ids are opaque, so creation order cannot lean on them.** `created_at` is floored one
   millisecond above the newest setlist's, because "a fresh migration plus one create inside
   the same tick is the ordinary test case and the two rows would otherwise tie and list in
   id order, which is random" (`odd/tasks/0.1b.md` T13). Native equivalent: compute the next
   `created_at` as `max(now, newestCreatedAt + 1 ms)` inside the same transaction as the
   insert. Relying on `UUID` ordering or on `Instant.now()` collision luck fails the same
   test.
2. **`unique(setlist_id, position)` is checked as each row is written, not deferred.** So
   R8's renumbering and R13's swap **park the setlist's positions on negatives inside one
   transaction before writing the finals**:

   ```sql
   begin immediate;
   update song set position = -position where setlist_id = ?;   -- park, no collision
   -- then write final positions, ascending, one statement per row
   commit;
   ```

   A one-statement `update ... case` swap fails on real SQLite with
   `UNIQUE constraint failed: song.setlist_id, song.position` — "the extra statement is the
   constraint's price rather than a preference" (`odd/tasks/0.1b.md` T13). The in-memory
   implementation must implement the same observable rule (contiguous from 1, no duplicates,
   no loss) even though it has no constraint to satisfy, because the contract suite asserts
   the rule, not the mechanism.

---

## 9 UI

### 9.1 Structure

```text
MainActivity
  AppNavHost                     NavHost(navController, startDestination = "metronome")
    NavigationBar                  two items: Metronome, Setlists   (D10)
    composable("metronome")      → MetronomeScreen
    composable("setlists")       → SetlistsScreen   (list of setlists)
    composable("setlist/{id}")   → SetlistDetailScreen
  Scaffold                        top bar title from Strings, content padding
  overlays (dialogs)              SaveSongDialog, BpmEntryDialog, SetlistNameDialog,
                                  EditSongDialog, ConfirmDialog
```

Portrait only, matching the source's `app.json` — and load-bearing for the same reason
`odd/tasks/0.1b.md` L15 gives: portrait is what keeps the four content-bounded dialogs out
of a row-overflow defect.

### 9.2 Screens and components, mapped 1:1 to `src/screens`

| Source (`../Setronomo/`) | Native | Notes |
|---|---|---|
| `app/_layout.tsx` (two tabs, one session) | `ui/AppNavHost.kt` + `MainActivity.kt` | one `AppSession` above both destinations |
| `app/index.tsx` | `ui/metronome/MetronomeScreen.kt` route | default destination |
| `app/setlists/_layout.tsx`, `index.tsx`, `[id].tsx` | `ui/setlists/SetlistsScreen.kt`, `SetlistDetailScreen.kt` | nested `setlist/{id}` destination |
| `src/screens/MetronomeScreen.tsx` | `ui/metronome/MetronomeScreen.kt` | BPM readout, −/+, four measures, Start/Stop, tap, save, beat dots |
| `src/screens/SetlistsScreen.tsx` | `ui/setlists/SetlistsScreen.kt` | create, rename, delete (R20), song counts |
| `src/screens/SetlistScreen.tsx` | `ui/setlists/SetlistDetailScreen.kt` | load on tap, move up/down, advance, remove, one Start/Stop, current song unmistakable |
| `src/screens/SaveSongModal.tsx` | `ui/metronome/SaveSongDialog.kt` | R5 name field, read-only BPM/measure capture, R18 destination picker, zero-setlist handoff |
| `src/screens/BpmEntryModal.tsx` | `ui/metronome/BpmEntryDialog.kt` | R1 direct entry |
| `src/screens/SetlistNameModal.tsx` | `ui/setlists/SetlistNameDialog.kt` | named once, used by both the Setlists screen and R18's zero-list path |
| `src/screens/EditSongModal.tsx` | `ui/setlists/EditSongDialog.kt` | name, duration (R21) |
| `src/screens/ConfirmDialog.tsx` | `ui/components/ConfirmDialog.kt` | R20's in-app dialog, not `AlertDialog`'s platform post, so both answers are testable |
| `src/screens/Control.tsx` | `ui/components/Control.kt` | one pressable with a painted `visible` symbol and a spoken `label`, `minHeight`/`minWidth` 44 dp |
| `src/screens/BeatDots.tsx` | `ui/components/BeatDots.kt` | `tickInBar`, not a raw `beatIndex`, decides which dot is marked |
| `src/screens/ink.ts` | `ui/ink/Ink.kt` | `MUTED_INK` and the shared colours |
| `src/strings.ts` | `ui/strings/Strings.kt` | the one table (N4) |

Three source findings are UI requirements, not trivia, and are inherited deliberately:

- **The beat indicator derives its dot from `tickInBar`, not from `beatIndex`.** `0.1c` L4
  records the defect: `beatIndex` keeps climbing past the measure (5, 6, 7) while the dots
  compared against a position in `1..ticks`, so only the first bar ever marked a dot — and
  the fake engine in the tests never crossed a bar, so the suite could not see it. The
  native dots take the bar position from the same function that indexes accents, and mark
  nothing while stopped.
- **A symbol control keeps a spoken name, and pins its exact codepoint.** The four glyphs
  (`-`, `+`, `▲`, `▼`) live in `Strings`, a test asserts each is a single codepoint, and the
  accessible name stays the sentence ("Decrease BPM", "Move Song 2 up"). The history is the
  reason: U+23F7 drew a missing-icon box, ASCII `^`/`v` read as a hat next to a letter, and
  a candidate the device font lacks draws a box. The port names its own risk — Roboto has
  these four, and no test can prove the device drew them (T28).
- **An empty field still needs a painted label and a visible placeholder colour.** `0.1c`
  L4 records a placeholder that existed in the accessibility tree and was invisible on the
  sheet, fixed by one shared `MUTED_INK` and a painted label on the duration field. In
  Compose the equivalent is `colors = OutlinedTextFieldDefaults.colors(unfocusedPlaceholderColor = Ink.muted, …)`
  plus the label — a default that is not left to the theme, because the theme is what failed.

Two accessibility obligations the source carries as `accessibilityLabel`/`State` map to
Compose `Modifier.semantics { contentDescription = …; selected = … }` on the same controls:
the measure selector reports its selection, and the current song is identifiable *from the
row itself* rather than from a small label beside it (`0.1c` T03).

### 9.3 The strings table

One object, `Strings`, mirroring `src/strings.ts` section for section — `common`, `format`,
`symbol`, `navigation`, `metronome`, `beatDots`, `bpmEntry`, `songName`, `songDuration`,
`saveSong`, `setlists`, `songs`, `database`, `audio` — with the same policy, quoted from the
source file's header:

> Every user-facing string (D6): a later Spanish translation is a change to this table and
> touches no component. Interpolation is a function, so no screen assembles copy of its own.

Two mechanics are carried because they are the policy's teeth:

- **`songsText(count)` is written once**, so `"1 song"` / `"N songs"` cannot split between a
  row and a dialog — the source's own reason: "One word every screen shares, written once so
  a rename cannot split them."
- **One formatter per displayed value** (`Strings.format.bpm(bpm)`, `Strings.format.measure(m)`,
  `Strings.format.duration(seconds)`) so a row and a form cannot drift.

And one that is *not* carried: there is no `strings.xml`. N4's reason is that the table's
values are functions, and the source's table is what makes `deleteMessage(name, songCount)`
unable to disagree with the row's `songCount(count)`.

---

## 10 Task breakdown

28 tasks. IDs are continuous and stable; the **Mirrors** column names the source task each
one answers, so both source series are traceable task by task — `0.1b` T01–T16 (including
T10a) and `0.1c` T01–T08. Each task is one reviewable work unit, owned by one writer at a
time, landing with its tests and its docs.

Two rules from the source's own discipline apply here unchanged (`odd/tasks/0.1b.md`,
"Order and parallelism", and the review budget it records):

- **Never two writers on one surface.** Tasks that share a file are sequential, and the
  table says so.
- **Roughly 400 authored lines per commit.** A unit that cannot be described by one test
  file and one screen is split before it starts, not after — `0.1c`'s own conclusion after
  two slices came in over budget.

### Milestone 0 — foundation

| ID | Title | Mirrors | Rules | Surfaces | Tests | Commit checkpoint |
|---|---|---|---|---|---|---|
| T01 | Project skeleton and mechanical purity | 0.1b T01 | R9 | `settings.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, `gradle/wrapper/**`, `core-domain/build.gradle.kts`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `.gitignore`, `detekt.yml` | `./gradlew :core-domain:test` runs with no Android artifact on its classpath; a deliberate `import android.util.Log` in `:core-domain` fails to compile; `PurityTest` fails on a planted `System.currentTimeMillis()` call. 4 JVM tests. | `chore(build): gradle skeleton with a pure core-domain module` |

**Done when:** lint-equivalent (detekt) and both test source sets exist, the deliberate
Android import cannot compile, and the pinned SDK levels from the toolchain are written into
`app/build.gradle.kts` and recorded in §3.

### Milestone 1 — the pure domain

| ID | Title | Mirrors | Rules | Surfaces | Tests | Commit checkpoint |
|---|---|---|---|---|---|---|
| T02 | `tempo.kt` — BPM arithmetic | 0.1b T02 | R1 | `core-domain/.../domain/tempo.kt`, `TempoTest.kt` | below 30, above 300, exactly 30, exactly 300, non-integer input, clamp reflected in the return. 8 JVM. | `feat(domain): clamp tempo to R1's bounds` |
| T03 | `measure.kt` — ticks and accents | 0.1b T03 | R2 | `measure.kt`, `MeasureTest.kt` | tick counts for all four measures; an explicit expected accent array per measure, 6/8 accenting 1 and 4 and nothing else; exactly two accent levels. 6 JVM. | `feat(domain): measure ticks and the accent map` |
| T04 | `tapTempo.kt` — interval reduction | 0.1b T04 | R4 | `tapTempo.kt`, `TapTempoTest.kt` | first tap only, four-interval mean, 2000 ms series break, discarded sub-200 ms interval, one tap, R1 clamp; timestamps injected, never read. 9 JVM. | `feat(domain): tap tempo reduces injected intervals` |
| T05 | `song.kt` — name validation | 0.1b T05 | R5 | `song.kt`, `SongTest.kt` | empty, whitespace-only, 60 chars, 61 chars, trimmed return. 5 JVM. | `feat(domain): song name validation` |
| T06 | `clock.kt` — the pure tick clock | 0.1b T06 | R9, R10, R11, R12 | `clock.kt`, `ClockTest.kt`, `PurityTest.kt` | beat index at an elapsed time, absolute frame of beat N, no beat depends on the previous one, table walk of 60 s at 120 BPM with zero accumulated error, R10's mid-bar tempo change with no lost or repeated beat. 12 JVM. | `feat(domain): absolute-origin tick clock with tempo segments` |
| T07 | `:tools:driftlog` — the headless drift log | 0.1b T07 | R9, R11 | `tools/driftlog/build.gradle.kts`, `.../DriftLog.kt`, `settings.gradle.kts` | `./gradlew :tools:driftlog:run` prints 121 beats at exactly 500 ms and a summary line reporting cumulative drift of 0 ms. 3 JVM. | `feat(tools): headless drift log for the pure clock` |
| T08 | `duration.kt` — `m:ss` format and parse | 0.1c T05 (domain half) | R21 | `duration.kt`, `DurationTest.kt` | `3:45`, `0:45` under a minute, the 1 and 3599 bounds, parse of a typed value, reject of a malformed one, null means no duration. 10 JVM. | `feat(domain): optional duration as m:ss` |

**Milestone exit:** `./gradlew :core-domain:test :tools:driftlog:run` proves R1, R2, R4, R5,
R9, R10, R11, R12 and R21's arithmetic with no device and no Android artifact — the source's
weekend-1 exit criterion, reached the same way (`SPEC.md` §10).

### Milestone 2 — data

| ID | Title | Mirrors | Rules | Surfaces | Tests | Commit checkpoint |
|---|---|---|---|---|---|---|
| T09 | Repository seam, in-memory implementation, contract battery | 0.1b T12 | R7, R8, R13, R18, R19 | `data/SetlistRepository.kt`, `data/InMemorySetlistRepository.kt`, `data/Seed.kt`, `app/src/test/.../contract/SetlistRepositoryContract.kt` | one parameterised battery against in-memory first: R8 contiguous renumber, R13 swap loses and duplicates nothing, R18 two rows for the same name and tempo with independent edit and delete, R19 cascade. 22 JVM. | `feat(data): repository seam, in-memory store and contract battery` |
| T10 | SQLite implementation, migration 1 and the seed | 0.1b T13 | R6, R7, R8, R19 | `data/SqliteSetlistRepository.kt`, `data/Migrations.kt`, `data/SqliteDriver.kt`, `test/.../contract/SqliteContractTest.kt` | the identical battery, unchanged, against real SQLite: the `check` constraints fire, the cascade is the database's, `unique(setlist_id, position)` forces the negative-parking renumber, `user_version` makes a second run write nothing and keeps a deleted seed deleted, `created_at` floors above the newest row. 22 JVM + 4 migration tests. | `feat(data): sqlite implementation, migration 1 and seed` |
| T11 | Migration 2 and the duration column | 0.1c T05 (data half) | R21 | `data/Migrations.kt`, `data/SetlistRepository.kt`, both implementations, contract battery | a version-1 database with real rows gains the column with every duration empty; round trip, null, set, change, clear; migration 2 is one `alter table` and touches no other statement. +6 JVM (+6 to the battery). | `feat(data): optional duration column as migration 2` |

**Milestone exit:** the same battery passes twice, against an in-memory store and against
real SQLite, and a version-1 database opens with its rows intact (`odd/tasks/0.1b.md` T13's
Done-when, plus `0.1c` T05's).

### Milestone 3 — session state and audio

| ID | Title | Mirrors | Rules | Surfaces | Tests | Commit checkpoint |
|---|---|---|---|---|---|---|
| T12 | Session state — ViewModel, StateFlow, fake engine | 0.1b T08 | R3, R10, R11, R12 | `state/MetronomeSessionViewModel.kt`, `state/MetronomeState.kt`, `platform/audio/BeatScheduler.kt` (interface only), `app/src/test/.../state/` | measure change while running stops and resets to beat 1 (also while stopped), BPM change keeps the bar position, start always begins at beat 1, stop preserves BPM/measure/beat index, load per R6, `haltPlayback` no-ops when already stopped. Turbine over the `StateFlow`. 14 JVM. | `feat(state): session view model over a fake engine` |
| T13 | Click synthesis | 0.1b T09 | R2, R3 (accent choice) | `platform/audio/ClickSamples.kt`, `app/src/test/.../audio/ClickSamplesTest.kt` | one mono `ShortArray` per level at an injected rate, 30 ms long, peak 0.7 / 0.5 with the accent the louder and the higher, first and last samples exactly zero, a 2000 Hz-adjacent assertion that the plain is 1000 Hz, and a 2 ms release reaching zero. 8 JVM. | `feat(audio): synthesize the two click levels at the device rate` |
| T14 | `AudioTrackEngine` — frame cursor, mixing, control loop | 0.1b T10 | R3, R10, R12, ADR-0001 | `platform/audio/AudioTrackEngine.kt`, `app/src/test/.../audio/BeatMixerTest.kt` | the mixing arithmetic is a pure function tested without a track: a beat inside a block lands at its exact offset, a beat spanning two blocks is mixed in both, a beat before the cursor is dropped and counted, tempo change re-segments at the next uncommitted beat, `samplesPerBeat` rounding keeps 60 s at 137 BPM within half a frame per beat. 12 JVM. Track behaviour on-device is T16's. | `feat(audio): audio track engine with frame-cursor mixing` |
| T15 | Audio focus and interruption | 0.1b T10a | R16, R17, D8 | `platform/AudioFocusController.kt`, `app/src/test/.../platform/AudioFocusControllerTest.kt` | focus requested on start, abandoned on stop, re-requested on a second start, never touched by a beat; duck scales gain and does not stop; `AUDIOFOCUS_LOSS` stops and leaves it stopped, five further fake seconds start nothing; a loss while stopped changes nothing; one release path. 11 JVM. | `feat(audio): duck other apps, stop on interruption` |
| T16 | Drift and jitter measurement, plus the Oboe gate | 0.1b T11 | — (§8 thresholds) | `app/src/androidTest/.../drift/DriftHarness.kt`, `docs/adr/0001-tick-clock.md` | instrument A on device: 60 s at 120 BPM, 121 of 121 beats, drift ≤ 5 ms, p95 ≤ 10 ms, dropped-beat count reported; `getPerformanceMode()` recorded; underrun count recorded. Writes `## Results` with device, OS, commit and a pass/fail. 6 instrumentation tests. | `feat(audio): drift harness and the D1 measurement` |

**Milestone exit:** the audio path exists, the mix arithmetic is proven without a device, and
the device numbers are recorded with the escalation decision (N1) taken explicitly — Oboe
adopted only if the thresholds fail.

### Milestone 4 — screens

| ID | Title | Mirrors | Rules | Surfaces | Tests | Commit checkpoint |
|---|---|---|---|---|---|---|
| T17 | App shell, navigation, strings table | 0.1b T01 (architecture), D10, D6 | — | `MainActivity.kt`, `ui/AppNavHost.kt`, `ui/strings/Strings.kt`, `ui/ink/Ink.kt`, `state/AppSession.kt`, `platform/RepositoryProvider.kt` | both tabs reachable and the setlist detail pops back to the list; `Strings` completeness test (every key present, every interpolation returns non-blank); portrait locked; no `<uses-permission>` in the merged manifest. 7 JVM + 3 UI. | `feat(ui): two-tab shell, session owner and the string table` |
| T18 | Metronome screen and the save form | 0.1b T14 | R1, R2, R3, R5, §7 items 1–2 | `ui/metronome/MetronomeScreen.kt`, `ui/metronome/SaveSongDialog.kt`, `ui/components/Control.kt` | R5's inline message, the read-only BPM/measure capture taken when the dialog opens, Save with nothing but a name typed appends and the readout shows the clamp, Start/Stop runs the session. 10 UI. | `feat(ui): metronome screen and the save form` |
| T19 | BPM direct entry and tap tempo on screen | 0.1c T01 | R1, R4, §7 item 1 | `ui/metronome/BpmEntryDialog.kt`, `MetronomeScreen.kt`, `Strings.kt` | in range, clamped low, clamped high, empty, non-numeric keeps the previous BPM and resets the field; tap series driven with injected timestamps confirming a tempo; the readout is the entry point. 12 UI. | `feat(ui): typed BPM and tap tempo` |
| T20 | Beat dots | 0.1c T02 | R2, R3, R11, §7 item 1 | `ui/components/BeatDots.kt`, `MetronomeScreen.kt` | dots count the measure, 6/8's two accents drawn unlike the plain beats, the marked dot follows `tickInBar` across bars (the `0.1c` L4 defect pinned), nothing marked while stopped, R3's reset shows beat 1 after a measure change stopped and running. 8 UI. | `feat(ui): beat dots driven by the bar position` |
| T21 | Setlists list | 0.1b T15 (list half) | R19, R20 | `ui/setlists/SetlistsScreen.kt`, `SetlistNameDialog.kt`, `ui/components/ConfirmDialog.kt` | create, rename, delete with R20's exact sentence naming the list and its song count, Cancel changes nothing, song counts update when a song is saved from the metronome destination while this one is composed (the L14 defect class). 11 UI. | `feat(ui): setlists list with R20 confirmation` |
| T22 | Setlist detail — the songs inside it | 0.1b T15 (detail half) + 0.1c T03 | R6, R8, R12, R13, R14, R20 | `ui/setlists/SetlistDetailScreen.kt`, `EditSongDialog.kt`, `ConfirmDialog.kt` | one tap loads per R6 with the metronome stopped at the stored values; move up/down keeps order and loses nothing; remove confirms by name and renumbers; advance loads the next song stopped and is disabled at the last; one Start/Stop acts on the session's own `running`, keeps BPM/measure/beat index, and no row exposes a play control; the current song is identifiable from its row. 18 UI. | `feat(ui): setlist detail with load, move, advance and one Start/Stop` |
| T23 | Save destination, and saving with no setlist | 0.1c T04 + T08 | R5, R18, R19, §7 item 2 | `ui/metronome/SaveSongDialog.kt`, `SetlistNameDialog.kt`, `Strings.kt` | one setlist appends with no picker; two or more lists every one in creation order and stores in the chosen one with the others unchanged; Save with nothing chosen writes nothing and says a setlist has to be picked; zero setlists opens the naming step, then appends to the list it made; a cancel keeps the typed name and writes nothing; a refused `listSetlists()` is a message, never a fallback to the first row. 14 UI. | `feat(ui): the save form asks which setlist receives the song` |
| T24 | Optional duration on the row and in the edit form | 0.1c T05 (UI half) | R21 | `ui/setlists/SetlistDetailScreen.kt`, `EditSongDialog.kt`, `Strings.kt` | a duration-less song shows nothing rather than a placeholder, `3:45` and `0:45` render, typing set/change/clear round-trips, the save form still asks for one field only, and the empty field keeps a painted label and a visible placeholder colour. 9 UI. | `feat(ui): optional song duration, set and cleared` |
| T25 | Keep awake and the foreground stop | 0.1b T10a (foreground half) | R15 | `platform/KeepAwakeController.kt`, `platform/ForegroundObserver.kt`, `MainActivity.kt` | the window flag is set while running and cleared on stop; a fake lifecycle owner's `onStop` stops the session and keeps BPM/measure/beat index; nothing is set while stopped. 6 JVM. | `feat(platform): keep the screen awake while running, stop on background` |
| T26 | Comment and documentation review | 0.1c T06 | — | `core-domain/.../clock.kt`, `platform/audio/AudioTrackEngine.kt`, `platform/audio/ClickSamples.kt`, `domain/tapTempo.kt`, `domain/tempo.kt`, `docs/` | every comment in those five files read against the source's comment policy (`docs/adr/0005-comment-and-documentation-policy.md`): a trap, a boundary, a native behaviour or a pointer; rationale in `docs/`, not code; a removed rationale points at its new home. No test path touched. 0 new tests; the existing battery is the evidence. | `docs: comment review against ADR-0005` |

### Milestone 5 — release and evidence

| ID | Title | Mirrors | Rules | Surfaces | Tests | Commit checkpoint |
|---|---|---|---|---|---|---|
| T27 | Local signing and the release APK | 0.1b T16 | — | `app/build.gradle.kts`, `keystore.properties` (gitignored), `.gitignore`, `docs/adr/0003-release-signing.md`, `README.md` | `./gradlew :app:assembleRelease` produces a signed, self-contained APK; `apksigner verify` shows v2 and the owner's key; with `keystore.properties` moved away the release build **fails with a clear message** and `assembleDebug` still configures and builds; the password appears in no tracked file. 2 build-behaviour checks. | `feat(release): locally signed release APK` |
| T28 | Device evidence gates and parity sign-off | 0.1c T07 | — | `docs/parity.md`, `docs/adr/0001-tick-clock.md`, `README.md` | the device checklist below, run by the owner on his phone, recorded with device model, OS version and commit, then a parity statement per R#. | `docs: device evidence and parity sign-off` |

**T28's device checklist** — every item is a fact no JVM or Compose test can answer:

1. **Drift and jitter, instrument A** — 60 s at 120 BPM, drift ≤ 5 ms, p95 ≤ 10 ms, dropped
   beats 0 (`SPEC.md` §8).
2. **Drift and jitter, instrument B** — one clean 60-second recording with onsets counted.
   The source's two failed attempts and the reason are recorded in
   `docs/adr/0001-tick-clock.md` ("Instrument B — pending"): a contaminated room, and a
   capture chain whose file duration did not match its wall clock at any sample rate. The
   operator check that comes out of that is carried: compare the wall clock against
   `ffprobe`'s duration before analysing, and refuse a take that disagrees. **§8's rule
   stands: the spike may not be declared passed without instrument B.**
3. **`PERFORMANCE_MODE_LOW_LATENCY` actually granted** — record `getPerformanceMode()`.
4. **Ducking (R16)** — with another app playing at normal volume, every beat audible and none
   dropped while that app plays noticeably quieter; Stop brings it back to full volume.
5. **Interruption (R17)** — a music app taking focus stops the click and it does not resume;
   an incoming call if a second phone can be found, which is the trigger the source records
   as its honest gap (`odd/tasks/0.1b.md` L6).
6. **Keep awake (R15)** — the screen does not dim during a long run; switching away stops
   playback and keeps BPM, measure and beat index.
7. **Persistence (R7)** — write, `am force-stop`, relaunch, rows still there.
8. **The glance checks** — the dots' accent and current beat readable at arm's length, the
   current song unmistakable from its row, the four symbol glyphs actually drawn.
9. **Migration on a live database** — if D4 resolves to the same package id and key, a
   version-1 database written by the React Native app opens under the native build with
   every row intact and every duration empty.

**Order and parallelism.**

- T01 unblocks everything. Until the module boundary and both test source sets exist, no
  task can prove itself.
- T02–T05 are independent of each other. T06 depends on T03. T06 must precede T07 and T12.
  T08 is independent.
- T09 is independent of the domain work and may run in parallel with T02–T08, owned by a
  different writer. T10 depends on T09; T11 depends on T10.
- T12 depends on T06. T13 is independent. T14 depends on T12, T13 and T06. T15 depends on
  T12 and T14. T16 depends on T14 and T15.
- T17 depends on T12. T18 depends on T12 and T17. T19 and T20 both build the metronome
  control area, so they are sequential, T19 first — the numeric field changes the layout the
  dots sit above. T21 depends on T10 and T17. T22 depends on T21. T23 touches the save form
  T18 builds, so it follows T18, T19 and T20. T24 touches the detail screen T22 builds, so
  it follows T22.
- T25 depends on T12 only. T26 runs last among code tasks, because it reviews code that has
  stopped moving. T27 depends on T17 and the manifest. T28 is last, and nothing merges to a
  release branch before its run.
- **Surface conflicts.** `ui/metronome/SaveSongDialog.kt` is touched by T18 and T23, so they
  are sequential. `ui/setlists/SetlistDetailScreen.kt` is touched by T22, T24 and T21's
  count test, so T22 → T24. `core-domain/.../clock.kt` is touched by T06 and T26, so T26 is
  after T06. `Strings.kt` is touched by T17, T19, T23 and T24: sequential in that order.

---

## 11 Testing strategy

The source's strategy is one jest install with two projects, the second of which *is* the
proof of R9 (`SPEC.md` §9). The native translation keeps the two-suite split and strengthens
the first half.

### 11.1 Suites

| Suite | Runs with | What it is allowed to claim |
|---|---|---|
| **Domain** (JVM) | `./gradlew :core-domain:test` | R1, R2, R4, R5, R9, R10, R11, R12, R21's arithmetic. No Android artifact is on the classpath, so the absence of a runtime *is* the proof of R9 — a stronger form of the source's node jest project, because an Android import fails to compile rather than to load. |
| **Data** (JVM) | `./gradlew :app:testDebugUnitTest` | The repository contract battery, parameterised over the in-memory implementation and real SQLite. R6–R8, R13, R18, R19, R21's column. **Open:** whether Robolectric's SQLite surfaces `check` violations identically to a device (see §13); if not, the SQLite runner moves to `androidTest` and `./gradlew :app:connectedDebugAndroidTest` becomes part of the required loop. |
| **State** (JVM) | `./gradlew :app:testDebugUnitTest` | R3, R10, R11, R12, R15's plumbing, R16, R17 — over fake engines, fake clocks, a fake `AudioManager` and a fake window flag holder. Turbine asserts the `StateFlow` emissions. |
| **Audio arithmetic** (JVM) | `./gradlew :app:testDebugUnitTest` | The click waveform (trap 3), the block-mixing offsets, the late-beat drop, tempo re-segmentation. Nothing about what the device did. |
| **UI** (instrumentation) | `./gradlew :app:connectedDebugAndroidTest` | R1's screen paths, R2's rendering, R3's reset, R4 through the screen, R5, R6, R8, R12–R14, R18's four destination cases, R20's exact sentences, R21's display. Compose UI tests, no screenshot assertions. |
| **Drift** (JVM main + instrumentation) | `./gradlew :tools:driftlog:run` and T16's harness | The pure grid at exactly 500 ms with 0 ms drift (no device), and instrument A's device numbers. |
| **Device evidence** | a human, a phone | R15, R16, R17 and the four remaining facts of §7.10. Recorded in `docs/parity.md`, never asserted by a test. |

### 11.2 What each suite may not claim

The source is explicit and this port keeps it: "self-measured JS timestamps are not
evidence" (ADR-0001), and "whether the native interruption event is delivered, whether the
duck sounds like a duck … are device facts" (`odd/tasks/0.1b.md` T10a). Natively the same
line falls in the same place: a JVM test can prove the controller requests
`AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK` and that a loss stops the session; it cannot prove
Android delivered the loss. A Compose test can prove the glyph's codepoint; it cannot prove
the device drew it.

### 11.3 Counts, as goals rather than claims

Nothing here is built, so these are the numbers each task aims at, summed by milestone. They
exist so a task that lands at a third of its budget is noticed.

| Milestone | Tasks | JVM tests | Instrumentation tests |
|---|---|---|---|
| 0 foundation | T01 | 4 | — |
| 1 domain | T02–T08 | 53 | — |
| 2 data | T09–T11 | 54 | 4 (migration) |
| 3 state and audio | T12–T16 | 45 | 6 (drift harness) |
| 4 screens | T17–T26 | 13 | 85 |
| 5 release and evidence | T27–T28 | — | — |
| **Total** | **28** | **~169** | **~95** |

For scale, the source's own trajectory is recorded in `odd/tasks/0.1c.md`: `280 → 295 → 309
→ 318 → 321 → 328 → 364` jest tests in suites `21 → 28`, plus 29 spike tests, reaching 380 in
30 suites. A native port with ~264 automated tests is the same order of magnitude, which is
the sanity check the number is for.

### 11.4 Test-first discipline

Unchanged from the source, and not negotiable per task:

1. **RED** — the behaviour-level test for the rule, watched failing, with every observable
   effect asserted: exit code where a command is involved, the exact string from `Strings`
   where copy is involved, and that a rejected input leaves stored rows and session state
   unchanged. Through the public interface, never internal storage.
2. **GREEN** — the minimum implementation.
3. **PRESERVE** — one test per existing behaviour that shares the changed code, and, when a
   shared helper or parser changes, one differential check of a command the task did not
   name.
4. **REFACTOR** — clarity only, focused tests green.

A rule's text is the test's specification. Where a rule names examples — R21's `3:45` and
`0:45`, R20's dialog sentences, R18's "no list is preselected" — those exact strings are
what the test asserts, because they are the rule.

---

## 12 Release

The artifact is an APK a bandmate installs from the group chat, signed locally, exactly as
ADR-0007 decides for the React Native app. The adaptation is that there is no `prebuild`
step: `app/build.gradle.kts` is a tracked file, so the reason ADR-0007 needed a config plugin
— "`npx expo prebuild --clean` deletes it before every build, so anything written into
`android/app/build.gradle` by hand … survives until the next prebuild and then lies" — does
not exist here.

### 12.1 Signing

`keystore.properties` at the repository root, gitignored, with four keys:
`storeFile`, `storePassword`, `keyAlias`, `keyPassword`. Read in `app/build.gradle.kts`:

```kotlin
val keystoreProperties = rootProject.file("keystore.properties")
android {
  signingConfigs {
    if (keystoreProperties.exists()) {
      create("release") {
        val p = Properties().apply { keystoreProperties.inputStream().use { load(it) } }
        storeFile = file(p.getProperty("storeFile"))
        storePassword = p.getProperty("storePassword")
        keyAlias = p.getProperty("keyAlias")
        keyPassword = p.getProperty("keyPassword")
      }
    }
  }
  buildTypes {
    release {
      signingConfig = signingConfigs.findByName("release")
        ?: error("keystore.properties is missing: a release APK needs the owner's key.")
    }
  }
}
```

ADR-0007's four consequences carry verbatim in intent, and they are the reason this is a
decision rather than a detail:

- **The keystore and its password live outside the repository**, under `~/.keys/setronomo/`,
  absolute and never copied in; `.gitignore` covers the properties file and the keystore
  formats.
- **A missing properties file fails a release build and nothing else.** "An unsigned release
  APK installs nowhere, but requiring the release keystore to configure a debug build would
  break a fresh clone for no reason" (`odd/tasks/0.1b.md` T16). The `error(...)` above is
  evaluated only when the release variant is configured.
- **The key is the single point of identity.** Losing it and the password means a new package
  identity: Android refuses the update over the previous APK and every bandmate uninstalls
  first. It must be backed up somewhere that is neither the repository nor the laptop.
- **Never sign a release with the debug key.** It is per-machine with a public password, so
  "signed" would mean nothing and it fails silently.

**Key reuse, if D4 resolves to the source's package id.** Signing with the *same* keystore
the React Native release used makes the native APK an in-place upgrade: same package, higher
`versionCode`, same signer, so Android keeps the app's data directory and the port's
migration 1/2 read the database the RN build wrote. That is the desirable outcome and the
reason T28's item 9 exists. A different key with the same package id is the worst case —
Android refuses to install, and the bandmate must uninstall, losing rows. A different package
id is the clean-but-lossy option: two apps, two databases.

### 12.2 Versions

Start aligned with the source so the two artifacts are comparable, then count up:
`versionName "0.1.0"`, `versionCode 1` — the values `app.json` carries today (`version`
`0.1.0`, `android.versionCode` `1`). Every beta bump both: `versionCode` monotonically, never
reused, because it is the only thing that makes an install an upgrade; `versionName` as
`0.1.<n>` while parity is the goal. Both are `gradle.properties` values read by
`app/build.gradle.kts`, so a release bump is one edit and not a hunt.

### 12.3 Artifact and checks

- `./gradlew :app:assembleRelease` → `app/build/outputs/apk/release/app-release.apk`.
- `apksigner verify --print-certs` shows the v2 scheme and `CN=Setronomo, O=Setronomo`, as
  the source's ADR-0007 records for the RN APK if the same key is reused.
- Install on two devices, one non-developer's, over the previous build where item 9 applies.
- The README carries the decision log the source's T16 requires — the measured drift number,
  why SQLite, why no backend, and what the port changed and did not change.

---

## 13 Open decisions and risks

### 13.1 Open

| # | Question | Why it is open | Gate |
|---|---|---|---|
| 1 | **D4 — app name and Android package id** | `SPEC.md` §11 lists it open and needed before the first APK. Candidate `com.danielneira.setronomo`, already in the source's `app.json`. The consequence (in-place upgrade and kept data vs two apps) is §12.1's. | Owner's decision before T27. |
| 2 | **Compose BOM, Kotlin and AGP pins** | A plan is not a lockfile. BOM 2026.02.01 (material3 1.4.0), Kotlin 2.3.10 and AGP 8.13.2 are what was verified in February 2026, and an AGP 9.x line already exists in the docs. | T01 pins them and writes the pins into `libs.versions.toml` and §3. |
| 3 | **`minSdk` / `targetSdk` / `compileSdk`** | The policy is decided (`SPEC.md` §3: keep the floor, do not raise it) but the numbers come from Expo's Gradle defaults, which are not tracked in the source repository because `android/` is regenerated. | T01 reads them from the source's generated project and writes them down before any UI code exists. |
| 4 | **Oboe escalation** | Kotlin-first is the recommendation (N1). The gate is measured, not argued. | T16: adopt Oboe 1.10.x + JNI only if instrument A's or B's numbers fail drift ≤ 5 ms/60 s or p95 ≤ 10 ms on the owner's Pixel 10. |
| 5 | **Robolectric and SQLite `check` fidelity** | Whether a Robolectric-backed `android.database.sqlite` raises `SQLiteConstraintException` on the same violations a device does. N2 depends on the constraints firing somewhere real. | T10: verify with one planted out-of-range insert; if it does not fire, move the SQLite runner to `androidTest`. |
| 6 | **`java.time` and API level** | `Instant` needs core-library desugaring below API 26. Whether it is needed depends on item 3. | T01, together with item 3. |
| 7 | **Song row edit/delete affordance** | `SPEC.md` §11 leaves "whether edit/delete on the song row is a swipe or an explicit menu button" open, bounded by §7's "never a hidden long press". | T22. Recommendation: an explicit row menu button, because a swipe is undiscoverable at a dark rehearsal and the source's own history shows the cost of a control a glance cannot find. |
| 8 | **Instrument B capture chain** | The source's chain time-compressed every take by 0.80–0.892, which would fabricate drift (`docs/adr/0001-tick-clock.md`, "Instrument B — pending"). A loopback or a chain whose file duration matches its wall clock is needed. | T28 item 2. Until then D1's verdict stays open, exactly as it is in the source. |

### 13.2 Risks

- **`AudioTrack` onset jitter on the target device may exceed the thresholds.** This is the
  port's central technical risk and the reason N1 has an escalation gate rather than a
  preference. Mitigation: the mix arithmetic is proven on the JVM first, so a jitter failure
  is isolated to the device layer when it happens.
- **The `check` constraints are the only part of the schema a wrong persistence choice would
  silently lose.** N2's rejection of Room is the mitigation; T10's planted-violation test is
  the proof.
- **The audio thread is where a real bug would be most expensive.** Out-of-scope writing,
  allocation per block and a non-blocking write that spins are the three ordinary mistakes;
  the design pre-allocates, reuses the block buffer, and lets `write()` block.
- **Device evidence depends on a person and a phone.** Every R15–R17 claim and both §8
  instruments are human-and-hardware facts. This is unchanged from the source and is not a
  defect of the plan; it is why T28 exists as its own task rather than a line in another one.
- **Two apps with one package id and two keys would brick the update path** (§12.1). It is
  a decision risk, not a code risk, and it is D4's.
- **The port can drift from the source.** Mitigation: every rule is quoted from `SPEC.md`
  rather than restated, `docs/parity.md` is the checklist, and the source repository is
  read-only from this tree.

---

## 14 Parity traceability

The checklist this section seeds is `docs/parity.md`, filled in as each task lands. It is a
plan-time table now, which is what "plan only" means.

### 14.1 Rules R1–R21

| Rule | Native home | Task(s) | Proven by |
|---|---|---|---|
| R1 | `domain/tempo.kt`, `domain/bpmEntry.kt` | T02, T18, T19 | JVM + UI |
| R2 | `domain/measure.kt` | T03, T13, T20 | JVM + UI |
| R3 | `MetronomeSessionViewModel.setMeasure` | T12, T14, T20 | JVM + UI |
| R4 | `domain/tapTempo.kt` | T04, T19 | JVM + UI |
| R5 | `domain/song.kt`, `SaveSongDialog` | T05, T18, T23 | JVM + UI |
| R6 | `MetronomeSessionViewModel.loadSong` | T09, T22 | contract + UI |
| R7 | SQLite + migration 1 | T10, T28 | contract + device |
| R8 | `deleteSong` in both implementations | T09, T10, T22 | contract + UI |
| R9 | `:core-domain` module boundary | T01, T06, T07 | compile + `PurityTest` |
| R10 | `domain/clock.kt` tempo segments | T06, T12, T14 | JVM |
| R11 | `MetronomeSessionViewModel.start` | T06, T07, T12, T20 | JVM |
| R12 | `MetronomeSessionViewModel.stop` | T12, T22 | JVM + UI |
| R13 | `moveSong` + negative parking | T09, T10, T22 | contract + UI |
| R14 | `SetlistDetailViewModel.advance` | T22 | UI |
| R15 | `ForegroundObserver`, `KeepAwakeController` | T25, T28 | JVM + device |
| R16 | `AudioFocusController` | T15, T28 | JVM + device |
| R17 | `AudioFocusController` loss → stop | T15, T28 | JVM + device |
| R18 | `SaveSongDialog` + `SetlistNameDialog` | T09, T23 | contract + UI |
| R19 | schema cascade + `deleteSetlist` | T09, T10, T21 | contract + UI |
| R20 | `ui/components/ConfirmDialog.kt` | T21, T22 | UI |
| R21 | `domain/duration.kt`, migration 2, row + edit form | T08, T11, T24 | JVM + contract + UI |

### 14.2 Decisions

| ID | Where it lands |
|---|---|
| D1 | §4.1, §7.1–§7.6, `docs/adr/0001-tick-clock.md` (T16) |
| D2 | §2 OUT, §4.1 |
| D3 | §4.1, §7.3, T13 |
| D4 | §4.1, §12.1, §13.1 item 1 — **OPEN** |
| D5 | §4.1, §6, T09–T11, `docs/adr/0002-persistence.md` |
| D6 | §4.1, §9.3, N4, T17 |
| D7 | §4.1 |
| D8 | §4.1, §7.9, N7, T25 |
| D9 | §4.1, T23 |
| D10 | §4.1, N6, §9.1, T17 |
| D11 | §4.1, §5 R18, T23 |
| N1–N12 | §4.2 |

### 14.3 The five traps

| Trap | Native statement | Where guarded |
|---|---|---|
| 1 — declarations lie | the platform's docs and constants lie too (`PERFORMANCE_MODE_LOW_LATENCY` is a request) | §7.4 item 1, T16 records `getPerformanceMode()`, T28 item 3 |
| 2 — never resample the click | synthesize at the device's own output rate, no asset, no decoder | §7.3, §7.4 item 2, T13 |
| 3 — first and last sample exactly zero | unchanged | §7.4 item 3, `ClickSamplesTest` (T13) |
| 4 — beats from the clock, not a counter | frames from the origin, never from the previous beat | §7.1, §7.4 item 4, T06 and T14 |
| 5 — a re-anchor is an interval | a stall correction only moves forward and counts the beats it drops | §7.4 item 5, §7.6, T14, T16 |

### 14.4 Both task series

| Source task | Source milestone | Native task(s) |
|---|---|---|
| T01 Baseline hygiene | 0.1b | T01 |
| T02 `tempo.ts` | 0.1b | T02 |
| T03 `measure.ts` | 0.1b | T03 |
| T04 `tapTempo.ts` | 0.1b | T04 |
| T05 `song.ts` | 0.1b | T05 |
| T06 `clock.ts` | 0.1b | T06 |
| T07 headless tick log | 0.1b | T07 |
| T08 `metronomeEngine.ts` | 0.1b | T12 |
| T09 click samples | 0.1b | T13 |
| T10 `clickScheduler.ts` | 0.1b | T14 |
| T10a audio session lifecycle | 0.1b | T15 (focus/interruption), T25 (foreground) |
| T11 spike harness and ADR results | 0.1b | T16 |
| T12 repository interface, in-memory, contract suite | 0.1b | T09 |
| T13 SQLite, migration 1 and seed | 0.1b | T10 |
| T14 metronome screen and save modal | 0.1b | T18 |
| T15 setlists and the songs inside them | 0.1b | T21, T22 |
| T16 release | 0.1b | T27 |
| T01 BPM direct entry and tap tempo | 0.1c | T19 |
| T02 beat dots | 0.1c | T20 |
| T03 Start/Stop inside the setlist | 0.1c | T22 |
| T04 saving when no setlist exists | 0.1c | T23 |
| T05 optional song duration | 0.1c | T08 (domain), T11 (data), T24 (UI) |
| T06 comment review | 0.1c | T26 |
| T07 device verification, then the merge | 0.1c | T28 |
| T08 choosing the setlist a saved song goes into | 0.1c | T23 |

Every source task in both series maps to at least one native task, and every native task
maps back: 17 source tasks in `0.1b` (T01–T16 plus T10a) and 8 in `0.1c` are answered by
28 tasks, with no gap and no task that answers nothing.
