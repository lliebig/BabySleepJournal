import Combine
import Foundation
import Shared

@MainActor
final class JournalModel: ObservableObject {
    @Published private(set) var state: TrackingState?
    @Published private(set) var weekly: WeeklyStats?
    @Published private(set) var nights: [NightSummary] = []
    @Published private(set) var settings = FeedbackSettings(vibrationEnabled: true, intensity: .LOW)

    private let journal = JournalStore.journal

    func reload() async {
        do {
            state = try await journal.state()
            weekly = try await journal.lastSevenNights()
            nights = try await journal.journal(limit: 60)
            settings = try await journal.feedbackSettings()
        } catch {
            print("Failed to load journal: \(error)")
        }
    }

    func perform(_ action: JournalStore.Action) async {
        _ = try? await JournalStore.perform(action)
        await reload()
    }

    func save(_ settings: FeedbackSettings) async {
        try? await journal.saveFeedbackSettings(settings: settings)
        await reload()
    }

    func testVibration() async {
        Haptics.play(try? await journal.vibrationFor(feedback: .WOKE_UP))
    }
}
