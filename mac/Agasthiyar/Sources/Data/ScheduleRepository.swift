import Foundation
import SwiftData

/// Mirrors Android's `ScheduleRepository`.
final class ScheduleRepository {
    private let context: ModelContext
    private let settingsStore: SettingsStore
    private let calendar: Calendar
    private let now: () -> Date

    init(context: ModelContext, settingsStore: SettingsStore, calendar: Calendar = .current, now: @escaping () -> Date = { .now }) {
        self.context = context
        self.settingsStore = settingsStore
        self.calendar = calendar
        self.now = now
    }

    func fetchClassSchedule() throws -> [ClassScheduleEntry] {
        try context.fetch(FetchDescriptor<ClassScheduleEntry>())
    }

    func replaceClassSchedule(_ entries: [ClassScheduleEntry]) throws {
        for existing in try fetchClassSchedule() { context.delete(existing) }
        for entry in entries { context.insert(entry) }
        try context.save()
    }

    func addClassEntry(_ entry: ClassScheduleEntry) throws {
        context.insert(entry)
        try context.save()
    }

    func removeClassEntry(_ entry: ClassScheduleEntry) throws {
        context.delete(entry)
        try context.save()
    }

    var bedtimeCutoff: String {
        get { settingsStore.bedtimeCutoff }
        set { settingsStore.bedtimeCutoff = newValue }
    }

    var wakeTime: String {
        get { settingsStore.wakeTime }
        set { settingsStore.wakeTime = newValue }
    }

    var classLockEnabled: Bool {
        get { settingsStore.classLockEnabled }
        set { settingsStore.classLockEnabled = newValue }
    }

    var classSilenceEnabled: Bool {
        get { settingsStore.classSilenceEnabled }
        set { settingsStore.classSilenceEnabled = newValue }
    }

    /// Section 5: is a class in session right now, per the stored weekly schedule?
    func isWithinClassWindowNow() throws -> Bool {
        guard classLockEnabled else { return false }
        let schedule = try fetchClassSchedule()
        let currentDate = now()
        let dayOfWeek = calendar.component(.weekday, from: currentDate)
        let nowMinutes = minuteOfDay(for: currentDate)
        return isWithinClassWindow(schedule: schedule, dayOfWeek: dayOfWeek, nowMinuteOfDay: nowMinutes)
    }

    /// Section 4: is it currently between the bedtime cutoff and the wake time?
    func isWithinSleepWindowNow() -> Bool {
        let bedtimeMinutes = Self.parseMinuteOfDay(bedtimeCutoff)
        let wakeMinutes = Self.parseMinuteOfDay(wakeTime)
        let nowMinutes = minuteOfDay(for: now())

        if bedtimeMinutes <= wakeMinutes {
            // Same-day window, e.g. bedtime 13:00 / wake 18:00 (unusual but valid input).
            return nowMinutes >= bedtimeMinutes && nowMinutes < wakeMinutes
        } else {
            // The normal overnight case, e.g. bedtime 23:00 / wake 07:00.
            return nowMinutes >= bedtimeMinutes || nowMinutes < wakeMinutes
        }
    }

    private func minuteOfDay(for date: Date) -> Int {
        let components = calendar.dateComponents([.hour, .minute], from: date)
        return (components.hour ?? 0) * 60 + (components.minute ?? 0)
    }

    private static func parseMinuteOfDay(_ hhmm: String) -> Int {
        let parts = hhmm.split(separator: ":").compactMap { Int($0) }
        guard parts.count == 2 else { return 0 }
        return parts[0] * 60 + parts[1]
    }
}
