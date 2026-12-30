plugins {
    id("kornichon.compose-library")
    id("kornichon.publishing")
}

kotlin {
    sourceSets.getByName("commonMain").dependencies {
        api(project(":kornichon-core"))
        api(libs.compose.ui.test)
        // `ComposeScenarioRunner.run` returns a `TestResult` so wasmJs callers can await the
        // asynchronous `runComposeUiTest` scenarios.
        api(libs.kotlinx.coroutines.test)
    }
    // The Android device screenshot transport reads the app's external files directory through
    // `InstrumentationRegistry`. `androidx.test:monitor` is already a runtime dependency of
    // `compose.ui.test` on Android, so it is only needed at compile time here.
    sourceSets.getByName("androidMain").dependencies {
        compileOnly(libs.androidx.test.monitor)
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
