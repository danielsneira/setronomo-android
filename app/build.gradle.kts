// :app — the Android application module: the Android Gradle Plugin, Compose through the BOM, the
// SDK levels and the two start-aligned version literals. Plan §10 T01 ("Project skeleton and
// mechanical purity"), §6 "Modules" (`app/ — com.android.application + Compose`), §12.2
// (versions), §13.1 items 3 and 6 (SDK levels and `java.time` desugaring); roadmap P0.6.
//
// This file is configuration only: it makes the module compilable and testable and adds no
// source. Every pin comes from gradle/libs.versions.toml — a build file consumes a pin, it never
// invents one, exactly as the root script and `:core-domain`'s do.
//
// Three surfaces are deliberately ABSENT here:
//   - no `buildTypes` and no signing block — N10's release signing, the `keystore.properties`
//     read and its missing-file error are roadmap P5.1's surface (plan §10 T27, §12.1);
//   - no `gradle.properties` read — §12.2's `versionCode`/`versionName` are written literally
//     below and move into `gradle.properties` in P5.3 (plan §10 T27);
//   - no Detekt application — the `ForbiddenImport` purity gate is `:core-domain`'s only (§5 R9,
//     N3); this module exists to hold Android code, so the gate would be a contradiction here.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    // Kotlin 2.3.10 ships the Compose compiler as this Gradle plugin, which is why no
    // compose-compiler version appears in the catalog (§3's Kotlin row).
    alias(libs.plugins.kotlin.compose)
}

// settings.gradle.kts deliberately declares no repositories at all (roadmap L6), so every module
// declares the ones it needs — `:core-domain` did the same in P0.4 (L9). `google()` is required
// for AGP, the Compose artifacts and androidx; Maven Central supplies Kotlin and JUnit.
repositories {
    google()
    mavenCentral()
}

android {
    // D4's owner answer (roadmap L2): the React Native app's own package id, kept so a same-signed
    // native APK upgrades the installed app in place and keeps its rows through migration (§12.1).
    namespace = "com.danielneira.setronomo"
    // §13.1 item 3, recorded in §3 by this task: the source's installed Expo ~58.1.0 / RN 0.88.1
    // toolchain builds with compileSdk 37, but AGP 8.13.2's tested maximum is API 36.1 and API 37
    // needs the AGP 9.1.1+ line this toolchain rejected (L4). compileSdk is a build-time number:
    // installs are governed by targetSdk below, so no device is excluded by the difference.
    compileSdk = 36

    defaultConfig {
        applicationId = "com.danielneira.setronomo"
        // minSdk 24 and targetSdk 36 are taken UNCHANGED from the source's Expo SDK 58 defaults,
        // per SPEC §3's policy quoted in §3: "keep Expo's default minimum. Do not raise the
        // floor." A newer floor would exclude a bandmate's older phone for no capability the app
        // needs.
        minSdk = 24
        targetSdk = 36

        // §12.2's start-aligned literals, the values the source's `app.json` carries today, so the
        // two artifacts stay comparable. P5.3 moves both into `gradle.properties` (plan §10 T27).
        versionCode = 1
        versionName = "0.1.0"

        // P3.8: the on-device DriftHarness (androidTest) runs on AndroidJUnitRunner.
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        // Java 17 bytecode from the JDK 21 toolchain below — the React Native template's own
        // convention, and D8 desugars it down to minSdk 24.
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        // §13.1 item 6 resolves WITH item 3: minSdk 24 is below API 26, so `java.time` needs
        // core-library desugaring. Off would put `Instant` out of reach on the floor device;
        // `desugar_jdk_libs` 2.1.5, the latest stable, is the implementation (see dependencies).
        isCoreLibraryDesugaringEnabled = true
    }

    kotlinOptions {
        // The bytecode half of the 17 above; the Kotlin plugin has its own knob for it.
        jvmTarget = "17"
    }

    buildFeatures {
        // Still required with Kotlin 2.3.10: the Compose compiler plugin supplies the compiler,
        // this flag turns Compose on for the module's sources.
        compose = true
    }
}

// JDK 21, pinned by plan §3 as a continuity choice (the source already builds on it) and carried
// in the catalog's header; `:core-domain` pins the same toolchain (L9). The agreement matters:
// one JDK configures and compiles every module of the skeleton.
kotlin {
    jvmToolchain(21)
}

dependencies {
    // Compose through the BOM, never through per-artifact versions: the platform constraint
    // decides ui and material3's versions, so the catalog carries the BOM pin and the artifacts
    // carry no version of their own.
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)

    // ComponentActivity directly — P4.3's `MainActivity` extends it — so it is declared rather
    // than reached transitively through navigation-compose. §3's table never carried this row;
    // the catalog records it as a P0.6 addition (see its comment).
    // The pure domain (Measure, R1-R21 arithmetic) is the data layer's and the UI's one source.
    implementation(project(":core-domain"))
    implementation(libs.androidx.activity.compose)
    // D5's raw SQLite interface; AndroidxSqliteDriver (data/) adapts it to the repository's seam.
    implementation(libs.androidx.sqlite)
    // P4.3: the framework driver RepositoryProvider opens setronomo.db with (AndroidSQLiteDriver).
    implementation(libs.androidx.sqlite.framework)
    // N5: MetronomeSessionViewModel; brings kotlinx-coroutines (StateFlow) transitively.
    implementation(libs.androidx.lifecycle.viewmodel)
    // N6's `NavHost` + `NavigationBar` (plan §9.1), 2.9.8 from §3's row.
    implementation(libs.androidx.navigation.compose)

    // §13.1 item 6's desugaring implementation, without which the compileOptions flag above has
    // nothing to desugar with.
    coreLibraryDesugaring(libs.desugar.jdk.libs)

    // §11.1's Data and State suites — `./gradlew :app:testDebugUnitTest` — run on JUnit 5 with
    // Turbine asserting the `StateFlow` emissions. Turbine is §3's pinned row and lands here with
    // the module's test classpath, exactly as junit-jupiter landed in P0.4.
    testImplementation(libs.junit.jupiter)
    testImplementation(kotlin("test"))
    testImplementation(libs.turbine)
    // Real SQLite on the host JVM for P2.6's contract runner (§13.1 item 5's first route).
    testImplementation(libs.androidx.sqlite.bundled.jvm)

    // P3.8: T16's instrumentation harness (JUnit 4 is what AndroidJUnitRunner speaks).
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.junit4)
}

// Gradle's default test task does not run JUnit 5 without this line. `configureEach` covers the
// per-variant tasks AGP registers (`testDebugUnitTest`, `testReleaseUnitTest`) without naming a
// variant, so the suite §11.1 declares is the suite that runs.
tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
