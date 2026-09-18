import Foundation
import SwiftData

/// Mirrors Android's `AppRulesRepository`. Views should generally prefer `@Query` directly for
/// reactive updates; this class exists for non-SwiftUI contexts (later: Shield extensions,
/// DeviceActivityMonitor) the same way Android's repository is usable from a plain service.
final class AppRulesRepository {
    private let context: ModelContext

    init(context: ModelContext) {
        self.context = context
    }

    func fetchAll() throws -> [TrackedApp] {
        try context.fetch(FetchDescriptor<TrackedApp>(sortBy: [SortDescriptor(\.displayName)]))
    }

    /// Deliberately avoids the `#Predicate` macro here: it's a documented source of intermittent
    /// runtime crashes on first use in current SwiftData (observed live — `getEntity` crashed the
    /// very first call of a fresh process, then worked fine on every retry, the classic signature
    /// of that bug). The tracked-app list is always tiny, so a plain in-memory filter over
    /// `fetchAll()` is both simpler and more reliable than fighting the macro.
    func getEntity(id: String) throws -> TrackedApp? {
        try fetchAll().first { $0.id == id }
    }

    /// Any app/site with no row is assumed `.off`, matching the spec's stated default.
    func getMode(id: String) throws -> AppMode {
        try getEntity(id: id)?.mode ?? .off
    }

    func setMode(id: String, displayName: String, mode: AppMode) throws {
        if let existing = try getEntity(id: id) {
            existing.mode = mode
        } else {
            context.insert(TrackedApp(id: id, displayName: displayName, mode: mode))
        }
        try context.save()
    }

    func setWork(id: String, displayName: String, isWork: Bool) throws {
        if let existing = try getEntity(id: id) {
            existing.isWork = isWork
        } else {
            context.insert(TrackedApp(id: id, displayName: displayName, mode: .off, isWork: isWork))
        }
        try context.save()
    }
}
