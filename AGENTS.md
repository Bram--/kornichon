# AGENTS.md: Kornichon

Instructions for AI coding agents (and humans) working in this repository.
Read this whole file before making changes. If anything here is wrong or outdated,
fix it in the same change that makes it wrong.

## What this project is

Kornichon ("Small gherkins for Kotlin Multiplatform") is a small Gherkin/Cucumber-style BDD
**engine** for Kotlin Multiplatform, published under `org.audux.kornichon`.
It provides expression matching, a Gherkin parser, a step-registry DSL, a scenario runner, a
Compose UI Test adapter and a Gradle plugin that embeds `*.feature` files as Kotlin constants.
**Users write their own steps**, for example:

```kotlin
val authSteps = steps<AppWorld> {
    Given("I am on the login screen") { launchApp() }
}
```

Targets: Android, iOS (`iosArm64`, `iosSimulatorArm64`), wasmJs (browser), plus JVM for
`kornichon-expressions`, `kornichon-core` and the Gradle plugin.

## Golden rules (never break these)

1. **No domain-specific code in published modules.** No step phrases ("login", "user", "screen"),
   no domain parameter types. Built-in parameter types are only `{string}`, `{int}`, `{float}`
   and `{word}`. Domain examples belong in `samples/` only.
2. **Dependency direction:** `kornichon-expressions` ← `kornichon-core` ← `kornichon-compose`.
   Never the reverse, and never `core` → Compose.
3. **`kornichon-expressions` has zero third-party dependencies** (stdlib only). It must stay
   reusable by the JVM-only IntelliJ plugin and Gradle plugin.
4. **All build configuration lives in `build-logic/` convention plugins.** Module build files only
   apply plugins, declare dependencies and set module-specific values.
5. **All versions live in `gradle/libs.versions.toml`.** No versions in build scripts.
6. **Never publish to Maven Central.** Never run `publishToMavenCentral` /
   `publishAndReleaseToMavenCentral`, and never handle credentials or signing keys.
   `publishToMavenLocal` is fine.
7. **Never commit secrets.** Credentials come only from `~/.gradle/gradle.properties` or
   environment variables.
8. **Public API changes are deliberate.** All published modules use `explicitApi()`.
   Only regenerate API dumps when you intend to change the API, and call it out in your summary.
9. **No reflection and no JVM-only APIs in `commonMain`/`commonTest`.** Code must work on
   Kotlin/Native and Wasm. No `runBlocking` in common code; use `kotlinx.coroutines.test.runTest`
   if coroutines are involved.

## Repository map

| Path | Purpose |
|---|---|
| `build-logic/convention/` | Convention plugins: `kornichon.kmp-library`, `kornichon.compose-library`, `kornichon.publishing`, `kornichon.intellij-plugin`, `kornichon.ktfmt`, `kornichon.sonar` |
| `kornichon-expressions/` | `org.audux.kornichon.expressions`: Cucumber expressions, parameter types, Gherkin parser/model, snippets, test-name sanitiser |
| `kornichon-core/` | `org.audux.kornichon`: `steps {}` DSL, `StepRegistry`, runner, tag filtering, dry-run, console reporter |
| `kornichon-compose/` | `org.audux.kornichon.compose`: runs scenarios inside `runComposeUiTest` |
| `kornichon-gradle-plugin/` | `org.audux.kornichon.gradle`: Gradle plugin `org.audux.kornichon` that embeds `*.feature` files as Kotlin constants and wires them into `commonTest`. Included build, not a root subproject. |
| `kornichon-intellij/` | `org.audux.kornichon.intellij`: JVM-only IntelliJ Platform plugin (syntax highlighting, step-declaration navigation, gutter icon, completion, unresolved-step warning). **Not published.** |
| `samples/login/` | Example consumer with **user-defined** steps. Not published. |
| `*/api/` | Committed ABI dumps. Don't hand-edit. |
| `kotlin-js-store/` | Yarn lock file(s) for Wasm tests. Commit; don't delete. |
| `gradle/verification-metadata.xml` | Gradle dependency verification checksums. Commit; regenerate when dependencies change. |
| `.editorconfig` | IDE formatting aligned with ktfmt's KotlinLang style |
| `sonar-project.properties` | SonarQube/SonarCloud analysis configuration, loaded by `kornichon.sonar` |
| `RELEASING.md` | Central Portal publishing setup, credentials and release steps |
| `.github/workflows/` | `ci.yml` (PRs), `publish.yml` (tags, macOS only), `sonar.yml` (SonarQube analysis) |

## Environment setup

- JDK 17 (the Gradle toolchain will provision it if missing)
- Android SDK via `ANDROID_HOME` or `local.properties` (`sdk.dir=…`). Never commit `local.properties`.
- **macOS with Xcode** for anything iOS. On Linux, iOS targets are silently skipped
  (`kotlin.native.ignoreDisabledTargets=true`), so "build passed on Linux" says nothing about iOS.
- Chrome or Chromium for Wasm browser tests (Karma, headless)
- An emulator or device for Android device tests

## Commands

Always use the wrapper (`./gradlew`). Prefer module-scoped tasks while iterating.

| Purpose | Command |
|---|---|
| Full build (all targets available on this OS) | `./gradlew build` |
| All tests | `./gradlew allTests` |
| JVM tests (fastest loop) | `./gradlew :kornichon-core:jvmTest` |
| Android host tests | `./gradlew :kornichon-core:testAndroidHostTest` |
| Android device tests | `./gradlew :samples:login:connectedAndroidDeviceTest` |
| iOS simulator tests (macOS) | `./gradlew :kornichon-core:iosSimulatorArm64Test` |
| Wasm browser tests | `./gradlew :kornichon-core:wasmJsBrowserTest` |
| ABI check | `./gradlew apiCheck` |
| Update ABI dumps (intentional API change only) | `./gradlew apiDump` |
| Build and test the Gradle plugin | `./gradlew -p kornichon-gradle-plugin build` |
| Publish the Gradle plugin locally | `./gradlew -p kornichon-gradle-plugin publishToMavenLocal` |
| Publish the Gradle plugin to the Gradle Plugin Portal | `./gradlew -p kornichon-gradle-plugin publishPlugins` |
| Check formatting | `./gradlew ktfmtCheck` |
| Format all Kotlin sources | `./gradlew ktfmtFormat` |
| SonarQube analysis (needs `SONAR_TOKEN`) | `./gradlew sonar` |
| Update dependency verification metadata | `./gradlew --write-verification-metadata sha256 build allTests` |
| Update Wasm Yarn lock | `./gradlew kotlinWasmUpgradeYarnLock` |
| Publish all modules and the Gradle plugin locally | `./gradlew publishToMavenLocal` |
| Sample against published artifacts | `./gradlew publishToMavenLocal && ./gradlew -Pkornichon.sample.useMavenLocal=true :samples:login:allTests` |

## Code style

- Kotlin official code style (`kotlin.code.style=official`), enforced by ktfmt in the
  `kornichon.ktfmt` convention plugin. Run `./gradlew ktfmtFormat` before committing; `ktfmtCheck`
  runs as part of `check`.
- Explicit visibility and return types on public API, with KDoc on every public declaration.
- No `!!`. Use `checkNotNull`/`requireNotNull` with a message, or restructure.
- No `GlobalScope`, no `Thread.sleep`, no fixed delays.
- Prefer `expect`/`actual` functions over `expect`/`actual` classes.
- Error messages must be actionable: include the step text, line number and what was expected.
- Keep files focused; one concept per file in `commonMain`.

## Testing rules

- Every behaviour change comes with a test in `commonTest` that runs on **all** targets of that module.
  Add platform-specific tests only for platform-specific code.
- A target that executes zero tests counts as a failure, not a pass.
- Expression and parser tests use shared test vectors (expression, input, expected match) so the
  IntelliJ plugin can reuse them.
- Tests in published modules use neutral phrases only (`"I have {int} items"` is fine; login flows
  belong in `samples/`).

## Before you say "done"

1. `./gradlew build allTests` passes. State which OS you ran it on and which targets ran.
2. `./gradlew -p kornichon-gradle-plugin build` passes. The plugin is an included build, so the
   root `build` does not run its tests.
3. The ABI check passes. If dumps changed, list the API changes in your summary.
4. If you touched publishing or module structure: `publishToMavenLocal` and the sample in
   `useMavenLocal` mode both pass.
5. `git status` shows no build outputs or IDE files. If it does, fix `.gitignore`.
6. `CHANGELOG.md` has an entry under `## [Unreleased]` for user-visible changes.
7. This file is still accurate.
8. Formatting is clean (`./gradlew ktfmtCheck`; `build` runs it via `check`).

If you couldn't run something (no Mac, no device, no Chrome), say so explicitly. Never claim it passed.

## Known gotchas

- **ktfmt is configured in `kornichon.ktfmt`, not in a standalone config file.** The plugin uses
  the KotlinLang style (4-space indent, trailing commas). `.editorconfig` mirrors those rules for
  IntelliJ/Android Studio. `ktfmtCheck` is wired into `check`, so `./gradlew build` fails on
  unformatted Kotlin.
- **The Gherkin parser is strict and English-only.** It supports `Feature`, `Rule`, `Background`,
  `Scenario`/`Example`, `Scenario Outline`/`Scenario Template` with multiple `Examples`/`Scenarios`
  blocks, tags on features/rules/scenarios/outlines/examples, descriptions,
  `Given`/`When`/`Then`/`And`/`But`/`*`, doc strings and data tables. Unknown or misplaced lines
  throw `GherkinParseException` with the 1-based line number. Localized Gherkin (`# language:`) is
  not supported. Step bodies read doc strings and data tables through the `*WithContext` DSL
  helpers; `Step.argument` and `StepResult.argument` expose them for inspection.
- **SonarQube reads `sonar-project.properties` through `kornichon.sonar`.** The Gradle plugin does
  not read that file on its own; the convention plugin loads it into the `sonar` extension. Do not
  set `sonar.sources`/`sonar.tests` there: the Gradle plugin computes them per module from the
  Kotlin Multiplatform source sets, and setting them on the root project indexes subproject files
  twice.
- **iOS is skipped silently on Linux.** Verify iOS changes on macOS.
- **Publishing must happen on macOS.** Otherwise the iOS variants are missing from the `.module` file.
- **Compose UI Test on Android** needs `androidx.compose.ui:ui-test-manifest` on the test
  classpath. The `kornichon.kmp-library` convention plugin enables Android resources for host
  tests and pins the host-test target SDK to 35 (Robolectric 4.18 needs Java 21 for SDK 37, while
  the build runs on JDK 17), so the Compose UI tests in `kornichon-compose` and `samples/login`
  run on the Android host under Robolectric as well as on iOS, wasmJs and Android devices.
- **`ComposeScenarioRunner.run` returns a `TestResult`.** On wasmJs `runComposeUiTest` is
  asynchronous, so `run` delivers the results through its `onResults` callback and returns a
  `TestResult` that the test function must return. On JVM and Native the callback runs
  synchronously before `run` returns. `runOrThrow` is the one-liner variant: it returns the same
  `TestResult` and throws an `AssertionError` listing every `FAILED` or `UNDEFINED` scenario
  (tag-filtered `SKIPPED` scenarios do not fail). Do not add a suspend `runAll` that wraps
  `runComposeUiTest` in `runTest`: `kotlinx-coroutines-test` forbids nesting `TestResult`-returning
  functions. `kornichon-compose` depends on `kotlinx-coroutines-test` 1.11.0 so the per-scenario
  `TestResult`s can be chained on wasmJs; 1.9.0's `JsPromiseInterfaceForTesting.then` returns
  `Unit` and cannot chain.
- **SonarQube coverage** is produced by JaCoCo reports from the `jacocoJvmTestReport` and
  `jacocoAndroidHostTestReport` tasks. The `sonar` task depends on them, so `./gradlew sonar` runs
  the tests first. `kornichon-intellij` and `samples/**` are excluded from coverage because their
  tests run in classloaders JaCoCo cannot instrument.
- **Configuration cache is enabled.** Custom tasks must not access `project` at execution time.
  The `kornichon-intellij` module opts out (the IntelliJ Platform Gradle Plugin's classpath is not
  serializable); the rest of the build keeps it enabled.
- **The IntelliJ Platform repositories must be registered in `settings.gradle.kts`.** This build
  uses `RepositoriesMode.PREFER_SETTINGS`, so the `intellijPlatform { defaultRepositories() }`
  call lives in `dependencyResolutionManagement.repositories`, not in the module. The
  `org.jetbrains.intellij.platform.settings` plugin is applied in the settings `plugins {}` block
  so the extension is available there. Declaring the JetBrains repos as plain Maven repositories
  does not work: the target IDE coordinates do not follow the Maven group layout.
- **`buildSearchableOptions` is disabled** for `kornichon-intellij` (it launches a headless IDE
  and needs a display). The plugin has no settings UI, so there is nothing to index.
- **The IntelliJ plugin does not depend on the Kotlin or Java PSI.** `StepDeclarationIndex` scans
  source text with `StepExpressionScanner` instead, so the plugin only needs the base IntelliJ
  Platform. Don't reintroduce `org.jetbrains.kotlin.idea`/`com.intellij.java` dependencies.
- **The IntelliJ plugin ID must not contain the word "intellij"** (the Plugin Verifier rejects it).
  It is `org.audux.kornichon.ide`. The `<version>` in `plugin.xml` is injected by
  `patchPluginXml` from the `pluginVersion` property. `verifyPlugin` checks the built plugin
  against the target IDE and must report `Compatible`.
- **The sample's feature is a real `*.feature` file.** `samples/login` keeps its feature in
  `src/commonTest/resources/features/login.feature` and the `org.audux.kornichon` Gradle plugin
  embeds it as the generated `Features` constant, because KMP test resources are not readable on
  Native/Wasm. Edit the `.feature` file, not the generated source.
- **Screenshots are feature-level and opt-in.** A feature must carry the `@screenshot` tag (or the
  configured `screenshotTag`) and the runner must receive a `ScreenshotConfig`. The runner captures
  the root of the last executed scenario after `mainClock.advanceTimeBy(1_000)` and `waitForIdle()`.
  Goldens live in `src/commonTest/resources/screenshots/<platform>/`; update them with
  `./gradlew updateScreenshots` (host targets) and `./gradlew updateDeviceScreenshots` (Android
  device). wasmJs uses the Karma middleware generated by `generateKarmaScreenshotConfig`; Android
  device tests sync over `adb` with `pushScreenshotsToDevice` and `pullScreenshotsFromDevice`. The
  device transport uses `getExternalMediaDirs()` because that directory survives the test APK being
  uninstalled. `android.injected.androidTest.leaveApksInstalledAfterRun=true` is set in the root
  `gradle.properties` so `pullScreenshotsFromDevice` can read the goldens after the test.
- **The Gradle plugin is an included build.** `kornichon-gradle-plugin/` is included from the root
  `settings.gradle.kts` via `pluginManagement { includeBuild("kornichon-gradle-plugin") }`, not as a
  root subproject. Build and test it with `./gradlew -p kornichon-gradle-plugin build`. It uses
  `compileOnly` for the Kotlin Gradle plugin, so consumers must apply the Kotlin Multiplatform
  plugin. The plugin's `kornichon` extension is the public configuration; the internal convention
  plugin extension is named `kornichonLibrary` to avoid a name clash.
- **Parameter types are resolved after all glue is loaded.** Don't reintroduce order-dependent
  registration; the IDE plugin depends on that behaviour.
- **Step expressions must be string literals** (no templates). The IDE plugin indexes them statically.
- **Dependency verification is enabled.** `gradle/verification-metadata.xml` pins SHA-256 checksums
  for every resolved artifact. After a dependency bump, regenerate it with
  `./gradlew --write-verification-metadata sha256 build allTests` (plus `verifyPlugin`,
  `publishToMavenLocal` and the sample in `useMavenLocal` mode if those resolve new artifacts).
  The file is generated on macOS, so it also carries the Linux CI artifacts for Node.js, Binaryen,
  the IntelliJ IDE and Kotlin/Native; keep those entries when regenerating. Don't delete the file.
  The IntelliJ Platform Gradle Plugin generates `ivy-IC-242.20224.300.xml` locally from the IDE
  distribution, and its artifact order differs between macOS and Linux, so that file is also
  listed under `<trusted-artifacts>`.
- **Wasm Yarn lock mismatch** after a Kotlin or npm dependency bump: run the upgrade task above.
  Don't delete `kotlin-js-store/`.
- **Compose Multiplatform requires a recent compileSdk.** The convention plugin pins the minor API
  level (currently 37.1).
- **Compose resources tasks need an output directory.** The Compose plugin registers
  `copy*ComposeResourcesToAndroidAssets` tasks for the Android KMP compilations without
  configuring their output directory; `kornichon.compose-library` points them at a build
  directory. Don't remove that wiring.
- **Compose UI tests need an `actual` per test target.** `ComposeTestBase` (and the sample's
  `SampleComposeTestBase`) have `actual`s in `androidHostTest` (Robolectric), `androidDeviceTest`,
  `iosTest` and `wasmJsTest`. Add a new `actual` when you add a target. The Android host `actual`
  uses `KornichonRobolectricTestRunner`, which filters Robolectric's SDK 36/37 Java 21 warnings;
  the sample has its own copy because it does not depend on `kornichon-compose`'s test sources.
- **`ConsoleReporter` bypasses Gradle's stdout capture on the JVM.** Gradle captures `System.out`
  by default, so the default writer in `ConsoleOutput.jvm.kt`/`ConsoleOutput.android.kt` writes to
  the process's real standard output (`FileDescriptor.out`) on the JVM and on Android host tests.
  On an Android device it falls back to `println` (logcat), and on iOS/wasmJs it uses `println`.
  The `kornichon.kmp-library` convention plugin still enables `testLogging.showStandardStreams` so
  other test output appears in this repo. `ConsoleReporter(color = false)` disables ANSI codes for
  plain CI logs.
- **`gradlew` sets `NODE_OPTIONS=--no-deprecation`.** Yarn 1.22 (bundled with the Kotlin Gradle
  plugin) uses Node's deprecated `url.parse()`, which prints a deprecation warning on Node 24. The
  wrapper sets `NODE_OPTIONS=--no-deprecation` so the warning does not pollute the build output. If
  you already have a Gradle daemon running, run `./gradlew --stop` once after pulling this change
  so the daemon picks up the new environment.
- **The Kotlin version must match the IDE's bundled Kotlin plugin.** Android Studio 2026.1 bundles
  a Kotlin 2.3.x plugin. If the build uses a newer Kotlin, the IDE reads the newer stdlib and
  reports "Some Kotlin runtime libraries has an unsupported binary format". Pinning
  `languageVersion`/`apiVersion` does **not** fix this: the stdlib's metadata version comes from
  the Kotlin compiler version, not from the language/API pin. Keep `kotlin` in
  `gradle/libs.versions.toml` at the IDE's Kotlin version (currently 2.3.20), and raise it only
  when the IDE's bundled Kotlin catches up. The `languageVersion`/`apiVersion` pin to 2.3 in the
  convention plugins keeps the project's own code within the same language/API level.
- **Kornichon is not a full Cucumber-JVM replacement.** Localized Gherkin, hooks, line-number/rule
  selection, retry, parallel execution, JSON/HTML/JUnit XML formatters and step-level tags are not
  implemented. `{float}` does not accept scientific notation. `StepRegistry.find` is
  first-match-wins; use `StepRegistry.findAll` to detect overlapping definitions. See the README
  "Limitations" section.

## Commits and pull requests

- Conventional Commits: `feat(core): …`, `fix(expressions): …`, `build: …`, `docs: …`.
- One logical change per commit. Don't mix refactors with behaviour changes.
- Keep PR descriptions explicit about public API changes, new dependencies (justify each one)
  and the platforms that were verified.
