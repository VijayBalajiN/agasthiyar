import SwiftUI

/// Step 1 scaffolding only — mirrors the Android app's three-tab layout (Dashboard/Schedule/
/// Settings). Each tab is a placeholder until its own build-order step lands (data layer,
/// FamilyControls picker, ManagedSettings blocking, etc. — see Claude.md).
struct RootTabView: View {
    var body: some View {
        TabView {
            DashboardView()
                .tabItem { Label("Dashboard", systemImage: "gauge") }
            ScheduleView()
                .tabItem { Label("Schedule", systemImage: "calendar") }
            SettingsView()
                .tabItem { Label("Settings", systemImage: "gearshape") }
        }
        .frame(minWidth: 560, minHeight: 420)
    }
}

#Preview {
    RootTabView()
}
