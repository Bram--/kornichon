package org.audux.kornichon.gradle

import java.io.File
import org.gradle.testfixtures.ProjectBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PushScreenshotsToDeviceTest {
    @get:Rule val tempFolder = TemporaryFolder()

    private fun fakeAdb(projectDir: File, logFile: File): File {
        val script = File(projectDir, "fake-adb.sh")
        script.writeText(
            "#!/bin/sh\n" +
                "printf '%s\\n' \"\$@\" >> '${logFile.absolutePath}'\n" +
                "echo '---' >> '${logFile.absolutePath}'\n",
        )
        script.setExecutable(true)
        return script
    }

    private fun task(projectDir: File): PushScreenshotsToDevice {
        val project = ProjectBuilder.builder().withProjectDir(projectDir).build()
        return project.tasks
            .register("pushScreenshotsToDevice", PushScreenshotsToDevice::class.java)
            .get()
    }

    @Test
    fun devicePathsUseTheApplicationId() {
        assertEquals(
            "/sdcard/Android/media/com.example.test/kornichon-screenshots",
            deviceRoot("com.example.test"),
        )
        assertEquals(
            "/sdcard/Android/media/com.example.test/kornichon-screenshots/golden",
            deviceDirectory("com.example.test", "golden"),
        )
    }

    @Test
    fun doesNothingWhenGoldenDirectoryIsUnset() {
        val projectDir = tempFolder.newFolder()
        val task = task(projectDir)
        task.applicationId.set("com.example.test")
        task.adbExecutable.set("/nonexistent/adb")
        task.push()
    }

    @Test
    fun doesNothingWhenGoldenDirectoryIsEmpty() {
        val projectDir = tempFolder.newFolder()
        val golden = File(projectDir, "goldens").apply { mkdirs() }
        val task = task(projectDir)
        task.goldenDirectory.set(golden)
        task.applicationId.set("com.example.test")
        task.adbExecutable.set("/nonexistent/adb")
        task.push()
    }

    @Test
    fun pushesGoldensWithAdb() {
        assumeFalse(System.getProperty("os.name").startsWith("Windows"))
        val projectDir = tempFolder.newFolder()
        val golden = File(projectDir, "goldens").apply { mkdirs() }
        File(golden, "test.png").writeBytes(byteArrayOf(1, 2, 3))
        val log = File(projectDir, "adb.log")
        val adb = fakeAdb(projectDir, log)
        val task = task(projectDir)
        task.goldenDirectory.set(golden)
        task.applicationId.set("com.example.test")
        task.adbExecutable.set(adb.absolutePath)
        task.push()

        val lines = log.readLines()
        assertTrue(lines.contains("shell"))
        assertTrue(lines.contains("mkdir"))
        assertTrue(lines.contains("-p"))
        assertTrue(lines.contains(deviceDirectory("com.example.test", "golden")))
        assertTrue(lines.contains("chmod"))
        assertTrue(lines.contains("-R"))
        assertTrue(lines.contains("777"))
        assertTrue(lines.contains(deviceRoot("com.example.test")))
        assertTrue(lines.contains("push"))
        assertTrue(lines.contains("${golden.absolutePath}/."))
        assertTrue(lines.contains("${deviceDirectory("com.example.test", "golden")}/"))
    }

    @Test
    fun passesDeviceSerialToAdb() {
        assumeFalse(System.getProperty("os.name").startsWith("Windows"))
        val projectDir = tempFolder.newFolder()
        val golden = File(projectDir, "goldens").apply { mkdirs() }
        File(golden, "test.png").writeBytes(byteArrayOf(1))
        val log = File(projectDir, "adb.log")
        val adb = fakeAdb(projectDir, log)
        val task = task(projectDir)
        task.goldenDirectory.set(golden)
        task.applicationId.set("com.example.test")
        task.adbExecutable.set(adb.absolutePath)
        task.deviceSerial.set("emulator-5554")
        task.push()

        val lines = log.readLines()
        assertTrue(lines.contains("-s"))
        assertTrue(lines.contains("emulator-5554"))
    }
}
