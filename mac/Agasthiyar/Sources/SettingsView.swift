import SwiftUI

/// Placeholder — the app/site picker (FamilyActivityPicker, build-order step 3) and blocking
/// (ManagedSettings, step 4) replace this once they land.
struct SettingsView: View {
    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 20) {
                VStack(alignment: .leading, spacing: 4) {
                    Text("Settings")
                        .font(.largeTitle.bold())
                    Text("What's blocked, what's restricted, and how hard it is to get around.")
                        .foregroundStyle(.secondary)
                }

                GroupBox("Apps & sites") {
                    Text("FamilyActivityPicker selection UI — not wired up yet.")
                        .foregroundStyle(.secondary)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(.vertical, 4)
                }

                GroupBox("Override reason judgment") {
                    Text(
                        "Sends only the reason text you type when requesting an override — straight " +
                        "to Anthropic's API with your own key, never through any server of ours. " +
                        "Not wired up yet."
                    )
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
    SettingsView()
}
