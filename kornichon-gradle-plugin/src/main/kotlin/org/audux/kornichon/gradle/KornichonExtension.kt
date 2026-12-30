package org.audux.kornichon.gradle

import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property

/**
 * Configuration for the Kornichon Gradle plugin.
 *
 * The plugin embeds every `*.feature` file under [featuresDir] as a Kotlin string constant in an
 * object named [objectName] in [packageName]. The generated source is added to the `commonTest`
 * source set of a Kotlin Multiplatform project.
 *
 * It also generates a `Screenshots` object that tells the test code where the golden screenshots
 * live and whether the current run should update them.
 */
public interface KornichonExtension {
    /**
     * Directory containing the `*.feature` files. Defaults to `src/commonTest/resources/features`.
     */
    public val featuresDir: DirectoryProperty

    /** Package of the generated Kotlin source. Defaults to `org.audux.kornichon.generated`. */
    public val packageName: Property<String>

    /** Name of the generated Kotlin object. Defaults to `Features`. */
    public val objectName: Property<String>

    /**
     * Directory containing the golden screenshots. Defaults to
     * `src/commonTest/resources/screenshots`.
     */
    public val screenshotsDir: DirectoryProperty

    /**
     * Directory that receives actual and diff images on mismatch. Defaults to `build/screenshots`.
     */
    public val screenshotOutputDir: DirectoryProperty

    /** Feature tag that enables screenshots. Defaults to `screenshot`. */
    public val screenshotTag: Property<String>

    /**
     * Application ID of the Android device test APK. Defaults to `<android namespace>.test` when
     * the Android KMP library plugin is applied.
     */
    public val deviceTestApplicationId: Property<String>

    /** Path to the `adb` executable used by the device screenshot tasks. Defaults to `adb`. */
    public val adbExecutable: Property<String>

    /**
     * Optional device serial passed to `adb -s` by the device screenshot tasks. When unset, `adb`
     * uses its default device.
     */
    public val deviceSerial: Property<String>
}
