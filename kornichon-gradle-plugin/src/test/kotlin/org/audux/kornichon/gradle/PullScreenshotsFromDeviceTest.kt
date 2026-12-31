package org.audux.kornichon.gradle

import java.io.File
import org.gradle.testfixtures.ProjectBuilder
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PullScreenshotsFromDeviceTest {
    @get:Rule val tempFolder = TemporaryFolder()

    private fun fakeAdb(projectDir: File, logFile: File, exitCode: Int = 0): File {
        val script = File(projectDir, "fake-adb.sh")
        script.writeText(
            "#!/bin/sh\n" +
                "printf '%s\\n' \"\$@\" >> '${logFile.absolutePath}'\n" +
                "echo '---' >> '${logFile.absolutePath}'\n" +
                "exit $exitCode\n",
        )
        script.setExecutable(true)
        return script
    }

    private fun task(projectDir: File): PullScreenshotsFromDevice {
        val project = ProjectBuilder.builder().withProjectDir(projectDir).build()
        return project.tasks
            .register("pullScreenshotsFromDevice", PullScreenshotsFromDevice::class.java)
            .get()
    }

    @Test
    fun pullsOutputOnlyWhenUpdateIsFalse() {
        assumeFalse(System.getProperty("os.name").startsWith("Windows"))
        val projectDir = tempFolder.newFolder()
        val output = File(projectDir, "out")
        val golden = File(projectDir, "goldens")
        val log = File(projectDir, "adb.log")
        val adb = fakeAdb(projectDir, log)
        val task = task(projectDir)
        task.outputDirectory.set(output)
        task.goldenDirectory.set(golden)
        task.applicationId.set("com.example.test")
        task.update.set(false)
        task.adbExecutable.set(adb.absolutePath)
        task.pull()

        val lines = log.readLines()
        assertTrue(lines.contains("pull"))
        assertTrue(lines.contains("${deviceDirectory("com.example.test", "output")}/."))
        assertTrue(lines.contains("${output.absolutePath}/"))
        assertFalse(lines.contains("${deviceDirectory("com.example.test", "golden")}/."))
        assertTrue(output.isDirectory)
    }

    @Test
    fun pullsGoldensWhenUpdateIsTrue() {
        assumeFalse(System.getProperty("os.name").startsWith("Windows"))
        val projectDir = tempFolder.newFolder()
        val output = File(projectDir, "out")
        val golden = File(projectDir, "goldens")
        val log = File(projectDir, "adb.log")
        val adb = fakeAdb(projectDir, log)
        val task = task(projectDir)
        task.outputDirectory.set(output)
        task.goldenDirectory.set(golden)
        task.applicationId.set("com.example.test")
        task.update.set(true)
        task.adbExecutable.set(adb.absolutePath)
        task.pull()

        val lines = log.readLines()
        assertTrue(lines.contains("${deviceDirectory("com.example.test", "golden")}/."))
        assertTrue(lines.contains("${golden.absolutePath}/"))
        assertTrue(golden.isDirectory)
    }

    @Test
    fun passesDeviceSerialToAdb() {
        assumeFalse(System.getProperty("os.name").startsWith("Windows"))
        val projectDir = tempFolder.newFolder()
        val log = File(projectDir, "adb.log")
        val adb = fakeAdb(projectDir, log)
        val task = task(projectDir)
        task.outputDirectory.set(File(projectDir, "out"))
        task.goldenDirectory.set(File(projectDir, "goldens"))
        task.applicationId.set("com.example.test")
        task.update.set(false)
        task.adbExecutable.set(adb.absolutePath)
        task.deviceSerial.set("emulator-5554")
        task.pull()

        val lines = log.readLines()
        assertTrue(lines.contains("-s"))
        assertTrue(lines.contains("emulator-5554"))
    }

    @Test
    fun ignoresNonZeroAdbExitCode() {
        assumeFalse(System.getProperty("os.name").startsWith("Windows"))
        val projectDir = tempFolder.newFolder()
        val log = File(projectDir, "adb.log")
        val adb = fakeAdb(projectDir, log, exitCode = 1)
        val task = task(projectDir)
        task.outputDirectory.set(File(projectDir, "out"))
        task.goldenDirectory.set(File(projectDir, "goldens"))
        task.applicationId.set("com.example.test")
        task.update.set(false)
        task.adbExecutable.set(adb.absolutePath)
        task.pull()
    }
}
