package org.audux.kornichon.gradle

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.create
import org.gradle.kotlin.dsl.register
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * Gradle plugin `org.audux.kornichon`.
 *
 * Embeds `*.feature` files from [KornichonExtension.featuresDir] as Kotlin string constants and
 * adds the generated source to the `commonTest` source set of a Kotlin Multiplatform project.
 */
public class KornichonPlugin : Plugin<Project> {
    public override fun apply(project: Project) {
        val extension = project.extensions.create<KornichonExtension>("kornichon")
        extension.featuresDir.convention(
            project.layout.projectDirectory.dir("src/commonTest/resources/features"),
        )
        extension.packageName.convention("org.audux.kornichon.generated")
        extension.objectName.convention("Features")

        val generate =
            project.tasks.register<GenerateFeatureSources>("generateFeatureSources") {
                group = "kornichon"
                description = "Embeds .feature files as Kotlin string constants."
                features.from(
                    extension.featuresDir.asFileTree.matching { include("**/*.feature") },
                )
                packageName.set(extension.packageName)
                objectName.set(extension.objectName)
                outputDir.set(
                    project.layout.buildDirectory.dir("generated/kornichon/commonTest/kotlin"),
                )
            }

        project.pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") {
            project.extensions.configure<KotlinMultiplatformExtension> {
                sourceSets.named("commonTest") {
                    // Passing the task provider also adds the task dependency.
                    kotlin.srcDir(generate)
                }
            }
        }
    }
}
