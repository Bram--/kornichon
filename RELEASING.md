# Releasing Kornichon

Kornichon ships three independent artifacts from this repository. They have separate
destinations, credentials and publish tasks, so a release is three publishes, not one.

| Part | Modules | Destination | Version source | Publish task |
|---|---|---|---|---|
| KMP libraries | `kornichon-expressions`, `kornichon-core`, `kornichon-compose` | [Maven Central](https://central.sonatype.com/artifact/org.audux.kornichon/kornichon-core) (Central Portal) | `VERSION_NAME` in root `gradle.properties` | `./gradlew publishToMavenCentral` (or tag `vX.Y.Z` → `publish.yml`) |
| Gradle plugin | `kornichon-gradle-plugin` | [Gradle Plugin Portal](https://plugins.gradle.org/plugin/org.audux.kornichon) | `VERSION_NAME` in root `gradle.properties` | `./gradlew -p kornichon-gradle-plugin publishPlugins` |
| IntelliJ plugin | `kornichon-intellij` | [JetBrains Marketplace](https://plugins.jetbrains.com/plugin/org.audux.kornichon.ide) | `pluginVersion` in `kornichon-intellij/gradle.properties` | `./gradlew :kornichon-intellij:publishPlugin` |

`samples/login` is never published. `kornichon-intellij` is a developer tool and is **not**
published to Maven Central.

## Before you release (all three parts)

1. **Update `CHANGELOG.md`.** Move the `## [Unreleased]` entries under a new
   `## [X.Y.Z] - YYYY-MM-DD` heading, add the comparison link at the bottom, and leave a fresh
   `## [Unreleased]` section.
2. **Bump the versions.** They are not all in one place:
   - `gradle.properties` (root): `VERSION_NAME=X.Y.Z` — used by the KMP libraries and the Gradle
     plugin.
   - `kornichon-intellij/gradle.properties`: `pluginVersion = X.Y.Z`.
   - `kornichon-intellij/build.gradle.kts`: the fallback `?: "X.Y.Z"` in the `pluginVersion`
     lookup.
   - `README.md`: the installation snippets and the "current release" sentence.
3. **Verify on macOS.** iOS targets are silently skipped on Linux, so a Linux build says nothing
   about the iOS variants.

   ```sh
   ./gradlew build allTests
   ./gradlew -p kornichon-gradle-plugin build
   ./gradlew apiCheck
   ./gradlew ktfmtCheck
   ./gradlew :kornichon-intellij:build :kornichon-intellij:verifyPlugin
   ```

4. **Commit and tag.**

   ```sh
   git commit -am "chore: release X.Y.Z"
   git tag vX.Y.Z
   git push origin main --tags
   ```

   Pushing the `vX.Y.Z` tag triggers `.github/workflows/publish.yml`, which runs on
   `macos-latest` and publishes the KMP libraries to the Central Portal.

## 1. KMP libraries → Maven Central

The three library modules apply the `kornichon.publishing` convention plugin, which applies the
vanniktech Maven publish plugin and the binary-compatibility-validator. Publishing is configured
with `publishToMavenCentral(automaticRelease = false)`: the upload creates a deployment in the
Central Portal, but **does not release it**. You release it manually in the Portal UI.

### One-time setup

- A Central Portal account at <https://central.sonatype.com> with the `org.audux.kornichon`
  namespace verified.
- A GPG key for signing, exported as an ASCII-armored secret key.
- Credentials in `~/.gradle/gradle.properties` (never commit them):

  ```properties
  mavenCentralUsername=...
  mavenCentralPassword=...
  signingInMemoryKey=-----BEGIN PGP PRIVATE KEY BLOCK-----...
  signingInMemoryKeyId=...
  signingInMemoryKeyPassword=...
  ```

  The CI workflow passes the same values as environment variables
  (`ORG_GRADLE_PROJECT_mavenCentralUsername`, `ORG_GRADLE_PROJECT_mavenCentralPassword`,
  `ORG_GRADLE_PROJECT_signingInMemoryKey`, `ORG_GRADLE_PROJECT_signingInMemoryKeyId`,
  `ORG_GRADLE_PROJECT_signingInMemoryKeyPassword`).
- GitHub Actions secrets: `MAVEN_CENTRAL_USERNAME`, `MAVEN_CENTRAL_PASSWORD`,
  `SIGNING_IN_MEMORY_KEY`, `SIGNING_IN_MEMORY_KEY_ID`, `SIGNING_IN_MEMORY_KEY_PASSWORD`.

Signing is skipped when the requested task is `publishToMavenLocal`, so local builds work without
GPG keys. A successful local publish therefore does **not** prove that signing works.

### Local dry run

```sh
./gradlew publishToMavenLocal
./gradlew -Pkornichon.sample.useMavenLocal=true :samples:login:allTests
```

The root `publishToMavenLocal` task also publishes the Gradle plugin (it depends on the included
build's `:publishToMavenLocal`). The sample then resolves the published artifacts from
`~/.m2/repository` instead of the sibling projects.

### Publishing

**Option A — CI (recommended).** Push the `vX.Y.Z` tag. `.github/workflows/publish.yml` runs
`./gradlew publishToMavenCentral` on `macos-latest` with the secrets above, then verifies that
every expected variant was produced. After the workflow succeeds, open
<https://central.sonatype.com> → **Publish** → **Deployments**, select the `org.audux.kornichon`
deployment and click **Publish**.

**Option B — from a local macOS machine.**

```sh
./gradlew publishToMavenCentral
```

Then release the deployment in the Central Portal UI. `./gradlew publishAndReleaseToMavenCentral`
uploads and releases in one step; only use it when you are certain the artifacts are correct.
AI agents must not run either task (see `AGENTS.md`); humans run them.

### Expected variants

The workflow checks that each module published the following `.module` files:

- `kornichon-expressions`, `kornichon-core`, `kornichon-compose`: root, `-android`, `-iosarm64`,
  `-iossimulatorarm64`, `-wasm-js`.
- `kornichon-expressions`, `kornichon-core`: `-jvm`.
- `kornichon-compose` has no JVM variant.
- `iosX64` is intentionally not published.

`publishToMavenCentral` stages the artifacts locally under
`build/publishing/mavenCentral/org/audux/kornichon/` before uploading them. Inspect the `.module`
files there if you want to check the variants before releasing the deployment.

### Notes

- **Publish from macOS.** On Linux the iOS targets are skipped and the `.module` files would be
  missing the iOS variants.
- If you changed dependencies, regenerate `gradle/verification-metadata.xml` first (see
  `AGENTS.md`).
- If the Wasm Yarn lock is out of date, run `./gradlew kotlinWasmUpgradeYarnLock`.

## 2. Gradle plugin → Gradle Plugin Portal

`kornichon-gradle-plugin/` is an included build, not a root subproject. Its version is read from
the root `gradle.properties` (`VERSION_NAME`), so bumping `VERSION_NAME` covers it.

### Configuration

The module applies `kotlin-dsl`, `maven-publish` and the Gradle Plugin Publish plugin
(`com.gradle.plugin-publish`, version `gradlePluginPublish` in `gradle/libs.versions.toml`).
`kotlin-dsl` applies `java-gradle-plugin`, which generates the plugin marker, and the
`gradlePlugin` block carries the Portal metadata (`website`, `vcsUrl`, `displayName`,
`description`, `tags`). The `publishPlugins` task is registered by the plugin-publish plugin.

Credentials in `~/.gradle/gradle.properties` (never commit them):

```properties
gradle.publish.key=...
gradle.publish.secret=...
```

The plugin also reads the `GRADLE_PUBLISH_KEY` and `GRADLE_PUBLISH_SECRET` environment variables.

### Build and test

```sh
./gradlew -p kornichon-gradle-plugin build
```

### Local check

```sh
./gradlew -p kornichon-gradle-plugin publishToMavenLocal
```

The root `./gradlew publishToMavenLocal` also publishes the Gradle plugin.

### Publish

```sh
./gradlew -p kornichon-gradle-plugin publishPlugins
```

The plugin is published as `org.audux.kornichon` version `VERSION_NAME`. Consumers then use:

```kotlin
plugins {
    id("org.audux.kornichon") version "X.Y.Z"
}
```

The Gradle Plugin Portal can take a few minutes to index a new version.

### Notes

- The plugin uses `compileOnly` for the Kotlin Gradle plugin, so consumers must apply the Kotlin
  Multiplatform plugin.
- The plugin marker artifact is `org.audux.kornichon:org.audux.kornichon.gradle.plugin:X.Y.Z`.
- If you ever prefer to publish the plugin to Maven Central instead, `maven-publish` already
  generates the marker publication; add a repository and publish it alongside the libraries. The
  README currently assumes the Gradle Plugin Portal.

## 3. IntelliJ plugin → JetBrains Marketplace

`kornichon-intellij` is a JVM-only developer tool. It is not published to Maven Central and has no
`GROUP`/`VERSION_NAME`/`POM_*` properties. Its version is independent of `VERSION_NAME` and lives
in `kornichon-intellij/gradle.properties` (`pluginVersion`), with a fallback in
`kornichon-intellij/build.gradle.kts`.

### One-time setup

- A JetBrains Marketplace vendor account for `Audux Ltd.` and a permanent upload token.
- Add the token to `~/.gradle/gradle.properties` (never commit it):

  ```properties
  publishToken=...
  ```

  or pass it as the `PUBLISH_TOKEN` environment variable.
- Configure the IntelliJ Platform Gradle Plugin to read it in `kornichon-intellij/build.gradle.kts`:

  ```kotlin
  intellijPlatform {
      publishing {
          token = providers.gradleProperty("publishToken")
              .orElse(providers.environmentVariable("PUBLISH_TOKEN"))
      }
  }
  ```

  The `publishPlugin` task is provided by the IntelliJ Platform Gradle Plugin; the `publishing`
  block is not configured in the module yet.
- Optional: configure plugin signing with `intellijPlatform { signing { ... } }` and run
  `./gradlew :kornichon-intellij:signPlugin` before publishing. The Marketplace accepts unsigned
  plugins, but signing is recommended.

### Build and verify

```sh
./gradlew :kornichon-intellij:build
./gradlew :kornichon-intellij:verifyPlugin
./gradlew :kornichon-intellij:buildPlugin
```

`buildPlugin` produces the distributable zip under `kornichon-intellij/build/distributions/`.
`verifyPlugin` checks the plugin against IntelliJ IDEA Community 2024.2 and must report
`Compatible`.

### Publish

```sh
./gradlew :kornichon-intellij:publishPlugin
```

Alternatively, upload the zip from `kornichon-intellij/build/distributions/` manually in the
JetBrains Marketplace console.

### Notes

- The plugin ID is `org.audux.kornichon.ide`. It must not contain the word "intellij" (the Plugin
  Verifier rejects it).
- The `<version>` in `plugin.xml` is injected by `patchPluginXml` from `pluginVersion`; do not edit
  `plugin.xml` by hand.
- `buildSearchableOptions` is disabled because it launches a headless IDE and the plugin has no
  settings UI.
- The plugin depends on `kornichon-expressions` (JVM variant) and does not depend on the Kotlin or
  Java PSI.

## Using the locally published artifacts in another project

`./gradlew publishToMavenLocal` publishes the three libraries, the Gradle plugin and the plugin
marker to `~/.m2/repository`:

- `org.audux.kornichon:kornichon-expressions:0.2.1`
- `org.audux.kornichon:kornichon-core:0.2.1`
- `org.audux.kornichon:kornichon-compose:0.2.1`
- `org.audux.kornichon:kornichon-gradle-plugin:0.2.1`
- `org.audux.kornichon:org.audux.kornichon.gradle.plugin:0.2.1` (the plugin marker)

The examples below use `0.2.1`; substitute the version you published.

### 1. Add `mavenLocal()` to the consumer build

`settings.gradle.kts`:

```kotlin
pluginManagement {
    repositories {
        mavenLocal()
        gradlePluginPortal()
        mavenCentral()
        google()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenLocal()
        google()
        mavenCentral()
    }
}
```

`mavenLocal()` must be in `pluginManagement.repositories` so `id("org.audux.kornichon")` resolves
the marker, and in the dependency repositories so the libraries resolve. If the project uses
`repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)` or `PREFER_SETTINGS`, put it in
`dependencyResolutionManagement.repositories`; otherwise add it to `repositories {}` in
`build.gradle.kts`.

### 2. Apply the Gradle plugin and add the libraries

`build.gradle.kts`:

```kotlin
plugins {
    kotlin("multiplatform") version "2.3.20"
    id("org.audux.kornichon") version "0.2.1"
}

kotlin {
    sourceSets {
        commonTest.dependencies {
            implementation("org.audux.kornichon:kornichon-core:0.2.1")
            implementation("org.audux.kornichon:kornichon-compose:0.2.1")
        }
    }
}
```

- `kornichon-core` exposes `kornichon-expressions` transitively. Add
  `org.audux.kornichon:kornichon-expressions:0.2.1` directly only if you use the expression
  compiler or Gherkin parser without the runner.
- `kornichon-compose` supports Android, iOS and wasmJs, not JVM/Compose Desktop. For a JVM-only or
  Android-only project, use `testImplementation` instead of `commonTest.dependencies`.
- The Gradle plugin requires the Kotlin Multiplatform plugin. In a multi-module build where the
  Kotlin plugin is declared in the root with `apply false`, declare `id("org.audux.kornichon")`
  there with `apply false` too.
- For Compose UI tests, add the Compose Multiplatform plugin and the Compose dependencies
  (`compose.runtime`, `compose.foundation`, `compose.material3`, `compose.ui`, and
  `compose.ui.test` in `commonTest`). See `samples/login/build.gradle.kts`.

### 3. Add a feature file and steps

Put `*.feature` files under `src/commonTest/resources/features/` (the default `featuresDir`). The
plugin generates `org.audux.kornichon.generated.Features` (the default `packageName` and
`objectName`). For `counter.feature`, use `Features.Counter`; for `auth/reset-password.feature`,
use `Features.AuthResetPassword`.

```kotlin
kornichon {
    packageName = "com.example.features"
    // Optional: featuresDir, objectName, screenshotsDir, screenshotOutputDir, screenshotTag,
    // deviceTestApplicationId, adbExecutable, deviceSerial.
}
```

`src/commonTest/resources/features/counter.feature`:

```gherkin
Feature: Counter
  Scenario: Add two numbers
    Given the counter starts at 1
    When I add 2
    Then the counter is 3
```

A minimal test:

```kotlin
class CounterWorld {
    var count: Int = 0
}

val counterSteps = steps<CounterWorld> {
    Given("the counter starts at {int}") { start: Int -> count = start }
    When("I add {int}") { amount: Int -> count += amount }
    Then("the counter is {int}") { expected: Int ->
        check(count == expected) { "Expected $expected but was $count" }
    }
}

class CounterFeatureTest {
    @Test
    fun runsTheCounterFeature() {
        val feature = GherkinParser.parse(Features.Counter)
        val result = ScenarioRunner(counterSteps) { CounterWorld() }.run(feature)
        assertTrue(result.passed, result.scenarios.toString())
    }
}
```

For Compose UI tests, use `composeSteps { ... }` and `ComposeScenarioRunner`; see `samples/login`
and `samples/README.md` for a complete example, including screenshot tests.

### 4. Use the IntelliJ plugin locally

The IntelliJ plugin is not published to Maven Central. Build the distributable zip and install it
from disk:

```sh
./gradlew :kornichon-intellij:buildPlugin
```

Then in IntelliJ IDEA: **Settings → Plugins → ⚙ → Install Plugin from Disk…** and select
`kornichon-intellij/build/distributions/kornichon-intellij.zip`. The plugin ID is
`org.audux.kornichon.ide`; it targets IntelliJ IDEA Community 2024.2+.

### Notes

- Gradle caches `mavenLocal()` artifacts. If you republish the same version, run the consumer with
  `--refresh-dependencies` or bump `VERSION_NAME` and republish.
- `mavenLocal()` first makes the local artifacts win over any published version with the same
  coordinates.

## Release order

1. Bump the versions and update `CHANGELOG.md` and `README.md`.
2. Run the full verification on macOS.
3. Commit and tag `vX.Y.Z`; push the tag.
4. Wait for `publish.yml` to finish, then release the Central Portal deployment.
5. Publish the Gradle plugin with `publishPlugins`.
6. Publish the IntelliJ plugin with `publishPlugin`.
7. Verify the published artifacts:
   - Maven Central: <https://central.sonatype.com/artifact/org.audux.kornichon/kornichon-core/X.Y.Z>
   - Gradle Plugin Portal: <https://plugins.gradle.org/plugin/org.audux.kornichon>
   - JetBrains Marketplace: <https://plugins.jetbrains.com/plugin/org.audux.kornichon.ide>
8. Create the GitHub release for the tag and paste the matching `CHANGELOG.md` section.

## Troubleshooting

- **Missing iOS variants:** you published on Linux. Re-run on macOS.
- **Signing fails:** check the `signingInMemoryKey*` properties. `publishToMavenLocal` skips
  signing, so a local publish succeeding does not prove signing works.
- **Central Portal deployment not released:** `publishToMavenCentral` uses
  `automaticRelease = false`. Release it manually in the Portal UI, or use
  `publishAndReleaseToMavenCentral`.
- **Gradle plugin not found:** `publishPlugins` needs the `com.gradle.plugin-publish` plugin and
  `gradle.publish.key`/`gradle.publish.secret`. The Portal can take a few minutes to index.
- **IntelliJ plugin rejected:** run `verifyPlugin`; check the plugin ID and that `pluginVersion` was
  bumped in both `kornichon-intellij/gradle.properties` and the fallback in
  `kornichon-intellij/build.gradle.kts`.
- **Dependency verification failures:** regenerate `gradle/verification-metadata.xml` with
  `./gradlew --write-verification-metadata sha256 build allTests` (see `AGENTS.md`).
- **Wasm Yarn lock mismatch:** run `./gradlew kotlinWasmUpgradeYarnLock`.
