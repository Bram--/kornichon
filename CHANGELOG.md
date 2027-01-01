# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.3.0] - 2027-01-01

### Added

- `kornichon-compose`: `ComposeScenarioRunner.runOrThrow` runs a feature and throws an
  `AssertionError` listing every failed or undefined scenario. It returns a `TestResult` so the
  same one-liner works on Android host, iOS and wasmJs. Scenarios skipped by a tag filter do not
  fail the run.
- `kornichon-compose`: feature-level screenshot capture and golden comparison. Tag a feature with
  `@screenshot` (configurable) and pass a `ScreenshotConfig` to `ComposeScenarioRunner`; the runner
  captures the root of the last executed scenario, compares it with a golden PNG per platform, and
  writes actual/diff/failure images on mismatch. Host targets use the filesystem, wasmJs uses a
  Karma middleware, and Android device tests sync over `adb`.
- `kornichon-gradle-plugin`: generates the `Screenshots` object, the wasmJs Karma middleware, and
  the `updateScreenshots`, `updateDeviceScreenshots`, `pushScreenshotsToDevice` and
  `pullScreenshotsFromDevice` tasks. New extension properties: `screenshotsDir`,
  `screenshotOutputDir`, `screenshotTag`, `deviceTestApplicationId`, `adbExecutable` and
  `deviceSerial`.
- `samples/login`: the login feature is tagged `@screenshot` and commits golden PNGs for Android
  host, Android device, iOS and wasmJs.
- `samples`: added `samples/README.md` documenting the sample's build and test tasks, how the
  feature and Compose tests run on each target, and how the screenshot tests and golden updates
  work.

### Fixed

- `build`: dependency verification metadata now includes the Linux-only artifacts resolved by CI
  (`aapt2` for Android device tests, the Bouncy Castle and Guava BOM POMs, the Groovy BOM POM,
  `junit-bom-5.13.3.pom` for the Android device test runner and `jackson-base-2.17.0.pom` for the
  IntelliJ plugin test classpath), and trusts the locally generated IntelliJ Platform test-runtime
  ivy metadata, so all GitHub Actions jobs pass. The `useMavenLocal` sample step disables
  dependency verification because the locally published artifacts are built from the same commit
  and their checksums differ between macOS and Linux.
- `build`: the Android device CI job now pins the emulator to the `pixel_9_pro` profile so its
  screen resolution matches the committed `androidDevice` golden, and the sample's wasmJs
  screenshot test allows a larger pixel tolerance because the browser resolves the default font
  from the host OS (macOS vs Linux).
- `kornichon-core`: `ConsoleReporter` now writes to the process's real standard output on the JVM
  and on Android host tests, so the report appears in the console even when Gradle captures
  `System.out` (no `testLogging.showStandardStreams` needed). On Android devices it falls back to
  `println` (logcat), and on iOS/wasmJs it uses `println`.
- `build`: `publishToMavenLocal` no longer requires signing credentials. Signing is skipped for
  local publishes, so the build works without GPG keys or a signing key.
- `kornichon-expressions`: `{string}` and custom parameter types whose regexp contains capturing
  groups no longer shift the capture-group indices of later parameters. `{string}` now uses
  non-capturing groups and unescapes `\"`, `\'` and `\\`.
- `kornichon-expressions`: `SnippetGenerator` now escapes generated Kotlin string literals and
  Cucumber expression metacharacters, and recognizes quoted strings containing spaces.
- `kornichon-core`: `FeatureResult.passed` is now `true` when the only non-passing scenarios were
  skipped by a tag filter.
- `kornichon-core`: added `StepRegistry.findAll` to detect overlapping step definitions;
  `StepRegistry.find` remains first-match-wins and is now documented as such.
- `kornichon-intellij`: the step scanner now indexes `*WithContext` declarations, and the index
  resolves custom `parameterType(...)` declarations so steps using them are not flagged as
  unresolved.
- `kornichon-intellij`: the annotator now reports the "No matching step declaration" warning for
  unresolved steps. Previously the warning was skipped because the annotator returned early for
  the composite step element.

### Changed

- **Breaking:** the Gherkin model and parser now cover the full English Gherkin syntax.
  `Feature.background` is a `Background?` instead of a `List<Step>`, and `ScenarioOutline.examples`
  is a `List<Examples>` instead of a `List<List<String>>` (use `examples.flatMap { it.rows }` for
  the old rows). `Feature` and `Rule` expose `children` in declaration order, with `scenarios`,
  `outlines` and `rules` as computed views. `Scenario.steps` no longer includes background steps;
  the runner prepends feature and rule backgrounds. `StepKeyword` adds `BUT` and `STAR`.
  `StepDefinition.body` and `StepRegistry.add` take a `StepArgument?`, `ScenarioResult` adds
  `ruleName`, and `StreamingReporter` adds `onRuleStart`. The parser is now strict: unknown or
  misplaced lines throw `GherkinParseException` with the 1-based line number instead of being
  silently ignored.
- `samples/login`: now uses the `org.audux.kornichon` Gradle plugin instead of a hand-written
  `generateFeatureSources` task, and reads the generated `Features.Login` constant. The internal
  `kornichon.kmp-library` convention extension was renamed from `kornichon` to `kornichonLibrary`
  so it does not clash with the published plugin's `kornichon` extension. The default Android
  namespace is now derived from the Gradle project path, so the sample no longer needs an
  `androidNamespace` override.
- `kornichon-compose`: `ComposeScenarioRunner.run` now returns a `TestResult` and delivers the
  scenario results through an `onResults` callback. On wasmJs `runComposeUiTest` is asynchronous,
  so the previous synchronous `List<ScenarioResult>` return value was produced before the scenarios
  had run (every scenario was reported as `PASSED`). Return the `TestResult` from the test function
  and assert inside the callback. `kornichon-compose` now depends on `kotlinx-coroutines-test`
  1.11.0 so the per-scenario `TestResult`s can be chained on wasmJs.
- `kornichon-intellij`: bumped the plugin version to `0.2.1`. The module now reads `pluginVersion`
  from its own `gradle.properties` explicitly, because the IntelliJ Platform Gradle Plugin resolves
  the property from the root project and otherwise left the version at the default.
- CI: GitHub Actions in `ci.yml`, `publish.yml` and `sonar.yml` are pinned to full commit SHAs
  instead of mutable version tags.
- `kornichon-gradle-plugin`: applies `com.gradle.plugin-publish` and declares the Gradle Plugin
  Portal metadata (`website`, `vcsUrl`, `tags`) so the plugin can be published with
  `publishPlugins`.
- Docs: the README now leads with Gherkin BDD testing for Kotlin Multiplatform, adds an AI-agent
  workflow, a FAQ and a longer set of examples. Publishing, repository layout, formatting and build
  tooling docs moved to `RELEASING.md` and `CONTRIBUTING.md`. Maven POM descriptions now mention
  Gherkin/Cucumber-style BDD testing for Kotlin Multiplatform.
- Docs: the README now documents the IntelliJ plugin (syntax highlighting, step navigation,
  completion and unresolved-step warnings) and links to the JetBrains Marketplace.

### Added

- `kornichon-expressions`: full English Gherkin support: `Rule`, `Background` descriptions, the
  `Example` alias, `Scenario Template`/`Scenarios` aliases, multiple `Examples` blocks with names
  and tags, tags on features/rules/scenarios/outlines/examples, descriptions on all containers,
  `*` steps, doc strings (with media type and indentation stripping), data tables (with `\|`, `\\`
  and `\n` escapes), line numbers on every node, and strict line-numbered `GherkinParseException`
  errors.
- `kornichon-core`: `ScenarioRunner` runs rules in declaration order, prepends feature and rule
  backgrounds, inherits tags from the feature, rule, outline and examples block, expands every
  `Examples` block, and substitutes placeholders in step text, doc strings, data tables and outline
  names. `StepContext` and the `GivenWithContext`/`WhenWithContext`/`ThenWithContext`/
  `AndWithContext`/`ButWithContext` DSL helpers expose doc strings and data tables to step bodies;
  `StepResult.argument` exposes them to reporters. `ConsoleReporter` prints rule headers and step
  arguments, and `DryRunReporter` expands outlines and rules.
- `kornichon-intellij`: syntax highlighting for `Rule:`, `Example:`, `*` steps and doc strings.
- `kornichon-gradle-plugin`: Gradle plugin `org.audux.kornichon` that embeds every `*.feature` file
  under `src/commonTest/resources/features` as a Kotlin string constant (`Features.Login`) and adds
  the generated source to the `commonTest` source set. It escapes Gherkin docstrings (`"""`) and
  `$` interpolation, sorts files by relative path for reproducible output, supports subdirectories
  (`auth/reset-password.feature` becomes `Features.AuthResetPassword`) and splits very large files
  into multiple string literals. The `kornichon { }` extension configures `featuresDir`,
  `packageName` and `objectName`.
- `kornichon-core`: Cucumber-style `ConsoleReporter` and per-step results (`StepResult`,
  `StepStatus`, `ScenarioResult.steps`, `ScenarioResult.tags`). `ConsoleReporter` implements
  `StreamingReporter`, so scenarios and steps are printed as they run. `ScenarioRunner.run` and
  `ComposeScenarioRunner.run` accept an optional `Reporter`; the sample uses `ConsoleReporter` and
  the `kornichon.kmp-library` convention plugin enables `testLogging.showStandardStreams` so the
  report appears in Gradle's console output.
- Build: Gradle dependency verification via `gradle/verification-metadata.xml` (SHA-256 checksums
  for all resolved dependencies, including the Linux and macOS CI artifacts), so tampered or
  unexpected artifacts fail the build.
- Build: ktfmt formatting via the `kornichon.ktfmt` convention plugin (`./gradlew ktfmtFormat` /
  `ktfmtCheck`), with `.editorconfig` aligned to the KotlinLang style. `ktfmtCheck` runs as part
  of `check`.
- Build: SonarQube analysis via the `kornichon.sonar` convention plugin and
  `sonar-project.properties` (`./gradlew sonar`), plus a `sonar.yml` CI workflow.
- `kornichon-intellij`: IntelliJ Platform plugin (JVM-only, not published) that adds Gherkin
  syntax highlighting for `*.feature` files, navigation from a step to its declaration in a
  `steps { }` block, a gutter icon on resolved steps, completion of declared step expressions,
  and a warning on a step with no matching declaration. Reuses `kornichon-expressions` for step
  matching.
- `kornichon-expressions`: Cucumber-expression compiler, generic parameter types
  (`{string}`, `{int}`, `{float}`, `{word}`), Gherkin parser and model, snippet generator and
  test-name sanitiser.
- `kornichon-core`: `steps {}` DSL with `Given`/`When`/`Then`/`And`, `StepRegistry`, scenario
  runner, tag filtering and dry-run / undefined-step reporting.
- `kornichon-compose`: adapter that runs each scenario inside `runComposeUiTest` with a fresh
  world.
- `samples/login`: example consumer with user-defined steps and a custom parameter type. Its
  feature lives in a real `src/commonTest/resources/features/login.feature` file (embedded as the
  generated `Features.Login` constant by the Kornichon Gradle plugin) so it can be opened in an IDE
  with the Kornichon plugin.
- Convention plugins `kornichon.kmp-library`, `kornichon.compose-library`,
  `kornichon.publishing` and `kornichon.intellij-plugin`.
- ABI validation (JVM + klib) for all published modules.
- CI (`ci.yml`) and Central Portal publishing (`publish.yml`) workflows.

### Fixed

- Build: suppressed the Robolectric SDK 36/37 Java 21 warnings, the Kotlin `expect`/`actual`
  Beta warnings, and the Node/Yarn `url.parse()` deprecation warning from the build output.
- Build: SonarQube coverage now imports JaCoCo XML reports for `kornichon-expressions`,
  `kornichon-core` and `kornichon-compose`. The `kornichon.kmp-library` convention plugin
  generates the reports and wires them into the `sonar` task, and the Compose UI tests now run on
  the Android host under Robolectric (with the host-test target SDK pinned to 35 for JDK 17).
- Build: use Kotlin 2.3.20 and Compose Multiplatform 1.12.1 instead of Kotlin 2.5.0 and Compose
  Multiplatform 1.13.0 so the project's stdlib metadata version matches the Kotlin plugin bundled
  in Android Studio 2026.1. The IDE reported "Some Kotlin runtime libraries has an unsupported
  binary format" because the 2.5.0 stdlib was newer than the IDE's Kotlin plugin. Pinning
  `languageVersion`/`apiVersion` to 2.3 did not fix this, because the stdlib's metadata version
  comes from the compiler version, not from the language/API pin. Compose Multiplatform 1.13.0 is
  built with Kotlin 2.4.20 (klib ABI 2.4.0), which the Kotlin 2.3.20 compiler cannot consume, so
  the Compose version is pinned to 1.12.1 (built with Kotlin 2.3.20, klib ABI 2.3.0).
- `kornichon-intellij`: the lexer now emits an `EOL` token for every newline and never produces
  zero-length tokens, so the token stream covers the whole buffer. Previously the newline was
  skipped, which broke the platform's incremental lexer and left `*.feature` files without syntax
  highlighting.
- `kornichon-intellij`: "Go to Declaration" on a step now resolves. The step-declaration index is
  keyed on the step *expression* (e.g. `I enter the email {string}`), but resolution queried it
  with the *concrete* step text from the feature file (e.g. `I enter the email "Alice"`), so the
  exact-key lookup never matched and the IDE reported "Cannot find declaration to go to". The
  index now returns all candidate declarations in scope and the reference filters them with the
  expression engine, which is the authoritative matcher shared with the runtime.
- `kornichon-intellij`: "Go to Declaration" on a step now navigates to the declaring string
  literal instead of the whole file. The step-declaration pointer targeted the `PsiFile`, and the
  IDE only navigates to a resolve target that is a real declaration element, so it still reported
  "Cannot find declaration to go to". The pointer now targets the element at the expression offset.
- `kornichon-intellij`: "Go to Declaration" on an **indented** step now resolves. The lexer folds a
  step line's leading indentation into the keyword token, so a step's text is e.g.
  `    And I submit the form`. `KornichonStep.stepText` matched the keyword against the raw text
  (which starts with spaces), failed to recognise it, and returned the whole line including the
  keyword. The step text then never matched the declaration (`I submit the form`), so the IDE
  reported "Cannot find declaration to go to". The keyword is now matched after skipping the
  indentation, and `stepTextOffset` accounts for it.
- `kornichon-intellij`: "Go to Declaration" now finds the reference on a step. `KornichonStep`
  inherited `getReferences()` from `ASTWrapperPsiElement`, which does not query reference
  contributors, so `StepReferenceContributor` was never called and the IDE reported "Cannot find
  declaration to go to" for every step. The gutter icon relies on the same lookup.
- `kornichon-intellij`: step completion now inserts the declared expression with its original
  casing. The index stores lower-cased keys, and completion offered those keys verbatim, so
  accepting a completion for `I have {int} items` inserted `i have {int} items`, which then failed
  to match at runtime (matching is case-sensitive). The original expression is now recovered from
  the declaring file.
- `kornichon-intellij`: step resolution no longer re-scans every declaring file once per index key.
  `findDeclarations` now scans each file exactly once, and compiled expressions are cached, so
  highlighting and the gutter icon stay responsive on large projects.
- `kornichon-intellij`: a step keyword is now recognised when followed by a tab or the end of the
  line, not only by a space, and a word that merely starts with a keyword (e.g. `Android`) is no
  longer treated as a step.
- Build: `settings.gradle.kts` reads the Foojay and IntelliJ Platform versions from
  `gradle/libs.versions.toml` through a helper that fails with an actionable message when a key is
  missing, instead of an opaque `NoSuchElementException`.

[Unreleased]: https://github.com/audux/kornichon/compare/v0.3.0...HEAD
[0.3.0]: https://github.com/audux/kornichon/releases/tag/v0.3.0
