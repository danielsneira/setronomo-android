// :core-domain — the pure domain module. Plan §5 R9 and decision N3; roadmap P0.4.
//
// R9: "Every domain function is pure: same input, same output, no timers, no storage, no I/O, no
// clock read. The domain layer must not import `react`, `react-native` or any `expo-*` module."
//
// N3 enforces that purity by module rather than by convention, with three mechanical gates:
//
//   1. This file's plugin list. The module is `kotlin("jvm")` ONLY — no Android Gradle Plugin of
//      any kind — so there is no `android.*` on its compile classpath and an Android import fails
//      to compile. This is the first gate and the one this script creates.
//   2. Detekt's `ForbiddenImport`, as configured in the repository's single detekt.yml, which the
//      root build.gradle.kts points every Detekt-applying module at. This script applies the
//      plugin, so the gate applies here; it names no Detekt config of its own.
//   3. `PurityTest`, which scans this module's sources for clock reads and IO packages. That test
//      is roadmap P0.5's surface, not this file's.
//
// No `sourceSets` block exists on purpose. The module's two source sets are the Kotlin JVM
// plugin's own conventions, and they already match plan §6's tree exactly: `src/main/kotlin/...`
// holds the P1.x domain files, `src/test/kotlin/...` holds their tests. Overriding a convention
// that is already the planned layout would add a place for the two to drift apart.
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.detekt)
}

// JDK 21, pinned by plan §3 and carried in `[versions]`' header: the source repository already
// builds on JDK 21, so this is a continuity choice rather than a new one, and 21 is also Detekt
// 1.23.8's maximum supported JDK.
kotlin {
    jvmToolchain(21)
}

// settings.gradle.kts deliberately declares no repositories at all (roadmap L6), so each module
// declares the ones it needs. This one needs only Maven Central: `kotlin("jvm")`, Detekt and
// JUnit Jupiter are all published there, and a pure JVM module pulls in no Android artifact.
repositories {
    mavenCentral()
}

dependencies {
    // Plan §3's row is "JUnit 5 / `kotlin.test`". `kotlin("test")` auto-selects its junit5 variant
    // once `useJUnitPlatform()` is set below, and its version ships with the Kotlin plugin, which
    // the catalog's header records as the reason it has no separate pin.
    testImplementation(libs.junit.jupiter)
    testImplementation(kotlin("test"))
}

// Gradle's default test task does not run JUnit 5 without this line. §11.1's Domain suite —
// `./gradlew :core-domain:test` — is the claim this makes possible: R1, R2, R4, R5, R9, R10, R11,
// R12 and R21's arithmetic, on a classpath with no Android runtime.
tasks.test {
    useJUnitPlatform()
}

// detekt.yml's header is explicit that "the gate has to fail the module's `check`". Applying the
// plugin registers `detekt`; this line puts it on the path of `check`, so a forbidden import is a
// failed build rather than a report nobody reads.
tasks.named("check") {
    dependsOn(tasks.named("detekt"))
}
