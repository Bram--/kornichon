plugins {
    id("kornichon.compose-library")
}

kornichon {
    androidNamespace = "org.audux.kornichon.samples.login"
}

val useMavenLocal =
    providers.gradleProperty("kornichon.sample.useMavenLocal").map(String::toBoolean).orElse(false)
val versionName = providers.gradleProperty("VERSION_NAME").get()

if (useMavenLocal.get()) {
    configurations.configureEach {
        resolutionStrategy.dependencySubstitution {
            substitute(project(":kornichon-compose"))
                .using(module("org.audux.kornichon:kornichon-compose:$versionName"))
            substitute(project(":kornichon-core"))
                .using(module("org.audux.kornichon:kornichon-core:$versionName"))
            substitute(project(":kornichon-expressions"))
                .using(module("org.audux.kornichon:kornichon-expressions:$versionName"))
        }
    }
}

// The sample keeps its feature in a real `*.feature` file under
// `src/commonTest/resources/features` so it can be opened in an IDE with the Kornichon plugin.
// Kotlin Multiplatform test resources are not readable on every target (Native, Wasm), so this
// task embeds each feature file as a Kotlin constant in a generated source file. The `.feature`
// file stays the single source of truth.
val featureDir = layout.projectDirectory.dir("src/commonTest/resources/features")
val generatedFeatureDir = layout.buildDirectory.dir("generated/featureSources/commonTest")

val generateFeatureSources by tasks.registering {
    val inputDir = featureDir
    val outputDir = generatedFeatureDir
    inputs.dir(inputDir)
    outputs.dir(outputDir)
    doLast {
        val outDir = outputDir.get().asFile
        outDir.mkdirs()
        val features = inputDir.asFile.listFiles { file -> file.extension == "feature" }.orEmpty()
        val source = buildString {
            appendLine("package org.audux.kornichon.samples.login")
            appendLine()
            appendLine("// Generated from src/commonTest/resources/features. Do not edit.")
            appendLine("internal object GeneratedFeatures {")
            for (file in features) {
                val constant =
                    file.nameWithoutExtension.split('-', '_').joinToString("") { part ->
                        part.replaceFirstChar { it.uppercase() }
                    }
                appendLine("    val $constant: String = \"\"\"")
                append(file.readText().trimEnd('\n'))
                appendLine()
                appendLine("    \"\"\"")
            }
            appendLine("}")
        }
        outDir.resolve("GeneratedFeatures.kt").writeText(source)
    }
}

kotlin {
    sourceSets.getByName("commonTest") {
        kotlin.srcDir(generatedFeatureDir)
        dependencies {
            implementation(libs.compose.ui.test)
        }
    }
    sourceSets.getByName("commonMain").dependencies {
        implementation(libs.compose.runtime)
        implementation(libs.compose.foundation)
        implementation(libs.compose.material3)
        implementation(libs.compose.ui)
        implementation(project(":kornichon-compose"))
    }
    sourceSets.getByName("androidHostTest").dependencies {
        implementation(libs.robolectric)
        implementation(libs.androidx.compose.ui.test.manifest)
    }
}

// Make every Kotlin compile task depend on the generated feature sources.
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask<*>>().configureEach {
    dependsOn(generateFeatureSources)
}

// The sample's Compose UI test runs on iOS, wasmJs and Android devices. It cannot run on the
// Android host without a fully configured Robolectric environment, so exclude it there.
tasks
    .matching { it.name == "testAndroidHostTest" }
    .configureEach {
        this as org.gradle.api.tasks.testing.Test
        filter {
            excludeTestsMatching("org.audux.kornichon.samples.login.LoginFeatureTest")
        }
    }
