plugins {
    id("kornichon.compose-library")
}

kornichon {
    androidNamespace = "org.audux.kornichon.samples.login"
}

val useMavenLocal = providers.gradleProperty("kornichon.sample.useMavenLocal")
    .map(String::toBoolean)
    .orElse(false)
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

kotlin {
    sourceSets.getByName("commonMain").dependencies {
        implementation(libs.compose.runtime)
        implementation(libs.compose.foundation)
        implementation(libs.compose.material3)
        implementation(libs.compose.ui)
        implementation(project(":kornichon-compose"))
    }
    sourceSets.getByName("commonTest").dependencies {
        implementation(libs.compose.ui.test)
    }
    sourceSets.getByName("androidHostTest").dependencies {
        implementation(libs.robolectric)
        implementation(libs.androidx.compose.ui.test.manifest)
    }
}

// The sample's Compose UI test runs on iOS, wasmJs and Android devices. It cannot run on the
// Android host without a fully configured Robolectric environment, so exclude it there.
tasks.matching { it.name == "testAndroidHostTest" }.configureEach {
    this as org.gradle.api.tasks.testing.Test
    filter {
        excludeTestsMatching("org.audux.kornichon.samples.login.LoginFeatureTest")
    }
}
