package org.audux.kornichon.gradle

import java.io.File
import org.gradle.testfixtures.ProjectBuilder
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class GenerateKarmaScreenshotConfigTest {
    @get:Rule val tempFolder = TemporaryFolder()

    private fun generate(
        goldenDirectory: String = "/tmp/goldens",
        outputDirectory: String = "/tmp/output",
    ): String {
        val projectDir = tempFolder.newFolder()
        val project = ProjectBuilder.builder().withProjectDir(projectDir).build()
        val task =
            project.tasks
                .register(
                    "generateKarmaScreenshotConfig",
                    GenerateKarmaScreenshotConfig::class.java,
                )
                .get()
        task.goldenDirectory.set(goldenDirectory)
        task.outputDirectory.set(outputDirectory)
        task.outputDir.set(File(projectDir, "out"))
        task.generate()
        return File(projectDir, "out/kornichon-screenshots.js").readText()
    }

    @Test
    fun registersMiddlewareWithConfiguredDirectories() {
        val js = generate()
        assertTrue(js.contains("const goldenRoot = \"/tmp/goldens\";"))
        assertTrue(js.contains("const outputRoot = \"/tmp/output\";"))
        assertTrue(js.contains("'middleware:kornichon-screenshots'"))
        assertTrue(js.contains("config.middleware.push('kornichon-screenshots');"))
    }

    @Test
    fun escapesSpecialCharacters() {
        val js = generate(goldenDirectory = "/tmp/a\"b\\c")
        assertTrue(js.contains("const goldenRoot = \"/tmp/a\\\"b\\\\c\";"))
    }

    @Test
    fun escapesNewlinesAndTabs() {
        val js = generate(goldenDirectory = "/tmp/a\nb\tc")
        assertTrue(js.contains("\\n"))
        assertTrue(js.contains("\\t"))
    }
}
