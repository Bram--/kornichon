import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    `kotlin-dsl`
    `maven-publish`
    alias(libs.plugins.gradle.plugin.publish)
    alias(libs.plugins.ktfmt)
}

val rootGradleProperties =
    Properties().apply {
        val file = rootProject.layout.projectDirectory.file("../gradle.properties").asFile
        if (file.isFile) {
            file.inputStream().use { load(it) }
        }
    }

group = rootGradleProperties.getProperty("GROUP", "org.audux.kornichon")

version = rootGradleProperties.getProperty("VERSION_NAME", "unspecified")

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    explicitApi()
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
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
    compileOnly(libs.kotlin.gradle.plugin)
    testImplementation(libs.junit)
    testImplementation(libs.kotlin.gradle.plugin)
}

gradlePlugin {
    website = "https://github.com/audux/kornichon"
    vcsUrl = "https://github.com/audux/kornichon"
    plugins {
        create("kornichon") {
            id = "org.audux.kornichon"
            implementationClass = "org.audux.kornichon.gradle.KornichonPlugin"
            displayName = "Kornichon Gradle plugin"
            description =
                "Embeds Gherkin .feature files as Kotlin constants for Kotlin Multiplatform tests."
            tags = listOf("gherkin", "cucumber", "bdd", "kotlin-multiplatform", "testing")
        }
    }
}
