# Kornichon

**Small gherkins for Kotlin Multiplatform.**

Kornichon is a small Gherkin/Cucumber-style BDD **engine** for Kotlin Multiplatform. It gives
you expression matching, a Gherkin parser, a step-registry DSL, a scenario runner and a Compose
UI Test adapter. **You write your own steps** — Kornichon ships no domain-specific steps,
phrases or parameter types.

## Installation

```kotlin
dependencies {
    // The engine: expressions, Gherkin parser, step registry, runner.
    implementation("org.audux.kornichon:kornichon-core:0.1.0-SNAPSHOT")

    // Optional: run scenarios inside a Compose UI test.
    implementation("org.audux.kornichon:kornichon-compose:0.1.0-SNAPSHOT")

    // Optional: use the expression compiler and Gherkin parser on their own.
    implementation("org.audux.kornichon:kornichon-expressions:0.1.0-SNAPSHOT")
}
```

## Quick start

Define your own steps with the `steps {}` DSL. Step expressions are plain string literals so a
future IDE plugin can index them statically.

```kotlin
class AppWorld {
    var greeting: String? = null
}

val authSteps = steps<AppWorld> {
    Given("I am on the login screen") { launchApp() }
    When("I sign in as {string} with password {string}") { email: String, password: String ->
        login.signIn(email, password)
    }
    Then("I see the greeting {string}") { expected: String ->
        check(greeting == expected) { "Expected '$expected' but was '$greeting'" }
    }
}
```

Register your own parameter types too:

```kotlin
val steps = steps<AppWorld> {
    parameterType("user", "[A-Z][a-z]+") { Fixtures.user(it) }
    Given("I am signed in as {user}") { user: String -> signIn(user) }
}
```

Parameter types are resolved **after** all glue is registered, so the order in which you
register steps and parameter types does not matter.

Run a feature:

```kotlin
val feature = GherkinParser.parse(featureText)
val runner = ScenarioRunner(authSteps) { AppWorld() }
val result = runner.run(feature, TagFilter.parse("@smoke and not @slow"))
check(result.passed) { result.scenarios.filter { it.status != ScenarioStatus.PASSED } }
```

### Compose UI tests

`kornichon-compose` runs each scenario inside `runComposeUiTest` with a fresh world:

```kotlin
val steps = composeSteps {
    Given("the login screen is shown") {
        composeTest.setContent { LoginScreen(onSignIn = ::signIn) }
    }
    When("I enter the email {string}") { email: String ->
        composeTest.onNodeWithTag("email").performTextInput(email)
    }
}

val runner = ComposeScenarioRunner(steps)
val results = runner.run(GherkinParser.parse(featureText))
```

## Supported targets

| Module | Android | iOS (`iosArm64`, `iosSimulatorArm64`) | wasmJs (browser) | JVM |
|---|---|---|---|---|
| `kornichon-expressions` | ✅ | ✅ | ✅ | ✅ |
| `kornichon-core` | ✅ | ✅ | ✅ | ✅ |
| `kornichon-compose` | ✅ | ✅ | ✅ | — |

`iosX64` is intentionally **not** published: it is a Tier 3 target and the Kotlin/Native
compiler no longer supports Intel macOS hosts as of Kotlin 2.5.0.

## Compatibility matrix

| Component | Version | Notes |
|---|---|---|
| Gradle | 9.8.1 | Kotlin 2.5.0 supports Gradle 8.14–9.8.1 |
| Kotlin | 2.5.0 | Supports AGP 8.8.2–9.4.1 |
| Android Gradle Plugin | 9.4.1 | Requires Gradle 9.6.0+, JDK 17 |
| Compose Multiplatform | 1.13.0 | Requires Kotlin 2.1.0+; uses Jetpack Compose 1.13.0 |
| vanniktech maven publish | 0.37.0 | Central Portal publishing |
| binary-compatibility-validator | 0.18.2 | JVM + klib ABI dumps |
| JDK toolchain | 17 | |
| Android minSdk | 24 | |
| Android compileSdk | 37.1 | Required by Compose 1.13.0 |

## Publishing

Kornichon publishes to the **Central Portal** with automatic release disabled, so the first
versions are released manually in the portal.

### One-time setup

1. **Verify the `org.audux` namespace** in the Central Portal by adding a DNS `TXT` record on
   `audux.org` with the verification value the portal gives you. Wait for DNS propagation, then
   click *Verify*.
2. **Create a user token** in the Central Portal (*Account → Generate User Token*). This is the
   username/password pair used for publishing — not your login.
3. **Create a GPG key** and distribute the public key:

   ```sh
   gpg --gen-key
   gpg --keyserver keyserver.ubuntu.com --send-keys <KEY_ID>
   gpg --export-secret-keys --armor <KEY_ID>   # the in-memory signing key
   ```

### Credentials

Credentials come only from Gradle properties or environment variables. Never commit them.

```properties
# ~/.gradle/gradle.properties
mavenCentralUsername=<user token username>
mavenCentralPassword=<user token password>
signingInMemoryKey=<ascii-armored private key>
signingInMemoryKeyId=<key id>
signingInMemoryKeyPassword=<key password, if any>
```

Or, in CI, the `ORG_GRADLE_PROJECT_`-prefixed environment variables
(`ORG_GRADLE_PROJECT_mavenCentralUsername`, …).

### Publishing

```sh
./gradlew publishToMavenLocal          # local only, no GPG keys required
./gradlew publishToMavenCentral        # uploads a deployment; release it in the portal
```

Publishing **must** run on macOS, otherwise the iOS variants are missing from the `.module`
file.

### Javadoc

Kornichon currently publishes an **empty** javadoc jar (`JavadocJar.Empty()`). Adding Dokka
would produce real API docs, but it adds a large dependency and slows the build; it is a
deliberate TODO. Sources jars are published for every variant.

## Repository layout

| Path | Purpose |
|---|---|
| `build-logic/convention/` | Convention plugins: `kornichon.kmp-library`, `kornichon.compose-library`, `kornichon.publishing` |
| `kornichon-expressions/` | Cucumber expressions, parameter types, Gherkin parser/model, snippets, test-name sanitiser |
| `kornichon-core/` | `steps {}` DSL, `StepRegistry`, runner, tag filtering, dry-run |
| `kornichon-compose/` | Runs scenarios inside `runComposeUiTest` |
| `samples/login/` | Example consumer with user-defined steps. Not published. |
| `*/api/` | Committed ABI dumps. Don't hand-edit. |
| `kotlin-js-store/` | Yarn lock file(s) for Wasm tests. Commit; don't delete. |

## License

Apache-2.0. See [LICENSE](LICENSE).
