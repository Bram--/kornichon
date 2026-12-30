package org.audux.kornichon.buildlogic

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryExtension
import org.audux.kornichon.buildlogic.internal.library
import org.audux.kornichon.buildlogic.internal.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.register
import org.gradle.kotlin.dsl.withType
import org.gradle.testing.jacoco.tasks.JacocoReport
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion
import org.jetbrains.kotlin.gradle.plugin.KotlinCompilation

/**
 * Convention plugin `kornichon.kmp-library`.
 *
 * Applies Kotlin Multiplatform and the Android KMP library plugin
 * (`com.android.kotlin.multiplatform.library`), configures the shared targets (Android, iOS,
 * wasmJs) and the opt-in JVM target, and enables `explicitApi()`.
 *
 * The Android KMP plugin registers its DSL as an extension named `android` on the Kotlin extension,
 * so it is resolved through `kotlin.extensions`.
 */
class KornichonKmpLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("org.jetbrains.kotlin.multiplatform")
            pluginManager.apply("com.android.kotlin.multiplatform.library")
            pluginManager.apply("kornichon.ktfmt")
            pluginManager.apply("jacoco")

            val kornichonLibrary =
                extensions.create("kornichonLibrary", KornichonLibraryExtension::class.java)
            val kotlin = extensions.getByType(KotlinMultiplatformExtension::class.java)
            val catalog = libs()

            val defaultNamespace =
                "org.audux.kornichon." + path.removePrefix(":").replace(':', '.').replace('-', '.')
            val android =
                kotlin.extensions.getByType(KotlinMultiplatformAndroidLibraryExtension::class.java)
            android.namespace = defaultNamespace
            // Compose Multiplatform requires a recent compileSdk; pin the minor API level.
            android.compileSdk {
                version =
                    release(37) {
                        minorApiLevel = 1
                    }
            }
            android.minSdk = 24
            // Include Android resources in host tests so Robolectric can resolve the
            // `ComponentActivity` declared by `androidx.compose.ui:ui-test-manifest`. Pin the
            // host-test target SDK to 35: Robolectric 4.18 needs Java 21 for SDK 37, while the
            // build runs on JDK 17.
            android
                .withHostTestBuilder {}
                .configure {
                    isIncludeAndroidResources = true
                    targetSdk { version = release(35) }
                }
            android
                .withDeviceTestBuilder {
                    sourceSetTreeName = "test"
                }
                .configure {
                    instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
                }

            kornichonLibrary.onAndroidNamespaceChanged = { android.namespace = it }

            kotlin.apply {
                explicitApi()
                jvmToolchain(17)

                iosArm64()
                iosSimulatorArm64()

                @OptIn(ExperimentalWasmDsl::class)
                wasmJs {
                    browser {
                        testTask {
                            useKarma {
                                useChromeHeadless()
                            }
                        }
                    }
                }

                sourceSets.getByName("commonTest").dependencies {
                    implementation(catalog.library("kotlin-test"))
                }

                targets.configureEach {
                    compilations.configureEach {
                        if (name == "main") {
                            compileTaskProvider.configure {
                                compilerOptions.allWarningsAsErrors.set(true)
                            }
                        }
                    }
                }

                // Keep the language and API versions at the Kotlin version the IDE's bundled
                // Kotlin plugin supports. The IDE reads the project's stdlib and reports
                // "Some Kotlin runtime libraries has an unsupported binary format" when the
                // stdlib metadata version is newer than the IDE's Kotlin plugin. The Kotlin
                // version itself is pinned in `gradle/libs.versions.toml`; this pin keeps the
                // project's own code within the same language/API level.
                compilerOptions {
                    languageVersion.set(KotlinVersion.KOTLIN_2_3)
                    apiVersion.set(KotlinVersion.KOTLIN_2_3)
                    // The test bases use expect/actual classes; the feature is still in Beta.
                    freeCompilerArgs.add("-Xexpect-actual-classes")
                }
            }

            // Show the Cucumber-style ConsoleReporter output (and test failures) in the console.
            tasks.withType<Test>().configureEach {
                testLogging {
                    events("passed", "failed", "skipped")
                    showStandardStreams = true
                    exceptionFormat = TestExceptionFormat.FULL
                }
            }

            fun registerJacocoReport(
                taskName: String,
                testTaskName: String,
                compilation: KotlinCompilation<*>,
                reportName: String,
            ) {
                val reportTask =
                    tasks.register<JacocoReport>(taskName) {
                        group = "verification"
                        description = "Generates a JaCoCo XML report for the $testTaskName tests."
                        dependsOn(testTaskName)
                        classDirectories.setFrom(compilation.output.classesDirs)
                        sourceDirectories.setFrom(
                            compilation.allKotlinSourceSets.flatMap { it.kotlin.srcDirs },
                        )
                        executionData.setFrom(
                            layout.buildDirectory.file("jacoco/$testTaskName.exec"),
                        )
                        reports {
                            xml.required.set(true)
                            html.required.set(true)
                            xml.outputLocation.set(
                                layout.buildDirectory.file("reports/jacoco/$reportName.xml"),
                            )
                            html.outputLocation.set(
                                layout.buildDirectory.dir("reports/jacoco/$reportName"),
                            )
                        }
                    }
                // Make `./gradlew sonar` generate the coverage report it reads.
                rootProject.tasks
                    .matching { it.name == "sonar" }
                    .configureEach {
                        dependsOn(reportTask)
                    }
            }

            kornichonLibrary.onJvmEnabled = {
                kotlin.jvm {
                    compilerOptions {
                        jvmTarget.set(JvmTarget.JVM_17)
                    }
                }
                registerJacocoReport(
                    taskName = "jacocoJvmTestReport",
                    testTaskName = "jvmTest",
                    compilation = kotlin.targets.getByName("jvm").compilations.getByName("main"),
                    reportName = "jacocoJvmTestReport",
                )
            }

            // Modules without a JVM target (for example the Compose adapter) still run their
            // common tests on the Android host. Generate a JaCoCo report for that target so
            // SonarQube can measure coverage for those modules too.
            afterEvaluate {
                if (!kornichonLibrary.jvm) {
                    val androidTarget = kotlin.targets.findByName("android")
                    if (androidTarget != null) {
                        registerJacocoReport(
                            taskName = "jacocoAndroidHostTestReport",
                            testTaskName = "testAndroidHostTest",
                            compilation = androidTarget.compilations.getByName("main"),
                            reportName = "jacocoAndroidHostTestReport",
                        )
                    }
                }
            }

            kotlin.sourceSets
                .matching { it.name == "androidDeviceTest" }
                .configureEach {
                    dependencies {
                        implementation(catalog.library("androidx-test-runner"))
                        implementation(catalog.library("androidx-test-ext-junit"))
                    }
                }
        }
    }
}
