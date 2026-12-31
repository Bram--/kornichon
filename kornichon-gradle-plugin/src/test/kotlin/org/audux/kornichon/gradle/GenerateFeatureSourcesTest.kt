package org.audux.kornichon.gradle

import java.io.File
import org.gradle.testfixtures.ProjectBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class GenerateFeatureSourcesTest {
    @get:Rule val tempFolder = TemporaryFolder()

    private fun generate(
        features: Map<String, String>,
        packageName: String = "com.example.features",
        objectName: String = "Features",
    ): String {
        val projectDir = tempFolder.newFolder()
        val featuresDir = File(projectDir, "features").apply { mkdirs() }
        features.forEach { (path, text) ->
            val file = File(featuresDir, path)
            file.parentFile.mkdirs()
            file.writeText(text)
        }
        val project = ProjectBuilder.builder().withProjectDir(projectDir).build()
        val task =
            project.tasks
                .register("generateFeatureSources", GenerateFeatureSources::class.java)
                .get()
        task.features.from(project.fileTree(featuresDir) { include("**/*.feature") })
        task.packageName.set(packageName)
        task.objectName.set(objectName)
        task.outputDir.set(File(projectDir, "out"))
        task.generate()
        return File(projectDir, "out/$objectName.kt").readText()
    }

    @Test
    fun escapesDocstringsAndDollarSigns() {
        val featureText =
            "Feature: Docstrings\n" +
                "  Scenario: A docstring\n" +
                "    Given a docstring\n" +
                "      \"\"\"\n" +
                "      \$name and \${value} and \"quotes\" and \\backslash\n" +
                "      \"\"\"\n"

        val code = generate(mapOf("docstrings.feature" to featureText))

        assertTrue(code.contains("\\\"\\\"\\\""))
        assertTrue(code.contains("\\\$name"))
        assertTrue(code.contains("\\\${value}"))
        assertTrue(code.contains("\\\"quotes\\\""))
        assertTrue(code.contains("\\\\backslash"))
        assertTrue(code.contains("\\n"))
    }

    @Test
    fun sortsFilesByRelativePath() {
        val code =
            generate(
                linkedMapOf(
                    "z.feature" to "Feature: Z",
                    "m/b.feature" to "Feature: MB",
                    "a.feature" to "Feature: A",
                    "m/a.feature" to "Feature: MA",
                ),
            )

        val order = listOf("val A:", "val MA:", "val MB:", "val Z:").map { code.indexOf(it) }
        assertTrue(order.all { it >= 0 })
        assertEquals(order.sorted(), order)
    }

    @Test
    fun supportsSubdirectories() {
        val code = generate(mapOf("auth/reset-password.feature" to "Feature: Reset"))

        assertTrue(code.contains("val AuthResetPassword: String ="))
    }

    @Test
    fun rejectsDuplicateConstantNames() {
        val error =
            assertThrows(IllegalArgumentException::class.java) {
                generate(
                    mapOf(
                        "auth/reset-password.feature" to "Feature: One",
                        "auth-reset-password.feature" to "Feature: Two",
                    ),
                )
            }

        assertTrue(error.message.orEmpty().contains("Feature files map to the same constant name"))
    }

    @Test
    fun splitsLargeFiles() {
        val code = generate(mapOf("large.feature" to "Feature: Large\n" + "x".repeat(20_000)))

        assertTrue(code.contains("val Large: String = buildString {"))
        assertTrue(code.contains("append("))
    }

    @Test
    fun usesConfiguredPackageAndObjectName() {
        val code =
            generate(
                mapOf("login.feature" to "Feature: Login"),
                packageName = "com.example.features",
                objectName = "MyFeatures",
            )

        assertTrue(code.startsWith("package com.example.features\n"))
        assertTrue(code.contains("internal object MyFeatures {"))
        assertTrue(code.contains("val Login: String ="))
    }

    @Test
    fun normalizesWindowsLineEndings() {
        val code = generate(mapOf("windows.feature" to "Feature: Windows\r\n  Scenario: One\r\n"))

        assertTrue(code.contains("Feature: Windows\\n  Scenario: One\\n"))
        assertFalse(code.contains("\\r"))
    }

    @Test
    fun handlesEmptyFeatureDirectory() {
        val code = generate(emptyMap())

        assertTrue(code.contains("internal object Features {"))
        assertFalse(code.contains("val "))
    }

    @Test
    fun prefixesNamesStartingWithDigit() {
        val code = generate(mapOf("123.feature" to "Feature: Numbers"))

        assertTrue(code.contains("val _123: String ="))
    }

    @Test
    fun escapesControlCharactersAndLineSeparators() {
        val text = "Feature: Control\u0001\u007F\u2028\u2029"
        val code = generate(mapOf("control.feature" to text))

        assertTrue(code.contains("\\u0001"))
        assertTrue(code.contains("\\u007f"))
        assertTrue(code.contains("\\u2028"))
        assertTrue(code.contains("\\u2029"))
    }

    @Test
    fun escapesCarriageReturnAndTab() {
        val code = generate(mapOf("tabs.feature" to "Feature: A\r\tB"))

        assertTrue(code.contains("\\r"))
        assertTrue(code.contains("\\t"))
    }

    @Test
    fun rejectsFilesThatCannotProduceAConstantName() {
        val error =
            assertThrows(IllegalArgumentException::class.java) {
                generate(mapOf("---.feature" to "Feature: Empty"))
            }

        assertTrue(error.message.orEmpty().contains("Cannot derive a Kotlin name"))
    }

    @Test
    fun keepsExactlyMaxLiteralCharsInOneLiteral() {
        val code = generate(mapOf("exact.feature" to "x".repeat(8_000)))

        assertTrue(code.contains("val Exact: String = \""))
        assertFalse(code.contains("buildString"))
    }

    @Test
    fun splitsWhenExceedingMaxLiteralChars() {
        val code = generate(mapOf("over.feature" to "x".repeat(8_001)))

        assertTrue(code.contains("val Over: String = buildString {"))
    }
}
