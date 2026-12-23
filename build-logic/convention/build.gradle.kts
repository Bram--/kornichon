plugins {
    `kotlin-dsl`
    alias(libs.plugins.ktfmt)
}

group = "org.audux.kornichon.buildlogic"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

ktfmt {
    kotlinLangStyle()
    removeUnusedImports.set(true)
}

tasks
    .matching { it.name == "check" }
    .configureEach {
        dependsOn("ktfmtCheck")
    }

dependencies {
    implementation(libs.kotlin.gradle.plugin)
    implementation(libs.android.gradle.plugin)
    implementation(libs.compose.gradle.plugin)
    implementation(libs.kotlin.compose.compiler.plugin)
    implementation(libs.vanniktech.maven.publish)
    implementation(libs.binary.compatibility.validator)
    implementation(libs.intellij.platform.gradle.plugin)
    implementation(libs.ktfmt.gradle.plugin)
    implementation(libs.sonarqube.gradle.plugin)
}

gradlePlugin {
    plugins {
        register("kmpLibrary") {
            id = "kornichon.kmp-library"
            implementationClass =
                "org.audux.kornichon.buildlogic.KornichonKmpLibraryConventionPlugin"
        }
        register("composeLibrary") {
            id = "kornichon.compose-library"
            implementationClass =
                "org.audux.kornichon.buildlogic.KornichonComposeLibraryConventionPlugin"
        }
        register("publishing") {
            id = "kornichon.publishing"
            implementationClass =
                "org.audux.kornichon.buildlogic.KornichonPublishingConventionPlugin"
        }
        register("intellijPlugin") {
            id = "kornichon.intellij-plugin"
            implementationClass =
                "org.audux.kornichon.buildlogic.KornichonIntellijPluginConventionPlugin"
        }
        register("ktfmt") {
            id = "kornichon.ktfmt"
            implementationClass = "org.audux.kornichon.buildlogic.KornichonKtfmtConventionPlugin"
        }
        register("sonar") {
            id = "kornichon.sonar"
            implementationClass = "org.audux.kornichon.buildlogic.KornichonSonarConventionPlugin"
        }
    }
}
