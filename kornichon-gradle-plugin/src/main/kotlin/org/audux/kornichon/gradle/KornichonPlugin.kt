package org.audux.kornichon.gradle

import org.gradle.api.Action
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.create
import org.gradle.kotlin.dsl.register
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.targets.js.testing.KotlinJsTest
import org.jetbrains.kotlin.gradle.targets.js.testing.KotlinJsTestFramework
import org.jetbrains.kotlin.gradle.targets.js.testing.karma.KotlinKarma

/**
 * Gradle plugin `org.audux.kornichon`.
 *
 * Embeds `*.feature` files from [KornichonExtension.featuresDir] as Kotlin string constants and
 * adds the generated source to the `commonTest` source set of a Kotlin Multiplatform project.
 *
 * It also generates the `Screenshots` object used by the screenshot support and registers the
 * `updateScreenshots` and `updateDeviceScreenshots` tasks.
 */
public class KornichonPlugin : Plugin<Project> {
    public override fun apply(project: Project) {
        val extension = project.extensions.create<KornichonExtension>("kornichon")
        extension.featuresDir.convention(
            project.layout.projectDirectory.dir("src/commonTest/resources/features"),
        )
        extension.packageName.convention("org.audux.kornichon.generated")
        extension.objectName.convention("Features")
        extension.screenshotsDir.convention(
            project.layout.projectDirectory.dir("src/commonTest/resources/screenshots"),
        )
        extension.screenshotOutputDir.convention(
            project.layout.buildDirectory.dir("screenshots"),
        )
        extension.screenshotTag.convention("screenshot")
        extension.adbExecutable.convention("adb")
        extension.deviceTestApplicationId.convention(extension.packageName.map { "$it.test" })
        extension.deviceSerial.convention(
            project.providers.gradleProperty("kornichon.deviceSerial"),
        )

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
                    project.layout.buildDirectory.dir(
                        "generated/kornichon/commonTest/kotlin/features",
                    ),
                )
            }

        val updateScreenshots =
            project.gradle.startParameter.taskNames.any {
                val name = it.substringAfterLast(':')
                name == "updateScreenshots" || name == "updateDeviceScreenshots"
            } || project.providers.gradleProperty("kornichon.screenshots.update").orNull == "true"

        val generateScreenshotConfig =
            project.tasks.register<GenerateScreenshotConfig>("generateScreenshotConfig") {
                group = "kornichon"
                description = "Generates the screenshot configuration for the tests."
                packageName.set(extension.packageName)
                objectName.set("Screenshots")
                update.set(updateScreenshots)
                goldenDirectory.set(extension.screenshotsDir.map { it.asFile.absolutePath })
                outputDirectory.set(extension.screenshotOutputDir.map { it.asFile.absolutePath })
                tag.set(extension.screenshotTag)
                outputDir.set(
                    project.layout.buildDirectory.dir(
                        "generated/kornichon/commonTest/kotlin/screenshots",
                    ),
                )
            }

        val karmaConfigDir = project.layout.buildDirectory.dir("generated/kornichon/karma")
        val generateKarmaScreenshotConfig =
            project.tasks.register<GenerateKarmaScreenshotConfig>(
                "generateKarmaScreenshotConfig",
            ) {
                group = "kornichon"
                description = "Generates the Karma middleware configuration for wasmJs screenshots."
                goldenDirectory.set(extension.screenshotsDir.map { it.asFile.absolutePath })
                outputDirectory.set(extension.screenshotOutputDir.map { it.asFile.absolutePath })
                outputDir.set(karmaConfigDir)
            }

        val pushScreenshots =
            project.tasks.register<PushScreenshotsToDevice>("pushScreenshotsToDevice") {
                group = "kornichon"
                description = "Pushes golden screenshots to a connected Android device."
                goldenDirectory.set(extension.screenshotsDir)
                applicationId.set(extension.deviceTestApplicationId)
                adbExecutable.set(extension.adbExecutable)
                deviceSerial.set(extension.deviceSerial)
            }

        val pullScreenshots =
            project.tasks.register<PullScreenshotsFromDevice>("pullScreenshotsFromDevice") {
                group = "kornichon"
                description = "Pulls screenshot output from a connected Android device."
                outputDirectory.set(extension.screenshotOutputDir)
                goldenDirectory.set(extension.screenshotsDir)
                applicationId.set(extension.deviceTestApplicationId)
                update.set(updateScreenshots)
                adbExecutable.set(extension.adbExecutable)
                deviceSerial.set(extension.deviceSerial)
                mustRunAfter(project.tasks.matching { it.name == "connectedAndroidDeviceTest" })
            }

        project.tasks.register("updateScreenshots") {
            group = "kornichon"
            description = "Runs the tests and updates golden screenshots."
            dependsOn(project.tasks.matching { it.name == "allTests" })
        }

        project.tasks.register("updateDeviceScreenshots") {
            group = "kornichon"
            description = "Runs the Android device tests and updates golden screenshots."
            dependsOn(project.tasks.matching { it.name == "connectedAndroidDeviceTest" })
            dependsOn(pullScreenshots)
        }

        project.pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") {
            project.extensions.configure<KotlinMultiplatformExtension> {
                sourceSets.named("commonTest") {
                    // Passing the task provider also adds the task dependency.
                    kotlin.srcDir(generate)
                    kotlin.srcDir(generateScreenshotConfig)
                }
            }
            project.tasks
                .matching { it.name == "connectedAndroidDeviceTest" }
                .configureEach {
                    dependsOn(pushScreenshots)
                    finalizedBy(pullScreenshots)
                }
            val karmaDirectory = karmaConfigDir.get().asFile
            project.tasks.withType(KotlinJsTest::class.java).configureEach {
                if (name.endsWith("BrowserTest")) {
                    dependsOn(generateKarmaScreenshotConfig)
                    val configureKarma: (KotlinJsTestFramework) -> Unit = { framework ->
                        if (framework is KotlinKarma) {
                            framework.useConfigDirectory(karmaDirectory)
                        }
                    }
                    onTestFrameworkSet(Action<KotlinJsTestFramework> { configureKarma(this) })
                    testFramework?.let(configureKarma)
                }
            }
        }
    }
}
