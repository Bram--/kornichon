plugins {
    id("kornichon.compose-library")
    id("kornichon.publishing")
}

kotlin {
    sourceSets.getByName("commonMain").dependencies {
        api(project(":kornichon-core"))
        api(libs.compose.ui.test)
    }
    sourceSets.getByName("commonTest").dependencies {
        implementation(libs.compose.runtime)
        implementation(libs.compose.foundation)
        implementation(libs.compose.material3)
        implementation(libs.compose.ui)
    }
    // Compose UI tests need a real Android runtime. On the host they run under Robolectric;
    // on a device they run as instrumented tests. The `ui-test-manifest` dependency declares
    // the activity the tests use to display the UI.
    sourceSets.getByName("androidHostTest").dependencies {
        implementation(libs.robolectric)
        implementation(libs.androidx.compose.ui.test.manifest)
    }
}

// Compose UI tests cannot run on the Android host without a fully configured Robolectric
// environment. They run on iOS and wasmJs in `commonTest`, and on Android as device tests
// (`connectedAndroidDeviceTest`). Exclude them from the Android host test task.
tasks
    .matching { it.name == "testAndroidHostTest" }
    .configureEach {
        this as org.gradle.api.tasks.testing.Test
        filter {
            excludeTestsMatching("org.audux.kornichon.compose.ComposeScenarioRunnerTest")
        }
    }
