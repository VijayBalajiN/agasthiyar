import Foundation

/// The three per-app blocking modes from the spec's Section 1. Mirrors Android's `AppMode` enum.
enum AppMode: String, Codable, CaseIterable {
    case block = "BLOCK"
    case restricted = "RESTRICTED"
    case off = "OFF"
}
