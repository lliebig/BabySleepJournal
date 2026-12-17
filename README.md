# Baby Sleep Journal

A super simple baby sleep journal app for tired parents. Start a night, log wake-ups and stop the night from a widget, the lock screen or a double tap on the back of the phone. The app shows a journal of past nights with simple stats.

| Folder | Contents |
| --- | --- |
| `shared/kmp` | Kotlin Multiplatform: model, tracking rules, stats, Room storage |
| `android` | Android app (Jetpack Compose) and Glance widget |
| `ios` | iOS app (SwiftUI) and WidgetKit widget, see [ios/README.md](ios/README.md) |
| `assets` | App icon source files |

The Android build includes `shared/kmp` as an included Gradle build, and both use the version catalog in `android/gradle/libs.versions.toml`.

## Build

```sh
cd android
./gradlew :kmp:jvmTest          # shared logic and storage tests
./gradlew :app:assembleDebug    # Android debug APK
```

The iOS app is built from Xcode. The one-time setup is described in [ios/README.md](ios/README.md).
