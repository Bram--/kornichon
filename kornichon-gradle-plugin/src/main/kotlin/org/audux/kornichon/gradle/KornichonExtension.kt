package org.audux.kornichon.gradle

import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property

/**
 * Configuration for the Kornichon Gradle plugin.
 *
 * The plugin embeds every `*.feature` file under [featuresDir] as a Kotlin string constant in an
 * object named [objectName] in [packageName]. The generated source is added to the `commonTest`
 * source set of a Kotlin Multiplatform project.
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
}
