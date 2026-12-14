# ADR-0001 — Tick clock on `AudioTrack` low-latency, Kotlin-first

Status: accepted as the starting point; the Oboe escalation (N1) is OPEN until the Results below are filled.

## Decision

The beat grid is a sample-frame origin plus `round(beatIndex * samplesPerBeat)` in pure `core-domain`
Kotlin (D1, §7.1). A dedicated thread mixes a 30 ms synthesized click into each outgoing block at the
exact frame offset and writes it with a blocking `AudioTrack.write()` on a track requested with
`PERFORMANCE_MODE_LOW_LATENCY` (§7.2, §7.5). Tempo changes open a segment at the first uncommitted beat (§7.7).

## Why not Oboe now

Google recommends Oboe for the lowest latency, but its own FAQ allows low-latency `AudioTrack` for generated
content. The click is a 30 ms synthesized buffer, not a sampler. Kotlin-only keeps the build free of NDK/JNI
and every non-audio piece JVM-testable. Oboe 1.10.x over JNI is adopted only if the measurement below fails.

## Escalation gate (N1, §8)

On the owner's Pixel 10, 60 s at 120 BPM: 121 of 121 beats, drift <= 5 ms, p95 jitter <= 10 ms, dropped
beats reported (expected 0), granted performance mode and underrun count recorded. Any failure opens Oboe.

## The instrument

`app/src/androidTest/.../drift/DriftHarness.kt` drives the real `AudioTrackEngine` and compares the instant the
engine's frame cursor reaches each beat with the grid. It measures the engine's pacing against the host clock,
not the sound in the air; output latency and onset in the air are the loopback/device evidence T28 records
(§7.10). Run: `./gradlew :app:connectedDebugAndroidTest --tests '*DriftHarnessTest'` and read logcat tag `DriftHarness`.

## Results

Pending: not run (the authoring host has no build or device). Record device, OS, commit, drift, p95,
dropped beats, underruns, granted performance mode and pass/fail here after the Mac run, then decide N1.
