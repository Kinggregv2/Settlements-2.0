pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/") { name = "Fabric" }
        maven("https://maven.kikugie.dev/releases") { name = "KikuGie Releases" }
        maven("https://maven.kikugie.dev/snapshots") { name = "KikuGie Snapshots" }
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
    id("dev.kikugie.stonecutter") version "0.10.1"
    // the right Loom for each Minecraft version (remapping Loom before 26.1, plain Loom after)
    id("dev.kikugie.loom-back-compat") version "0.4.3"
}

rootProject.name = "settlements2"

// The planner and the preview need nothing but Maven Central. The mod itself needs Fabric's maven.
include("core", "preview")

// The planner core and the preview: plain Java, no Minecraft (set up here, so they build without the mod too).
gradle.beforeProject {
    if (path == ":core" || path == ":preview") {
        apply(plugin = "java")
        group = providers.gradleProperty("mod_group_id").get()
        version = providers.gradleProperty("mod_version").get()
        extensions.configure<JavaPluginExtension> {
            toolchain.languageVersion = JavaLanguageVersion.of(21)
        }
        repositories {
            mavenCentral()
        }
        tasks.withType<JavaCompile>().configureEach {
            options.encoding = "UTF-8"
        }
    }
}

if (!providers.gradleProperty("s2.coreOnly").map { it.toBoolean() }.getOrElse(false)) {
    // Settlements 2 (fabric/), Settlements 2.0: Roads (roads/, its own jar, on Settlements 2's planner) and
    // Settlements 2.0: Guards (guards/, server side, Carpet fake players), each built once per Minecraft version
    // (fabric/versions/26.3 and so on). Each version's settings are in stonecutter.properties.toml.
    stonecutter {
        create(rootProject) {
            versions("26.4", "26.3", "26.2", "26.1.2", "26.1.1", "26.1", "1.21.11")
            vcsVersion = "26.3"
            // the branches' Groovy build scripts
            mapBuilds { _, _ -> "build.gradle" }
            branch("fabric") { inherit() }
            branch("roads") { inherit() }
            branch("guards") { inherit() }
        }
    }
}
