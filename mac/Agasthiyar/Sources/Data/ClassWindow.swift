import Foundation

/// `dayOfWeek` follows `Calendar.component(.weekday, from:)`: Sunday=1 .. Saturday=7 — the same
/// convention Android's `ClassWindow.kt` uses via `java.util.Calendar.DAY_OF_WEEK`.
func isWithinClassWindow(schedule: [ClassScheduleEntry], dayOfWeek: Int, nowMinuteOfDay: Int) -> Bool {
    schedule.contains {
        $0.dayOfWeek == dayOfWeek && (nowMinuteOfDay >= $0.startMinuteOfDay && nowMinuteOfDay < $0.endMinuteOfDay)
    }
}
