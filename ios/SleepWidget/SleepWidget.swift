import AppIntents
import Shared
import SwiftUI
import WidgetKit

/// What the widget shows, copied out of the shared Kotlin types.
struct SleepEntry: TimelineEntry {
    enum Phase {
        case idle(lastDuration: String?, lastWakeUps: Int?)
        case running(start: Date, startText: String, wakeUps: Int)
    }

    let date: Date
    let phase: Phase
}

struct SleepProvider: TimelineProvider {
    func placeholder(in context: Context) -> SleepEntry {
        SleepEntry(date: .now, phase: .idle(lastDuration: "10 h 33 m", lastWakeUps: 3))
    }

    func getSnapshot(in context: Context, completion: @escaping (SleepEntry) -> Void) {
        Task { completion(await load()) }
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<SleepEntry>) -> Void) {
        Task {
            let entry = await load()
            // Actions reload the widget right away; this refresh only catches changes made elsewhere.
            completion(Timeline(entries: [entry], policy: .after(.now.addingTimeInterval(30 * 60))))
        }
    }

    private func load() async -> SleepEntry {
        let state = try? await JournalStore.journal.state()
        if let running = state as? TrackingState.Running {
            let summary = NightStats.shared.summarize(night: running.night, now: nil)
            let start = Date(timeIntervalSince1970: TimeInterval(running.night.startEpochMillis) / 1000)
            return SleepEntry(date: .now, phase: .running(start: start, startText: summary.startText, wakeUps: Int(summary.wakeUpCount)))
        }
        let last = (state as? TrackingState.Idle)?.lastNight
        return SleepEntry(date: .now, phase: .idle(lastDuration: last?.durationText, lastWakeUps: last.map { Int($0.wakeUpCount) }))
    }
}

struct SleepWidgetView: View {
    let entry: SleepEntry
    @Environment(\.widgetFamily) private var family

    var body: some View {
        switch entry.phase {
        case let .idle(duration, wakeUps):
            layout {
                VStack(alignment: .leading, spacing: 2) {
                    Text("Last night").font(.caption).foregroundStyle(.secondary)
                    Text(duration ?? "No nights yet").font(.title3.bold())
                    if let wakeUps { Text("\(wakeUps) wake-ups").font(.caption).foregroundStyle(.secondary) }
                }
            } buttons: {
                bigButton("Start night", systemImage: "moon", intent: StartNightIntent())
            }
        case let .running(start, startText, wakeUps):
            layout {
                VStack(alignment: .leading, spacing: 2) {
                    Text("Since \(startText)").font(.caption).foregroundStyle(.secondary)
                    if family != .systemSmall {
                        Text(start, style: .relative).font(.title3.bold())
                    }
                    Text("\(wakeUps) wake-ups").font(.caption).foregroundStyle(.secondary)
                    if family != .systemSmall {
                        Spacer(minLength: 0)
                        Button(intent: UndoLastIntent()) { Text("Undo last tap").font(.caption2).underline() }
                            .buttonStyle(.plain)
                    }
                }
            } buttons: {
                VStack(spacing: 6) {
                    bigButton("Woke up", systemImage: "sun.horizon", intent: LogWakeUpIntent())
                    Button(intent: StopNightIntent()) {
                        Text("Stop night").font(.footnote).frame(maxWidth: .infinity, minHeight: 32)
                    }
                    .buttonStyle(.bordered)
                }
            }
        }
    }

    /// Small: info above the buttons. Medium: info left, buttons right.
    @ViewBuilder
    private func layout(@ViewBuilder info: () -> some View, @ViewBuilder buttons: () -> some View) -> some View {
        if family == .systemSmall {
            VStack(alignment: .leading, spacing: 6) {
                info()
                buttons()
            }
        } else {
            HStack(spacing: 12) {
                info().frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
                buttons().frame(width: 150)
            }
        }
    }

    private func bigButton(_ title: LocalizedStringKey, systemImage: String, intent: some AppIntent) -> some View {
        Button(intent: intent) {
            Label(title, systemImage: systemImage)
                .labelStyle(.titleAndIcon)
                .font(.headline)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .buttonStyle(.borderedProminent)
    }
}

struct SleepWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "SleepWidget", provider: SleepProvider()) { entry in
            SleepWidgetView(entry: entry)
                .containerBackground(.fill.tertiary, for: .widget)
        }
        .configurationDisplayName("Sleep tracker")
        .description("Start a night, log wake-ups and stop the night.")
        .supportedFamilies([.systemSmall, .systemMedium])
    }
}

@main
struct SleepWidgetBundle: WidgetBundle {
    var body: some Widget {
        SleepWidget()
    }
}
