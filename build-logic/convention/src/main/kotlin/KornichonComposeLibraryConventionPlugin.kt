package org.audux.kornichon.buildlogic

import org.audux.kornichon.buildlogic.internal.library
import org.audux.kornichon.buildlogic.internal.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

class KornichonComposeLibraryConventionPlugin : Plugin<Project> {
    @OptIn(ExperimentalWasmDsl::class)
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("kornichon.kmp-library")
            pluginManager.apply("org.jetbrains.compose")
            pluginManager.apply("org.jetbrains.kotlin.plugin.compose")

            val kotlin = extensions.getByType(KotlinMultiplatformExtension::class.java)
            val catalog = libs()

            // Compose UI tests on wasmJs need an executable binary so the Skiko runtime is
            // bundled by webpack. See https://youtrack.jetbrains.com/issue/CMP-4906
            kotlin.wasmJs {
                binaries.executable()
            }

            kotlin.sourceSets
                .matching { it.name == "androidDeviceTest" }
                .configureEach {
                    dependencies {
                        implementation(catalog.library("androidx-compose-ui-test-manifest"))
                    }
                }

            // The Compose resources plugin registers `copy*ComposeResourcesToAndroidAssets`
            // tasks for the Android KMP compilations but does not configure their output
            // directory. We don't use Compose resources, so point them at a build directory.
            // The task type is internal to the Compose plugin, so configure it by name.
            tasks
                .matching { it.name.endsWith("ComposeResourcesToAndroidAssets") }
                .configureEach {
                    val outputDir = layout.buildDirectory.dir("composeResources/$name")
                    outputs.dir(outputDir)
                    @Suppress("UNCHECKED_CAST")
                    (property("outputDirectory")
                            as org.gradle.api.provider.Property<org.gradle.api.file.Directory>)
                        .set(outputDir)
                }
        }
    }
}
