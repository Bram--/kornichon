# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- `kornichon-expressions`: Cucumber-expression compiler, generic parameter types
  (`{string}`, `{int}`, `{float}`, `{word}`), Gherkin parser and model, snippet generator and
  test-name sanitiser.
- `kornichon-core`: `steps {}` DSL with `Given`/`When`/`Then`/`And`, `StepRegistry`, scenario
  runner, tag filtering and dry-run / undefined-step reporting.
- `kornichon-compose`: adapter that runs each scenario inside `runComposeUiTest` with a fresh
  world.
- `samples/login`: example consumer with user-defined steps and a custom parameter type.
- Convention plugins `kornichon.kmp-library`, `kornichon.compose-library` and
  `kornichon.publishing`.
- ABI validation (JVM + klib) for all published modules.
- CI (`ci.yml`) and Central Portal publishing (`publish.yml`) workflows.
