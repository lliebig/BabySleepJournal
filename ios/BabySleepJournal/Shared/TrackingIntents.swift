import AppIntents

// App Intents run in the background. Widgets use them for their buttons, and the
// App Shortcuts below make them available to Back Tap, the Action Button and Control Center.

struct StartNightIntent: AppIntent {
    static let title: LocalizedStringResource = "Start night"
    static let openAppWhenRun = false

    func perform() async throws -> some IntentResult {
        try await JournalStore.perform(.startNight)
        return .result()
    }
}

struct LogWakeUpIntent: AppIntent {
    static let title: LocalizedStringResource = "Log wake-up"
    static let openAppWhenRun = false

    func perform() async throws -> some IntentResult {
        try await JournalStore.perform(.wokeUp)
        return .result()
    }
}

struct StopNightIntent: AppIntent {
    static let title: LocalizedStringResource = "Stop night"
    static let openAppWhenRun = false

    func perform() async throws -> some IntentResult {
        try await JournalStore.perform(.stopNight)
        return .result()
    }
}

struct UndoLastIntent: AppIntent {
    static let title: LocalizedStringResource = "Undo last tap"
    static let openAppWhenRun = false

    func perform() async throws -> some IntentResult {
        try await JournalStore.perform(.undo)
        return .result()
    }
}
