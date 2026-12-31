package org.audux.kornichon.gradle

import java.io.File
import org.gradle.testfixtures.ProjectBuilder
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class GenerateScreenshotConfigTest {
    @get:Rule val tempFolder = TemporaryFolder()

    private fun generate(
        update: Boolean = false,
        goldenDirectory: String = "/tmp/goldens",
        outputDirectory: String = "/tmp/output",
        tag: String = "screenshot",
        packageName: String = "com.example.screenshots",
        objectName: String = "Screenshots",
    ): String {
        val projectDir = tempFolder.newFolder()
        val project = ProjectBuilder.builder().withProjectDir(projectDir).build()
        val task =
            project.tasks
                .register("generateScreenshotConfig", GenerateScreenshotConfig::class.java)
                .get()
        task.packageName.set(packageName)
        task.objectName.set(objectName)
        task.update.set(update)
        task.goldenDirectory.set(goldenDirectory)
        task.outputDirectory.set(outputDirectory)
        task.tag.set(tag)
        task.outputDir.set(File(projectDir, "out"))
        task.generate()
        return File(projectDir, "out/$objectName.kt").readText()
    }

    @Test
    fun generatesUpdateFalseByDefault() {
        val code = generate()
        assertTrue(code.contains("const val UPDATE: Boolean = false"))
        assertTrue(code.contains("const val DIRECTORY: String = \"/tmp/goldens\""))
        assertTrue(code.contains("const val OUTPUT_DIRECTORY: String = \"/tmp/output\""))
        assertTrue(code.contains("const val TAG: String = \"screenshot\""))
    }

    @Test
    fun generatesUpdateTrue() {
        val code = generate(update = true)
        assertTrue(code.contains("const val UPDATE: Boolean = true"))
    }

    @Test
    fun escapesSpecialCharacters() {
        val code = generate(goldenDirectory = "/tmp/a\"b\\c\$d")
        assertTrue(code.contains("const val DIRECTORY: String = \"/tmp/a\\\"b\\\\c\\\$d\""))
    }

    @Test
    fun usesConfiguredPackageAndObjectName() {
        val code = generate(packageName = "com.example.screenshots", objectName = "MyScreenshots")
        assertTrue(code.startsWith("package com.example.screenshots\n"))
        assertTrue(code.contains("internal object MyScreenshots {"))
    }

    @Test
    fun escapesNewlinesAndTabs() {
        val code = generate(goldenDirectory = "/tmp/a\nb\tc")
        assertTrue(code.contains("\\n"))
        assertTrue(code.contains("\\t"))
    }
}
