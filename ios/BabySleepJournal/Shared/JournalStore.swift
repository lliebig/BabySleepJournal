import CoreHaptics
import Foundation
import Shared
import WidgetKit

/// One SleepJournal per process. The app, the widget extension and App Intents
/// all open the same database in the App Group container.
enum JournalStore {
    static let appGroupId = "group.de.leoliebig.babysleepjournal"

    static let journal: SleepJournal = SleepJournal_iosKt.createSleepJournal(appGroupId: appGroupId)

    enum Action { case startNight, wokeUp, stopNight, undo }

    /// Runs an action from any surface, confirms it and refreshes the widgets.
    @discardableResult
    static func perform(_ action: Action) async throws -> ActionResult {
        let tracker = journal.tracker
        let result: ActionResult
        switch action {
        case .startNight: result = try await tracker.startNight()
        case .wokeUp: result = try await tracker.logWakeUp()
        case .stopNight: result = try await tracker.stopNight()
        case .undo: result = try await tracker.undoLast()
        }
        let pattern = try await journal.vibrationFor(feedback: result.feedback)
        Haptics.play(pattern)
        WidgetCenter.shared.reloadAllTimelines()
        return result
    }
}

/// Plays a shared vibration pattern with Core Haptics.
/// Whether this works from a widget or Back Tap while the app is closed needs a device test.
enum Haptics {
    private static var engine: CHHapticEngine?

    static func play(_ pattern: VibrationPattern?) {
        guard let pattern, CHHapticEngine.capabilitiesForHardware().supportsHaptics else { return }
        var events: [CHHapticEvent] = []
        var time: TimeInterval = 0
        for (index, millis) in pattern.timingsMillis.enumerated() {
            let seconds = TimeInterval(truncating: millis) / 1000
            if index % 2 == 0 {
                events.append(CHHapticEvent(
                    eventType: .hapticContinuous,
                    parameters: [CHHapticEventParameter(parameterID: .hapticIntensity, value: pattern.strength)],
                    relativeTime: time,
                    duration: seconds
                ))
            }
            time += seconds
        }
        do {
            let engine = try engine ?? CHHapticEngine()
            Haptics.engine = engine
            try engine.start()
            let player = try engine.makePlayer(with: CHHapticPattern(events: events, parameters: []))
            try player.start(atTime: 0)
        } catch {
            // Haptics are a nice-to-have confirmation; the widget update is the fallback.
        }
    }
}
