// Root build script — plugin declarations and the Detekt config pointer only.
// Plan §10 T01 ("Project skeleton and mechanical purity"); roadmap P0.3.
//
// Every version comes from gradle/libs.versions.toml: a build file consumes a pin, it never
// invents one. The plugins are declared with `apply false` for the module scripts that follow —
// core-domain/build.gradle.kts is P0.4's surface, app/build.gradle.kts P0.6's,
// tools/driftlog/build.gradle.kts P1.7's. This file adds no module and no per-module build file.
//
// R9 / N3: domain purity has mechanical gates, and only one of them lives here. The compiler is
// the first — a `kotlin("jvm")` module has no `android.*` on its compile classpath — and Detekt's
// `ForbiddenImport`, configured in detekt.yml, is the second (N3: "Detekt's `ForbiddenImport` is
// the second gate"). PurityTest is P0.5's surface.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.detekt) apply false
}

// Any module that applies the Detekt plugin — only `:core-domain`, from P0.4 on — reads this
// repository's single detekt.yml instead of carrying its own copy. Detekt's defaults stay off
// (the plugin default), so the file that loads is the purity gate and nothing else.
subprojects {
    plugins.withId("io.gitlab.arturbosch.detekt") {
        extensions.configure<io.gitlab.arturbosch.detekt.extensions.DetektExtension> {
            config.setFrom(rootProject.files("detekt.yml"))
        }
    }
}
