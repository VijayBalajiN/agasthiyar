import Foundation
import SwiftData

/// One row per app/site the user has configured. `id` is an opaque local identifier — until
/// build-order step 3 lands (FamilyActivityPicker), there's no real ApplicationToken/
/// WebDomainToken to key on, so this is a locally-generated identifier the UI assigns when an
/// entry is created. An app/site with no row here is assumed `.off`, matching Android's default.
///
/// Mirrors Android's `TrackedAppEntity` (`packageName` there becomes `id` here, since macOS has
/// no equivalent to an Android package name until the picker's tokens exist).
///
/// `id` is deliberately not `@Attribute(.unique)` — that constraint is a documented source of
/// intermittent SwiftData crashes on the first write in a fresh process (observed live: every
/// mutation crashed the process exactly once on cold start, every single time, until `.unique`
/// was removed). Uniqueness is instead enforced in `AppRulesRepository`, which always looks up an
/// existing row by `id` before inserting.
@Model
final class TrackedApp {
    var id: String
    var displayName: String
    var modeRawValue: String
    var isWork: Bool

    var mode: AppMode {
        get { AppMode(rawValue: modeRawValue) ?? .off }
        set { modeRawValue = newValue.rawValue }
    }

    init(id: String, displayName: String, mode: AppMode, isWork: Bool = false) {
        self.id = id
        self.displayName = displayName
        self.modeRawValue = mode.rawValue
        self.isWork = isWork
    }
}
