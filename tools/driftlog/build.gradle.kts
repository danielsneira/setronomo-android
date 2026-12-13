// :tools:driftlog — the headless drift log (plan N11, roadmap P1.7). A JVM-only module whose
// `main` drives :core-domain's pure clock over a virtual 60 s at 120 BPM, so
// `./gradlew :tools:driftlog:run` is the weekend-1 exit check with no device.
plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

kotlin {
    jvmToolchain(21)
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(project(":core-domain"))
    testImplementation(libs.junit.jupiter)
    testImplementation(kotlin("test"))
}

application {
    mainClass.set("com.danielneira.setronomo.tools.driftlog.DriftLogKt")
}

tasks.test {
    useJUnitPlatform()
}
