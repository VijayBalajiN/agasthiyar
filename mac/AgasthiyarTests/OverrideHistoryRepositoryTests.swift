import XCTest
import SwiftData
@testable import Agasthiyar

@MainActor
final class OverrideHistoryRepositoryTests: XCTestCase {
    private func makeRepository(defaults: UserDefaults) -> OverrideHistoryRepository {
        let container = PersistenceController.inMemory()
        return OverrideHistoryRepository(context: container.mainContext, settingsStore: SettingsStore(defaults: defaults))
    }

    private func freshDefaults() -> UserDefaults {
        let name = "test.\(UUID().uuidString)"
        let defaults = UserDefaults(suiteName: name)!
        defaults.removePersistentDomain(forName: name)
        return defaults
    }

    func testRecordOverrideInsertsEntryAndResetsStreak() throws {
        let defaults = freshDefaults()
        let settings = SettingsStore(defaults: defaults)
        settings.streak = 7
        let repo = OverrideHistoryRepository(context: PersistenceController.inMemory().mainContext, settingsStore: settings)

        try repo.recordOverride(targetID: "com.tiktok.mac", targetDisplayName: "TikTok", reason: "Need to reply to a client DM about tomorrow's shoot.")

        XCTAssertEqual(repo.streak, 0, "a successful override must reset the streak to 0")
        let history = try repo.fetchHistory()
        XCTAssertEqual(history.count, 1)
        XCTAssertEqual(history.first?.targetDisplayName, "TikTok")
        XCTAssertEqual(history.first?.reason, "Need to reply to a client DM about tomorrow's shoot.")
    }

    func testFetchHistoryOrdersNewestFirst() throws {
        let repo = makeRepository(defaults: freshDefaults())

        try repo.recordOverride(targetID: "a", targetDisplayName: "A", reason: "reason number one goes here")
        Thread.sleep(forTimeInterval: 0.01) // guarantee a distinct, later timestamp for the second entry
        try repo.recordOverride(targetID: "b", targetDisplayName: "B", reason: "reason number two goes here")

        let history = try repo.fetchHistory()
        XCTAssertEqual(history.map(\.targetDisplayName), ["B", "A"])
    }
}
