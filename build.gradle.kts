plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.vanniktech.maven.publish) apply false
    alias(libs.plugins.binary.compatibility.validator) apply false
    id("kornichon.sonar")
}

// The Gradle plugin is an included build, so the root `publishToMavenLocal` task would otherwise
// skip it. Publish it alongside the library modules.
tasks.register("publishToMavenLocal") {
    group = "publishing"
    description = "Publishes all modules and the Kornichon Gradle plugin to Maven Local."
    dependsOn(gradle.includedBuild("kornichon-gradle-plugin").task(":publishToMavenLocal"))
}
