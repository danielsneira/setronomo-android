# ADR-0002 — Persistence: raw SQLite through `androidx.sqlite`

Status: accepted (plan N2, D5). Evidence: authored, not yet run (see "Results").

## Decision

Raw SQLite DDL through `androidx.sqlite`, preserving the source schema and its `user_version`
migrations exactly. The repository seam (`SetlistRepository`) and the contract battery are
identical for the in-memory and SQLite implementations.

## Why not the alternatives

- **Room**: its annotation model cannot express the `check` constraints (`bpm between 30 and 300`,
  `measure in (...)`, later `duration_seconds between 1 and 3599`). A Room port would move
  enforcement into the domain and lose the constraint the contract suite exercises.
- **SQLDelight**: preserves `check`, but adds a code generator and a `.sq` build step and rewrites
  the DDL into its own dialect, for a two-table schema.

Reversible without touching R1–R21, because the seam and the battery do not change.

## Open question 13.1 item 5 — constraint fidelity

The SQLite runner uses androidx.sqlite's bundled SQLite on the host JVM, not Robolectric, so the
`check` clauses are the real engine's. `SqliteCheckConstraintsTest` plants out-of-range inserts
(bpm 301, bpm 29, measure `5/4`) and expects the database to refuse each and leave no row; the
bounds (300, `6/8`) must be accepted. If the Mac run shows a constraint does not fire, move the
runner to `androidTest` as the plan says.

## Results

Pending: `./gradlew :app:testDebugUnitTest` has not been run (the authoring host cannot build).
Record device/JVM, commit and pass/fail here after the Mac run.
