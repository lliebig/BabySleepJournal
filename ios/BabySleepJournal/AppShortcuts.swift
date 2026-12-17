import AppIntents

/// Makes the actions show up in the Shortcuts app, so parents can pick
/// "Log wake-up" for Back Tap or the Action Button without building a shortcut.
struct SleepShortcuts: AppShortcutsProvider {
    static var appShortcuts: [AppShortcut] {
        AppShortcut(
            intent: LogWakeUpIntent(),
            phrases: ["Log wake-up in \(.applicationName)", "Baby woke up in \(.applicationName)"],
            shortTitle: "Log wake-up",
            systemImageName: "sun.horizon"
        )
        AppShortcut(
            intent: StartNightIntent(),
            phrases: ["Start night in \(.applicationName)"],
            shortTitle: "Start night",
            systemImageName: "moon"
        )
        AppShortcut(
            intent: StopNightIntent(),
            phrases: ["Stop night in \(.applicationName)"],
            shortTitle: "Stop night",
            systemImageName: "sunrise"
        )
    }
}
