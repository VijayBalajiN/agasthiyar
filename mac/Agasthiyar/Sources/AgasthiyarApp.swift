import SwiftUI
import SwiftData

@main
struct AgasthiyarApp: App {
    var body: some Scene {
        WindowGroup {
            RootTabView()
        }
        .modelContainer(AppEnvironment.shared.modelContainer)
        .windowResizability(.contentSize)
    }
}
