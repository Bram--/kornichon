# Contributing to Kornichon

Thanks for your interest in Kornichon. This guide covers the essentials; see
[AGENTS.md](AGENTS.md) for the full set of rules that both humans and AI agents follow.

## Prerequisites

- JDK 17 (the Gradle toolchain will provision it if missing)
- Android SDK via `ANDROID_HOME` or `local.properties` (`sdk.dir=…`). Never commit
  `local.properties`.
- **macOS with Xcode** for anything iOS. On Linux, iOS targets are silently skipped.
- Chrome or Chromium for Wasm browser tests (Karma, headless)
- An emulator or device for Android device tests

## Getting started

```sh
./gradlew build          # build everything available on this OS
./gradlew allTests       # run tests on every target
./gradlew -p kornichon-gradle-plugin build  # build and test the Gradle plugin
```

Prefer module-scoped tasks while iterating, e.g. `./gradlew :kornichon-core:jvmTest`.

## Repository layout

| Path | Purpose |
|---|---|
| `build-logic/convention/` | Convention plugins: `kornichon.kmp-library`, `kornichon.compose-library`, `kornichon.publishing`, `kornichon.intellij-plugin`, `kornichon.ktfmt`, `kornichon.sonar` |
| `kornichon-expressions/` | Cucumber expressions, parameter types, Gherkin parser/model, snippets, test-name sanitiser |
| `kornichon-core/` | `steps {}` DSL, `StepRegistry`, runner, tag filtering, dry-run, console reporter |
| `kornichon-compose/` | Runs scenarios inside `runComposeUiTest` |
| `kornichon-gradle-plugin/` | Gradle plugin `org.audux.kornichon` that embeds `*.feature` files as Kotlin constants and wires them into `commonTest`. Included build, not a root subproject. |
| `kornichon-intellij/` | JVM-only IntelliJ Platform plugin (syntax highlighting, step navigation, gutter icon, completion, unresolved-step warning). **Not published.** |
| `samples/login/` | Example consumer with user-defined steps. Not published. |
| `*/api/` | Committed ABI dumps. Don't hand-edit. |
| `kotlin-js-store/` | Yarn lock file(s) for Wasm tests. Commit; don't delete. |
| `.editorconfig` | IDE formatting aligned with ktfmt's KotlinLang style |
| `sonar-project.properties` | SonarQube/SonarCloud analysis configuration |
| `.github/workflows/` | `ci.yml` (PRs), `publish.yml` (tags, macOS only), `sonar.yml` (SonarQube analysis) |

## Golden rules

1. **No domain-specific code in published modules.** No step phrases ("login", "user",
   "screen"), no domain parameter types. Built-in parameter types are only `{string}`, `{int}`,
   `{float}` and `{word}`. Domain examples belong in `samples/` only.
2. **Dependency direction:** `kornichon-expressions` ← `kornichon-core` ← `kornichon-compose`.
   Never the reverse, and never `core` → Compose.
3. **`kornichon-expressions` has zero third-party dependencies** (stdlib only).
4. **All build configuration lives in `build-logic/` convention plugins.** Module build files
   only apply plugins, declare dependencies and set module-specific values.
5. **All versions live in `gradle/libs.versions.toml`.** No versions in build scripts.
6. **Never publish to Maven Central** from a local machine. `publishToMavenLocal` is fine.
7. **Never commit secrets.**
8. **Public API changes are deliberate.** All published modules use `explicitApi()`. Only
   regenerate API dumps when you intend to change the API, and call it out in your PR.
9. **No reflection and no JVM-only APIs in `commonMain`/`commonTest`.** No `runBlocking` in
   common code.

## Testing

- Every behaviour change comes with a test in `commonTest` that runs on **all** targets of that
  module.
- A target that executes zero tests counts as a failure, not a pass.
- Tests in published modules use neutral phrases only; login flows belong in `samples/`.

## Formatting and analysis

```sh
./gradlew ktfmtFormat   # format all Kotlin sources
./gradlew ktfmtCheck    # verify formatting (also runs as part of `check`)
./gradlew sonar         # run SonarQube analysis (needs SONAR_TOKEN)
```

## Build tooling

| Component | Version | Notes |
|---|---|---|
| vanniktech maven publish | 0.37.0 | Central Portal publishing |
| binary-compatibility-validator | 0.18.2 | JVM + klib ABI dumps |

## Commits and pull requests

- Conventional Commits: `feat(core): …`, `fix(expressions): …`, `build: …`, `docs: …`.
- One logical change per commit. Don't mix refactors with behaviour changes.
- Keep PR descriptions explicit about public API changes, new dependencies (justify each one)
  and the platforms that were verified.

## Releasing

See [RELEASING.md](RELEASING.md) for the Central Portal setup, credentials and publishing steps.
Formatting and analysis commands are listed above.

## Before you say "done"

1. `./gradlew build allTests` passes. State which OS you ran it on and which targets ran.
2. `./gradlew -p kornichon-gradle-plugin build` passes. The plugin is an included build, so the
   root `build` does not run its tests.
3. The ABI check passes. If dumps changed, list the API changes.
4. If you touched publishing or module structure: `publishToMavenLocal` and the sample in
   `useMavenLocal` mode both pass.
5. `git status` shows no build outputs or IDE files.
6. `CHANGELOG.md` has an entry under `## [Unreleased]` for user-visible changes.
7. `AGENTS.md` is still accurate.
