package org.audux.kornichon.buildlogic

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryExtension
import org.audux.kornichon.buildlogic.internal.libs
import org.audux.kornichon.buildlogic.internal.library
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

/**
 * Convention plugin `kornichon.kmp-library`.
 *
 * Applies Kotlin Multiplatform and the Android KMP library plugin
 * (`com.android.kotlin.multiplatform.library`), configures the shared targets
 * (Android, iOS, wasmJs) and the opt-in JVM target, and enables `explicitApi()`.
 *
 * The Android KMP plugin registers its DSL as an extension named `android` on the
 * Kotlin extension, so it is resolved through `kotlin.extensions`.
 */
class KornichonKmpLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("org.jetbrains.kotlin.multiplatform")
            pluginManager.apply("com.android.kotlin.multiplatform.library")

            val kornichon = extensions.create("kornichon", KornichonExtension::class.java)
            val kotlin = extensions.getByType(KotlinMultiplatformExtension::class.java)
            val catalog = libs()

            val defaultNamespace = "org.audux.kornichon.${name.replace('-', '.')}"
            val android = kotlin.extensions.getByType(KotlinMultiplatformAndroidLibraryExtension::class.java)
            android.namespace = defaultNamespace
            // Compose Multiplatform 1.13 requires API 37.1, so pin the minor API level.
            android.compileSdk {
                version = release(37) {
                    minorApiLevel = 1
                }
            }
            android.minSdk = 24
            android.withHostTestBuilder {}.configure {}
            android.withDeviceTestBuilder {
                sourceSetTreeName = "test"
            }.configure {
                instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
            }

            kornichon.onAndroidNamespaceChanged = { android.namespace = it }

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

                // Pin the language and API versions to the oldest Kotlin the IDE toolchain
                // supports. The IDE (Android Studio) bundles an older Kotlin compiler than the
                // one this build uses; without a pin it reads the newer stdlib and reports
                // "Some Kotlin runtime libraries has an unsupported binary format", which
                // `allWarningsAsErrors` then turns into a build failure. The project uses no
                // language features newer than this, so the pin is safe.
                compilerOptions {
                    languageVersion.set(KotlinVersion.KOTLIN_2_3)
                    apiVersion.set(KotlinVersion.KOTLIN_2_3)
                }
            }

            kornichon.onJvmEnabled = {
                kotlin.jvm {
                    compilerOptions {
                        jvmTarget.set(JvmTarget.JVM_17)
                    }
                }
            }

            kotlin.sourceSets.matching { it.name == "androidDeviceTest" }.configureEach {
                dependencies {
                    implementation(catalog.library("androidx-test-runner"))
                    implementation(catalog.library("androidx-test-ext-junit"))
                }
            }
        }
    }
}
