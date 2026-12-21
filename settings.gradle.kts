pluginManagement {
    val foojayVersion = file("gradle/libs.versions.toml").readLines()
        .first { it.trim().startsWith("foojay =") }
        .substringAfter("=")
        .trim()
        .trim('"')

    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    plugins {
        id("org.gradle.toolchains.foojay-resolver-convention") version foojayVersion
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention")
}

dependencyResolutionManagement {
    // The Kotlin Node.js toolchain (used by wasmJs browser tests) registers a Node.js
    // distribution repository. Allow it while still failing on other project repositories.
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
    repositories {
        google()
        mavenCentral()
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
include(":samples:login")
