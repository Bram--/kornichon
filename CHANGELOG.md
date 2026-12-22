# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Changed

- `kornichon-intellij`: bumped the plugin version to `0.2.0`. The module now reads `pluginVersion`
  from its own `gradle.properties` explicitly, because the IntelliJ Platform Gradle Plugin resolves
  the property from the root project and otherwise left the version at the default.

### Added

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
  feature lives in a real `src/commonTest/resources/features/login.feature` file (embedded as a
  generated Kotlin constant at build time) so it can be opened in an IDE with the Kornichon plugin.
- Convention plugins `kornichon.kmp-library`, `kornichon.compose-library`,
  `kornichon.publishing` and `kornichon.intellij-plugin`.
- ABI validation (JVM + klib) for all published modules.
- CI (`ci.yml`) and Central Portal publishing (`publish.yml`) workflows.

### Fixed

- Build: pin the Kotlin `languageVersion` and `apiVersion` to 2.3 in the convention plugins. The
  IDE (Android Studio) bundles an older Kotlin compiler than the one this build uses; without the
  pin it read the newer stdlib and reported "Some Kotlin runtime libraries has an unsupported
  binary format", which `allWarningsAsErrors` then turned into a build failure.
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
