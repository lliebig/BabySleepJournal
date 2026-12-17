# Baby Sleep Journal

A super simple baby sleep journal app for tired parents. Start a night, log wake-ups and stop the night from a widget, the lock screen or a double tap on the back of the phone. The app shows a journal of past nights with simple stats.

| Folder | Contents |
| --- | --- |
| `shared/kmp` | Kotlin Multiplatform: model, tracking rules, stats, Room storage |
| `androidApp` | Jetpack Compose app and Glance widget |
| `iosApp` | SwiftUI app and WidgetKit extension (see [iosApp/README.md](iosApp/README.md)) |
| `assets` | App icon source files |

## Build

```sh
./gradlew :shared:kmp:jvmTest          # shared logic and storage tests
./gradlew :androidApp:assembleDebug    # Android debug APK
```

The iOS app is built from Xcode; see [iosApp/README.md](iosApp/README.md).
