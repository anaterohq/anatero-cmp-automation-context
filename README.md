# anatero-cmp-automation-context

[![Maven Central](https://img.shields.io/maven-central/v/com.anatero.cmp/automation-context?label=Maven%20Central)](https://central.sonatype.com/artifact/com.anatero.cmp/automation-context)
[![CI](https://github.com/anaterohq/anatero-cmp-automation-context/actions/workflows/ci.yml/badge.svg)](https://github.com/anaterohq/anatero-cmp-automation-context/actions/workflows/ci.yml)
[![Kotlin](https://img.shields.io/badge/dynamic/toml?url=https://raw.githubusercontent.com/anaterohq/anatero-gradle-plugins/main/gradle/libs.versions.toml&query=%24.versions.kotlin&label=Kotlin&logo=kotlin&color=7F52FF)](https://kotlinlang.org)
[![Platforms](https://img.shields.io/badge/platforms-android%2024%2B%20%7C%20iOS%20%7C%20JVM%20%7C%20wasm-lightgrey)](#install)
[![API reference](https://javadoc.io/badge2/com.anatero.cmp/automation-context/API%20reference.svg)](https://javadoc.io/doc/com.anatero.cmp/automation-context)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue)](LICENSE)

Stable automation ids for Compose UI, built from nested contexts: `automationContext`, `automationIndex` and `automationId`, on Android, iOS, desktop and web.

Artifact: `com.anatero.cmp:automation-context`. Package: `com.anatero.cmp.automationcontext`.

## Why it exists

UI tests and agents driving the app need stable handles on the screen. A handle made of on-screen text breaks when the copy changes or the language does, and a handle typed by hand on every node drifts as screens are nested and reused. Without a shared rule, each project, and each agent, invents its own naming and the ids stop matching between screens.

With automation-context, a screen names itself once, each list item gets its index, and each element only says what it is. The full id is built from where the element sits, so it reads the same in every test, and an agent that knows `settings_screen_logout_button` can find the button without reading the code.

## Install

```kotlin
kotlin.sourceSets.commonMain.dependencies {
    implementation("com.anatero.cmp:automation-context:1.0.0")
    // or, with the Anatero catalog: implementation(anatero.automation.context)
}
```

Targets: `android · iosArm64 · iosSimulatorArm64 · jvm · wasmJs`.

## Use

Name the screen, then each element inside it:

```kotlin
Column(Modifier.automationContext("settings_screen")) {
    Text(name, Modifier.automationText("name"))
    Button(onClick = onLogout, modifier = Modifier.automationButton("logout")) { Text(logOut) }
}
```

Give each list item its index:

```kotlin
tasks.forEachIndexed { index, task ->
    Row(Modifier.automationIndex(index)) {
        Text(task.title, Modifier.automationText("title"))
    }
}
```

On Android the button above is found as `com.example.app:id/settings_screen_logout_button`, and the second task's title as `com.example.app:id/index_1_title_text`:

```kotlin
device.findObject(By.res("com.example.app", "settings_screen_logout_button")).click()
```

## Contribute

```bash
./gradlew check
```

See [CONTRIBUTING.md](CONTRIBUTING.md).
