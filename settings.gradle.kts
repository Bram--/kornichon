import org.jetbrains.intellij.platform.gradle.extensions.intellijPlatform

pluginManagement {
    /**
     * Reads a version from `gradle/libs.versions.toml` by key.
     *
     * The version catalog is not available in `pluginManagement`, so the file is parsed directly.
     * The lookup fails with an actionable message if the key is missing, rather than an opaque
     * `NoSuchElementException` from `first {}`.
     */
    fun catalogVersion(key: String): String {
        val line = file("gradle/libs.versions.toml").readLines()
            .firstOrNull { it.trim().startsWith("$key =") }
            ?: error("Version '$key' not found in gradle/libs.versions.toml")
        return line.substringAfter("=").trim().trim('"')
    }

    val foojayVersion = catalogVersion("foojay")
    val intellijPlatformVersion = catalogVersion("intellijPlatform")

    includeBuild("build-logic")
    includeBuild("kornichon-gradle-plugin")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
        // The IntelliJ Platform Gradle Plugin is published to JetBrains' repository, not the
        // Gradle Plugin Portal.
        maven("https://cache-redirector.jetbrains.com/intellij-platform-gradle-plugin")
    }
    plugins {
        id("org.gradle.toolchains.foojay-resolver-convention") version foojayVersion
        // The IntelliJ Platform Gradle Plugin must be on the settings classpath so the
        // `intellijPlatform { defaultRepositories() }` extension is available in the
        // `dependencyResolutionManagement` block below.
        id("org.jetbrains.intellij.platform.settings") version intellijPlatformVersion
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention")
    // Applied (not just declared) so the `intellijPlatform` extension is available in the
    // `dependencyResolutionManagement` block below.
    id("org.jetbrains.intellij.platform.settings")
}

dependencyResolutionManagement {
    // The Kotlin Node.js toolchain (used by wasmJs browser tests) registers a Node.js
    // distribution repository. Allow it while still failing on other project repositories.
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
    repositories {
        google()
        mavenCentral()
        // The IntelliJ Platform Gradle Plugin resolves the target IDE and its transitive
        // dependencies from JetBrains' repositories, which use a non-standard layout. Because
        // this build prefers settings repositories, they must be registered here rather than in
        // the `kornichon-intellij` module. `defaultRepositories()` registers them with the
        // correct metadata.
        intellijPlatform {
            defaultRepositories()
        }
        // Node.js and Yarn distributions used by the Kotlin Node.js toolchain for wasmJs tests.
        ivy("https://nodejs.org/dist") {
            name = "Node Distributions at https://nodejs.org/dist"
            patternLayout { artifact("v[revision]/[artifact](-v[revision]-[classifier]).[ext]") }
            metadataSources { artifact() }
            content { includeModule("org.nodejs", "node") }
        }
        ivy("https://github.com/yarnpkg/yarn/releases/download") {
            name = "Yarn Distributions at https://github.com/yarnpkg/yarn/releases/download"
            patternLayout { artifact("v[revision]/[artifact](-v[revision]).[ext]") }
            metadataSources { artifact() }
            content { includeModule("com.yarnpkg", "yarn") }
        }
        // Binaryen is used by the Kotlin/Wasm toolchain to optimise wasm binaries.
        ivy("https://github.com/WebAssembly/binaryen/releases/download") {
            name = "Binaryen Distributions at https://github.com/WebAssembly/binaryen/releases/download"
            patternLayout {
                artifact("version_[revision]/[artifact]-version_[revision]-[classifier].[ext]")
            }
            metadataSources { artifact() }
            content { includeModule("com.github.webassembly", "binaryen") }
        }
        if (providers.gradleProperty("kornichon.sample.useMavenLocal").orNull == "true") {
            mavenLocal()
        }
    }
}

rootProject.name = "kornichon"

include(":kornichon-expressions")
include(":kornichon-core")
include(":kornichon-compose")
include(":kornichon-intellij")
include(":samples:login")
