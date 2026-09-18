import XCTest
import SwiftData
@testable import Agasthiyar

@MainActor
final class ScheduleRepositoryTests: XCTestCase {
    private func freshDefaults() -> UserDefaults {
        let name = "test.\(UUID().uuidString)"
        let defaults = UserDefaults(suiteName: name)!
        defaults.removePersistentDomain(forName: name)
        return defaults
    }

    private func makeRepository(defaults: UserDefaults? = nil, now: @escaping () -> Date = { .now }) -> ScheduleRepository {
        var utcCalendar = Calendar(identifier: .gregorian)
        utcCalendar.timeZone = TimeZone(identifier: "UTC")!
        return ScheduleRepository(
            context: PersistenceController.inMemory().mainContext,
            settingsStore: SettingsStore(defaults: defaults ?? freshDefaults()),
            calendar: utcCalendar,
            now: now
        )
    }

    /// A fixed UTC date/time, used only so `minuteOfDay(for:)` (hour/minute components in the
    /// current calendar) produces a predictable value regardless of the machine's timezone.
    private func utcDate(hour: Int, minute: Int) -> Date {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "UTC")!
        return calendar.date(from: DateComponents(timeZone: TimeZone(identifier: "UTC"), year: 2026, month: 9, day: 9, hour: hour, minute: minute))!
    }

    func testOvernightSleepWindow() {
        let repo = makeRepository(now: { self.utcDate(hour: 23, minute: 30) })
        repo.bedtimeCutoff = "23:00"
        repo.wakeTime = "07:00"
        XCTAssertTrue(repo.isWithinSleepWindowNow(), "23:30 is after the 23:00 bedtime")

        let earlyMorning = makeRepository(now: { self.utcDate(hour: 3, minute: 0) })
        earlyMorning.bedtimeCutoff = "23:00"
        earlyMorning.wakeTime = "07:00"
        XCTAssertTrue(earlyMorning.isWithinSleepWindowNow(), "3am is still before the 7am wake time")

        let midday = makeRepository(now: { self.utcDate(hour: 14, minute: 0) })
        midday.bedtimeCutoff = "23:00"
        midday.wakeTime = "07:00"
        XCTAssertFalse(midday.isWithinSleepWindowNow(), "2pm is well outside the overnight window")
    }

    func testSameDaySleepWindow() {
        // Unusual but valid input per the spec's own comment: bedtime earlier in the day than wake time.
        let repo = makeRepository(now: { self.utcDate(hour: 15, minute: 0) })
        repo.bedtimeCutoff = "13:00"
        repo.wakeTime = "18:00"
        XCTAssertTrue(repo.isWithinSleepWindowNow())

        let outside = makeRepository(now: { self.utcDate(hour: 19, minute: 0) })
        outside.bedtimeCutoff = "13:00"
        outside.wakeTime = "18:00"
        XCTAssertFalse(outside.isWithinSleepWindowNow())
    }

    func testIsWithinClassWindowMatchesCorrectDayAndTime() throws {
        let entry = ClassScheduleEntry(dayOfWeek: 3, startMinuteOfDay: 9 * 60, endMinuteOfDay: 10 * 60 + 30, className: "Algorithms")

        XCTAssertTrue(isWithinClassWindow(schedule: [entry], dayOfWeek: 3, nowMinuteOfDay: 9 * 60 + 15))
        XCTAssertFalse(isWithinClassWindow(schedule: [entry], dayOfWeek: 3, nowMinuteOfDay: 8 * 60 + 59))
        XCTAssertFalse(isWithinClassWindow(schedule: [entry], dayOfWeek: 3, nowMinuteOfDay: 10 * 60 + 30), "end minute is exclusive")
        XCTAssertFalse(isWithinClassWindow(schedule: [entry], dayOfWeek: 4, nowMinuteOfDay: 9 * 60 + 15), "wrong day")
    }

    func testIsWithinClassWindowNowRespectsClassLockEnabledToggle() throws {
        let repo = makeRepository()
        repo.classLockEnabled = false
        try repo.addClassEntry(ClassScheduleEntry(dayOfWeek: 1, startMinuteOfDay: 0, endMinuteOfDay: 24 * 60, className: "All day, every Sunday"))

        XCTAssertFalse(try repo.isWithinClassWindowNow(), "disabled class lock must short-circuit to false regardless of schedule")
    }

    func testReplaceClassScheduleReplacesEverything() throws {
        let repo = makeRepository()
        try repo.addClassEntry(ClassScheduleEntry(dayOfWeek: 2, startMinuteOfDay: 0, endMinuteOfDay: 60, className: "Old"))

        try repo.replaceClassSchedule([
            ClassScheduleEntry(dayOfWeek: 3, startMinuteOfDay: 0, endMinuteOfDay: 60, className: "New"),
        ])

        let schedule = try repo.fetchClassSchedule()
        XCTAssertEqual(schedule.map(\.className), ["New"])
    }

    func testBedtimeAndWakeTimeDefaults() {
        let repo = makeRepository()
        XCTAssertEqual(repo.bedtimeCutoff, "23:00")
        XCTAssertEqual(repo.wakeTime, "07:00")
    }
}
