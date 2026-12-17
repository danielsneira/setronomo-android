# Setronomo Android — phased roadmap for orchestrated sessions

Execution order for unattended sessions on this host: one task per ~30-minute session. The
plan of record is [`../IMPLEMENTATION_PLAN.md`](../IMPLEMENTATION_PLAN.md); this file only
orders it, never restates it, and loses on any conflict. Rule text is quoted, not paraphrased.

## Phases

Every task below is one task of the plan's `§10 Task breakdown`, or half of one where a single
session cannot finish it; nothing here is scope the plan does not have. The split rule is the
closing paragraph of `## Session protocol`.

### P0 — Development environment / project scaffold

The owner's rule: the environment is the first step in each directory. This phase builds this
directory's environment — the Gradle build, the pure module boundary that *is* the proof of
R9, the app module and its manifest — before any behaviour exists. Each later session that
opens a new module or directory authors that directory's build and config files first in the
same session (`:tools:driftlog` in P1.7, `docs/adr/` in P2.7), for the same reason.
`.gitignore` already exists; P5.1 extends it.

- [x] P0.1 — Pin every tool of §3 in `gradle/libs.versions.toml` and write the pins back into §3.
  Ref: §10 T01, §3, §13.1 items 2, 3 and 6
- [x] P0.2 — Add the Gradle wrapper and `settings.gradle.kts` declaring `:core-domain`, `:app` and `:tools:driftlog`.
  Ref: §10 T01, §6 "Modules", §3
- [x] P0.3 — Add the root `build.gradle.kts` and `detekt.yml` with the `ForbiddenImport` gate on `:core-domain`.
  Ref: §10 T01, §5 R9, N3
- [x] P0.4 — Configure `core-domain/build.gradle.kts` as `kotlin("jvm")` only, with JUnit 5 and both test source sets.
  Ref: §10 T01, §5 R9, §11.1
- [x] P0.5 — Write `PurityTest`, scanning the module's own sources for clock reads, IO, `Random`, coroutines and `android.`.
  Ref: §10 T01, §5 R9, N3
- [x] P0.6 — Configure `app/build.gradle.kts` — AGP, Compose BOM, SDK levels, `versionName`/`versionCode` — and record the SDK levels in §3.
  Ref: §10 T01, §3, §12.2, §13.1 item 3
- [x] P0.7 — Write `app/src/main/AndroidManifest.xml`: portrait only, no `<uses-permission>`, no service.
  Ref: §10 T01, N7, D8, §9.1

Exit: `./gradlew :core-domain:test` runs with no Android artifact on its classpath, a planted
`import android.util.Log` cannot compile and `PurityTest` fails on a planted clock read
(§10 T01's Done-when). Every one of those three is recorded under `## Verification debt`, not
claimed.

### P1 — The pure domain

Every rule that is arithmetic, with no device and no Android artifact on the classpath
(§10 Milestone 1).

- [x] P1.1 — Write `tempo.kt` (`clampBpm`, `increment`, `decrement`) and `TempoTest` against R1.
  Ref: §10 T02, §5 R1
- [x] P1.2 — Write `measure.kt` (`ticksPerBar`, `accentAt`, the two-level `Accent`) and `MeasureTest`.
  Ref: §10 T03, §5 R2
- [x] P1.3 — Write `tapTempo.kt` as a reducer over injected timestamps, and `TapTempoTest`.
  Ref: §10 T04, §5 R4
- [x] P1.4 — Write `song.kt` (`SONG_NAME_MAX`, `validateSongName`) and `SongTest`.
  Ref: §10 T05, §5 R5
- [x] P1.5 — Write `clock.kt`'s grid half: origin, beat index at an elapsed time, absolute frame of beat N, and the 60 s table walk.
  Ref: §10 T06, §5 R9 and R11, §7.1
- [x] P1.6 — Add `clock.kt`'s tempo segments: R10's mid-bar BPM change with no lost or repeated beat.
  Ref: §10 T06, §5 R10, §7.7
- [x] P1.7 — Create the `:tools:driftlog` module and its `main` that prints 121 beats and a 0 ms drift summary.
  Ref: §10 T07, N11, §11.1
- [x] P1.8 — Write `duration.kt` (`formatDuration`, `parseDuration`, the 1..3599 range) and `DurationTest`.
  Ref: §10 T08, §5 R21

Exit: `:core-domain:test` plus `:tools:driftlog:run` prove R1, R2, R4, R5, R9, R10, R11, R12
and R21's arithmetic with no device and no Android artifact (§10 Milestone 1's exit, the
source's weekend-1 criterion reached the same way). Both commands go to `## Verification debt`.

### P2 — Data

One seam, two implementations, one contract battery, and the schema treated as the contract
(§10 Milestone 2, §8).

- [x] P2.1 — Write the model types and the `SetlistRepository` seam, with `Seed.kt` holding the seed values.
  Ref: §10 T09, §6 "The four layers — Data", §8.2, §8.3
- [x] P2.2 — Write `InMemorySetlistRepository` against the seam.
  Ref: §10 T09, §8.4
- [x] P2.3 — Write the parameterised contract battery and its in-memory runner (R7, R8, R13, R18, R19).
  Ref: §10 T09, §11.1
- [x] P2.4 — Write `SqliteDriver`'s three calls and `Migrations.kt` migration 1 with `user_version`, the seed and `foreign_keys = ON`.
  Ref: §10 T10, §8.3
- [x] P2.5 — Write `SqliteSetlistRepository`: cascade delete, contiguous renumber, negative-parking swap, `created_at` floor.
  Ref: §10 T10, §8.4
- [x] P2.6 — Add the SQLite contract runner and the four migration tests.
  Ref: §10 T10, §11.1
- [x] P2.7 — Prove the `check` constraints fire with a planted out-of-range insert and write `docs/adr/0002-persistence.md`.
  Ref: §13.1 item 5, N2, §6 "Modules"
- [x] P2.8 — Add migration 2's `duration_seconds` across the seam, both implementations and the battery.
  Ref: §10 T11, §5 R21, §8.3

Exit: the same battery passes twice, against an in-memory store and against real SQLite, and
a version-1 database opens with its rows intact (§10 Milestone 2's exit). Deferred: the whole
battery, the migration tests and the planted-violation test need a JVM test run.

### P3 — Session state and audio

One session object over a fake engine first, then the click and the frame cursor
(§10 Milestone 3, §7).

- [x] P3.1 — Write `MetronomeState`, the `BeatScheduler` interface and the fake engine the state tests drive.
  Ref: §10 T12, N5, §6 "The four layers — State"
- [x] P3.2 — Write `MetronomeSessionViewModel`'s start, stop and BPM entry points, with R11 and R12 tests.
  Ref: §10 T12, §5 R11, R12
- [x] P3.3 — Add R3's measure change, R6's `loadSong`, R10's mid-bar change and the `haltPlayback` early return, asserted with Turbine.
  Ref: §10 T12, §5 R3, R6, R10, §11.1
- [x] P3.4 — Write `ClickSamples`: two mono `ShortArray`s at an injected rate, 30 ms, peak 0.7 and 0.5, zero first and last samples.
  Ref: §10 T13, §7.3, §14.3 trap 3
- [x] P3.5 — Write the pure beat-mixing function and `BeatMixerTest`: exact block offset, a beat spanning two blocks, a late beat dropped and counted, re-segmentation at a tempo change.
  Ref: §10 T14, §7.2, §14.3 traps 4 and 5
- [x] P3.6 — Write `AudioTrackEngine` around the mixer: one dedicated thread, blocking `write()`, a reused block buffer, the underrun count.
  Ref: §10 T14, N1, §7.5, §7.6
- [x] P3.7 — Write `AudioFocusController`: request on start, abandon on stop, duck by gain, `AUDIOFOCUS_LOSS` stops and stays stopped.
  Ref: §10 T15, N8, §5 R16 and R17, §7.8
- [x] P3.8 — Write the instrumentation `DriftHarness` and `docs/adr/0001-tick-clock.md` with its Results section left for the Mac run.
  Ref: §10 T16, §7.10, §13.1 items 4 and 8

Exit: the audio path exists, the mix arithmetic is proven without a device, and the device
numbers with the Oboe escalation decision (§10 Milestone 3's exit) are recorded as debt until
the Mac runs the harness.

### P4 — Screens

Two Compose destinations and the dialogs that carry the rules, in dependency order
(§10 Milestone 4, §9).

- [x] P4.1 — Write `Strings.kt` — the one typed table — and its completeness test.
  Ref: §10 T17, N4, D6, §9.3
- [x] P4.2 — Write `Ink.kt` and `AppNavHost.kt`: two top-level destinations and the nested `setlist/{id}` detail.
  Ref: §10 T17, N6, D10, §9.1
- [x] P4.3 — Write `MainActivity`, `AppSession` and `RepositoryProvider` so one session owner sits above both destinations.
  Ref: §10 T17, §6 "The four layers — State", §9.2
- [x] P4.4 — Write `Control.kt`: one pressable, an optional painted symbol, a spoken label and the 44 dp floor.
  Ref: §10 T18, §9.2
- [x] P4.5 — Write `MetronomeScreen`: BPM readout, −/+, the four measures, Start/Stop and the save and tap entry points.
  Ref: §10 T18, §9.2
- [x] P4.6 — Write `SaveSongDialog`: R5's name field, the read-only BPM/measure capture taken when it opens, Save and Cancel.
  Ref: §10 T18, §5 R5
- [x] P4.7 — Write `BpmEntryDialog` and the readout entry point, with R1's parse-and-reject branches.
  Ref: §10 T19, §5 R1, §6 "Modules"
- [x] P4.8 — Add the tap-tempo surface driven by injected timestamps, through R4's series.
  Ref: §10 T19, §5 R4
- [x] P4.9 — Write `BeatDots` from `tickInBar`: nothing marked while stopped, 6/8's two accents drawn unlike the plain beats.
  Ref: §10 T20, §5 R2, R3 and R11, §9.2
- [x] P4.10 — Write `ConfirmDialog` with R20's two exact sentences.
  Ref: §10 T21, §5 R20
- [x] P4.11 — Write `SetlistsScreen` and `SetlistNameDialog`: create, rename, delete with R20's confirmation, live song counts.
  Ref: §10 T21, §5 R19 and R20, §9.2
- [x] P4.12 — Write `SetlistDetailScreen`'s rows: one-tap load per R6 and the row's edit/delete affordance.
  Ref: §10 T22, §5 R6 and R8, §13.1 item 7
- [x] P4.13 — Add move up/down (R13) and advance (R14, disabled at the last song) to the detail screen.
  Ref: §10 T22, §5 R13 and R14
- [x] P4.14 — Add the detail screen's one Start/Stop over the shared session and make the current song unmistakable.
  Ref: §10 T22, §5 R12, §9.2
- [x] P4.15 — Write `EditSongDialog` for the song's name.
  Ref: §10 T22, §5 R5
- [x] P4.16 — Add R18's destination picker: every setlist in creation order, nothing preselected, nothing written without a choice.
  Ref: §10 T23, §5 R18, D11
- [ ] P4.17 — Add R18's zero-setlist path: hand off to `SetlistNameDialog`, then append to the list it made.
  Ref: §10 T23, §5 R18 and R19
- [ ] P4.18 — Add R21's duration to the song row and the edit form, including set, change and clear.
  Ref: §10 T24, §5 R21
- [ ] P4.19 — Write `KeepAwakeController` and `ForegroundObserver`: the window flag while running, `onStop` stops the session.
  Ref: §10 T25, N7 and N9, §5 R15, §7.9
- [ ] P4.20 — Review the comments in the five named files against the source's policy and move rationale into `docs/`.
  Ref: §10 T26

Exit: every screen and dialog of §9 exists with its tests authored, and the UI suite
(`./gradlew :app:connectedDebugAndroidTest`) is the first thing the Mac owes.

### P5 — Release and evidence

The signed artifact and the device facts no test can answer (§10 Milestone 5, §12, §14).

- [ ] P5.1 — Add N10's release signing config and its missing-`keystore.properties` error, and extend `.gitignore`.
  Ref: §10 T27, N10, §12.1
  Owner answer: com.danielneira.setronomo.
- [ ] P5.2 — Write `docs/adr/0003-release-signing.md` carrying ADR-0007's four consequences.
  Ref: §10 T27, §12.1
- [ ] P5.3 — Move `versionName`/`versionCode` into `gradle.properties` and write the README's decision log.
  Ref: §10 T27, §12.2, §12.3
- [ ] P5.4 — Seed `docs/parity.md` from §14: one line per rule, per decision and per task series.
  Ref: §10 T28, §14
- [ ] P5.5 — Run T28's device checklist on the Mac and record the observed evidence per R#.
  Ref: §10 T28, §13.1 item 8, §13.2
  Device-only: the session authors the checklist and everything authoring can produce here,
  records the run under `## Verification debt`, and postpones the run itself for the owner's Mac.

Exit: the first `versionName 0.1.0` release is built and its device evidence recorded, which
is 0.1b plus 0.1c parity. Both are `Postponed:` items on this host — the artifact and its device
evidence wait for the owner's Mac; the pull request from `develop` to `main` is logged the same
way and never opened by a session.

## Session protocol

One session, one task, in this order:

1. Read `AGENTS.md` in this repository, then this file's `## Phases` from the top.
2. Take the **first unchecked task that is not marked `Postponed:`**. Read every section its
   `Ref:` line names in `IMPLEMENTATION_PLAN.md` before writing anything — the rules R1–R21 are
   the specification.
3. Implement the task completely: the code **and** its tests in the same session, the test
   written first in intent, asserting the exact strings the rule names.
4. Never run a Gradle task, a build, a test run or a device procedure on this host. Record each
   one under `## Verification debt` with the exact command that will run it.
5. Check the box only when the authoring is complete — every surface the task names exists and
   its tests are written. A deferred run is not a failing task.
6. Append one `- [ ] P3.1 — `MetronomeState`, `BeatScheduler`/`ScheduledBeat` compile and MetronomeStateTest's 3 JVM tests run (defaults, equal snapshots, fake scheduler records beats and cancels) — `./gradlew :app:testDebugUnitTest`
- [ ] P3.2 — `MetronomeSessionViewModel` start/stop/BPM: MetronomeSessionViewModelTest's 9 JVM tests run (R11 beat 1 and anchor, R12 stop keeps snapshot, no-ops, R1 clamp/steps, Turbine emission order) — `./gradlew :app:testDebugUnitTest`
- [ ] P3.3 — R3 `setMeasure`, R6 `loadSong`, `haltPlayback` early return and R10 BPM-while-running: MetronomeSessionViewModelTest's 8 added JVM tests run (17 total) — `./gradlew :app:testDebugUnitTest`
- [ ] P3.4 — ClickSamplesTest's 8 JVM tests run (30 ms length at 3 rates, accent and plain peaks, accent louder, first/last sample exactly zero, 1000/1500 Hz zero-crossings, release fade, non-positive rate rejected) — `./gradlew :app:testDebugUnitTest`
- [ ] P3.5 — BeatMixerTest's 12 JVM tests run (exact offset, spanning beats, late beat dropped and counted, saturation, tempo re-segmentation, 60 s at 137 BPM) — `./gradlew :app:testDebugUnitTest`
- [ ] P3.6 — BeatQueueTest's 6 JVM tests run and `AudioTrackEngine` compiles — `./gradlew :app:testDebugUnitTest :app:compileDebugKotlin`
- [ ] P3.7 — AudioFocusControllerTest's 11 JVM tests run and AudioTrackEngine/AudioFocusController compile — `./gradlew :app:testDebugUnitTest :app:compileDebugKotlin`
- [ ] P3.8 — DriftHarnessTest's 6 instrumentation tests compile and run on the Pixel 10 (3 statistics, 121 of 121 beats, drift <= 5 ms and p95 <= 10 ms, dropped/underrun/performance-mode report); fill `docs/adr/0001-tick-clock.md` `## Results` and decide the Oboe gate — `./gradlew :app:connectedDebugAndroidTest --tests '*DriftHarnessTest'` (also `./gradlew :app:compileDebugAndroidTestKotlin`; the test-runner pins are unresolved here)
- [ ] P4.1 — StringsTest JVM tests run — `./gradlew :app:testDebugUnitTest`
- [ ] P4.8 — TapTempoSurfaceTest's 4 JVM tests run and `TapTempoSurface.kt` compiles — `./gradlew :app:testDebugUnitTest :app:compileDebugKotlin`. Not run on this host.
- [ ] P4.9 — BeatDotsTest's 6 JVM tests run and `BeatDots.kt` compiles — `./gradlew :app:testDebugUnitTest :app:compileDebugKotlin`. Not run on this host.
- [ ] P4.10 — ConfirmDialogTest's 3 JVM tests run and `ConfirmDialog.kt` compiles — `./gradlew :app:testDebugUnitTest :app:compileDebugKotlin`. Not run on this host.
- [ ] P4.11 — SetlistsScreenTest's 3 JVM tests run and `SetlistsScreen.kt`, `SetlistNameDialog.kt` compile — `./gradlew :app:testDebugUnitTest :app:compileDebugKotlin`
- [ ] P4.12 — SetlistDetailScreenTest's 3 JVM tests run and `SetlistDetailScreen.kt` compiles — `./gradlew :app:testDebugUnitTest :app:compileDebugKotlin`
- [ ] P4.15 — EditSongDialogTest's 3 JVM tests run (empty/whitespace rejected, 61 chars rejected, trimmed valid name and the 60 boundary) and `EditSongDialog.kt` compiles — `./gradlew :app:testDebugUnitTest :app:compileDebugKotlin`. Not run on this host.
- [ ] P4.16 — DestinationPickerTest's 5 JVM tests run (one list asks nothing, two with no choice write nothing, unknown choice, chosen target, zero lists) and `DestinationPicker.kt` compiles — `./gradlew :app:testDebugUnitTest :app:compileDebugKotlin`. Not run on this host.

## Log` line: date, task id, what was authored, the decisions taken and why,
   the files touched, and every check moved to `## Verification debt`.
7. Commit the work unit on `develop`: Conventional Commits, English, and the `Commit
   checkpoint` message when the plan records one for that task.
8. Stop. The next task belongs to the next session — unless the task this session took was
   marked `Postponed:`, in which case the session goes on with the next unchecked task that is
   not marked `Postponed:`.

If the unchecked task cannot fit one session's budget (~400 authored lines), split it in place
into `<id>a` / `<id>b`, keep the same `Ref:` on both, log the split, and do only the first half.

Neither a postponement nor an owner gate ever stops a session. A task that hits a
mandatory-permission wall — push, a pull request, a merge to `main`, release signing with the
real keystore, publishing anything, a destructive git command — is never attempted: write a
one-line `Postponed: <task id> — <the action> — waits for the owner` in `## Log`, repeat it under
the task in `## Phases` (a note, not a box change), and continue with the next unchecked task
that is not marked `Postponed:`. A `Gate: owner` (a decision §13.1 assigns to the owner) is
resolved BY THE SESSION using the plan's own recommendation and logged in `## Log` as a
provisional decision — one line of rationale plus `provisional — owner may override`. A
device-only step is authored as far as authoring goes here and its run is postponed, not skipped:
the session never waits for the owner to allow a build, a device run or a release.

## Verification debt

Every check only the Mac can run lands here: a Gradle task, a unit or instrumentation test
run, an APK build, a device procedure. The session that cannot run the check records it in
this form, with the exact command that will run it:

```text
- [ ] <task id> — <check> — <exact command>
```

Recorded by the sessions below; a session records the check and its command, never a result it did not observe.

- [ ] P0.1 — the pinned version catalog resolves in a real Gradle configuration (first runnable once P0.2 lands the wrapper) — `./gradlew help`
- [ ] P0.2 — the wrapper set is the canonical Gradle 8.13 one and settings.gradle.kts plus the P0.1 catalog resolve in a real configuration — `./gradlew help`
- [ ] P0.3 — the root `build.gradle.kts` plugin block resolves the three catalog aliases and Detekt's `ForbiddenImport` gate loads from `detekt.yml`, which needs the `pluginManagement` repositories `settings.gradle.kts` does not declare yet (P0.2 left them out deliberately; see L7) — `./gradlew help`
- [ ] P0.4 — the module script configures in a real Gradle run — plugin aliases, JDK 21 toolchain, the JUnit 5 platform, the detekt gate on the `check` path — `./gradlew :core-domain:check` (prerequisite: the `pluginManagement` repositories L7 names; the `test` half of `check` also needs P0.5's PurityTest before it runs anything)
- [ ] P0.5 — PurityTest's four JVM tests run on the Domain suite: the real-source scan green through the P0.5→P1.1 vacuous window (asserted, not silent), a planted `System.currentTimeMillis()` red, and the missing-module case failing rather than passing — `./gradlew :core-domain:test` (prerequisites: L7's `pluginManagement` repositories and the P0.4 wiring)
- [ ] P0.6 — the module script configures in a real Gradle run and the catalog's new aliases plus the Compose BOM resolve (prerequisite: L7's pluginManagement repositories) — `./gradlew :app:dependencies --configuration debugCompileClasspath`
- [ ] P0.7 — the manifest is well-formed for AGP and the merged manifest carries no `<uses-permission>` and no `<service>` — `./gradlew :app:processDebugMainManifest`
- [ ] P1.1 — TempoTest's 8 JVM tests run on the Domain suite (both bounds, exactly-30/300, round-half-up, stepping, NaN rejection) — `./gradlew :core-domain:test` (prerequisites: L7's `pluginManagement` repositories and the P0.4 wiring; this first real run also ends PurityTest's P0.5→P1.1 vacuous window by giving the scan `tempo.kt` to read)
- [ ] P1.2 — MeasureTest's 6 JVM tests run on the Domain suite (tick counts for all four measures, the four explicit accent arrays, 6/8 accenting tick 1 and tick 4 and nothing else, exactly two accent levels, out-of-range tick rejected) — `./gradlew :core-domain:test` (same prerequisites as P1.1's line)
- [ ] P1.3 — TapTempoTest's 9 JVM tests run on the Domain suite — `./gradlew :core-domain:test` (same prerequisites as P1.1's line)
- [ ] P1.4 — SongTest's 5 JVM tests run on the Domain suite — `./gradlew :core-domain:test` (same prerequisites as P1.1's line)
- [ ] P1.5 — ClockTest's 8 grid JVM tests run on the Domain suite (beat frame, the 60 s table walk at 120 BPM with zero error, non-integer rounding at 137 BPM, beat index at an elapsed frame, the pre-origin clamp, 60 s holding 120 beats, the index/frame agreement at the rounding boundary, the negative-index rejection) — `./gradlew :core-domain:test` (same prerequisites as P1.1's line)
- [ ] P1.6 — ClockTest's 6 new segment JVM tests run on the Domain suite (committed beats keep their frames, later beats spaced at the new tempo with none lost or repeated, bar position kept, index counts on across the boundary, non-integer segment rounding, malformed segments rejected) — `./gradlew :core-domain:test` (same prerequisites as P1.1's line)
- [ ] P1.7 — DriftLogTest's 3 JVM tests and the headless run printing 121 beats at 500 ms and a 0 ms drift line — `./gradlew :tools:driftlog:test :tools:driftlog:run` (prerequisites: L7's `pluginManagement` repositories)
- [ ] P1.8 — DurationTest's 10 JVM tests run on the Domain suite (bounds, `3:45`, `0:45`, 1 and 3599 formats, format range rejection, parse, round trip, empty means null, out-of-range refused, malformed refused) — `./gradlew :core-domain:test` (same prerequisites as P1.1's line)
- [ ] P2.1 — the `data` package (seam, models, seed) compiles against `:core-domain`'s `Measure` through the new `project(":core-domain")` dependency — `./gradlew :app:compileDebugKotlin`
- [ ] P2.2 — `InMemorySetlistRepository` compiles against the seam; its behaviour is asserted by P2.3's battery — `./gradlew :app:compileDebugKotlin`
- [ ] P2.3 — the contract battery's 16 JVM tests run against `InMemorySetlistRepository` (seed, setlist create/rename, R18 append and twin rows, R6 read-back, R8 renumber, R13 swaps and ends, unknown ids, R19 cascade, R7 memory half) — `./gradlew :app:testDebugUnitTest`
- [ ] P2.5 — `SqliteSetlistRepository` compiles and SqliteSetlistRepositoryTest's 5 JVM tests run (recording driver: parking order, framing, created_at floor, cascade, append) — `./gradlew :app:testDebugUnitTest`
- [ ] P2.4 — `SqliteDriver`/`Migrations.kt` compile and MigrationsTest's 4 JVM tests run (schema+seed+version 1 in one transaction, seed values, second run writes nothing, failure rolls back) — `./gradlew :app:testDebugUnitTest`
- [ ] P2.6 — `AndroidxSqliteDriver` compiles, the contract battery's 16 tests run unchanged against real in-memory SQLite (bundled driver) and SqliteMigrationsTest's 4 tests pass — `./gradlew :app:testDebugUnitTest`
- [ ] P2.7 — SqliteCheckConstraintsTest's 4 JVM tests run on real SQLite (bpm 301, bpm 29, measure 5/4 refused with no row left; bounds accepted) — `./gradlew :app:testDebugUnitTest`
- [ ] P2.8 — migration 2 and the duration seam: MigrationsTest (5 tests now), SqliteMigrationsTest (5, incl. version-1 database gains the column empty), the battery's 6 new R21 cases on both runners, SqliteCheckConstraintsTest's duration bounds (5) — `./gradlew :app:testDebugUnitTest`
- [ ] P4.2 — `Ink.kt` and `AppNavHost.kt` compile; InkTest (1) and RoutesTest (3) JVM tests run — `./gradlew :app:testDebugUnitTest :app:compileDebugKotlin`
- [ ] P4.3 — AppSessionTest's 4 JVM tests run and `MainActivity.kt`, `AppSession.kt` and `RepositoryProvider.kt` compile (the `AndroidSQLiteDriver().open(path)` signature and the `sqlite-framework` artifact are unverified until the run) — `./gradlew :app:testDebugUnitTest :app:compileDebugKotlin`
- [ ] P4.4 — ControlTest's 3 JVM tests run and `Control.kt` compiles — `./gradlew :app:testDebugUnitTest :app:compileDebugKotlin`
- [ ] P4.5 — MetronomeScreenTest's 5 JVM tests run and `MetronomeScreen.kt` compiles — `./gradlew :app:testDebugUnitTest :app:compileDebugKotlin`
- [ ] P4.6 — SaveSongDialogTest's 4 JVM tests run and `SaveSongDialog.kt` compiles (Material3 `AlertDialog`/`OutlinedTextField` parameter names unverified) — `./gradlew :app:testDebugUnitTest :app:compileDebugKotlin`
- [ ] P4.13 — SetlistDetailScreenTest's 7 JVM tests run (move availability at first, last and single row; advance mid-list, null at last, null without a current song) and `SetlistDetailScreen.kt` compiles — `./gradlew :app:testDebugUnitTest :app:compileDebugKotlin`
- [ ] P4.14 — SetlistDetailScreenTest's 9 JVM tests run (the 7 existing plus isCurrent: current by id, and not current without a current id or when the id is not listed) and `SetlistDetailScreen.kt` compiles — `./gradlew :app:testDebugUnitTest :app:compileDebugKotlin`. Not run on this host.
- [ ] P4.7 — BpmEntryTest's 7 JVM tests (`:core-domain:test`) and BpmEntryDialogTest's 3 JVM tests run; `BpmEntryDialog.kt` compiles — `./gradlew :core-domain:test :app:testDebugUnitTest :app:compileDebugKotlin`

## Log

- **L1** — the owner's request, verbatim:

  > «El primer paso, va a ser, tomar el implementation_plan, y organizarlo en fases que se puedan realizar en una sesion orquestada, pequenos pasos es mejor. Para los cambios, vamos a usar una rama develop, al final cuando este listo armamos el PR de la primera version hacia 'main'. Tambien hay que crear el entorno de cada uno, asegurate que eso sea el primer paso en cada directorio.»

- **L2** — 2026-12-12 — owner decision, plan D4 / N12, the application id. Verbatim answer: «com.danielneira.setronomo» — the React Native app's `app.json` package id, kept so a same-signed native APK upgrades the installed app in place and keeps its rows through migration. Decision recorded here because `IMPLEMENTATION_PLAN.md` has no Log section (its §13 is `13.1 Open` + `13.2 Risks`) and is read-only outside T01's own Done-when; D4's plan rows and the workspace already put sources under `com/danielneira/setronomo/` (§6 "Modules"). Files touched: `odd/ROADMAP.md` only (this line, and the `Owner answer:` note on P5.1's ref block, the T27 gate §13.1 item 1 assigns to the owner). No box checked; no check moved to `## Verification debt`.

- **L3** — 2026-12-12 — owner directive, quoted verbatim:

  > «Otra cosa, voy a necesitar que el orquestador tome las decisiones, yo no voy a estar para tomar decisiones, y si hay acciones que obligatoriamente requieren permiso, que sean postergadas. Y usemos el mismo criterio que en "michi-wiki" este pc no soporta builds o testing en dispositivos o simuladores. Asi que las pruebas van a ser solamente testing, hasta que yo pueda hacer pruebas reales en dispositivo y usando un pc capaz de correr las simulaciones»

  The session takes every decision the plan leaves open: an owner gate is resolved with the
  plan's own recommendation and logged as provisional (owner may override), a
  mandatory-permission action is logged under `Postponed:` and the session moves to the next
  actionable task, and verification is unit-test level only — the michi-wiki criterion — until
  the owner runs real device tests on a capable machine. Files touched: `AGENTS.md`
  (`## Host limits`, `## ODD-lite discipline`, `## Git rules`, `## Unattended rules`,
  `## What is next`) and `odd/ROADMAP.md` (`## Session protocol`, P5's exit, P5.5's device-only
  note, this line). No box checked or unchecked; no check moved to `## Verification debt`.

- **L4** — 2026-12-12 — P0.1 — pinned every tool of §3 in `gradle/libs.versions.toml` (nine
  `[versions]` entries) and wrote the same pins back into §3 (column retitled `Pinned version
  (T01, 2026-12-12)`, one rationale paragraph after the table; T01's Done-when authorizes the
  §3 edit). Decisions, all provisional — owner may override: kept the plan's February-2026
  verified trio Kotlin 2.3.10 / AGP 8.13.2 / Compose BOM 2026.02.01 instead of the newest
  generation (AGP 9.x, BOM 2026.12.00), because Kotlin 2.3.10's tested AGP range tops at 9.0.0
  and the newer Navigation 2.10 / Compose line requires AGP 9.2.0+ / compileSdk 37 (verified
  against the official compatibility tables on 2026-12-12); Navigation pinned to 2.9.8, the
  newest stable of the plan's 2.9 line, over the plan's 2.9.7; JUnit pinned to 5.14.5 (the
  plan names JUnit 5, not 6); Detekt pinned to 1.23.8 because 2.0.0-alpha requires Kotlin 2.5 /
  Gradle 9.9 / JDK 25; Gradle wrapper recorded as 8.13 (AGP 8.13's minimum), its properties are
  P0.2's surface. §13.1 items 3 and 6 (SDK levels, desugaring) are left to P0.6 per its own Ref:
  §3's table explicitly excludes SDK levels, so P0.1 pinned the tool rows only. Config-only task:
  no test authored (T01's tests are P0.5's) and no Gradle command ran — the host forbids them;
  moved to `## Verification debt`: `./gradlew help`. Files touched: `gradle/libs.versions.toml`
  (new), `IMPLEMENTATION_PLAN.md` (§3 only), `odd/ROADMAP.md` (P0.1's box, one debt line, this
  line).

- **L5** — 2026-12-12 — slice boundary — the cumulative authored history on `develop` since
  `main` passed the ~400-line review slice at commit 182494c (P0.1; 489 authored lines across
  the branch, most of it the plan and governance docs the owner's setup commits added). Each
  session's own work unit stays inside the ≤400-line budget, so no history rewrite and no
  split is needed. The delivery shape for publishing (one PR vs chained slices) is postponed
  to the owner at PR time, like every publishing action.

- **L6** — 2026-12-12 — P0.2 — added the Gradle wrapper and `settings.gradle.kts`. Authored:
  `gradlew`, `gradlew.bat` and `gradle/wrapper/gradle-wrapper.jar` as plain file fetches from the
  official `gradle/gradle` repository at tag `v8.13.0` (8774, 2894 and 43705 bytes), `gradlew`
  made executable; `gradle/wrapper/gradle-wrapper.properties` with the wrapper task's standard bin
  fields and `distributionUrl=https\://services.gradle.org/distributions/gradle-8.13-bin.zip`
  (§3 pins the wrapper at 8.13); `settings.gradle.kts` with `rootProject.name` and the three
  includes of §6 "Modules" — `:core-domain`, `:app`, `:tools:driftlog` — and nothing else (no
  `pluginManagement`, no `dependencyResolutionManagement`). Decisions, all provisional — owner
  may override: (a) the wrapper files come from the official `gradle/gradle` `v8.13.0` tag
  because this host forbids running any Gradle task, so the wrapper task that normally writes
  the jar cannot run here and the jar cannot be generated; (b) `rootProject.name =
  "setronomo-android"` because the plan names no root project name and §6's tree names the
  directory `Setronomo-Android/` — the repository's own name is the smallest reversible choice;
  (c) this slice commit uses a slice-specific Conventional Commit message
  (`chore(build): add Gradle 8.13 wrapper and settings.gradle.kts`), following the P0.1
  precedent, with plan T01's checkpoint message (`chore(build): gradle skeleton with a pure
  core-domain module`) reserved for the slice that completes the skeleton; (d) config-only task,
  no test authored — T01's tests are P0.5's; (e) no Gradle command ran, so every check moved to
  `## Verification debt`: `./gradlew help`. Files touched: `gradlew` (new), `gradlew.bat` (new),
  `gradle/wrapper/gradle-wrapper.jar` (new), `gradle/wrapper/gradle-wrapper.properties` (new),
  `settings.gradle.kts` (new), `odd/ROADMAP.md` (P0.2's box, one debt line, this line).

- **L7** — 2026-12-12 — P0.3 — added the root `build.gradle.kts` and `detekt.yml`: the three
  plugin declarations of the pinned catalog with `apply false` (AGP 8.13.2, Kotlin 2.3.10, Detekt
  1.23.8), a `subprojects { plugins.withId("io.gitlab.arturbosch.detekt") }` pointer that makes
  every Detekt-applying module read the one root `detekt.yml`, and that file's `ForbiddenImport`
  rule (`active: true`, `severity: error`, `build.maxIssues: 0`) listing N3's import-visible
  purity set — `android.*`, `java.io.*`, `java.nio.*`, `java.util.Random`,
  `kotlinx.coroutines.*` — with Detekt's default rules off, so the file is the gate and not a
  style pass. Decisions, all provisional — owner may override: (a) the catalog needed a new
  `[plugins]` block, not the single alias the session brief anticipated — it had no plugin
  aliases at all, only `[versions]`, and the root `plugins {}` block can only read a pin through
  `alias(...)`; three aliases were added (`android-application`, `kotlin-jvm`, `detekt`) and every
  version stays `version.ref` into `[versions]`, so a pin still lives in exactly one place; (b)
  `kotlin-android` is deliberately NOT aliased — `:app` and its Kotlin Android plugin are P0.6's
  surface, and only what the root script declares is aliased; (c) `:core-domain`'s own script, and
  with it the actual application of the Detekt plugin to the module, stays P0.4's — P0.3 supplies
  the gate and the config, not the activation; (d) `buildUponDefaultConfig` is left at the plugin
  default `false` rather than set, so the gate is exactly what `detekt.yml` declares; (e) N3's
  two clock reads (`System.currentTimeMillis`, `System.nanoTime`) are calls and cannot be an
  import rule, so they stay PurityTest's (P0.5) — the split is written in `detekt.yml`'s header;
  (f) config-only task, no test authored (T01's tests are P0.5's), and no Gradle command, build or
  test ran — this host forbids them. Observation, not scope: `settings.gradle.kts` still declares
  no `pluginManagement`/`dependencyResolutionManagement` repositories (P0.2's deliberate omission,
  L6), so the first real configuration of this root script will fail until the session that owns
  that file adds them; the debt line below records the check with that prerequisite named, and no
  result is claimed. Files touched: `build.gradle.kts` (new), `detekt.yml` (new),
  `gradle/libs.versions.toml` (`[plugins]` block only), `odd/ROADMAP.md` (P0.3's box, one debt
  line, this line).

- **L8** — 2026-12-12 — slice boundary — the cumulative authored history on `develop` since
  `main` passed the ~400-line review slice again at commit 17543f8 (P0.3; 963 insertions and 11
  deletions, 974 authored changed lines across 7 commits, the boundary crossed with the root
  `build.gradle.kts` and `detekt.yml` slice). Each session's own work unit stays inside the
  ≤400-line budget, so no history rewrite and no split is needed. The delivery shape for
  publishing (one PR vs chained slices) stays postponed to the owner at PR time, exactly as L5
  recorded.

- **L9** — 2026-12-13 — P0.4 — authored `core-domain/build.gradle.kts` (new, 60 lines): `kotlin("jvm")`
  and Detekt only (no Android plugin — R9/N3's first gate is the module boundary), `jvmToolchain(21)`
  per §3's JDK row (also Detekt 1.23.8's maximum), `repositories { mavenCentral() }`, the test
  dependencies `libs.junit.jupiter` + `kotlin("test")`, `tasks.test { useJUnitPlatform() }` so
  §11.1's Domain suite is the claim the script makes possible, and `check` wired to depend on
  `detekt` because detekt.yml's header demands the gate fail the module's `check`; and the catalog's
  first `[libraries]` block (one alias, `junit-jupiter`, `version.ref = "junitJupiter"`). Decisions,
  all provisional — owner may override: (a) the task's "both test source sets" is read as the
  module's own two source sets — `src/main/kotlin` and `src/test/kotlin` — because §6's tree gives
  `:core-domain` exactly one test source set and the plan's Done-when sentence spans the whole T01
  skeleton, whose app-side `src/test`/`src/androidTest` pair is P0.6's surface; no `sourceSets`
  override exists because the Kotlin JVM plugin's conventions already are §6's layout, and PurityTest
  (P0.5) lands in `src/test`; (b) the `kotlin.test` half of §3's row is wired as `kotlin("test")`,
  which auto-selects its junit5 variant under `useJUnitPlatform()` and whose version ships with the
  Kotlin plugin — the catalog's header already records why it has no separate pin; (c) repositories
  are declared in the module because settings.gradle.kts deliberately declares none (L6); (d) the
  `check`→`detekt` wiring is explicit even if the plugin hooks it itself, because a redundant
  `dependsOn` is harmless and an unwired gate is not. Config-only task: no test authored (T01's
  tests are P0.5's, precedent L4/L6/L7) and no Gradle, Java or kotlinc command ran — this host
  forbids them. Moved to `## Verification debt`: `./gradlew :core-domain:check` (with L7's
  `pluginManagement` prerequisite and P0.5's tests named on the debt line). Files touched:
  `core-domain/build.gradle.kts` (new), `gradle/libs.versions.toml` (`[libraries]` block only),
  `odd/ROADMAP.md` (P0.4's box, one debt line, this line).

- **L10** — 2026-12-13 — slice boundary — the cumulative authored history on `develop` since `main`
  passed the ~400-line review slice a third time at commit 9eeb3eb (P0.4; 1072 authored changed
  lines across 9 commits, the boundary crossed with the `:core-domain` module script slice). Each
  session's own work unit stays inside the ≤400-line budget, so no history rewrite and no split is
  needed. The delivery shape for publishing (one PR vs chained slices) stays postponed to the
  owner at PR time, exactly as L5 and L8 recorded.

- **L11** — 2026-12-13 — P0.5 — authored
  `core-domain/src/test/kotlin/com/danielneira/setronomo/domain/PurityTest.kt` (new, 271 lines):
  a pure `PurityScanner.scan(source, path)` returning one hit per (line, token) for N3's seven
  verbatim tokens (`System.currentTimeMillis`, `System.nanoTime`, `java.io`, `java.nio`,
  `java.util.Random`, `kotlinx.coroutines`, `android.`), a `purityFailureMessage` that reports each
  hit as `path:line: token in \`text\``, and four `@Test` methods — the real-source scan, planted
  clock reads (both of N3's), planted imports (the five import-visible tokens) and the file:line
  reporting contract, matching T01's "4 JVM tests" goal. The scan reaches files through
  fully-qualified `java.io.File(...)` with no import of a forbidden package, because detekt.yml's
  `ForbiddenImport` gate scans test sources too and would otherwise fail on the scanner itself;
  the file's header states that boundary in full. Decisions, all provisional — owner may override:
  (a) the scan covers `src/main/kotlin` only — R9 governs domain functions, and test sources are the
  scanner, not the scanned; (b) the first revision's fail-on-missing-root policy was replaced
  because it made the suite red across the P0.5→P1.1 window (no domain `.kt` file exists until P1.1
  authors `tempo.kt`) and T01's Done-when requires `./gradlew :core-domain:test` green when the
  P0 skeleton completes; the locator now separates the two states: a LOCATED module with zero
  sources passes vacuously through an assertion whose message names P1.1's `tempo.kt` as the end
  of the window (printed too, since JUnit shows no passing messages), while an UNLOCATABLE module
  always fails naming the working directory — a pass that grepped nothing would be the one way this
  test could lie; (c) step 2 of the locator excludes `core-domain/build.gradle.kts` because the
  repository root also holds a `build.gradle.kts` (P0.3's aggregate script) and without the
  exclusion a repo-root run would report itself as an empty module — a vacuous pass while real
  sources exist after P1.1; (d) planted-violation snippets are in-memory strings, not planted
  files, so T01's "fails on a planted `System.currentTimeMillis()` call" is proven by the detector
  test without mutating the source tree a real plant would require. No Gradle, kotlinc or test
  command ran — this host forbids them; the RED/GREEN runs are debt, not claims. Moved to
  `## Verification debt`: `./gradlew :core-domain:test` (with L7's `pluginManagement`
  prerequisite and the P0.4 wiring named on the debt line). Files touched:
  `core-domain/src/test/kotlin/com/danielneira/setronomo/domain/PurityTest.kt` (new),
  `odd/ROADMAP.md` (P0.5's box, one debt line, this line).

- **L12** — 2026-12-13 — slice boundary — the cumulative authored history on `develop` since
  `main` passed the ~400-line review slice a fourth time at commit d7cff66 (P0.5; 1382 authored
  changed lines across 11 commits, the boundary crossed with the PurityTest slice). Each
  session's own work unit stays inside the ≤400-line budget, so no history rewrite and no split
  is needed. The delivery shape for publishing (one PR vs chained slices) stays postponed to
  the owner at PR time, exactly as L5, L8 and L10 recorded.

- **L13** — 2026-12-13 — P0.6 — authored `app/build.gradle.kts` (new): `com.android.application` +
  `org.jetbrains.kotlin.android` + `org.jetbrains.kotlin.plugin.compose` (Kotlin 2.3.10's bundled
  Compose compiler, version.ref the Kotlin pin), `compileSdk = 36`, `minSdk = 24`,
  `targetSdk = 36`, `applicationId`/`namespace` `com.danielneira.setronomo` (L2's owner answer),
  `versionCode 1` / `versionName "0.1.0"` as §12.2's start-aligned literals (P5.3 moves them into
  `gradle.properties`), JDK 21 toolchain producing Java 17 bytecode, core-library desugaring on,
  the Compose BOM platform with ui/material3/activity-compose/navigation-compose, and the JVM test
  classpath (junit-jupiter, kotlin("test"), turbine) on `useJUnitPlatform()` for §11.1's Data/State
  suites. SDK levels recorded in §3 (T01's Done-when authorizes that one edit). Decisions, all
  provisional — owner may override: (a) §13.1 item 3 — the source's installed Expo ~58.1.0 / RN
  0.88.1 builds with minSdk 24 / targetSdk 36 / compileSdk 37; minSdk 24 and targetSdk 36 are taken
  unchanged (SPEC §3's policy: keep Expo's default minimum, do not raise the floor), while
  compileSdk is 36, not the source's 37, because AGP 8.13.2's tested maximum is API 36.1 and API 37
  requires the AGP 9.1.1+ line the L4 toolchain rejected — compileSdk is a build-time number and
  installs are governed by targetSdk, so no device is excluded; (b) §13.1 item 6 resolves WITH item
  3: minSdk 24 is below API 26, so `java.time` needs core-library desugaring and it is enabled,
  pinning `desugar_jdk_libs` 2.1.5 (latest stable); (c) the catalog gains two pins §3's table never
  carried — `activityCompose 1.13.0` (latest stable; MainActivity, P4.3, needs ComponentActivity
  directly and navigation-compose only carries it transitively) and `desugarJdkLibs 2.1.5` —
  recorded in the catalog's own comments as P0.6 additions because the plan is read-only outside
  T01's Done-when and this Log is the authority; (d) Java 17 bytecode from the JDK 21 toolchain
  (the RN template convention; D8 desugars to minSdk 24); (e) no buildTypes or signing block —
  signing is P5.1's surface; (f) repositories declared in-module because settings.gradle.kts
  deliberately declares none (L6); (g) config-only task, no test authored — T01's tests are P0.5's;
  (h) no Gradle command ran — this host forbids them. Moved to `## Verification debt`:
  `./gradlew :app:dependencies --configuration debugCompileClasspath` (prerequisite: L7's
  pluginManagement repositories). Files touched: `app/build.gradle.kts` (new),
  `gradle/libs.versions.toml` (the new pins, plugin aliases and library entries, plus one reword of
  the `[plugins]` header comment whose trailing clause P0.3 had left pointing forward to P0.6),
  `IMPLEMENTATION_PLAN.md` (§3 SDK-levels paragraph only), `odd/ROADMAP.md` (P0.6's box, one debt
  line, this line).

- **L14** — 2026-12-13 — slice boundary — the cumulative authored history on `develop` since
  `main` passed the ~400-line review slice again at commit 0e71edd (P0.6; 1595 authored changed
  lines across 13 commits, the boundary crossed with the app module build script slice). Each
  session's own work unit stays inside the ≤400-line budget, so no history rewrite and no split
  is needed. The delivery shape for publishing (one PR vs chained slices) stays postponed to
  the owner at PR time, exactly as L8, L10 and L12 recorded.

- **L15** — 2026-12-13 — P0.7 — authored `app/src/main/AndroidManifest.xml` (new, 60 lines): a
  permission-free, service-free manifest whose one launchable activity
  (`.MainActivity`, `android:exported="true"`, MAIN/LAUNCHER intent-filter) locks
  `android:screenOrientation="portrait"`, with `<application android:label="Setronomo">`
  as the only other element. The source's own `app.json` pins each value: `"orientation":
  "portrait"`, `"name": "Setronomo"`, and the `react-native-audio-api` plugin's
  `androidForegroundService: false` / `androidPermissions: []` (D8, N7 — foreground only, no
  permission at all). Decisions, all provisional — owner may override: (1) the activity
  declaration is authored now, ahead of `MainActivity.kt` (P4.3 / §10 T17), because
  `screenOrientation` is an activity attribute — there is nowhere else to pin the portrait
  lock in this file — and AGP's manifest merger does not resolve the class until T17 lands it;
  (2) the launcher label is the literal `"Setronomo"`, not a `res/values` string resource,
  because N4 keeps every user-facing string in the Kotlin `Strings` table and the label is
  read by the launcher outside the app process; (3) no theme, icon, `allowBackup` or
  predictive-back attribute — none is named by the plan, and the Expo plugin flags in
  `app.json` are prebuild concerns, not surfaces this task names. Config-only task: no test
  authored (T01's four JVM tests are P0.5's), and no Gradle command ran on this host — the
  host forbids them. Checks observed here instead: Python's
  `xml.etree.ElementTree.parse` exit 0 (well-formed XML), `grep -c
  'screenOrientation="portrait"'` = 1, `grep -c` for `uses-permission` and `<service` = 0
  (the elements are also absent; only comment prose names them), and `git status --porcelain`
  showing the manifest as the only new file. Moved to `## Verification debt`:
  `./gradlew :app:processDebugMainManifest`. Files touched: `app/src/main/AndroidManifest.xml`
  (new), `odd/ROADMAP.md` (P0.7's box, one debt line, this line).

- **L16** — 2026-12-13 — slice boundary — the cumulative authored history on `develop` since
  `main` stands at 1688 authored changed lines across 16 commits (d356bf1), past the ~400-line
  review slice L14 already recorded at 1595. This session's own work unit (the 60-line manifest
  plus this file) stays inside the ≤400-line budget, so no history rewrite and no split is
  needed. The delivery shape for publishing (one PR vs chained slices) stays postponed to the
  owner at PR time, exactly as L14 recorded.

- **L17** — 2026-12-13 — P1.1 — authored
  `core-domain/src/main/kotlin/com/danielneira/setronomo/domain/tempo.kt` (new, 47 lines) and
  `core-domain/src/test/kotlin/com/danielneira/setronomo/domain/TempoTest.kt` (new, 84 lines):
  R1's single owner of BPM arithmetic — `BPM_MIN`/`BPM_MAX` (30/300), `clampBpm` over both `Int`
  and `Double`, `increment`/`decrement` — plus 8 JVM tests named after R1's sentences, covering
  T02's named cases: below 30, above 300, exactly 30, exactly 300, non-integer input and the
  clamp reflected in the returned value. Decisions, all provisional — owner may override:
  (a) the roadmap's `increment`/`decrement` naming is kept over the source's
  `stepBpm(current, delta)`, each defined as a ±1 step through `clampBpm`, because the task line
  names them and the metronome's buttons need no delta parameter; (b) `clampBpm` carries an
  `Int` and a `Double` overload because T02's "non-integer input" case is the `Double` path and
  P1.3's tap tempo produces `60000 / mean` as a `Double` that R1 demands become an integer;
  (c) the source's documented decisions are ported: round half up FIRST, then clamp
  (`floor(value + 0.5)`, the source's `Math.round` rule — deliberately NOT `kotlin.math.round`,
  whose official documentation specifies ties-to-even, so it would answer 120 for 120.5 instead
  of R1's 121), `+Infinity` clamps to 300, `-Infinity` clamps to 30, and `NaN` throws
  (`IllegalArgumentException`, the Kotlin analogue of the source's `RangeError`) because NaN
  has no nearest bound and letting it through would break the integer-in-range invariant for
  every caller downstream; (d) `increment`/`decrement` sum through the `Double` overload so an
  `Int.MAX_VALUE` step cannot wrap negative and clamp up to 30 — the one Int-overflow trap a
  literal `current + 1` would plant; (e) the bounds constants and the ±Infinity branches are
  asserted inside the 8 named tests rather than as extra tests, honoring T02's "8 JVM" count.
  No Gradle, kotlinc or test command ran — this host forbids them. Checks observed here instead:
  the parent read both files in full — the API matches the brief, no N3/R9 token appears
  (imports are `kotlin.math.floor` and `kotlin.test` only), so PurityTest's `src/main` scan and
  `detekt.yml`'s `ForbiddenImport` gate pass by construction; and the `kotlin.math.round`
  claim above was verified against the official Kotlin documentation
  (kotlinlang.org, `kotlin.math/round`: "ties rounded towards even integer", sample
  `round(2.5) // 2.0`) before being asserted in a code comment. Moved to `## Verification debt`:
  `./gradlew :core-domain:test`. Files touched:
  `core-domain/src/main/kotlin/com/danielneira/setronomo/domain/tempo.kt` (new),
  `core-domain/src/test/kotlin/com/danielneira/setronomo/domain/TempoTest.kt` (new),
  `odd/ROADMAP.md` (P1.1's box, one debt line, this line, the L18 boundary below).

- **L18** — 2026-12-13 — slice boundary — the cumulative authored history on `develop` since
  `main` stands at 1868 authored changed lines across 18 commits (dd925b9), past the ~400-line review slice L16
  already recorded at 1688. This session's own work unit stays inside the ≤400-line budget, so
  no history rewrite and no split is needed. The delivery shape for publishing (one PR vs
  chained slices) stays postponed to the owner at PR time, exactly as L16 recorded.

- **L19** — 2026-12-13 — P1.2 — authored `core-domain/src/main/kotlin/com/danielneira/setronomo/domain/measure.kt`
  (new, 74 lines): `Measure` as an enum of the four measures — `TWO_FOUR "2/4"`, `THREE_FOUR "3/4"`,
  `FOUR_FOUR "4/4"`, `SIX_EIGHT "6/8"`, in SPEC §6's check-constraint order, each carrying its `symbol`
  (the exact stored string, so a value crossing the database boundary has one spelling) — `Accent` as an
  enum of exactly the two levels R2 names, `ticksPerBar` as an exhaustive `when` over `Measure` (a fifth
  measure fails to compile instead of falling back to a default count), and `accentAt(measure, tick)`
  backed by a private `accentedTicks` map that holds R2's whole grouping statement (6/8 accents indices
  0 and 3, the others index 0 only); and
  `core-domain/src/test/kotlin/com/danielneira/setronomo/domain/MeasureTest.kt` (new, 84 lines): T03's
  6 JVM tests — tick counts for all four measures; an explicit expected accent array per measure
  (`2/4` → `[ACCENT, PLAIN]`, `3/4` → `[ACCENT, PLAIN, PLAIN]`, `4/4` → `[ACCENT, PLAIN, PLAIN, PLAIN]`,
  `6/8` → `[ACCENT, PLAIN, PLAIN, ACCENT, PLAIN, PLAIN]`), each written out literally, never derived by
  re-running the implementation's arithmetic; and exactly two accent levels with an out-of-range tick
  (`2`, `6`, `-1`) rejected by `IllegalArgumentException`. Decisions, all provisional — owner may
  override: (a) `Measure` as an enum with a `symbol: String`, not the source's string union plus
  `isMeasure` guard — the plan's "Lives in" names only `ticksPerBar`, `accentAt` and `Accent`, so no
  `MEASURES`/`isMeasure` was ported (SQLite string validation is P2's surface), and the enum makes
  every `when` compile-time exhaustive; (b) `accentAt` throws on a tick outside `0 until ticksPerBar`
  rather than answering `PLAIN` — an out-of-range index would manufacture a reading of the bar that
  does not exist, and the bounds check is folded into the two-levels test to honor T03's "6 JVM" count;
  (c) ticks are zero-based in code and one-based in R2's sentence, exactly as the source's
  `measure.ts` documents, and the header carries that boundary. No Gradle, kotlinc or test command ran —
  this host forbids them. Checks observed here instead: the parent read both files in full — the public
  surface is exactly the plan-mandated API with no extras, and the imports are `kotlin.test` only (the
  test file) and none (the source file), so PurityTest's `src/main` scan and `detekt.yml`'s
  `ForbiddenImport` gate pass by construction. Moved to `## Verification debt`:
  `./gradlew :core-domain:test`. Files touched:
  `core-domain/src/main/kotlin/com/danielneira/setronomo/domain/measure.kt` (new),
  `core-domain/src/test/kotlin/com/danielneira/setronomo/domain/MeasureTest.kt` (new),
  `odd/ROADMAP.md` (P1.2's box, one debt line, this line).

- **L20** — 2026-12-13 — slice boundary — the cumulative authored history on `develop` since
  `main` stands at 2057 authored changed lines across 20 commits (d9bfb14), past the ~400-line review
  slice L18 already recorded at 1868. This session's own work unit (d9bfb14, 191 authored lines)
  stays inside the ≤400-line budget, so no history rewrite and no split is needed. The delivery shape
  for publishing (one PR vs chained slices) stays postponed to the owner at PR time, exactly as L18
  recorded.

- **L21** — 2026-12-13 — P1.3 — authored `core-domain/src/main/kotlin/com/danielneira/setronomo/domain/tapTempo.kt` (new, 69 lines): R4's reducer over injected `Long` millisecond timestamps — `TAP_GAP_RESET_MS` (2000), `TAP_MIN_INTERVAL_MS` (200), `TAP_MAX_INTERVALS` (4), `TapState` (a list of valid timestamps), `TapResult` (state plus `bpm: Int?`, `null` meaning R4 leaves BPM unchanged), and `registerTap(state, timestampMs)`; the result is `clampBpm(60000.0 / mean)`, reusing P1.1's R1 rounding and clamp rather than a second copy. Plus `core-domain/src/test/kotlin/com/danielneira/setronomo/domain/TapTempoTest.kt` (new, 117 lines): T04's 9 JVM tests, each named after an R4 sentence and fed injected timestamps through a fold: the first tap records a timestamp and produces no interval; fewer than two taps leave BPM unchanged; the rounded 60000 over the mean of the intervals (133 for 450 ms); the mean covers only the last four intervals (120 from five taps, not 100); an interval of exactly 2000 ms stays in the series (30 BPM); a longer one starts a new series with the breaking tap as its first (next tap measured from it, 120 BPM); a sub-200 ms interval is discarded and neither breaks the series nor sets the tempo (111 after 500 and 580); exactly 200 ms is valid (300 BPM, the R1 bound); and round half up (960 ms gives 63). Decisions, all provisional — owner may override: (a) `TapState` and `TapResult` are `data class`es, and `bpm` is `Int?` so the reducer's result is R1's integer or an explicit absence, never 0 or the previous tempo; (b) the 200 ms and 2000 ms boundaries are the source's exact comparisons (`< 200` discards, `> 2000` breaks), so exactly 200 and exactly 2000 are the documented valid cases; (c) the window keeps `TAP_MAX_INTERVALS + 1` timestamps, the source's `MAX_TIMESTAMPS` rule, and a discarded tap leaves the state as it was so the next interval measures from the last real tap; (d) the reducer is a port of the project's own `src/domain/tapTempo.ts` (read for parity), so the Kotlin and the source agree on every boundary the tests name; (e) a non-monotonic timestamp (negative interval) lands in the sub-200 ms discard branch by the same comparison and is not given its own test, since R4 names no such case. Config-only exclusions: no clock read, no `android`/`java.io`/`java.nio`/`Random`/coroutines token in either file (grep-verified: no match), so PurityTest's `src/main` scan and `detekt.yml`'s `ForbiddenImport` gate pass by construction. No Gradle, kotlinc or test command ran — this host forbids them. Moved to `## Verification debt`: `./gradlew :core-domain:test`, the P1.3 line (9 tests). Files touched: `core-domain/src/main/kotlin/com/danielneira/setronomo/domain/tapTempo.kt` (new), `core-domain/src/test/kotlin/com/danielneira/setronomo/domain/TapTempoTest.kt` (new), `odd/ROADMAP.md` (P1.3's box, one debt line, this line).

- **L22** — 2026-12-13 — P1.4 — authored `core-domain/src/main/kotlin/com/danielneira/setronomo/domain/song.kt` (new): `SONG_NAME_MAX = 60` (R5's "at most 60 characters"), `validateSongName(raw)` that trims, then rejects an empty result as `EMPTY` and a result longer than 60 as `TOO_LONG`, otherwise returns the trimmed name; the result is a sealed `SongNameResult` (`ValidSongName(name)` / `RejectedSongName(reason)`) over the `SongNameError` enum. Plus `core-domain/src/test/kotlin/com/danielneira/setronomo/domain/SongTest.kt` (new): T05's 5 JVM tests, each named after an R5 sentence — empty; whitespace-only (spaces and tab/newline); exactly 60 valid, with padding trimmed before the count; 61 rejected as too long; the trimmed name returned. Quoted R5 (plan §5): "Saving requires a non-empty trimmed name of at most 60 characters. BPM and measure come from the current session and are not editable in the save form. Duplicate names are allowed." Decisions, all provisional — owner may override: (a) ported from the project's own `src/domain/song.ts` (read for parity at `/home/home/setronomo/src/domain/song.ts`): same trim-then-check order, same 60 limit, same inclusive boundary, same trimmed return; (b) the source's string-literal `reason` is an enum, and its `{ ok }` union is a sealed interface, because the plan's Kotlin shape and `when` exhaustiveness are the reason to port it that way, and user-facing text stays in the later `Strings` table; (c) no duplicate-name check in the domain — R5 says "Duplicate names are allowed" and duplicate rows are a repository-contract concern (R18, P2.3), so nothing here rejects them; (d) BPM and measure are not in this file — R5's "not editable in the save form" is UI (P4.6), so no code was added for it; (e) the length is counted with Kotlin `String.length` (UTF-16 units), the same count the source's `.length` uses, so the two agree on every name the tests can express. Test-first in intent: RED and GREEN were not observed — the host forbids every Gradle, kotlinc or test run, so no lifecycle evidence is claimed. Config-only exclusions: no clock read, no `android`/`java.io`/`java.nio`/`Random`/coroutines token in either file (checked by reading the files; not run), so PurityTest's `src/main` scan and `detekt.yml`'s `ForbiddenImport` gate pass by construction. No Gradle, kotlinc or test command ran — this host forbids them. Moved to `## Verification debt`: `./gradlew :core-domain:test`, the P1.4 line (5 tests). Files touched: `core-domain/src/main/kotlin/com/danielneira/setronomo/domain/song.kt` (new), `core-domain/src/test/kotlin/com/danielneira/setronomo/domain/SongTest.kt` (new), `odd/ROADMAP.md` (P1.4's box, one debt line, this line).

- **L23** — 2026-12-13 — P1.5 — authored `core-domain/src/main/kotlin/com/danielneira/setronomo/domain/clock.kt` (new, grid half only): `samplesPerBeat(sampleRate, bpm)` as a Double (private, `require`s positive inputs), `roundHalfUp` (private, `floor(x + 0.5)`), `beatFrame(originFrame, beatIndex, sampleRate, bpm)` = `originFrame + round(beatIndex * samplesPerBeat)` per §7.1, and `beatIndexAt(originFrame, nowFrame, sampleRate, bpm)` clamped to 0 before the origin. Plus `core-domain/src/test/kotlin/com/danielneira/setronomo/domain/ClockTest.kt` (new): 8 JVM tests named after the behaviour they cover, the 60 s table walk at 120 BPM asserting each of the 120 beat frames and a zero interval error, and 2 880 000 frames at the 60 s mark. Quoted rules (plan §5, read in full): **R9** "Every domain function is pure: same input, same output, no timers, no storage, no I/O, no clock read." **R11** "Start from stopped always begins at beat 1." R11's session anchoring is `MetronomeSessionViewModel.start` (P3.2); this file supplies only the arithmetic the anchor uses. Section read: §7.1 "The absolute sample origin" (`beatFrame(n) = originFrame + round(n * samplesPerBeat)`, `samplesPerBeat = sampleRate * 60 / bpm`, a Double). Decisions, all provisional — owner may override: (a) the grid is in audio frames (`Long`), not the source's milliseconds, because T06's "absolute frame of beat N" and §7.1 name frames as the unit and the audio path needs them; the source's `beatTimeMs` is a ms port that the plan does not carry; (b) `beatIndexAt` is corrected against `beatFrame` after the floor estimate, because `beatFrame` rounds and a plain floor disagrees with it near a boundary (137 BPM, frame 105109 is beat 5 but the estimate floors to 4) — two loops keep the index and the frame of that beat in agreement, which the schedule relies on; (c) rounding is half-up by `floor(x + 0.5)`, not Kotlin's `round` (ties-to-even), so the grid and `tempo.kt`'s R1 use one convention; (d) `sampleRate` and `bpm` must be positive and a negative beat index is rejected with `require` — an invalid input has no honest frame, the same reason `clampBpm` rejects NaN; (e) the table walk is in frames, not ms, so its exact values are integers (24 000 per beat at 120 BPM and 48 kHz), not a floating-point comparison. T06's tempo-segment half (`beatsBetween`, `TempoSegment`, R10's mid-bar change) is not written here: it is P1.6's task and is out of this session's scope. Config-only exclusions: no clock read, no `android`/`java.io`/`java.nio`/`Random`/coroutines token in either file (checked by reading the files, not run), so PurityTest's `src/main` scan and `detekt.yml`'s `ForbiddenImport` gate pass by construction. Test-first in intent: RED and GREEN were not observed — the host forbids every Gradle, kotlinc or test run, so no lifecycle evidence is claimed. Hand arithmetic checked in the parent: 48 000 × 60 / 137 = 21 021.8978…, so beat 2 is 42 043.795… and rounds to 42 044; beat 5 is 105 109.489… and the index at 105 109 is 5, at 105 108 is 4. Moved to `## Verification debt`: `./gradlew :core-domain:test`, the P1.5 line (8 tests). Files touched: `core-domain/src/main/kotlin/com/danielneira/setronomo/domain/clock.kt` (new), `core-domain/src/test/kotlin/com/danielneira/setronomo/domain/ClockTest.kt` (new), `odd/ROADMAP.md` (P1.5's box, one debt line, this line).

- **L24** — 2026-12-13 — P1.6 — added `clock.kt`'s tempo-segment half: `TempoSegment(fromBeat, bpm)`, `beatFrameInSegments` and `beatIndexAtInSegments` (§7.7: a BPM change opens a segment at the first uncommitted beat; earlier beats keep their frames, the beat index stays one unbroken count, so R10's "never skips a beat" is structural). Six JVM tests appended to `ClockTest.kt` (hand-computed frames at 48 kHz: 120→60 BPM gives 0, 24000, 48000, 96000, 144000; a 137 BPM segment gives 114044 for beat 5). Decisions, provisional — owner may override: (a) each segment's span is rounded half-up on its own and summed, so a segment's beats round from the segment start and a later tempo change never moves earlier frames; (b) segments must be non-empty, start at beat 0 and strictly increase, else `IllegalArgumentException` (port of the source's `assertSegments`); (c) T06's "12 JVM" total is reached with P1.5's 8 plus these 6 (14), the count is a floor not a cap. No Gradle or test command ran — host forbids it; no RED/GREEN claimed. Moved to `## Verification debt`: `./gradlew :core-domain:test`. Files touched: `core-domain/src/main/kotlin/com/danielneira/setronomo/domain/clock.kt`, `core-domain/src/test/kotlin/com/danielneira/setronomo/domain/ClockTest.kt`, `odd/ROADMAP.md`.

- **L25** — 2026-12-13 — P1.7 — authored `tools/driftlog/build.gradle.kts` (kotlin("jvm") + `application`, depends on `:core-domain`, mainClass `DriftLogKt`), `DriftLog.kt` (`driftReport`, `formatReport`, `main`: virtual 60 s at 120 BPM / 48 kHz via `beatFrame`, 121 beat lines, intervals, summary `drift: 0 ms over 120 beats`) and `DriftLogTest.kt` (3 JVM tests). Decisions, provisional — owner may override: (a) Detekt is not applied here — the purity gate governs `:core-domain` only (N3), this module is a tool; (b) timestamps are integer ms from frames (`frame*1000/rate`), exact at 120 BPM/48 kHz; (c) repositories declared in-module (L6). No Gradle command ran — host forbids it; moved to `## Verification debt`: `./gradlew :tools:driftlog:test :tools:driftlog:run`. Files touched: `tools/driftlog/**` (new), `odd/ROADMAP.md`.

- **L26** — 2026-12-13 — P1.8 — authored `core-domain/src/main/kotlin/com/danielneira/setronomo/domain/duration.kt` (new: `DURATION_MIN_SECONDS`/`DURATION_MAX_SECONDS`, `formatDuration`, `parseDuration` returning sealed `ValidDuration(seconds: Int?)` / `RejectedDuration(reason)`) and `DurationTest.kt` (new, 10 JVM tests, T08's count). Ported from the source's `src/domain/duration.ts` for parity. Decisions, provisional — owner may override: (a) empty or blank input is `ValidDuration(null)` (clearing is an answer); out-of-range is refused, never clamped; (b) `formatDuration` rejects seconds outside 1..3599 with `IllegalArgumentException` since R21 allows no other stored value; (c) the source's `parseDurationInput` is named `parseDuration` as the task line says; (d) regex uses explicit `[0-9]`. No Gradle or test command ran — host forbids it; no RED/GREEN claimed. Moved to `## Verification debt`: `./gradlew :core-domain:test`. Files touched: `duration.kt`, `DurationTest.kt`, `odd/ROADMAP.md`.

- **L27** — 2026-12-13 — P2.1 — authored `app/src/main/kotlin/com/danielneira/setronomo/data/SetlistRepository.kt` (new: `Setlist`, `Song`, `SongValues`, `MoveDirection`, and the ten-method `SetlistRepository` interface of plan §6, all `suspend`) and `Seed.kt` (new: `SEED_SETLIST_NAME = "Example list"`, `SeedSong`, `SEED_SONGS` — Song 1 120 4/4, Song 2 100 3/4, Song 3 90 6/8, per §8.3), plus `implementation(project(":core-domain"))` in `app/build.gradle.kts` (`:app` had no dependency on the domain, and `Measure` is needed). Decisions, provisional — owner may override: (a) the seam is the version-1 shape, without `durationSeconds`: plan T11/P2.8 adds the duration "across the seam, both implementations and the battery", so adding it here would pre-empt that task; (b) `createSong(setlistId, values)` takes the setlist id and `SongValues` as two parameters, exactly as §6's method list writes it, not the source's `NewSong`; (c) `MoveDirection` is `UP`/`DOWN` (Kotlin enum convention); (d) methods are `suspend` rather than Flow-returning, since §6 lists plain return types and the ViewModels (P3) own the `StateFlow` views; no coroutines library is needed to declare them; (e) `Setlist`/`Song` carry no timestamps (nothing reads them; the SQLite implementation owns `created_at`). Declaration-only task: no test authored — the contract battery is P2.3's, and the seam has no behaviour to assert. No Gradle command ran — host forbids it. Moved to `## Verification debt`: `./gradlew :app:compileDebugKotlin`. Files touched: `app/src/main/kotlin/com/danielneira/setronomo/data/SetlistRepository.kt` (new), `.../data/Seed.kt` (new), `app/build.gradle.kts`, `odd/ROADMAP.md`.

- **L28** — 2026-12-13 — P2.2 — authored `app/src/main/kotlin/com/danielneira/setronomo/data/InMemorySetlistRepository.kt` (new), ported from the source's `src/data/inMemorySetlistRepository.ts`. Seeded from `SEED_SETLIST_NAME`/`SEED_SONGS` (§8.3); R18 append at last position + 1; R8 renumber from 1 after delete; R13 neighbour position swap, no-op at either end; R19 cascade; unknown ids are no-ops. Decisions, provisional — owner may override: (a) ids are counter-based opaque strings (`setlist-1`, `song-2`), never UUID, so nothing can lean on id order (§8.4 item 1) and tests stay deterministic; (b) the class is not thread-safe — ViewModels call it from one scope, and the in-memory store is a test/first-run double; (c) no durationSeconds (P2.8). No test authored here: P2.2 names no tests; the battery that exercises this class is P2.3. No Gradle command ran — host forbids it. Moved to `## Verification debt`: `./gradlew :app:compileDebugKotlin`. Files touched: `InMemorySetlistRepository.kt` (new), `odd/ROADMAP.md`.

- **L29** — 2026-12-13 — P2.3 — authored `app/src/test/kotlin/com/danielneira/setronomo/data/contract/SetlistRepositoryContract.kt` (new: abstract battery, 16 JVM tests over the public seam only) and `InMemorySetlistRepositoryContractTest.kt` (new: the in-memory runner, one `createRepository()` override). Ported from the source's `test/contract/setlistRepositoryContract.ts` for parity. Decisions, provisional — owner may override: (a) T09's "22 JVM" is a count the plan reaches with the R21 duration cases and the SQLite runner; the seam has no duration until P2.8, so those cases are deferred to it and the count here is a floor, not a cap; (b) the battery is an abstract class so P2.6's SQLite runner subclasses it unchanged; (c) no coroutines library exists in the catalog and none is added (no new dependency), so `runSuspending` drives a `suspend` call with `startCoroutine` from the stdlib and fails loudly if a call ever really suspends; (d) two cases beyond the source's: the unknown-id no-op (the seam's one stated invariant) and two consecutive moves keeping values and ids. No Gradle or test command ran — host forbids it; no RED/GREEN claimed. Moved to `## Verification debt`: `./gradlew :app:testDebugUnitTest`. Files touched: the two test files above, `odd/ROADMAP.md`.

- **L30** — 2026-12-13 — P2.4 — authored `app/src/main/kotlin/com/danielneira/setronomo/data/SqliteDriver.kt` (new: `execute`/`run`/`all` interface, §8.1's untyped-parameter guard as typealiases), `Migrations.kt` (new: migration 1's DDL verbatim from §8.1, `migrate(driver)` gated by `user_version`, seed from `Seed.kt`, `begin immediate`/`commit`/`rollback`, `pragma foreign_keys = on` first) and `app/src/test/kotlin/com/danielneira/setronomo/data/MigrationsTest.kt` (new, 4 JVM tests on a recording driver). Decisions, provisional — owner may override: (a) the driver is a Kotlin `suspend` interface with no `androidx.sqlite` binding yet — the concrete adapter belongs to the SQLite runner (P2.6) and the repository (P2.5), so no dependency was added; (b) migration 2 and `duration_seconds` stay P2.8's, so `migrate` stops at version 1 and a version-1 database is left alone until then; (c) `foreign_keys = on` runs before the transaction because the pragma is a no-op inside one; (d) the tests use a recording fake because no SQLite runs on this host — they assert statement order and gating, not SQL semantics, which P2.6 proves on real SQLite; (e) ids are `prefix-UUID`, opaque per §8.2. No Gradle command ran — host forbids it; no RED/GREEN claimed. Moved to `## Verification debt`: `./gradlew :app:testDebugUnitTest`. Files touched: the three files above, `odd/ROADMAP.md`.
- **L31** — 2026-12-13 — P2.5 — authored `app/src/main/kotlin/com/danielneira/setronomo/data/SqliteSetlistRepository.kt` (new) and `app/src/test/kotlin/com/danielneira/setronomo/data/SqliteSetlistRepositoryTest.kt` (new, 5 JVM tests on a recording driver). Cascade left to the schema; deleteSong/moveSong rewrite positions through negative parking inside `begin immediate`..`commit` with rollback; createSetlist floors `created_at` at max(now, newest+1 ms). Decisions, provisional — owner may override: (a) no coroutines library is on the classpath, so no Mutex; transactions rely on the single-connection driver serialising callers; (b) `listSetlists` orders by `created_at, rowid` as tiebreak; (c) the real-SQLite contract runner and concrete androidx.sqlite adapter stay P2.6's. No Gradle command ran — host forbids it; no RED/GREEN claimed. Moved to `## Verification debt`: `./gradlew :app:testDebugUnitTest`.

- **L32** — 2026-12-13 — P2.6 — authored `app/src/main/kotlin/com/danielneira/setronomo/data/AndroidxSqliteDriver.kt` (new: the concrete `SqliteDriver` over an `androidx.sqlite` `SQLiteConnection`), `app/src/test/.../data/contract/SqliteSetlistRepositoryContractTest.kt` (new: subclasses `SetlistRepositoryContract` unchanged, in-memory SQLite via `BundledSQLiteDriver`, migrated with `migrate`) and `.../data/SqliteMigrationsTest.kt` (new, 4 JVM tests on real SQLite: schema+seed+user_version 1, seed values, second run writes nothing and a deleted seed stays deleted, failure rolls back). Catalog gained `androidx-sqlite` and `androidx-sqlite-bundled-jvm` (pin `androidxSqlite` 2.7.1 already existed; the bundled-jvm POM was confirmed to exist on Google Maven); `app/build.gradle.kts` consumes them. Decisions, provisional — owner may override: (a) §13.1 item 5 first route taken — the runner uses androidx.sqlite's bundled SQLite on the host JVM, not Robolectric, so the real `check` constraints fire without a shadowed Android framework; if the Mac run shows otherwise, move the runner to `androidTest` (P2.7 plants the out-of-range insert); (b) `execute` splits multi-statement DDL on `;` because `prepare` takes one statement — safe for migration 1 (no semicolons in literals); (c) the bundled driver is a test-only dependency, the app's production driver (`AndroidSQLiteDriver`) wiring is P4.3's. No Gradle or test command ran — host forbids it; no RED/GREEN claimed. Moved to `## Verification debt`: `./gradlew :app:testDebugUnitTest`. Files touched: the three files above, `gradle/libs.versions.toml`, `app/build.gradle.kts`, `odd/ROADMAP.md`.

- **L33** — 2026-12-13 — P2.7 — authored `app/src/test/kotlin/com/danielneira/setronomo/data/SqliteCheckConstraintsTest.kt` (new, 4 JVM tests: planted bpm 301, bpm 29 and measure `5/4` each refused by real bundled SQLite with no row left; the bounds 300 / `6/8` accepted) and `docs/adr/0002-persistence.md` (new: N2's decision, rejected Room/SQLDelight, §13.1 item 5 verdict route, `## Results` left pending). Decisions, provisional — owner may override: (a) the refusal is asserted with `assertFails` (any Throwable), because the exact exception type of the bundled driver is not known without a run; (b) the constraint proof stays in `src/test` per P2.6's first route, ADR records the `androidTest` fallback; (c) the `duration_seconds` check is P2.8's. No Gradle or test command ran — host forbids it; no RED/GREEN claimed. Moved to `## Verification debt`: `./gradlew :app:testDebugUnitTest`. Files touched: the two files above, `odd/ROADMAP.md`.

- **L34** — 2026-12-13 — P2.8 — migration 2 across the seam. `Migrations.kt`: `MIGRATION_2` (the one `alter table song add column duration_seconds integer check (... between 1 and 3599)` of §8.1) and `migrate` now gated at version 2 (below 1: migration 1 + seed; below 2: migration 2; one transaction, rollback on failure; a version-2 database writes nothing). `Song` and `SongValues` gain `durationSeconds: Int? = null` (R21; `null` is "no duration", never 0); both repositories read, create and update it. Tests: MigrationsTest (+1: migration 2 is one alter and nothing else; existing cases moved to version 2), SqliteMigrationsTest (+1: a version-1 database with a real row gains the column, every duration null), the contract battery (+6 R21 cases: seed null, create null, create with duration, set, change and clear, survives move/delete), SqliteCheckConstraintsTest (+1: 0 and 3600 refused, 1 and 3599 accepted). Decisions, provisional — owner may override: (a) default `null` on the new fields keeps version-1 call sites valid; (b) the domain 1..3599 validation stays in `duration.kt`, the column check is the backstop; (c) T11's "+6" is met by the six battery cases, the migration/check tests are extra. No Gradle or test command ran — host forbids it; no RED/GREEN claimed. Moved to `## Verification debt`: `./gradlew :app:testDebugUnitTest`. Files touched: `Migrations.kt`, `SetlistRepository.kt`, `InMemorySetlistRepository.kt`, `SqliteSetlistRepository.kt`, the four test files above, `odd/ROADMAP.md`.

- **L35** — 2026-12-13 — P3.1 — authored `app/src/main/kotlin/com/danielneira/setronomo/state/MetronomeState.kt` (new: immutable `MetronomeState(bpm, measure, running, beatIndex)` data class, defaults 120 / 4/4 / stopped / beat 1, `DEFAULT_BPM`, `DEFAULT_MEASURE`), `.../platform/audio/BeatScheduler.kt` (new: interface only, `scheduleBeat(ScheduledBeat)` and `cancel()`; `ScheduledBeat` in absolute audio frames), `app/src/test/.../state/FakeBeatScheduler.kt` (new recording double) and `MetronomeStateTest.kt` (new, 3 JVM tests). Ported from the source's `src/state/metronomeEngine.ts` types. Decisions, provisional — owner may override: (a) `ScheduledBeat` carries `frame: Long` and `tickInBar`, not the source's `timeMs`/`barIndex`, because §7.1 and T06 put the grid in audio frames; (b) `beatIndex` is one-based in the state (R11), zero-based in `ScheduledBeat`, as in the source; (c) no state-flow wiring yet: the ViewModel and its 14 tests are P3.2/P3.3, and `lifecycle-viewmodel` is not added to the catalog until then; (d) the fake lives in `src/test` so it is not shipped. No Gradle or test command ran — host forbids it; no RED/GREEN claimed. Moved to `## Verification debt`: `./gradlew :app:testDebugUnitTest`. Files touched: the four files above, `odd/ROADMAP.md`.

- **L36** — 2026-12-13 — P3.2 — authored `app/src/main/kotlin/com/danielneira/setronomo/state/MetronomeSessionViewModel.kt` (new: `start`, `stop`, `setBpm(Int|Double)`, `incrementBpm`, `decrementBpm`; `StateFlow<MetronomeState>`; injected `nowFrame` and `BeatScheduler`) and `app/src/test/.../state/MetronomeSessionViewModelTest.kt` (new, 9 JVM tests with Turbine). R11: start from stopped sets beat index 1 and anchors the origin at `nowFrame()`; R12: stop cancels audio and keeps BPM, measure and beat index. Decisions, provisional — owner may override: (a) catalog gains `lifecycleViewmodel` 2.9.4 (`androidx-lifecycle-viewmodel`) because N5 needs the `ViewModel` base and P3.1 deferred it to here; it brings kotlinx-coroutines transitively, and the pin was NOT verified against Google Maven on this host — the Mac run will show; (b) start schedules only the first beat; the continuous beat feed is the engine's control loop (P3.6+), and R10/R3/loadSong/haltPlayback are P3.3; (c) the sample rate defaults to 48 kHz as in the drift log, injectable; (d) tests use `runBlocking` for Turbine, no coroutines-test dependency. T12's "14 JVM" is reached with P3.3. No Gradle or test command ran — host forbids it; no RED/GREEN claimed. Moved to `## Verification debt`: `./gradlew :app:testDebugUnitTest`. Files touched: the two files above, `gradle/libs.versions.toml`, `app/build.gradle.kts`, `odd/ROADMAP.md`.

- **L37** — 2026-12-13 — P3.3 — added to `MetronomeSessionViewModel.kt`: `setMeasure` (R3), `loadSong(Song)` (R6) and a private `haltPlayback` (cancels the engine and marks stopped, returns early when already stopped). Eight JVM tests appended to `MetronomeSessionViewModelTest.kt` (R3 running/stopped/next start at beat 1, R6 values as stored and stopped, running load halts, early return leaves the engine untouched, R10 BPM change keeps running/bar/engine, Turbine emissions). Decisions, provisional — owner may override: (a) R10 needs no session code: a BPM change only replaces `bpm`, and the segment opening at the next uncommitted beat is the engine's (P3.6), so the test asserts the session keeps running, beat index and engine untouched; (b) `loadSong` takes the repository's `Song` and does not re-clamp the stored BPM (R6 "exactly as stored"); (c) T12's 14 is a floor: 17 tests now. No Gradle or test command ran — host forbids it; no RED/GREEN claimed. Moved to `## Verification debt`: `./gradlew :app:testDebugUnitTest`. Files touched: the two files above, `odd/ROADMAP.md`.

- **L38** — 2026-12-13 — P3.4 — authored `app/src/main/kotlin/com/danielneira/setronomo/platform/audio/ClickSamples.kt` (new: `synthesizeClick(sampleRate, level): ShortArray` per §7.3 — 30 ms, accent 1500 Hz peak 0.7, plain 1000 Hz peak 0.5, 1 ms linear attack, 6 ms exponential decay, 2 ms cubed release ending at exactly zero, values rounded once at `peak * Short.MAX_VALUE`) and `app/src/test/.../platform/audio/ClickSamplesTest.kt` (new, 8 JVM tests, T13's count). Decisions, provisional — owner may override: (a) the function takes `Accent` as the level (the domain's two-level enum, D3) rather than a new type; (b) the 6 ms decay is read as an exponential time constant, `exp(-(t-attack)/6ms)`, and the release multiplies the envelope over the last 2 ms; (c) the frequency test counts zero crossings in a 6 ms window (±1) because no spectrum code is warranted; (d) peaks asserted within [0.9·max, max] because the sampled sine never lands exactly on its crest. No Gradle or test command ran — host forbids it; no RED/GREEN claimed and the envelope numbers are hand-reasoned, not executed. Moved to `## Verification debt`: `./gradlew :app:testDebugUnitTest`. Files touched: the two files above, `odd/ROADMAP.md`.

- **L39** — 2026-12-13 — P3.5 — authored `app/src/main/kotlin/com/danielneira/setronomo/platform/audio/BeatMixer.kt` (new: `PendingClick` with its own sample cursor, `MixResult`, pure `mixBlock(blockStart, block, pending)` and `pendingBeats(originFrame, sampleRate, segments, fromBeat, count, click)` whose frames come from `beatFrameInSegments`, never from the previous beat) and `BeatMixerTest.kt` (new, 12 JVM tests: exact offset, beat at block start, beat exactly at the next block start, beat spanning two and four blocks, late beat dropped and counted, late beats with a future beat kept pending, overlap summing, saturation both ways, tempo re-segmentation at the next uncommitted beat with committed frames unchanged, 60 s at 137 BPM within half a frame per beat). Decisions, provisional — owner may override: (a) a click with nothing written and a start frame before the block is dropped and counted (§14.3 trap 5); one already partly mixed is never dropped; (b) a tempo change is expressed by new segments opening at the first uncommitted beat; (c) overlapping clicks saturate to the 16-bit range; (d) T14's 12 tests are met here, the track behaviour is P3.6/T16's. Purity: only `TempoSegment` and `beatFrameInSegments` imported. No Gradle or test command ran — host forbids it; no RED/GREEN claimed. Moved to `## Verification debt`: `./gradlew :app:testDebugUnitTest`. Files touched: the two files above, `odd/ROADMAP.md`.

- **L40** — 2026-12-13 — P3.6 — authored `platform/audio/AudioTrackEngine.kt` (BeatScheduler over a low-latency `AudioTrack`, one dedicated thread, blocking `write()`, reused block buffer, dropped-beat and underrun counters, `cancel()`, `release()`), `BeatQueue.kt` (pure frame cursor + pending queue over `mixBlock`) and `BeatQueueTest.kt` (6 JVM tests). Decisions, provisional — owner may override: (a) decision logic split into the pure `BeatQueue` so it is JVM-testable; (b) cursor counts frames handed to the track (§7.2); `cancel()` clears owed beats without counting them as dropped; (c) `PERFORMANCE_MODE_LOW_LATENCY` via `AudioTrack.Builder` on API 26+, legacy constructor below; granted mode read-back is P3.8's; (d) `release()` leaves the track unfreed if the thread has not exited after 500 ms; (e) wiring the engine's `framesWritten` into the ViewModel's `nowFrame` is not done here. No Gradle or test command ran — host forbids it; no RED/GREEN claimed. Moved to `## Verification debt`: `./gradlew :app:testDebugUnitTest :app:compileDebugKotlin`. Files touched: the three files above, `odd/ROADMAP.md`.

- **L41** — 2026-12-13 — P3.7 — authored `app/src/main/kotlin/com/danielneira/setronomo/platform/AudioFocusController.kt` (new: `AudioFocusController`, `AudioFocusSeam`, `FocusChange`, `focusChangeOf`, `AndroidAudioFocus`) and `app/src/test/.../platform/AudioFocusControllerTest.kt` (new, 11 JVM tests over a fake seam: request on start, abandon on stop, re-request on second start, beats never touch focus, duck scales gain to 0.3 without stopping or abandoning, gain restores, `AUDIOFOCUS_LOSS` stops and stays stopped, five further fake seconds start nothing, loss while stopped changes nothing, one release path). Additive wiring: `MetronomeSessionViewModel.onRunningChanged` listener (fires only when `running` changes), `BeatScheduler.setGain`, `AudioTrackEngine` volatile gain applied per block, `FakeBeatScheduler.gains`. Decisions, provisional — owner may override: (a) `AUDIOFOCUS_LOSS_TRANSIENT` also stops, since R17 names an incoming call; (b) every stop abandons focus and resets gain so a later start does not inherit a duck; (c) pre-API-26 uses the deprecated stream-based request path (minSdk 24); (d) listener registered in the controller's `init`, before any request (§7.8). No Gradle or test command ran — host forbids it; no RED/GREEN claimed; code is uncompiled (first suspects: `AudioManager` constants in the JVM test). Moved to `## Verification debt`: `./gradlew :app:testDebugUnitTest :app:compileDebugKotlin`. Files touched: the files above, `odd/ROADMAP.md`.

- **L42** — 2026-12-13 — P3.8 — authored `app/src/androidTest/kotlin/com/danielneira/setronomo/drift/DriftHarness.kt` (`DriftHarness.run`/`summarize`, `DriftReport` with the §8 thresholds), `DriftHarnessTest.kt` (6 instrumentation tests, T16's count) and `docs/adr/0001-tick-clock.md` (decision, N1 gate, instrument, `## Results` left pending for the Mac). Added `AudioTrackEngine.performanceMode` (granted-mode read-back, -1 before start or below API 26), the `androidTest` dependencies (catalog: `androidx-test-runner` 1.7.0, `androidx-test-ext-junit` 1.3.0, `junit4` 4.13.2 — pins unverified on this host) and `testInstrumentationRunner`. Decisions, provisional — owner may override: (a) the harness measures the engine's frame-cursor pacing against `System.nanoTime`, relative to beat 0, not onset in the air — the loopback/onset number is T28's device evidence; (b) Oboe escalation stays OPEN, no decision taken without numbers (§13.1 item 4); (c) the harness drives `AudioTrackEngine` directly, independent of the ViewModel wiring. No Gradle or device run — host forbids it; no RED/GREEN claimed; code uncompiled. Moved to `## Verification debt`: P3.8 line. Files touched: the three new files, `AudioTrackEngine.kt`, `app/build.gradle.kts`, `gradle/libs.versions.toml`, `odd/ROADMAP.md`.

- **L43** — 2026-12-14 — P4.1 — authored `app/src/main/kotlin/com/danielneira/setronomo/ui/strings/Strings.kt` (new: `object Strings` with fourteen nested objects `Common`, `Format`, `Symbol`, `Navigation`, `Metronome`, `BeatDots`, `BpmEntry`, `SongName`, `SongDuration`, `SaveSong`, `Setlists`, `Songs`, `Database`, `Audio`, in §9.3's order and mirroring `src/strings.ts` key for key; fixed copy is `const val`, interpolated copy is a function; `songsText(count)` is private and written once) and `app/src/test/kotlin/com/danielneira/setronomo/ui/strings/StringsTest.kt` (new, 8 JVM tests: the fourteen plan sections are present; every fixed string is non-blank; every interpolation (21 of them) returns non-blank for a sample argument; `3:45` and `0:45`; the four symbols are each one codepoint; the song-count word; R20's setlist and song delete sentences). Plan sentences quoted verbatim: **R20** "Deleting a setlist or a song asks for confirmation first, in a dialog that names what goes: a setlist's dialog names the setlist and the number of songs that will be deleted with it, a song's dialog names the song. Cancelling changes nothing, in either case." **R21** "When set, it is a whole number of seconds from 1 to 3599 inclusive, stored as `duration_seconds` per §6 and shown as minutes and seconds — `3:45`, and `0:45` under a minute — on the song row and in the edit form." Decisions, provisional — owner may override: (a) the table is a Kotlin `object` with nested objects, not `res/values/strings.xml` (N4); (b) `Format.duration(seconds)` delegates to the domain's `formatDuration` (P1.8), so the `m:ss` rule has one owner and the table adds no second format string; (c) the table is read by reflection in the test, which needs no new dependency and covers any key added later without a test edit; the cost is that a key the plan names but nobody writes is caught only if its section is missing; (d) every key is the source's key, with the source's copy and policy comments carried as plain text, and the source's ledger references (`L12`, `L17`) dropped because they point to the source repository's own log, not this one; (e) the `StringsTest` is authored with the table and not after it, per the session protocol. Test-first in intent: RED and GREEN were not observed — the host forbids every Gradle, kotlinc or test run, so no lifecycle evidence is claimed; the reflection assumption (nested `const val` as static fields on each nested class, `INSTANCE` on each object) is unverified until the run. No Gradle command ran — host forbids it. Moved to `## Verification debt`: `./gradlew :app:testDebugUnitTest`, the P4.1 line (8 tests). Files touched: `app/src/main/kotlin/com/danielneira/setronomo/ui/strings/Strings.kt` (new), `app/src/test/kotlin/com/danielneira/setronomo/ui/strings/StringsTest.kt` (new), `odd/ROADMAP.md` (P4.1's box, one debt line, this line).

- **L44** — 2026-12-14 — P4.2 — authored `app/src/main/kotlin/com/danielneira/setronomo/ui/ink/Ink.kt` (new: `MUTED_INK_ARGB` = 0xFF767676, `Ink.muted`), `ui/AppNavHost.kt` (new: `Routes` — `metronome`, `setlists`, nested `setlist/{id}`, `tabOf`; `AppNavHost` = `Scaffold` + `NavigationBar` of two items over a `NavHost` starting at `metronome`, labels from `Strings.Navigation`) and tests `InkTest` (1) and `RoutesTest` (3). Decisions, provisional — owner may override: (a) the screens are composable slot parameters with empty defaults, since MetronomeScreen/SetlistsScreen/SetlistDetailScreen are P4.5/P4.11/P4.12; (b) the detail route highlights the Setlists tab and tab switches use save/restore state with `launchSingleTop`, so back from the detail pops to the list; (c) no icons on the bar items (the plan names none); (d) the three UI tests of T17 need a device and are P4.3+'s. No Gradle or test command ran — host forbids it; no RED/GREEN claimed; code uncompiled. Moved to `## Verification debt`: P4.2 line. Files touched: the four files above, `odd/ROADMAP.md`.

- **L45** — 2026-12-14 — P4.3 — authored `app/src/main/kotlin/com/danielneira/setronomo/platform/RepositoryProvider.kt` (new: `RepositoryProvider` seam with `suspend open(): SetlistRepository`, `DATABASE_NAME = "setronomo.db"`, and `SqliteRepositoryProvider`, which opens `AndroidSQLiteDriver` on `getDatabasePath`, wraps it in `AndroidxSqliteDriver`, runs `migrate` and returns `SqliteSetlistRepository`), `app/src/main/kotlin/com/danielneira/setronomo/state/AppSession.kt` (new: `AppSession` takes the repository, scheduler, `nowFrame`, focus seam and sample rate, builds the one `MetronomeSessionViewModel` and the one `AudioFocusController`; `release()` stops through the session then releases the engine; `AppSession.create` is the production wiring with `nowFrame = engine.framesWritten`; `AppSessionViewModel` is a `ViewModel` built by a factory that opens the repository on `Dispatchers.IO` and releases the session in `onCleared`), `app/src/main/kotlin/com/danielneira/setronomo/MainActivity.kt` (new: `ComponentActivity` that obtains `AppSessionViewModel` and composes `AppNavHost()` only once the session exists), `app/src/test/kotlin/com/danielneira/setronomo/state/AppSessionTest.kt` (new, 4 JVM tests over `FakeBeatScheduler`, a recording focus seam and `InMemorySetlistRepository`: the session holds the repository it was given; start requests focus and anchors at the clock; a focus loss stops the shared session; release stops, abandons focus and releases the engine once). Decisions, provisional — owner may override: (a) `sqlite-framework` is added to the catalog (`androidx-sqlite-framework`, on the existing `androidxSqlite` pin) and to `app/build.gradle.kts`, because plan §3 names it and D5 needs `AndroidSQLiteDriver`; no other dependency was added; (b) `AppSession` lives in a factory-built `ViewModel`, not a process singleton, so one session survives rotation and is released once, in `onCleared`; the plan names the class but not its lifetime; (c) `AppNavHost()` is composed with its empty default slots because the three screens are P4.5, P4.11 and P4.12, so the shell is reachable and shows no content yet; (d) `nowFrame` is wired to the engine's `framesWritten`, which was feasible, so no fallback log item is needed; (e) the test substitutes the in-memory repository straight into `AppSession`, so the provider's SQLite path has no JVM test here and is covered by the compile check only; (f) the manifest already declares `.MainActivity` (exported, LAUNCHER, portrait) with no permission or service, so it was not edited. Risk, device-only, not fixed: the engine's cursor keeps advancing while the thread runs silence, so a beat anchored at `framesWritten` at `start()` may already be behind the next block fill and be dropped (counted in `droppedBeats`). This is the §7.5 lookahead question, not settled here; the Mac drift harness must confirm it, and a lookahead offset is a follow-up decision. Test-first in intent: RED and GREEN were not observed — the host forbids every Gradle, kotlinc or test run, so no lifecycle evidence is claimed. No Gradle command ran. Moved to `## Verification debt`: the P4.3 line (4 JVM tests plus the compile). Files touched: `platform/RepositoryProvider.kt` (new), `state/AppSession.kt` (new), `MainActivity.kt` (new), `app/src/test/.../state/AppSessionTest.kt` (new), `gradle/libs.versions.toml` (one `[libraries]` alias), `app/build.gradle.kts` (one `implementation` line), `odd/ROADMAP.md` (P4.3's box, one debt line, this line).

- **L46** — 2026-12-14 — P4.4 — authored `app/src/main/kotlin/com/danielneira/setronomo/ui/components/Control.kt` (new: `Control` composable — one clickable box, optional painted `visible` symbol, spoken `label` as contentDescription, `Role.Button`, selected/disabled semantics, 44 dp min floor via `CONTROL_MIN_DP`, `controlPainted`) and `app/src/test/.../ui/components/ControlTest.kt` (new, 3 JVM tests: floor, word paints label, symbol paints symbol). Port of the source's `Control.tsx`. Decisions, provisional — owner may override: (a) built on foundation `clickable`/`border`, not a Material button, so the border/fill match the source (muted ink border, `#d6d6d6` fill + `#3d3d3d` border + semibold when selected); (b) the floor applies to every control, not only symbols — the source's word controls get it from padding, and T18's 44 dp promise is simpler to hold uniformly; (c) the Compose UI assertions of T18 need a device and belong to P4.5+; only the pure parts are JVM-tested. No Gradle or test command ran — host forbids it; no RED/GREEN claimed; code uncompiled. Moved to `## Verification debt`: P4.4 line. Files touched: the two files above, `odd/ROADMAP.md`.

- **L47** — 2026-12-14 — P4.5 — authored `app/src/main/kotlin/com/danielneira/setronomo/ui/metronome/MetronomeScreen.kt` (new: stateless `MetronomeScreen` built from `Control` — BPM readout as a control labelled `Strings.Metronome.editBpm(bpm)` and painted with the bare number, the entry point for P4.7; −/+; the four measures from `measureOptions()` with the current one `selected`; Start/Stop via `startStopLabel(running)`; Save and Tap entry points; plus the pure helpers `startStopLabel` and `measureOptions`) and `app/src/test/.../ui/metronome/MetronomeScreenTest.kt` (new, 5 JVM tests: Start/Stop strings, measures in domain order, their `Measure 2/4`-style names and symbols). Decisions, provisional — owner may override: (a) the screen is stateless, every press handed up; wiring to `MetronomeSessionViewModel` and `AppNavHost` is deferred to the dialog/tap tasks (P4.6–P4.9) so the screen is wired once with all its entry points; (b) no new `Strings` keys were needed; (c) the source `MetronomeScreen.tsx` is at `src/screens/`, not `src/ui/`, and was not diffed for layout — the plan's §9.2 drove the layout; (d) T18's 10 Compose UI tests need a device and are postponed to the Mac; only the pure parts are JVM-tested. No Gradle or test command ran — host forbids it; no RED/GREEN claimed; code uncompiled. Moved to `## Verification debt`: P4.5 line. Files touched: the two files above, `odd/ROADMAP.md`.

- **L48** — 2026-12-15 — P4.6 — authored `app/src/main/kotlin/com/danielneira/setronomo/ui/metronome/SaveSongDialog.kt` (new: `SaveSongDialog` with R5's name field, BPM and measure shown as read-only text captured once with an unkeyed `remember` when the dialog opens, Save and Cancel as `Control`s; pure `saveSongSubmit(raw)` mapping `validateSongName` to `Accepted(name)` or `Rejected(message)` from `Strings.SongName`) and `app/src/test/.../ui/metronome/SaveSongDialogTest.kt` (new, 4 JVM tests: empty, whitespace-only, 61 characters, trimmed valid name and the 60 boundary). R5 quoted: "BPM and measure come from the current session and are not editable in the save form." Decisions, provisional — owner may override: (a) the destination-setlist choice and create-setlist branch (`Strings.SaveSong.DESTINATION`, `CREATE_SETLIST_TITLE`) are not in this task's line, so they are left to the wiring that follows; `onSave` hands up the name and the captured values; (b) the duration field (R21) is likewise not part of the task line and is not added; (c) the dialog is stateless towards the session and not yet wired to `MetronomeScreen` (wired once, with all entry points, per L47); (d) Compose assertions of T18 need a device and are postponed to the Mac. No Gradle or test command ran — host forbids it; no RED/GREEN claimed; code uncompiled. Moved to `## Verification debt`: P4.6 line. Files touched: the two files above, `odd/ROADMAP.md`.

- **L49** — 2026-12-15 — P4.7 — authored `core-domain/.../domain/bpmEntry.kt` (new: pure `parseBpmEntry(raw)` returning `BpmEntryResult.Accepted(bpm)` or `Rejected`; trims, accepts a decimal number, rounds and clamps through `clampBpm`), `BpmEntryTest.kt` (new, 7 JVM tests: in range, clamped low, clamped high, half-up rounding, whitespace, empty, non-numeric), `app/.../ui/metronome/BpmEntryDialog.kt` (new: `BpmEntryDialog` seeded with the current BPM, pure `bpmEntrySubmit(raw, current)` mapping to `Accepted(bpm)` or `Rejected(resetText = current, Strings.BpmEntry.REJECTED)`) and `BpmEntryDialogTest.kt` (new, 3 JVM tests). R1 quoted: "Out-of-range input clamps to the nearest bound and the screen shows the clamped value." Decisions, provisional — owner may override: (a) the plan puts the reducer in `bpmEntry.kt` and no source `bpmEntry.ts` exists to port, so the grammar is mine: optional sign, digits with optional fraction; exponents, hex, `NaN` and `Infinity` are rejected as not a tempo; (b) the confirm button reuses `Strings.Common.SAVE` because the table has no "Set" key and no new scope is added; (c) the readout entry point was already built in P4.5 (`onEditBpm`); wiring dialog to screen is left to the single wiring step per L47; (d) Compose UI cases of T19 need a device and are postponed to the Mac; tap tempo is P4.8. No Gradle or test command ran — host forbids it; no RED/GREEN claimed; code uncompiled. Moved to `## Verification debt`: P4.7 line. Files touched: the four files above, `odd/ROADMAP.md`.

- **L50** — 2026-12-15 — P4.8 — authored `app/src/main/kotlin/com/danielneira/setronomo/ui/metronome/TapTempoSurface.kt` (new: `TapTempoSurface.tap(timestampMs): Int?` holding the `TapState` and delegating to P1.3's `registerTap`; `null` means R4 leaves BPM unchanged) and `TapTempoSurfaceTest.kt` (new, 4 JVM tests with injected timestamps: first tap no tempo, 500 ms interval gives 120, mean of 500/450 gives 126, a gap over 2000 ms restarts the series). Decisions, provisional — owner may override: (a) the surface owns no clock; the screen's existing `onTap` caller reads the time and passes it in, wired once with the other entry points per L47; (b) no new Strings, `Strings.Metronome.TAP` already exists; (c) T19's 12 UI tests need a device and are postponed to the Mac. No Gradle or test command ran — host forbids it; no RED/GREEN claimed; code uncompiled. Moved to `## Verification debt`: P4.8 line. Files touched: the two files above, `odd/ROADMAP.md`.

- **L51** — 2026-12-15 — P4.9 — authored `app/src/main/kotlin/com/danielneira/setronomo/ui/components/BeatDots.kt` (new: pure `tickInBar(measure, beatIndex)` = floorMod(beatIndex-1, ticksPerBar), pure `beatDots(measure, running, beatIndex)` giving each dot's position, `accentAt` level and marked flag, and the `BeatDots` composable; accent dots 20 dp, plain 12 dp, so 6/8's two accents read apart without colour; each dot's spoken name from `Strings.BeatDots.beat`) and `ui/components/BeatDotsTest.kt` (new, 6 JVM tests: dot counts, nothing marked while stopped, 6/8 accents on dots 1 and 4, marked dot wraps across bars — beat indices 5, 6, 7 mark dots 1, 2, 3, the `0.1c` L4 pin — measure change at beat 1, zero-based bar position). Decisions, provisional — owner may override: (a) the marked dot is derived from the session's one-based `beatIndex` via `tickInBar`, since `MetronomeState` carries no tick field; (b) accent is shown by size, mark by fill; (c) wiring into `MetronomeScreen` is left to the single wiring step per L47; (d) T20's 8 Compose UI tests need a device and are postponed to the Mac. No Gradle or test command ran — host forbids it; no RED/GREEN claimed; code uncompiled. Moved to `## Verification debt`: P4.9 line. Files touched: the two files above, `odd/ROADMAP.md`.

- **L52** — 2026-12-16 — P4.10 — authored `app/src/main/kotlin/com/danielneira/setronomo/ui/components/ConfirmDialog.kt` (new: `ConfirmContent`, pure `setlistDeleteConfirm(name, songCount)` and `songDeleteConfirm(name)` reading R20's sentences from `Strings`, and the `ConfirmDialog` composable — only Delete calls `onConfirm`, Cancel and dismissal call `onCancel`) and `ConfirmDialogTest.kt` (new, 3 JVM tests: setlist sentence with 3 songs, singular for 1 song, song sentence). Decisions, provisional — owner may override: (a) the dialog takes pre-built content so its sentences are testable without a device; (b) no new Strings keys; (c) T21's Compose assertions (Cancel leaves rows) need a device and are postponed to the Mac; wiring is P4.11/P4.12. No Gradle or test command ran — host forbids it; no RED/GREEN claimed; code uncompiled. Moved to `## Verification debt`: P4.10 line. Files touched: the two files above, `odd/ROADMAP.md`.

- **L53** — 2026-12-16 — P4.11 — authored `app/src/main/kotlin/com/danielneira/setronomo/ui/setlists/SetlistsScreen.kt` (new: stateless `SetlistsScreen` with create, per-row open/rename/delete `Control`s and the live song count; pure `setlistRows` pairing each setlist with its song count, R19) and `SetlistNameDialog.kt` (new: create/rename dialog; pure `setlistNameSubmit` trims and rejects empty with `Strings.Setlists.EMPTY_NAME`), plus `SetlistsScreenTest.kt` (new, 3 JVM tests). Delete goes through the existing R20 `ConfirmDialog`/`setlistDeleteConfirm`, driven by the host. Decisions, provisional — owner may override: (a) the screen is stateless and unwired; repository loading, the dialogs' host state and `AppNavHost` wiring are done once with the other screens, as in L47; (b) song counts come from a map of songs per setlist, so the host can recompute them whenever a song is saved (the L14 class), no cached count; (c) no new Strings keys; (d) T21's 11 Compose UI tests need a device and are postponed to the Mac. No Gradle or test command ran — host forbids it; no RED/GREEN claimed; code uncompiled. Moved to `## Verification debt`: P4.11 line. Files touched: the three files above, `odd/ROADMAP.md`.

- **L54** — 2026-12-16 — P4.12 — authored `app/src/main/kotlin/com/danielneira/setronomo/ui/setlists/SetlistDetailScreen.kt` (new: stateless `SetlistDetailScreen` listing song rows; each row is a one-tap `Control` that calls `onLoad(song)` with the stored values (R6), plus an edit `Control` (`onEdit(song)`) and a delete `Control` (`onDelete(song)`), the delete confirmed by the host through `songDeleteConfirm`; pure `SongRow`, `songRows` (name, BPM and measure exactly as stored, in stored order) and `songRowVisible`) and `app/src/test/kotlin/com/danielneira/setronomo/ui/setlists/SetlistDetailScreenTest.kt` (new, 3 JVM tests: stored values in stored order, row text with no duration, the row hands up the stored song). Quoted **R6** (plan §5): "Loading a song sets BPM and measure exactly as stored, resets the beat index to 1, and leaves the metronome stopped." Decisions, provisional — owner may override: (a) the row's edit and delete affordances are explicit `Control` buttons (✎ and ✕, the same glyphs and pattern as `SetlistsScreen`), not a swipe or a long press, following the plan's §11 item 7 recommendation (an explicit row button); (b) the R21 duration is not shown (P4.18), so `songRowVisible` carries name, BPM and measure only; (c) the screen is stateless and unwired, the same as `SetlistsScreen` (L47, L53): the load call into `MetronomeSessionViewModel.loadSong`, the edit dialog (P4.15) and the delete host are wired once with the other detail behaviour; (d) no move, advance or Start/Stop (P4.13, P4.14); (e) no new `Strings` keys, every label and sentence comes from the existing `Strings.Songs` and `Strings.Format`; (f) the Compose UI assertions of T22 need a device and are postponed to the Mac; only the pure parts are JVM-tested. Test-first in intent: RED and GREEN were not observed — the host forbids every Gradle, kotlinc or test run, so no lifecycle evidence is claimed. No Gradle or test command ran — host forbids it. Moved to `## Verification debt`: the P4.12 line (3 tests). Files touched: `app/src/main/kotlin/com/danielneira/setronomo/ui/setlists/SetlistDetailScreen.kt` (new), `app/src/test/kotlin/com/danielneira/setronomo/ui/setlists/SetlistDetailScreenTest.kt` (new), `odd/ROADMAP.md` (P4.12's box, one debt line, this line).

- **L55** — 2026-12-16 — P4.13 — authored `app/src/main/kotlin/com/danielneira/setronomo/ui/setlists/SetlistDetailScreen.kt` (edited: stateless `SetlistDetailScreen` gains per-row move up (▲) and move down (▼) `Control`s calling `onMoveUp(song)` / `onMoveDown(song)`, the first row's up and the last row's down disabled, and one `Next song` `Control` above the list calling `onAdvance(song)` with the target, disabled when there is none; pure `canMoveUp(index)`, `canMoveDown(index, count)` and `advanceTarget(songs, currentId)`; `currentSongId` is a defaulted parameter so the screen stays unwired) and `app/src/test/kotlin/com/danielneira/setronomo/ui/setlists/SetlistDetailScreenTest.kt` (edited: 4 new JVM tests, 7 in total: move availability at first, last and single row; advance targets the next song mid-list; no target at the last song; no target without a current song or for an unlisted one). Quoted **R13** (plan §5): "Setlist order is stored as an explicit integer position, and reordering neither loses nor duplicates a song." Quoted **R14** (plan §5): "Setlist advance moves to the next song, loads it per R6 and leaves the metronome stopped. At the last song, advance is disabled." Decisions, provisional — owner may override: (a) move and advance are handed up as callbacks and the screen does not call the repository or the session, the same as the other detail actions (L54); the move itself is the repository's `moveSong` (P2.3/P2.5), not this task; (b) the advance control is one control above the list, not a per-row control, because R14 names one song-advance action; (c) the advance load (`loadSong`, stopped) is the host's wiring, deferred with the rest of the detail wiring; this screen only chooses the target; (d) the current-song highlight and the Start/Stop control are P4.14, so `currentSongId` has no painted effect here; (e) the move and advance glyphs and labels reuse existing `Strings.Symbol.MOVE_UP`/`MOVE_DOWN` and `Strings.Songs.moveUp`/`moveDown`/`ADVANCE`, so no `Strings.kt` key was added and `StringsTest` is unchanged; (f) the Compose assertions of T22 (disabled controls, one tap moves) need a device and are postponed to the Mac; only the pure parts are JVM-tested. Test-first in intent: RED and GREEN were not observed — the host forbids every Gradle, kotlinc or test run, so no lifecycle evidence is claimed. No Gradle or test command ran — host forbids it; no RED/GREEN claimed; code uncompiled. Moved to `## Verification debt`: the P4.13 line (7 tests). Files touched: `app/src/main/kotlin/com/danielneira/setronomo/ui/setlists/SetlistDetailScreen.kt`, `app/src/test/kotlin/com/danielneira/setronomo/ui/setlists/SetlistDetailScreenTest.kt`, `odd/ROADMAP.md` (P4.13's box, one debt line, this line).

- **L56** — 2026-12-17 — P4.15 — authored `app/src/main/kotlin/com/danielneira/setronomo/ui/setlists/EditSongDialog.kt` (new: `EditSongDialog` seeded with the song's name, Save/Cancel as `Control`s, inline message from `Strings.SongName`; pure `editSongSubmit(raw)` delegating to R5's `saveSongSubmit`) and `EditSongDialogTest.kt` (new, 3 JVM tests). Decisions, provisional — owner may override: (a) name only, BPM/measure not editable and duration left to P4.18; (b) the rule is shared with the save form so R5 has one owner; (c) stateless and unwired, host wiring done once per L47; the repository write is `updateSong` by the host; (d) no new Strings keys (`Songs.editTitle`, `SaveSong.NAME_FIELD`, `Common.SAVE/CANCEL` exist); (e) T22's Compose assertions need a device, postponed to the Mac. No Gradle or test command ran — host forbids it; no RED/GREEN claimed; code uncompiled. Moved to `## Verification debt`: P4.15 line. Files touched: the two files above, `odd/ROADMAP.md`.

- **L57** — 2026-12-17 — P4.16 — authored `app/src/main/kotlin/com/danielneira/setronomo/ui/metronome/DestinationPicker.kt` (new: pure `resolveDestination(setlists, chosenId)` returning `Target`, `Rejected(Strings.SaveSong.SETLIST_REQUIRED)` or `NeedsNewSetlist`; `destinationPickerVisible`; `DestinationPicker` composable listing setlists in the given creation order with only `chosenId` selected) and `DestinationPickerTest.kt` (new, 5 JVM tests). R18 quoted: "With two or more, the form lists them and the song goes to the one chosen: no list is preselected, and saving with no destination chosen writes nothing and says a setlist has to be picked." Decisions, provisional — owner may override: (a) one setlist shows no picker and targets it; (b) an id not in the list counts as no choice; (c) zero setlists returns `NeedsNewSetlist` and is handled by P4.17; (d) the picker is not yet embedded in `SaveSongDialog` nor wired to `listSetlists()` — that single wiring is with P4.17 per L47; (e) no new Strings keys; (f) T23's Compose cases need a device, postponed to the Mac. No Gradle or test command ran — host forbids it; no RED/GREEN claimed; code uncompiled. Moved to `## Verification debt`: P4.16 line. Files touched: the two files above, `odd/ROADMAP.md`.
