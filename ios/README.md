# iOS app

The SwiftUI app lives in `BabySleepJournal/`. The project uses a synchronized folder, so every file in that folder is part of the app target automatically.

| Folder | Contents |
| --- | --- |
| `BabySleepJournal/` | App: journal, stats, settings, App Shortcuts, app icon |
| `BabySleepJournal/Shared/` | Code the app and the widget both need: App Intents, database access, haptics |
| `SleepWidget/` | Home Screen widget (WidgetKit) |

## Xcode project setup

The project file already contains this setup (no manual steps needed):

- Both targets (`BabySleepJournal` app, `SleepWidget` extension) run a "Build Kotlin framework" script phase before compiling. It calls `scripts/build-kotlin-framework.sh`, which runs `./gradlew :kmp:embedAndSignAppleFrameworkForXcode` in `../android`. Xcode doesn't load your shell profile, so the script finds a JDK itself: a valid `JAVA_HOME`, then `/usr/libexec/java_home`, then the JDK bundled with Android Studio.
- `ENABLE_USER_SCRIPT_SANDBOXING = NO`, `FRAMEWORK_SEARCH_PATHS += $(SRCROOT)/../shared/kmp/build/xcode-frameworks/$(CONFIGURATION)/$(SDK_NAME)`, `OTHER_LDFLAGS += -framework Shared`, `SUPPORTED_PLATFORMS = iphoneos iphonesimulator`, and `EXCLUDED_ARCHS[sdk=iphonesimulator*] = x86_64` (the Kotlin module builds no Intel simulator slice).
- App Group `group.de.leoliebig.babysleepjournal` via `BabySleepJournal.entitlements` and `SleepWidget.entitlements`.
- `SleepWidget` uses the synchronized folders `SleepWidget/` and `BabySleepJournal/Shared/`, its Info.plist is `SleepWidget-Info.plist`, and the app embeds it.

For a device build, pick your team under Signing & Capabilities for both targets.

The tracking rules, stats and storage come from the shared Kotlin module in `../shared/kmp`.
