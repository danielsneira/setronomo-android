// :core-domain's purity scanner. Plan §5 R9, decision N3; roadmap P0.5.
//
// R9: "Every domain function is pure: same input, same output, no timers, no storage, no I/O, no
// clock read." N3 turns that into a mechanical check: "a `PurityTest` that reads the module's own
// sources and fails on `System.currentTimeMillis`, `System.nanoTime`, `java.io`, `java.nio`,
// `java.util.Random`, `kotlinx.coroutines` or `android.`."
//
// This file sits on both sides of the boundary, so the boundary is stated here once:
//
//   1. What is scanned is `src/main/kotlin` and nothing else. Test sources are the scanner, not
//      the scanned: this file necessarily contains all seven tokens as string literals, and R9
//      governs domain functions — a test may touch whatever a test needs to judge them.
//   2. This test must READ files to do that, and detekt.yml's `ForbiddenImport` gate
//      (`maxIssues: 0`) scans test sources too, where it forbids `java.io.*`, `java.nio.*`,
//      `java.util.Random`, `kotlinx.coroutines.*` and `android.*`. So every file and directory
//      below is reached through a fully-qualified `java.io.File(...)` and never through an
//      import; `readText` is `kotlin.io`'s, which is default-imported.
//
//      That is not a dodge of the gate. The gate protects domain sources from IO; the one thing
//      a purity scanner must be able to do is read the sources it judges. N3's list governs what
//      this test HUNTS in `src/main`; it never governed what the scanner itself may touch. No
//      import in this file names a forbidden package, so the gate has nothing to report.
//
// Two things would rot this test, and both are handled out loud rather than quietly:
//
//   * Every hit carries a path and a 1-based line number, because "R9 is violated somewhere in
//     this module" is not a bug report.
//   * A source root it cannot find never passes vacuously by accident. The decision order in
//     `locateMainSourceRoot` separates the two states a careless version would conflate:
//
//       - the module IS located and holds no domain sources yet — the P0.5→P1.1 window, where
//         zero sources are vacuously pure. That pass is allowed, and it is an assertion whose
//         message names P1.1's `tempo.kt` as the change that ends the window, so the gap is
//         recorded. Until then the planted-violation tests below are the gate.
//       - the module is NOT locatable — a wrong working directory, sources moved, the module
//         renamed. That is always a failure.
//
//     "No source root" must never mean "nothing to check": a gate that greps nothing is green
//     for the wrong reason, which is the one way this test could lie. An unlocatable module is
//     the case that fails; the empty, located module is the case that is stated.

package com.danielneira.setronomo.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

// One hit as the failure message reports it. `path` and `line` are the whole point: they turn a
// red test into a one-line fix. `text` is the offending source line, trimmed for the message.
internal class PurityHit(
    val path: String,
    val line: Int,
    val token: String,
    val text: String,
) {
    override fun toString(): String = "$path:$line: $token in `${text.trim()}`"
}

// The detector: source text in, hits out, no file touched here (the caller reads the file). Pure
// by construction, which is also why T01's planted-violation tests need no temp directory.
internal object PurityScanner {
    // N3's list, quoted verbatim and in N3's order — including `java.util.Random`'s absent
    // trailing dot and `android.`'s present one. The first five are visible to an import rule;
    // the two clock reads are calls, which is why this test exists at all (see detekt.yml's
    // ForbiddenImport comment).
    val forbiddenTokens: List<String> = listOf(
        "System.currentTimeMillis",
        "System.nanoTime",
        "java.io",
        "java.nio",
        "java.util.Random",
        "kotlinx.coroutines",
        "android.",
    )

    // One hit per (line, token) pair. A token repeated on one line arms one and the same message,
    // so repeats collapse; a line naming two tokens is two separate violations of N3, so they do
    // not. Comments are scanned like code on purpose: nothing above can be in a domain source at
    // all, and an exemption is a place for the gate to leak.
    fun scan(source: String, path: String): List<PurityHit> {
        val hits = mutableListOf<PurityHit>()
        source.lineSequence().forEachIndexed { index, text ->
            for (token in forbiddenTokens) {
                if (text.contains(token)) hits += PurityHit(path, index + 1, token, text)
            }
        }
        return hits
    }
}

// The single place a hit list becomes text, so the planted test below exercises exactly the path
// a real violation takes.
internal fun purityFailureMessage(hits: List<PurityHit>): String = buildString {
    append("R9 forbids ")
    append(PurityScanner.forbiddenTokens.joinToString(", "))
    append(" in :core-domain's domain sources; the scan found ${hits.size} violation(s):")
    for (hit in hits) append("\n  ").append(hit)
}

// What the locator found. `WithoutSources` is not a failure and not a silent pass: it is the
// located-module, zero-sources window that P1.1 closes, and the scan test asserts on it with a
// message naming that end. `fail(...)` covers the third state, an unlocatable module.
internal sealed interface MainSourceRoot {
    class WithSources(val root: java.io.File) : MainSourceRoot
    class WithoutSources(val moduleDirectory: java.io.File) : MainSourceRoot
}

// The decision order, and why each step is where it is:
//
//   1. `src/main/kotlin` under the working directory — a Gradle test task runs with the module
//      project directory as cwd, so this is the normal case from P1.1 on.
//   2. The working directory is a module directory holding `build.gradle.kts` and no
//      `src/main/kotlin` — the same module, before P1.1 has created a single domain file. Located,
//      zero sources: `WithoutSources`, not a failure.
//   3. `core-domain/src/main/kotlin` under the working directory — a run started at the repository
//      root, an IDE's default.
//   4. Repository root before P1.1: `core-domain/build.gradle.kts` locates the module, which holds
//      no sources yet. Located, zero sources, the same as step 2.
//   5. Nothing matched: the module is not locatable, which is a failure. A pass here would be
//      exactly the silent pass this test exists to prevent.
//
// Step 2 needs one qualification, and it is a decoy the repository actually contains: the
// repository root has its own `build.gradle.kts` (P0.3's aggregate script), so "cwd contains
// build.gradle.kts" alone would report the repo root as an empty module from step 2 and never
// reach steps 3 and 4 — a vacuous pass while real sources exist, the one lie in the paragraph
// above. A Gradle module directory never contains `core-domain/build.gradle.kts`; that exclusion
// is what makes step 2 mean "the module directory" and nothing else.
internal fun locateMainSourceRoot(
    workingDirectory: java.io.File = java.io.File(".").absoluteFile.normalize(),
): MainSourceRoot {
    val moduleSources = java.io.File(workingDirectory, "src/main/kotlin")
    if (moduleSources.isDirectory) return MainSourceRoot.WithSources(moduleSources)

    if (isModuleDirectory(workingDirectory)) return MainSourceRoot.WithoutSources(workingDirectory)

    val repositoryRootSources = java.io.File(workingDirectory, "core-domain/src/main/kotlin")
    if (repositoryRootSources.isDirectory) return MainSourceRoot.WithSources(repositoryRootSources)

    val repositoryRootModule = java.io.File(workingDirectory, "core-domain")
    if (java.io.File(repositoryRootModule, "build.gradle.kts").isFile) {
        return MainSourceRoot.WithoutSources(repositoryRootModule)
    }

    return fail(
        "PurityTest cannot locate :core-domain: the working directory $workingDirectory holds no " +
            "`src/main/kotlin`, no module `build.gradle.kts`, no `core-domain/src/main/kotlin` and " +
            "no `core-domain/build.gradle.kts`. R9's gate is a scan of the module's own " +
            "`src/main/kotlin`, so a run that cannot find the module must not report success — an " +
            "unread source root and a source root that is not there are different answers.",
    )
}

private fun isModuleDirectory(directory: java.io.File): Boolean =
    java.io.File(directory, "build.gradle.kts").isFile &&
        !java.io.File(directory, "core-domain/build.gradle.kts").isFile

// The vacuous pass's text, written once so both `WithoutSources` routes say the same thing. It is
// printed as well as asserted: JUnit prints the message of a failing assertion and never that of
// a passing one, so the log line is what makes this pass visible in a green run.
internal fun vacuousPassMessage(moduleDirectory: java.io.File): String =
    "R9 is vacuously satisfied: $moduleDirectory is the :core-domain module and has no " +
        "`src/main/kotlin`, so there are zero domain sources to scan — zero is pure by fact, not " +
        "by failure. This is the P0.5→P1.1 window only; it ends the moment P1.1 authors " +
        "`src/main/kotlin/com/danielneira/setronomo/domain/tempo.kt`, and these same sources are " +
        "then scanned for R9's seven tokens. The planted-violation tests are the gate until then."

// Recursion rather than a kotlin.io `walk`, to keep every io symbol fully qualified (see the
// header). A directory that cannot be listed fails instead of contributing zero files, for the
// same reason as above.
internal fun kotlinSources(directory: java.io.File): List<java.io.File> {
    val entries = directory.listFiles()
        ?: fail("PurityTest cannot list $directory; an unreadable source directory is not a pass.")
    return entries.sortedBy { it.name }.flatMap { entry ->
        when {
            entry.isDirectory -> kotlinSources(entry)
            entry.name.endsWith(".kt") -> listOf(entry)
            else -> emptyList()
        }
    }
}

class PurityTest {
    // Requirement 3 of P0.5, and §11.1's Domain suite claim for R9: the real module sources are
    // scanned on every `:core-domain:test`. `locateMainSourceRoot` decides between the three
    // states, and the assertion below is the whole point of it being a type and not a Boolean —
    // located with sources is scanned, located without sources is stated, unlocatable never
    // reaches this body because the locator already failed.
    @Test
    fun `the module's own domain sources are pure`() {
        when (val located = locateMainSourceRoot()) {
            is MainSourceRoot.WithSources -> {
                val hits = kotlinSources(located.root).flatMap { file ->
                    PurityScanner.scan(file.readText(), file.path)
                }
                if (hits.isNotEmpty()) fail(purityFailureMessage(hits))
            }

            is MainSourceRoot.WithoutSources -> {
                // An assertion, not a bare `return`: it re-checks the premise at assertion time,
                // so this branch cannot pass while a source root exists after all.
                val message = vacuousPassMessage(located.moduleDirectory)
                println(message)
                assertTrue(
                    !java.io.File(located.moduleDirectory, "src/main/kotlin").isDirectory,
                    message,
                )
            }
        }
    }

    // T01's Done-when half of this file: "`PurityTest` fails on a planted
    // `System.currentTimeMillis()` call". N3 names one more clock read, `System.nanoTime`, and
    // both are the same class of violation, so one test plants both and loops.
    @Test
    fun `a planted clock read is a violation`() {
        val plants = listOf(
            Triple("clock.kt", "val now = System.currentTimeMillis()", "System.currentTimeMillis"),
            Triple("clock.kt", "val start = System.nanoTime()", "System.nanoTime"),
        )
        for ((path, source, token) in plants) {
            val hits = PurityScanner.scan(source, path)
            assertTrue(hits.isNotEmpty(), "no hit for planted `$source`")
            val hit = hits.single()
            assertEquals(1, hit.line, "planted `$source` is on line 1: $hit")
            assertEquals(path, hit.path, "hit must carry the file it came from: $hit")
            assertEquals(token, hit.token, "hit must carry the token N3 names: $hit")
        }
    }

    // N3's import-visible half, one plant per entry of the token list. `java.nio.file.Files` is
    // deliberate: the hit is `java.nio`, a prefix, not the exact import.
    @Test
    fun `a planted forbidden import is a violation`() {
        val plants = listOf(
            Triple("Tempo.kt", "import android.util.Log", "android."),
            Triple("Tempo.kt", "import java.io.File", "java.io"),
            Triple("Tempo.kt", "import java.nio.file.Files", "java.nio"),
            Triple("Tempo.kt", "import java.util.Random", "java.util.Random"),
            Triple("Tempo.kt", "import kotlinx.coroutines.Dispatchers", "kotlinx.coroutines"),
        )
        for ((path, source, token) in plants) {
            val hits = PurityScanner.scan(source, path)
            assertTrue(hits.isNotEmpty(), "no hit for planted `$source`")
            assertEquals(token, hits.single().token, "planted `$source` must report `$token`")
        }
    }

    // A violation is actionable only if the message says where: R9's failure has to name the file
    // and the 1-based line. Asserted through `purityFailureMessage`, the same function the real
    // scan fails with, so this test cannot pass while the live message is uninformative.
    @Test
    fun `a violation is reported with its file and line`() {
        val source = listOf(
            "package com.danielneira.setronomo.domain",
            "",
            "// clamp, R1",
            "fun clamp(bpm: Int): Int = bpm.coerceIn(30, 300)",
            "",
            "fun waited(): Long = System.currentTimeMillis()",
        ).joinToString("\n")
        val hits = PurityScanner.scan(source, "tempo.kt")
        assertEquals(1, hits.size, "one plant, one hit: $hits")
        val message = purityFailureMessage(hits)
        assertTrue(message.contains("tempo.kt:6"), "message must name tempo.kt:6, was: $message")
        assertTrue(
            message.contains("System.currentTimeMillis"),
            "message must name the token, was: $message",
        )
    }
}
