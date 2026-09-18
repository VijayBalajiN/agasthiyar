import SwiftUI

/// Placeholder — real bedtime/wake-time/class-schedule editing lands with the local data layer
/// (build-order step 2) and DeviceActivityMonitor enforcement (step 6).
struct ScheduleView: View {
    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 20) {
                VStack(alignment: .leading, spacing: 4) {
                    Text("Schedule")
                        .font(.largeTitle.bold())
                    Text("Sleep lock and class lock will live here, same concept as Android.")
                        .foregroundStyle(.secondary)
                }

                GroupBox("Sleep lock") {
                    Text("Bedtime cutoff and wake time — not wired up yet.")
                        .foregroundStyle(.secondary)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(.vertical, 4)
                }

                GroupBox("Class lock") {
                    Text("Weekly class schedule (day, start/end time, class name) — not wired up yet.")
                        .foregroundStyle(.secondary)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(.vertical, 4)
                }
            }
            .padding(24)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}

#Preview {
    ScheduleView()
}
