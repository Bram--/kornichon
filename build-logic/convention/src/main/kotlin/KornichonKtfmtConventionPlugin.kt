package org.audux.kornichon.buildlogic

import com.ncorti.ktfmt.gradle.KtfmtExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/**
 * Convention plugin `kornichon.ktfmt`.
 *
 * Applies ktfmt-gradle and configures the KotlinLang style (4-space indentation, trailing commas)
 * to match `kotlin.code.style=official` and the project's `.editorconfig`. `ktfmtCheck` is wired
 * into `check` so `./gradlew build` verifies formatting.
 */
class KornichonKtfmtConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.ncorti.ktfmt.gradle")
            extensions.configure(KtfmtExtension::class.java) {
                kotlinLangStyle()
                removeUnusedImports.set(true)
            }
            tasks
                .matching { it.name == "check" }
                .configureEach {
                    dependsOn("ktfmtCheck")
                }
        }
    }
}
