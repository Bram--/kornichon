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
```

Prefer module-scoped tasks while iterating, e.g. `./gradlew :kornichon-core:jvmTest`.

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

## Commits and pull requests

- Conventional Commits: `feat(core): …`, `fix(expressions): …`, `build: …`, `docs: …`.
- One logical change per commit. Don't mix refactors with behaviour changes.
- Keep PR descriptions explicit about public API changes, new dependencies (justify each one)
  and the platforms that were verified.

## Before you say "done"

1. `./gradlew build allTests` passes. State which OS you ran it on and which targets ran.
2. The ABI check passes. If dumps changed, list the API changes.
3. If you touched publishing or module structure: `publishToMavenLocal` and the sample in
   `useMavenLocal` mode both pass.
4. `git status` shows no build outputs or IDE files.
5. `CHANGELOG.md` has an entry under `## [Unreleased]` for user-visible changes.
6. `AGENTS.md` is still accurate.
