package org.audux.kornichon.gradle

import javax.inject.Inject
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import org.gradle.work.DisableCachingByDefault

/**
 * Pulls screenshot output from a connected Android device.
 *
 * Diagnostic output (actual, diff and failure images) is always pulled into [outputDirectory]. When
 * [update] is `true`, the goldens written by the device are also pulled into [goldenDirectory].
 */
@DisableCachingByDefault(because = "Runs adb against a connected device")
public abstract class PullScreenshotsFromDevice : DefaultTask() {
    /** Directory that receives the diagnostic output on the host. */
    @get:OutputDirectory public abstract val outputDirectory: DirectoryProperty

    /** Directory that receives the updated goldens on the host when [update] is `true`. */
    @get:OutputDirectory public abstract val goldenDirectory: DirectoryProperty

    /** Application ID of the Android device test APK. */
    @get:Input public abstract val applicationId: Property<String>

    /** When `true`, pull the goldens written by the device as well. */
    @get:Input public abstract val update: Property<Boolean>

    /** Path to the `adb` executable. */
    @get:Input public abstract val adbExecutable: Property<String>

    /** Optional device serial passed to `adb -s`. */
    @get:Input @get:Optional public abstract val deviceSerial: Property<String>

    /** Executes `adb`. */
    @get:Inject public abstract val execOperations: ExecOperations

    init {
        outputs.upToDateWhen { false }
    }

    /** Pulls the screenshot output from the device. */
    @TaskAction
    public fun pull() {
        val applicationId = applicationId.get()
        pullDirectory(deviceDirectory(applicationId, "output"), outputDirectory.get().asFile)
        if (update.get()) {
            pullDirectory(deviceDirectory(applicationId, "golden"), goldenDirectory.get().asFile)
        }
    }

    private fun pullDirectory(devicePath: String, target: java.io.File) {
        target.mkdirs()
        val result = execOperations.exec {
            isIgnoreExitValue = true
            commandLine(adbCommand("pull", "$devicePath/.", "${target.absolutePath}/"))
        }
        if (result.exitValue != 0) {
            logger.info("No screenshots to pull from $devicePath")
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
