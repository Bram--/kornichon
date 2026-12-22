# AGENTS.md: Kornichon

Instructions for AI coding agents (and humans) working in this repository.
Read this whole file before making changes. If anything here is wrong or outdated,
fix it in the same change that makes it wrong.

## What this project is

Kornichon ("Small gherkins for Kotlin Multiplatform") is a small Gherkin/Cucumber-style BDD
**engine** for Kotlin Multiplatform, published under `org.audux.kornichon`.
It provides expression matching, a Gherkin parser, a step-registry DSL, a scenario runner and a
Compose UI Test adapter. **Users write their own steps**, for example:

```kotlin
val authSteps = steps<AppWorld> {
    Given("I am on the login screen") { launchApp() }
}
```

Targets: Android, iOS (`iosArm64`, `iosSimulatorArm64`), wasmJs (browser), plus JVM for
`kornichon-expressions` and `kornichon-core`.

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
| `build-logic/convention/` | Convention plugins: `kornichon.kmp-library`, `kornichon.compose-library`, `kornichon.publishing`, `kornichon.intellij-plugin` |
| `kornichon-expressions/` | `org.audux.kornichon.expressions`: Cucumber expressions, parameter types, Gherkin parser/model, snippets, test-name sanitiser |
| `kornichon-core/` | `org.audux.kornichon`: `steps {}` DSL, `StepRegistry`, runner, tag filtering, dry-run |
| `kornichon-compose/` | `org.audux.kornichon.compose`: runs scenarios inside `runComposeUiTest` |
| `kornichon-intellij/` | `org.audux.kornichon.intellij`: JVM-only IntelliJ Platform plugin (syntax highlighting, step-declaration navigation, gutter icon, completion, unresolved-step warning). **Not published.** |
| `samples/login/` | Example consumer with **user-defined** steps. Not published. |
| `*/api/` | Committed ABI dumps. Don't hand-edit. |
| `kotlin-js-store/` | Yarn lock file(s) for Wasm tests. Commit; don't delete. |
| `.github/workflows/` | `ci.yml` (PRs), `publish.yml` (tags, macOS only) |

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
| Update Wasm Yarn lock | `./gradlew kotlinWasmUpgradeYarnLock` |
| Publish locally | `./gradlew publishToMavenLocal` |
| Sample against published artifacts | `./gradlew publishToMavenLocal && ./gradlew -Pkornichon.sample.useMavenLocal=true :samples:login:allTests` |

## Code style

- Kotlin official code style (`kotlin.code.style=official`).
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
2. The ABI check passes. If dumps changed, list the API changes in your summary.
3. If you touched publishing or module structure: `publishToMavenLocal` and the sample in
   `useMavenLocal` mode both pass.
4. `git status` shows no build outputs or IDE files. If it does, fix `.gitignore`.
5. `CHANGELOG.md` has an entry under `## [Unreleased]` for user-visible changes.
6. This file is still accurate.

If you couldn't run something (no Mac, no device, no Chrome), say so explicitly. Never claim it passed.

## Known gotchas

- **iOS is skipped silently on Linux.** Verify iOS changes on macOS.
- **Publishing must happen on macOS.** Otherwise the iOS variants are missing from the `.module` file.
- **Compose UI Test on Android** needs `androidx.compose.ui:ui-test-manifest` on the device-test
  classpath, plus an emulator or device. Host tests can't run Compose UI tests without Robolectric.
  The Compose UI tests in `kornichon-compose` and `samples/login` are therefore excluded from
  `testAndroidHostTest` and run on iOS, wasmJs and Android devices instead.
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
  `src/commonTest/resources/features/login.feature` and a Gradle task embeds it as the generated
  `GeneratedFeatures` constant, because KMP test resources are not readable on Native/Wasm. Edit
  the `.feature` file, not the generated source.
- **Parameter types are resolved after all glue is loaded.** Don't reintroduce order-dependent
  registration; the IDE plugin depends on that behaviour.
- **Step expressions must be string literals** (no templates). The IDE plugin indexes them statically.
- **Wasm Yarn lock mismatch** after a Kotlin or npm dependency bump: run the upgrade task above.
  Don't delete `kotlin-js-store/`.
- **Compose 1.13 requires compileSdk 37.1.** The convention plugin pins the minor API level.
- **Compose resources tasks need an output directory.** The Compose plugin registers
  `copy*ComposeResourcesToAndroidAssets` tasks for the Android KMP compilations without
  configuring their output directory; `kornichon.compose-library` points them at a build
  directory. Don't remove that wiring.
- **Compose UI tests need an `actual` per test target.** `ComposeTestBase` (and the sample's
  `SampleComposeTestBase`) have `actual`s in `androidHostTest` (Robolectric), `androidDeviceTest`,
  `iosTest` and `wasmJsTest`. Add a new `actual` when you add a target.
- **Kotlin `languageVersion`/`apiVersion` are pinned to 2.3.** The IDE (Android Studio) bundles an
  older Kotlin compiler than the one this build uses. Without the pin the IDE compiler reads the
  newer stdlib and reports "Some Kotlin runtime libraries has an unsupported binary format", which
  `allWarningsAsErrors` turns into a build failure. Raise the pin only when the IDE's bundled
  Kotlin catches up, and only if a feature actually needs it.

## Commits and pull requests

- Conventional Commits: `feat(core): …`, `fix(expressions): …`, `build: …`, `docs: …`.
- One logical change per commit. Don't mix refactors with behaviour changes.
- Keep PR descriptions explicit about public API changes, new dependencies (justify each one)
  and the platforms that were verified.
