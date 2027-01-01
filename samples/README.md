# Kornichon samples

This directory contains example consumers of the published Kornichon modules. Samples are **not
published**; they exist to show how a real app wires up the Gradle plugin, the Compose adapter, the
scenario runner and the screenshot support.

| Sample | Module path | What it demonstrates |
|---|---|---|
| [`login/`](login/) | `:samples:login` | A Compose login screen driven by user-defined steps, a real `*.feature` file, a user-defined parameter type, and feature-level screenshot tests on every target. |

The sample deliberately keeps all domain code (the login screen, the step phrases, the `{user}`
parameter type and the in-memory user fixtures) inside `samples/`. The published modules contain no
domain-specific code.

## Layout

```
samples/login/
├── build.gradle.kts
└── src/
    ├── commonMain/kotlin/.../LoginScreen.kt          # the Compose UI under test
    ├── commonTest/
    │   ├── kotlin/.../LoginSteps.kt                  # user-defined steps + {user} parameter type
    │   ├── kotlin/.../LoginFeatureTest.kt            # runs the feature through ComposeScenarioRunner
    │   ├── kotlin/.../LoginFeatureParsingTest.kt     # pure-logic tests, run on every target
    │   ├── kotlin/.../Fixtures.kt                    # in-memory user directory
    │   ├── kotlin/.../SampleComposeTestBase.kt       # expect base class for the Compose tests
    │   └── resources/
    │       ├── features/login.feature                # the real Gherkin feature
    │       └── screenshots/<platform>/signing-in.png # golden screenshots
    ├── androidHostTest/...                           # Robolectric actual for SampleComposeTestBase
    ├── androidDeviceTest/...                         # device actual for SampleComposeTestBase
    ├── iosTest/...                                   # iOS actual for SampleComposeTestBase
    └── wasmJsTest/...                                # wasmJs actual for SampleComposeTestBase
```

## Build and run tasks

All commands are run from the repository root with the wrapper (`./gradlew`). The sample is a
normal root subproject, so the module path is `:samples:login`.

| Purpose | Command |
|---|---|
| Build the sample (all targets available on this OS) | `./gradlew :samples:login:build` |
| Run every test target available on this OS | `./gradlew :samples:login:allTests` |
| Android host tests (Robolectric, fastest loop) | `./gradlew :samples:login:testAndroidHostTest` |
| iOS simulator tests (macOS only) | `./gradlew :samples:login:iosSimulatorArm64Test` |
| Wasm browser tests (Karma + headless Chrome) | `./gradlew :samples:login:wasmJsBrowserTest` |
| Android device tests (emulator or device + `adb`) | `./gradlew :samples:login:connectedAndroidDeviceTest` |
| Update host golden screenshots | `./gradlew :samples:login:updateScreenshots` |
| Update Android device golden screenshots | `./gradlew :samples:login:updateDeviceScreenshots` |
| Force a test task to run again (Gradle skips up-to-date tasks) | `./gradlew :samples:login:testAndroidHostTest --rerun` |
| Check formatting | `./gradlew :samples:login:ktfmtCheck` |
| Format the sample | `./gradlew :samples:login:ktfmtFormat` |

The sample also gets the tasks registered by the `org.audux.kornichon` Gradle plugin:

| Task | What it does |
|---|---|
| `generateFeatureSources` | Embeds `src/commonTest/resources/features/*.feature` as the generated `Features` object. Wired into `commonTest`, so it runs automatically before compilation. |
| `generateScreenshotConfig` | Generates the `Screenshots` object (`DIRECTORY`, `OUTPUT_DIRECTORY`, `UPDATE`, `TAG`). Wired into `commonTest`. |
| `generateKarmaScreenshotConfig` | Generates the Karma middleware that lets wasmJs tests read goldens and write diagnostics over HTTP. Wired into `wasmJsBrowserTest`. |
| `pushScreenshotsToDevice` | Pushes the host goldens to a connected Android device. Runs before `connectedAndroidDeviceTest`. |
| `pullScreenshotsFromDevice` | Pulls diagnostic output (and updated goldens when updating) from the device. Runs after `connectedAndroidDeviceTest`. |
| `updateScreenshots` | Runs `allTests` with screenshot updates enabled. |
| `updateDeviceScreenshots` | Runs `connectedAndroidDeviceTest` with screenshot updates enabled and pulls the goldens back. |

Useful properties:

- `-Pkornichon.screenshots.update=true` — enable screenshot updates without using the
  `updateScreenshots` task.
- `-Pkornichon.deviceSerial=<serial>` — target a specific Android device when more than one is
  connected.

### Running against published artifacts

By default the sample depends on the sibling projects (`:kornichon-compose`, `:kornichon-core`,
`:kornichon-expressions`). To verify the published artifacts instead, publish them locally and
substitute the modules:

```bash
./gradlew publishToMavenLocal
./gradlew -Pkornichon.sample.useMavenLocal=true :samples:login:allTests
```

`kornichon.sample.useMavenLocal=true` adds `mavenLocal()` to the repositories and rewrites the
project dependencies to `org.audux.kornichon:kornichon-*:$VERSION_NAME`. CI runs this after
`publishToMavenLocal`.

## How the tests work

The sample has two kinds of tests, both in `commonTest` so they run on every target:

1. **Pure-logic tests** (`LoginFeatureParsingTest`) parse the embedded feature and check the
   fixtures. They have no UI dependency and run on every target, including the Android host.
2. **The feature test** (`LoginFeatureTest`) drives the Compose UI through
   `ComposeScenarioRunner`.

### The feature file

`src/commonTest/resources/features/login.feature` is a real Gherkin file. KMP test resources are
not readable on Native or Wasm, so the `org.audux.kornichon` Gradle plugin embeds it as the
generated `Features.Login` constant in `org.audux.kornichon.samples.login`. Edit the `.feature`
file, never the generated source.

The feature exercises the parser and runner features the sample wants to show:

- a `Background` that launches the screen,
- two top-level scenarios (`@happy`, `@sad`),
- a `Rule` with a scenario that reads a doc string and a data table,
- a `Scenario Outline` with two `Examples` blocks (`@known`, `@other`),
- the `@screenshot` tag on the feature.

`LoginFeatureTest` parses `Features.Login`, builds a `ComposeScenarioRunner` with `loginSteps` and a
`ScreenshotConfig`, and calls `runOrThrow`, which throws an `AssertionError` listing every failed or
undefined scenario. The `ConsoleReporter` prints the Cucumber-style report to the process's real
standard output on the JVM and Android host tests, so it appears in the Gradle console even when
Gradle captures `System.out`.

### The steps

`LoginSteps.kt` defines the sample's glue with `composeSteps { ... }`:

- `Given("the login screen is shown")` calls `composeTest.setContent { LoginScreen(...) }`.
- `When`/`Then` steps use Compose UI Test matchers (`onNodeWithTag`, `performTextInput`,
  `performClick`, `assertTextEquals`).
- `AndWithContext` steps read the doc string and data table from `context.argument`.
- `parameterType("user", "[a-z]+@example\\.com") { Fixtures.user(it) }` registers a user-defined
  parameter type. It is resolved after all glue is loaded, so registration order does not matter.

### Targets and test bases

`SampleComposeTestBase` is an `expect abstract class` with an `actual` per test target:

| Source set | Actual | Runner |
|---|---|---|
| `androidHostTest` | `SampleComposeTestBase.android.kt` | Robolectric via `KornichonRobolectricTestRunner` |
| `androidDeviceTest` | `SampleComposeTestBase.androidDevice.kt` | Instrumented test on a device/emulator |
| `iosTest` | `SampleComposeTestBase.ios.kt` | Native iOS simulator test |
| `wasmJsTest` | `SampleComposeTestBase.wasmJs.kt` | Karma + headless Chrome |

The sample has its own copy of `KornichonRobolectricTestRunner` because it does not depend on
`kornichon-compose`'s test sources. The runner filters Robolectric's SDK 36/37 Java 21 warnings.

`ComposeScenarioRunner.runOrThrow` returns a `TestResult`. On wasmJs `runComposeUiTest` is
asynchronous, so the test function must return the `TestResult`; do not wrap it in `runTest` or
another `TestResult`-returning function. On JVM and Native the scenarios run synchronously before
`runOrThrow` returns.

### Platform notes

- **Android host:** runs under Robolectric with Android resources enabled. The convention plugin
  pins the host-test target SDK to 35 because Robolectric 4.18 needs Java 21 for SDK 37 while the
  build runs on JDK 17.
- **iOS:** requires macOS with Xcode. On Linux the iOS targets are skipped silently, so a green
  Linux build says nothing about iOS.
- **wasmJs:** requires Chrome or Chromium for Karma. The Compose convention plugin adds an
  executable wasmJs binary so the Skiko runtime is bundled by webpack.
- **Android device:** requires an emulator or device and `adb` on the `PATH`. The convention plugin
  sets `sourceSetTreeName = "test"` so `androidDeviceTest` can see `commonTest`.

## How the screenshot tests work

Screenshots are **feature-level and opt-in**. The feature carries the `@screenshot` tag (the
configured `screenshotTag`), and `LoginFeatureTest` passes a `ScreenshotConfig` to
`ComposeScenarioRunner`. The runner captures the root of the last executed scenario after
`mainClock.advanceTimeBy(1_000)` and `waitForIdle()`.

Goldens live in `src/commonTest/resources/screenshots/<platform>/`:

```
screenshots/
├── androidDevice/signing-in.png
├── androidHost/signing-in.png
├── ios/signing-in.png
└── wasmJs/signing-in.png
```

The file name is the sanitised feature name (`Signing in` → `signing-in.png`). The platform
subdirectory is chosen by `screenshotPlatform()`: `androidHost` under Robolectric, `androidDevice`
on a real device, `ios` on iOS and `wasmJs` in the browser.

### Comparison and diagnostics

- If the scenario passed, the captured image is compared with the golden.
- If the scenario failed, the image is written to `<outputDirectory>/failures/<platform>/`.
- On a mismatch, the actual and diff images are written to `<outputDirectory>/actual/` and
  `<outputDirectory>/diff/`, and the test fails with the paths. The output directory is
  `build/screenshots` by default.
- `ScreenshotConfig` exposes `maxChannelDelta` (default `2`) and `maxDifferentPixelRatio` (default
  `0.0`). The sample sets `maxChannelDelta = 40` and `maxDifferentPixelRatio = 0.001` because device
  rendering can differ slightly between runs (for example a fading button ripple).

### Updating goldens

```bash
# Host targets: Android host (Robolectric), iOS simulator and wasmJs
./gradlew :samples:login:updateScreenshots

# Android device
./gradlew :samples:login:updateDeviceScreenshots
```

`updateScreenshots` runs `allTests` with `Screenshots.UPDATE = true`, so each host target overwrites
its own golden. `updateDeviceScreenshots` runs `connectedAndroidDeviceTest` with updates enabled and
pulls the goldens written on the device back into `src/commonTest/resources/screenshots/androidDevice/`.

### How each target moves screenshot files

- **Host targets (Android host, iOS):** read and write the golden and output directories directly.
- **wasmJs:** the browser cannot access the filesystem. `generateKarmaScreenshotConfig` generates a
  Karma middleware that serves goldens from `/kornichon-screenshots/` and accepts diagnostic writes
  under `/kornichon-screenshots-output/`. The plugin points `wasmJsBrowserTest` at the generated
  config directory.
- **Android device:** the test APK cannot see the host filesystem. `pushScreenshotsToDevice` copies
  the goldens to `/sdcard/Android/media/<applicationId>/kornichon-screenshots/golden` before the
  test, and `pullScreenshotsFromDevice` copies the output (and updated goldens when updating) back
  afterwards. The device transport uses `getExternalMediaDirs()` because that directory survives the
  test APK being uninstalled. The root `gradle.properties` sets
  `android.injected.androidTest.leaveApksInstalledAfterRun=true` so the pull task can read the
  goldens after the test.

## CI

`.github/workflows/ci.yml` runs the sample on every platform:

- **Linux:** `./gradlew build` (includes `:samples:login:allTests` for JVM/Android host/Wasm) and
  the `useMavenLocal` run against published artifacts.
- **macOS:** `:samples:login:iosSimulatorArm64Test`.
- **Android device:** `:samples:login:connectedAndroidDeviceTest` on an API 35 emulator.

## Gotchas

- **Edit the `.feature` file, not the generated `Features` object.** The generated source lives
  under `build/generated/kornichon/`.
- **Gradle skips up-to-date test tasks.** Use `--rerun` to force a test task to run again without
  recompiling everything.
- **Screenshots are per feature, not per scenario.** Only the last executed scenario is captured.
- **Device screenshots need `adb` and a connected device.** Use `-Pkornichon.deviceSerial=<serial>`
  when more than one device is attached.
- **wasmJs screenshots need the generated Karma middleware.** Don't remove the
  `generateKarmaScreenshotConfig` wiring from the plugin.
- **iOS is skipped silently on Linux.** Verify iOS changes on macOS.
