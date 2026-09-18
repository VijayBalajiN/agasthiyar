import Foundation
import SwiftData

/// One row per successful override — Section 2 step 5: logged locally, never synced as-is.
/// Mirrors Android's `OverrideHistoryEntity`.
@Model
final class OverrideHistoryEntry {
    var id: UUID
    var targetID: String
    var targetDisplayName: String
    var timestamp: Date
    var reason: String

    init(targetID: String, targetDisplayName: String, timestamp: Date = .now, reason: String) {
        self.id = UUID()
        self.targetID = targetID
        self.targetDisplayName = targetDisplayName
        self.timestamp = timestamp
        self.reason = reason
    }
}
