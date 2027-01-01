# Kornichon: Gherkin BDD testing for Kotlin Multiplatform

[![SonarCloud Quality Gate](https://sonarcloud.io/api/project_badges/measure?project=audux-ltd_kornichon&metric=alert_status)](https://sonarcloud.io/summary/new_code?id=audux-ltd_kornichon)
[![CI](https://github.com/Bram--/kornichon/actions/workflows/ci.yml/badge.svg)](https://github.com/Bram--/kornichon/actions/workflows/ci.yml)
[![Maven Central](https://img.shields.io/maven-central/v/org.audux.kornichon/kornichon-core.svg?label=maven%20central)](https://central.sonatype.com/artifact/org.audux.kornichon/kornichon-core)

**Small gherkins for Kotlin Multiplatform.**

Kornichon is a lightweight, Cucumber-style BDD testing library for Kotlin Multiplatform (KMP).
Write Gherkin `.feature` files in plain English, implement the steps in Kotlin, and run them on
Android, iOS, WebAssembly and the JVM. An optional adapter runs the same scenarios as
Compose Multiplatform UI tests.

**You write your own steps.** Kornichon ships no domain-specific steps, phrases or parameter types.

[Working with AI agents](#bdd-for-ai-coding-agents) ·
[Features](#features) ·
[Installation](#installation) ·
[IntelliJ plugin](#intellij-plugin) ·
[Examples](#examples) ·
[Supported targets](#supported-targets)

## BDD for AI coding agents

AI agents write code faster than most people can review it. The hard part is knowing **what** was
built and **how** it was done. Kornichon gives you a short, readable place to check each:

| Question | Where to look |
|---|---|
| What should the app do? | The `.feature` file, in plain English |
| How is that checked? | The step definitions, in a few lines of Kotlin |
| Does it work? | The scenario results, step by step |

The feature file describes the behaviour:

```gherkin
Feature: Counter
  Scenario: Add two numbers
    Given the counter starts at 1
    When I add 2
    Then the counter is 3
```

The step definitions show exactly what each sentence does:

```kotlin
val counterSteps = steps<CounterWorld> {
    Given("the counter starts at {int}") { start: Int -> count = start }
    When("I add {int}") { amount: Int -> count += amount }
    Then("the counter is {int}") { expected: Int ->
        check(count == expected) { "Expected $expected but was $count" }
    }
}
```

## Features

- **Gherkin parser:** `Feature`, `Rule`, `Background`, `Scenario` (and `Example`),
  `Scenario Outline` (and `Scenario Template`) with one or more `Examples` (or `Scenarios`)
  blocks, tags on features, rules, scenarios, outlines and examples, descriptions,
  `Given`/`When`/`Then`/`And`/`But`/`*` steps, doc strings, data tables, comments and blank
  lines. English keywords only; parsing is strict and reports the line number of invalid input.
- **Cucumber-style expressions:** built-in `{string}`, `{int}`, `{float}` and `{word}`, plus custom
  parameter types, inline regexes, optional groups and alternatives.
- **Kotlin step definition DSL:** `steps {}` and `composeSteps {}` with typed arguments and a world
  receiver.
- **Compose UI testing:** `ComposeScenarioRunner` runs each scenario inside `runComposeUiTest`
  with a fresh `ComposeWorld`.
- **Isolated scenarios:** a fresh world per scenario, so state never leaks.
- **Tag filtering:** `@smoke and not @slow`, with `and`, `or`, `not` and parentheses.
- **Dry runs and snippets:** find undefined steps and generate the code for them.
- **Readable reports:** Cucumber-style console output, plus an API for custom reporters.
- **Gradle plugin:** embeds `*.feature` files as Kotlin constants for Kotlin Multiplatform tests.
- **IntelliJ plugin:** syntax highlighting, step navigation, completion and unresolved-step
  warnings for `.feature` files. See [IntelliJ plugin](#intellij-plugin).
- **Multiplatform:** Android, iOS, wasmJs and JVM. See [supported targets](#supported-targets).

## Installation

Add Kornichon to your common test source set:

```kotlin
kotlin {
    sourceSets {
        commonTest.dependencies {
            // The engine: expressions, Gherkin parser, step registry and runner.
            implementation("org.audux.kornichon:kornichon-core:0.2.3")

            // Optional: run scenarios as Compose UI tests.
            implementation("org.audux.kornichon:kornichon-compose:0.2.3")
        }
    }
}
```

> **Note:** `kornichon-compose` supports Android, iOS and wasmJs, but not Compose Desktop (JVM).
> If your project has a `jvm()` target, add it to the supported targets' test source sets
> instead of `commonTest`.

The current release is `0.2.3`; see
[Maven Central](https://central.sonatype.com/artifact/org.audux.kornichon/kornichon-core) for the
latest version. In a JVM-only or Android-only project, use `testImplementation` instead.

To use the expression compiler and Gherkin parser on their own, depend on
`org.audux.kornichon:kornichon-expressions`. `kornichon-core` exposes
`kornichon-expressions` transitively, so `GherkinParser` and `ExpressionCompiler` are available
with just `kornichon-core`.

### Feature files with the Gradle plugin

Kotlin Multiplatform test resources are not readable on Native or Wasm, so Kornichon ships a small
Gradle plugin that embeds each `*.feature` file as a Kotlin string constant. Apply it alongside the
Kotlin Multiplatform plugin:

```kotlin
plugins {
    kotlin("multiplatform")
    id("org.audux.kornichon") version "0.2.3"
}

// Optional: the default package is org.audux.kornichon.generated.
kornichon {
    packageName = "com.example.features"
}
```

Every `*.feature` file under `src/commonTest/resources/features` is then available as a constant on
the generated object. For example, `login.feature` becomes `Features.Login` and
`auth/reset-password.feature` becomes `Features.AuthResetPassword`. The plugin adds the generated
source to the `commonTest` source set and wires the task dependency, so you only need to write the
feature file and the step definitions.

The defaults are `featuresDir = src/commonTest/resources/features`,
`packageName = org.audux.kornichon.generated` and `objectName = Features`. All three can be
overridden in the `kornichon { }` block.

The plugin requires the Kotlin Multiplatform plugin. In a multi-module build where the Kotlin plugin
is declared in the root project with `apply false`, declare `id("org.audux.kornichon")` there with
`apply false` too, so both plugins share the same classloader.

### Screenshot testing

`kornichon-compose` can capture the Compose UI at the end of a feature and compare it with a golden
PNG. A feature opts in by carrying the `@screenshot` tag (configurable with `screenshotTag`):

```gherkin
@screenshot
Feature: Signing in
  ...
```

Pass a `ScreenshotConfig` to `ComposeScenarioRunner`:

```kotlin
val runner = ComposeScenarioRunner(
    loginSteps,
    ScreenshotConfig(
        directory = Screenshots.DIRECTORY,
        outputDirectory = Screenshots.OUTPUT_DIRECTORY,
        update = Screenshots.UPDATE,
        tag = Screenshots.TAG,
    ),
)
```

The `Screenshots` object is generated by the Gradle plugin. The runner captures the root of the
last executed scenario after the UI is idle. If the scenario passed, the image is compared with
`<directory>/<platform>/<feature-name>.png`; if it failed, the image is written to
`<outputDirectory>/failures/<platform>/`. On a mismatch the actual and diff images are written to
`<outputDirectory>/actual/` and `<outputDirectory>/diff/`, and the test fails with the paths.

The platform subdirectory is `androidHost` under Robolectric, `androidDevice` on a real Android
device, `ios` on iOS and `wasmJs` in the browser. Host targets read and write the directories
directly. wasmJs uses a Karma middleware generated by the Gradle plugin, and Android device tests
sync the directories over `adb` with `pushScreenshotsToDevice` and `pullScreenshotsFromDevice`.

Update the goldens with:

```bash
./gradlew updateScreenshots
./gradlew updateDeviceScreenshots
```

`updateScreenshots` runs `allTests` and updates the host goldens. `updateDeviceScreenshots` runs
`connectedAndroidDeviceTest` and pulls the goldens written on the device. Use
`-Pkornichon.deviceSerial=<serial>` to target a specific device. The plugin extension also exposes
`screenshotsDir`, `screenshotOutputDir`, `screenshotTag`, `deviceTestApplicationId`,
`adbExecutable` and `deviceSerial`.

`ScreenshotConfig` also exposes `maxChannelDelta` (default `2`) and `maxDifferentPixelRatio`
(default `0.0`) for tolerating small rendering differences, and a `transport` for custom storage.

## IntelliJ plugin

The `kornichon-intellij` module is a JVM-only IntelliJ Platform plugin that adds IDE support for
Kornichon feature files. It is a developer tool and is not published to Maven Central.

- **Syntax highlighting** for `*.feature` files: feature/scenario keywords, step keywords, step
  text, tags, comments and example tables, with a configurable colour scheme.
- **Go to Declaration** from a step to the `Given`/`When`/`Then`/`And`/`But` string literal in its
  `steps { }` block, plus a gutter icon on resolved steps.
- **Completion** of the step expressions declared in the project.
- **Unresolved-step warning** on a step that matches no declaration, mirroring the runtime dry-run
  report.

The plugin reuses `kornichon-expressions` for step matching, so the IDE and the runtime agree on
which step text matches which expression. Step expressions must be string literals for the plugin to
index them.

Install it from the [JetBrains Marketplace](https://plugins.jetbrains.com/search?search=Kornichon)
(search for "Kornichon", plugin ID `org.audux.kornichon.ide`), or build it from source with
`./gradlew :kornichon-intellij:buildPlugin`.

## Working with AI agents

### A workflow for agents

1. **Agree on the behaviour.** Ask the agent to write or update the `.feature` file first, and
   review it before any code is written.
2. **Find the gaps.** `DryRunReporter` lists undefined steps and generates a `steps {}` snippet.
3. **Implement.** The agent writes the step definitions and the feature code.
4. **Verify.** Run the scenarios, then review the step definitions, especially the `Then` steps.

A passing scenario is only as trustworthy as its steps. An empty `Then` body always passes, so
check that each one makes a real assertion.

### Instructions for your `AGENTS.md`

```markdown
- Describe new behaviour in a `.feature` file before implementing it.
- Reuse existing step definitions before adding new ones.
- Every `Then` step must assert an observable result. Never leave a step body empty.
- Do not edit or delete a scenario to make a test pass without asking first.
- Run the scenarios and report any failed or undefined steps.
```

## Examples

The runnable [`samples/login`](samples/README.md) module shows a complete Compose Multiplatform
consumer: a real `*.feature` file, user-defined steps and parameter types, and screenshot tests on
Android host, Android device, iOS and wasmJs. See [`samples/README.md`](samples/README.md) for its
build and test tasks.

### Feature file syntax

Kornichon supports the English Gherkin syntax: `Feature`, `Rule`, `Background`, `Scenario` (and
`Example`), `Scenario Outline` (and `Scenario Template`) with one or more `Examples` (or
`Scenarios`) blocks, tags on features, rules, scenarios, outlines and examples, descriptions,
`Given`/`When`/`Then`/`And`/`But`/`*` steps, doc strings and data tables:

```gherkin
@login
Feature: Signing in
  Users can sign in with an email and password.

  Background:
    Given the login screen is shown

  @smoke @happy
  Scenario: Sign in with valid credentials
    When I enter the email "alice@example.com"
    And I enter the password "wonderland"
    And I submit the form
    Then I see the greeting "Welcome, Alice"

  @slow
  Rule: Sign in as different users
    Scenario Outline: Sign in as <email>
      When I enter the email "<email>"
      And I enter the password "<password>"
      And I submit the form
      Then I see the greeting "<greeting>"
      And I see the profile
        """
        {"email": "<email>"}
        """

      @small
      Examples: small
        | email             | password   | greeting       |
        | alice@example.com | wonderland | Welcome, Alice |

      @large
      Examples: large
        | email           | password | greeting     |
        | bob@example.com | builder  | Welcome, Bob |
```

`Background` steps are prepended to every scenario and outline in their feature or rule, so they
run once per scenario with that scenario's fresh world. Each `Examples` row becomes a scenario
named `Sign in as <email> [alice@example.com, wonderland, Welcome, Alice]`; each row substitutes
`<placeholder>` tokens in the step text, doc strings, data tables and the outline name. The parsed
outline is available on `Feature.outlines` with `examples: List<Examples>`, where each `Examples`
block has its own `name`, `tags`, `headers` and `rows`. Tags are inherited from the feature, rule,
outline and examples block, and `ScenarioResult.tags` contains the effective tags.

Doc strings use `"""` or ``` ``` ``` fences and may declare a media type after the opening fence.
Data tables use `|` rows and support `\|`, `\\` and `\n` escapes. Step bodies can read the attached
argument through `GivenWithContext`/`WhenWithContext`/`ThenWithContext`/`AndWithContext`/
`ButWithContext` (see [Step arguments](#step-arguments)).

Comments start with `#`; blank lines are ignored. Parsing is strict: an unknown or misplaced line
throws `GherkinParseException` with the 1-based line number. Only English keywords are supported;
`# language:` is treated as a comment.

### Step arguments

Use the `*WithContext` DSL helpers when a step needs the doc string or data table attached to it.
The body still receives the world as its receiver; the `StepContext` parameter exposes the
`argument`:

```kotlin
val profileSteps = steps<ProfileWorld> {
    AndWithContext("I see the profile") { context ->
        val json = (context.argument as DocString).content
        profile = parseProfile(json)
    }

    AndWithContext("I have these rows") { context ->
        val table = context.argument as DataTable
        rows = table.body
    }
}
```

`Step.argument` and `StepResult.argument` expose the same `DocString` or `DataTable` for inspection.

### Kotlin BDD tests without Compose

Use `steps {}` and `ScenarioRunner` when the feature does not drive a Compose UI. This works on
JVM, Android, iOS and wasmJs and does not depend on `kornichon-compose`.

```kotlin
class CounterWorld {
    var count: Int = 0
}

val counterSteps = steps<CounterWorld> {
    Given("the counter starts at {int}") { start: Int ->
        count = start
    }

    When("I add {int}") { amount: Int ->
        count += amount
    }

    Then("the counter is {int}") { expected: Int ->
        check(count == expected) { "Expected $expected but was $count" }
    }
}

@Test
fun runsTheCounterFeature() {
    val feature = GherkinParser.parse(
        """
        Feature: Counter
          Scenario: Add two numbers
            Given the counter starts at 1
            When I add 2
            Then the counter is 3
        """.trimIndent(),
    )
    val result = ScenarioRunner(counterSteps) { CounterWorld() }.run(feature)
    assertTrue(result.passed, result.scenarios.toString())
}
```

`ScenarioRunner` freezes the registry in its constructor. The world factory is called once per
scenario, so scenarios never share state.

### Compose Multiplatform UI tests with Gherkin

Put the feature, steps and test in `commonTest` so they run on Android, iOS and wasmJs.

`src/commonTest/resources/features/login.feature`:

```gherkin
@login
Feature: Signing in

  Background:
    Given the login screen is shown

  @happy
  Scenario: Sign in with valid credentials
    When I enter the email "alice@example.com"
    And I enter the password "wonderland"
    And I submit the form
    Then I see the greeting "Welcome, Alice"
```

Kotlin Multiplatform test resources are not readable on Native or Wasm, so the Kornichon Gradle
plugin embeds each `.feature` file as a generated Kotlin constant (`Features.Login`) at build time.
Apply `id("org.audux.kornichon")` as shown in [Installation](#installation); the plugin adds the
generated source to `commonTest`. The `.feature` file stays the single source of truth.

`src/commonTest/kotlin/.../LoginSteps.kt`:

```kotlin
@OptIn(ExperimentalTestApi::class)
val loginSteps = composeSteps {
    Given("the login screen is shown") {
        composeTest.setContent { LoginScreen(onSignIn = ::signIn) }
    }

    When("I enter the email {string}") { email: String ->
        composeTest.onNodeWithTag("email").performTextInput(email)
    }

    When("I enter the password {string}") { password: String ->
        composeTest.onNodeWithTag("password").performTextInput(password)
    }

    When("I submit the form") {
        composeTest.onNodeWithTag("submit").performClick()
    }

    Then("I see the greeting {string}") { greeting: String ->
        composeTest.onNodeWithTag("greeting").assertTextEquals(greeting)
    }
}
```

`src/commonTest/kotlin/.../LoginFeatureTest.kt`:

```kotlin
class LoginFeatureTest : ComposeTestBase() {
    @Test
    fun runsTheLoginFeature(): TestResult {
        val feature = GherkinParser.parse(Features.Login)
        return ComposeScenarioRunner(loginSteps).run(feature) { results ->
            results.forEach { result ->
                assertTrue(
                    result.status == ScenarioStatus.PASSED,
                    "Scenario '${result.name}' was ${result.status} at step '${result.failingStep}'",
                )
            }
        }
    }
}
```

`ComposeTestBase` is a small `expect`/`actual` class you provide in your test sources. On Android
host tests it must run under Robolectric; on every other target it is a plain class:

```kotlin
// src/commonTest/kotlin/.../ComposeTestBase.kt
expect abstract class ComposeTestBase()

// src/androidHostTest/kotlin/.../ComposeTestBase.android.kt
@RunWith(RobolectricTestRunner::class)
actual abstract class ComposeTestBase actual constructor()

// src/androidDeviceTest, src/iosTest, src/wasmJsTest
actual abstract class ComposeTestBase actual constructor()
```

Android host tests need `org.robolectric:robolectric` and
`androidx.compose.ui:ui-test-manifest` on the `androidHostTest` classpath. The sample uses a
`KornichonRobolectricTestRunner` to filter Robolectric's SDK 36/37 Java 21 warnings.

`ComposeScenarioRunner.run` returns a `TestResult` and delivers the results through the
`onResults` callback. On Android and iOS the scenarios run synchronously and the callback runs
before `run` returns. On wasmJs `runComposeUiTest` is asynchronous, so return the `TestResult`
from the test function and assert inside the callback.

### Android Compose UI tests with Robolectric or a device

Put the test in `src/androidHostTest` to run it on the JVM under Robolectric, or in
`src/androidDeviceTest` to run it on an emulator or device. The feature text can be inline or in a
resource file in that source set.

`src/androidHostTest/kotlin/.../AndroidOnlyFeatureTest.kt`:

```kotlin
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class AndroidOnlyFeatureTest {
    @Test
    fun runsOnAndroidHost(): TestResult {
        val feature = GherkinParser.parse(
            """
            Feature: Android only
              Scenario: Uses an Android API
                Given the Android API level is at least 24
                Then the Android label is shown
            """.trimIndent(),
        )
        val steps = composeSteps {
            Given("the Android API level is at least {int}") { level: Int ->
                assertTrue(Build.VERSION.SDK_INT >= level)
            }
            Then("the Android label is shown") {
                composeTest.setContent { Text("Android") }
                composeTest.onNodeWithText("Android").assertExists()
            }
        }
        return ComposeScenarioRunner(steps).run(feature) { results ->
            assertTrue(results.all { it.status == ScenarioStatus.PASSED })
        }
    }
}
```

For `src/androidDeviceTest`, drop `@RunWith(RobolectricTestRunner::class)` and run the test on a
device or emulator:

```sh
./gradlew :app:connectedAndroidDeviceTest
```

The sample's convention plugin sets `sourceSetTreeName = "test"` on the Android device test
compilation so `androidDeviceTest` can see `commonTest`.

### Kotlin/Wasm browser tests

Put the test in `src/wasmJsTest`. It runs in a browser through Karma and Chrome/Chromium.

`src/wasmJsTest/kotlin/.../WasmOnlyFeatureTest.kt`:

```kotlin
@OptIn(ExperimentalTestApi::class)
class WasmOnlyFeatureTest {
    @Test
    fun runsInTheBrowser(): TestResult {
        val feature = GherkinParser.parse(
            """
            Feature: Browser only
              Scenario: Renders in the browser
                Given the browser label is shown
                Then the browser label is visible
            """.trimIndent(),
        )
        val steps = composeSteps {
            Given("the browser label is shown") {
                composeTest.setContent { Text("wasmJs") }
            }
            Then("the browser label is visible") {
                composeTest.onNodeWithText("wasmJs").assertExists()
            }
        }
        return ComposeScenarioRunner(steps).run(feature) { results ->
            assertTrue(results.all { it.status == ScenarioStatus.PASSED })
        }
    }
}
```

On wasmJs `runComposeUiTest` is asynchronous, so return the `TestResult` from the test function
and assert inside `onResults`. Run it with:

```sh
./gradlew :app:wasmJsBrowserTest
```

### iOS simulator tests

Put the test in `src/iosTest`. It runs on the iOS simulator on macOS; on Linux the iOS targets are
skipped.

`src/iosTest/kotlin/.../IosOnlyFeatureTest.kt`:

```kotlin
@OptIn(ExperimentalTestApi::class)
class IosOnlyFeatureTest {
    @Test
    fun runsOnIos(): TestResult {
        val feature = GherkinParser.parse(
            """
            Feature: iOS only
              Scenario: Renders on iOS
                Given the iOS label is shown
                Then the iOS label is visible
            """.trimIndent(),
        )
        val steps = composeSteps {
            Given("the iOS label is shown") {
                composeTest.setContent { Text("iOS") }
            }
            Then("the iOS label is visible") {
                composeTest.onNodeWithText("iOS").assertExists()
            }
        }
        return ComposeScenarioRunner(steps).run(feature) { results ->
            assertTrue(results.all { it.status == ScenarioStatus.PASSED })
        }
    }
}
```

Run it with:

```sh
./gradlew :app:iosSimulatorArm64Test
```

### One feature, platform-specific steps

Keep the feature and the step expressions in `commonTest`, and supply the platform-specific part
with `expect`/`actual`:

`src/commonTest/resources/features/platform.feature`:

```gherkin
Feature: Platform
  Scenario: Reports the platform
    Then the platform name is not empty
```

`src/commonTest/kotlin/.../PlatformSteps.kt`:

```kotlin
class PlatformWorld

expect fun platformName(): String

val platformSteps = steps<PlatformWorld> {
    Then("the platform name is not empty") {
        check(platformName().isNotBlank()) { "Platform name was blank" }
    }
}

// src/androidHostTest and src/androidDeviceTest
actual fun platformName(): String = "Android"

// src/iosTest
actual fun platformName(): String = "iOS"

// src/wasmJsTest
actual fun platformName(): String = "wasmJs"

// src/jvmTest
actual fun platformName(): String = "JVM"
```

The same feature then runs on every target, with each target supplying its own platform name. You
can also register completely different step definitions per source set when the behaviour differs.

### Custom Cucumber expression parameter types

Register a parameter type with `parameterType(name, regexp, transformer)` and use it as `{name}`
in step expressions:

```kotlin
val userSteps = steps<AppWorld> {
    parameterType("user", "[a-z]+@example\\.com") { email ->
        Fixtures.user(email) ?: error("Unknown user: $email")
    }

    Given("I am signed in as {user}") { user: String ->
        currentUser = user
    }
}
```

Parameter types are resolved **after** all glue is registered, so the order in which you register
steps and parameter types does not matter. The built-in types are `{string}`, `{int}`, `{float}`
and `{word}`. You can also use an inline regex (`{count:\d+}`), an optional group (`item(s)`) or
an alternative group (`(a/b)`).

### Tags and tag filtering

Tag a feature or a scenario and filter at run time:

```gherkin
@login
Feature: Signing in

  @smoke @happy
  Scenario: Sign in with valid credentials
    ...

  @slow
  Scenario: Sign in with a slow backend
    ...
```

```kotlin
val result = ScenarioRunner(steps) { AppWorld() }.run(
    feature,
    tagFilter = TagFilter.parse("@smoke and not @slow"),
)
```

Supported operators are `and`, `or`, `not` and parentheses. A bare tag matches when the scenario
carries that tag.

> **Note:** Kornichon does not inherit feature tags into scenarios. A filter such as
> `TagFilter.parse("@login")` matches only scenarios that carry `@login` themselves; feature-level
> tags are available on `Feature.tags`. This differs from Cucumber, where scenarios inherit feature
> tags.

### A custom world

Step bodies receive the world as their receiver, so they can read and mutate it:

```kotlin
class AppWorld {
    var greeting: String? = null
    val login = LoginDriver()
}

val steps = steps<AppWorld> {
    Given("I am on the login screen") { login.open() }

    When("I sign in as {string} with password {string}") { email: String, password: String ->
        greeting = login.signIn(email, password)
    }

    Then("I see the greeting {string}") { expected: String ->
        check(greeting == expected) { "Expected '$expected' but was '$greeting'" }
    }
}

val runner = ScenarioRunner(steps) { AppWorld() }
```

A fresh `AppWorld` is created for every scenario, so state never leaks between scenarios.

### Console reporter

`kornichon-core` ships a Cucumber-style console reporter. Pass `ConsoleReporter` to the runner to
print the feature, its scenarios and every step in green/red:

```kotlin
val result = ScenarioRunner(steps) { AppWorld() }.run(
    feature,
    reporter = ConsoleReporter(),
)
```

For Compose tests, pass it to `ComposeScenarioRunner.run`:

```kotlin
return ComposeScenarioRunner(steps).run(feature, reporter = ConsoleReporter()) { results ->
    check(results.all { it.status == ScenarioStatus.PASSED }) { results }
}
```

The report looks like this:

```text
@login
Feature: Signing in

  @happy
  Scenario: Sign in with valid credentials
    ✔ Given the login screen is shown
    ✔ When I enter the email "alice@example.com"
    ✔ And I enter the password "wonderland"
    ✔ And I submit the form
    ✔ Then I see the greeting "Welcome, Alice"

1 scenario (1 passed)
```

`ConsoleReporter` implements `StreamingReporter`, so the runners call it as each scenario and step
finishes and the report appears progressively while the test runs. Pass
`ConsoleReporter(color = false)` when ANSI colours are not wanted (for example in plain CI logs).

On the JVM and on Android host tests, `ConsoleReporter` writes to the process's real standard
output, so the report appears in the console even when Gradle captures `System.out`. On iOS and
wasmJs it uses `println`, which the test runner prints. If you also want the rest of your tests'
standard output, enable standard streams on the test tasks:

```kotlin
import org.gradle.api.tasks.testing.logging.TestExceptionFormat

tasks.withType<AbstractTestTask>().configureEach {
    testLogging {
        events("passed", "failed", "skipped")
        showStandardStreams = true
        exceptionFormat = TestExceptionFormat.FULL
    }
}
```

Gradle skips test tasks that are up to date, so the report is only printed when the tests actually
run. Use `--rerun` (for example `./gradlew :samples:login:testAndroidHostTest --rerun`) to force
the test task to run again without recompiling everything.

### Find undefined steps and generate snippets

`DryRunReporter` finds steps that have no matching definition and generates a `steps {}` snippet
for them. It never executes glue:

```kotlin
val feature = GherkinParser.parse(featureText) // featureText is the .feature file contents
val dryRun = DryRunReporter(steps)
val undefined = dryRun.undefinedSteps(feature)
val snippet = dryRun.snippet(feature)
```

`ScenarioRunner.run` also has a `dryRun` flag that matches steps without executing them:

```kotlin
val result = ScenarioRunner(steps) { AppWorld() }.run(feature, dryRun = true)
```

### A custom reporter

`Reporter` is a `fun interface` that receives the results once the run finishes:

```kotlin
val reporter = Reporter { feature, results ->
    val passed = results.count { it.status == ScenarioStatus.PASSED }
    println("${feature.name}: $passed/${results.size} passed")
}
```

For progress while the run is still going, implement `StreamingReporter`:

```kotlin
class MyReporter : StreamingReporter {
    override fun report(feature: Feature, results: List<ScenarioResult>) {
        // Called once at the end; the streaming callbacks below already printed progress.
    }

    override fun onStepResult(step: StepResult) {
        println("${step.status} ${step.text}")
    }

    override fun onScenarioResult(result: ScenarioResult) {
        println("${result.name}: ${result.status}")
    }
}
```

`ScenarioResult.steps` exposes the per-step `StepResult`s, and `ScenarioResult.tags` exposes the
scenario's tags.

### Using the expression compiler directly

`kornichon-expressions` can be used on its own, without the runner:

```kotlin
val compiled = ExpressionCompiler.compile("I have {int} items")
val args = compiled.match("I have 3 items") // [3]
```

Custom parameter types and inline regexes work the same way:

```kotlin
val compiled = ExpressionCompiler.compile(
    "I am signed in as {user}",
    mapOf("user" to ParameterType("user", "[a-z]+@example\\.com") { it }),
)

val inline = ExpressionCompiler.compile("I have {count:\\d+} items")
```

Kornichon's expression syntax is Cucumber-style but not identical to Cucumber Expressions:
alternatives are written `(a/b)` (Cucumber uses `a/b`), and inline regexes `{name:regexp}` are a
Kornichon extension. Optional groups `(text)` and the built-in `{string}`, `{int}`, `{float}` and
`{word}` parameter types work as expected. `\/` escapes a literal slash.

### Using the Gherkin parser directly

```kotlin
val feature = GherkinParser.parse(featureText) // featureText is the .feature file contents
println(feature.name)
feature.scenarios.forEach { scenario ->
    println("${scenario.name} (line ${scenario.line})")
    scenario.steps.forEach { step ->
        println("  ${step.keyword} ${step.text}")
        when (val argument = step.argument) {
            is DocString -> println("    doc string: ${argument.content}")
            is DataTable -> println("    table: ${argument.rows}")
            null -> Unit
        }
    }
}
feature.outlines.forEach { outline ->
    outline.examples.forEach { examples ->
        println("${outline.name} / ${examples.name}: ${examples.headers} -> ${examples.rows}")
    }
}
feature.rules.forEach { rule ->
    println("Rule: ${rule.name} (line ${rule.line})")
    rule.scenarios.forEach { scenario -> println("  ${scenario.name}") }
}
```

`GherkinParser.parse` throws `GherkinParseException` with the 1-based line number when the source is
invalid, for example when there is no `Feature:` line, a `Background:` appears after a scenario, an
`Examples:` block is outside a scenario outline, a doc string is unclosed, or a table row has the
wrong number of cells.

### Sanitising scenario names

`TestNameSanitiser` turns a scenario name into a stable, readable test name:

```kotlin
val testName = TestNameSanitiser.sanitise("Sign in with \"valid\" credentials!")
// "Sign in with valid credentials"
```

The result keeps letters, digits and spaces, collapses whitespace, replaces everything else with a
space and is never blank.

## Limitations

Kornichon is a small, dependency-free engine, not a full Cucumber-JVM replacement. The following
Cucumber features are intentionally not implemented:

- **Localized Gherkin:** only English keywords are recognized; `# language:` is ignored.
- **Hooks:** there are no `@Before`/`@After`/`@BeforeAll`/`@AfterAll` or step hooks. Use the world
  factory for per-scenario setup and the step body for per-step setup.
- **Line-number and rule selection:** `ScenarioRunner` filters by tags only; it cannot run a single
  scenario or rule by line number.
- **Retry and parallel execution:** scenarios run sequentially and are not retried.
- **Formatters:** only `ConsoleReporter` and the `Reporter`/`StreamingReporter` APIs are provided;
  there are no JSON, HTML or JUnit XML formatters.
- **Number formats:** `{float}` matches `-?\d*\.?\d+` and does not accept scientific notation such
  as `1e-25`. Register a custom parameter type if you need it.
- **Ambiguous steps:** `StepRegistry.find` is first-match-wins. Use `StepRegistry.findAll` to detect
  overlapping definitions.
- **Step-level tags:** tags are supported on features, rules, scenarios, outlines and examples, not
  on individual steps.
- **Screenshots:** one screenshot is captured per feature (the last executed scenario), not per
  scenario. Android device screenshots require a connected device or emulator and `adb` on the
  `PATH`; wasmJs screenshots require the Karma middleware generated by the Gradle plugin.

## Supported targets

| Module | Android | iOS (`iosArm64`, `iosSimulatorArm64`) | wasmJs (browser) | JVM |
|---|---|---|---|---|
| `kornichon-expressions` | ✅ | ✅ | ✅ | ✅ |
| `kornichon-core` | ✅ | ✅ | ✅ | ✅ |
| `kornichon-compose` | ✅ | ✅ | ✅ | — |

`iosX64` is intentionally **not** published: it is a Tier 3 target and the project targets Apple
Silicon (`iosArm64`, `iosSimulatorArm64`).

## Compatibility matrix

| Component | Version | Notes |
|---|---|---|
| Gradle | 9.8.1 | Tested with Kotlin 2.3.20 |
| Kotlin | 2.3.20 | Matches the Kotlin plugin bundled in Android Studio 2026.1 |
| Android Gradle Plugin | 9.4.1 | Requires Gradle 9.6.0+, JDK 17 |
| Compose Multiplatform | 1.12.1 | Requires Kotlin 2.1.0+; uses Jetpack Compose 1.12.x |
| JDK toolchain | 17 | |
| Android minSdk | 24 | |
| Android compileSdk | 37.1 | Pinned by the convention plugin |

## FAQ

### Can I use Cucumber with Kotlin Multiplatform?

Cucumber-JVM targets the JVM, so it cannot run on Kotlin/Native or Kotlin/Wasm. Kornichon is an
independent Kotlin implementation of the Gherkin features listed above, not a port of Cucumber.

### Can I write Compose UI tests in Gherkin?

Yes. `kornichon-compose` runs scenarios inside `runComposeUiTest` on Android, iOS and wasmJs.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) for the development setup, repository layout and formatting
commands, and [RELEASING.md](RELEASING.md) for publishing.

## License

Apache-2.0. See [LICENSE](LICENSE).
