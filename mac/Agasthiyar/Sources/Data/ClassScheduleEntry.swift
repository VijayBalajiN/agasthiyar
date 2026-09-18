import Foundation
import SwiftData

/// One weekly recurring class window. `dayOfWeek` follows `Calendar.component(.weekday, from:)`
/// convention: Sunday=1 .. Saturday=7 — this happens to match Java's `Calendar.DAY_OF_WEEK`
/// exactly, so the Android and Mac schedule logic can use the same day-of-week numbers.
/// Start/end are minutes since midnight so windows are simple integer range checks.
///
/// Mirrors Android's `ClassScheduleEntity`.
@Model
final class ClassScheduleEntry {
    var id: UUID
    var dayOfWeek: Int
    var startMinuteOfDay: Int
    var endMinuteOfDay: Int
    var className: String

    init(dayOfWeek: Int, startMinuteOfDay: Int, endMinuteOfDay: Int, className: String) {
        self.id = UUID()
        self.dayOfWeek = dayOfWeek
        self.startMinuteOfDay = startMinuteOfDay
        self.endMinuteOfDay = endMinuteOfDay
        self.className = className
    }
}
