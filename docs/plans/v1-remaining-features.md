# Plan: finish Baby Sleep Journal v1

Written 2026-12-30 against `main` at `d82039c`. Line numbers refer to that commit.
Spec: [Baby Sleep Journal v1 spec](https://claude.ai/code/artifact/728bc623-fe77-473d-ba87-887794c62051). This plan repeats everything needed from it.

## Goal and done

**User story.** As a tired parent holding a baby at 3 AM, I can log a wake-up from the lock screen without unlocking the phone. In the morning I can see how the night went and fix taps I forgot or made by mistake.

**Already on `main`:** Start night, Woke up, Stop night and Undo in the app and the Home Screen widget, the journal list, 7-night averages, vibration settings, and back-tap entry points.

### Acceptance criteria

| # | Criterion |
| --- | --- |
| AC1 | Android: while a night runs, an ongoing notification shows the elapsed time and wake-up count. Its "Woke up" and "Stop night" buttons work on the lock screen without unlocking. It goes away on stop, and comes back after a restart. |
| AC2 | iOS: while a night runs, a Live Activity shows the same with the same buttons. It also starts when the night is started from the widget with the app closed. |
| AC3 | iOS: any tap renews the Live Activity once it is more than 1 hour old, so it outlives the 8-hour system limit on nights with wake-ups. |
| AC4 | Android Quick Settings tile and iOS control: one tap does the next likely action (idle: start night, running: woke up). |
| AC5 | A night still running after 16 hours sends a notification asking to stop it. |
| AC6 | Android: the open app shows a tap made on the widget, notification or tile without being reopened. |
| AC7 | Android: a tap on the widget, notification or tile vibrates while the app is closed. |
| AC8 | Undo is offered for 10 minutes after Stop night too, in the app. Today it disappears with the running night. |
| AC9 | Dates read like "Tue 15 Dec", and lengths like "10 h 33 min". |
| AC10 | A night opens to a detail screen with a timeline and a tick per wake-up. Start, end and wake-ups can be changed, wake-ups added or deleted, and the whole night deleted. |
| AC11 | Editing can't put a wake-up outside its night, overlap two nights, end a night before it starts, or set a future time. The screen says why. |
| AC12 | A night shorter than 10 minutes asks "Discard this night?" the next time the app shows the journal, wherever it was stopped and even if a new night has started since. "Keep" is remembered. Existing nights survive the update. |
| AC13 | The journal shows a bar chart of the last 7 nights with a dot per wake-up, and the longest stretch on every night row. |
| AC14 | Settings is its own screen. A "Set up quick logging" screen explains Back Tap, the Action Button, the lock screen control, Quick Tap, RegiStar, the tile and the widget. |
| AC15 | All visible strings are in resource files, and "1 wake-up" is singular on both platforms. |
| AC16 | The iOS app builds for and runs on iOS 18. |

### Decisions

| Topic | Decision |
| --- | --- |
| Oldest iOS version | iOS 18. Leo chose this on 2026-12-30. The project says 27.2 today. The spec's iOS 17 isn't possible because Swift Export needs 18. |
| Oldest Android version | Stays at 10 (API 29), as on `main`. Leo confirmed this on 2026-12-30. It replaces the spec's Android 8. |
| Tile and control | One button for the next likely action, never Stop. Stopping stays on the notification, Live Activity, widget and app. |
| Undo after stop | In the app only, because the notification and Live Activity are gone by then. |
| Editing | Every change saves immediately and is checked on its own. There is no draft. |
| Reminder after a restart | An overdue night is announced again after each restart or app update, because alarms are lost then. That can mean more than one reminder. |
| Clock times when editing | The parent picks only a time. Start resolves to the nearest matching time. End and wake-ups resolve to the first matching time after the start. The shared module does this, so both apps agree across midnight and clock changes. |
| Android vibration type | Alarm usage, so it works in the background and in Do Not Disturb. The in-app vibration switch still turns it off. |

### Out of scope

Naps, several children, sync, notes, watch apps, the NFC sticker, Android's promoted "Live Update" notification style, iOS push updates, and changing the 2-minute and 10-minute windows.

## Read first

### Code

| File | Lines | Why |
| --- | --- | --- |
| `shared/kmp/src/commonMain/kotlin/de/leoliebig/babysleepjournal/shared/SleepTracker.kt` | 10-30, 38-113 | Result types, the action rules, undo, the 16-hour check and all time constants |
| `…/shared/SleepJournal.kt` | 13-44 | The only entry point the apps use. New shared features are exposed here |
| `…/shared/SleepRepository.kt` | 7-25 | Storage interface. The edit calls exist but have no rules yet |
| `…/shared/Model.kt` | 9-40 | `Night`, `WakeUp`, `TrackingState` |
| `…/shared/NightStats.kt` | 10-61, 94-102 | Night summary and text helpers |
| `…/shared/data/*.kt` | all | Room entities, DAO and database, version 1 |
| `shared/kmp/src/commonTest/kotlin/…/Fakes.kt` | 8-62 | Test clock and in-memory repository |
| `shared/kmp/src/commonTest/kotlin/…/SleepTrackerTest.kt` | all | The test style to copy |
| `shared/kmp/src/jvmTest/kotlin/…/RoomStorageTest.kt` | all | How to open a real database in a test |
| `android/app/src/main/java/de/leoliebig/babysleepjournal/TrackingActions.kt` | 8-23 | `Context.perform`: every Android surface goes through it |
| `…/babysleepjournal/JournalScreen.kt` | 59-98, 100-188 | Screen state, loading, and the cards |
| `…/babysleepjournal/QuickWakeUpActivity.kt` | 11-21 | Pattern for work that outlives its component |
| `…/babysleepjournal/Haptics.kt` | 11-38 | Vibration, without a usage today |
| `…/babysleepjournal/widget/SleepWidget.kt` | 57-73, 189-232 | How the widget reloads, and the action callbacks |
| `android/app/src/main/AndroidManifest.xml` | all | Components and permissions |
| `ios/BabySleepJournal/Shared/JournalStore.swift` | 8-64 | `perform`: every iOS surface goes through it. Also haptics |
| `ios/BabySleepJournal/Shared/TrackingIntents.swift` | all | The four App Intents |
| `ios/SleepWidget/SleepWidget.swift` | 34-44, 46-132 | State loading, buttons, and the widget bundle |
| `ios/BabySleepJournal/JournalView.swift`, `JournalModel.swift` | all | Journal screen and its model |
| `ios/BabySleepJournal.xcodeproj/project.xcproj` | 12-24, 26-86, 190 | Folder membership, app build settings, deployment target. It is JSON |
| `ios/README.md` | all | How Xcode builds the shared module |

### Docs

| Doc | Section | Why |
| --- | --- | --- |
| [Displaying live data with Live Activities](https://developer.apple.com/documentation/activitykit/displaying-live-data-with-live-activities) | "Plan for Live Activity duration", "Start the Live Activity", "Start and stop Live Activities from App Intents" | Active for 8 hours, then up to 4 more on the Lock Screen. Starting needs the foreground or a `LiveActivityIntent` |
| [LiveActivityIntent](https://developer.apple.com/documentation/appintents/liveactivityintent) | Overview | The system launches the app process without opening the app, then runs the intent there |
| [Creating controls](https://developer.apple.com/documentation/widgetkit/creating-controls-to-perform-actions-across-the-system) | "Understand the control lifecycle", "Create a button control", "Add controls to your widget bundle" | Code to copy for the control |
| [Quick Settings tiles](https://developer.android.com/develop/ui/views/quicksettings-tiles) | Manifest declaration, active mode, `requestAddTileService` | Tile setup. The add-tile prompt needs Android 13 |
| [Android 14 behavior changes](https://developer.android.com/about/versions/14/behavior-changes-all) | "Changes to how users experience non-dismissible notifications" | Ongoing notifications can be swiped away on an unlocked phone, but not on a locked one |
| [Vibrator source](https://github.com/aosp-mirror/platform_frameworks_base/blob/master/core/java/android/os/Vibrator.java) | Comments on `vibrate` | Background apps must give a ringtone, notification or alarm usage, or nothing vibrates |

### Facts that are easy to get wrong

- **iOS files:** everything in `ios/BabySleepJournal/` is compiled into the app. `ios/BabySleepJournal/Shared/` is also compiled into the widget. `ios/SleepWidget/` is widget only. New files need no project edit.
- **iOS actor default:** both targets default to `MainActor`. Mark `ActivityAttributes` types `nonisolated`.
- **Swift Export:** pass every argument explicitly, as in `journal(limit: 60)`. Kotlin `Long` becomes `Int64` and `Int` becomes `Int32`. Enum cases keep their Kotlin names, as in `.LOW`. Check generated names in the Swift files under `shared/kmp/build/` after a build.
- **Android process:** app, widget, notification receiver and tile share one process, so an in-memory signal reaches the open app. On iOS the widget is a separate process.
- **Android device tests:** on API 33+ grant the notification permission in `@Before` with `InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(packageName, Manifest.permission.POST_NOTIFICATIONS)`. Use `runBlocking`, because `runTest` and `GrantPermissionRule` aren't among the app's test dependencies. Delete all nights through the shared module in `@Before` and `@After`.
- **iOS text:** text typed as `String` never reaches the string catalog. Use `LocalizedStringKey`, `LocalizedStringResource` or `String(localized:)` for everything a parent can read, including notifications, error messages and accessibility labels.
- **Running the shared tests:** always from `android/`, because `shared/kmp` is an included build.

## Tasks

`K` = shared Kotlin, `A` = Android, `I` = iOS. Android paths are relative to `android/app/src/main/java/de/leoliebig/babysleepjournal/`, shared paths to `shared/kmp/src/commonMain/kotlin/de/leoliebig/babysleepjournal/shared/`, unless they start with `android/`, `ios/` or `shared/`.

**Who runs the proofs:** sub-agents write code and tests, and never run `gradlew`, `xcodebuild`, `adb` or a simulator. They share one working tree, one Gradle directory and one emulator, so parallel runs would break each other. When all tasks of a checkpoint are in, the lead runs each task's proof, one after another, and sends failures back to the task they belong to.

**Emulator only:** `connectedDebugAndroidTest` uninstalls the app afterwards, and the debug build has the same app id as the real one. On a phone with real nights it would delete them. Every device command in this plan therefore starts with `ANDROID_SERIAL=emulator-5554`. Run `adb devices` first and use the serial of a running emulator. Never use the serial of a phone.

### Checkpoint 1: shared rules

All four tasks run in parallel. They compile against the signatures given here.

#### K1: editing rules
- **Files:** new `NightEditor.kt`, new `shared/kmp/src/commonTest/kotlin/de/leoliebig/babysleepjournal/shared/NightEditorTest.kt`
- **Copy:** class shape from `SleepTracker.kt:33-37`, test setup from `SleepTrackerTest.kt:15-19`.
- **Write:**

```kotlin
enum class EditResult {
    SAVED, NOT_FOUND, END_NOT_AFTER_START, IN_THE_FUTURE,
    WAKE_UP_OUTSIDE_NIGHT, OVERLAPS_ANOTHER_NIGHT,
}

class NightEditor internal constructor(
    private val repository: SleepRepository,
    private val clock: Clock,
) {
    /** A null end leaves the end unchanged. An end on a running night stops it. */
    suspend fun setTimes(nightId: Long, startEpochMillis: Long, endEpochMillis: Long?): EditResult
    suspend fun addWakeUp(nightId: Long, epochMillis: Long): EditResult
    suspend fun moveWakeUp(nightId: Long, wakeUpId: Long, epochMillis: Long): EditResult
    suspend fun deleteWakeUp(wakeUpId: Long)
    suspend fun deleteNight(nightId: Long)

    /** The instant with this clock time that is nearest to the night's current start. */
    suspend fun resolveStart(nightId: Long, hour: Int, minute: Int): Long?
    /** The first instant with this clock time at or after the night's start. */
    suspend fun resolveAfterStart(nightId: Long, hour: Int, minute: Int): Long?
}
```

- **Rules:** use the current time as the end of a running night. Wake-ups may equal the start or end. Nights may touch but not overlap. Check overlaps against `repository.nights(Int.MAX_VALUE)` without the edited night. Resolve clock times in `night.timeZone`, trying the day before, the same day and the day after with `LocalDateTime.toInstant(timeZone)`.
- **Pitfalls:** never add 24 hours to move a day, because clock changes break it. Moving the start past a wake-up must return `WAKE_UP_OUTSIDE_NIGHT`, not drop the wake-up. A start of 19:42:30 resolves "19:42" to the next day unless you compare whole minutes, so truncate the start to its minute first, then return the start itself if the minutes match.
- **Proof:** `cd android && ./gradlew :kmp:jvmTest --tests '*NightEditorTest'`

#### K2: tracker additions
- **Files:** `SleepTracker.kt`, `shared/kmp/src/commonTest/kotlin/de/leoliebig/babysleepjournal/shared/SleepTrackerTest.kt`
- **Write:** `suspend fun primaryAction(): ActionResult` (start when idle, otherwise log a wake-up), `suspend fun canUndo(): Boolean`, `suspend fun stopReminderAtEpochMillis(): Long?` (running night's start plus `FORGOTTEN_STOP_AFTER`, null when idle).
- **Copy:** the order of cases in `undoLast` (`:83-97`): end, then last wake-up, then start. Put that in one private helper used by both `undoLast` and `canUndo`, so they can't disagree.
- **Pitfall:** `undoLast` allows exactly 10 minutes (`>` rejects). Keep that boundary.
- **Proof:** `cd android && ./gradlew :kmp:jvmTest --tests '*SleepTrackerTest'`

#### K3: storage and entry point
- **Files:** `SleepJournal.kt`, `SleepRepository.kt`, `data/Entities.kt`, `data/SleepDao.kt`, `data/SleepDatabase.kt`, `data/RoomSleepRepository.kt`, `shared/kmp/src/commonTest/kotlin/de/leoliebig/babysleepjournal/shared/Fakes.kt`, new `shared/kmp/src/jvmTest/kotlin/de/leoliebig/babysleepjournal/shared/MigrationTest.kt`, new `shared/kmp/src/commonTest/kotlin/de/leoliebig/babysleepjournal/shared/ShortNightTest.kt`, generated `shared/kmp/schemas/de.leoliebig.babysleepjournal.shared.data.SleepDatabase/2.json`
- **Write:**
  - `NightEntity`: `@ColumnInfo(name = "kept_short", defaultValue = "0") val keptShort: Boolean = false`.
  - `SleepDatabase`: `version = 2`, `autoMigrations = [AutoMigration(from = 1, to = 2)]`.
  - Repository, DAO and fake: `suspend fun isShortNightKept(id: Long): Boolean` and `suspend fun keepShortNight(id: Long)`.
  - `SleepJournal`: `val editor = NightEditor(repository, clock)`, `suspend fun shortNightToConfirm(): NightSummary?` (the newest finished night among the last 8 that is shorter than `VERY_SHORT_NIGHT` and not kept, even when a newer night is running), `suspend fun keepShortNight(nightId: Long)`, `suspend fun lastNights(): List<NightSummary>` (last 7 finished nights, oldest first, for the chart).
- **Copy:** a query from `SleepDao.kt:22-23`, repository delegation from `RoomSleepRepository.kt:25-28`.
- **Also in `Fakes.kt`:** `updateWakeUp` (`:44-47`) must sort wake-ups by time again, as Room does.
- **Pitfalls:** this updates a database that already holds real nights. Never use `fallbackToDestructiveMigration`. `1.json` must stay unchanged. Commit the generated `2.json`.
- **Migration test:** create a version 1 file with `BundledSQLiteDriver` from SQL strings written into the test: the three `CREATE TABLE`, two `CREATE INDEX` and two setup statements from `1.json`, with `${TABLE_NAME}` replaced by the real name (there is no JSON parser in this module). They include the identity hash `80826cc3a7ac70adf0116bc413da7dc2`. Then insert a night with one wake-up and one settings row, set `PRAGMA user_version = 1`, close it, open it with `createSleepJournal(path)`, and check that everything is still there.
- **Proof:** `cd android && ./gradlew :kmp:jvmTest --tests '*MigrationTest' --tests '*ShortNightTest' --tests '*RoomStorageTest'`

#### K4: model and text
- **Files:** `Model.kt`, `NightStats.kt`, `shared/kmp/src/commonTest/kotlin/de/leoliebig/babysleepjournal/shared/NightStatsTest.kt`
- **Write:** `Night.endEpochMillis: Long?`, `Night.timeZoneId: String`, `WakeUp.epochMillis: Long`, following `Night.startEpochMillis` (`Model.kt:20-21`). Change `toHoursMinutes` (`NightStats.kt:94-98`) to "10 h 33 min" and add a test for it.
- **Proof:** `cd android && ./gradlew :kmp:jvmTest --tests '*NightStatsTest'`

### Checkpoint 2: lock screen and quick controls

Needs checkpoint 1, because every surface calls `primaryAction`, `canUndo` or `stopReminderAtEpochMillis`. All ten tasks then run in parallel.

Android contract, so the tasks compile together:

```kotlin
object NightNotification { suspend fun sync(context: Context) }                 // A2
class SleepTileService : TileService() { companion object { fun requestUpdate(context: Context) } } // A3
object StopReminder { suspend fun sync(context: Context, notifyIfOverdue: Boolean = false) }        // A4
object JournalChanges { val version: StateFlow<Int>; fun notifyChanged() }      // A1
suspend fun Context.refreshSurfaces()                                           // A1
```

iOS contract:

```swift
enum NightActivityController { static func sync() async }       // I1, in Shared/
enum StopReminder { static func sync() async }                  // I2, in Shared/
struct NightLiveActivity: Widget                                // I1, in SleepWidget/
extension JournalStore {                                        // I2
    static let sleepControlKind = "SleepControl"
    static func refreshSurfaces() async
}                                                               // also: Action gets `case next`
struct NextActionIntent: LiveActivityIntent                     // I2
struct SleepControl: ControlWidget                              // I3, uses JournalStore.sleepControlKind
```

#### A1: action hub, vibration, manifest
- **Files:** `TrackingActions.kt`, `Haptics.kt`, new `Surfaces.kt`, `android/app/src/main/AndroidManifest.xml`
- **Write:**
  - `TrackingAction.NEXT`, mapped to `tracker.primaryAction()`.
  - `refreshSurfaces()`: widget, notification, tile, reminder, then `JournalChanges.notifyChanged()`. Wrap each surface in its own `runCatching` and log failures, so one broken surface never blocks the others. Rethrow `CancellationException`.
  - `perform` (`:11-23`) calls `refreshSurfaces()` in place of `SleepWidget.refreshAll`.
  - `Haptics.play`: on API 33+ call `vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))`, below that `vibrate(effect, AudioAttributes)` with `USAGE_ALARM`.
  - Manifest: permissions `POST_NOTIFICATIONS` and `RECEIVE_BOOT_COMPLETED`. Receivers `.NightActionReceiver` and `.StopReminderReceiver`, not exported. Receiver `.BootReceiver`, not exported, for `BOOT_COMPLETED` and `MY_PACKAGE_REPLACED`. Service `.SleepTileService`, exported, permission `android.permission.BIND_QUICK_SETTINGS_TILE`, action `android.service.quicksettings.action.QS_TILE`, meta-data `android.service.quicksettings.ACTIVE_TILE` = true, label `@string/tile_label`, icon `@drawable/ic_moon`.
- **Pitfall:** without a usage, Android silently ignores vibration from a background app. This most likely affects the widget today.
- **Proof:** `cd android && ./gradlew :app:assembleDebug :app:lintDebug`

#### A2: ongoing notification
- **Files:** new `NightNotification.kt` (with `NightActionReceiver`), new `android/app/src/main/res/values/strings_notification.xml`, new `android/app/src/main/res/drawable/ic_moon.xml`, new `android/app/src/androidTest/java/de/leoliebig/babysleepjournal/NightNotificationTest.kt`
- **Write:** `sync` posts when a night runs and cancels when idle. Use `NotificationCompat` with `setOngoing(true)`, `setOnlyAlertOnce(true)`, `VISIBILITY_PUBLIC`, `setWhen(night.startEpochMillis)`, `setUsesChronometer(true)`, the wake-up plural as text, a tap that opens `MainActivity`, and the actions "Woke up" and "Stop night". The receiver uses `goAsync()` with the coroutine pattern from `QuickWakeUpActivity.kt:14-18` and calls `finish()` in `finally`.
- **Channel:** `IMPORTANCE_DEFAULT` with sound null and vibration off. Low-importance notifications can be hidden on the lock screen.
- **Pitfalls:** return early without the notification permission. Use `FLAG_IMMUTABLE` and a different request code per action, or both buttons do the same thing. Don't call `setAuthenticationRequired(true)`.
- **Proof:** `cd android && ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=de.leoliebig.babysleepjournal.NightNotificationTest`

#### A3: Quick Settings tile
- **Files:** new `SleepTileService.kt`, new `android/app/src/main/res/values/strings_tile.xml`
- **Write:** `onStartListening` loads the state and sets label ("Start night" or "Woke up") and `STATE_INACTIVE` or `STATE_ACTIVE`. `onClick` runs `perform(TrackingAction.NEXT)`. `requestUpdate` calls `TileService.requestListeningState`. `onTileAdded` calls `requestUpdate(this)`, or a tile added during a night shows the wrong state. `tile_label` is "Baby sleep" (18-character limit).
- **Pitfalls:** the service can die right after the tap, so launch the action as in `QuickWakeUpActivity.kt:14-18`. `qsTile` can be null. Don't use `unlockAndRun`, because the tile must work while locked.
- **Proof:** build and install, then `ANDROID_SERIAL=emulator-5554 adb shell cmd statusbar add-tile de.leoliebig.babysleepjournal/.SleepTileService` and `ANDROID_SERIAL=emulator-5554 adb shell cmd statusbar click-tile` with the same component. The app must show the running night.

#### A4: 16-hour reminder and restart
- **Files:** new `StopReminder.kt` (with `StopReminderReceiver`), new `BootReceiver.kt`, new `android/app/src/main/res/values/strings_reminder.xml`, new `android/app/src/androidTest/java/de/leoliebig/babysleepjournal/StopReminderTest.kt`
- **Write:** when a night runs and the reminder time is in the future, call `AlarmManager.setAndAllowWhileIdle(RTC_WAKEUP, …)`. When idle, cancel the alarm and any shown reminder. When overdue, do nothing unless `notifyIfOverdue`. The receiver checks `tracker.needsStopReminder()` before notifying. `BootReceiver` calls `context.refreshSurfaces()`, then `StopReminder.sync(context, notifyIfOverdue = true)`. Both receivers use `goAsync()` and call `finish()` in `finally`, as in A2.
- **Pitfalls:** don't use exact alarms, which need an extra permission. Alarms are lost on restart. Use a separate channel from A2.
- **Proof:** `cd android && ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=de.leoliebig.babysleepjournal.StopReminderTest`

#### A5: live journal screen, dates, undo
- **Files:** `JournalScreen.kt`, new `DateText.kt`, `android/app/src/main/res/values/strings.xml`, new `android/app/src/androidTest/java/de/leoliebig/babysleepjournal/JournalScreenTest.kt`
- **Write:**
  - Reload when `JournalChanges.version` changes and on every resume (`:67-69`). On resume, call `context.refreshSurfaces()` too. That brings back a notification that was swiped away, or that was missing because permission came later.
  - Guard against a loop: `refreshSurfaces()` raises `JournalChanges`, and that may only reload the screen, never call `refreshSurfaces()` again.
  - Replace the hardcoded text in `NightRow` (`:148`) with a format string.
  - After Start night in the app on Android 13+, ask for `POST_NOTIFICATIONS`, once. When granted, call `refreshSurfaces()`.
  - Show "Undo last tap" in the idle card while `tracker.canUndo()`, and hide it when the 10 minutes are over.
  - Show dates with `DateTimeFormatter` and the best pattern for `EEEdMMM` in the current locale. Move the hardcoded text in `WeeklyCard` (`:130-139`) to `strings.xml`. Change `widget_preview_duration` to "10 h 15 min".
- **Pitfall:** `night.date` is a kotlinx date. Convert it with `toJavaLocalDate()`.
- **Proof:** `cd android && ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=de.leoliebig.babysleepjournal.JournalScreenTest`

#### I1: Live Activity
- **Files:** new `ios/BabySleepJournal/Shared/NightActivity.swift` (attributes and controller), new `ios/SleepWidget/NightLiveActivity.swift` (views)
- **Write:** `nonisolated struct NightActivityAttributes: ActivityAttributes` with `nightId: Int64`, `nightStart: Date`, `requestedAt: Date`, and content state `wakeUps: Int`. The Lock Screen view shows a self-updating elapsed time, the wake-up count, and buttons with `LogWakeUpIntent()` and `StopNightIntent()`. Supply all Dynamic Island presentations. Copy the button style from `SleepWidget.swift:104-112`.
- **`sync()`:** load the state first. If idle, end all activities with `.immediate`. If running, the current activity is the one for this night in state `.active` or `.stale`. If there is none, or it is more than 1 hour old, request a new one. After a successful request, end every other activity of this night with `.immediate`, including `.ended` ones that are still on the Lock Screen. If the request fails, update the old one. If it is younger than 1 hour, update it. End activities of other nights.
- **Pitfalls:** there must be no `await` between reading `Activity.activities` and `Activity.request`, or two fast taps create two activities. Catch and log every ActivityKit error. Set `staleDate` to 8 hours after the request, and show "Open the app to continue" when `context.isStale`. Keep the Lock Screen view under 160 points.
- **Proof:** the iOS build command below. The behavior is checked at the checkpoint.

#### I2: action hub, intents, reminder
- **Files:** `ios/BabySleepJournal/Shared/JournalStore.swift`, `ios/BabySleepJournal/Shared/TrackingIntents.swift`, new `ios/BabySleepJournal/Shared/StopReminder.swift`
- **Write:** add `case next` for `primaryAction()`. `refreshSurfaces()` reloads widget timelines and controls (`ControlCenter.shared.reloadControls(ofKind:)`), then calls `NightActivityController.sync()` and `StopReminder.sync()`. `perform` calls it in place of line 28. Change all four intents to `LiveActivityIntent` and add `NextActionIntent`. `StopReminder` uses one `UNTimeIntervalNotificationTrigger` with a fixed identifier, removes it when idle, and does nothing when overdue.
- **Pitfalls:** `LiveActivityIntent` makes the system run the intent in the app process, which is what allows starting the activity from the widget. `perform()` must finish all work before it returns. `Shared/` can't see types in `SleepWidget/`, so reload the control by `JournalStore.sleepControlKind`. On iOS 27.3 a developer reports that [Siri can't start a Live Activity this way](https://developer.apple.com/forums/thread/863108). The night must still start, so an ActivityKit error may never fail the intent.
- **Proof:** the iOS build command below.

#### I3: control and widget bundle
- **Files:** new `ios/SleepWidget/SleepControl.swift`, `ios/SleepWidget/SleepWidget.swift`
- **Write:** a `StaticControlConfiguration` with a `ControlValueProvider` that returns whether a night runs, and a `ControlWidgetButton(action: NextActionIntent())` labelled "Start night" (moon) or "Woke up" (sun.horizon). Add `SleepControl()` and `NightLiveActivity()` to the bundle (`:127-132`). In `SleepWidgetView`, make "No nights yet" (`:56`) localizable. Change the placeholder "10 h 33 m" (`:19`) to "10 h 33 min".
- **Copy:** state loading from `SleepWidget.swift:34-44`.
- **Proof:** the iOS build command below.

#### I4: project settings
- **Files:** `ios/BabySleepJournal.xcodeproj/project.xcproj`, `ios/README.md`
- **Write:** `IPHONEOS_DEPLOYMENT_TARGET` (`:190`) to `"18.0"`. Add `"INFOPLIST_KEY_NSSupportsLiveActivities": "YES"` to the app target's settings (`:52-86`). Update the README text on the widget folder and iOS version.
- **Pitfall:** the file is strict about its own format. Change only these values, and check that Xcode still opens it.
- **Proof:** `xcodebuild -project ios/BabySleepJournal.xcodeproj -target BabySleepJournal -showBuildSettings | grep -E 'IPHONEOS_DEPLOYMENT_TARGET|NSSupportsLiveActivities'`

#### I5: journal screen, dates, undo
- **Files:** `ios/BabySleepJournal/JournalView.swift`, `ios/BabySleepJournal/JournalModel.swift`, new `ios/BabySleepJournal/DateText.swift`
- **Write:** format the date from `startEpochMillis` in the time zone `timeZoneId`, as weekday, day and month. Show Undo in the idle state while `canUndo()`. After Start night in the app, ask for notification permission once, then call `StopReminder.sync()`. Call `JournalStore.refreshSurfaces()` when the scene becomes active, which also renews the Live Activity.
- **Pitfall:** don't call `refreshSurfaces()` from `reload()`, because `perform` already does.
- **Proof:** the iOS build command below.

### Checkpoint 3: night editing and the full journal

Needs checkpoint 2, because these tasks change `JournalScreen.kt` and `JournalView.swift` again. All six run in parallel.

Contracts:

```kotlin
@Composable fun NightDetailScreen(journal: SleepJournal, nightId: Long, onBack: () -> Unit)
@Composable fun SleepChart(nights: List<NightSummary>, modifier: Modifier = Modifier)
@Composable fun SettingsScreen(journal: SleepJournal, onBack: () -> Unit)
```

```swift
struct NightDetailView: View { let nightId: Int64 }
struct SleepChart: View { let nights: [NightSummary] }
struct SettingsView: View { @ObservedObject var model: JournalModel }
```

#### A6: night detail
- **Files:** new `NightDetailScreen.kt`, new `android/app/src/main/res/values/strings_night_detail.xml`, new `android/app/src/androidTest/java/de/leoliebig/babysleepjournal/NightDetailScreenTest.kt`
- **Write:** a timeline from start to end with a tick per wake-up. Rows for start, end and each wake-up open a Material 3 time picker. Resolve the picked time with `editor.resolveStart` or `resolveAfterStart`, then save. "Add wake-up", delete per wake-up, and "Delete night" with a confirmation. Show a message for each `EditResult` other than `SAVED`. After each change call `context.refreshSurfaces()`.
- **Pitfalls:** show times in `night.timeZone`, not the phone's. A running night has no end row. Go back when the night no longer exists.
- **Proof:** `cd android && ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=de.leoliebig.babysleepjournal.NightDetailScreenTest`

#### A7: journal navigation, settings, short nights
- **Files:** `JournalScreen.kt`, `MainActivity.kt`, new `SettingsScreen.kt`, new `android/app/src/main/res/values/strings_journal.xml`, `android/app/src/androidTest/java/de/leoliebig/babysleepjournal/JournalScreenTest.kt`
- **Write:** three destinations held in a `rememberSaveable` value with `BackHandler`: journal, night, settings. No navigation library. Move `SettingsCard` (`:160-188`) to `SettingsScreen`. Rows open the detail and show the longest stretch. Put `SleepChart` above the averages. When `shortNightToConfirm()` returns a night, show "Discard this night?" with Discard (`tracker.discardNight`, then `refreshSurfaces()`) and Keep (`keepShortNight`).
- **Proof:** the A5 command.

#### A8: chart
- **Files:** new `SleepChart.kt`
- **Write:** a Compose `Canvas` with one bar per night, height by length, a dot per wake-up at its position in the night, and the weekday below. Identify bars by night id, because two nights can share a weekday. Add a content description that reads out the values.
- **Pitfalls:** handle one night and zero-length nights without dividing by zero. Use theme colors for dark mode.
- **Proof:** `cd android && ./gradlew :app:assembleDebug`

#### I6: night detail
- **Files:** new `ios/BabySleepJournal/NightDetailView.swift`
- **Write:** the same behavior as A6, with a `DatePicker` limited to hour and minute, set to the night's time zone. After each change call `JournalStore.refreshSurfaces()`.
- **Pitfall:** a `DatePicker` fires while it is being turned. Save on "Done", not on every change.
- **Proof:** the iOS build command below.

#### I7: chart
- **Files:** new `ios/BabySleepJournal/SleepChart.swift`
- **Write:** the same chart as A8 with Swift Charts (`BarMark` and `PointMark`). Use the night id as the x value and show the weekday only as its axis label. Bars with the same x value would be stacked into one.
- **Proof:** the iOS build command below.

#### I8: journal navigation, settings, short nights
- **Files:** `ios/BabySleepJournal/JournalView.swift`, `ios/BabySleepJournal/JournalModel.swift`, new `ios/BabySleepJournal/SettingsView.swift`
- **Write:** the same behavior as A7 with `NavigationLink`, a toolbar button for settings, and `.alert` for the short-night question. Reload the journal when the detail screen closes.
- **Proof:** the iOS build command below.

### Checkpoint 4: setup guide and strings

Needs checkpoint 3, because the guide opens from the settings screens and the catalog needs all final strings. All four run in parallel.

#### A9: Android setup screen
- **Files:** new `SetupScreen.kt`, new `android/app/src/main/res/values/strings_setup.xml`, `SettingsScreen.kt`
- **Write:** short numbered steps for the notification permission, the tile (with an "Add tile" button through `StatusBarManager.requestAddTileService` on Android 13+), the widget, Pixel Quick Tap (Settings › System › Gestures › Quick Tap › Open app › "Log wake-up") and Samsung RegiStar (Good Lock › RegiStar › back tap › open app). Show Quick Tap first on Google phones and RegiStar first on Samsung phones, using `Build.MANUFACTURER`. Open it from a row in Settings.
- **Proof:** `cd android && ./gradlew :app:assembleDebug :app:lintDebug`

#### I9: iOS setup screen
- **Files:** new `ios/BabySleepJournal/SetupView.swift`, `ios/BabySleepJournal/SettingsView.swift`
- **Write:** steps for Back Tap (Settings › Accessibility › Touch › Back Tap › "Log wake-up"), the Action Button (Settings › Action Button › Shortcut › "Log wake-up"), the Lock Screen and Control Center control, the widget, and Live Activities.
- **Proof:** the iOS build command below.

#### I10: iOS string catalog
- **Files:** new `ios/BabySleepJournal/Shared/Localizable.xcstrings`
- **Write:** every string shown by the app and the widget, in English, including the ones from I9. Give "%lld wake-ups" singular and plural forms. The `Shared` folder puts the file in both targets.
- **Pitfalls:** the key must match the interpolation exactly: `Int` gives `%lld`, `Int32` gives `%d`. The lead compares the catalog with the I9 strings after both are done.
- **Proof:** the iOS build command below, then "1 wake-up" in the app, widget and Live Activity.

#### D1: README
- **Files:** `README.md`
- **Write:** the new ways to log, the test commands, and iOS 18 and Android 10 as the oldest versions.
- **Proof:** run each command in it once.

## Checkpoints

iOS build command, run from the repository root. Take a simulator name from `xcrun simctl list devices available`:

```sh
xcodebuild -project ios/BabySleepJournal.xcodeproj -scheme BabySleepJournal \
  -destination 'platform=iOS Simulator,name=<simulator>' build
```

| # | Delivers | Check that proves it |
| --- | --- | --- |
| 1 | The rules for editing, short nights and quick actions, with a safe database update | `cd android && ./gradlew :kmp:jvmTest :app:assembleDebug` passes, and the iOS build passes. Then install the new build over the `main` build on the emulator and simulator: the night, its wake-up and the vibration setting are still there. Do this before any device test, because those uninstall the app |
| 2 | Logging from the lock screen on both phones | Shared and Android tests pass and iOS builds. Walk through manual steps M1 to M7 |
| 3 | A journal where nights can be opened and fixed | Shared and Android tests pass and iOS builds. Walk through M8 to M11 |
| 4 | Setup guide, and v1 complete | The whole-build commands pass. Walk through M12 to M14, then repeat M1 to M11 once |

Commit messages: `Add shared rules for editing and quick actions`, `Add lock screen and quick controls`, `Add night editing and journal chart`, `Add setup guide and string catalog`.

## How to run it

These are instructions for the session that runs this plan.

1. **Where:** on Leo's Mac, in `~/Projects/BabySleepJournal`. iOS needs Xcode, and the Android tests need an emulator. Run `git fetch`, and create `feature/v1-remaining` from the branch or commit that contains this plan. If the working copy has uncommitted changes, leave them alone and use a git worktree. Copy `android/local.properties` into it, because git ignores that file and both builds need it.
2. **Before you start:** read this whole plan. Run `cd android && ./gradlew :kmp:jvmTest :app:assembleDebug` and the iOS build once. Both must pass on the untouched code. If not, stop and tell Leo. Then install that untouched build on the emulator and the simulator, create one finished night with a wake-up, and change the vibration setting. Checkpoint 1 needs this data. Also run `xcrun simctl list runtimes`. If iOS 18 is missing, ask Leo before downloading it. Only M14 needs it.
3. **You are the lead and write no code.** At the start of each checkpoint, give every task of that checkpoint to its own sub-agent, all at once.
4. **Each brief contains** the task's name, its section from this plan, the contracts of its checkpoint, "Facts that are easy to get wrong", its files and only those, the Decisions table, the rows of the Proof table that name its tests, and the report format: files changed, tests written, anything that differs from the plan. Test names must match the Proof table. The brief says not to run git, Gradle, Xcode or adb.
5. **Only you** run the proofs and the checkpoint's check, commit, and write the result and evidence under Progress. Before each commit, read the changed files yourself. Don't rely on a report. Send anything that doesn't match back to its sub-agent, or have it fixed.
6. If something comes up that isn't in this plan, write it into the plan before anyone builds it. Ask Leo if it changes what a parent sees.
7. Finish one checkpoint before you start the next. After each one, if your context window is half full, write the next checkpoint under Progress and stop. A fresh session continues from this plan.
8. Don't push or open a pull request until Leo says so.

## Proof

The lead does this after all tasks of a checkpoint are in and its checks pass, one criterion at a time, because some changes are in another task's file. A sub-agent may make the change if the lead asks for exactly that edit. Make the one-line change, confirm the test fails, then undo it with the exact reverse edit. Never reset files.

| AC | Proven by | One-line change that must make it fail |
| --- | --- | --- |
| AC1 | `NightNotificationTest.showsWithTwoActionsWhileRunning`, `.goneAfterStop`, `.wokeUpActionLogsWakeUp`; M1, M3 | In `NightNotification.sync`, cancel in the running case |
| AC2 | M4 (no iOS test target exists) | Change `StartNightIntent` back to `AppIntent`: M4 shows no activity |
| AC3 | M5 | Remove the renewal branch in `sync()`: the old activity stays |
| AC4 | `SleepTrackerTest.primaryActionStartsThenLogsWakeUp`; M2, M6 | Make `primaryAction` always call `startNight()` |
| AC5 | `SleepTrackerTest.stopReminderIsSixteenHoursAfterStart`; `StopReminderTest.notifiesOnlyWhenOverdue`; M7 | Change `FORGOTTEN_STOP_AFTER` to 15 hours; remove the `needsStopReminder()` check |
| AC6 | `JournalScreenTest.updatesAfterActionFromOutside`; M2 with the app open | Remove `JournalChanges.notifyChanged()` |
| AC7 | M2 | Remove the usage argument: the system log shows the vibration as ignored |
| AC8 | `SleepTrackerTest.canUndoStopForTenMinutes`; `JournalScreenTest.undoOfferedAfterStop` | Skip the end time in the shared undo helper |
| AC9 | `NightStatsTest.formatsHoursAndMinutes`; `JournalScreenTest.showsReadableDate` | Change "min" back to "m"; use `date.toString()` |
| AC10 | `NightEditorTest.resolvesTimesAcrossMidnightAndClockChange`; `NightDetailScreenTest.addsAndDeletesWakeUp`; M8, M9 | Resolve times on the start's date only |
| AC11 | One test in `NightEditorTest` per `EditResult` value | Remove the matching check, one at a time |
| AC12 | `ShortNightTest.asksUntilKeptOrDiscarded`; `MigrationTest.versionOneDataSurvives`; M10 | Ignore the kept flag; remove the auto-migration |
| AC13 | `JournalScreenTest.showsChartAndLongestStretch`; M11 | Remove the chart from the screen |
| AC14 | M12 | Remove the setup row from Settings |
| AC15 | `rg -n '(Text\(|text = |contentDescription = |setContentTitle\(|setContentText\(|addAction\().*"' android/app/src/main/java`, with every hit read by the lead (keys and formats are fine, visible words are not); on iOS every visible string appears in `Localizable.xcstrings`, compared by the lead; M13 | Put one literal string back |
| AC16 | I4's settings check; M14 | Set the target back to 27.2: install on the iOS 18 simulator fails |

### Whole build

```sh
cd android
./gradlew :kmp:jvmTest
./gradlew :app:assembleDebug :app:lintDebug
ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest   # needs a running emulator
cd ..
xcodebuild -project ios/BabySleepJournal.xcodeproj -scheme BabySleepJournal -destination 'platform=iOS Simulator,name=<simulator>' build
```

Tests that use the app's real database must clean up the nights they create. Run them only on an emulator, never on Leo's phone.

### Manual steps

| # | Platform | Steps and expected result |
| --- | --- | --- |
| M1 | Android | Start a night, lock the phone, tap "Woke up", then "Stop night" in the notification. No unlock is asked, the count goes up, and the notification goes away |
| M2 | Android | Close the app from recents. Tap the widget, a notification button and the tile. `ANDROID_SERIAL=emulator-5554 adb shell dumpsys vibrator_manager` lists each vibration as finished, not ignored. Remove the tile and add it again during a night: it says "Woke up" |
| M3 | Android | Restart the emulator during a night. The notification is back, with the original start time. Swipe it away with the phone unlocked, then open the app: it is back |
| M4 | iOS | Close the app. Tap "Start night" on the widget. The Live Activity appears on the Lock Screen. Tap "Woke up" and "Stop night" there |
| M5 | iOS | In a debug build, set the renewal age to 1 minute, start a night, wait and tap "Woke up". Exactly one activity remains, with the right start time. Restore the value |
| M6 | iOS | Add the control to Control Center. It says "Start night", then "Woke up" after a tap |
| M7 | Both | In a debug build, set `FORGOTTEN_STOP_AFTER` to 2 minutes. One notification arrives. Stopping before that sends none. Restore the value |
| M8 | Both | Open a night from 19:42 to 06:15. Move the end to 05:50, add a wake-up at 01:10, delete another. Journal, averages and widget agree |
| M9 | Both | Try a wake-up outside the night, and an end that overlaps the next night. Each shows its reason and changes nothing |
| M10 | Both | Stop a night after 1 minute from the widget. Open the app: it asks. Choose Keep, restart the app: it doesn't ask again |
| M11 | Both | View the chart with 0, 1 and 7 nights, and with two nights on the same weekday, in light and dark mode |
| M12 | Both | Follow each setup step that an emulator or simulator allows |
| M13 | Both | A night with one wake-up says "1 wake-up" everywhere |
| M14 | iOS | Build and run the app on an iOS 18 simulator |

### Needs Leo and real phones

These can't be proven on a simulator, and they don't block the checkpoints:

- Whether iOS vibrates from the widget, Live Activity, control and Back Tap while the app is closed. A [developer report](https://developer.apple.com/forums/thread/731292) says widgets can't. If so, the visual change is the confirmation, as the spec allows.
- Whether Back Tap works on a locked iPhone.
- Whether Quick Tap and RegiStar accept the "Log wake-up" entry.
- What the Live Activity does after 8 hours without a tap.

### Plan review

A fresh reviewer checked this plan against the code on 2026-12-30, without running a build. All 20 findings are worked into the sections above.

| # | Severity | Finding | Resolution |
| --- | --- | --- | --- |
| 1 | Blocker | Parallel proof commands collide in one tree and one emulator | Only the lead runs commands, one after another |
| 2 | Blocker | Device tests could delete real nights on a connected phone | Every device command names an emulator |
| 3 | Blocker | The iOS contract lacked the control kind, the Live Activity type and `case next` | Added to the checkpoint 2 contract |
| 4 | Should fix | Briefs left out test names and break-it checks | Added to the brief. The lead runs the checks one at a time |
| 5 | Should fix | A short night followed by a real one was never asked about | K3 looks at the last 8 nights |
| 6 | Should fix | A swiped-away notification didn't return | A5 refreshes on resume, checked in M3 |
| 7 | Should fix | Device tests lacked permission and test libraries | Rules added under "Facts that are easy to get wrong" |
| 8 | Should fix | The migration test couldn't be built from the JSON file | K3 writes the SQL into the test |
| 9 | Should fix | The Android string proof couldn't pass | Wider search plus a read-through. A5 fixes line 148 |
| 10 | Should fix | Some iOS text never reaches the catalog | Rule added. I3 fixes the existing case |
| 11 | Should fix | Renewal ignored stale and ended activities | I1 handles both |
| 12 | Should fix | Two nights on one weekday merged in the chart | Bars use the night id |
| 13 | Should fix | A new tile showed the wrong state | A3 updates it in `onTileAdded` |
| 14 | Should fix | The upgrade check had no old data to check | Created before checkpoint 1 |
| 15 | Minor | `BootReceiver` call didn't compile, `goAsync` missing | Fixed in A4 |
| 16 | Minor | A restart can repeat the reminder | Accepted, see Decisions |
| 17 | Minor | Old length format in the iOS widget placeholder | Added to I3 |
| 18 | Minor | The test fake didn't sort moved wake-ups | Added to K3 |
| 19 | Minor | A worktree lacks `local.properties` | Copy step added |
| 20 | Minor | iOS 18 simulator may be missing | Check added before the start |

## Progress

