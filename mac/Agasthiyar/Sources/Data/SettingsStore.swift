import Foundation

/// The scalar, app-wide settings from the spec that don't belong in SwiftData. Mirrors Android's
/// `SettingsStore` (DataStore Preferences there, `UserDefaults` in the App Group suite here).
final class SettingsStore {
    private let defaults: UserDefaults

    init(defaults: UserDefaults = AppGroup.userDefaults) {
        self.defaults = defaults
    }

    private enum Keys {
        static let streak = "streak"
        static let bedtimeCutoff = "bedtime_cutoff"
        static let wakeTime = "wake_time"
        static let classLockEnabled = "class_lock_enabled"
        static let classSilenceEnabled = "class_silence_enabled"
        static let blockedAttemptsDate = "blocked_attempts_date"
        static let blockedAttemptsCount = "blocked_attempts_count"
    }

    var streak: Int {
        get { defaults.object(forKey: Keys.streak) as? Int ?? 0 }
        set { defaults.set(newValue, forKey: Keys.streak) }
    }

    var bedtimeCutoff: String {
        get { defaults.string(forKey: Keys.bedtimeCutoff) ?? "23:00" }
        set { defaults.set(newValue, forKey: Keys.bedtimeCutoff) }
    }

    /// Not in the original spec — the prototype only asked for a bedtime cutoff, with no
    /// explicit "until when" for the overnight window. Mirrors the same addition made on
    /// Android: defaults to 7:00 AM, editable in Schedule.
    var wakeTime: String {
        get { defaults.string(forKey: Keys.wakeTime) ?? "07:00" }
        set { defaults.set(newValue, forKey: Keys.wakeTime) }
    }

    var classLockEnabled: Bool {
        get { defaults.object(forKey: Keys.classLockEnabled) as? Bool ?? true }
        set { defaults.set(newValue, forKey: Keys.classLockEnabled) }
    }

    var classSilenceEnabled: Bool {
        get { defaults.object(forKey: Keys.classSilenceEnabled) as? Bool ?? true }
        set { defaults.set(newValue, forKey: Keys.classSilenceEnabled) }
    }

    /// Section 3's "Blocked attempts" stat — resets automatically at day boundaries.
    var blockedAttemptsToday: Int {
        guard defaults.string(forKey: Keys.blockedAttemptsDate) == Self.todayString() else { return 0 }
        return defaults.object(forKey: Keys.blockedAttemptsCount) as? Int ?? 0
    }

    func recordBlockedAttempt() {
        let today = Self.todayString()
        let current = defaults.string(forKey: Keys.blockedAttemptsDate) == today
            ? (defaults.object(forKey: Keys.blockedAttemptsCount) as? Int ?? 0)
            : 0
        defaults.set(today, forKey: Keys.blockedAttemptsDate)
        defaults.set(current + 1, forKey: Keys.blockedAttemptsCount)
    }

    private static func todayString() -> String {
        let formatter = DateFormatter()
        formatter.dateFormat = "yyyy-MM-dd"
        formatter.calendar = Calendar(identifier: .gregorian)
        formatter.timeZone = .current
        return formatter.string(from: .now)
    }
}
