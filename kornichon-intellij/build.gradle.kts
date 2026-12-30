import org.jetbrains.intellij.platform.gradle.IntelliJPlatformType
import org.jetbrains.intellij.platform.gradle.TestFrameworkType

plugins {
    id("kornichon.intellij-plugin")
}

dependencies {
    // The plugin reuses the dependency-free expression engine and Gherkin parser so the IDE
    // and the runtime agree on step matching. `kornichon-expressions` is JVM-capable.
    implementation(project(":kornichon-expressions"))

    // The IntelliJ Platform itself, plus the test framework used by the plugin tests.
    intellijPlatform {
        create("IC", "2024.2")
        testFramework(TestFrameworkType.Platform)
    }

    // The IntelliJ Platform test framework runs on JUnit 4 and needs `opentest4j` on the test
    // classpath. Without it the fixture-based tests fail to initialise with
    // `NoClassDefFoundError: org/opentest4j/AssertionFailedError`.
    testImplementation(libs.junit)
    testImplementation(libs.opentest4j)
}

// Keep the plugin version in `plugin.xml` in sync with the `pluginVersion` property.
//
// The IntelliJ Platform Gradle Plugin resolves `pluginVersion` from the root project's
// `gradle.properties`, not this module's, so the module-level value is read explicitly here.
// A `-PpluginVersion=…` command-line override still wins.
val pluginVersion: String =
    providers.gradleProperty("pluginVersion").orNull
        ?: layout.projectDirectory
            .file("gradle.properties")
            .asFile
            .readLines()
            .firstOrNull { it.trim().startsWith("pluginVersion") }
            ?.substringAfter("=")
            ?.trim()
        ?: "0.2.1"

intellijPlatform {
    pluginConfiguration {
        version = pluginVersion
    }

    // The IDE the Plugin Verifier checks the built plugin against.
    pluginVerification {
        ides {
            ide(IntelliJPlatformType.IntellijIdeaCommunity, "2024.2")
        }
    }
}

// The IntelliJ Platform Gradle Plugin is not yet configuration-cache compatible: the Kotlin
// compile task's classpath snapshot cannot be serialized. Disable the configuration cache for
// this module only; the rest of the build keeps it enabled.
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    notCompatibleWithConfigurationCache(
        "IntelliJ Platform Gradle Plugin classpath is not serializable",
    )
}
