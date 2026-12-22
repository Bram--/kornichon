package org.audux.kornichon.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

/**
 * Convention plugin `kornichon.intellij-plugin`.
 *
 * Configures a JVM-only IntelliJ Platform plugin module. It applies the Kotlin JVM plugin and
 * the IntelliJ Platform Gradle Plugin 2, pins the JVM 17 toolchain and enables `explicitApi()`.
 *
 * The `intellijPlatform` dependency configuration is created lazily by the IntelliJ Platform
 * plugin, so the platform dependency and the target IDE version are declared in the module's own
 * `build.gradle.kts` rather than here. The module also calls `intellijPlatform.defaultRepositories()`
 * so the target IDE resolves from JetBrains' repositories with the correct layout.
 *
 * This module is intentionally **not** published to Maven Central: it is a developer tool, not a
 * library. It therefore never applies `kornichon.publishing`.
 */
class KornichonIntellijPluginConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("org.jetbrains.kotlin.jvm")
            pluginManager.apply("org.jetbrains.intellij.platform")

            extensions.configure(KotlinJvmProjectExtension::class.java) {
                explicitApi()
                jvmToolchain(17)
                compilerOptions {
                    jvmTarget.set(JvmTarget.JVM_17)
                    allWarningsAsErrors.set(true)
                    // Pin the language and API versions to the oldest Kotlin the IDE toolchain
                    // supports. The IDE (Android Studio) bundles an older Kotlin compiler than
                    // the one this build uses; without a pin it reads the newer stdlib and
                    // reports "Some Kotlin runtime libraries has an unsupported binary format",
                    // which `allWarningsAsErrors` then turns into a build failure. The plugin
                    // uses no language features newer than this, so the pin is safe.
                    languageVersion.set(KotlinVersion.KOTLIN_2_3)
                    apiVersion.set(KotlinVersion.KOTLIN_2_3)
                }
            }

            // `buildSearchableOptions` launches a headless IDE to index settings, which needs a
            // display and is not required for CI. Disable it; the plugin has no settings UI.
            tasks.matching { it.name == "buildSearchableOptions" }.configureEach {
                enabled = false
            }
        }
    }
}
