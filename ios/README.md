# iOS app

The SwiftUI app lives in `BabySleepJournal/`. The project uses a synchronized folder, so every file in that folder is part of the app target automatically.

| Folder | Contents |
| --- | --- |
| `BabySleepJournal/` | App: journal, stats, settings, App Shortcuts, app icon |
| `BabySleepJournal/Shared/` | Code the app and the widget both need: App Intents, database access, haptics |
| `SleepWidget/` | Home Screen widget (WidgetKit) |

## One-time Xcode setup

These steps change the Xcode project, so they are done in Xcode rather than in code.

1. **Build the Kotlin framework before compiling.** In the app target, add a "Run Script" build phase before "Compile Sources":
   ```sh
   cd "$SRCROOT/../android"
   ./gradlew :kmp:embedAndSignAppleFrameworkForXcode
   ```
   Then set these build settings on the target:
   - `ENABLE_USER_SCRIPT_SANDBOXING` = `NO`
   - `FRAMEWORK_SEARCH_PATHS` += `$(SRCROOT)/../shared/kmp/build/xcode-frameworks/$(CONFIGURATION)/$(SDK_NAME)`
   - `OTHER_LDFLAGS` += `-framework Shared`
   - `SUPPORTED_PLATFORMS` = `iphoneos iphonesimulator` (the Kotlin framework is built for iOS only)
2. **App Group.** Under Signing & Capabilities, add the App Groups capability with `group.de.leoliebig.babysleepjournal`. The app and the widget share the database through it.
3. **Widget extension.** File › New › Target › Widget Extension, named `SleepWidget`, without Live Activity or configuration intent. Replace the generated Swift files with the folder `SleepWidget/`. Then:
   - Add `BabySleepJournal/Shared/` to the widget target as well.
   - Repeat steps 1 and 2 for the widget target.

The tracking rules, stats and storage come from the shared Kotlin module in `../shared/kmp`.
