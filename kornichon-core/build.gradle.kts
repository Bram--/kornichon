plugins {
    id("kornichon.kmp-library")
    id("kornichon.publishing")
}

kornichonLibrary {
    jvm = true
}

kotlin {
    sourceSets.getByName("commonMain").dependencies {
        api(project(":kornichon-expressions"))
    }
}
