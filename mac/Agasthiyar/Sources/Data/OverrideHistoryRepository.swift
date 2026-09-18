import Foundation
import SwiftData

/// Mirrors Android's `OverrideRepository`.
final class OverrideHistoryRepository {
    private let context: ModelContext
    private let settingsStore: SettingsStore

    init(context: ModelContext, settingsStore: SettingsStore) {
        self.context = context
        self.settingsStore = settingsStore
    }

    func fetchHistory() throws -> [OverrideHistoryEntry] {
        try context.fetch(FetchDescriptor<OverrideHistoryEntry>(sortBy: [SortDescriptor(\.timestamp, order: .reverse)]))
    }

    var streak: Int { settingsStore.streak }

    /// Section 2 step 5: a successful override logs the attempt and resets the streak — a real
    /// cost, not just friction.
    func recordOverride(targetID: String, targetDisplayName: String, reason: String) throws {
        context.insert(OverrideHistoryEntry(targetID: targetID, targetDisplayName: targetDisplayName, reason: reason))
        try context.save()
        settingsStore.streak = 0
    }
}
