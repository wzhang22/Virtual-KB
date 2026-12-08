# Repository Guidelines

## Project Structure & Module Organization

`Virtual KB` hosts the PocketKB Android app — the phone acts as a Bluetooth HID
keyboard for a tablet. Everything lives under `android/`:

```
android/
  gradlew, gradlew.bat, gradle/wrapper/   Gradle wrapper (8.13)
  local.properties                        SDK path, git-ignored
  app/
    build.gradle.kts
    src/main/AndroidManifest.xml
    src/main/java/com/pocketkb/keyboard/
      PocketKbApplication.kt              owns the HID controller (app scope)
      MainActivity.kt                     activity, permissions, screen-on
      hid/                                HID controller, descriptor, keycode
                                          map, key state, keep-alive
                                          service, diagnostics
      layout/                             key layouts for the three layers
      ui/                                 Compose screen, view model, settings
                                          dialog, theme
    src/main/res/values/                  English strings, themes
    src/main/res/values-zh/               Simplified Chinese strings
    src/test/java/com/pocketkb/keyboard/  JVM unit tests
```

Keep the `hid` package free of Compose imports and the `ui` package free of raw
Bluetooth calls; they meet only in `KeyboardViewModel`.

## Two Invariants That Must Not Break

1. **The registration must survive backgrounding.** Android unregisters a HID
   application once it leaves the foreground, which removes the keyboard from
   the pairing list of the tablet. `HidKeepAliveService` (a `connectedDevice`
   foreground service) plus the application-scoped controller prevent this.
   Never call `unregister()` from `onStop` or `onCleared`.
2. **The tablet lists the phone's Bluetooth adapter name**, not the SDP service
   name. The app shows that name and can rename the adapter.

## Build, Test, and Development Commands

JDK 17 is required — the `java` on `PATH` may be Java 8. Set
`JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-17.0.18.8-hotspot` first.

- `cd android` — all Gradle commands run from here.
- `.\gradlew.bat assembleDebug` — build `app\build\outputs\apk\debug\app-debug.apk`.
- `.\gradlew.bat testDebugUnitTest` — run the JVM unit tests.
- `.\gradlew.bat lintDebug` — run Android Lint; it must stay error-free.
- `.\gradlew.bat installDebug` — install onto a connected phone.

## Coding Style & Naming Conventions

Kotlin with the official style: 4-space indent, trailing commas, no wildcard
imports, and no `!!`. Name classes and composables in `PascalCase`, functions
and properties in `camelCase`, constants in `UPPER_SNAKE_CASE`. Prefix HID
types with `Hid` (`HidUsage`, `HidReport`, `HidKeycode`). Keep composables
stateless and hoist state into `KeyboardViewModel`.

## Testing Guidelines

JUnit 4 plus `kotlinx-coroutines-test` for virtual time. Name files
`<Class>Test.kt` and methods after the behaviour, e.g.
`shiftedSymbolsUseTheBaseUsagePlusShift`. Any change to the report layout, the
keycode map, the name rules, or the key state must come with a test;
tests must never touch a real device.

## Commit & Pull Request Guidelines

Use Conventional Commits with a scope: `feat(hid): support right modifiers`.
One logical change per commit. PRs describe the problem, the approach, and the
test evidence, and attach a screen capture for UI changes.

## Security & Configuration Tips

Never commit `local.properties`, keystores, or APKs — they are git-ignored.
The app sends keystrokes only over Bluetooth HID to a paired device; do not add
network transmission of key events without an explicit review.
