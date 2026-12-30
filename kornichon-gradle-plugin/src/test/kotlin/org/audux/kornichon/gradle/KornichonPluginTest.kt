package org.audux.kornichon.gradle

import java.io.File
import org.gradle.testfixtures.ProjectBuilder
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class KornichonPluginTest {
    @get:Rule val tempFolder = TemporaryFolder()

    @Test
    fun registersExtensionAndTaskWithDefaults() {
        val project = ProjectBuilder.builder().withProjectDir(tempFolder.root).build()
        project.pluginManager.apply("org.audux.kornichon")

        val extension = project.extensions.getByType(KornichonExtension::class.java)
        assertEquals("org.audux.kornichon.generated", extension.packageName.get())
        assertEquals("Features", extension.objectName.get())
        assertEquals(
            File(tempFolder.root, "src/commonTest/resources/features").canonicalFile,
            extension.featuresDir.get().asFile.canonicalFile,
        )
        assertEquals(
            File(tempFolder.root, "src/commonTest/resources/screenshots").canonicalFile,
            extension.screenshotsDir.get().asFile.canonicalFile,
        )
        assertEquals(
            File(tempFolder.root, "build/screenshots").canonicalFile,
            extension.screenshotOutputDir.get().asFile.canonicalFile,
        )
        assertEquals("screenshot", extension.screenshotTag.get())
        assertEquals("adb", extension.adbExecutable.get())

        val task = project.tasks.getByName("generateFeatureSources") as GenerateFeatureSources
        assertEquals("kornichon", task.group)
        assertEquals("org.audux.kornichon.generated", task.packageName.get())
        assertEquals("Features", task.objectName.get())
        assertEquals(
            File(tempFolder.root, "build/generated/kornichon/commonTest/kotlin/features")
                .canonicalFile,
            task.outputDir.get().asFile.canonicalFile,
        )

        val screenshotTask =
            project.tasks.getByName("generateScreenshotConfig") as GenerateScreenshotConfig
        assertEquals("kornichon", screenshotTask.group)
        assertEquals("org.audux.kornichon.generated", screenshotTask.packageName.get())
        assertEquals("Screenshots", screenshotTask.objectName.get())
        assertEquals(false, screenshotTask.update.get())
        assertEquals("screenshot", screenshotTask.tag.get())
        assertEquals(
            File(tempFolder.root, "build/generated/kornichon/commonTest/kotlin/screenshots")
                .canonicalFile,
            screenshotTask.outputDir.get().asFile.canonicalFile,
        )

        val karmaTask =
            project.tasks.getByName("generateKarmaScreenshotConfig")
                as GenerateKarmaScreenshotConfig
        assertEquals("kornichon", karmaTask.group)
        assertEquals(
            File(tempFolder.root, "build/generated/kornichon/karma").canonicalFile,
            karmaTask.outputDir.get().asFile.canonicalFile,
        )

        val pushTask = project.tasks.getByName("pushScreenshotsToDevice") as PushScreenshotsToDevice
        assertEquals("kornichon", pushTask.group)
        assertEquals("adb", pushTask.adbExecutable.get())

        val pullTask =
            project.tasks.getByName("pullScreenshotsFromDevice") as PullScreenshotsFromDevice
        assertEquals("kornichon", pullTask.group)
        assertEquals(false, pullTask.update.get())

        assertTrue(project.tasks.findByName("updateScreenshots") != null)
        assertTrue(project.tasks.findByName("updateDeviceScreenshots") != null)
    }

    @Test
    fun includesOnlyFeatureFilesFromSubdirectories() {
        val project = ProjectBuilder.builder().withProjectDir(tempFolder.root).build()
        project.pluginManager.apply("org.audux.kornichon")
        val extension = project.extensions.getByType(KornichonExtension::class.java)
        val featuresDir = File(tempFolder.root, "features").apply { mkdirs() }
        File(featuresDir, "login.feature").writeText("Feature: Login")
        File(featuresDir, "auth").mkdirs()
        File(featuresDir, "auth/reset.feature").writeText("Feature: Reset")
        File(featuresDir, "notes.txt").writeText("not a feature")
        extension.featuresDir.set(featuresDir)

        val task = project.tasks.getByName("generateFeatureSources") as GenerateFeatureSources
        val files = task.features.files.map { it.relativeTo(featuresDir).path }.sorted()
        assertEquals(listOf("auth/reset.feature", "login.feature"), files)
    }

    @Test
    fun addsGeneratedSourceToCommonTest() {
        val project = ProjectBuilder.builder().withProjectDir(tempFolder.root).build()
        project.pluginManager.apply("org.jetbrains.kotlin.multiplatform")
        project.pluginManager.apply("org.audux.kornichon")

        val kotlin = project.extensions.getByType(KotlinMultiplatformExtension::class.java)
        val commonTest = kotlin.sourceSets.getByName("commonTest")
        val featuresDir =
            File(tempFolder.root, "build/generated/kornichon/commonTest/kotlin/features")
        val screenshotsDir =
            File(tempFolder.root, "build/generated/kornichon/commonTest/kotlin/screenshots")
        assertTrue(commonTest.kotlin.srcDirs.any { it.canonicalFile == featuresDir.canonicalFile })
        assertTrue(
            commonTest.kotlin.srcDirs.any { it.canonicalFile == screenshotsDir.canonicalFile },
        )
    }
}
