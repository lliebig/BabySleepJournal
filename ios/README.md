# iOS app

The SwiftUI app lives in `BabySleepJournal/`. The project uses a synchronized folder, so every file in that folder is part of the app target automatically.

| Folder | Contents |
| --- | --- |
| `BabySleepJournal/` | App: journal, stats, settings, App Shortcuts, app icon |
| `BabySleepJournal/Shared/` | Code the app and the widget both need: App Intents, database access, haptics |
| `SleepWidget/` | Home Screen widget (WidgetKit) |

## Xcode project setup

The project file already contains this setup (no manual steps needed):

- Both targets (`BabySleepJournal` app, `SleepWidget` extension) run a "Build Kotlin framework" script phase before compiling. It calls `scripts/build-kotlin-framework.sh`, which runs `./gradlew :kmp:embedSwiftExportForXcode` in `../android`. The shared module uses [Swift Export](https://kotlinlang.org/docs/native-swift-export-migration-guide.html), so Swift code does `import Shared` and gets native Swift types (enums, `async` functions, `copy(...)`), with no Objective-C layer. Swift Export needs iOS 18 or later. Xcode doesn't load your shell profile, so the script finds a JDK itself: a valid `JAVA_HOME`, then `/usr/libexec/java_home`, then the JDK bundled with Android Studio.
- `ENABLE_USER_SCRIPT_SANDBOXING = NO`, `SUPPORTED_PLATFORMS = iphoneos iphonesimulator`, and `EXCLUDED_ARCHS[sdk=iphonesimulator*] = x86_64` (the Kotlin module builds no Intel simulator slice).
- App Group `group.de.leoliebig.babysleepjournal` via `BabySleepJournal.entitlements` and `SleepWidget.entitlements`.
- `SleepWidget` uses the synchronized folders `SleepWidget/` and `BabySleepJournal/Shared/`, its Info.plist is `SleepWidget-Info.plist`, and the app embeds it.

For a device build, pick your team under Signing & Capabilities for both targets.

The tracking rules, stats and storage come from the shared Kotlin module in `../shared/kmp`.
