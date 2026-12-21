plugins {
    `kotlin-dsl`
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

dependencies {
    implementation(libs.kotlin.gradle.plugin)
    implementation(libs.android.gradle.plugin)
    implementation(libs.compose.gradle.plugin)
    implementation(libs.kotlin.compose.compiler.plugin)
    implementation(libs.vanniktech.maven.publish)
    implementation(libs.binary.compatibility.validator)
}

gradlePlugin {
    plugins {
        register("kmpLibrary") {
            id = "kornichon.kmp-library"
            implementationClass = "org.audux.kornichon.buildlogic.KornichonKmpLibraryConventionPlugin"
        }
        register("composeLibrary") {
            id = "kornichon.compose-library"
            implementationClass = "org.audux.kornichon.buildlogic.KornichonComposeLibraryConventionPlugin"
        }
        register("publishing") {
            id = "kornichon.publishing"
            implementationClass = "org.audux.kornichon.buildlogic.KornichonPublishingConventionPlugin"
        }
    }
}
