# iOS app

The Xcode project is generated from `project.yml` with [XcodeGen](https://github.com/yonaskolb/XcodeGen), so it stays readable in reviews.

```sh
brew install xcodegen
cd iosApp
xcodegen
open BabySleepJournal.xcodeproj
```

Before the first run, set your team in `project.yml` (`DEVELOPMENT_TEAM`) or in Xcode's Signing settings. The App Group `group.app.babysleepjournal` must be enabled for both the app and the widget extension.

Each build runs `./gradlew :shared:kmp:embedAndSignAppleFrameworkForXcode` first, which builds the `Shared` Kotlin framework.

| Folder | Contents |
| --- | --- |
| `BabySleepJournal/` | SwiftUI app: journal, stats, settings, App Shortcuts |
| `SleepWidget/` | WidgetKit extension: Home Screen widget |
| `Shared/` | Code compiled into both: App Intents, database access, haptics |
