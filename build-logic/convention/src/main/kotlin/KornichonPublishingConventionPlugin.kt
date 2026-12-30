package org.audux.kornichon.buildlogic

import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.MavenPublishBaseExtension
import com.vanniktech.maven.publish.SourcesJar
import java.util.Properties
import kotlinx.validation.ApiValidationExtension
import kotlinx.validation.ExperimentalBCVApi
import org.gradle.api.Plugin
import org.gradle.api.Project

/**
 * Convention plugin `kornichon.publishing`.
 *
 * Applies the vanniktech Maven publish plugin (Central Portal, manual release) and the
 * binary-compatibility-validator (JVM + klib ABI dumps). Signing is configured but only required
 * for non-snapshot releases, so `publishToMavenLocal` works without GPG keys.
 *
 * Gradle only reads the root `gradle.properties` and the user-home one, not the per-module files.
 * This plugin therefore reads the module's own `gradle.properties` explicitly so each module can
 * declare its POM metadata next to its build script.
 */
class KornichonPublishingConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            val moduleProperties =
                Properties().apply {
                    val file = layout.projectDirectory.file("gradle.properties").asFile
                    if (file.isFile) {
                        file.inputStream().use { load(it) }
                    }
                }

            fun requiredProperty(name: String): String =
                providers.gradleProperty(name).orNull
                    ?: moduleProperties.getProperty(name)
                    ?: error(
                        "Project '$path' applies 'kornichon.publishing' but does not define " +
                            "the Gradle property '$name' in its gradle.properties.",
                    )

            val groupId = requiredProperty("GROUP")
            val versionName = requiredProperty("VERSION_NAME")
            // The vanniktech plugin derives the artifact id from the Gradle project name,
            // which matches POM_ARTIFACT_ID for every published module. Validate it anyway
            // so a mismatch is caught early.
            val artifactId = requiredProperty("POM_ARTIFACT_ID")
            check(artifactId == name) {
                "Project '$path' declares POM_ARTIFACT_ID='$artifactId' but its Gradle project " +
                    "name is '$name'. They must match for publishing to work."
            }
            val pomName = requiredProperty("POM_NAME")
            val pomDescription = requiredProperty("POM_DESCRIPTION")

            group = groupId
            version = versionName

            pluginManager.apply("com.vanniktech.maven.publish")
            pluginManager.apply("org.jetbrains.kotlinx.binary-compatibility-validator")

            // Local publishing does not need signatures. Skip signing when the requested task is
            // `publishToMavenLocal`, so local builds work without GPG keys or a signing key.
            val isLocalPublish =
                gradle.startParameter.taskNames.any {
                    it.substringAfterLast(':') == "publishToMavenLocal"
                }

            extensions.configure(MavenPublishBaseExtension::class.java) {
                publishToMavenCentral(automaticRelease = false)
                if (!isLocalPublish) {
                    signAllPublications()
                }
                pom {
                    name.set(pomName)
                    description.set(pomDescription)
                    url.set("https://github.com/audux/kornichon")
                    inceptionYear.set("2026")
                    licenses {
                        license {
                            name.set("The Apache License, Version 2.0")
                            url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                            distribution.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                        }
                    }
                    developers {
                        developer {
                            id.set("audux")
                            name.set("Audux Ltd. Bram Wijnands")
                            email.set("bram@audux.org")
                            url.set("https://github.com/audux")
                        }
                    }
                    scm {
                        url.set("https://github.com/audux/kornichon")
                        connection.set("scm:git:git://github.com/audux/kornichon.git")
                        developerConnection.set("scm:git:ssh://git@github.com/audux/kornichon.git")
                    }
                }
                configureBasedOnAppliedPlugins(
                    javadocJar = JavadocJar.Empty(),
                    sourcesJar = SourcesJar.Sources(),
                )
            }

            extensions.configure(ApiValidationExtension::class.java) {
                @OptIn(ExperimentalBCVApi::class)
                klib {
                    enabled = true
                }
            }
        }
    }
}
