# Setronomo Android — native port

A native Android port of [Setronomo](../Setronomo), the React Native + Expo metronome and
setlist app for band musicians: a metronome with BPM and measure, plus songs and ordered
setlists that store a tempo and a measure so a rehearsal does not start with "what was the
BPM for this one?".

**Stack.** Kotlin, Jetpack Compose, `AudioTrack` in low-latency mode, raw SQLite behind a
repository interface. No NDK, no web runtime.

**Status: planning only.** Nothing here is built. There is no Gradle project, no Kotlin
source and no APK yet — this directory holds the plan and nothing else.

**The plan** is [`IMPLEMENTATION_PLAN.md`](./IMPLEMENTATION_PLAN.md). It fixes the scope
(parity with the React Native app, no new features), the verified toolchain, the native
re-decisions of the source's decision table, the port of rules R1–R21 with their exact
wording, the audio design for a sample-accurate tick clock, the schema and its migrations,
the Compose screen map, and a 28-task breakdown that mirrors the source's `0.1b` and
`0.1c` task series.

**Source of truth** for anything the plan states about behaviour is the React Native
repository, and every claim there is a pointer, not a restatement:

- [`../Setronomo/SPEC.md`](../Setronomo/SPEC.md) — rules §5, scope §2, decisions §3, data
  model §6, screens §7, testing §9
- [`../Setronomo/odd/tasks/0.1b.md`](../Setronomo/odd/tasks/0.1b.md) — milestone `0.1b`
  breakdown, T01–T16
- [`../Setronomo/odd/tasks/0.1c.md`](../Setronomo/odd/tasks/0.1c.md) — increment `0.1c`
  breakdown, T01–T08
- [`../Setronomo/docs/audio.md`](../Setronomo/docs/audio.md),
  [`../Setronomo/docs/adr/0001-tick-clock.md`](../Setronomo/docs/adr/0001-tick-clock.md),
  [`../Setronomo/docs/adr/0007-release-signing.md`](../Setronomo/docs/adr/0007-release-signing.md)
- [`../Setronomo/src/strings.ts`](../Setronomo/src/strings.ts) — the one UI string table

This repository is documentation only. The React Native repository is read-only from here
and is never modified by work in this tree.
