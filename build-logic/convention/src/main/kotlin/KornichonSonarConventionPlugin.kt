package org.audux.kornichon.buildlogic

import java.util.Properties
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.sonarqube.gradle.SonarExtension

/**
 * Convention plugin `kornichon.sonar`.
 *
 * Applies the SonarQube Gradle plugin to the root project and loads the analysis configuration from
 * `sonar-project.properties`. The properties file is the single source of truth so the same
 * configuration works with the Gradle `sonar` task and the standalone SonarScanner.
 */
class KornichonSonarConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("org.sonarqube")

            val propertiesFile = layout.projectDirectory.file("sonar-project.properties")
            val contents = providers.fileContents(propertiesFile).asText.orNull
            if (contents != null) {
                val sonarProperties =
                    Properties().apply {
                        contents.reader().use { load(it) }
                    }
                extensions.configure(SonarExtension::class.java) {
                    properties {
                        sonarProperties.forEach { (key, value) ->
                            property(key.toString(), value)
                        }
                    }
                }
            }
        }
    }
}
