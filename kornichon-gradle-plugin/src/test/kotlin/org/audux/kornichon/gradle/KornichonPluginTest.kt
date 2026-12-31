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

    @Test
    fun derivesDeviceTestApplicationIdFromPackageName() {
        val project = ProjectBuilder.builder().withProjectDir(tempFolder.root).build()
        project.pluginManager.apply("org.audux.kornichon")
        val extension = project.extensions.getByType(KornichonExtension::class.java)
        assertEquals("org.audux.kornichon.generated.test", extension.deviceTestApplicationId.get())
    }

    @Test
    fun readsDeviceSerialFromGradleProperty() {
        val key = "org.gradle.project.kornichon.deviceSerial"
        System.setProperty(key, "emulator-5554")
        try {
            val project = ProjectBuilder.builder().withProjectDir(tempFolder.root).build()
            project.pluginManager.apply("org.audux.kornichon")
            val extension = project.extensions.getByType(KornichonExtension::class.java)
            assertEquals("emulator-5554", extension.deviceSerial.get())
        } finally {
            System.clearProperty(key)
        }
    }

    @Test
    fun enablesScreenshotUpdateWhenUpdateTaskIsRequested() {
        val project = ProjectBuilder.builder().withProjectDir(tempFolder.root).build()
        project.gradle.startParameter.setTaskNames(listOf("updateScreenshots"))
        project.pluginManager.apply("org.audux.kornichon")
        val task = project.tasks.getByName("generateScreenshotConfig") as GenerateScreenshotConfig
        assertEquals(true, task.update.get())
    }

    @Test
    fun enablesScreenshotUpdateWhenDeviceUpdateTaskIsRequested() {
        val project = ProjectBuilder.builder().withProjectDir(tempFolder.root).build()
        project.gradle.startParameter.setTaskNames(listOf("updateDeviceScreenshots"))
        project.pluginManager.apply("org.audux.kornichon")
        val task = project.tasks.getByName("generateScreenshotConfig") as GenerateScreenshotConfig
        assertEquals(true, task.update.get())
    }

    @Test
    fun enablesScreenshotUpdateFromGradleProperty() {
        val key = "org.gradle.project.kornichon.screenshots.update"
        System.setProperty(key, "true")
        try {
            val project = ProjectBuilder.builder().withProjectDir(tempFolder.root).build()
            project.pluginManager.apply("org.audux.kornichon")
            val task =
                project.tasks.getByName("generateScreenshotConfig") as GenerateScreenshotConfig
            assertEquals(true, task.update.get())
        } finally {
            System.clearProperty(key)
        }
    }

    @Test
    fun propagatesCustomExtensionValuesToTasks() {
        val project = ProjectBuilder.builder().withProjectDir(tempFolder.root).build()
        project.pluginManager.apply("org.audux.kornichon")
        val extension = project.extensions.getByType(KornichonExtension::class.java)
        extension.packageName.set("com.example")
        extension.objectName.set("MyFeatures")
        extension.screenshotTag.set("visual")
        extension.adbExecutable.set("/opt/adb")
        extension.deviceSerial.set("emulator-5554")
        extension.screenshotsDir.set(File(tempFolder.root, "goldens"))
        extension.screenshotOutputDir.set(File(tempFolder.root, "out"))

        val generate = project.tasks.getByName("generateFeatureSources") as GenerateFeatureSources
        assertEquals("com.example", generate.packageName.get())
        assertEquals("MyFeatures", generate.objectName.get())

        val screenshotTask =
            project.tasks.getByName("generateScreenshotConfig") as GenerateScreenshotConfig
        assertEquals("visual", screenshotTask.tag.get())
        assertEquals(
            File(tempFolder.root, "goldens").absolutePath,
            screenshotTask.goldenDirectory.get(),
        )
        assertEquals(
            File(tempFolder.root, "out").absolutePath,
            screenshotTask.outputDirectory.get(),
        )

        val push = project.tasks.getByName("pushScreenshotsToDevice") as PushScreenshotsToDevice
        assertEquals("/opt/adb", push.adbExecutable.get())
        assertEquals("emulator-5554", push.deviceSerial.get())

        val pull = project.tasks.getByName("pullScreenshotsFromDevice") as PullScreenshotsFromDevice
        assertEquals("/opt/adb", pull.adbExecutable.get())
        assertEquals("emulator-5554", pull.deviceSerial.get())
    }

    @Test
    fun wiresUpdateTasksToTestTasks() {
        val project = ProjectBuilder.builder().withProjectDir(tempFolder.root).build()
        project.tasks.register("allTests")
        project.tasks.register("connectedAndroidDeviceTest")
        project.pluginManager.apply("org.audux.kornichon")

        val update = project.tasks.getByName("updateScreenshots")
        assertTrue(
            update.taskDependencies.getDependencies(update).any { it.name == "allTests" },
        )

        val updateDevice = project.tasks.getByName("updateDeviceScreenshots")
        val deviceDeps = updateDevice.taskDependencies.getDependencies(updateDevice).map { it.name }
        assertTrue(deviceDeps.contains("connectedAndroidDeviceTest"))
        assertTrue(deviceDeps.contains("pullScreenshotsFromDevice"))
    }

    @Test
    fun wiresDeviceTestToPushAndPullTasks() {
        val project = ProjectBuilder.builder().withProjectDir(tempFolder.root).build()
        project.tasks.register("connectedAndroidDeviceTest")
        project.pluginManager.apply("org.jetbrains.kotlin.multiplatform")
        project.pluginManager.apply("org.audux.kornichon")

        val deviceTest = project.tasks.getByName("connectedAndroidDeviceTest")
        assertTrue(
            deviceTest.taskDependencies.getDependencies(deviceTest).any {
                it.name == "pushScreenshotsToDevice"
            },
        )
        assertTrue(
            deviceTest.finalizedBy.getDependencies(deviceTest).any {
                it.name == "pullScreenshotsFromDevice"
            },
        )
    }
}
