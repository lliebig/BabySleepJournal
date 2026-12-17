import Shared
import SwiftUI

struct JournalView: View {
    @StateObject private var model = JournalModel()
    @Environment(\.scenePhase) private var scenePhase

    var body: some View {
        NavigationStack {
            List {
                Section { trackingSection }
                if let weekly = model.weekly {
                    Section("Last 7 nights") {
                        LabeledContent("Average night", value: weekly.averageDurationText)
                        LabeledContent("Average wake-ups", value: String(format: "%.1f", weekly.averageWakeUps))
                        if let bedtime = weekly.averageBedtimeText {
                            LabeledContent("Average bedtime", value: bedtime)
                        }
                        LabeledContent("Longest stretch", value: weekly.longestStretchText)
                    }
                }
                Section("Journal") {
                    ForEach(model.nights, id: \.night.id) { night in
                        NightRow(summary: night)
                    }
                }
                Section("Settings") { settingsSection }
            }
            .navigationTitle("Journal")
        }
        .task { await model.reload() }
        .onChange(of: scenePhase) { _, phase in
            if phase == .active { Task { await model.reload() } }
        }
    }

    @ViewBuilder private var trackingSection: some View {
        if let running = model.state as? TrackingStateRunning {
            Text("Night running · \(running.night.wakeUps.count) wake-ups")
                .foregroundStyle(.secondary)
            Button { Task { await model.perform(.wokeUp) } } label: {
                Label("Woke up", systemImage: "sun.horizon").labelStyle(.titleAndIcon).frame(maxWidth: .infinity, minHeight: 56)
            }
            .buttonStyle(.borderedProminent)
            Button("Stop night") { Task { await model.perform(.stopNight) } }
                .frame(maxWidth: .infinity)
            Button("Undo last tap") { Task { await model.perform(.undo) } }
                .font(.footnote)
        } else {
            Button { Task { await model.perform(.startNight) } } label: {
                Label("Start night", systemImage: "moon").labelStyle(.titleAndIcon).frame(maxWidth: .infinity, minHeight: 56)
            }
            .buttonStyle(.borderedProminent)
        }
    }

    @ViewBuilder private var settingsSection: some View {
        Toggle("Vibration feedback", isOn: Binding(
            get: { model.settings.vibrationEnabled },
            set: { enabled in Task { await model.save(model.settings.doCopy(vibrationEnabled: enabled, intensity: model.settings.intensity)) } }
        ))
        if model.settings.vibrationEnabled {
            Picker("Intensity", selection: Binding(
                get: { model.settings.intensity },
                set: { level in Task { await model.save(model.settings.doCopy(vibrationEnabled: true, intensity: level)) } }
            )) {
                Text("Low").tag(VibrationIntensity.low)
                Text("Medium").tag(VibrationIntensity.medium)
                Text("High").tag(VibrationIntensity.high)
            }
            .pickerStyle(.segmented)
            Button("Test vibration") { Task { await model.testVibration() } }
        }
    }
}

private struct NightRow: View {
    let summary: NightSummary

    var body: some View {
        HStack {
            VStack(alignment: .leading) {
                Text(summary.date.description).font(.subheadline.bold())
                Text("\(summary.startText) – \(summary.endText ?? "…")").font(.caption).foregroundStyle(.secondary)
            }
            Spacer()
            VStack(alignment: .trailing) {
                Text(summary.durationText).font(.subheadline.bold())
                Text("\(summary.wakeUpCount) wake-ups").font(.caption).foregroundStyle(.secondary)
            }
        }
    }
}
