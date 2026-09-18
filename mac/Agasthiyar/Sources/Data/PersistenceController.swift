import Foundation
import SwiftData

/// Shared `ModelContainer` setup. The store lives inside the App Group container (not the app's
/// own sandbox) so extensions added in later build-order steps (Shield config/action,
/// DeviceActivityMonitor) can open the same store.
enum PersistenceController {
    /// True when running under XCTest — a hosted unit test target launches the real app process
    /// (and therefore this singleton's initializer) as a side effect of injecting the test
    /// bundle, even though the tests themselves only ever touch `.inMemory()` containers
    /// directly. Without this guard, that incidental launch tries to open the real on-disk
    /// App-Group store and can crash the whole test runner (observed live: `NSSQLiteErrorDomain`
    /// error 23 / SQLITE_AUTH opening the store under the hosted test process's sandbox).
    private static var isRunningUnderXCTest: Bool {
        ProcessInfo.processInfo.environment["XCTestConfigurationFilePath"] != nil
    }

    static let shared: ModelContainer = {
        if isRunningUnderXCTest { return inMemory() }

        let schema = Schema([TrackedApp.self, OverrideHistoryEntry.self, ClassScheduleEntry.self])
        let storeURL = AppGroup.containerURL.appendingPathComponent("Agasthiyar.sqlite")
        let configuration = ModelConfiguration(schema: schema, url: storeURL)
        do {
            return try ModelContainer(for: schema, configurations: [configuration])
        } catch {
            fatalError("Failed to create shared ModelContainer at \(storeURL): \(error)")
        }
    }()

    /// A separate in-memory container for previews/tests, isolated from real user data.
    static func inMemory() -> ModelContainer {
        let schema = Schema([TrackedApp.self, OverrideHistoryEntry.self, ClassScheduleEntry.self])
        let configuration = ModelConfiguration(schema: schema, isStoredInMemoryOnly: true)
        return try! ModelContainer(for: schema, configurations: [configuration])
    }
}
