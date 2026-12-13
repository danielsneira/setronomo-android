# AGENTS.md — rules for unattended sessions in this repository

This file governs any agent session that runs in `/home/home/setronomo-android` without a
human present. Read it fully first, then read [`odd/ROADMAP.md`](./odd/ROADMAP.md). The plan
of record is [`IMPLEMENTATION_PLAN.md`](./IMPLEMENTATION_PLAN.md): the plan says what to
build, this file says how to work.

## Host limits — authoring only

This working copy lives on `dabien`: 2 cores, 2 threads, 7.8 GB of RAM. It is a code-writing
host, not a build host. The project's toolchain is Android's and none of it can run here — a
Gradle build would OOM this machine and take the session down mid-edit.

**Never run in this repository:**

- `gradle`, `gradlew`, `./gradlew`, or any Gradle task — no `assemble`, no `test`, no
  `connectedDebugAndroidTest`, no `clean`, no wrapper download.
- `flutter` anything: this is not a Flutter project, and the host's guard refuses it anyway.
- `adb`, `emulator`, `avdmanager`, `sdkmanager`, `apksigner`, `keytool`, any Android SDK
  tooling, Docker, or anything else that compiles, signs, installs or runs native code.
- Any dependency installation or version mutation.

**Allowed:** reading files, `find`/`grep`, `git status`/`git diff`/`git log`, and writing the
files the task names.

**A check you did not run is not a check that passed.** Never write "tests pass", "the build
works", "analyze is clean" or a green tick for anything that was not executed. Record every
build, test run and device procedure under `odd/ROADMAP.md` → `## Verification debt`, with the
exact command that will run it. Build and device verification belong to the Mac and the
owner's phone; a session that cannot verify a task still authors it completely.

## ODD-lite discipline

- **One roadmap task per session.** The first unchecked task in `odd/ROADMAP.md` →
  `## Phases`, and nothing else. Not two tasks, not "the rest of the phase".
- **Read the task's `Ref:` sections before writing code.** The task line is one imperative
  sentence; the section it cites is the work. Rules R1–R21 (`IMPLEMENTATION_PLAN.md` §5) are
  the specification — quote them, never paraphrase them.
- **Author the test alongside the implementation, test-first in intent.** Write the test file
  in the same session as the code it describes, assert the exact strings the rule names (R20's
  sentence, R21's `3:45` and `0:45`), and then write the smallest code that satisfies it. The
  RED and GREEN *runs* cannot happen on this host: record both commands under
  `## Verification debt`. Never claim lifecycle evidence that was not observed.
- **Keep the diff small.** Roughly ≤400 authored lines per session and per commit. If the
  unchecked task cannot fit, split it in place into `P#.#a` / `P#.#b`, keep the same `Ref:` on
  both, log the split, and do only the first half.
- **No new scope.** Nothing the plan does not have: no extra screen, no song library, no
  practice log, no widget, no foreground service, no dependency the version catalog does not
  name. If the plan seems to need something it does not say, log the observation — do not
  build it.
- **Preserve what is there.** Read a file before changing it, do not refactor neighbouring
  code, do not reformat files the task did not name.

## Git rules

- Work directly on `develop`. A work-unit commit per session on `develop` is authorized.
- Conventional Commits, English, one work unit per commit; when the plan records a `Commit
  checkpoint` for the task, use that message.
- **Never push. Never open a pull request. Never merge.** Push, the PR and the first release
  merge to `main` are the owner's decisions.
- **Never touch `main`**: no checkout, no commit, no merge, no rebase onto it.
- **Never run a destructive git command** — no `reset`, no `clean`, no `checkout --`, no
  `restore`, no `stash drop`, no `branch -D`, no history rewriting, no `--force`, no
  `--no-verify`.
- Never stage or commit anything outside the task's surfaces, and never commit
  `keystore.properties`, a keystore, `local.properties` or anything under `build/`.

## Unattended rules

- **Do not ask questions mid-session.** Make the bounded decision the plan supports — the
  smallest, most reversible option — and record it in `odd/ROADMAP.md` → `## Log` with the
  reason it was taken.
- **If genuinely blocked** (an open decision the plan assigns to the owner, a missing file, an
  ambiguity no `Ref:` resolves): leave the task unchecked, append a `## Log` line saying
  exactly what is missing and what the session would have done, and stop cleanly. Do not
  improvise around it and do not start a different task.
- **Log every session.** One `## Log` entry: date, task id, what was authored, the decisions
  taken and why, the files touched, and every check moved to `## Verification debt`.
- **The plan's open decisions stay the owner's.** D4 (app name and package id, §13.1 item 1),
  the Oboe escalation (N1, §13.1 item 4) and the acceptance of device evidence are not a
  session's to settle: implement what the plan says, log the dependency, and leave the
  decision open.
- `IMPLEMENTATION_PLAN.md` is read-only except where a task's own Done-when authorizes a
  change (T01's pinned versions and SDK levels in §3). Any other disagreement between plan and
  code is recorded in `odd/ROADMAP.md` → `## Log`, not edited into the plan.

## What is next

`odd/ROADMAP.md` is the single source of "what is next": its `## Phases` list is ordered and
the first unchecked task is the next session's whole job.
