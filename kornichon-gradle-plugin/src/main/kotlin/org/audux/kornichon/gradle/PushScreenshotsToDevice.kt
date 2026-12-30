package org.audux.kornichon.gradle

import javax.inject.Inject
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import org.gradle.work.DisableCachingByDefault

/**
 * Pushes the golden screenshots to a connected Android device.
 *
 * The device transport stores screenshots under
 * `/sdcard/Android/data/<applicationId>/files/kornichon-screenshots/golden`. The task is wired
 * before `connectedAndroidDeviceTest` so device tests can compare against the host goldens.
 */
@DisableCachingByDefault(because = "Runs adb against a connected device")
public abstract class PushScreenshotsToDevice : DefaultTask() {
    /** Directory containing the golden screenshots on the host. */
    @get:InputDirectory
    @get:Optional
    @get:PathSensitive(PathSensitivity.RELATIVE)
    public abstract val goldenDirectory: DirectoryProperty

    /** Application ID of the Android device test APK. */
    @get:Input public abstract val applicationId: Property<String>

    /** Path to the `adb` executable. */
    @get:Input public abstract val adbExecutable: Property<String>

    /** Optional device serial passed to `adb -s`. */
    @get:Input @get:Optional public abstract val deviceSerial: Property<String>

    /** Executes `adb`. */
    @get:Inject public abstract val execOperations: ExecOperations

    /** Pushes the golden screenshots to the device. */
    @TaskAction
    public fun push() {
        val source = goldenDirectory.orNull?.asFile ?: return
        if (!source.isDirectory || source.listFiles().isNullOrEmpty()) return
        val applicationId = applicationId.get()
        val deviceDirectory = deviceDirectory(applicationId, "golden")
        execOperations.exec {
            commandLine(adbCommand("shell", "mkdir", "-p", deviceDirectory))
        }
        // The directory is created by the shell user; make it writable by the test app so the
        // device transport can write updated goldens and diagnostic output.
        execOperations.exec {
            commandLine(adbCommand("shell", "chmod", "-R", "777", deviceRoot(applicationId)))
        }
        execOperations.exec {
            commandLine(adbCommand("push", "${source.absolutePath}/.", "$deviceDirectory/"))
        }
    }

    private fun adbCommand(vararg args: String): List<String> = buildList {
        add(adbExecutable.get())
        deviceSerial.orNull
            ?.takeIf { it.isNotBlank() }
            ?.let {
                add("-s")
                add(it)
            }
        addAll(args)
    }
}

internal fun deviceRoot(applicationId: String): String =
    "/sdcard/Android/media/$applicationId/kornichon-screenshots"

internal fun deviceDirectory(applicationId: String, name: String): String =
    "${deviceRoot(applicationId)}/$name"
